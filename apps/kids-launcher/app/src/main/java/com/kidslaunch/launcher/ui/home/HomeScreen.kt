package com.kidslaunch.launcher.ui.home

import com.kidslaunch.launcher.ui.KOMI_ENABLED
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kidslaunch.launcher.R
import com.kidslaunch.launcher.domain.ScreenTimeState
import com.kidslaunch.launcher.ui.components.KidsSkyBackdrop
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.shared.brand.BrandLockup
import com.kidslaunch.shared.brand.BrandShapes
import com.kidslaunch.shared.brand.illustrationRes

fun gridColumns(appCount: Int): Int = if (appCount <= 6) 2 else 3

fun groupByCategory(apps: List<HomeApp>): List<Pair<AppCategory, List<HomeApp>>> =
    apps.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
        .map { (category, list) -> category to list.sortedBy { it.appName.lowercase() } }

internal fun AppCategory.tileColor(): Color = when (this) {
    AppCategory.BELAJAR -> Color(0xFF304D6D)
    AppCategory.GAME -> Color(0xFF65502D)
    AppCategory.VIDEO -> Color(0xFF694448)
    AppCategory.MUSIK -> Color(0xFF4B456C)
    AppCategory.KREATIVITAS -> Color(0xFF5C475D)
    AppCategory.BACA -> Color(0xFF2C5458)
    AppCategory.LAINNYA -> Color(0xFF40516B)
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
fun HomeScreen(
    state: HomeUiState,
    onAppClick: (HomeApp) -> Unit,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit = {},
    onToggleTheme: (() -> Unit)? = null,
    consumeKomiStars: suspend (Int) -> Int = { 0 },
    komiAccessory: String = "",
    onWearKomi: (String) -> Unit = {},
    missions: com.kidslaunch.shared.MissionBoard? = null,
    pending: Set<String> = emptySet(),
    onSubmit: (com.kidslaunch.shared.MissionItem) -> Unit = {},
) {
    val groups = remember(state.apps) { groupByCategory(state.apps) }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = groups.firstOrNull { it.first.name == selectedName }
    val gridStates = rememberSaveableStateHolder()

    KidsSkyBackdrop(modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val fontScale = LocalDensity.current.fontScale
            val effectiveWidth = maxWidth / fontScale
            val columns = when {
                effectiveWidth >= 600.dp -> 3
                effectiveWidth >= 300.dp -> 2
                else -> 1
            }
            val pinHeader = maxHeight / fontScale >= 620.dp && state.syncError == null
            val invitationLines = if (columns > 1 && effectiveWidth / columns < 175.dp) 2 else 1
            val header: @Composable () -> Unit = {
                HomeHeader(state, selected?.first, { selectedName = null }, onRefresh, onToggleTheme)
            }

            Column(Modifier.fillMaxSize()) {
                if (pinHeader) {
                    Box(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 12.dp)) {
                        header()
                    }
                }
                gridStates.SaveableStateProvider(selected?.first?.name ?: "categories") {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(
                            start = 18.dp, end = 18.dp, top = if (pinHeader) 0.dp else 18.dp, bottom = 100.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (KOMI_ENABLED && selected == null && missions?.enabled == true) {
                            item(key = "komi", span = { GridItemSpan(maxLineSpan) }) {
                                KomiPanel(missions.stars, komiAccessory, onWearKomi, consumeKomiStars)
                            }
                        }
                        if (selected == null && missions?.enabled == true && missions.items.isNotEmpty() &&
                            missions.date == java.time.LocalDate.now(java.time.ZoneId.of("Asia/Jakarta")).toString()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { MissionPanel(missions, pending, onSubmit) }
                        }
                        if (!pinHeader) item(span = { GridItemSpan(maxLineSpan) }) { header() }
                        when {
                            !state.loaded && state.apps.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = KidsColors.Primary)
                                }
                            }
                            state.apps.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) { EmptyApps() }
                            selected == null -> items(groups, key = { it.first.name }) { (category, apps) ->
                                CategoryTile(category, apps.size, invitationLines) { selectedName = category.name }
                            }
                            else -> items(selected.second, key = { it.packageName }) { app ->
                                AppGridItem(app.appName, app.packageName, app.iconUrl, { onAppClick(app) }, limitReached = app.limitReached)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    state: HomeUiState,
    category: AppCategory?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleTheme: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrandLockup("Kana Launcher", Modifier.weight(1f), dark = KidsColors.Dark)
            if (onToggleTheme != null) {
                FilledIconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = KidsColors.TimeBg,
                        contentColor = KidsColors.TextPrimary,
                    ),
                ) {
                    val dark = KidsColors.Dark
                    Icon(
                        painterResource(if (dark) R.drawable.ic_theme_sun else R.drawable.ic_theme_moon),
                        contentDescription = if (dark) "Pakai mode terang" else "Pakai mode gelap",
                    )
                }
            }
        }
        if (category == null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1.3f)) {
                    Text(
                        "Halo, ${state.childName.ifBlank { "teman kecil" }}!",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 32.sp),
                        color = KidsColors.TextPrimary,
                    )
                    Text("Mau main apa hari ini?", style = MaterialTheme.typography.bodyLarge,
                        color = KidsColors.TextMuted, modifier = Modifier.padding(top = 4.dp))
                }
                Image(
                    painterResource(R.drawable.brand_astronaut_editorial), contentDescription = null,
                    contentScale = ContentScale.Fit, modifier = Modifier.weight(1f).height(115.dp),
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(onClick = onBack, shape = CircleShape, color = KidsColors.TileBg) {
                    Text("←", Modifier.size(52.dp).wrapContentSize().semantics { contentDescription = "Kembali ke kategori" },
                        style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextPrimary)
                }
                Column {
                    Text(category.label, style = MaterialTheme.typography.headlineMedium, color = KidsColors.TextPrimary)
                    Text(category.invitation(), style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                }
            }
        }
        state.syncError?.let { error ->
            Surface(shape = BrandShapes.large, color = KidsColors.TileBg) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Belum tersambung", style = MaterialTheme.typography.titleSmall, color = KidsColors.TextPrimary)
                    Text(error, style = MaterialTheme.typography.bodyMedium, color = KidsColors.TextMuted)
                    TextButton(onClick = onRefresh, enabled = !state.syncing) {
                        Text(if (state.syncing) "Menyambungkan…" else "Coba lagi", color = KidsColors.TextPrimary)
                    }
                }
            }
        }
        (state.screenTime as? ScreenTimeState.Active)?.let { ScreenTimeBar(it) }
        Text(
            if (category == null) "Jelajahi duniamu" else "Ayo, pilih aplikasi",
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = KidsColors.TextPrimary,
        )
    }
}

