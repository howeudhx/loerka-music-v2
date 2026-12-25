package com.music.bitchord

import com.music.bitchord.ui.perf.ThermalPolicy
import com.music.bitchord.ui.screens.ThermalNoticeCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The numbers the heat and low-battery notices act on, and the copy they show.
 *
 * The thresholds are the user's own figures: a phone only gets asked about at
 * 42 °C and up, at 45 °C the choice is taken away, a 120Hz panel is held at
 * 85Hz, everything else at 60Hz, and the battery notice comes at 15%.
 */
class ThermalGuardPolicyTest {

    @Test
    fun `heat starts at 42 degrees and the platform's severe status`() {
        assertTrue(ThermalPolicy.isHot(42f, 0))
        assertTrue(ThermalPolicy.isHot(60f, 0))
        assertFalse(ThermalPolicy.isHot(41.9f, 0))
        assertFalse(ThermalPolicy.isHot(41f, 0))
        assertTrue(ThermalPolicy.isHot(30f, ThermalPolicy.HOT_THERMAL_STATUS))
        assertFalse(ThermalPolicy.isHot(30f, ThermalPolicy.HOT_THERMAL_STATUS - 1))
    }

    @Test
    fun `at 45 degrees the notice stops offering a choice`() {
        assertFalse(ThermalPolicy.isCritical(44.9f))
        assertTrue(ThermalPolicy.isCritical(45f))
        assertTrue(ThermalPolicy.isCritical(60f))
    }

    @Test
    fun `the mode lets go once the phone is back to normal`() {
        assertTrue(ThermalPolicy.hasCooled(40f, 0))
        assertTrue(ThermalPolicy.hasCooled(38f, 1))
        assertFalse(ThermalPolicy.hasCooled(42f, 0))
        assertFalse(ThermalPolicy.hasCooled(38f, ThermalPolicy.COOL_THERMAL_STATUS))
        assertTrue(ThermalPolicy.mayRestore(40f, 0, 80))
        assertFalse(ThermalPolicy.mayRestore(40f, 0, ThermalPolicy.LOW_BATTERY_PERCENT))
    }

    @Test
    fun `heat and low battery only raise the notice until the reader accepts`() {
        // The heat line, a SEVERE status and the low-battery line ask first:
        // none of them takes the panel rate down on its own.
        assertFalse(ThermalPolicy.engagesAutomatically(42f, 0, 80))
        assertFalse(ThermalPolicy.engagesAutomatically(30f, ThermalPolicy.HOT_THERMAL_STATUS, 80))
        assertFalse(ThermalPolicy.engagesAutomatically(38f, 0, ThermalPolicy.LOW_BATTERY_PERCENT))
        assertFalse(ThermalPolicy.engagesAutomatically(38f, 0, 4))
        // Past the critical line there is no decline, so the mode holds on its own.
        assertTrue(ThermalPolicy.engagesAutomatically(45f, 0, 80))
        assertTrue(ThermalPolicy.engagesAutomatically(50f, 0, 80))
        // Warm but inside the phone's own limits: nothing happens.
        assertFalse(ThermalPolicy.engagesAutomatically(41f, 0, 80))
        assertFalse(ThermalPolicy.engagesAutomatically(38f, 0, 16))
        // No reading yet is not a reason to start saving.
        assertFalse(ThermalPolicy.engagesAutomatically(-1f, 0, -1))
    }

    @Test
    fun `a warm phone or low battery asks before the mode can change the panel`() {
        // Below the critical line a hot reading raises the notice and waits for
        // the reader's accept; it is not a reason to change the panel on its own.
        assertTrue(ThermalPolicy.asksBeforeSaving(42f, 0, 80))
        assertTrue(ThermalPolicy.asksBeforeSaving(30f, ThermalPolicy.HOT_THERMAL_STATUS, 80))
        assertTrue(ThermalPolicy.asksBeforeSaving(38f, 0, ThermalPolicy.LOW_BATTERY_PERCENT))
        assertTrue(ThermalPolicy.asksBeforeSaving(38f, 0, 4))
        // A phone that is neither hot nor low on battery is left alone.
        assertFalse(ThermalPolicy.asksBeforeSaving(41f, 0, 80))
        assertFalse(ThermalPolicy.asksBeforeSaving(38f, 0, 16))
        assertFalse(ThermalPolicy.asksBeforeSaving(-1f, 0, -1))
        // Past the critical line there is no choice to offer.
        assertFalse(ThermalPolicy.asksBeforeSaving(45f, 0, 80))
        assertFalse(ThermalPolicy.asksBeforeSaving(50f, 0, 80))
    }

