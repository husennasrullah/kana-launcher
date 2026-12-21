package com.kidslaunch.launcher.ui.theme

import androidx.compose.ui.text.font.FontWeight
import com.kidslaunch.shared.brand.BrandFont
import com.kidslaunch.shared.brand.BrandTypography
import com.kidslaunch.shared.brand.brandTextStyle

val NunitoFamily = BrandFont
val KidsTypography = BrandTypography.copy(
    headlineLarge = brandTextStyle(34, 42, FontWeight.ExtraBold),
    headlineMedium = brandTextStyle(28, 36, FontWeight.Bold),
    headlineSmall = brandTextStyle(24, 32, FontWeight.Bold),
    titleLarge = brandTextStyle(22, 28, FontWeight.Bold),
    titleMedium = brandTextStyle(18, 24, FontWeight.SemiBold),
    titleSmall = brandTextStyle(16, 22, FontWeight.SemiBold),
    bodyLarge = brandTextStyle(18, 26), bodyMedium = brandTextStyle(16, 24), bodySmall = brandTextStyle(14, 20),
    labelLarge = brandTextStyle(18, 24, FontWeight.Bold),
    labelMedium = brandTextStyle(14, 20, FontWeight.SemiBold), labelSmall = brandTextStyle(12, 18, FontWeight.SemiBold),
)
