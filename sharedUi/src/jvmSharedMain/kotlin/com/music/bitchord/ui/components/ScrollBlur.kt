package com.music.bitchord.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.ui.perf.DetailLevel
import com.music.bitchord.ui.perf.LocalDetailLevel
import com.music.bitchord.ui.player.PlayerSettings
import kotlin.math.abs
import kotlin.math.exp
import kotlinx.coroutines.flow.collectLatest

// A vertical smear, along the axis the list moves, not a frosted-glass blur:
// the radius grows with how fast the list is travelling, so a slow drag stays
// sharp and a real scroll picks up a clear trailing smear. The ceiling is
// generous on purpose — 18 dp at 100 %, so about 7 dp at the 40 % default on a
// 60 Hz screen — because a smear too faint to see helps nothing.
private const val BLUR_START_PX_PER_S = 120f
private const val BLUR_FULL_PX_PER_S = 2400f
private const val BLUR_SMOOTHING_SECONDS = 0.05f
private const val BLUR_STEP_COUNT = 8
private val BLUR_MAX_DP = 18.dp

private class ItemOffset(val index: Int, val offset: Int)

/**
 * Pixels the list moved between two frames, from an item both frames can see.
 * An item that scrolled out changes the first visible index, which says
 * nothing about distance; an item still on screen moved by exactly the scroll
 * distance, across item boundaries and all.
 */
private fun frameScrollDelta(previous: List<ItemOffset>, current: List<ItemOffset>): Int {
    if (previous.isEmpty() || current.isEmpty()) return 0
    var previousIndex = 0
    for (item in current) {
        while (previousIndex < previous.size && previous[previousIndex].index < item.index) {
            previousIndex++
        }
        if (previousIndex < previous.size && previous[previousIndex].index == item.index) {
            return item.offset - previous[previousIndex].offset
        }
    }
    return 0
}

/**
 * Motion blur on a browse list while it scrolls; strength lives in Performance settings.
 *
 * One shared speed meter per list: a single frame loop feeds one smoothed
 * speed, and every row's layer just reads it. The meter used to live in each
 * row — N rows each mapping the whole visible window into a fresh list every
 * frame — which put N allocations and N frame callbacks on exactly the frames
 * a scroll had already made busiest, and that was the stutter both with the
 * blur on and, from the layer-per-row, with it off.
 */
private class ScrollSpeedMeter {
    val speed = mutableFloatStateOf(0f)

    fun stop() {
        speed.floatValue = 0f
    }
}

@Composable
private fun Modifier.scrollMotionBlurBy(
    visibleItems: () -> List<ItemOffset>,
    isScrolling: () -> Boolean,
): Modifier {
    val enabled by PlayerSettings.scrollMotionBlur.collectAsStateWithLifecycle()
    val strength by PlayerSettings.scrollMotionBlurStrength.collectAsStateWithLifecycle()
    val reduceAnimation by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val detail = LocalDetailLevel.current
    val allowed = enabled && detail == DetailLevel.Full && !reduceAnimation && !reduceDynamicBlur
    val density = LocalDensity.current
    val maxRadiusPx = with(density) {
        (BLUR_MAX_DP * (strength.coerceIn(10, 100) / 100f)).toPx()
    }
    val effects = remember(maxRadiusPx) {
        List(BLUR_STEP_COUNT) { index ->
            val radius = maxRadiusPx * (index + 1) / BLUR_STEP_COUNT
            // Blur only down the scroll axis: a horizontal radius would smear
            // letters sideways and read as a frosted pane, not as motion.
            BlurEffect(0f, radius, TileMode.Decal)
        }
    }
    val meter = remember { ScrollSpeedMeter() }
    val lastStep = remember { intArrayOf(-1) }
    val latestVisibleItems = rememberUpdatedState(visibleItems)
    val latestScrolling = rememberUpdatedState(isScrolling)
    LaunchedEffect(allowed) {
        if (!allowed) {
            meter.stop()
            return@LaunchedEffect
        }
        snapshotFlow { latestScrolling.value.invoke() }.collectLatest { scrolling ->
            // The frame the list stops is the frame the blur goes, so nothing
            // is left smeared behind a list sitting still.
            if (!scrolling) {
                meter.stop()
                return@collectLatest
            }
            var previous = latestVisibleItems.value()
            var lastNanos = 0L
            var smoothed = 0f
            while (true) {
                withFrameNanos { now ->
                    val current = latestVisibleItems.value()
                    if (lastNanos != 0L) {
                        val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                        val instant = abs(frameScrollDelta(previous, current)) / dt
                        val blend = 1f - exp(-dt / BLUR_SMOOTHING_SECONDS)
                        smoothed += (instant - smoothed) * blend
                        meter.speed.floatValue = smoothed
                    }
                    previous = current
                    lastNanos = now
                }
            }
        }
    }
    // With the blur off there is no layer worth keeping: a graphicsLayer on
    // every row is one more layer the frame walks for nothing, and it was the
    // whole off-state cost. The early return skips it.
    if (!allowed) return this
    return graphicsLayer {
        val fraction = ((meter.speed.floatValue - BLUR_START_PX_PER_S) /
            (BLUR_FULL_PX_PER_S - BLUR_START_PX_PER_S)).coerceIn(0f, 1f)
        val eased = fraction * fraction * (3f - 2f * fraction)
        val step = if (eased <= 0.01f) -1 else {
            (eased * BLUR_STEP_COUNT).toInt().coerceIn(0, BLUR_STEP_COUNT - 1)
        }
        // Only a step change touches the layer; a faster speed inside the same
        // band must not invalidate it.
        if (step != lastStep[0]) {
            lastStep[0] = step
            renderEffect = if (step < 0) null else effects[step]
        }
    }
}

/** Motion blur on a browse list while it scrolls; strength lives in Performance settings. */
@Composable
fun Modifier.scrollMotionBlur(state: LazyListState): Modifier = scrollMotionBlurBy(
    visibleItems = {
        state.layoutInfo.visibleItemsInfo.map { ItemOffset(it.index, it.offset) }
    },
    isScrolling = { state.isScrollInProgress },
)

/** Motion blur on a grid while it scrolls; strength lives in Performance settings. */
@Composable
fun Modifier.scrollMotionBlur(state: LazyGridState): Modifier = scrollMotionBlurBy(
    visibleItems = {
        state.layoutInfo.visibleItemsInfo.map { ItemOffset(it.index, it.offset.y) }
    },
    isScrolling = { state.isScrollInProgress },
)
