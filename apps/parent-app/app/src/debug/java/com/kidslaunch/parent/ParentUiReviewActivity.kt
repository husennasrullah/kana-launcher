package com.kidslaunch.parent

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.kidslaunch.shared.*
import java.time.Instant
import java.time.LocalDate

/** Debug-only visual fixtures. No ViewModels, network, authentication or persisted mutations. */
class ParentUiReviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
        WhitelistedAppDto("1", "org.khanacademy.android", "Khan Academy", null, null, true),
        WhitelistedAppDto("2", "com.google.android.youtube.kids", "YouTube Kids", null, null, true),
        WhitelistedAppDto("3", "com.android.camera", "Kamera", null, null, false),
    )
    val usage = listOf(UsageAppDto(apps[0].packageName, "Khan Academy", 1260), UsageAppDto(apps[1].packageName, "YouTube Kids", 840))
    val rules = listOf(1, 2, 3, 4, 5).map { ScreenTimeRuleDto("rule-$it", it, "08:00", "20:00", 90) }
    val today = UsageDayDto(date, 2100, usage)
    val status = ScreenTimeStatus(2100, 90)
    val overview = DeviceOverview(child, status, usage.first())
    val detail = DeviceDetail(child, apps, rules, today, status, emptyList())
    val back = { screen = "dashboard" }
    val tabs = listOf("dashboard", "devices", "report", "settings")
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        if (screen in tabs || screen in listOf("empty", "error")) ParentNavigationBar(
            selected = if (screen in listOf("empty", "error")) "dashboard" else screen,
            onSelect = { screen = it }, onAddChild = { screen = "pairing" },
        )
    }) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (screen) {
                "brand" -> Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    BrandLockup("Orang Tua")
                    Text("Satu keluarga aplikasi", style = MaterialTheme.typography.headlineMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        listOf("Anak" to BrandR.drawable.brand_icon_child, "Orang Tua" to BrandR.drawable.brand_icon_parent).forEach { (label, icon) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = BrandShapes.large, color = if (label == "Anak") BrandColors.Navy else BrandColors.Cream) {
                                    Image(painterResource(icon), label, Modifier.size(112.dp))
                                }
                                Text("Kids Launcher", style = MaterialTheme.typography.titleSmall)
                                Text(label)
                            }
                        }
                    }
                    Text("Nunito · Oranye / Navy / Krem", style = MaterialTheme.typography.bodyLarge)
                    BrandButton(onClick = {}) { Text("Tombol utama") }
                    BrandOutlinedButton(onClick = {}) { Text("Tombol pendamping") }
                    OutlinedTextField(value = "", onValueChange = {}, label = { Text("Kolom input") }, modifier = Modifier.fillMaxWidth())
                }
                "dashboard" -> DashboardScreen(DashboardUiState(false, listOf(overview)), { screen = "detail" }, { screen = "pairing" }, {}, { screen = "devices" }, { screen = "report" })
                "empty" -> DashboardScreen(DashboardUiState(loading = false), {}, { screen = "pairing" }, {}, { screen = "devices" }, { screen = "report" })
                "error" -> DashboardScreen(DashboardUiState(loading = false, error = "Tidak bisa terhubung ke server. Cek koneksi internet."), {}, {}, {}, { screen = "devices" }, { screen = "report" })
                "devices" -> DevicesScreen(DevicesUiState(false, listOf(child)), { screen = "detail" }, { screen = "pairing" }, { _, _ -> }, {}, {}, {})
                "detail" -> DeviceDetailScreen(DeviceDetailUiState(false, detail), back, {}, { screen = "whitelist" }, { screen = "schedule" }, { screen = "report" }, { screen = "remote" })
                "whitelist" -> WhitelistScreen(WhitelistUiState(false, apps, SubscriptionTier.FREE), back, { screen = "add-app" }, { _, _ -> }, {}, { screen = "subscription" }, {}, {})
                "schedule" -> ScreenTimeScreen(ScreenTimeUiState(false, rules.associateBy { it.dayOfWeek }), back, { _, _, _, _, done -> done() }, { _, done -> done() }, {}, {})
                "report", "report-empty" -> ReportScreen(ReportUiState(loading = false, devices = listOf(child, child.copy(id = "preview-child-2", deviceName = "Salsa")),
                    deviceId = child.id, deviceName = "Bilal", tier = SubscriptionTier.PREMIUM,
                    summary = UsageSummaryDto(child.id, date, date, if (screen == "report-empty") 0 else 2100, if (screen == "report-empty") emptyList() else listOf(today))), false, if (screen == "report") null else back, {}, {}, { screen = "subscription" }, {})
                "remote", "paywall" -> RemoteControlScreen(RemoteControlUiState(loading = false, tier = if (screen == "paywall") SubscriptionTier.FREE else SubscriptionTier.PREMIUM,
                    history = listOf(RemoteCommandDto("cmd", CommandType.EXTEND_TIME, com.google.gson.JsonObject().apply { addProperty("minutes", 15) }, CommandStatus.EXECUTED, now.toString(), now.toString(), now.toString()))), back, {}, {}, {}, {}, { screen = "subscription" }, {})
                "settings" -> SettingsScreen(SettingsUiState(false, ProfileDto("preview-parent", "contoh@example.com", "Orang Tua", SubscriptionTier.FREE, null)), { _, done -> done() }, { _, _, done -> done() }, { screen = "subscription" }, {}, {}, {})
                "subscription" -> SubscriptionScreen(SubscriptionUiState(false, SubscriptionStatusDto(SubscriptionTier.FREE, null, null)), back, {}, {}, {}, {}, {})
                "pairing" -> PairingScreen(PairingUiState(false, "ABC123", now.plusSeconds(600)), {}, back, back)
                "add-app" -> AddAppScreen(AddAppUiState(loading = false, apps = apps.map { InstalledApp(it.packageName, it.appName) }, syncedAt = now.toString()), back, { _, _ -> }, {}, { screen = "subscription" }, {})
                "register" -> RegisterScreen(AuthUiState(), { _, _, _, _ -> }, { screen = "login" }, {})
                else -> LoginScreen(AuthUiState(), { _, _ -> }, { screen = "register" }, {})
            }
        }
    }
}
