package com.kidslaunch.launcher.domain

/** Usage events belong to activities, not just packages. A late pause from Activity A
 * must not clear a newly resumed Activity B in the same app. */
class ForegroundActivityTracker {
    private var activity: Pair<String, String?>? = null

    val packageName: String? get() = activity?.first
    val className: String? get() = activity?.second

    fun resumed(packageName: String, className: String?) {
        activity = packageName to className
    }

    fun paused(packageName: String, className: String?) {
        if (activity == packageName to className) activity = null
    }

    fun clear() { activity = null }
}
