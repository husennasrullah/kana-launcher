package com.kidslaunch.parent.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.repository.DeviceOverview
import com.kidslaunch.parent.domain.*
import com.kidslaunch.parent.ui.common.HeroCard
import com.kidslaunch.parent.ui.common.InitialBadge
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.Instant

@Composable
fun DeviceCard(overview: DeviceOverview, now: Instant, onClick: () -> Unit, modifier: Modifier = Modifier) {
    HeroCard(modifier, onClick = onClick) {
        val lastSeen = parseInstant(overview.device.lastSeenAt)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            InitialBadge(overview.device.deviceName, Modifier.size(50.dp), container = ParentColors.Accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(overview.device.deviceName, style = MaterialTheme.typography.titleLarge)
                val lastActive = if (lastSeen == null) timeAgo(null, now)
                    else "Terakhir aktif ${timeAgo(lastSeen, now).lowercase()}"
                Text(lastActive, style = MaterialTheme.typography.bodySmall, color = ParentColors.OnNightMuted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = ParentColors.Cream, modifier = Modifier.size(22.dp))
        }
        overview.status?.let { ScreenTimeProgress(it) }
            ?: Text("Data waktu layar atau jadwal belum tersedia", color = ParentColors.OnNightMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenTimeProgress(status: ScreenTimeStatus) {
    val limit = status.limitSeconds
    val remainingLabel = status.remainingLabel?.let { "Tersisa $it" }.orEmpty()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Waktu layar hari ini", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatDuration(status.usedSeconds, longUnits = true), style = MaterialTheme.typography.headlineMedium)
            if (limit != null) {
                Text("/ ${formatDuration(limit, longUnits = true)}", Modifier.align(Alignment.Bottom).padding(bottom = 3.dp),
                    color = ParentColors.OnNightMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (limit == null) {
            Text("Tanpa batas harian", style = MaterialTheme.typography.bodySmall, color = ParentColors.OnNightMuted)
        } else {
            val fraction = status.fraction
            val fill = if (status.exhausted) listOf(Color(0xFFFFA196), Color(0xFFFF7D72))
                else listOf(ParentColors.AccentLight, ParentColors.Accent)
            Box(
                Modifier.fillMaxWidth().height(12.dp).background(ParentColors.NightRaised, CircleShape)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        stateDescription = if (status.exhausted) "Batas hari ini tercapai" else remainingLabel
                    },
            ) {
                if (fraction > 0f) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Brush.horizontalGradient(fill), CircleShape))
                }
            }
            Text(if (status.exhausted) "Batas hari ini tercapai" else remainingLabel,
                style = MaterialTheme.typography.bodySmall,
                color = if (status.exhausted) fill.first() else ParentColors.OnNightMuted)
        }
    }
}
