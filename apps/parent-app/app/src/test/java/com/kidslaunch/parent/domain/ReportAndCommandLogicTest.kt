package com.kidslaunch.parent.domain

import com.google.gson.JsonObject
import com.kidslaunch.parent.data.remote.dto.RemoteCommandDto
import com.kidslaunch.parent.data.remote.dto.UsageAppDto
import com.kidslaunch.parent.data.remote.dto.UsageDayDto
import com.kidslaunch.parent.data.remote.dto.ChildDeviceDto
import com.kidslaunch.shared.CommandStatus
import com.kidslaunch.shared.CommandType
import com.kidslaunch.shared.SubscriptionTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReportAndCommandLogicTest {
    @Test fun failedIsFinal() {
        assertTrue(CommandStatus.FAILED.finished)
        assertEquals("Tidak dijalankan", statusLabel(CommandStatus.FAILED))
    }

    @Test
    fun `laporan mempertahankan anak terpilih dan menangani penghapusan`() {
        val a = ChildDeviceDto("a", "A", true, null, "2026-11-04T00:00:00Z")
        val b = ChildDeviceDto("b", "B", true, null, "2026-11-04T00:00:00Z")
        assertEquals(b, selectReportDevice(listOf(a, b), null, "b"))
        assertEquals(a, selectReportDevice(listOf(a, b), null, "hilang"))
        assertNull(selectReportDevice(listOf(a), "b", "a"))
        assertNull(selectReportDevice(emptyList(), null, "a"))
    }

    @Test
    fun `rentang yang diizinkan per tier`() {
        assertTrue(isRangeAllowed(ReportRange.Day, SubscriptionTier.FREE))
        assertFalse(isRangeAllowed(ReportRange.Week, SubscriptionTier.FREE))
        assertTrue(isRangeAllowed(ReportRange.Month, SubscriptionTier.PREMIUM))
        assertTrue(isRangeAllowed(ReportRange.Month, SubscriptionTier.FAMILY))
        // tier belum diketahui → server yang memutuskan
        assertTrue(isRangeAllowed(ReportRange.Month, null))
    }

    @Test
    fun `parameter tanggal`() {
        val today = LocalDate.of(2026, 11, 4)
        assertEquals("2026-11-04" to "2026-11-04", dateParams(ReportRange.Day, today))
        assertEquals("2026-10-29" to "2026-11-04", dateParams(ReportRange.Week, today))
        assertEquals("2026-10-06" to "2026-11-04", dateParams(ReportRange.Month, today))
    }

    @Test
    fun `agregasi app lintas hari`() {
        val days = listOf(
            UsageDayDto("2026-11-03", 300, listOf(UsageAppDto("a.b", "A", 100), UsageAppDto("c.d", null, 200))),
            UsageDayDto("2026-11-04", 150, listOf(UsageAppDto("a.b", "A", 50), UsageAppDto("c.d", "C", 100))),
        )
        val agg = aggregateApps(days)
        assertEquals(listOf("c.d", "a.b"), agg.map { it.packageName })
        assertEquals(300, agg[0].seconds)
        assertEquals("C", agg[0].appName) // nama diambil dari hari yang punya nama
        assertEquals(150, agg[1].seconds)
        assertTrue(aggregateApps(emptyList()).isEmpty())
    }

    @Test
    fun `label tanggal dan menit`() {
        assertEquals("04/11", shortDate("2026-11-04"))
        assertEquals("bukan-tanggal", shortDate("bukan-tanggal"))
        assertEquals(2f, minutesOf(150), 0f)
    }

    @Test
    fun `validasi pesan`() {
        assertNull(messageError("Makan dulu ya"))
        assertNotNull(messageError("   "))
        assertNull(messageError("a".repeat(200)))
        assertNotNull(messageError("a".repeat(201)))
    }

    @Test
    fun `remote control hanya berbayar`() {
        assertFalse(canRemoteControl(SubscriptionTier.FREE))
        assertTrue(canRemoteControl(SubscriptionTier.PREMIUM))
        assertTrue(canRemoteControl(SubscriptionTier.FAMILY))
        assertTrue(canRemoteControl(null))
    }

    private fun cmd(type: CommandType, status: CommandStatus, payload: JsonObject? = null) =
        RemoteCommandDto("id", type, payload, status, "2026-11-04T06:00:00Z", null, null)

    @Test
    fun `label command dan status`() {
        assertEquals("Kunci HP", commandLabel(cmd(CommandType.LOCK_NOW, CommandStatus.PENDING)))
        assertEquals(
            "Tambah waktu 30 menit",
            commandLabel(cmd(CommandType.EXTEND_TIME, CommandStatus.PENDING, JsonObject().apply { addProperty("minutes", 30) })),
        )
        assertEquals(
            "Pesan: Halo",
            commandLabel(cmd(CommandType.SEND_MESSAGE, CommandStatus.PENDING, JsonObject().apply { addProperty("message", "Halo") })),
        )
        assertEquals("Buka kunci", commandLabel(cmd(CommandType.UNLOCK, CommandStatus.EXECUTED)))
        assertEquals(
            "Dibuka dengan PIN di HP anak",
            commandLabel(cmd(CommandType.UNLOCK, CommandStatus.EXECUTED, JsonObject().apply { addProperty("source", "DEVICE_PIN") })),
        )
        assertEquals("Sudah dijalankan", statusLabel(CommandStatus.EXECUTED))
        assertEquals("Menunggu HP anak", statusLabel(CommandStatus.PENDING))
    }

    @Test
    fun `hasUnfinished`() {
        assertFalse(hasUnfinished(emptyList()))
        assertFalse(hasUnfinished(listOf(cmd(CommandType.LOCK_NOW, CommandStatus.EXECUTED))))
        assertTrue(hasUnfinished(listOf(cmd(CommandType.LOCK_NOW, CommandStatus.DELIVERED))))
    }
}
