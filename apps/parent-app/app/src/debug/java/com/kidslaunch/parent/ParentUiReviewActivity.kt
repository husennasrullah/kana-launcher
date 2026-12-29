package com.kidslaunch.parent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.kidslaunch.parent.data.remote.dto.*
import com.kidslaunch.parent.data.repository.*
import com.kidslaunch.parent.domain.*
import com.kidslaunch.shared.brand.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.kidslaunch.shared.R as BrandR
import com.kidslaunch.parent.ui.common.ParentNavigationBar
import com.kidslaunch.parent.ui.auth.*
import com.kidslaunch.parent.ui.dashboard.*
import com.kidslaunch.parent.ui.notifications.*
import com.kidslaunch.parent.ui.devices.*
import com.kidslaunch.parent.ui.devicedetail.*
import com.kidslaunch.parent.ui.pairing.*
import com.kidslaunch.parent.ui.reports.*
import com.kidslaunch.parent.ui.remotecontrol.*
import com.kidslaunch.parent.ui.screentime.*
import com.kidslaunch.parent.ui.settings.*
import com.kidslaunch.parent.ui.subscription.*
import com.kidslaunch.parent.ui.whitelist.*
import com.kidslaunch.parent.ui.theme.*
import com.kidslaunch.parent.ui.missions.MissionScreen
import com.kidslaunch.parent.ui.missions.MissionState
import com.kidslaunch.shared.*
import java.time.Instant
import java.time.LocalDate

