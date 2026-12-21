package com.music.bitchord.ui.perf

import com.music.bitchord.ui.performance.cappedRefreshRate
import com.music.bitchord.ui.performance.nearestRefreshRate

/**
 * What the window asks the display for.
 *
 * @property hertz the rate to request, or 0 for "no preference", which leaves
 *   the panel to the platform.
 * @property powerSavingsBalanced true while the frame-rate request may be
 *   traded for power — the platform is then free to hand back less than asked.
 */
data class RefreshRequest(val hertz: Int, val powerSavingsBalanced: Boolean) {
    companion object {
        /** Nothing asked for: the panel runs at whatever the platform chooses. */
        val Default = RefreshRequest(hertz = 0, powerSavingsBalanced = true)
    }
}

/** Low Performance never asks the window for more than this, whatever the panel can do. */
const val LOW_POWER_REFRESH_RATE_CAP = 90

/**
 * The drawing level for the whole app, from the two switches that decide it.
 * Low Performance is the user saying "as cheap as it gets" and wins outright;
 * battery saver is the system asking for less and is honoured until it is off.
 */
fun detailLevelFor(lowPerformance: Boolean, batterySaver: Boolean): DetailLevel = when {
    lowPerformance -> DetailLevel.Minimal
    batterySaver -> DetailLevel.Reduced
    else -> DetailLevel.Full
}

/**
 * The window's refresh request.
 *
 * Battery saver comes first: while it is on the platform is the one capping
 * the rate, and asking for a high rate on top of it only fights the cap. That
 * is also why the answer is recomputed on every power-state change instead of
 * being kept: the request that follows saver being turned off is the user's
 * own preference again, so the panel does not stay where the saver put it.
 *
 * Asking for nothing is not free: a window with no request is a window the
 * platform answers with its own power policy, and the first thing that policy
 * spends when the phone gets warm is the refresh rate — the panel drops to
 * 60Hz on a device that can do 120. So the ordinary case asks for the panel's
 * fastest mode and says the request may not be traded for power. That gives up
 * the OS's heat fallback, which is the point: heat is answered by not starting
 * background work (see [com.music.bitchord.playback.smart.TrackAnalyzer]),
 * not by halving the frame rate of the thing on screen.
 *
 * @param supportedRates the panel's own modes, ascending.
 * @param cpuLimitPercent the effective Beta CPU limit (100 when the limiter is
 *   off); below its thresholds the chosen rate is capped, see
 *   [refreshRequestWithCpuLimit].
 */
fun refreshRequestFor(
    highPerformance: Boolean,
    preferredRate: Int,
    lowPerformance: Boolean,
    batterySaver: Boolean,
    supportedRates: List<Int>,
    cpuLimitPercent: Int = RESOURCE_LIMIT_MAX_PERCENT,
): RefreshRequest {
    val request = when {
        // A detached view has no display and no modes to choose from: ask nothing
        // rather than ask for the fallback that [cappedRefreshRate] returns.
        supportedRates.isEmpty() -> RefreshRequest.Default
        batterySaver -> RefreshRequest.Default
        lowPerformance -> RefreshRequest(supportedRates.cappedRefreshRate(LOW_POWER_REFRESH_RATE_CAP), false)
        highPerformance -> RefreshRequest(supportedRates.nearestRefreshRate(preferredRate), false)
        else -> RefreshRequest(supportedRates.max(), false)
    }
    return refreshRequestWithCpuLimit(request, cpuLimitPercent, supportedRates)
}
