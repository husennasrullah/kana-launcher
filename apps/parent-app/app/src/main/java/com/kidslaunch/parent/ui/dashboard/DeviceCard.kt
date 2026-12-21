package com.kidslaunch.parent.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.repository.DeviceOverview
import com.kidslaunch.parent.domain.*
import com.kidslaunch.parent.ui.common.InitialBadge
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.Instant

@Composable
fun progressColor(fraction: Float): Color = when {
    fraction >= 1f -> ParentColors.Red
    fraction >= 0.75f -> ParentColors.Yellow
    else -> ParentColors.Accent
}

@Composable
fun DeviceCard(overview: DeviceOverview, now: Instant, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), color = ParentColors.Soft, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InitialBadge(overview.device.deviceName)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(overview.device.deviceName, style = MaterialTheme.typography.titleMedium)
                    Text("Sinkron ${timeAgo(parseInstant(overview.device.lastSeenAt), now)}", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                }
                Surface(shape = CircleShape, color = Color.White) {
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Lihat detail", tint = ParentColors.TextDark, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Box(Modifier.padding(16.dp)) {
                    overview.status?.let { ScreenTimeProgress(it) }
                        ?: Text("Data pemakaian belum tersedia", color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, null, tint = ParentColors.Primary, modifier = Modifier.size(16.dp))
                Text(overview.topApp?.let { "Paling lama hari ini · ${it.appName ?: it.packageName} · ${formatDuration(it.seconds)}" }
                    ?: "Belum ada aktivitas tercatat hari ini", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            }
        }
    }
}

@Composable
fun ScreenTimeProgress(status: ScreenTimeStatus, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("WAKTU LAYAR HARI INI", style = MaterialTheme.typography.labelSmall, color = ParentColors.TextMuted)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatDuration(status.usedSeconds), style = MaterialTheme.typography.headlineMedium)
                Text("Terpakai", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            }
            status.remainingSeconds?.let { remaining ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(formatDuration(remaining), style = MaterialTheme.typography.headlineMedium, color = if (status.exhausted) ParentColors.Red else ParentColors.Primary)
                    Text("Tersisa", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                }
            }
        }
        val limit = status.limitMinutes
        if (limit == null) {
            Text("Belum ada batas harian", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        } else {
            LinearProgressIndicator(progress = { status.fraction.coerceIn(0f, 1f) }, color = progressColor(status.fraction),
                trackColor = ParentColors.Soft, modifier = Modifier.fillMaxWidth().height(6.dp), gapSize = 0.dp, drawStopIndicator = {})
            Text(if (status.exhausted) "Batas hari ini tercapai" else "Batas harian ${formatDuration(limit * 60L)}",
                style = MaterialTheme.typography.bodySmall, color = if (status.exhausted) ParentColors.Red else ParentColors.TextMuted)
        }
    }
}
