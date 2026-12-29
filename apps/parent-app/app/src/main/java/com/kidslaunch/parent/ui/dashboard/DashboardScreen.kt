package com.kidslaunch.parent.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.data.remote.dto.UsageAppDto
import com.kidslaunch.parent.domain.WIB
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val DASHBOARD_POLL_MS = 30_000L

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onDeviceClick: (String) -> Unit,
    onAddDevice: () -> Unit,
    onRetry: () -> Unit,
    onOpenSchedule: (String) -> Unit,
    onOpenApps: (String) -> Unit,
    onOpenRemote: (String) -> Unit,
    onOpenMissions: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    modifier: Modifier = Modifier,
    parentName: String? = null,
    onNotifications: (() -> Unit)? = null,
) {
    val now = state.updatedAt
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.devices.firstOrNull { it.device.id == selectedId } ?: state.devices.firstOrNull()
    ParentScaffold(
        modifier = modifier,
        topBar = { DashboardHeading(parentName, now.atZone(WIB).toLocalDate(), onNotifications) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.devices.isEmpty() && state.error != null -> ErrorState(state.error, onRetry)
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (state.devices.isEmpty()) {
                        item {
                            EmptyPanel(
                                "Yuk, siapkan HP anak",
                                "Hubungkan Kana Launcher untuk memilih aplikasi dan mengatur waktu bermain.",
                                illustration = R.drawable.empty_launch,
                                modifier = Modifier.fillParentMaxHeight(),
                                actionLabel = "Hubungkan HP anak",
                                onAction = onAddDevice,
                            )
                        }
                    }
                    if (selected != null) {
                        val id = selected.device.id
                        if (state.devices.size > 1) {
                            item(key = "dashboard-tabs") {
                                DevicePills(state.devices.map { it.device.id to it.device.deviceName }, id) { selectedId = it }
                            }
                        }
                        state.error?.let { message ->
                            item(key = "dashboard-error") { UpdateError(message, onRetry) }
                        }
                        item(key = "device-$id") {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                DeviceCard(selected, now, { onDeviceClick(id) })
                                DeviceShortcuts(
                                    onSchedule = { onOpenSchedule(id) }, onApps = { onOpenApps(id) },
                                    onRemote = { onOpenRemote(id) }, onMissions = { onOpenMissions(id) },
                                )
                                if (selected.status != null || selected.topApp != null) {
                                    DailyActivity(selected.topApp, selected.topIcon) { onOpenReport(id) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Satu pil per HP anak. Pil terpilih berwarna oranye, sisanya kartu putih bergaris. */
@Composable
private fun DevicePills(devices: List<Pair<String, String>>, selectedId: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        devices.forEach { (id, name) ->
            val active = id == selectedId
            ParentSurface(
                modifier = Modifier.semantics { selected = active },
                color = if (active) ParentColors.Accent else ParentColors.Card,
                shape = CircleShape,
                borderColor = if (active) null else ParentColors.Border,
                onClick = { onSelect(id) },
            ) {
                Text(
                    name, Modifier.heightIn(min = 44.dp).wrapContentHeight(Alignment.CenterVertically)
                        .padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.labelLarge, color = ParentColors.Ink, maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun UpdateError(message: String, onRetry: () -> Unit) {
    ParentCard(color = ParentColors.Rose) {
        Text("Gagal memperbarui: $message", color = ParentColors.Red, style = MaterialTheme.typography.bodyMedium)
        ParentButton(onClick = onRetry, tone = ButtonTone.Light, compact = true) { Text("Coba lagi") }
    }
}

private val indonesian = Locale.forLanguageTag("id-ID")
private val dayFormat = DateTimeFormatter.ofPattern("EEEE", indonesian)
private val dateFormat = DateTimeFormatter.ofPattern("d MMMM", indonesian)

@Composable
private fun DashboardHeading(name: String?, date: LocalDate, onNotifications: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 18.dp, top = 18.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${date.format(dayFormat)},", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                Text(date.format(dateFormat), style = MaterialTheme.typography.labelMedium, color = ParentColors.Primary)
            }
            val greeting = name?.trim()?.takeIf { it.isNotEmpty() }?.let { "Halo, $it" } ?: "Halo, Orang Tua"
            Text(greeting, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        }
        if (onNotifications != null) {
            IconButton(onClick = onNotifications) {
                Icon(Icons.Default.Notifications, "Notifikasi", tint = ParentColors.TextMuted)
            }
        }
    }
}

@Composable
private fun DeviceShortcuts(
    onSchedule: () -> Unit,
    onApps: () -> Unit,
    onRemote: () -> Unit,
    onMissions: () -> Unit,
) {
    val appsIcon = ImageVector.vectorResource(R.drawable.ic_app_grid)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ActionPair(
            first = { ActionCard("Atur jadwal", Icons.Default.DateRange, ParentColors.Sky, it, onClick = onSchedule) },
            second = { ActionCard("Kelola aplikasi", appsIcon, ParentColors.Peach, it, onClick = onApps) },
        )
        ActionPair(
            first = { ActionCard("Kontrol jarak jauh", Icons.Default.Lock, ParentColors.Mint, it, onClick = onRemote) },
            second = { ActionCard("Misi & hadiah", Icons.Default.Star, ParentColors.Butter, it, onClick = onMissions) },
        )
    }
}

@Composable
private fun DailyActivity(app: UsageAppDto?, icon: String?, onOpenReport: () -> Unit) {
    ParentCard(onClick = onOpenReport) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Aktivitas hari ini", Modifier.weight(1f))
            Text("Lihat laporan", color = ParentColors.Primary, style = MaterialTheme.typography.labelMedium)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (app == null || app.seconds == 0L) {
                Image(painterResource(R.drawable.empty_clock), null, Modifier.size(84.dp, 56.dp))
                Text("Belum ada pemakaian yang tercatat hari ini.", style = MaterialTheme.typography.bodyMedium,
                    color = ParentColors.TextMuted, modifier = Modifier.weight(1f))
            } else {
                val name = app.appName ?: app.packageName
                AppIconBadge(name, icon, Modifier.size(40.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text("Paling lama dipakai", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                }
                Text(formatDuration(app.seconds, longUnits = true), style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
