package com.kidslaunch.parent.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.theme.ParentColors

@Composable
fun ParentSurface(
    modifier: Modifier = Modifier,
    color: Color = ParentColors.Card,
    shape: Shape = MaterialTheme.shapes.large,
    brush: Brush? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.shadow(3.dp, shape, ambientColor = ParentColors.Ink.copy(alpha = .12f),
            spotColor = ParentColors.Ink.copy(alpha = .12f))
            .clip(shape)
            .then(when {
                brush != null -> Modifier.background(brush)
                color == ParentColors.Night -> Modifier.orbitBackground(night = true)
                else -> Modifier.background(color)
            })
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier),
        propagateMinConstraints = true,
        content = content,
    )
}

enum class ButtonTone(val container: Color, val content: Color) {
    Primary(ParentColors.Accent, ParentColors.Ink),
    Dark(ParentColors.Night, ParentColors.Cream),
    Soft(ParentColors.Peach, ParentColors.Ink),
    Light(ParentColors.Card, ParentColors.Ink),
    Danger(ParentColors.Rose, ParentColors.Red),
}

@Composable
fun ParentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: ButtonTone = ButtonTone.Primary,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    // Nonaktif: kertas abu hangat dengan teks redup yang tetap terbaca, bukan sekadar pudar.
    ParentSurface(
        modifier, color = if (enabled) tone.container else ParentColors.Soft,
        brush = if (tone == ButtonTone.Primary && enabled) Brush.verticalGradient(listOf(ParentColors.AccentLight, ParentColors.Accent)) else null,
        shape = RoundedCornerShape(18.dp),
        borderColor = when {
            !enabled -> ParentColors.Border
            tone == ButtonTone.Soft -> ParentColors.AccentLight
            else -> null
        },
        onClick = onClick, enabled = enabled,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) tone.content else ParentColors.TextMuted,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(fontSize = if (compact) 14.sp else 15.sp),
        ) {
            Row(
                Modifier.align(Alignment.Center).heightIn(min = if (compact) 44.dp else 48.dp)
                    .padding(horizontal = if (compact) 16.dp else 22.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically, content = content,
            )
        }
    }
}

/** Spinner kecil yang mengikuti warna isi tombol. */
@Composable
fun ButtonSpinner() = CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp, color = LocalContentColor.current)

// ---------------------------------------------------------------------------------------------
// Kerangka layar
// ---------------------------------------------------------------------------------------------

/** Insets are owned by the destination Scaffold; the navigation host consumes its own bottom inset. */
@Composable
fun ParentTopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = 60.dp).padding(start = if (onBack == null) 20.dp else 12.dp, end = 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) IconButton(onClick = onBack) {
            ParentSurface(shape = CircleShape) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", Modifier.size(20.dp), tint = ParentColors.Ink)
                }
            }
        }
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = modifier.semantics { heading() })
}

@Composable
fun SectionIntro(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(description, style = MaterialTheme.typography.bodyMedium, color = ParentColors.TextMuted)
    }
}

// ---------------------------------------------------------------------------------------------
// Kartu
// ---------------------------------------------------------------------------------------------

@Composable
fun ParentCard(
    modifier: Modifier = Modifier,
    color: Color = ParentColors.Card,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    ParentSurface(modifier.fillMaxWidth(), color = color, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(contentPadding), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** Blok navy malam untuk angka atau pesan terpenting di layar. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    ParentSurface(modifier.fillMaxWidth(), color = ParentColors.Night, onClick = onClick) {
        CompositionLocalProvider(LocalContentColor provides ParentColors.Cream) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, container: Color = ParentColors.Peach, content: Color = ParentColors.Ink) {
    Surface(modifier, shape = CircleShape, color = container) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = ParentColors.Ink, container: Color = ParentColors.Peach) {
    Surface(modifier.size(48.dp), shape = MaterialTheme.shapes.small, color = container) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.fillMaxSize(.52f), tint = tint) }
    }
}

@Composable
fun InitialBadge(name: String, modifier: Modifier = Modifier, container: Color = ParentColors.Peach, content: Color = ParentColors.Ink) {
    Surface(modifier.size(48.dp), shape = CircleShape, color = container) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifEmpty { "A" }, color = content,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = (maxWidth.value * .44f).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black))
        }
    }
}

/** Ikon asli kiriman HP anak; huruf awal bila belum ada atau rusak. */
@Composable
fun AppIconBadge(name: String, icon: String?, modifier: Modifier = Modifier) {
    val bitmap = remember(icon) {
        icon?.let {
            runCatching {
                val bytes = android.util.Base64.decode(it, android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.size(44.dp).clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        if (bitmap == null) {
            Box(Modifier.fillMaxSize().background(ParentColors.Sky), contentAlignment = Alignment.Center) {
                Text(name.trim().take(1).uppercase().ifEmpty { "A" }, style = MaterialTheme.typography.titleSmall)
            }
        } else {
            Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
fun EmptyPanel(title: String, description: String, @androidx.annotation.DrawableRes illustration: Int,
    actionLabel: String? = null, onAction: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Image(
            painter = painterResource(illustration), contentDescription = null,
            modifier = Modifier.widthIn(max = 264.dp).fillMaxWidth().aspectRatio(1.5f),
            contentScale = ContentScale.Fit,
        )
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(description, color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) ParentButton(onClick = onAction, modifier = Modifier.padding(top = 6.dp)) { Text(actionLabel) }
    }
}

/** Baris navigasi berwarna; [container] memberi tiap fitur nada sendiri. */
@Composable
fun FeatureRow(icon: ImageVector, title: String, description: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, container: Color = ParentColors.Peach) {
    ParentSurface(modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(icon, Modifier.size(44.dp), container = container)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = ParentColors.TextMuted)
        }
    }
}

@Composable
fun FamilyBanner(title: String, description: String, illustrated: Boolean = false) {
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = ParentColors.Cream, style = MaterialTheme.typography.titleLarge)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = ParentColors.OnNightMuted)
            }
            if (illustrated) {
                Image(painterResource(R.drawable.family_reading_orange), contentDescription = null,
                    contentScale = ContentScale.Fit, modifier = Modifier.size(92.dp))
            }
        }
    }
}

@Composable
fun UpgradePanel(title: String, description: String, onUpgrade: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        FamilyBanner(title, description)
        ParentCard {
            Text("Lebih dekat, meski berjauhan", style = MaterialTheme.typography.titleLarge)
            listOf("Kunci dan buka HP dari jarak jauh", "Kirim pesan langsung ke layar anak", "Tambah waktu saat dibutuhkan", "Laporan pemakaian hingga 30 hari").forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = ParentColors.Mint) {
                        Icon(Icons.Default.Check, null, Modifier.padding(4.dp).size(16.dp), tint = ParentColors.Green)
                    }
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            ParentButton(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) { Text("Lihat paket dan harga") }
            Text("Pilih paket yang sesuai dengan kebutuhan keluarga.", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }
    }
}

/** Warna kolom isian: putih di atas kertas, fokus oranye tua. */
@Composable
fun parentFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, disabledContainerColor = ParentColors.Soft,
    focusedBorderColor = ParentColors.Primary, unfocusedBorderColor = ParentColors.Border,
    focusedLabelColor = ParentColors.Primary, cursorColor = ParentColors.Primary,
)

/** Tombol sekunder dengan permukaan terang. */
@Composable
fun ParentOutlinedButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    tone: ButtonTone = ButtonTone.Light, content: @Composable RowScope.() -> Unit) =
    ParentButton(onClick, modifier, enabled, tone, compact = false, content = content)
