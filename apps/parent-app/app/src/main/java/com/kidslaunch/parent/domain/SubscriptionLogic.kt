package com.kidslaunch.parent.domain

import com.kidslaunch.shared.SubscriptionTier
import java.text.NumberFormat
import java.util.Locale
import java.net.URI

/** Satu baris perbandingan fitur. Nilai per tier berurutan FREE, PREMIUM, FAMILY. */
data class PlanFeature(val label: String, val free: String, val premium: String, val family: String)

/** Cermin AGENT.md bagian 4 dan konstanta backend. Harga resmi tetap dari server (`amount` saat create). */
val PLAN_FEATURES = listOf(
    PlanFeature("Harga / bulan", "Gratis", "Rp 29.000", "Rp 49.000"),
    PlanFeature("Device anak", "1", "2", "5"),
    PlanFeature("App di whitelist", "Maks 5", "Tanpa batas", "Tanpa batas"),
    PlanFeature("Kontrol jarak jauh", "Tidak", "Ya", "Ya"),
    PlanFeature("Riwayat laporan", "Hari ini", "30 hari", "90 hari"),
)

fun tierRank(tier: SubscriptionTier): Int = when (tier) {
    SubscriptionTier.FREE -> 0
    SubscriptionTier.PREMIUM -> 1
    SubscriptionTier.FAMILY -> 2
}

fun tierLabel(tier: SubscriptionTier): String = when (tier) {
    SubscriptionTier.FREE -> "Gratis"
    SubscriptionTier.PREMIUM -> "Premium"
    SubscriptionTier.FAMILY -> "Family"
}

enum class PlanAction { None, Upgrade, Renew }

/** FREE tidak punya tombol; paket berbayar saat ini = Perpanjang (server menambah 30 hari); lebih tinggi = Upgrade. */
fun planAction(current: SubscriptionTier, plan: SubscriptionTier): PlanAction = when {
    plan == SubscriptionTier.FREE -> PlanAction.None
    plan == current -> PlanAction.Renew
    tierRank(plan) > tierRank(current) -> PlanAction.Upgrade
    else -> PlanAction.None // turun paket tidak ditawarkan dari app
}

fun formatRupiah(amount: Long): String =
    "Rp " + NumberFormat.getIntegerInstance(Locale("in", "ID")).format(amount)

/** Snap hanya boleh dimulai dari domain Midtrans yang digunakan backend. */
fun isSafePaymentUrl(url: String?): Boolean = runCatching {
    val uri = URI(url ?: return false)
    uri.scheme.equals("https", ignoreCase = true) && uri.userInfo == null &&
        uri.port in listOf(-1, 443) &&
        uri.host in setOf("app.midtrans.com", "app.sandbox.midtrans.com")
}.getOrDefault(false)

/**
 * Hasil membandingkan status baru dengan status sebelum membayar. Perpanjangan paket yang sama tidak mengubah tier,
 * jadi yang dibandingkan juga tanggal kedaluwarsa.
 */
fun paymentActivated(
    tierBefore: SubscriptionTier,
    expiresBefore: String?,
    tierNow: SubscriptionTier,
    expiresNow: String?,
): Boolean = tierNow != tierBefore || (tierNow != SubscriptionTier.FREE && expiresNow != expiresBefore)
