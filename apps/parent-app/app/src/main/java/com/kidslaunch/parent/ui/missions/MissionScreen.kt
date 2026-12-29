package com.kidslaunch.parent.ui.missions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.ui.common.*
import com.kidslaunch.parent.ui.theme.ParentColors
import com.kidslaunch.shared.*

private val weekdays = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
private fun prize(minutes: Int) = "★ 1 bintang" + if (minutes > 0) "  ·  +$minutes menit" else ""

@Composable
fun MissionScreen(
    state: MissionState, back: () -> Unit, create: (NewMission) -> Unit,
    decide: (MissionItem, Boolean) -> Unit, stop: (String) -> Unit, retry: () -> Unit,
) {
    var adding by rememberSaveable(state.created) { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<MissionItem?>(null) }
    var archive by remember { mutableStateOf<MissionTemplate?>(null) }
    ParentScaffold(topBar = { ParentTopBar("Misi & hadiah", back) }) { inset ->
        Column(Modifier.fillMaxSize().padding(inset).imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val board = state.board
            if (state.busy || board == null && state.error == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.error != null) {
                Text(state.error, color = ParentColors.Red)
                TextButton(onClick = retry) { Text("Muat ulang") }
            }
            if (board == null) return@Column
            if (!board.enabled) {
                Text("Misi & hadiah tersedia di paket Premium dan Family.")
                return@Column
            }
            HeroCard {
                Text("★  ${board.stars} bintang terkumpul", style = MaterialTheme.typography.titleLarge)
                Text("${board.items.count { it.status == "DONE" }} dari ${board.items.size} misi selesai hari ini")
                Text("Bonus hari ini  +${board.bonus} dari 30 menit")
            }
            if (adding) {
                MissionForm(state.busy, create) { adding = false }
                return@Column
            }
            ParentButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Buat misi") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Hari ini", "Jadwal", "Riwayat").forEachIndexed { index, label ->
                    FilterChip(selected = tab == index, onClick = { tab = index }, label = { Text(label) })
                }
            }
            when (tab) {
                0 -> {
                    if (board.items.isEmpty()) Text("Belum ada misi hari ini. Coba mulai dengan membaca buku bersama.")
                    board.items.sortedBy { it.status != "PENDING" }.forEach { item ->
                        ParentCard {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(when (item.status) {
                                "DONE" -> "Selesai  ·  " + prize(item.bonus)
                                "PENDING" -> "Menunggu persetujuan"
                                "RETRY" -> "Diminta mencoba lagi"
                                else -> "Belum diajukan"
                            })
                            if (item.status != "DONE") {
                                Text(prize(item.minutes))
                                Row {
                                    ParentButton(onClick = { confirm = item }, enabled = !state.busy, compact = true) {
                                        Text(if (item.status == "PENDING") "Setujui" else "Tandai selesai")
                                    }
                                    if (item.status == "PENDING") TextButton(onClick = { decide(item, false) }, enabled = !state.busy) {
                                        Text("Coba lagi")
                                    }
                                }
                            } else if (item.minutes > item.bonus) Text("Hanya bintang. Jam bermain atau kuota bonus tidak tersedia saat disetujui.")
                        }
                    }
                }
                1 -> {
                    if (board.templates.isEmpty()) Text("Belum ada jadwal misi.")
                    board.templates.forEach { t ->
                        ParentCard {
                            Text(t.title, style = MaterialTheme.typography.titleMedium)
                            Text(if (t.days.isEmpty()) "Hanya hari ini" else t.days.joinToString { weekdays[it] })
                            Text(prize(t.minutes))
                            TextButton(onClick = { archive = t }, enabled = !state.busy) { Text("Hentikan jadwal") }
                        }
                    }
                }
                2 -> {
                    if (board.history.isEmpty()) Text("Hadiah muncul di sini setelah misi disetujui.")
                    else Text("20 hadiah terakhir")
                    board.history.forEach { item ->
                        ParentCard {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text("${item.date} WIB  ·  ${prize(item.bonus)}")
                        }
                    }
                }
            }
        }
    }
    confirm?.let { item ->
        val board = state.board ?: return@let
        val minutes = if (board.timeAvailable && board.bonus + item.minutes <= 30) item.minutes else 0
        ParentAlertDialog(onDismissRequest = { confirm = null }, title = { Text("Setujui misi ini?") },
            text = { Text(item.title + "\n" + prize(minutes) + if (minutes < item.minutes)
                "\nBonus menit tidak tersedia karena jadwal atau batas harian." else "\nJam tidur dan kunci HP tetap berlaku.") },
            confirmButton = { DialogButton("Setujui", { confirm = null; decide(item, true) }) },
            dismissButton = { DialogButton("Batal", { confirm = null }, tone = ButtonTone.Light) })
    }
    archive?.let { t ->
        ParentAlertDialog(onDismissRequest = { archive = null }, title = { Text("Hentikan jadwal?") },
            text = { Text("Misi “${t.title}” tetap bisa diselesaikan hari ini. Riwayat hadiah tetap tersimpan.") },
            confirmButton = { DialogButton("Hentikan", { archive = null; stop(t.id) }, tone = ButtonTone.Danger) },
            dismissButton = { DialogButton("Batal", { archive = null }, tone = ButtonTone.Light) })
    }
}

@Composable
private fun MissionForm(busy: Boolean, create: (NewMission) -> Unit, cancel: () -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(0) }
    val chosen = weekdays.indices.filter { days and (1 shl it) != 0 }
    ParentCard {
        OutlinedTextField(title, { title = it.take(60) }, label = { Text("Nama misi") },
            placeholder = { Text("Baca buku bersama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text(if (chosen.isEmpty()) "Hanya hari ini" else "Ulangi setiap minggu")
        Text("Pilih hari untuk mengulang misi. Kosongkan untuk satu kali.", style = MaterialTheme.typography.bodySmall)
        listOf(1, 2, 3, 4, 5, 6, 0).chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { d -> FilterChip(selected = d in chosen, onClick = { days = days xor (1 shl d) }, label = { Text(weekdays[d]) }) }
            }
        }
        Text("★ 1 bintang setiap selesai")
        Text("Tambahan waktu (menit)")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 5, 10, 15).forEach { n ->
                FilterChip(selected = minutes == n, onClick = { minutes = n }, label = { Text("$n") })
            }
        }
        Text("Bonus mengikuti jadwal waktu layar, maksimal 30 menit per hari. Misi berganti pukul 00.00 WIB.",
            style = MaterialTheme.typography.bodySmall)
        ParentButton(onClick = { create(NewMission(title.trim(), chosen, minutes)) },
            modifier = Modifier.fillMaxWidth(), enabled = title.isNotBlank() && !busy) { Text("Simpan misi") }
        TextButton(onClick = cancel, enabled = !busy) { Text("Batal") }
    }
}
