#!/usr/bin/env python3
"""Safe enforcement smoke test on an explicitly chosen, already configured child phone.

Opens Settings without changing any setting, samples top Activity, optionally checks an
already-whitelisted Activity. Never taps notifications, reads screen contents, changes
permissions/whitelist, force-stops, reboots, installs, or provisions Device Owner.
"""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import time


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="Explicit ADB serial/IP for the CHILD phone")
    parser.add_argument("--adb", default=shutil.which("adb") or str(Path.home() / "Android/Sdk/platform-tools/adb"))
    parser.add_argument("--attempts", type=int, default=3)
    parser.add_argument("--timeout", type=float, default=10)
    parser.add_argument("--allowed-component", help="Optional already-whitelisted package/Activity")
    parser.add_argument("--output", type=Path, help="Optional JSON evidence path (contains package/Activity names)")
    args = parser.parse_args()
    if not 1 <= args.attempts <= 20 or not 1 <= args.timeout <= 60:
        parser.error("Use 1–20 attempts and a timeout of 1–60 seconds")
    adb = [args.adb, "-s", args.serial]

    def command(*words):
        return subprocess.check_output(adb + list(words), text=True, stderr=subprocess.STDOUT, timeout=30)

    def top():
        output = command("shell", "dumpsys", "activity", "activities")
        match = re.search(r"(?:topResumedActivity|mResumedActivity)=.*? u\d+ ([^ }]+)", output)
        return match.group(1) if match else None

    if command("get-state").strip() != "device":
        raise SystemExit("Selected device is not ready")
    home = command("shell", "cmd", "package", "resolve-activity", "--brief", "-a",
                   "android.intent.action.MAIN", "-c", "android.intent.category.HOME")
    if "com.kidslaunch.launcher/" not in home:
        raise SystemExit("Kids Launcher must already be the default Home; no setting changed")
    power = command("shell", "dumpsys", "power")
    trust = command("shell", "dumpsys", "trust")
    current_user = next((line for line in trust.splitlines() if "(current)" in line), "")
    if "mWakefulness=Awake" not in power or not re.search(r"deviceLocked=(?:false|0)\b", current_user):
        raise SystemExit("Wake and unlock the phone before testing; no unlock attempted")
    accessibility = command("shell", "dumpsys", "accessibility")
    bound = accessibility.split("Bound services:", 1)[-1].split("Enabled services:", 1)[0]
    protection_bound = "Perlindungan Aplikasi Anak" in bound

    results = {"serial": args.serial, "timing": "ADB command start to sampled top Activity; includes ADB overhead",
               "protection_service_bound_at_start": protection_bound,
               "settings": [], "allowed_activity": None}
    print(json.dumps({"protection_service_bound_at_start": protection_bound}), flush=True)
    try:
        for attempt in range(args.attempts):
            started = time.monotonic()
            command("shell", "am", "start", "-W", "-a", "android.settings.SETTINGS")
            samples = []
            while time.monotonic() - started < args.timeout:
                activity = top()
                samples.append({"seconds": round(time.monotonic() - started, 2), "activity": activity})
                if activity and activity.startswith("com.kidslaunch.launcher/"):
                    break
                time.sleep(0.25)
            passed = bool(samples and (samples[-1]["activity"] or "").startswith("com.kidslaunch.launcher/"))
            row = {"attempt": attempt + 1, "returned": passed, "samples": samples}
            results["settings"].append(row)
            print(json.dumps(row), flush=True)
            time.sleep(1)
        if args.allowed_component:
            package = args.allowed_component.split("/", 1)[0]
            command("shell", "am", "start", "-W", "-n", args.allowed_component)
            samples = []
            for _ in range(5):
                samples.append(top())
                time.sleep(2)
            results["allowed_activity"] = {
                "stayed": all(s and s.startswith(package + "/") for s in samples), "samples": samples,
            }
            print(json.dumps(results["allowed_activity"]), flush=True)
    finally:
        # Return to the app, without changing the Home role or any stored configuration.
        command("shell", "am", "start", "-W", "-n", "com.kidslaunch.launcher/.ui.HomeActivity")
        if args.output:
            args.output.write_text(json.dumps(results, indent=2) + os.linesep)

    if not all(row["returned"] for row in results["settings"]):
        raise SystemExit(1)
    if results["allowed_activity"] and not results["allowed_activity"]["stayed"]:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
