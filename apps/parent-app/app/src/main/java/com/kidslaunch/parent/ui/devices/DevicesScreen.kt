package com.kidslaunch.parent.ui.devices

import com.kidslaunch.parent.R
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.MoreVert
import com.kidslaunch.parent.ui.common.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.parent.domain.parseInstant
import com.kidslaunch.parent.domain.timeAgo
import com.kidslaunch.parent.ui.common.ErrorState
import com.kidslaunch.parent.ui.common.FullScreenLoading
import com.kidslaunch.parent.ui.theme.ParentColors
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    state: DevicesUiState,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onRename: (id: String, name: String) -> Unit,
    onDelete: (String) -> Unit,
    onRetry: () -> Unit,
    onErrorShown: () -> Unit,
    onFamily: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    var renaming by remember { mutableStateOf<ChildDeviceDto?>(null) }
    var deleting by remember { mutableStateOf<ChildDeviceDto?>(null) }

    // Pesan error saat daftar sudah tampil (rename/hapus gagal) → snackbar
    LaunchedEffect(state.error, state.devices.isNotEmpty()) {
        if (state.error != null && state.devices.isNotEmpty()) {
            snackbar.showSnackbar(state.error)
            onErrorShown()
        }
    }

    ParentScaffold(
        topBar = { Column { ParentTopBar("Anak & perangkat"); TextButton(onClick = onFamily, modifier = Modifier.padding(horizontal = 12.dp)) { Text("Akses keluarga") } } },
        snackbarHost = { SnackbarHost(snackbar) },

    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> FullScreenLoading()
                state.devices.isEmpty() && state.error != null -> ErrorState(state.error, onRetry)
                state.devices.isEmpty() -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyPanel(
                        "Belum ada HP anak yang terhubung",
                        "Buat kode di sini, lalu masukkan di Kana Launcher di HP anak.",
                        illustration = R.drawable.empty_child,
                        actionLabel = "Hubungkan HP anak", onAction = onAdd,
                    )
                }
                else -> {
                    val now = remember(state.devices) { Instant.now() }
                    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { SectionIntro("Terhubung dengan keluarga", "Kelola perangkat dan pengaturan setiap anak.") }
                        items(state.devices, key = { it.id }) { device ->
                            ParentSurface(Modifier.fillMaxWidth(), onClick = { onOpen(device.id) }) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    InitialBadge(device.deviceName, androidx.compose.ui.Modifier.size(52.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(device.deviceName, style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            timeAgo(parseInstant(device.lastSeenAt), now),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParentColors.TextMuted,
                                        )
                                    }
                                    var menu by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { menu = true }, enabled = !state.busy) {
                                            Icon(Icons.Default.MoreVert, "Opsi perangkat")
                                        }
                                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                            DropdownMenuItem(text = { Text("Ganti nama") }, onClick = { menu = false; renaming = device })
                                            DropdownMenuItem(text = { Text("Lepas perangkat", color = ParentColors.Red) }, onClick = { menu = false; deleting = device })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renaming?.let { device ->
        RenameDialog(
            initial = device.deviceName,
            onDismiss = { renaming = null },
            onConfirm = {
                onRename(device.id, it)
                renaming = null
            },
        )
    }
    deleting?.let { device ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus ${device.deviceName}?") },
            text = { Text("HP anak akan lepas dari akun ini dan harus dihubungkan ulang dengan kode. Semua aturan dan pilihan aplikasinya tidak berlaku lagi.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(device.id)
                    deleting = null
                }) { Text("Hapus", color = ParentColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } },
        )
    }
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val valid = name.isNotBlank() && name.trim().length <= 100
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti nama perangkat") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                isError = !valid,
                supportingText = { if (!valid) Text("Nama wajib diisi, maksimal 100 karakter") },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = valid) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
