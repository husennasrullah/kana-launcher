package com.kidslaunch.parent.domain

import java.util.Base64

/** Cermin `RETURN_URL` di `sumopod.service.ts`. Hanya tanda halaman selesai, bukan bukti pembayaran. */
private const val PAYMENT_RETURN_PREFIX = "https://kidslaunch-parent.invalid/payment/"

fun isPaymentReturnUrl(url: String): Boolean = url.startsWith(PAYMENT_RETURN_PREFIX)

/** Gambar QR dari tombol unduh halaman bayar (`data:image/png;base64,...`); null bila bukan PNG yang sah. */
fun decodePngDataUrl(url: String): ByteArray? {
    val payload = url.removePrefix("data:image/png;base64,").takeIf { it != url } ?: return null
    return runCatching { Base64.getDecoder().decode(payload) }.getOrNull()?.takeIf { it.isNotEmpty() }
}
