package com.music.bitchord

import com.music.bitchord.ui.perf.DetailLevel
import com.music.bitchord.ui.perf.LodLevel
import com.music.bitchord.ui.perf.lodDetailFor
import com.music.bitchord.ui.perf.lowerDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class LodSettingTest {
    @Test fun `LOD off asks for no cap`() {
        assertEquals(DetailLevel.Full, lodDetailFor(false, LodLevel.Full, lowRam = false))
        assertEquals(DetailLevel.Full, lodDetailFor(false, LodLevel.Reduced, lowRam = true))
        assertEquals(DetailLevel.Full, lodDetailFor(false, LodLevel.Minimal, lowRam = true))
    }

    @Test fun `LOD on follows the chosen level`() {
        assertEquals(DetailLevel.Full, lodDetailFor(true, LodLevel.Full, lowRam = true))
        assertEquals(DetailLevel.Reduced, lodDetailFor(true, LodLevel.Reduced, lowRam = false))
        assertEquals(DetailLevel.Minimal, lodDetailFor(true, LodLevel.Minimal, lowRam = false))
    }

    @Test fun `LOD auto lowers only a low-RAM device`() {
        assertEquals(DetailLevel.Full, lodDetailFor(true, LodLevel.Auto, lowRam = false))
        assertEquals(DetailLevel.Reduced, lodDetailFor(true, LodLevel.Auto, lowRam = true))
    }

    @Test fun `the more reduced level wins`() {
        assertEquals(DetailLevel.Reduced, lowerDetail(DetailLevel.Full, DetailLevel.Reduced))
        assertEquals(DetailLevel.Reduced, lowerDetail(DetailLevel.Reduced, DetailLevel.Full))
        assertEquals(DetailLevel.Minimal, lowerDetail(DetailLevel.Minimal, DetailLevel.Reduced))
        assertEquals(DetailLevel.Minimal, lowerDetail(DetailLevel.Full, DetailLevel.Minimal))
        assertEquals(DetailLevel.Full, lowerDetail(DetailLevel.Full, DetailLevel.Full))
    }
}
