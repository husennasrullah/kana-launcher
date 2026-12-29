package com.kidslaunch.parent.ui.whitelist

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.WhitelistedAppDto
import com.kidslaunch.parent.domain.FREE_MAX_APPS
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.AppCategory
import com.kidslaunch.shared.brand.illustrationRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhitelistScreen(
    state: WhitelistUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onToggle: (WhitelistedAppDto, Boolean) -> Unit,
    onCategory: (WhitelistedAppDto, AppCategory?) -> Unit,
    onDelete: (WhitelistedAppDto) -> Unit,
    onUpgrade: () -> Unit,
    onRetry: () -> Unit,
    onActionErrorShown: () -> Unit,
    onLimit: (WhitelistedAppDto, Int?) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    var pickingCategory by remember { mutableStateOf<WhitelistedAppDto?>(null) }
    var editingLimit by remember { mutableStateOf<WhitelistedAppDto?>(null) }
    var pendingDelete by remember { mutableStateOf<WhitelistedAppDto?>(null) }

    LaunchedEffect(state.actionError) {
        state.actionError?.let {
            snackbar.showSnackbar(it)
            onActionErrorShown()
        }
    }

    ParentScaffold(
        topBar = {
            ParentTopBar("Aplikasi yang diizinkan", onBack)
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.apps.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End) {
                    ParentButton(onClick = if (state.atLimit) onUpgrade else onAdd) {
                        Icon(Icons.Filled.Add, null, Modifier.size(21.dp))
                        Text(if (state.atLimit) "Lihat paket" else "Tambah aplikasi")
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.error != null && state.apps.isEmpty() -> ErrorState(state.error, onRetry)
                else -> LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SectionIntro("Ruang digital pilihanmu", "Pilih aplikasi yang boleh dibuka anak.") }
                    if (state.atLimit) item { UpgradeBanner(onUpgrade) }
                    if (state.apps.isEmpty()) {
                        item { EmptyPanel("Pilih aplikasi pertama", "Tambahkan aplikasi yang ingin kamu izinkan di HP anak.", illustration = R.drawable.empty_apps, actionLabel = "Tambah aplikasi", onAction = onAdd) }
                    }
                    items(state.apps, key = { it.id }) { app ->
                        AppRow(app, state.icons[app.packageName], enabled = !state.busy, onToggle = { onToggle(app, it) }, onPickCategory = { pickingCategory = app }, onLimit = { editingLimit = app }, onDelete = { pendingDelete = app })
                    }
                }
            }
        }
    }

    pickingCategory?.let { app ->
        CategoryDialog(app, onDismiss = { pickingCategory = null }) {
            pickingCategory = null
            if (it != app.category) onCategory(app, it)
        }
    }

    editingLimit?.let { app ->
        var input by rememberSaveable(app.id) { mutableStateOf(app.dailyLimitMinutes?.toString().orEmpty()) }
        val minutes = input.toIntOrNull()?.takeIf { it in 1..1440 }
        ParentAlertDialog(
            onDismissRequest = { editingLimit = null },
            title = { Text("Batas harian ${app.appName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) input = it },
                        singleLine = true,
                        label = { Text("Menit per hari") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = input.isNotEmpty() && minutes == null,
                        supportingText = { Text("Pilih 1–1440 menit. Jadwal HP anak tetap berlaku.") },
                    )
                    if (app.dailyLimitMinutes != null) {
                        DialogButton("Hapus batas", {
                            onLimit(app, null)
                            editingLimit = null
                        }, enabled = !state.busy, tone = ButtonTone.Soft)
                    }
                }
            },
            confirmButton = {
                DialogButton("Simpan", {
                    minutes?.let { onLimit(app, it) }
                    editingLimit = null
                }, enabled = minutes != null && !state.busy)
            },
            dismissButton = { DialogButton("Batal", { editingLimit = null }, tone = ButtonTone.Light) },
        )
    }

    pendingDelete?.let { app ->
        ParentAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus ${app.appName}?") },
            text = { Text("Aplikasi ini tidak akan muncul lagi di HP anak setelah HP-nya terhubung ke internet.") },
            confirmButton = {
                DialogButton("Hapus", {
                    onDelete(app)
                    pendingDelete = null
                }, tone = ButtonTone.Danger)
            },
            dismissButton = { DialogButton("Batal", { pendingDelete = null }, tone = ButtonTone.Light) },
        )
    }
}

