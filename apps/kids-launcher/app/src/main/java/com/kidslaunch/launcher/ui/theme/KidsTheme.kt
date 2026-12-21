package com.kidslaunch.launcher.ui.theme

import com.kidslaunch.shared.brand.BrandColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object KidsColors {
    val Background = BrandColors.Navy
    val Primary = BrandColors.Orange
    val Secondary = BrandColors.Cream
    val Accent = BrandColors.Cream
    val OnPrimary = BrandColors.Navy
    val TextDark = BrandColors.Cream
    val TextMuted = BrandColors.OnNightMuted

    val TileBg = BrandColors.NavySurface
    val KeyBg = BrandColors.NavyRaised

    // Progress screen time
    val Green = Color(0xFF6BCB77)
    val Yellow = Color(0xFFFFC145)
    val Red = Color(0xFFFFB4BE)

    // Layar tidur
    val NightTop = BrandColors.Navy
    val NightBottom = BrandColors.NavySurface
}

private val KidsColorScheme = darkColorScheme(
    primary = KidsColors.Primary,
    onPrimary = KidsColors.OnPrimary,
    secondary = KidsColors.Secondary,
    onSecondary = KidsColors.OnPrimary,
    tertiary = KidsColors.Accent,
    background = KidsColors.Background,
    onBackground = KidsColors.TextDark,
    surface = KidsColors.TileBg,
    onSurface = KidsColors.TextDark,
    error = KidsColors.Red,
)

@Composable
fun KidsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KidsColorScheme,
        typography = KidsTypography,
        shapes = KidsShapes,
        content = content,
    )
}
