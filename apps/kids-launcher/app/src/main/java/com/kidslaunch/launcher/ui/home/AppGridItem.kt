package com.kidslaunch.launcher.ui.home

import com.kidslaunch.shared.brand.BrandColors
import com.kidslaunch.shared.brand.BrandShapes
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kidslaunch.launcher.ui.theme.KidsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Satu tile app: ikon 96dp (PackageManager, fallback URL dari server via Coil), label, ripple saat ditekan. */
@Composable
fun AppGridItem(
    appName: String,
    packageName: String,
    iconUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    limitReached: Boolean = false,
) {
    Column(
        modifier = modifier
            .shadow(3.dp, BrandShapes.large)
            .clip(BrandShapes.large)
            .background(KidsColors.TileBg)
            .clickable(onClick = onClick)
            .padding(vertical = 24.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppIcon(appName, packageName, iconUrl, 96.dp, Modifier.alpha(if (limitReached) 0.4f else 1f))
        Text(
            text = appName,
            style = MaterialTheme.typography.titleMedium,
            color = KidsColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (limitReached) {
            Text("Besok lagi ya", style = MaterialTheme.typography.labelMedium,
                color = KidsColors.TextPrimary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun AppIcon(appName: String, packageName: String, iconUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName) {
        icon = withContext(Dispatchers.IO) { loadInstalledIcon(context, packageName) }
    }
    Box(modifier.size(size).clip(RoundedCornerShape(size / 4)), contentAlignment = Alignment.Center) {
        val bitmap = icon
        when {
            bitmap != null -> Image(bitmap, contentDescription = null, modifier = Modifier.size(size), contentScale = ContentScale.Fit)
            !iconUrl.isNullOrBlank() -> AsyncImage(iconUrl, contentDescription = null, modifier = Modifier.size(size))
            else -> Box(Modifier.size(size).background(BrandColors.Cream), contentAlignment = Alignment.Center) {
                Text(appName.take(1).uppercase(), color = BrandColors.Navy,
                    style = if (size < 60.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineLarge)
            }
        }
    }
}

/** null bila app belum terpasang di device ini. */
private fun loadInstalledIcon(context: Context, packageName: String): ImageBitmap? = try {
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val w = drawable.intrinsicWidth.coerceAtLeast(1)
    val h = drawable.intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, w, h)
    drawable.draw(Canvas(bitmap))
    bitmap.asImageBitmap()
} catch (_: PackageManager.NameNotFoundException) {
    null
}
