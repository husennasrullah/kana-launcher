package com.kidslaunch.launcher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.Formatters
import com.kidslaunch.launcher.domain.ScreenTimeLevel
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.theme.KidsColors

private fun ScreenTimeLevel.color(dark: Boolean) = when (this) {
    ScreenTimeLevel.GREEN -> if (dark) Color(0xFF9CE0C4) else Color(0xFF1D6644)
    ScreenTimeLevel.YELLOW -> if (dark) Color(0xFFFFD77C) else Color(0xFF845211)
    ScreenTimeLevel.RED -> if (dark) Color(0xFFFFABAD) else Color(0xFFA23549)
}

@Composable
fun ScreenTimeBar(state: ScreenTimeState.Active, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(state.remainingFraction.coerceIn(0f,1f), tween(600), label = "fraction")
    val color by animateColorAsState(state.level.color(KidsColors.Dark), tween(600), label = "color")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(KidsColors.TimeBg).padding(horizontal = 16.dp, vertical = 11.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Sisa waktu bermain", style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted, modifier = Modifier.weight(1f))
            Text(Formatters.minutes(state.remainingMinutes), style = MaterialTheme.typography.titleMedium, color = color)
        }
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(7.dp).progressSemantics(state.remainingFraction.coerceIn(0f, 1f)).clip(RoundedCornerShape(50)).background(color.copy(alpha=.13f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(50)).background(color))
        }
    }
}
