package com.kidslaunch.parent.ui.theme

import com.kidslaunch.shared.brand.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ParentColors {
    val Paper = Color(0xFFFBF6F5)
    val Card = Color(0xFFFFFCFC)
    val Night = Color(0xFF162D44)
    val NightRaised = Color(0xFF38506A)
    val Cream = Color(0xFFFFFCFE)
    val OnNightMuted = Color(0xFFD7E0EC)

    val Accent = Color(0xFFFF920D)
    val AccentLight = Color(0xFFFFAA32)
    val Peach = Color(0xFFFFEEDC)
    val Sky = Color(0xFFE3EAFE)
    val Mint = Color(0xFFD8F2E6)
    val Rose = Color(0xFFFFE4E4)
    val Butter = Color(0xFFFFEAC6)

    val Ink = Color(0xFF102742)
    val TextDark = Ink
    val TextMuted = Color(0xFF4E5E77)
    val Primary = Color(0xFFB94700)

    val Green = Color(0xFF008854)
    val Yellow = Color(0xFF8F5E0F)
    val Red = Color(0xFFB61F28)

    val Background = Paper
    val Soft = Color(0xFFF6ECE9)
    val Tint = Peach
    val Border = Color(0xFFEADFE0)
    val Secondary = NightRaised
    val Navy = Night
}

private val scheme = lightColorScheme(
    primary = ParentColors.Ink, onPrimary = ParentColors.Cream,
    primaryContainer = ParentColors.Peach, onPrimaryContainer = Color(0xFF6B2E00),
    secondary = ParentColors.NightRaised, onSecondary = Color.White,
    secondaryContainer = ParentColors.Sky, onSecondaryContainer = ParentColors.Ink,
    tertiary = ParentColors.Yellow, onTertiary = Color.White,
    tertiaryContainer = ParentColors.Butter, onTertiaryContainer = Color(0xFF5C3B05),
    background = ParentColors.Paper, onBackground = ParentColors.Ink,
    surface = ParentColors.Paper, onSurface = ParentColors.Ink,
    surfaceVariant = ParentColors.Soft, onSurfaceVariant = ParentColors.TextMuted,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = ParentColors.Paper,
    surfaceContainerHighest = ParentColors.Soft,
    surfaceDim = ParentColors.Soft, surfaceBright = Color.White, surfaceTint = Color.Transparent,
    outline = Color(0xFF877782), outlineVariant = ParentColors.Border,
    error = ParentColors.Red, onError = Color.White,
    errorContainer = ParentColors.Rose, onErrorContainer = Color(0xFF6E1C22),
    inverseSurface = ParentColors.Night, inverseOnSurface = ParentColors.Cream, inversePrimary = ParentColors.Accent,
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) = TextStyle(
    fontFamily = BrandFont, fontSize = size.sp, lineHeight = line.sp,
    fontWeight = weight, letterSpacing = tracking.sp,
)

private val typography = BrandTypography.copy(
    displaySmall = type(32, 37, FontWeight.Black, -1.2f),
    headlineLarge = type(30, 34, FontWeight.Black, -1f),
    headlineMedium = type(27, 31, FontWeight.Black, -.8f),
    headlineSmall = type(22, 26, FontWeight.Black, -.6f),
    titleLarge = type(20, 24, FontWeight.ExtraBold, -.35f),
    titleMedium = type(16, 20, FontWeight.ExtraBold, -.15f),
    titleSmall = type(14, 18, FontWeight.ExtraBold),
    bodyLarge = type(15, 22), bodyMedium = type(14, 20), bodySmall = type(13, 17),
    labelLarge = type(14, 19, FontWeight.ExtraBold),
    labelMedium = type(13, 18, FontWeight.Bold), labelSmall = type(12, 15, FontWeight.ExtraBold),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(26.dp), extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun ParentTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
}
