package com.music.bitchord.ui.perf

import com.music.bitchord.ui.performance.cappedRefreshRate

/**
 * The three budgets the Beta resource limiter controls, one slider each.
 *
 * The limiter is off by default and every answer below reads 100% while it is
 * off: turning the master switch off restores the app exactly, without
 * rewriting any slider the listener had already set.
 */
enum class ResourceAxis { CPU, GPU, RAM }

/** The limiter's saved values: the master switch plus one percent per axis. */
data class ResourceBudget(
    val enabled: Boolean = false,
    val cpuPercent: Int = DEFAULT_RESOURCE_LIMIT_PERCENT,
    val gpuPercent: Int = DEFAULT_RESOURCE_LIMIT_PERCENT,
    val ramPercent: Int = DEFAULT_RESOURCE_LIMIT_PERCENT,
) {
    fun requested(axis: ResourceAxis): Int = when (axis) {
        ResourceAxis.CPU -> cpuPercent
        ResourceAxis.GPU -> gpuPercent
        ResourceAxis.RAM -> ramPercent
    }

    fun effective(axis: ResourceAxis, liquidGlass: Boolean): Int =
        effectiveResourceLimitPercent(enabled, requested(axis), axis, liquidGlass)
}

const val RESOURCE_LIMIT_MIN_PERCENT = 30
const val RESOURCE_LIMIT_MAX_PERCENT = 100
const val RESOURCE_LIMIT_STEP_PERCENT = 5

/** What a slider starts at when the limiter is first switched on. */
const val DEFAULT_RESOURCE_LIMIT_PERCENT = 75

/**
 * GPU may not go below this while Liquid Glass is on: glass recording is the
 * one GPU job whose quality the listener sees on every screen, so the slider
 * stops there until Liquid Glass itself is switched off.
 */
const val GPU_LIMIT_GLASS_FLOOR_PERCENT = 60

const val CPU_LIMIT_REFRESH_CAP_90_BELOW_PERCENT = 90
const val CPU_LIMIT_REFRESH_CAP_60_BELOW_PERCENT = 60
const val CPU_LIMIT_SINGLE_THREAD_BELOW_PERCENT = 60
const val CPU_LIMIT_REDUCED_DETAIL_AT_OR_BELOW_PERCENT = 50
const val GPU_LIMIT_REDUCED_DETAIL_BELOW_PERCENT = 80

/**
 * Lowest glass recording fraction the GPU limit may ask for. Matches
 * `GLASS_PERFORMANCE_RESOLUTION_SCALE` in LiquidGlass.kt: under a GPU limit
 * Liquid Glass drops to its own performance resolution and never below it.
 */
const val GPU_LIMIT_GLASS_MIN_SCALE = 0.25f

/** With Liquid Glass off a backdrop may be recorded at half its usual scale, not less. */
const val GPU_LIMIT_NON_GLASS_MIN_FRACTION = 0.5f

/** The glass snapshot cache never shrinks below this, so snapshots still pay for themselves. */
const val RAM_LIMIT_GLASS_SNAPSHOT_FLOOR_BYTES = 2L * 1024 * 1024

fun resourceLimitFloorPercent(axis: ResourceAxis, liquidGlass: Boolean): Int =
    if (axis == ResourceAxis.GPU && liquidGlass) GPU_LIMIT_GLASS_FLOOR_PERCENT
    else RESOURCE_LIMIT_MIN_PERCENT

fun normalizeResourceLimitPercent(value: Int): Int {
    val clamped = value.coerceIn(RESOURCE_LIMIT_MIN_PERCENT, RESOURCE_LIMIT_MAX_PERCENT)
    return ((clamped + RESOURCE_LIMIT_STEP_PERCENT / 2) / RESOURCE_LIMIT_STEP_PERCENT) *
        RESOURCE_LIMIT_STEP_PERCENT
}

/** 100 when the limiter is off; otherwise the requested step, never below the axis floor. */
fun effectiveResourceLimitPercent(
    enabled: Boolean,
    requestedPercent: Int,
    axis: ResourceAxis,
    liquidGlass: Boolean,
): Int {
    if (!enabled) return RESOURCE_LIMIT_MAX_PERCENT
    return normalizeResourceLimitPercent(requestedPercent)
        .coerceAtLeast(resourceLimitFloorPercent(axis, liquidGlass))
}

