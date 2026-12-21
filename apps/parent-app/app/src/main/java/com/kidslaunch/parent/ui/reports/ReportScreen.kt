package com.kidslaunch.parent.ui.reports

import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ArrowDropDown
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.platform.LocalFontFamilyResolver
import com.kidslaunch.shared.brand.BrandFont
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.UsageDayDto
import com.kidslaunch.parent.domain.ReportRange
import com.kidslaunch.parent.domain.aggregateApps
import com.kidslaunch.parent.domain.formatDuration
import com.kidslaunch.parent.domain.isRangeAllowed
import com.kidslaunch.parent.domain.minutesOf
import com.kidslaunch.parent.domain.shortDate
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries

/**
 * [onBack] null = dipakai sebagai tab (tanpa tombol kembali).
 * [onUpgrade] membuka layar langganan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    state: ReportUiState,
    noDevice: Boolean,
    onBack: (() -> Unit)?,
    onSelectRange: (ReportRange) -> Unit,
    onSelectDevice: (String) -> Unit,
    onUpgrade: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = {
            ParentTopBar(state.deviceName?.let { "Laporan · $it" } ?: "Laporan", onBack)
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                noDevice -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("Belum ada device. Pasangkan HP anak dulu untuk melihat laporan.", textAlign = TextAlign.Center, color = ParentColors.TextMuted)
                }
                else -> {
                    if (onBack == null && state.devices.size > 1) {
                        var expanded by remember { mutableStateOf(false) }
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            OutlinedButton(onClick = { expanded = true }) {
                                Text(state.deviceName ?: "Pilih perangkat")
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                state.devices.forEach { device ->
                                    DropdownMenuItem(text = { Text(device.deviceName) }, onClick = {
                                        expanded = false
                                        onSelectDevice(device.id)
                                    })
                                }
                            }
                        }
                    }
                    Text("Riwayat lebih panjang tersedia di Premium dan Family.", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportRange.entries.forEach { r ->
                            val allowed = isRangeAllowed(r, state.tier)
                            FilterChip(
                                selected = state.range == r,
                                onClick = { onSelectRange(r) },
                                label = { Text(r.label) },
                                trailingIcon = { if (!allowed) Icon(Icons.Default.Lock, "Perlu paket berbayar", modifier = Modifier.height(14.dp)) },
                            )
                        }
                    }
                    when {
                        state.loading -> FullScreenLoading()
                        state.paywall -> Paywall(state.error, onUpgrade)
                        state.summary == null -> ErrorState(state.error ?: "Gagal memuat laporan", onRetry)
                        else -> ReportContent(state.summary.days, state.summary.totalSeconds, state.range)
                    }
                }
            }
        }
    }
}

@Composable
private fun Paywall(serverMessage: String?, onUpgrade: () -> Unit) {
    UpgradePanel("Kenali pola, bangun kebiasaan", serverMessage ?: "Gratis mencakup hari ini. Premium menyediakan riwayat 30 hari, Family hingga 90 hari.", onUpgrade)
}

@Composable
private fun ReportContent(days: List<UsageDayDto>, totalSeconds: Long, range: ReportRange) {
    val apps = aggregateApps(days)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ParentCard {
            Text("TOTAL WAKTU LAYAR", style = MaterialTheme.typography.labelSmall, color = ParentColors.TextMuted)
            Text(formatDuration(totalSeconds), style = MaterialTheme.typography.headlineLarge, color = ParentColors.Primary)
            Text("Pemakaian pada periode yang dipilih", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }

        if (totalSeconds == 0L) {
            EmptyPanel("Belum ada aktivitas tercatat", "Laporan akan terisi setelah HP anak menyinkronkan data pemakaian.", icon = Icons.Default.DateRange)
            return@Column
        }

        // Rentang 1 hari → batang per app; rentang lebih panjang → batang per hari
        if (range == ReportRange.Day) {
            val top = apps.take(6)
            UsageBarChart(
                labels = top.map { (it.appName ?: it.packageName.substringAfterLast('.')).take(8) },
                minutes = top.map { minutesOf(it.seconds) },
            )
            Text("Menit per app", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        } else {
            UsageBarChart(
                labels = days.map { shortDate(it.date) },
                minutes = days.map { minutesOf(it.totalSeconds) },
            )
            Text("Menit per hari", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }

        Text("Rincian per app", style = MaterialTheme.typography.titleMedium)
        apps.forEach { app ->
            ParentCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(app.appName ?: app.packageName, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text(formatDuration(app.seconds), color = ParentColors.Primary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun UsageBarChart(labels: List<String>, minutes: List<Float>) {
    val axisTypeface = LocalFontFamilyResolver.current.resolve(BrandFont).value as android.graphics.Typeface
    val producer = remember { CartesianChartModelProducer() }
    LaunchedEffect(labels, minutes) {
        producer.runTransaction { columnSeries { series(minutes) } }
    }
    val formatter = remember(labels) {
        CartesianValueFormatter { _, x, _ -> labels.getOrElse(x.toInt()) { "" } }
    }
    ProvideVicoTheme(rememberM3VicoTheme(columnCartesianLayerColors = listOf(ParentColors.Accent))) {
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(label = rememberAxisLabelComponent(typeface = axisTypeface)),
            bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = formatter, label = rememberAxisLabelComponent(typeface = axisTypeface)),
        ),
        modelProducer = producer,
        modifier = Modifier.fillMaxWidth().height(220.dp),
    )
    }
}
