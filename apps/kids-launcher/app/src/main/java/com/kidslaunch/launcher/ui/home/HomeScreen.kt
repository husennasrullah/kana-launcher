package com.kidslaunch.launcher.ui.home

import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import com.kidslaunch.launcher.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.domain.AppCategory
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.components.KidsSkyBackdrop
import com.kidslaunch.launcher.ui.components.PlayIllustration
import com.kidslaunch.launcher.ui.theme.KidsColors

fun gridColumns(appCount: Int): Int = if (appCount <= 6) 2 else 3

fun groupByCategory(apps: List<HomeApp>): List<Pair<AppCategory, List<HomeApp>>> =
    apps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
        .map { (category, list) -> category to list.sortedBy { it.appName.lowercase() } }

private fun AppCategory.tileColor(): Color = when (this) {
    AppCategory.BELAJAR -> Color(0xFF3B5270)
    AppCategory.GAME -> Color(0xFF354F66)
    AppCategory.VIDEO -> Color(0xFF4B4B66)
    AppCategory.MUSIK -> Color(0xFF3B5270)
    AppCategory.KREATIVITAS -> Color(0xFF5B4D57)
    AppCategory.BACA -> Color(0xFF35576A)
    AppCategory.LAINNYA -> Color(0xFF46536B)
}

private fun AppCategory.invitation(): String = when (this) {
    AppCategory.BELAJAR -> "Temukan hal baru"
    AppCategory.GAME -> "Saatnya seru-seruan"
    AppCategory.VIDEO -> "Cerita favoritmu"
    AppCategory.MUSIK -> "Dengar & bernyanyi"
    AppCategory.KREATIVITAS -> "Buat karya hebat"
    AppCategory.BACA -> "Jelajahi cerita"
    AppCategory.LAINNYA -> "Coba yang lainnya"
}

@Composable
fun HomeScreen(state: HomeUiState, onAppClick: (HomeApp) -> Unit, modifier: Modifier = Modifier, onRefresh: () -> Unit = {}) {
    val groups = remember(state.apps) { groupByCategory(state.apps) }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = groups.firstOrNull { it.first.name == selectedName }

    KidsSkyBackdrop(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val columns = when {
                maxWidth >= 600.dp -> 3
                maxWidth / fontScale < 300.dp -> 1
                else -> 2
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 100.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) { BrandLockup("Anak", Modifier.fillMaxWidth(), dark = true) }
                if (selected == null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Halo, ${state.childName.ifBlank { "teman kecil" }}!", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 34.sp), color = KidsColors.Accent)
                                    Text("Mau main apa hari ini?", style = MaterialTheme.typography.bodyLarge,
                                        color = KidsColors.TextMuted, modifier = Modifier.padding(top = 10.dp))
                                }
                                Image(painterResource(R.drawable.brand_astronaut_editorial), contentDescription = null,
                                    contentScale = ContentScale.Fit, modifier = Modifier.weight(1.1f).height(210.dp))
                            }
                            Text("PETUALANGAN KECIL, IMAJINASI BESAR", style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                                color = KidsColors.TextMuted.copy(alpha = .8f), modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
                        }
                    }
                } else {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(onClick = { selectedName = null }, shape = CircleShape, color = KidsColors.TileBg) {
                                Text("←", Modifier.size(52.dp).wrapContentSize().semantics { contentDescription = "Kembali ke kategori" },
                                    style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextDark)
                            }
                            Column {
                                Text(selected.first.label, style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextDark)
                                Text(selected.first.invitation(), style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                            }
                        }
                    }
                }
                state.syncError?.let { error ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(shape = RoundedCornerShape(20.dp), color = KidsColors.NightTop) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Perubahan belum tersinkron", style = MaterialTheme.typography.titleSmall, color = KidsColors.Accent)
                                Text(error, style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                                TextButton(onClick = onRefresh, enabled = !state.syncing) {
                                    Text(if (state.syncing) "Menyinkronkan…" else "Coba sinkron lagi", color = KidsColors.Accent)
                                }
                            }
                        }
                    }
                }
                (state.screenTime as? ScreenTimeState.Active)?.let { time ->
                    item(span = { GridItemSpan(maxLineSpan) }) { ScreenTimeBar(time) }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if(selected == null) "Jelajahi duniamu" else "Ayo, pilih aplikasi", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = KidsColors.TextDark)
                        Text(if(selected == null) "${groups.size} kategori" else "${selected.second.size} aplikasi",
                            style = MaterialTheme.typography.labelMedium, color = KidsColors.TextMuted)
                    }
                }
                if (!state.loaded && state.apps.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = KidsColors.Primary) }
                    }
                } else if (state.apps.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(shape = BrandShapes.large, color = KidsColors.TileBg) {
                            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                PlayIllustration("BELAJAR")
                                Text("Petualanganmu segera dimulai", style = MaterialTheme.typography.titleLarge,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Text("Minta Ayah/Bunda memilihkan aplikasi untukmu, ya.",
                                    style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                } else if(selected == null) {
                    items(groups, key = { it.first.name }) { (category, apps) ->
                        CategoryTile(category, apps.size) { selectedName = category.name }
                    }
                } else {
                    items(selected.second, key = { it.packageName }) { app ->
                        AppGridItem(app.appName, app.packageName, app.iconUrl, { onAppClick(app) }, limitReached = app.limitReached)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(category: AppCategory, count: Int, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = BrandShapes.large, color = category.tileColor()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PlayIllustration(category.name, Modifier.size(86.dp))
            Text(category.label, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = KidsColors.Accent, modifier = Modifier.padding(top = 4.dp))
            Text(category.invitation(), style = MaterialTheme.typography.labelMedium, color = KidsColors.TextDark,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("$count aplikasi", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = KidsColors.TextMuted)
                Box(Modifier.size(30.dp).clip(CircleShape).background(KidsColors.Primary), contentAlignment = Alignment.Center) {
                    Text("→", style = MaterialTheme.typography.titleMedium, color = KidsColors.OnPrimary)
                }
            }
        }
    }
}
