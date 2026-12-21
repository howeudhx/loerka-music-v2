package com.music.bitchord

import com.music.bitchord.data.NerdStats
import com.music.bitchord.playback.smart.ANALYSIS_PAUSE_THERMAL_STATUS
import com.music.bitchord.playback.smart.thermalAllowsAnalysis
import com.music.bitchord.ui.components.backdrop.GlassSnapshotCache
import com.music.bitchord.ui.components.backdrop.GlassSnapshotKey
import com.music.bitchord.ui.perf.DetailLevel
import com.music.bitchord.ui.perf.LOW_POWER_REFRESH_RATE_CAP
import com.music.bitchord.ui.perf.RefreshRequest
import com.music.bitchord.ui.perf.ResourceAxis
import com.music.bitchord.ui.perf.ResourceBudget
import com.music.bitchord.ui.perf.effectiveResourceLimitPercent
import com.music.bitchord.ui.perf.normalizeResourceLimitPercent
import com.music.bitchord.ui.perf.refreshRequestFor
import com.music.bitchord.ui.perf.resourceLimitFloorPercent
import com.music.bitchord.ui.perf.resourceLimitedBytes
import com.music.bitchord.ui.perf.resourceLimitedDetailLevel
import com.music.bitchord.ui.perf.resourceLimitedScale
import com.music.bitchord.ui.perf.resourceLimitedThreads
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The two halves of "the phone stays smooth and the badge never hangs": what
 * the window asks the panel for, and what the background analysis does instead
 * of asking the panel for less.
 *
 * These are budgets, so they are pinned here rather than described in a
 * comment: a change that hands the refresh rate back to the platform, or that
 * lets a stalled upgrade keep its badge forever, fails this file.
 */
class ThermalAndUpgradeBudgetTest {

    private val panelRates = listOf(60, 90, 120)

    @Test
    fun `nothing turned on asks for the panel's fastest mode`() {
        val request = refreshRequestFor(
            highPerformance = false,
            preferredRate = 90,
            lowPerformance = false,
            batterySaver = false,
            supportedRates = panelRates,
        )
        // A request of 0 is not "the fastest": it is the platform's own power
        // policy, whose first answer on a warm phone is 60Hz on a 120Hz panel.
        assertEquals(120, request.hertz)
        assertFalse(request.powerSavingsBalanced)
    }

    @Test
    fun `battery saver leaves the request to the platform`() {
        val request = refreshRequestFor(
            highPerformance = true,
            preferredRate = 120,
            lowPerformance = false,
            batterySaver = true,
            supportedRates = panelRates,
        )
        assertEquals(RefreshRequest.Default, request)
    }

    @Test
    fun `low performance asks for no more than the cap`() {
        val request = refreshRequestFor(
            highPerformance = false,
            preferredRate = 120,
            lowPerformance = true,
            batterySaver = false,
            supportedRates = panelRates,
        )
        assertEquals(LOW_POWER_REFRESH_RATE_CAP, request.hertz)
        assertFalse(request.powerSavingsBalanced)
    }

    @Test
    fun `analysis runs cold and steps off at moderate`() {
        assertTrue(thermalAllowsAnalysis(0))
        assertTrue(thermalAllowsAnalysis(1))
        assertFalse(thermalAllowsAnalysis(ANALYSIS_PAUSE_THERMAL_STATUS))
        // Everything hotter than the line is also off it: SEVERE, CRITICAL,
        // EMERGENCY, SHUTDOWN.
        for (status in (ANALYSIS_PAUSE_THERMAL_STATUS + 1)..6) {
            assertFalse("thermal status $status", thermalAllowsAnalysis(status))
        }
    }

    @Test
    fun `a badge whose lookup never reports still comes down`() {
        val track = "budget-test-never-reports"
        NerdStats.onLosslessRaceStart(track)
        assertTrue("badge should be up while the lookup runs", track in NerdStats.racingLossless.value)

        val dropped = NerdStats.sweepExpiredRaces(Long.MAX_VALUE)

        assertTrue("the expired badge is the one reported", track in dropped)
        assertFalse("badge must not outlive its budget", track in NerdStats.racingLossless.value)
    }

