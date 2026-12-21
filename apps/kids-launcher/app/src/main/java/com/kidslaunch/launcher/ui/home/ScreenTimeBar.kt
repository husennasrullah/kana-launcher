package com.kidslaunch.launcher.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

fun ScreenTimeLevel.color() = when(this) {
    ScreenTimeLevel.GREEN -> Color(0xFF9CE0C4)
    ScreenTimeLevel.YELLOW -> Color(0xFFFFD77C)
    ScreenTimeLevel.RED -> Color(0xFFFFABAD)
}

@Composable
fun ScreenTimeBar(state: ScreenTimeState.Active, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(state.remainingFraction.coerceIn(0f,1f), tween(600), label = "fraction")
    val color by animateColorAsState(state.level.color(), tween(600), label = "color")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(KidsColors.TileBg).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Waktu bermainmu", style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted, modifier = Modifier.weight(1f))
            Text(Formatters.minutes(state.remainingMinutes), style = MaterialTheme.typography.titleMedium, color = color)
        }
        Box(Modifier.padding(top=12.dp).fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha=.13f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(50)).background(color))
        }
    }
}