    @Test
    fun `a 120Hz panel is held at 85 and anything else at 60`() {
        assertEquals(85, ThermalPolicy.lockedRate(panelMax = 120, lowBattery = false))
        assertEquals(85, ThermalPolicy.lockedRate(panelMax = 144, lowBattery = false))
        assertEquals(60, ThermalPolicy.lockedRate(panelMax = 60, lowBattery = false))
        assertEquals(60, ThermalPolicy.lockedRate(panelMax = 90, lowBattery = false))
        // The battery decides on its own, whatever the panel can do.
        assertEquals(60, ThermalPolicy.lockedRate(panelMax = 144, lowBattery = true))
        assertEquals(60, ThermalPolicy.lockedRate(panelMax = 0, lowBattery = false))
    }

    @Test
    fun `the battery notice comes at fifteen percent`() {
        assertTrue(ThermalPolicy.isLowBattery(15))
        assertTrue(ThermalPolicy.isLowBattery(7))
        assertFalse(ThermalPolicy.isLowBattery(16))
        // No reading yet, so nothing to act on.
        assertFalse(ThermalPolicy.isLowBattery(-1))
    }

    @Test
    fun `the heat notice shows every sentence of the copy that was asked for`() {
        assertEquals(
            "สภาพความร้อนของอุปกรณ์อยู่ในระดับที่ต้องจับตามอง",
            ThermalNoticeCopy.THERMAL_HEAD,
        )
        val body = ThermalNoticeCopy.THERMAL_BODY
        assertTrue(body.startsWith("เมื่อสภาวะแวดล้อมของอุปกรณ์เข้าสู่ช่วงที่ไม่เอื้อต่อการทำงานอย่างต่อเนื่อง"))
        assertTrue(body.contains("ระบบอาจปรับสมดุลการทำงานบางส่วนของแอพโดยอัตโนมัติ"))
        assertTrue(body.contains("เพื่อให้พลังงานที่ถูกใช้ไปกับอุณหภูมิโดยรวมกลับเข้าสู่ภาวะที่เหมาะสมยิ่งขึ้น"))
        assertTrue(body.contains("ซึ่งอาจส่งผลให้ประสบการณ์การใช้งานเปลี่ยนแปลงไปชั่วคราวตามความจำเป็น"))
        assertTrue(body.contains("สามารถเลือก \"เพิกเฉย\" ได้"))
        assertTrue(body.endsWith("และทุกอย่างจะคืนสู่สภาพปกติเมื่อสิ้นสุดการใช้งานแอพพลิเคชั่นนี้"))
        // Two paragraphs, with the blank line between them kept.
        assertEquals(2, body.split("\n\n").size)
    }

    @Test
    fun `the battery notice names the 15 percent rule and offers the same way out`() {
        assertTrue(ThermalNoticeCopy.BATTERY_BODY.contains("15%"))
        assertTrue(ThermalNoticeCopy.BATTERY_BODY.contains("60Hz"))
        assertTrue(ThermalNoticeCopy.BATTERY_BODY.contains("สามารถเลือก \"เพิกเฉย\" ได้"))
        assertEquals("เปิด", ThermalNoticeCopy.ACCEPT)
        assertEquals("เพิกเฉย", ThermalNoticeCopy.IGNORE)
        assertEquals("ไม่แจ้งเตือนอีกในวันนี้", ThermalNoticeCopy.DISMISS_TODAY)
    }

