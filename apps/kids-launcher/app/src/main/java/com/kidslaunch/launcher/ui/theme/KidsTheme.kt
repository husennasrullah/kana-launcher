package com.kidslaunch.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.kidslaunch.shared.brand.BrandColors

internal data class KidsPalette(
    val Dark: Boolean,
    val Background: Color,
    val BackdropBottom: Color,
    val RestBackground: Color,
    val Terrain: Color,
    val TextPrimary: Color,
    val TextMuted: Color,
    val TileBg: Color,
    val KeyBg: Color,
    val TimeBg: Color,
    val FieldBorder: Color,
    val Red: Color,
) {
    val Primary = BrandColors.Orange
    val OnPrimary = BrandColors.Navy
}

private val NightPalette = KidsPalette(
    Dark = true,
    Background = Color(0xFF172A42),
    BackdropBottom = Color(0xFF12243B),
    RestBackground = Color(0xFF243957),
    Terrain = Color(0xA6263C56),
    TextPrimary = BrandColors.Cream,
    TextMuted = Color(0xFFDCE7F8),
    TileBg = Color(0xFF263C56),
    KeyBg = Color(0xFF3B5270),
    TimeBg = Color(0xFF263C56),
    FieldBorder = Color(0xFF9DB8E6),
    Red = Color(0xFFFFD0D6),
)

private val DayPalette = KidsPalette(
    Dark = false,
    Background = Color(0xFFFFF7EB),
    BackdropBottom = Color(0xFFFAF0E2),
    RestBackground = Color(0xFFF7EADB),
    Terrain = Color(0xFFF3E3CC),
    TextPrimary = BrandColors.Navy,
    TextMuted = Color(0xFF536277),
    TileBg = Color(0xFFFFFCF6),
    KeyBg = Color(0xFFF1E5D5),
    TimeBg = Color(0xFFFCEBD5),
    FieldBorder = Color(0xFF887A69),
    Red = Color(0xFF9E354A),
)

private val LocalKidsColors = staticCompositionLocalOf { NightPalette }
internal val KidsColors: KidsPalette
    @Composable get() = LocalKidsColors.current

private val NightScheme = darkColorScheme(
    primary = NightPalette.Primary,
    onPrimary = NightPalette.OnPrimary,
    secondary = NightPalette.TextPrimary,
    onSecondary = NightPalette.OnPrimary,
    tertiary = NightPalette.TextPrimary,
    background = NightPalette.Background,
    onBackground = NightPalette.TextPrimary,
    surface = NightPalette.TileBg,
    onSurface = NightPalette.TextPrimary,
    error = NightPalette.Red,
)

private val DayScheme = lightColorScheme(
    primary = BrandColors.OrangeInk,
    onPrimary = Color.White,
    secondary = BrandColors.Navy,
    onSecondary = Color.White,
    tertiary = BrandColors.Navy,
    background = DayPalette.Background,
    onBackground = DayPalette.TextPrimary,
    surface = DayPalette.TileBg,
    onSurface = DayPalette.TextPrimary,
    surfaceVariant = DayPalette.KeyBg,
    onSurfaceVariant = DayPalette.TextMuted,
    surfaceContainer = DayPalette.TileBg,
    surfaceContainerHigh = DayPalette.TimeBg,
    outline = DayPalette.FieldBorder,
    error = DayPalette.Red,
)

@Composable
fun KidsTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalKidsColors provides if (dark) NightPalette else DayPalette) {
        MaterialTheme(
            colorScheme = if (dark) NightScheme else DayScheme,
            typography = KidsTypography,
            shapes = KidsShapes,
            content = content,
        )
    }
}
