package com.kidslaunch.launcher.domain

import com.google.gson.JsonObject
import com.kidslaunch.shared.CommandType

/** Efek dari satu command, dipisah dari I/O supaya mudah diuji. */
sealed interface CommandEffect {
    data object Lock : CommandEffect
    data object Unlock : CommandEffect
    data class ShowMessage(val message: String) : CommandEffect
    data class ExtendTime(val minutes: Int) : CommandEffect
    data class BlockApp(val packageName: String) : CommandEffect

    /** Payload tidak valid. Command tetap di-ack agar tidak diulang terus. */
    data class Invalid(val reason: String) : CommandEffect
}

object CommandInterpreter {
    private const val MAX_EXTEND_MINUTES = 240
    private const val MAX_MESSAGE = 200

    /**
     * @param payload objek payload dari FCM (string JSON) atau polling (objek JSON); boleh null.
     * Validasi mengikuti `command-payload.ts` di backend, tapi tetap dicek lagi di sini karena
     * payload datang dari jaringan.
     */
    fun interpret(type: CommandType, payload: JsonObject?): CommandEffect = when (type) {
        CommandType.LOCK_NOW -> CommandEffect.Lock
        CommandType.UNLOCK -> CommandEffect.Unlock
        CommandType.SEND_MESSAGE -> {
            val message = payload.string("message")?.trim().orEmpty()
            when {
                message.isEmpty() -> CommandEffect.Invalid("message kosong")
                message.length > MAX_MESSAGE -> CommandEffect.Invalid("message terlalu panjang")
                else -> CommandEffect.ShowMessage(message)
            }
        }
        CommandType.EXTEND_TIME -> {
            val minutes = payload.int("minutes")
            if (minutes == null || minutes !in 1..MAX_EXTEND_MINUTES) {
                CommandEffect.Invalid("minutes harus 1-$MAX_EXTEND_MINUTES")
            } else {
                CommandEffect.ExtendTime(minutes)
            }
        }
        CommandType.BLOCK_APP -> {
            val pkg = payload.string("packageName")
            if (pkg == null || pkg.length > 255 || !pkg.matches(Regex("[a-zA-Z][a-zA-Z0-9_]*([.][a-zA-Z][a-zA-Z0-9_]*)+"))) {
                CommandEffect.Invalid("packageName tidak valid")
            } else CommandEffect.BlockApp(pkg)
        }
    }

    private fun JsonObject?.string(key: String): String? =
        this?.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun JsonObject?.int(key: String): Int? =
        this?.get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { runCatching { it.asBigDecimal.intValueExact() }.getOrNull() }
}
