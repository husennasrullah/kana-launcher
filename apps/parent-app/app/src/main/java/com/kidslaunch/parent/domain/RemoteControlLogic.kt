package com.kidslaunch.parent.domain

import com.kidslaunch.parent.data.remote.dto.RemoteCommandDto
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.SubscriptionTier

const val MAX_MESSAGE_LENGTH = 200
val EXTEND_OPTIONS = listOf(15, 30, 60)

fun messageError(text: String): String? = when {
    text.isBlank() -> "Pesan wajib diisi"
    text.trim().length > MAX_MESSAGE_LENGTH -> "Pesan maksimal $MAX_MESSAGE_LENGTH karakter"
    else -> null
}

/** Cermin `REMOTE_CONTROL_ALLOWED_BY_TIER` di backend. Tier tidak diketahui → izinkan (server yang memutuskan). */
fun canRemoteControl(tier: SubscriptionTier?): Boolean = tier == null || tier != SubscriptionTier.FREE

/** Teks status untuk satu command. Hanya EXECUTED yang berarti HP anak benar-benar menjalankannya. */
fun statusLabel(status: CommandStatus): String = when (status) {
    CommandStatus.PENDING -> "Menunggu HP anak"
    CommandStatus.DELIVERED -> "Terkirim, menunggu dijalankan"
    CommandStatus.FAILED -> "Tidak dijalankan"
    CommandStatus.EXECUTED -> "Sudah dijalankan"
}

fun commandLabel(c: RemoteCommandDto): String = runCatching { label(c) }.getOrDefault("Perintah tidak valid")

private fun label(c: RemoteCommandDto): String = when (c.commandType) {
    CommandType.LOCK_NOW -> "Kunci HP"
    CommandType.UNLOCK ->
        if (c.payload?.get("source")?.asString == "DEVICE_PIN") "Dibuka dengan PIN di HP anak" else "Buka kunci"
    CommandType.SEND_MESSAGE -> "Pesan: ${c.payload?.get("message")?.asString.orEmpty()}"
    CommandType.EXTEND_TIME -> "Tambah waktu ${c.payload?.get("minutes")?.asInt ?: "?"} menit"
    CommandType.BLOCK_APP -> "Blokir ${c.payload?.get("packageName")?.asString.orEmpty()}"
}

/** True bila masih ada command yang belum di-ack sehingga perlu terus dipoll. */
fun hasUnfinished(commands: List<RemoteCommandDto>): Boolean = commands.any { !it.status.finished }
