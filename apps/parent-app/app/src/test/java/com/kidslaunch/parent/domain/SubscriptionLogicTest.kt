package com.kidslaunch.parent.domain

import com.kidslaunch.parent.ui.settings.validatePasswordChange
import com.kidslaunch.shared.SubscriptionTier.FAMILY
import com.kidslaunch.shared.SubscriptionTier.FREE
import com.kidslaunch.shared.SubscriptionTier.PREMIUM
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionLogicTest {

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
        assertTrue(isSafePaymentUrl("https://app.sandbox.midtrans.com/snap/v4/redirection/abc"))
        assertFalse(isSafePaymentUrl("http://app.midtrans.com/x"))
        assertFalse(isSafePaymentUrl("javascript:alert(1)"))
        assertFalse(isSafePaymentUrl("https://"))
        assertFalse(isSafePaymentUrl("https://evil.example/pay"))
        assertFalse(isSafePaymentUrl("https://app.midtrans.com@evil.example/pay"))
        assertFalse(isSafePaymentUrl("https://app.midtrans.com:444/pay"))
        assertFalse(isSafePaymentUrl(null))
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
        assertEquals(5, PLAN_FEATURES.size)
        assertEquals("Maks 5", PLAN_FEATURES.first { it.label == "App di whitelist" }.free)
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