@Composable
private fun UpgradeBanner(onUpgrade: () -> Unit) {
    ParentCard(color = ParentColors.Butter) {
        Text("Paket Gratis sudah penuh ($FREE_MAX_APPS aplikasi)", style = MaterialTheme.typography.titleMedium)
        Text("Dengan Premium, jumlah aplikasi tidak dibatasi.", style = MaterialTheme.typography.bodyMedium)
        ParentButton(onClick = onUpgrade, tone = ButtonTone.Dark, compact = true) { Text("Lihat paket") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRow(app: WhitelistedAppDto, icon: String?, enabled: Boolean, onToggle: (Boolean) -> Unit, onPickCategory: () -> Unit, onLimit: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val dismiss = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            // Item tidak ikut terhapus saat digeser; konfirmasi dulu lewat dialog
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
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
            ) { Icon(Icons.Filled.Delete, contentDescription = null, tint = ParentColors.Red) }
        },
    ) {
        ParentSurface(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIconBadge(app.appName, icon, Modifier.size(38.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.appName, style = MaterialTheme.typography.titleMedium)
                    app.dailyLimitMinutes?.let {
                        Text("Maks. $it menit/hari", style = MaterialTheme.typography.labelMedium, color = ParentColors.Primary)
                    }
                    Text(if (app.isEnabled) "Diizinkan di HP anak" else "Disembunyikan dari anak", style = MaterialTheme.typography.bodySmall, color = ParentColors.TextMuted)
                }
                Switch(checked = app.isEnabled, onCheckedChange = onToggle, enabled = enabled,
                    modifier = Modifier.semantics { contentDescription = "Izin untuk ${app.appName}" },
                    colors = SwitchDefaults.colors(
                    checkedTrackColor = ParentColors.Green, checkedThumbColor = androidx.compose.ui.graphics.Color.White, checkedBorderColor = ParentColors.Green,
                    uncheckedTrackColor = ParentColors.Soft, uncheckedThumbColor = ParentColors.TextMuted, uncheckedBorderColor = ParentColors.Border))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                AssistChip(
                    onClick = onPickCategory,
                    enabled = enabled,
                    shape = CircleShape,
                    border = null,
                    colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(containerColor = ParentColors.Sky, labelColor = ParentColors.Ink, trailingIconContentColor = ParentColors.Ink),
                    label = { Text("Kategori: ${categoryLabel(app.category)}", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = app.category?.let { category ->
                        { Image(painterResource(category.illustrationRes), null, Modifier.size(22.dp)) }
                    },
                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                    modifier = Modifier.weight(1f, fill = false),
                )
                Box {
                    IconButton(onClick = { menuOpen = true }, enabled = enabled) {
                        Icon(Icons.Filled.MoreVert, "Opsi ${app.appName}", tint = ParentColors.Ink)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Batas waktu harian") },
                            onClick = {
                                menuOpen = false
                                onLimit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Hapus aplikasi", color = ParentColors.Red) },
                            leadingIcon = { Icon(Icons.Filled.Delete, null, tint = ParentColors.Red) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            }
        }
    }
}

private fun categoryLabel(category: AppCategory?): String = category?.label ?: "Otomatis"

@Composable
private fun CategoryDialog(app: WhitelistedAppDto, onDismiss: () -> Unit, onPick: (AppCategory?) -> Unit) {
    ParentAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kategori ${app.appName}") },
        text = {
            Column {
                (listOf<AppCategory?>(null) + AppCategory.entries).forEach { category ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = category == app.category, role = Role.RadioButton) { onPick(category) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = category == app.category, onClick = null)
                        if (category != null) Image(painterResource(category.illustrationRes), null, Modifier.size(36.dp))
                        Text(categoryLabel(category), color = ParentColors.Ink)
                    }
                }
            }
        },
        dismissButton = { DialogButton("Batal", onDismiss, tone = ButtonTone.Light) },
    )
}
