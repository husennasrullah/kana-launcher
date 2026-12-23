package com.kidslaunch.parent.domain

import com.kidslaunch.parent.data.remote.dto.SubscriptionStatusDto
import com.kidslaunch.parent.ui.settings.validatePasswordChange
import com.kidslaunch.shared.SubscriptionTier.FAMILY
import com.kidslaunch.shared.SubscriptionTier.FREE
import com.kidslaunch.shared.SubscriptionTier.PREMIUM
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionLogicTest {

    @Test
    fun hargaMengikutiDataPaket() {
        val status = SubscriptionStatusDto(FREE, null, null, mapOf("PREMIUM" to 19900L, "FAMILY" to -1L))
        assertEquals(0L, status.priceFor(FREE))
        assertEquals(19900L, status.priceFor(PREMIUM))
        assertNull(status.priceFor(FAMILY))
        assertNull(status.copy(prices = null).priceFor(PREMIUM))
    }

    @Test
    fun `aksi tombol per plan`() {
        assertEquals(PlanAction.None, planAction(FREE, FREE))
        assertEquals(PlanAction.Upgrade, planAction(FREE, PREMIUM))
        assertEquals(PlanAction.Upgrade, planAction(FREE, FAMILY))
        assertEquals(PlanAction.Renew, planAction(PREMIUM, PREMIUM))
        assertEquals(PlanAction.Upgrade, planAction(PREMIUM, FAMILY))
        assertEquals(PlanAction.None, planAction(FAMILY, PREMIUM)) // turun paket tidak ditawarkan
        assertEquals(PlanAction.Renew, planAction(FAMILY, FAMILY))
        assertEquals(PlanAction.None, planAction(PREMIUM, FREE))
    }

    @Test
    fun `format rupiah`() {
        assertEquals("Rp 29.000", formatRupiah(29_000))
        assertEquals("Rp 49.000", formatRupiah(49_000))
    }

    @Test
    fun `hanya https yang aman untuk pembayaran`() {
        assertTrue(isSafePaymentUrl("https://pay-sandbox.sumopod.com/pay/abc"))
        assertFalse(isSafePaymentUrl("http://pay.sumopod.com/x"))
        assertFalse(isSafePaymentUrl("javascript:alert(1)"))
        assertFalse(isSafePaymentUrl("https://"))
        assertFalse(isSafePaymentUrl("https://evil.example/pay"))
        assertFalse(isSafePaymentUrl("https://pay.sumopod.com@evil.example/pay"))
        assertFalse(isSafePaymentUrl("https://pay.sumopod.com:444/pay"))
        assertFalse(isSafePaymentUrl(null))
    }

    @Test
    fun `halaman bayar selesai hanya dari alamat kembali kita`() {
        assertTrue(isPaymentReturnUrl("https://kidslaunch-parent.invalid/payment/success?order_id=KL-1&status=completed"))
        assertTrue(isPaymentReturnUrl("https://kidslaunch-parent.invalid/payment/cancel"))
        assertFalse(isPaymentReturnUrl("https://pay.sumopod.com/?u=https://kidslaunch-parent.invalid/payment/success"))
        assertFalse(isPaymentReturnUrl("https://kidslaunch-parent.invalid.evil.example/payment/"))
    }

    @Test
    fun `unduhan QR hanya menerima PNG base64`() {
        assertArrayEquals(byteArrayOf(1, 2, 3), decodePngDataUrl("data:image/png;base64,AQID"))
        assertNull(decodePngDataUrl("data:text/html;base64,AQID"))
        assertNull(decodePngDataUrl("data:image/png;base64,"))
        assertNull(decodePngDataUrl("data:image/png;base64,%%%"))
        assertNull(decodePngDataUrl("https://pay.sumopod.com/qr.png"))
    }

    @Test
    fun `deteksi pembayaran teraktivasi`() {
        // upgrade: tier berubah
        assertTrue(paymentActivated(FREE, null, PREMIUM, "2026-12-04T00:00:00Z"))
        // perpanjang paket sama: tier sama, tanggal bergeser
        assertTrue(paymentActivated(PREMIUM, "2026-12-01T00:00:00Z", PREMIUM, "2027-01-01T00:00:00Z"))
        // belum ada perubahan
        assertFalse(paymentActivated(FREE, null, FREE, null))
        assertFalse(paymentActivated(PREMIUM, "2026-12-01T00:00:00Z", PREMIUM, "2026-12-01T00:00:00Z"))
    }

    @Test
    fun `tabel fitur lengkap untuk tiga paket`() {
        assertEquals(4, PLAN_FEATURES.size)
        assertEquals("Maks 5", PLAN_FEATURES.first { it.label == "Aplikasi yang diizinkan" }.free)
        assertEquals("90 hari", PLAN_FEATURES.first { it.label == "Riwayat laporan" }.family)
    }

    @Test
    fun `validasi ganti password`() {
        assertTrue(validatePasswordChange("lama12345", "baru12345", "baru12345").valid)
        assertNotNull(validatePasswordChange("", "baru12345", "baru12345").current)
        assertNotNull(validatePasswordChange("lama12345", "pendek", "pendek").new)
        assertNotNull(validatePasswordChange("sama12345", "sama12345", "sama12345").new)
        assertNotNull(validatePasswordChange("lama12345", "baru12345", "beda12345").confirm)
        assertNull(validatePasswordChange("lama12345", "baru12345", "baru12345").confirm)
    }
}
