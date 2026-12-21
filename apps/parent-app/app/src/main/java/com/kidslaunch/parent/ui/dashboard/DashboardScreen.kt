package com.kidslaunch.parent.ui.dashboard

import com.kidslaunch.shared.brand.BrandLockup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.domain.WIB
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val DASHBOARD_POLL_MS = 30_000L

@Composable
fun DashboardScreen(
    state: DashboardUiState, onDeviceClick: (String) -> Unit, onAddDevice: () -> Unit,
    onRetry: () -> Unit, onViewDevices: () -> Unit, onViewReports: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier, topBar = { FamilyHeader() }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.devices.isEmpty() && state.error != null -> ErrorState(state.error, onRetry)
                state.devices.isEmpty() -> EmptyPanel("Keluarga terhubung, hati lebih tenang", "Hubungkan HP anak untuk mulai membangun kebiasaan digital yang sehat.",
                    actionLabel = "Hubungkan HP anak", onAction = onAddDevice)
                else -> {
                    val now = remember(state.devices) { Instant.now() }
                    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Aktivitas anak", style = MaterialTheme.typography.titleMedium)
                                Text("${state.devices.size} perangkat", style = MaterialTheme.typography.labelMedium, color = ParentColors.TextMuted)
                            }
                        }
                        state.error?.let { message -> item { Text("Gagal memperbarui: $message", color = ParentColors.Red, style = MaterialTheme.typography.bodySmall) } }
                        items(state.devices, key = { it.device.id }) { overview ->
                            DeviceCard(overview, now, { onDeviceClick(overview.device.id) })
                        }
                        item { WeekOverview() }
                        item { FamilyBanner("Kebiasaan baik, mulai dari rumah.", "Ada waktu bermain. Ada waktu bersama.", illustrated = true) }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Untuk orang tua", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    QuickAccess("Perangkat anak", "Kelola & atur jadwal", Icons.Default.Face, Modifier.weight(1f), onViewDevices)
                                    QuickAccess("Laporan aktivitas", "Lihat kebiasaannya", Icons.Default.DateRange, Modifier.weight(1f), onViewReports)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyHeader() {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BrandLockup("Orang Tua", modifier = Modifier.weight(1f))
        Surface(shape = RoundedCornerShape(12.dp), color = ParentColors.Soft) {
            Text(LocalDate.now(WIB).format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID"))),
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
        }
    }
}

@Composable
private fun WeekOverview() {
    val today = LocalDate.now(WIB)
    val monday = today.minusDays(today.dayOfWeek.value - 1L)
    val days = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Minggu ini", style = MaterialTheme.typography.titleSmall)
            Text("${monday.format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID")))} – ${monday.plusDays(6).format(DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID")))}",
                style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            days.forEachIndexed { i, label ->
                val date = monday.plusDays(i.toLong())
                val active = date == today
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = if (active) ParentColors.Ink else ParentColors.Soft) {
                    Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else ParentColors.TextMuted)
                        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleSmall, color = if (active) Color.White else ParentColors.TextDark)
                        Surface(Modifier.size(4.dp), shape = CircleShape, color = if (active) ParentColors.Accent else Color.Transparent) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccess(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = ParentColors.Soft) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, null, tint = ParentColors.Primary, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }
    }
}
