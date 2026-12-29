package com.kidslaunch.parent.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.theme.ParentColors

@Composable
fun ParentScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier.orbitBackground(),
        containerColor = Color.Transparent,
        contentColor = ParentColors.Ink,
        topBar = topBar,
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        content = content,
    )
}

internal fun Modifier.orbitBackground(night: Boolean = false) = drawWithCache {
    val radius = minOf(size.width * .66f, 300.dp.toPx())
    val center = Offset(size.width + radius * .22f, if (night) 0f else 40.dp.toPx())
    val colors = if (night) listOf(Color(0xFF132840), Color(0xFF244866))
        else listOf(Color(0xFFFFEBD7), ParentColors.Paper, Color(0xFFF4F5FC), ParentColors.Paper)
    val wash = if (night) Brush.linearGradient(colors) else Brush.verticalGradient(colors)
    val line = if (night) Color.White.copy(alpha = .09f) else ParentColors.Accent.copy(alpha = .17f)
    val stroke = Stroke(width = 1.dp.toPx())
    onDrawBehind {
        drawRect(wash)
        for (scale in listOf(.48f, .76f, 1f)) {
            drawCircle(line, radius * scale, center, style = stroke)
        }
        drawCircle(ParentColors.AccentLight.copy(alpha = if (night) .78f else .44f),
            3.dp.toPx(), center + Offset(-.608f * radius, .456f * radius))
        if (!night) {
            val left = Offset(-radius * .54f, size.height * .78f)
            drawCircle(ParentColors.NightRaised.copy(alpha = .055f), radius, left, style = stroke)
            drawCircle(ParentColors.NightRaised.copy(alpha = .035f), radius * .82f, left)
        }
    }
}
