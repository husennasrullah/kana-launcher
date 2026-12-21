package com.kidslaunch.parent.domain

/** Urutan tampil Senin..Minggu; nilai = dayOfWeek backend (0 = Minggu). */
val DAY_ORDER = listOf(1, 2, 3, 4, 5, 6, 0)

val DAY_NAMES = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")

fun formatHHmm(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

/** "08:30" → (8, 30); null bila format salah. */
fun parseHHmm(value: String): Pair<Int, Int>? {
    val m = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(value) ?: return null
    return m.groupValues[1].toInt() to m.groupValues[2].toInt()
}

const val MAX_LIMIT_MINUTES = 1440

/** Hasil validasi form aturan. [limitMinutes] terisi hanya jika [limitError] null. */
data class RuleValidation(
    val timeError: String?,
    val limitError: String?,
    val limitMinutes: Int?,
) {
    val valid: Boolean get() = timeError == null && limitError == null
}

/**
 * Aturan server: `allowedFrom < allowedUntil` (satu rentang dalam satu hari, tidak melewati tengah malam),
 * batas 1–1440 menit. Batas menit yang melebihi lebar rentang jam diperbolehkan tetapi tidak berguna,
 * jadi hanya diberi peringatan lewat [rangeMinutes], bukan error.
 */
fun validateRule(from: String, until: String, limitText: String): RuleValidation {
    val timeError = when {
        parseHHmm(from) == null || parseHHmm(until) == null -> "Jam tidak valid"
        from >= until -> "Jam mulai harus lebih awal dari jam selesai"
        else -> null
    }
    val limit = limitText.trim().toIntOrNull()
    val limitError = when {
        limitText.isBlank() -> "Batas menit wajib diisi"
        limit == null -> "Batas menit harus berupa angka"
        limit < 1 -> "Minimal 1 menit"
        limit > MAX_LIMIT_MINUTES -> "Maksimal $MAX_LIMIT_MINUTES menit (24 jam)"
        else -> null
    }
    return RuleValidation(timeError, limitError, if (limitError == null) limit else null)
}

/** Lebar rentang jam dalam menit; null bila jam tidak valid. */
fun rangeMinutes(from: String, until: String): Int? {
    val f = parseHHmm(from) ?: return null
    val u = parseHHmm(until) ?: return null
    val diff = (u.first * 60 + u.second) - (f.first * 60 + f.second)
    return if (diff > 0) diff else null
}
