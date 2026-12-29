package com.kidslaunch.parent.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.UsageDayDto
import com.kidslaunch.parent.domain.*
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.SubscriptionTier
import com.kidslaunch.shared.brand.BrandFont
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    var showAllApps by rememberSaveable(state.deviceId, state.range) { mutableStateOf(false) }
    ParentScaffold(
        topBar = {
            ParentTopBar(state.deviceName?.let { "Laporan · $it" } ?: "Laporan", onBack)
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                noDevice -> EmptyPanel(
                    "Laporan aktivitas anak",
                    "Hubungkan HP anak lewat tombol + untuk mulai melihat waktu layar dan aplikasi yang dipakai.",
                    illustration = R.drawable.empty_telescope,
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).wrapContentHeight(),
                )
                else -> {
                    if (onBack == null && state.devices.size > 1) {
                        var expanded by remember { mutableStateOf(false) }
                        Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            ParentButton(onClick = { expanded = true }, tone = ButtonTone.Light, compact = true) {
                                Text(state.deviceName ?: "Pilih HP anak")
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
                    ReportRangeSelector(state.range, state.tier, onSelectRange)
                    when {
                        state.loading -> FullScreenLoading()
                        state.paywall -> Paywall(state.error, onUpgrade)
                        state.summary == null -> ErrorState(state.error ?: "Gagal memuat laporan", onRetry)
                        else -> ReportContent(
                            state.summary.days, state.summary.totalSeconds, state.range, state.icons,
                            showAllApps = showAllApps, onToggleApps = { showAllApps = !showAllApps },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRangeSelector(range: ReportRange, tier: SubscriptionTier?, onSelectRange: (ReportRange) -> Unit) {
    ParentSurface(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), shape = CircleShape) {
        Row(Modifier.fillMaxWidth().selectableGroup().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ReportRange.entries.forEach { option ->
                val active = range == option
                val color = if (active) ParentColors.Cream else ParentColors.Ink
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                        .background(if (active) ParentColors.Night else ParentColors.Card)
                        .selectable(selected = active, onClick = { onSelectRange(option) }, role = Role.Tab)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.label, style = MaterialTheme.typography.titleSmall, color = color, textAlign = TextAlign.Center)
                    if (!isRangeAllowed(option, tier)) {
                        Icon(Icons.Default.Lock, "Perlu paket berbayar", Modifier.size(13.dp), tint = color)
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

private val weekdayFormat = DateTimeFormatter.ofPattern("EEE", Locale.forLanguageTag("id-ID"))

@Composable
private fun ReportContent(
    days: List<UsageDayDto>,
    totalSeconds: Long,
    range: ReportRange,
    icons: Map<String, String>,
    showAllApps: Boolean,
    onToggleApps: () -> Unit,
) {
    val apps = remember(days) { aggregateApps(days) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ParentCard {
            Column {
                Text("Total waktu layar", style = MaterialTheme.typography.titleSmall)
                Text(formatDuration(totalSeconds, longUnits = true), style = MaterialTheme.typography.headlineMedium)
            }
            if (range != ReportRange.Day && days.isNotEmpty() && totalSeconds > 0) {
                Text("Menit per hari", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                UsageBarChart(
                    labels = days.map { day ->
                        if (range == ReportRange.Week) {
                            runCatching { LocalDate.parse(day.date).format(weekdayFormat) }.getOrDefault(shortDate(day.date))
                        } else shortDate(day.date)
                    },
                    minutes = days.map { minutesOf(it.totalSeconds) },
                )
            }
        }

        if (totalSeconds == 0L) {
            EmptyPanel("Belum ada aktivitas tercatat", "Laporan akan terisi setelah HP anak dipakai dan terhubung ke internet.", illustration = R.drawable.empty_report)
            return@Column
        }

        if (apps.isNotEmpty()) {
            SectionLabel("Paling lama dipakai")
            ParentCard {
                val longest = apps.first().seconds
                (if (showAllApps) apps else apps.take(3)).forEach {
                    AppUsageRow(it.appName ?: it.packageName, icons[it.packageName], it.seconds, longest)
                }
            }
            if (apps.size > 3) {
                ParentButton(onClick = onToggleApps, modifier = Modifier.fillMaxWidth(), tone = ButtonTone.Soft) {
                    Text(if (showAllApps) "Tampilkan 3 aplikasi teratas" else "Lihat semua aplikasi")
                    if (!showAllApps) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Panjang batang relatif terhadap aplikasi terlama, jadi perbandingannya langsung terlihat. */
@Composable
private fun AppUsageRow(name: String, icon: String?, seconds: Long, longest: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIconBadge(name, icon, Modifier.size(40.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Text(formatDuration(seconds, longUnits = true), style = MaterialTheme.typography.titleSmall, color = ParentColors.Primary)
            }
            Box(Modifier.fillMaxWidth().height(9.dp).background(ParentColors.Soft, CircleShape)) {
                if (longest > 0 && seconds > 0) {
                    val share = (seconds.toFloat() / longest).coerceIn(.04f, 1f)
                    Box(Modifier.fillMaxWidth(share).fillMaxHeight().background(ParentColors.Accent, CircleShape))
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
            startAxis = VerticalAxis.rememberStart(line = null, tick = null, guideline = rememberAxisGuidelineComponent(fill = fill(ParentColors.Border), shape = com.patrykandpatrick.vico.core.common.shape.Shape.Rectangle), label = rememberAxisLabelComponent(typeface = axisTypeface)),
            bottomAxis = HorizontalAxis.rememberBottom(guideline = null, tick = null, valueFormatter = formatter, label = rememberAxisLabelComponent(typeface = axisTypeface)),
        ),
        modelProducer = producer,
        modifier = Modifier.fillMaxWidth().height(138.dp),
    )
    }
}
