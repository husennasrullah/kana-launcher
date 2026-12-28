package com.kidslaunch.launcher.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.launcher.ui.theme.KidsColors
import com.kidslaunch.shared.MissionBoard
import com.kidslaunch.shared.MissionItem

@Composable
internal fun MissionPanel(board: MissionBoard, pending: Set<String>, onSubmit: (MissionItem) -> Unit) {
    var expanded by rememberSaveable(board.date) { mutableStateOf(false) }
    var sending by remember { mutableStateOf<String?>(null) }
    Surface(onClick = { expanded = !expanded }, color = KidsColors.Primary.copy(alpha = .12f),
        shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Misi hari ini", Modifier.weight(1f), color = KidsColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
                Text("★ ${board.stars}  " + if (expanded) "Tutup" else "Lihat", color = KidsColors.TextPrimary)
            }
            if (expanded) board.items.forEach { item ->
                HorizontalDivider()
                Text(item.title, color = KidsColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
                val queued = item.key in pending
                val label = when {
                    item.status == "DONE" -> "Selesai!  ★ +1" + if (item.bonus > 0) "  •  +${item.bonus} menit" else ""
                    item.status == "PENDING" -> "Menunggu Ayah/Bunda"
                    queued -> "Belum terkirim. Akan dicoba lagi."
                    item.status == "RETRY" -> "Yuk, coba lagi"
                    else -> "Hadiah  ★ 1 bintang"
                }
                Text(label, color = KidsColors.TextPrimary)
                if (item.canSubmit && !queued) {
                    if (sending == item.key) {
                        Row {
                            TextButton(onClick = { sending = null }) { Text("Belum", color = KidsColors.TextPrimary) }
                            Button(onClick = { sending = null; onSubmit(item) }) { Text("Ya, kirim") }
                        }
                    } else Button(onClick = { sending = item.key }) { Text("Sudah selesai") }
                }
            }
        }
    }
}
