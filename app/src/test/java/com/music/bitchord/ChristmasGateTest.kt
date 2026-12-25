package com.music.bitchord

import com.music.bitchord.ui.christmas.ChristmasEffectLevel
import com.music.bitchord.ui.christmas.ChristmasGate
import com.music.bitchord.ui.christmas.ChristmasQualityChoice
import com.music.bitchord.ui.christmas.ChristmasQualityRuntime
import com.music.bitchord.ui.christmas.AdaptiveChristmasQuality
import com.music.bitchord.ui.christmas.CHRISTMAS_GATE_URL
import com.music.bitchord.ui.christmas.christmasAvailable
import com.music.bitchord.ui.christmas.parseChristmasGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChristmasGateTest {

    @Test
    fun parsesPlainTrueAndFalse() {
        assertEquals(true, parseChristmasGate("true"))
        assertEquals(true, parseChristmasGate("true\n"))
        assertEquals(true, parseChristmasGate(" TRUE "))
        assertEquals(false, parseChristmasGate("false"))
        assertEquals(false, parseChristmasGate("\nfalse\r\n"))
    }

    @Test
    fun rejectsAnythingThatIsNotADecision() {
        assertNull(parseChristmasGate(null))
        assertNull(parseChristmasGate(""))
        assertNull(parseChristmasGate("1"))
        assertNull(parseChristmasGate("{\"christmas\":true}"))
        assertNull(parseChristmasGate("maybe"))
    }

    @Test
    fun gateUrlPointsAtTheApiRepository() {
        assertEquals(
            "https://raw.githubusercontent.com/howeudhx/Api/refs/heads/main/Christmas.json",
            CHRISTMAS_GATE_URL,
        )
    }

    @Test
    fun unavailableByDefaultUntilTheApiSaysTrue() {
        ChristmasGate.resetForTest()
        assertFalse(ChristmasGate.available.value)
        ChristmasGate.apply(true)
        assertTrue(ChristmasGate.available.value)
    }

    @Test
    fun falseClosesTheGateAndStopsEffects() {
        ChristmasGate.resetForTest()
        ChristmasQualityRuntime.shared.configure(ChristmasQualityChoice.AUTO, adaptiveEnabled = true)
        ChristmasQualityRuntime.shared.reset()
        ChristmasGate.apply(true)
        ChristmasGate.apply(false)
        assertFalse(ChristmasGate.available.value)
        assertEquals(ChristmasEffectLevel.BALANCED, ChristmasQualityRuntime.shared.level.value)
        // A later network failure keeps the gate closed rather than reopening it.
        ChristmasGate.apply(null)
        assertFalse(ChristmasGate.available.value)
        ChristmasGate.resetForTest()
    }

    @Test
    fun networkFailureKeepsTheLastKnownDecision() {
        ChristmasGate.resetForTest()
        ChristmasGate.apply(true)
        ChristmasGate.apply(null)
        assertTrue(ChristmasGate.available.value)
        ChristmasGate.resetForTest()
    }

    @Test
    fun christmasDrawsOnlyWhenThemeBetaAndGateAreAllOn() {
        assertTrue(christmasAvailable(themeOn = true, betaDesignOn = true, gateOpen = true))
        assertFalse(christmasAvailable(themeOn = false, betaDesignOn = true, gateOpen = true))
        assertFalse(christmasAvailable(themeOn = true, betaDesignOn = false, gateOpen = true))
        assertFalse(christmasAvailable(themeOn = true, betaDesignOn = true, gateOpen = false))
    }

    @Test
    fun runtimeHonoursManualChoiceAndAutoAdaptation() {
        val runtime = ChristmasQualityRuntime(AdaptiveChristmasQuality())
        runtime.configure(ChristmasQualityChoice.PERFORMANCE, adaptiveEnabled = false)
        assertEquals(ChristmasEffectLevel.PERFORMANCE, runtime.level.value)
        // Frames do not move a manual level.
        var t = 0L
        repeat(120) {
            t += 40_000_000L
            runtime.onFrame(t)
        }
        assertEquals(ChristmasEffectLevel.PERFORMANCE, runtime.level.value)

        runtime.configure(ChristmasQualityChoice.AUTO, adaptiveEnabled = true)
        assertEquals(ChristmasEffectLevel.BALANCED, runtime.level.value)
        t = 0L
        repeat(120) {
            t += 40_000_000L
            runtime.onFrame(t)
        }
        assertTrue(runtime.level.value.step > ChristmasEffectLevel.BALANCED.step)

        runtime.configure(ChristmasQualityChoice.QUALITY, adaptiveEnabled = true)
        assertEquals(ChristmasEffectLevel.QUALITY, runtime.level.value)
        runtime.reset()
        assertEquals(ChristmasEffectLevel.BALANCED, runtime.level.value)
    }
}
