package com.kidslaunch.parent.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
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
    modifier: Modifier = Modifier,
    parentName: String? = null,
    onNotifications: (() -> Unit)? = null,
) {
    val now = state.updatedAt
    Scaffold(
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
                                "Hubungkan HP anak",
                                "Setelah terhubung, kamu bisa memilih aplikasi dan mengatur waktu bermain.",
                                actionLabel = "Hubungkan HP anak",
                                onAction = onAddDevice,
                            )
                        }
                    }
                    state.error?.let { message ->
                        item {
                            Column {
                                Text("Gagal memperbarui: $message", color = ParentColors.Red, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = onRetry) { Text("Coba lagi") }
                            }
                        }
                    }
                    items(state.devices, key = { it.device.id }) { overview ->
                        val id = overview.device.id
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            DeviceCard(overview, now, { onDeviceClick(id) })
                            DeviceShortcuts({ onOpenSchedule(id) }, { onOpenApps(id) })
                            if (overview.topApp != null) MostUsedApp(overview.topApp, overview.topIcon)
                            else if (overview.status != null) {
                                Text("Belum ada aktivitas tercatat hari ini", style = MaterialTheme.typography.bodySmall,
                                    color = ParentColors.TextMuted)
                            }
                        }
                    }
                }
            }
        }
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
            val greeting = name?.trim()?.takeIf { it.isNotEmpty() }?.let { "Halo, $it 👋" } ?: "Halo, Orang Tua 👋"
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
private fun DeviceShortcuts(onSchedule: () -> Unit, onApps: () -> Unit) {
    val appsIcon = ImageVector.vectorResource(R.drawable.ic_app_grid)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth / LocalDensity.current.fontScale >= 252.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DeviceShortcut("Atur jadwal", Icons.Default.DateRange, ParentColors.Sky, Modifier.weight(1f), onSchedule)
                DeviceShortcut("Kelola aplikasi", appsIcon, ParentColors.Peach, Modifier.weight(1f), onApps)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DeviceShortcut("Atur jadwal", Icons.Default.DateRange, ParentColors.Sky, Modifier.fillMaxWidth(), onSchedule)
                DeviceShortcut("Kelola aplikasi", appsIcon, ParentColors.Peach, Modifier.fillMaxWidth(), onApps)
            }
        }
    }
}

@Composable
private fun DeviceShortcut(label: String, icon: ImageVector, tone: Color, modifier: Modifier, onClick: () -> Unit) {
    ParentSurface(modifier, color = tone, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = .42f)) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = ParentColors.Ink)
                }
            }
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun MostUsedApp(app: UsageAppDto, icon: String?) {
    val name = app.appName ?: app.packageName
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Paling lama hari ini")
        ParentCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(name, icon, Modifier.size(36.dp))
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(formatDuration(app.seconds, longUnits = true), style = MaterialTheme.typography.titleSmall, color = ParentColors.Primary)
            }
        }
    }
}
