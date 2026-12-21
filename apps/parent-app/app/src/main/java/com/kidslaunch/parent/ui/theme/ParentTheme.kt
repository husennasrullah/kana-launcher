package com.kidslaunch.parent.ui.theme

import com.kidslaunch.shared.brand.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ParentColors {
    val Accent = BrandColors.Orange
    val Soft = Color(0xFFF6F5F1)
    val Ink = BrandColors.Navy
    val Primary = BrandColors.OrangeInk
    val Secondary = BrandColors.NavySurface
    val Background = BrandColors.Canvas
    val TextDark = BrandColors.Navy
    val TextMuted = BrandColors.Muted
    val Green = Color(0xFF237663)
    val Yellow = Color(0xFF976617)
    val Red = Color(0xFFB74248)
    val Border = BrandColors.Border
    val Tint = BrandColors.Tint
    val Navy = BrandColors.Navy
}

private val scheme = lightColorScheme(
    primary = ParentColors.Ink, onPrimary = Color.White,
    primaryContainer = ParentColors.Tint, onPrimaryContainer = Color(0xFF733200),
    secondary = ParentColors.Secondary, onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0EFEB), onSecondaryContainer = ParentColors.Navy,
    tertiary = ParentColors.Yellow, onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0D7), onTertiaryContainer = Color(0xFF65420A),
    background = ParentColors.Background, onBackground = ParentColors.TextDark,
    surface = Color.White, onSurface = ParentColors.TextDark,
    surfaceVariant = Color(0xFFF3F2EE), onSurfaceVariant = ParentColors.TextMuted,
    surfaceContainer = Color.White, surfaceContainerLow = Color.White,
    surfaceContainerHighest = Color(0xFFF3F2EE), surfaceContainerHigh = Color(0xFFF6F5F1),
    surfaceContainerLowest = Color.White, surfaceDim = ParentColors.Background,
    surfaceBright = Color.White, surfaceTint = ParentColors.Accent,
    outline = Color(0xFF8F8C84), outlineVariant = ParentColors.Border,
    error = ParentColors.Red, onError = Color.White,
    errorContainer = Color(0xFFFFEBED), onErrorContainer = Color(0xFF78232A),
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = BrandFont, fontSize = size.sp, lineHeight = line.sp,
    fontWeight = weight, letterSpacing = 0.sp,
)
private val typography = BrandTypography.copy(
    headlineLarge = type(32, 40, FontWeight.Bold),
    headlineMedium = type(28, 36, FontWeight.Bold),
    headlineSmall = type(24, 32, FontWeight.Bold),
    titleLarge = type(22, 30, FontWeight.Bold),
    titleMedium = type(17, 25, FontWeight.SemiBold),
    titleSmall = type(15, 22, FontWeight.SemiBold),
    bodyLarge = type(16, 25), bodyMedium = type(14, 22), bodySmall = type(12, 18),
    labelLarge = type(14, 20, FontWeight.SemiBold),
    labelMedium = type(12, 18, FontWeight.SemiBold), labelSmall = type(11, 16, FontWeight.Medium),
)

@Composable
fun ParentTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme, typography = typography,
        shapes = BrandShapes,
        content = content,
    )
}