@Composable
private fun EmptyApps() {
    Surface(shape = BrandShapes.large, color = KidsColors.TileBg) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(painterResource(AppCategory.BELAJAR.illustrationRes), null, Modifier.size(76.dp))
            Text("Petualanganmu segera dimulai", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text("Minta Ayah/Bunda memilihkan aplikasi untukmu, ya.", style = MaterialTheme.typography.bodyMedium,
                color = KidsColors.TextMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CategoryTile(category: AppCategory, count: Int, invitationLines: Int, onClick: () -> Unit) {
    val categoryColor = category.tileColor()
    Surface(
        onClick = onClick,
        shape = BrandShapes.large,
        color = if (KidsColors.Dark) categoryColor else KidsColors.TileBg,
        border = if (KidsColors.Dark) null else BorderStroke(1.dp, categoryColor.copy(alpha = .68f)),
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(category.illustrationRes), contentDescription = null, modifier = Modifier.size(80.dp))
            Text(category.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = KidsColors.TextPrimary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
            Text(category.invitation(), style = MaterialTheme.typography.labelMedium, color = KidsColors.TextPrimary,
                minLines = invitationLines, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("$count aplikasi", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = KidsColors.TextMuted)
                Box(Modifier.size(26.dp).clip(CircleShape).background(KidsColors.Primary), contentAlignment = Alignment.Center) {
                    val arrowSize = with(LocalDensity.current) { 16.dp.toSp() }
                    Text("→", style = MaterialTheme.typography.titleMedium.copy(fontSize = arrowSize, lineHeight = arrowSize), color = KidsColors.OnPrimary)
                }
            }
        }
    }
}
