package com.kidslaunch.parent.ui.devicedetail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.dashboard.ScreenTimeProgress
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.ui.theme.ParentColors

const val DETAIL_POLL_MS = 30_000L

@Composable
fun DeviceDetailScreen(
    state: DeviceDetailUiState, onBack: () -> Unit, onRetry: () -> Unit,
    onOpenWhitelist: () -> Unit, onOpenScreenTime: () -> Unit,
    onOpenReport: () -> Unit, onOpenRemote: () -> Unit,
) {
    Scaffold(topBar = { ParentTopBar(state.detail?.device?.deviceName ?: "Detail anak", onBack) }) { padding ->
        val detail = state.detail
        when {
            state.loading -> FullScreenLoading(Modifier.padding(padding))
            detail == null -> ErrorState(state.error ?: "Gagal memuat perangkat", onRetry, Modifier.padding(padding))
            else -> Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                detail.warnings.forEach { Text(it, color = ParentColors.Red, style = MaterialTheme.typography.bodySmall) }
                ParentCard {
                    detail.status?.let { ScreenTimeProgress(it) }
                        ?: Text("Data pemakaian belum tersedia", color = ParentColors.TextMuted)
                    HorizontalDivider(color = ParentColors.Border)
                    Text("Ringkasan aplikasi hari ini", style = MaterialTheme.typography.titleSmall)
                    if (detail.today?.apps.isNullOrEmpty()) Text("Aktivitas akan muncul setelah HP anak menyinkronkan pemakaian.", color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                    detail.today?.apps.orEmpty().take(3).forEach { app ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(app.appName ?: app.packageName, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(formatDuration(app.seconds), style = MaterialTheme.typography.labelLarge, color = ParentColors.Primary)
                        }
                    }
                    TextButton(onClick = onOpenReport) { Text("Lihat laporan lengkap") }
                }
                SectionIntro("Pengaturan anak", "Sesuaikan ruang digital yang nyaman untuknya.")
                FeatureRow(Icons.Default.List, "Aplikasi yang diizinkan", "${detail.apps.count { it.isEnabled }} aktif dari ${detail.apps.size} aplikasi", onOpenWhitelist)
                FeatureRow(Icons.Default.DateRange, "Jadwal & waktu layar", if (detail.rules.isEmpty()) "Belum ada jadwal yang diatur" else "${detail.rules.size} hari memiliki aturan", onOpenScreenTime)
                FeatureRow(Icons.Default.Lock, "Kontrol jarak jauh", "Kunci HP, kirim pesan, atau tambah waktu", onOpenRemote)
            }
        }
    }
}