    @Test
    fun `a badge that reports back does not wait for the budget`() {
        val track = "budget-test-reports"
        NerdStats.onLosslessRaceStart(track)
        NerdStats.onLosslessRaceEnd(track)

        assertFalse(track in NerdStats.racingLossless.value)
        // And it is not still sitting in the deadline map to be swept later.
        assertFalse(track in NerdStats.sweepExpiredRaces(Long.MAX_VALUE))
    }

    @Test
    fun `resource limits are off by default and read 100 percent while off`() {
        val off = ResourceBudget()
        assertFalse(off.enabled)
        for (axis in ResourceAxis.entries) {
            assertEquals(100, off.effective(axis, liquidGlass = false))
            assertEquals(100, off.effective(axis, liquidGlass = true))
        }
        // A saved slider while off must not leak into the effective budget.
        val savedWhileOff = ResourceBudget(enabled = false, cpuPercent = 30, gpuPercent = 30, ramPercent = 30)
        assertEquals(100, savedWhileOff.effective(ResourceAxis.CPU, liquidGlass = false))
        assertEquals(100, savedWhileOff.effective(ResourceAxis.RAM, liquidGlass = false))
        assertEquals(100, savedWhileOff.effective(ResourceAxis.GPU, liquidGlass = false))
    }

    @Test
    fun `resource percent steps by five and clamps to the slider range`() {
        assertEquals(30, normalizeResourceLimitPercent(10))
        assertEquals(35, normalizeResourceLimitPercent(33))
        assertEquals(100, normalizeResourceLimitPercent(140))
        assertEquals(100, normalizeResourceLimitPercent(98))
    }

    @Test
    fun `gpu limit has a glass floor only while liquid glass is on`() {
        assertEquals(60, resourceLimitFloorPercent(ResourceAxis.GPU, liquidGlass = true))
        assertEquals(30, resourceLimitFloorPercent(ResourceAxis.GPU, liquidGlass = false))
        assertEquals(30, resourceLimitFloorPercent(ResourceAxis.CPU, liquidGlass = true))
        assertEquals(60, effectiveResourceLimitPercent(true, 30, ResourceAxis.GPU, liquidGlass = true))
        assertEquals(30, effectiveResourceLimitPercent(true, 30, ResourceAxis.GPU, liquidGlass = false))
        assertEquals(30, effectiveResourceLimitPercent(true, 30, ResourceAxis.CPU, liquidGlass = true))
    }

    @Test
    fun `cpu limit caps the refresh request to 90 then 60 and restores at 100`() {
        fun request(cpu: Int, highPerformance: Boolean = true) = refreshRequestFor(
            highPerformance = highPerformance,
            preferredRate = 120,
            lowPerformance = false,
            batterySaver = false,
            supportedRates = listOf(60, 90, 120),
            cpuLimitPercent = cpu,
        )
        assertEquals(120, request(100).hertz)
        assertEquals(90, request(85).hertz)
        assertEquals(90, request(75).hertz)
        assertEquals(60, request(50).hertz)
        // Performance mode off at full budget: the panel's fastest mode, uncapped.
        assertEquals(120, request(100, highPerformance = false).hertz)
    }

    @Test
    fun `cpu limit leaves battery saver to the platform`() {
        val request = refreshRequestFor(
            highPerformance = true,
            preferredRate = 120,
            lowPerformance = false,
            batterySaver = true,
            supportedRates = listOf(60, 90, 120),
            cpuLimitPercent = 40,
        )
        assertEquals(RefreshRequest.Default, request)
    }

    @Test
    fun `analysis threads follow the cpu budget`() {
        assertEquals(4, resourceLimitedThreads(preferred = 4, effectiveCpuPercent = 100))
        assertEquals(4, resourceLimitedThreads(preferred = 4, effectiveCpuPercent = 90))
        assertEquals(2, resourceLimitedThreads(preferred = 4, effectiveCpuPercent = 75))
        assertEquals(1, resourceLimitedThreads(preferred = 4, effectiveCpuPercent = 55))
        assertEquals(1, resourceLimitedThreads(preferred = 1, effectiveCpuPercent = 75))
    }