    @Test
    fun `the notice ranks the trade-offs it makes and names the way back`() {
        assertEquals("แจ้งเตือนความร้อนของอุปกรณ์", ThermalNoticeCopy.THERMAL_EYEBROW)
        assertEquals("ยอมรับและเปิดโหมดประหยัดความร้อน", ThermalNoticeCopy.ACCEPT_FULL)
        val trades = ThermalNoticeCopy.THERMAL_TRADES
        assertEquals(3, trades.size)
        assertEquals(
            listOf("หยุดภาพเคลื่อนไหว", "หน้าผู้เล่นสีเดียว", "ปิดเบลอและ motion"),
            trades.map { it.title },
        )
        assertTrue(trades.all { it.effect.isNotBlank() })
        assertTrue(ThermalNoticeCopy.RATE_NOTE.contains("85Hz"))
        assertTrue(ThermalNoticeCopy.RATE_NOTE.contains("60Hz"))
        assertTrue(ThermalNoticeCopy.RATE_NOTE.contains("LOD"))
        assertTrue(ThermalNoticeCopy.RESTORE_NOTE.contains("เพิกเฉย"))
        assertTrue(ThermalNoticeCopy.BATTERY_RATE_NOTE.contains("60Hz"))
        assertEquals("กำลังอ่านอุณหภูมิ…", ThermalNoticeCopy.READING)
    }

    @Test
    fun `the secret code is a string and not an id`() {
        assertTrue(com.music.bitchord.ui.screens.UiLab.matches("Kawnew ui"))
        assertTrue(com.music.bitchord.ui.screens.UiLab.matches("  kawnew UI "))
        assertFalse(com.music.bitchord.ui.screens.UiLab.matches("KAWNEW-UI"))
        assertFalse(com.music.bitchord.ui.screens.UiLab.matches(""))
    }

    @Test
    fun `desktop mode is the desk ui mode or a second display, never a phone`() {
        val normal = android.content.res.Configuration.UI_MODE_TYPE_NORMAL
        val desk = android.content.res.Configuration.UI_MODE_TYPE_DESK
        assertFalse(com.music.bitchord.ui.perf.isDesktopEnvironment(normal, normal, 0))
        assertFalse(com.music.bitchord.ui.perf.isDesktopEnvironment(normal, null, 0))
        assertTrue(com.music.bitchord.ui.perf.isDesktopEnvironment(desk, normal, 0))
        assertTrue(com.music.bitchord.ui.perf.isDesktopEnvironment(normal, desk, 0))
        assertTrue(com.music.bitchord.ui.perf.isDesktopEnvironment(normal, normal, 2))
    }

    @Test
    fun `the phone display conserves liquid glass while the DeX display keeps it`() {
        val normal = android.content.res.Configuration.UI_MODE_TYPE_NORMAL
        val desk = android.content.res.Configuration.UI_MODE_TYPE_DESK
        // Phone display, DeX connected elsewhere: Liquid Glass off + notice.
        assertTrue(com.music.bitchord.ui.perf.conservesLiquidGlass(normal, desk, 0, true))
        assertTrue(com.music.bitchord.ui.perf.conservesLiquidGlass(normal, normal, 0, true))
        // Phone display with no desktop session: normal glass.
        assertFalse(com.music.bitchord.ui.perf.conservesLiquidGlass(normal, normal, 0, false))
        // DeX display (second display or built-in desk mode): full Liquid Glass.
        assertFalse(com.music.bitchord.ui.perf.conservesLiquidGlass(normal, desk, 2, true))
        assertFalse(com.music.bitchord.ui.perf.conservesLiquidGlass(normal, normal, 2, true))
        assertFalse(com.music.bitchord.ui.perf.conservesLiquidGlass(desk, desk, 0, false))
    }

    @Test
    fun `the desktop notice names DeX, the mode and the automatic restore`() {
        val copy = com.music.bitchord.ui.screens.DevicePerformanceNoticeCopy
        assertEquals("Device Performance Notice", copy.EYEBROW)
        assertTrue(copy.HEAD.contains("หน้าจอภายนอก"))
        assertTrue(copy.HIGHLIGHTS.contains("Samsung DeX"))
        assertTrue(copy.HIGHLIGHTS.contains("Performance Conservation Mode"))
        assertTrue(copy.RESTORE_NOTE.contains("อัตโนมัติ"))
        assertEquals(6, copy.SECTIONS.size)
    }
}
