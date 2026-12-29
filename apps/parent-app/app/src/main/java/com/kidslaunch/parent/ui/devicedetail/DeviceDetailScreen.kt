package com.kidslaunch.parent.ui.devicedetail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.ui.theme.ParentColors

const val DETAIL_POLL_MS = 30_000L

@Composable
fun DeviceDetailScreen(
    state: DeviceDetailUiState, onBack: () -> Unit, onRetry: () -> Unit,
    onOpenWhitelist: () -> Unit, onOpenScreenTime: () -> Unit,
    onOpenReport: () -> Unit, onOpenRemote: () -> Unit,
    onOpenMissions: () -> Unit = {},
) {
    ParentScaffold(topBar = { ParentTopBar(state.detail?.device?.deviceName ?: "Detail anak", onBack) }) { padding ->
        val detail = state.detail
        when {
            state.loading -> FullScreenLoading(Modifier.padding(padding))
            detail == null -> ErrorState(state.error ?: "Gagal memuat perangkat", onRetry, Modifier.padding(padding))
            else -> Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                detail.warnings.forEach { Pill(it, container = ParentColors.Rose, content = ParentColors.Red) }
                HeroCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        InitialBadge(detail.device.deviceName, Modifier.size(50.dp), container = ParentColors.Accent)
                        Text(detail.device.deviceName, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    }
                    val status = detail.status
                    if (status == null) {
                        Text("Data waktu layar atau jadwal belum tersedia", color = ParentColors.OnNightMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Waktu layar hari ini", style = MaterialTheme.typography.titleSmall)
                            Text(formatDuration(status.usedSeconds, longUnits = true), style = MaterialTheme.typography.headlineMedium)
                            status.remainingLabel?.let {
                                Text("Tersisa $it", color = ParentColors.OnNightMuted,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                SectionLabel("Pengaturan anak", Modifier.padding(top = 8.dp))
                FeatureRow(ImageVector.vectorResource(R.drawable.ic_app_grid), "Aplikasi yang diizinkan", "${detail.apps.count { it.isEnabled }} aktif dari ${detail.apps.size} aplikasi", onOpenWhitelist, container = ParentColors.Butter)
                val scheduleLabel = when {
                    !detail.rulesAvailable -> "Jadwal belum tersedia"
                    detail.rules.isEmpty() -> "Belum ada jadwal yang diatur"
                    else -> "${detail.rules.size} hari memiliki aturan"
                }
                FeatureRow(Icons.Default.DateRange, "Jadwal & waktu layar", scheduleLabel, onOpenScreenTime, container = ParentColors.Sky)
                FeatureRow(Icons.Default.Lock, "Kontrol jarak jauh", "Kunci HP, kirim pesan, atau tambah waktu", onOpenRemote, container = ParentColors.Mint)
                FeatureRow(Icons.Default.Star, "Misi & hadiah", "Atur kegiatan dan berikan bintang", onOpenMissions, container = ParentColors.Butter)
                ParentCard {
                    Text("Ringkasan aplikasi hari ini", style = MaterialTheme.typography.titleMedium)
                    if (detail.today?.apps.isNullOrEmpty()) Text("Aktivitas akan muncul setelah HP anak menyinkronkan pemakaian.", color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                    detail.today?.apps.orEmpty().take(3).forEach { app ->
                        val name = app.appName ?: app.packageName
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIconBadge(name, detail.icons[app.packageName], Modifier.size(40.dp))
                            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text(formatDuration(app.seconds), style = MaterialTheme.typography.titleSmall, color = ParentColors.Primary)
                        }
                    }
                    ParentButton(onClick = onOpenReport, tone = ButtonTone.Soft, compact = true, modifier = Modifier.fillMaxWidth()) { Text("Lihat laporan lengkap") }
                }

            }
        }
    }
}
