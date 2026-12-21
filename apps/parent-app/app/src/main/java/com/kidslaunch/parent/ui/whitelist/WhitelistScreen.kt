package com.kidslaunch.parent.ui.whitelist

import com.kidslaunch.parent.ui.common.ParentTopBar
import androidx.compose.material3.ExtendedFloatingActionButton
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.parent.domain.FREE_MAX_APPS
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhitelistScreen(
    state: WhitelistUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onToggle: (WhitelistedAppDto, Boolean) -> Unit,
    onDelete: (WhitelistedAppDto) -> Unit,
    onUpgrade: () -> Unit,
    onRetry: () -> Unit,
    onActionErrorShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<WhitelistedAppDto?>(null) }

    LaunchedEffect(state.actionError) {
        state.actionError?.let {
            snackbar.showSnackbar(it)
            onActionErrorShown()
        }
    }

    Scaffold(
        topBar = {
            ParentTopBar("Aplikasi yang diizinkan", onBack)
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (state.apps.isNotEmpty()) ExtendedFloatingActionButton(onClick = if (state.atLimit) onUpgrade else onAdd, icon = { Icon(Icons.Filled.Add, null) }, text = { Text(if (state.atLimit) "Lihat paket" else "Tambah aplikasi") })
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.error != null && state.apps.isEmpty() -> ErrorState(state.error, onRetry)
                else -> LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { SectionIntro("Ruang digital pilihanmu", "Perubahan tersimpan di server dan berlaku setelah HP anak menyinkronkan aturan. Geser ke kiri untuk menghapus.") }
                    if (state.atLimit) item { UpgradeBanner(onUpgrade) }
                    if (state.apps.isEmpty()) {
                        item { EmptyPanel("Pilih aplikasi pertama", "Tambahkan aplikasi yang ingin kamu izinkan di HP anak.", actionLabel = "Tambah aplikasi", onAction = onAdd) }
                    }
                    items(state.apps, key = { it.id }) { app ->
                        AppRow(app, enabled = !state.busy, onToggle = { onToggle(app, it) }, onSwipeDelete = { pendingDelete = app })
                    }
                }
            }
        }
    }

    pendingDelete?.let { app ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus ${app.appName}?") },
            text = { Text("Aplikasi ini akan hilang dari Kids Launcher setelah HP anak menyinkronkan aturan.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(app)
                    pendingDelete = null
                }) { Text("Hapus", color = ParentColors.Red) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun UpgradeBanner(onUpgrade: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = ParentColors.Yellow.copy(alpha = 0.15f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Batas $FREE_MAX_APPS app untuk paket Gratis tercapai", style = MaterialTheme.typography.titleSmall)
            Text("Upgrade ke Premium untuk app tanpa batas.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onUpgrade) { Text("Lihat paket") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRow(app: WhitelistedAppDto, enabled: Boolean, onToggle: (Boolean) -> Unit, onSwipeDelete: () -> Unit) {
    val dismiss = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            // Item tidak ikut terhapus saat digeser; konfirmasi dulu lewat dialog
            if (value == SwipeToDismissBoxValue.EndToStart) onSwipeDelete()
            false
        },
    )
    SwipeToDismissBox(
        state = dismiss,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(if (dismiss.targetValue == SwipeToDismissBoxValue.EndToStart) ParentColors.Red.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(18.dp)).padding(end = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = ParentColors.Red) }
        },
    ) {
        Card(Modifier.fillMaxWidth(), border = androidx.compose.foundation.BorderStroke(1.dp, ParentColors.Border), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.White)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InitialBadge(app.appName)
                Column(Modifier.weight(1f)) {
                    Text(app.appName, style = MaterialTheme.typography.titleSmall)
                    Text(if (app.isEnabled) "Diizinkan di HP anak" else "Disembunyikan dari anak", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                }
                Switch(checked = app.isEnabled, onCheckedChange = onToggle, enabled = enabled, colors = SwitchDefaults.colors(checkedTrackColor = ParentColors.Accent, checkedThumbColor = ParentColors.Ink, checkedBorderColor = ParentColors.Accent))
            }
        }
    }
}
