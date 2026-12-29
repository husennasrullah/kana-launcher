package com.kidslaunch.parent.ui.whitelist

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.domain.availableInstalledApps
import com.kidslaunch.parent.domain.parseInstant
import com.kidslaunch.parent.domain.timeAgo
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.Instant

@Composable
fun AddAppScreen(
    state: AddAppUiState,
    onBack: () -> Unit,
    onAdd: (packageName: String, appName: String) -> Unit,
    onRefresh: () -> Unit,
    onUpgrade: () -> Unit,
    onErrorShown: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.added) { if (state.added) onBack() }
    LaunchedEffect(state.error, state.tierLimit) {
        if (state.error != null && !state.tierLimit) {
            snackbar.showSnackbar(state.error)
            onErrorShown()
        }
    }
    val available = availableInstalledApps(state.apps, state.existing, query)
    ParentScaffold(topBar = { ParentTopBar("Tambah aplikasi", onBack) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        if (state.loading) FullScreenLoading(Modifier.padding(padding))
        else LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SectionIntro("Aplikasi di HP anak", "Pilih dari aplikasi yang benar-benar terpasang dan bisa dibuka di perangkat anak.") }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.syncedAt?.let { "Data HP anak: ${timeAgo(parseInstant(it), Instant.now())}" } ?: "Belum ada data dari HP anak",
                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                    ParentButton(onClick = onRefresh, enabled = !state.refreshing && !state.adding, tone = ButtonTone.Light, compact = true) {
                        if (state.refreshing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = LocalContentColor.current)
                        else Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                        Text("Muat ulang")
                    }
                }
            }
            if (state.syncedAt == null) {
                item {
                    EmptyPanel("Menunggu HP anak", "Buka Kana Launcher di HP anak dan pastikan tersambung internet. Tunggu sebentar, lalu ketuk Muat ulang.",
                        illustration = R.drawable.empty_waiting)
                }
            } else {
                item { OutlinedTextField(query, { query = it }, label = { Text("Cari aplikasi") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small, colors = parentFieldColors()) }
                item { Text("Aplikasi baru belum muncul? Buka Kana Launcher di HP anak, lalu ketuk Muat ulang.", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted) }
                item { Text("${available.size} aplikasi tersedia · ${state.existing.size} sudah dipilih", style = MaterialTheme.typography.labelMedium, color = ParentColors.TextMuted) }
                if (available.isEmpty()) item {
                    EmptyPanel(if (query.isNotBlank()) "Aplikasi tidak ditemukan" else if (state.apps.isEmpty()) "Belum ada aplikasi yang bisa dibuka" else "Semua aplikasi sudah dipilih",
                        if (query.isNotBlank()) "Coba nama aplikasi atau kata pencarian lain." else "Pasang aplikasi baru di HP anak, lalu ketuk Muat ulang.",
                        illustration = R.drawable.empty_find)
                }
                items(available, key = { it.packageName }) { app ->
                    ParentCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppIconBadge(app.appName, app.icon)
                            Text(app.appName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            ParentButton(onClick = { onAdd(app.packageName, app.appName) }, enabled = !state.adding, tone = ButtonTone.Soft, compact = true) { Text("Tambah") }
                        }
                    }
                }
            }
        }
    }
    if (state.tierLimit) AlertDialog(
        onDismissRequest = onErrorShown,
        title = { Text("Batas paket tercapai") },
        text = { Text(state.error ?: "Upgrade paket untuk menambah aplikasi.") },
        confirmButton = { TextButton(onClick = { onErrorShown(); onUpgrade() }) { Text("Lihat paket") } },
        dismissButton = { TextButton(onClick = onErrorShown) { Text("Tutup") } },
    )
}
