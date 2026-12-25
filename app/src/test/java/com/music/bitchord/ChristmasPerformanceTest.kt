package com.music.bitchord

import com.music.bitchord.ui.christmas.AdaptiveChristmasQuality
import com.music.bitchord.ui.christmas.ChristmasEffectLevel
import com.music.bitchord.ui.christmas.ChristmasQualityChoice
import com.music.bitchord.ui.christmas.DEFAULT_FRAME_BUDGET_NANOS
import com.music.bitchord.ui.christmas.MAX_CHRISTMAS_FLAKES
import com.music.bitchord.ui.christmas.Snowfield
import com.music.bitchord.ui.christmas.christmasEffectBudget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChristmasPerformanceTest {

    private val ms = 1_000_000L
    private val frame16 = 16 * ms
    private val slowFrame = 40 * ms

    private fun AdaptiveChristmasQuality.feed(count: Int, startNanos: Long, stepNanos: Long = frame16): Long {
        var t = startNanos
        repeat(count) {
            t += stepNanos
            onFrame(t)
        }
        return t
    }

    @Test
    fun adaptiveStartsAtBalanced() {
        assertEquals(ChristmasEffectLevel.BALANCED, AdaptiveChristmasQuality().level)
    }

    @Test
    fun adaptiveStepsDownOnlyAfterSustainedSlowWindows() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(48, 0L, slowFrame)
        // Two slow windows (2 x 24 frames) are both inside the first cooldown
        // window; one slow window alone must not move it.
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
        t = controller.feed(30, t, slowFrame)
        assertEquals(ChristmasEffectLevel.PERFORMANCE, controller.level)
    }

    @Test
    fun adaptiveWalksDownToMinimalAndStopsThere() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(400, 0L, slowFrame)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
        t = controller.feed(200, t, slowFrame)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
    }

    @Test
    fun adaptiveSingleSlowWindowDoesNotDowngrade() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(24, 0L, slowFrame)
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
        // Recover before the second slow window; nothing changes.
        controller.feed(48, t, frame16)
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
    }

    @Test
    fun adaptivePauseGapIsNotCountedAsSlowFrames() {
        val controller = AdaptiveChristmasQuality()
        controller.onFrame(0L)
        controller.onFrame(frame16)
        // Backgrounded for ten seconds.
        controller.onFrame(frame16 + 10_000 * ms)
        controller.feed(48, frame16 + 10_000 * ms, frame16)
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
    }

    @Test
    fun adaptiveDoesNotUpgradeBeforeHoldPeriod() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(200, 0L, slowFrame)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
        // Clean for just over the cooldown but under the 8 s hold.
        t = controller.feed(200, t, frame16)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
    }

    @Test
    fun adaptiveUpgradesOneStepAfterStablePeriodAndHysteresis() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(200, 0L, slowFrame)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
        // 9 seconds of clean frames at 60 fps: exactly one step up, then a
        // fresh hold is needed for the next one.
        t = controller.feed(560, t, frame16)
        assertEquals(ChristmasEffectLevel.PERFORMANCE, controller.level)
        t = controller.feed(120, t, frame16)
        assertEquals(ChristmasEffectLevel.PERFORMANCE, controller.level)
        t = controller.feed(600, t, frame16)
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
    }

    @Test
    fun adaptiveOnPauseDiscardsPartialWindow() {
        val controller = AdaptiveChristmasQuality()
        var t = controller.feed(20, 0L, slowFrame)
        controller.onPause()
        // The restarted surface has only 20 clean frames + the first window.
        t = controller.feed(30, t, frame16)
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
    }

    @Test
    fun adaptiveResetReturnsToBalanced() {
        val controller = AdaptiveChristmasQuality()
        controller.feed(200, 0L, slowFrame)
        assertEquals(ChristmasEffectLevel.MINIMAL, controller.level)
        controller.reset()
        assertEquals(ChristmasEffectLevel.BALANCED, controller.level)
    }

    @Test
    fun qualityChoiceRoundTripsAndAutoHasNoFixedLevel() {
        ChristmasQualityChoice.entries.forEach { choice ->
            assertEquals(choice, ChristmasQualityChoice.fromStorage(choice.storage))
        }
        assertNull(ChristmasQualityChoice.AUTO.manualLevel())
        assertEquals(ChristmasEffectLevel.PERFORMANCE, ChristmasQualityChoice.PERFORMANCE.manualLevel())
        assertEquals(ChristmasQualityChoice.AUTO, ChristmasQualityChoice.fromStorage("bogus"))
        assertEquals(ChristmasQualityChoice.AUTO, ChristmasQualityChoice.fromStorage(null))
    }

    @Test
    fun budgetsShrinkWithEveryLevelAndNeverExceedPool() {
        var previous = Int.MAX_VALUE
        ChristmasEffectLevel.entries.forEach { level ->
            val normal = christmasEffectBudget(level, reduceMotion = false)
            val reduced = christmasEffectBudget(level, reduceMotion = true)
            assertEquals(level, normal.level)
            assertTrue(normal.totalFlakes <= MAX_CHRISTMAS_FLAKES)
            assertTrue(normal.totalFlakes <= previous)
            previous = normal.totalFlakes
            assertEquals(normal.copy(animated = false), reduced)
        }
        assertTrue(christmasEffectBudget(ChristmasEffectLevel.MINIMAL, false).totalFlakes == 0)
        assertFalse(christmasEffectBudget(ChristmasEffectLevel.MINIMAL, false).animated)
        assertTrue(christmasEffectBudget(ChristmasEffectLevel.QUALITY, false).animated)
        assertFalse(christmasEffectBudget(ChristmasEffectLevel.QUALITY, true).animated)
    }

    @Test
    fun snowfieldConfigureClampsAndKeepsParticleIdentity() {
        val snow = Snowfield()
        snow.configure(foreground = 999, midground = 4, background = 3)
        assertEquals(16, snow.activeCount(Snowfield.LAYER_FOREGROUND))
        assertEquals(4, snow.activeCount(Snowfield.LAYER_MIDGROUND))
        assertEquals(3, snow.activeCount(Snowfield.LAYER_BACKGROUND))
        snow.configure(foreground = 4, midground = 0, background = 0)
        assertEquals(4, snow.activeCount(Snowfield.LAYER_FOREGROUND))
        assertEquals(0, snow.activeCount(Snowfield.LAYER_MIDGROUND))
        assertEquals(0, snow.activeCount(Snowfield.LAYER_BACKGROUND))
        // Shrinking the level does not move the particles that remain.
        val idx = snow.startOf(Snowfield.LAYER_FOREGROUND)
        val yBefore = snow.yAt(idx)
        snow.configure(foreground = 2, midground = 0, background = 0)
        assertEquals(yBefore, snow.yAt(idx), 0f)
        snow.configure(foreground = 10, midground = 4, background = 2)
        assertEquals(yBefore, snow.yAt(idx), 0f)
    }

    @Test
    fun snowfieldStepClampsGapsAndKeepsFlakesInBounds() {
        val snow = Snowfield()
        snow.configure(foreground = 16, midground = 24, background = 18)
        snow.step(30 * ms)
        assertEquals(0.03f, snow.timeSeconds, 0.0001f)
        // A ten-second gap must advance no further than the 48 ms clamp.
        snow.step(10_000 * ms)
        assertEquals(0.078f, snow.timeSeconds, 0.0001f)
        repeat(2_000) { snow.step(48 * ms) }
        for (layer in 0..2) {
            val start = snow.startOf(layer)
            for (i in start until start + snow.activeCount(layer)) {
                val y = snow.yAt(i)
                assertTrue("flake $i escaped bounds: $y", y > -0.2f && y < 1.2f)
            }
        }
    }

    @Test
    fun snowfieldIgnoresNonPositiveSteps() {
        val snow = Snowfield()
        snow.configure(foreground = 8, midground = 8, background = 8)
        val y = snow.yAt(0)
        snow.step(0L)
        snow.step(-20 * ms)
        assertEquals(0f, snow.timeSeconds, 0f)
        assertEquals(y, snow.yAt(0), 0f)
    }
}
