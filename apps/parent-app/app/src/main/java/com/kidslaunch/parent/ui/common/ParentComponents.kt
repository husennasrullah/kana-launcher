package com.kidslaunch.parent.ui.common

import com.kidslaunch.shared.brand.BrandButton as Button
import com.kidslaunch.shared.brand.BrandShapes
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.kidslaunch.parent.R
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.parent.ui.theme.ParentColors

/** Insets are owned by the destination Scaffold; the navigation host consumes its own bottom inset. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentTopBar(title: String, onBack: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        navigationIcon = { if (onBack != null) IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
        } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = ParentColors.Background),
    )
}

@Composable
fun ParentCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = BrandShapes.large, color = Color.White,
        border = BorderStroke(1.dp, ParentColors.Border)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun IconBadge(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = ParentColors.Primary) {
    Surface(modifier.size(48.dp), shape = RoundedCornerShape(16.dp), color = tint.copy(alpha = .09f)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(24.dp), tint = tint) }
    }
}

@Composable
fun InitialBadge(name: String, modifier: Modifier = Modifier) {
    Surface(modifier.size(48.dp), shape = androidx.compose.foundation.shape.CircleShape, color = ParentColors.Tint) {
        Box(contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase().ifEmpty { "A" }, style = MaterialTheme.typography.titleLarge, color = ParentColors.Primary)
        }
    }
}

@Composable
fun SectionIntro(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = ParentColors.TextMuted)
    }
}

@Composable
fun EmptyPanel(title: String, description: String, icon: ImageVector = Icons.Default.Phone,
    actionLabel: String? = null, onAction: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        IconBadge(icon, Modifier.size(64.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(description, color = ParentColors.TextMuted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) Button(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(actionLabel) }
    }
}

@Composable
fun FeatureRow(icon: ImageVector, title: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), color = ParentColors.Soft,
        shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, ParentColors.Border)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconBadge(icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
            }
            Icon(Icons.Default.KeyboardArrowRight, null, tint = ParentColors.TextMuted)
        }
    }
}

@Composable
fun FamilyBanner(title: String, description: String, illustrated: Boolean = false) {
    Surface(color = ParentColors.Tint, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints {
            val compact = maxWidth < 340.dp
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("UNTUK KELUARGAMU", style = MaterialTheme.typography.labelSmall,
                        color = ParentColors.Primary, letterSpacing = if (compact) .5.sp else 1.sp)
                    Text(title, style = if (compact && illustrated) MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 27.sp) else MaterialTheme.typography.headlineSmall,
                        color = ParentColors.TextDark)
                    Text(description, style = MaterialTheme.typography.bodyMedium, color = ParentColors.TextMuted)
                }
                if (illustrated) {
                    Spacer(Modifier.width(6.dp))
                    Image(painterResource(R.drawable.family_reading_orange), contentDescription = null,
                        contentScale = ContentScale.Fit, modifier = Modifier.width(if (compact) 80.dp else 140.dp).height(156.dp))
                }
            }
        }
    }
}

@Composable
fun UpgradePanel(title: String, description: String, onUpgrade: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        FamilyBanner(title, description)
        ParentCard {
            Text("Lebih dekat, meski berjauhan", style = MaterialTheme.typography.titleMedium)
            listOf("Kunci dan buka HP dari jarak jauh", "Kirim pesan langsung ke layar anak", "Tambah waktu saat dibutuhkan", "Laporan pemakaian hingga 30 hari").forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Check, null, Modifier.size(20.dp), tint = ParentColors.Primary)
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text("Premium · Rp29.000 / 30 hari", style = MaterialTheme.typography.titleMedium, color = ParentColors.Primary)
            Button(onClick = onUpgrade, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Jelajahi paket") }
            Text("Pilih paket yang sesuai dengan kebutuhan keluarga.", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
        }
    }
}