    @Test
    fun `gpu limit lowers glass scale to the performance floor and no further`() {
        val full = ResourceBudget(enabled = true, gpuPercent = 100)
        assertEquals(0.33f, resourceLimitedScale(0.33f, full, liquidGlass = true), 0.0001f)
        val ninety = ResourceBudget(enabled = true, gpuPercent = 90)
        assertEquals(0.297f, resourceLimitedScale(0.33f, ninety, liquidGlass = true), 0.0001f)
        // 0.33 * 0.75 = 0.2475, below the 0.25 glass performance floor.
        val seventyFive = ResourceBudget(enabled = true, gpuPercent = 75)
        assertEquals(0.25f, resourceLimitedScale(0.33f, seventyFive, liquidGlass = true), 0.0001f)
        val lowest = ResourceBudget(enabled = true, gpuPercent = 30)
        assertEquals(0.25f, resourceLimitedScale(0.25f, lowest, liquidGlass = true), 0.0001f)
        // Liquid Glass off: the menu backdrop may drop to half its base, not below.
        assertEquals(0.125f, resourceLimitedScale(0.25f, lowest, liquidGlass = false), 0.0001f)
        assertEquals(0.33f, resourceLimitedScale(0.33f, ResourceBudget(), liquidGlass = true), 0.0001f)
    }

    @Test
    fun `detail level reduces only where asked and leaves minimal alone`() {
        val cpuLow = ResourceBudget(enabled = true, cpuPercent = 50)
        assertEquals(DetailLevel.Reduced, resourceLimitedDetailLevel(DetailLevel.Full, cpuLow, liquidGlass = false))
        assertEquals(DetailLevel.Minimal, resourceLimitedDetailLevel(DetailLevel.Minimal, cpuLow, liquidGlass = true))
        val gpuLow = ResourceBudget(enabled = true, gpuPercent = 75)
        assertEquals(DetailLevel.Reduced, resourceLimitedDetailLevel(DetailLevel.Full, gpuLow, liquidGlass = false))
        // With Liquid Glass on the GPU limit only lowers its scale; detail stays full.
        assertEquals(DetailLevel.Full, resourceLimitedDetailLevel(DetailLevel.Full, gpuLow, liquidGlass = true))
        assertEquals(DetailLevel.Full, resourceLimitedDetailLevel(DetailLevel.Full, ResourceBudget(), liquidGlass = false))
    }

    @Test
    fun `ram limit shrinks cache budgets with a floor and restores at 100`() {
        val eightMb = 8L * 1024 * 1024
        val floor = 2L * 1024 * 1024
        assertEquals(eightMb, resourceLimitedBytes(eightMb, ResourceBudget(), floor))
        val low = ResourceBudget(enabled = true, ramPercent = 30)
        assertEquals(eightMb * 30 / 100, resourceLimitedBytes(eightMb, low, floor))
        assertEquals(floor, resourceLimitedBytes(4L * 1024 * 1024, low, floor))
        val full = ResourceBudget(enabled = true, ramPercent = 100)
        assertEquals(eightMb, resourceLimitedBytes(eightMb, full, floor))
    }

    @Test
    fun `lowering the glass snapshot cache budget evicts immediately`() {
        val cache = GlassSnapshotCache<String>(maxEntries = 4, maxBytes = 800L)
        fun key(id: Int) = GlassSnapshotKey(
            surfaceId = id,
            widthPx = 100,
            heightPx = 100,
            backdropRevision = 0L,
            uiRevision = 0L,
            shapeHash = 0,
            tint = 0L,
            blurPx = 0f,
            lensHeightPx = 0f,
            lensAmountPx = 0f,
            resolutionScale = 0.33f,
            depthEffect = false,
            chromaticAberration = false,
        )
        assertTrue(cache.put(key(1), "a", 300L))
        assertTrue(cache.put(key(2), "b", 300L))
        assertEquals(600L, cache.sizeBytes)
        cache.setMaxBytes(350L)
        assertEquals(350L, cache.maxBytes)
        assertTrue(cache.sizeBytes <= 350L)
        assertEquals(300L, cache.sizeBytes)
        assertTrue(cache.get(key(2)) != null)
    }
}
