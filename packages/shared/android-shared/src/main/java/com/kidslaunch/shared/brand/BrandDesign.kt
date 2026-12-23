package com.kidslaunch.shared.brand

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.shared.R

object BrandColors {
    val Orange = Color(0xFFFF890A)
    val OrangeInk = Color(0xFFA84B00)
    val Navy = Color(0xFF243957)
    val NavySurface = Color(0xFF304865)
    val NavyRaised = Color(0xFF3B5270)
    val Cream = Color(0xFFFFF4E5)
    val Canvas = Color(0xFFFFFEFC)
    val Tint = Color(0xFFFFEEDB)
    val Muted = Color(0xFF657184)
    val OnNightMuted = Color(0xFFBFCCDD)
    val Border = Color(0xFFE3E6EB)
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val BrandFont = FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black).map { weight ->
    Font(R.font.brand_nunito, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
})

fun brandTextStyle(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = BrandFont, fontSize = size.sp, lineHeight = lineHeight.sp, fontWeight = weight, letterSpacing = 0.sp,
)

val BrandShapes = Shapes(extraSmall = RoundedCornerShape(16.dp), small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp))

/** One type family for every Material style, with app-specific size overrides. */
private fun TextStyle.branded() = copy(fontFamily = BrandFont)
private val defaultType = Typography()
val BrandTypography = with(defaultType) { Typography(
    displayLarge = displayLarge.branded(), displayMedium = displayMedium.branded(), displaySmall = displaySmall.branded(),
    headlineLarge = headlineLarge.branded(), headlineMedium = headlineMedium.branded(), headlineSmall = headlineSmall.branded(),
    titleLarge = titleLarge.branded(), titleMedium = titleMedium.branded(), titleSmall = titleSmall.branded(),
    bodyLarge = bodyLarge.branded(), bodyMedium = bodyMedium.branded(), bodySmall = bodySmall.branded(),
    labelLarge = labelLarge.branded(), labelMedium = labelMedium.branded(), labelSmall = labelSmall.branded(),
) }

@Composable
fun BrandMark(modifier: Modifier = Modifier, dark: Boolean = false) {
    Surface(modifier.size(46.dp), shape = RoundedCornerShape(16.dp), color = if (dark) Color.White.copy(alpha = .16f) else BrandColors.Tint) {
        Image(painterResource(if (dark) R.drawable.brand_mark_light else R.drawable.brand_mark), contentDescription = null, modifier = Modifier.padding(4.dp))
    }
}

/** Logo + nama app ("Kana Launcher" di HP anak, "Kana Parent" di HP orang tua), dengan keterangan opsional. */
@Composable
fun BrandLockup(appName: String, modifier: Modifier = Modifier, dark: Boolean = false, subtitle: String? = null) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandMark(dark = dark)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(appName, style = brandTextStyle(18, 24, FontWeight.ExtraBold), color = if (dark) BrandColors.Cream else BrandColors.Navy)
            if (subtitle != null) Text(subtitle, style = brandTextStyle(12, 18, FontWeight.SemiBold), color = if (dark) BrandColors.OnNightMuted else BrandColors.Muted)
        }
    }
}

@Composable
fun BrandButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(), contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled, colors = colors,
        shape = BrandShapes.medium, contentPadding = contentPadding, content = content)
}

@Composable
fun BrandOutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(), content: @Composable RowScope.() -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled,
        colors = colors, shape = BrandShapes.medium, content = content)
}
