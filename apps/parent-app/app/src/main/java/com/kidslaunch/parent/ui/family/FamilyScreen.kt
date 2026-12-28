package com.kidslaunch.parent.ui.family

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.data.remote.dto.*
import com.kidslaunch.parent.data.repository.FamilyAction as Action
import com.kidslaunch.parent.data.repository.FamilyPage
import com.kidslaunch.parent.ui.common.ParentTopBar
import com.kidslaunch.shared.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private fun role(value: String) = when (value) {
    "OWNER" -> "Pemilik"
    "CAREGIVER" -> "Pendamping"
    else -> "Pengamat"
}
private fun stamp(raw: String) = Instant.parse(raw).atZone(ZoneId.of("Asia/Jakarta"))
    .format(DateTimeFormatter.ofPattern("dd/MM HH:mm 'WIB'"))

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun FamilyScreen(state: FamilyState, select: (String?) -> Unit, send: (Action) -> Unit, exit: () -> Unit) {
    val page = state.page
    val device = page.device
    val back = { if (device == null) exit() else select(null) }
    BackHandler(onBack = back)
    Scaffold(topBar = { ParentTopBar(device?.deviceName ?: "Akses keluarga", back) }) { padding ->
        key(device?.id) {
            Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.message?.let { Text(it) }
                if (device == null) {
                    var input by remember { mutableStateOf("") }
                    Section("HP dalam keluarga") {
                        if (page.devices.isEmpty()) Text("Belum ada HP yang bisa ditampilkan.")
                        page.devices.forEach { hp ->
                            OutlinedButton({ select(hp.id) }, Modifier.fillMaxWidth()) {
                                Text("${hp.deviceName} · ${role(hp.role)}")
                            }
                        }
                        TextButton({ select(null) }) { Text("Muat ulang") }
                    }
                    Section("Terima undangan") {
                        OutlinedTextField(input, { input = it.trim() }, label = { Text("Kode undangan keluarga") })
                        val preview = state.preview
                        if (preview != null && preview.first == input) {
                            Text("Peranmu sebagai ${role(preview.second)}. Pemilik akan melihat nama dan emailmu.")
                            Button({ send(Action.Claim(input)); input = "" }, enabled = !state.busy) { Text("Ajukan akses") }
                        } else Button({ send(Action.Preview(input)) }, enabled = input.length == 48 && !state.busy) {
                            Text("Periksa undangan")
                        }
                    }
                } else page.detail?.let { detail ->
                    Text("Peranmu · ${role(detail.role)}")
                    if (!detail.ready) Text("Perbarui Kana Launcher dan hubungkan HP anak ke internet untuk mengaktifkan kontrol bersama.")
                    if (detail.role == "OWNER") OwnerControls(detail, state.invite, send)
                    else SharedControls(page, detail.role == "CAREGIVER" && detail.ready, send)
                    Section("Aktivitas keluarga") {
                        if (detail.activity.isEmpty()) Text("Belum ada perubahan.")
                        detail.activity.forEach { log ->
                            Text("${log.actor?.name ?: "Akun dihapus"} · ${log.action}")
                            Text(stamp(log.createdAt), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(60.dp))
            }
        }
    }
}

@Composable
private fun OwnerControls(detail: FamilyDetail, code: String?, send: (Action) -> Unit) {
    val context = LocalContext.current
    Section("Bagikan akses") {
        if (!detail.enabled) Text("Undangan tersedia untuk pemilik paket Family.")
        else if (detail.members.isEmpty() && detail.invites.isEmpty()) {
            Text("Pendamping bisa mengatur HP. Pengamat hanya bisa melihat. Undangan berlaku hingga 24 jam.")
            Button({ send(Action.Invite("CAREGIVER")) }) { Text("Undang pendamping") }
            OutlinedButton({ send(Action.Invite("VIEWER")) }) { Text("Undang pengamat") }
        }
        detail.invites.forEach { invite ->
            val person = invite.claimant
            Text("${role(invite.role)} · berlaku sampai ${stamp(invite.expiresAt)}")
            if (person != null) {
                Text("${person.name} · ${person.email}")
                Button({ send(Action.Confirm(invite.id)) }) { Text("Setujui akses") }
            } else if (code != null) {
                Button({
                    val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, code)
                    context.startActivity(Intent.createChooser(share, "Bagikan kode keluarga"))
                }) { Text("Bagikan kode") }
            } else Text("Menunggu penerima. Untuk membagikan kode baru, batalkan undangan ini dahulu.")
            TextButton({ send(Action.Cancel(invite.id)) }) { Text("Batalkan undangan") }
        }
        detail.members.forEach { member ->
            Text("${member.user.name} · ${member.user.email}")
            Text(role(member.role))
            val next = if (member.role == "VIEWER") "CAREGIVER" else "VIEWER"
            if (detail.enabled) OutlinedButton({ send(Action.Role(member.id, next)) }) { Text("Jadikan ${role(next)}") }
            TextButton({ send(Action.Remove(member.id)) }) { Text("Cabut akses") }
        }
    }
}

@Composable
private fun SharedControls(page: FamilyPage, edit: Boolean, send: (Action) -> Unit) {
    Section("Pemakaian 7 hari terakhir") {
        page.usage.takeLast(7).forEach { Text("${it.date} · ${it.totalSeconds / 60} menit") }
        if (page.usage.isEmpty()) Text("Belum ada laporan.")
        if (edit) {
            Row {
                Button({ send(Action.Command(CommandType.LOCK_NOW)) }) { Text("Kunci") }
                TextButton({ send(Action.Command(CommandType.UNLOCK)) }) { Text("Buka kunci") }
            }
            page.commands.firstOrNull()?.let {
                Text(when (it.status) {
                    CommandStatus.EXECUTED -> "Perintah terakhir sudah dijalankan."
                    CommandStatus.FAILED -> "Perintah terakhir gagal."
                    else -> "Menunggu HP anak."
                })
            }
        }
    }
    Section("Jadwal WIB") {
        val days = listOf("Minggu","Senin","Selasa","Rabu","Kamis","Jumat","Sabtu")
        days.forEachIndexed { day, title ->
            val rule = page.rules.find { it.dayOfWeek == day }
            var editing by remember { mutableStateOf(false) }
            val summary = rule?.let { "${it.allowedFrom}–${it.allowedUntil} · ${it.totalDailyLimitMinutes} menit" } ?: "Belum diatur"
            if (edit) TextButton({ editing = !editing }) { Text("$title · $summary") } else Text("$title · $summary")
            if (editing && edit) {
                var start by remember { mutableStateOf(rule?.allowedFrom.orEmpty()) }
                var end by remember { mutableStateOf(rule?.allowedUntil.orEmpty()) }
                var limit by remember { mutableStateOf(rule?.totalDailyLimitMinutes?.toString().orEmpty()) }
                OutlinedTextField(start, { start = it }, label = { Text("Mulai (HH:mm)") })
                OutlinedTextField(end, { end = it }, label = { Text("Selesai (HH:mm)") })
                OutlinedTextField(limit, { limit = it }, label = { Text("Batas menit") })
                Button({
                    send(Action.Rule(day, UpsertRuleRequest(start, end, limit.toInt())))
                    editing = false
                }, enabled = (limit.toIntOrNull() ?: 0) in 1..1440 && start < end) { Text("Simpan jadwal") }
            }
        }
    }
    Section("Aplikasi yang diizinkan") {
        if (page.apps.isEmpty()) Text("Belum ada aplikasi.")
        page.apps.forEach { app ->
            Row {
                Text(app.appName, Modifier.weight(1f))
                Switch(app.isEnabled, { send(Action.Toggle(app.id, it)) }, enabled = edit)
            }
        }
    }
    page.board?.let { board ->
        Section("Misi hari ini · ${board.stars} ★") {
            board.items.forEach { item ->
                Text(item.title + when (item.status) {
                    "DONE" -> " · Selesai"
                    "PENDING" -> " · Menunggu persetujuan"
                    "RETRY" -> " · Coba lagi"
                    else -> ""
                })
                if (edit && item.status == "PENDING") Row {
                    TextButton({ send(Action.Decision(item, true)) }) { Text("Setujui") }
                    TextButton({ send(Action.Decision(item, false)) }) { Text("Coba lagi") }
                }
            }
            if (edit) {
                var title by remember { mutableStateOf("") }
                OutlinedTextField(title, { title = it }, label = { Text("Misi baru · 1 bintang") })
                Button({ send(Action.Mission(NewMission(title.trim(), emptyList(), 0))); title = "" },
                    enabled = title.trim().length in 1..60) { Text("Tambah misi") }
            }
        }
    }
    TextButton({ send(Action.Remove("me")) }) { Text("Keluar dari akses bersama") }
}