/**
 * Caps the window's refresh request under a CPU budget: each frame is main-thread
 * work, so fewer frames is the most direct CPU saving there is. Battery saver
 * and a zero request already defer to the platform and are left alone.
 */
fun refreshRequestWithCpuLimit(
    request: RefreshRequest,
    effectiveCpuPercent: Int,
    supportedRates: List<Int>,
): RefreshRequest {
    if (request.hertz == 0 || supportedRates.isEmpty()) return request
    val cap = when {
        effectiveCpuPercent < CPU_LIMIT_REFRESH_CAP_60_BELOW_PERCENT -> 60
        effectiveCpuPercent < CPU_LIMIT_REFRESH_CAP_90_BELOW_PERCENT -> 90
        else -> return request
    }
    val capped = supportedRates.cappedRefreshRate(cap)
    return if (request.hertz > capped) request.copy(hertz = capped) else request
}

/** How many threads the background analysis models may use under a CPU budget. */
fun resourceLimitedThreads(preferred: Int, effectiveCpuPercent: Int): Int = when {
    effectiveCpuPercent < CPU_LIMIT_SINGLE_THREAD_BELOW_PERCENT -> 1
    effectiveCpuPercent < CPU_LIMIT_REFRESH_CAP_90_BELOW_PERCENT -> minOf(preferred, 2)
    else -> preferred
}.coerceAtLeast(1)

/**
 * The drawing level under a resource budget. CPU at or below 50% and, with
 * Liquid Glass off, GPU below 80% drop to [DetailLevel.Reduced] (still mesh,
 * clips and dynamic blur off). While Liquid Glass is on the GPU side only
 * lowers the glass recording scale, so the glass itself stays as the listener
 * set it up.
 */
fun resourceLimitedDetailLevel(
    requested: DetailLevel,
    budget: ResourceBudget,
    liquidGlass: Boolean,
): DetailLevel {
    if (!budget.enabled || requested == DetailLevel.Minimal) return requested
    val cpu = budget.effective(ResourceAxis.CPU, liquidGlass)
    val gpu = budget.effective(ResourceAxis.GPU, liquidGlass)
    val reduce = cpu <= CPU_LIMIT_REDUCED_DETAIL_AT_OR_BELOW_PERCENT ||
        (!liquidGlass && gpu < GPU_LIMIT_REDUCED_DETAIL_BELOW_PERCENT)
    return if (reduce) DetailLevel.Reduced else requested
}

/**
 * A recorded backdrop's scale under a GPU budget. Glass never drops below
 * [GPU_LIMIT_GLASS_MIN_SCALE]; anything else never drops below half its base.
 */
fun resourceLimitedScale(
    baseScale: Float,
    budget: ResourceBudget,
    liquidGlass: Boolean,
): Float {
    if (!budget.enabled || baseScale <= 0f) return baseScale
    val gpu = budget.effective(ResourceAxis.GPU, liquidGlass)
    val floor = if (liquidGlass) GPU_LIMIT_GLASS_MIN_SCALE else baseScale * GPU_LIMIT_NON_GLASS_MIN_FRACTION
    val scaled = baseScale * gpu / RESOURCE_LIMIT_MAX_PERCENT
    return scaled.coerceAtLeast(minOf(floor, baseScale)).coerceAtMost(baseScale)
}

/** A cache budget scaled by the RAM slider, never above its base and never below the floor. */
fun resourceLimitedBytes(
    baseBytes: Long,
    budget: ResourceBudget,
    floorBytes: Long = 0L,
): Long {
    if (!budget.enabled || baseBytes <= 0L) return baseBytes
    val percent = budget.effective(ResourceAxis.RAM, liquidGlass = false)
    val scaled = baseBytes * percent / RESOURCE_LIMIT_MAX_PERCENT
    return scaled.coerceAtLeast(floorBytes).coerceAtMost(baseBytes)
}