/** Debug-only visual fixtures. No ViewModels, network, authentication or persisted mutations. */
class ParentUiReviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.WHITE),
        )
        val screen = intent.getStringExtra("screen") ?: "dashboard"
        val reviewWidth = intent.getIntExtra("widthDp", 10000)
        val reviewFontScale = intent.getFloatExtra("fontScale", 1f)
        setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, reviewFontScale)) {
                ParentTheme {
                    Surface(Modifier.fillMaxSize(), color = ParentColors.Background) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = reviewWidth.dp).fillMaxHeight()) { ReviewScreen(screen) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewScreen(initial: String) {
    var screen by remember { mutableStateOf(initial) }
    val now = remember { Instant.now() }
    val date = LocalDate.now(WIB).toString()
    val child = ChildDeviceDto("preview-child", "Bilal", true, now.minusSeconds(120).toString(), now.toString())
    val apps = listOf(
        WhitelistedAppDto("1", "org.khanacademy.android", "Khan Academy", null, null, true, category = com.kidslaunch.shared.AppCategory.BELAJAR),
        WhitelistedAppDto("2", "com.google.android.youtube.kids", "YouTube Kids", null, null, true),
        WhitelistedAppDto("3", "com.android.camera", "Kamera", null, null, false),
    )
    val context = androidx.compose.ui.platform.LocalContext.current
    fun sampleIcon(res: Int): String {
        val bitmap = androidx.core.content.ContextCompat.getDrawable(context, res)!!.toBitmap(96, 96)
        val out = java.io.ByteArrayOutputStream()
        @Suppress("DEPRECATION") bitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP, 80, out)
        return android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    }
    // Aplikasi ketiga sengaja tanpa ikon: memperlihatkan huruf awal.
    val icons = remember { mapOf(apps[0].packageName to sampleIcon(BrandR.drawable.brand_mark), apps[1].packageName to sampleIcon(BrandR.drawable.brand_mark_light)) }
    val usage = listOf(UsageAppDto(apps[0].packageName, "Khan Academy", 1260), UsageAppDto(apps[1].packageName, "YouTube Kids", 840))
    val week = (6 downTo 0).map { UsageDayDto(LocalDate.now(WIB).minusDays(it.toLong()).toString(), listOf(1500L, 4200, 900, 3000, 5400, 0, 2100)[it], usage) }
    val rules = listOf(1, 2, 3, 4, 5).map { ScreenTimeRuleDto("rule-$it", it, "08:00", "20:00", 90) }
    val today = UsageDayDto(date, 2100, usage)
    val status = ScreenTimeStatus(2100, 90)
    val overview = DeviceOverview(child, status, usage.first(), icons[usage.first().packageName])
    val detail = DeviceDetail(child, apps, rules, today, status, emptyList(), icons)
    val back = { screen = "dashboard" }
    val tabs = listOf("dashboard", "devices", "report", "report-week", "settings")
    val dashboardFixtures = listOf("empty", "error", "dashboard-multi")
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        if (screen in tabs || screen in dashboardFixtures) ParentNavigationBar(
            selected = when (screen) {
                in dashboardFixtures -> "dashboard"
                "report-week" -> "report"
                else -> screen
            },
            onSelect = { screen = it }, onAddChild = { screen = "pairing" },
        )
    }) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (screen) {
                "brand" -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    BrandLockup("Kana Parent")
                    Text("Satu keluarga aplikasi", style = MaterialTheme.typography.headlineMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        listOf("Anak" to BrandR.drawable.brand_icon_child, "Orang Tua" to BrandR.drawable.brand_icon_parent).forEach { (label, icon) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = BrandShapes.large, color = if (label == "Anak") BrandColors.Navy else BrandColors.Cream) {
                                    Image(painterResource(icon), label, Modifier.size(112.dp))
                                }
                                Text("Kana Launcher", style = MaterialTheme.typography.titleSmall)
                                Text(label)
                            }
                        }
                    }
                    Text("Nunito · Oranye / Navy / Krem", style = MaterialTheme.typography.bodyLarge)
                    BrandButton(onClick = {}) { Text("Tombol utama") }
                    BrandOutlinedButton(onClick = {}) { Text("Tombol pendamping") }
                    OutlinedTextField(value = "", onValueChange = {}, label = { Text("Kolom input") }, modifier = Modifier.fillMaxWidth())
                }
                "dashboard", "dashboard-multi" -> DashboardScreen(
                    DashboardUiState(false, if (screen == "dashboard") listOf(overview) else listOf(
                        overview,
                        DeviceOverview(child.copy(id = "preview-child-2", deviceName = "Salsa Putri", lastSeenAt = null),
                            ScreenTimeStatus(0, null), null),
                    )),
                    { screen = "detail" }, { screen = "pairing" }, {}, { screen = "schedule" }, { screen = "whitelist" },
                    onOpenRemote = { screen = "remote" }, onOpenMissions = { screen = "missions" },
                    onOpenReport = { screen = "report" },
                    parentName = "Ortu Uji", onNotifications = { screen = "notifications" },
                )
                "empty" -> DashboardScreen(DashboardUiState(loading = false), {}, { screen = "pairing" }, {}, { screen = "schedule" }, { screen = "whitelist" }, {}, {}, {})
                "error" -> DashboardScreen(DashboardUiState(loading = false, error = "Tidak bisa terhubung ke server. Cek koneksi internet."), {}, {}, {}, { screen = "schedule" }, { screen = "whitelist" }, {}, {}, {})
                "devices" -> DevicesScreen(DevicesUiState(false, listOf(child)), { screen = "detail" }, { screen = "pairing" }, { _, _ -> }, {}, {}, {})
                "detail" -> DeviceDetailScreen(DeviceDetailUiState(false, detail), back, {}, { screen = "whitelist" }, { screen = "schedule" }, { screen = "report" }, { screen = "remote" })
                "notifications" -> NotificationsScreen(
                    NotificationsState(listOf(ParentNotificationDto("sample", child.id, "TIME_REQUEST",
                        "Minta tambahan waktu", "Bilal minta izin menambah waktu layar.", now.toString()))),
                    back, {}, { screen = "remote" },
                )
                "whitelist" -> {
                    var exampleApps by remember { mutableStateOf(apps) }
                    WhitelistScreen(WhitelistUiState(false, exampleApps, SubscriptionTier.FREE, icons = icons),
                        back, { screen = "add-app" }, { _, _ -> }, { _, _ -> }, {}, { screen = "subscription" }, {}, {},
                        onLimit = { app, minutes ->
                            exampleApps = exampleApps.map { if (it.id == app.id) it.copy(dailyLimitMinutes = minutes) else it }
                        })
                }
                "schedule" -> ScreenTimeScreen(ScreenTimeUiState(false, rules.associateBy { it.dayOfWeek }), back, { _, _, _, _, done -> done() }, { _, done -> done() }, {}, {})
                "report-week" -> ReportScreen(ReportUiState(loading = false, devices = listOf(child), deviceId = child.id, deviceName = "Bilal", tier = SubscriptionTier.PREMIUM,
                    range = ReportRange.Week, icons = icons, summary = UsageSummaryDto(child.id, week.first().date, date, week.sumOf { it.totalSeconds }, week)), false, null, { if (it == ReportRange.Day) screen = "report" }, {}, {}, {})
                "report", "report-empty" -> ReportScreen(ReportUiState(loading = false, devices = listOf(child, child.copy(id = "preview-child-2", deviceName = "Salsa")),
                    deviceId = child.id, deviceName = "Bilal", tier = SubscriptionTier.PREMIUM, icons = icons,
                    summary = UsageSummaryDto(child.id, date, date, if (screen == "report-empty") 0 else 2100, if (screen == "report-empty") emptyList() else listOf(today))), false, if (screen == "report") null else back, { if (it == ReportRange.Week) screen = "report-week" }, {}, { screen = "subscription" }, {})
                "remote", "paywall" -> RemoteControlScreen(RemoteControlUiState(loading = false, tier = if (screen == "paywall") SubscriptionTier.FREE else SubscriptionTier.PREMIUM,
                    history = listOf(RemoteCommandDto("cmd", CommandType.EXTEND_TIME, com.google.gson.JsonObject().apply { addProperty("minutes", 15) }, CommandStatus.EXECUTED, now.toString(), now.toString(), now.toString()))), back, {}, {}, {}, {}, { screen = "subscription" }, {})
                "settings" -> SettingsScreen(SettingsUiState(false, ProfileDto("preview-parent", "ortu@example.com", "Ortu Uji", SubscriptionTier.FREE, null)), { _, done -> done() }, { _, _, done -> done() }, { _, done -> done() }, { screen = "subscription" }, {}, {}, {})
                "subscription" -> SubscriptionScreen(SubscriptionUiState(false, SubscriptionStatusDto(SubscriptionTier.FREE, null, null)), back, {}, {}, {}, {}, {})
                "missions" -> MissionScreen(
                    MissionState(board = MissionBoard(
                        enabled = true, date = now.atZone(com.kidslaunch.parent.domain.WIB).toLocalDate().toString(),
                        bonus = 0, stars = 0, items = emptyList(), templates = emptyList(), history = emptyList(),
                        timeAvailable = true,
                    )), back, {}, { _, _ -> }, {}, {},
                )
                "pairing-success" -> PairingScreen(
                    PairingUiState(loading = false, pairedDeviceName = "HP anak"), {}, back, back,
                )
                "pairing", "pairing-expired" -> PairingScreen(
                    PairingUiState(false, "ABC123", now.plusSeconds(if (screen == "pairing-expired") -1 else 600)),
                    { screen = "pairing" }, back, back,
                )
                "add-app" -> AddAppScreen(AddAppUiState(loading = false, apps = apps.map { InstalledApp(it.packageName, it.appName, icons[it.packageName]) }, syncedAt = now.toString()), back, { _, _ -> }, {}, { screen = "subscription" }, {})
                "register" -> RegisterScreen(AuthUiState(), { _, _, _, _ -> }, { screen = "login" }, {})
                else -> LoginScreen(AuthUiState(), { _, _ -> }, { screen = "register" }, {})
            }
        }
    }
}
