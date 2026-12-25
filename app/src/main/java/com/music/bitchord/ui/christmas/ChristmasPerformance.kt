package com.music.bitchord.ui.christmas

import kotlin.math.sin

/** The four Christmas effect levels, best first. */
enum class ChristmasEffectLevel(val step: Int) {
    QUALITY(0),
    BALANCED(1),
    PERFORMANCE(2),
    MINIMAL(3),
    ;

    fun worse(): ChristmasEffectLevel? = entries.getOrNull(step + 1)
    fun better(): ChristmasEffectLevel? = entries.getOrNull(step - 1)
}

/** What the Beta setting stores. [AUTO] leaves the level to [AdaptiveChristmasQuality]. */
enum class ChristmasQualityChoice(val storage: String) {
    AUTO("auto"),
    QUALITY("quality"),
    BALANCED("balanced"),
    PERFORMANCE("performance"),
    MINIMAL("minimal"),
    ;

    fun manualLevel(): ChristmasEffectLevel? = when (this) {
        AUTO -> null
        QUALITY -> ChristmasEffectLevel.QUALITY
        BALANCED -> ChristmasEffectLevel.BALANCED
        PERFORMANCE -> ChristmasEffectLevel.PERFORMANCE
        MINIMAL -> ChristmasEffectLevel.MINIMAL
    }

    companion object {
        fun fromStorage(raw: String?): ChristmasQualityChoice =
            entries.firstOrNull { it.storage == raw } ?: AUTO
    }
}

/**
 * What one level draws. Counts are small on purpose: snow is a header-only
 * accent, not a full-screen particle system, and every flake is a flat dot
 * rather than a blurred layer.
 */
data class ChristmasEffectBudget(
    val level: ChristmasEffectLevel,
    val foregroundFlakes: Int,
    val midgroundFlakes: Int,
    val backgroundFlakes: Int,
    val softGlow: Boolean,
    val sparkles: Int,
    val santaBadge: Boolean,
    val giftBadge: Boolean,
    val silverRim: Boolean,
    val ambientLights: Boolean,
    val animated: Boolean,
) {
    val totalFlakes: Int get() = foregroundFlakes + midgroundFlakes + backgroundFlakes
}

/** Largest flake count of any level: the size of the one pool the renderer reuses. */
const val MAX_CHRISTMAS_FLAKES = 58

/**
 * The budget for a level. Reduced motion keeps the same still decorations —
 * the header, badges and rim are not motion — and only stops the animation.
 * MINIMAL keeps just the static accents: no snow, no twinkle, no drifting
 * light; it never turns the theme's identity off entirely.
 */
fun christmasEffectBudget(level: ChristmasEffectLevel, reduceMotion: Boolean): ChristmasEffectBudget = when (level) {
    ChristmasEffectLevel.QUALITY -> ChristmasEffectBudget(
        level = level,
        foregroundFlakes = 16,
        midgroundFlakes = 24,
        backgroundFlakes = 18,
        softGlow = true,
        sparkles = 8,
        santaBadge = true,
        giftBadge = true,
        silverRim = true,
        ambientLights = true,
        animated = !reduceMotion,
    )
    ChristmasEffectLevel.BALANCED -> ChristmasEffectBudget(
        level = level,
        foregroundFlakes = 10,
        midgroundFlakes = 16,
        backgroundFlakes = 12,
        softGlow = true,
        sparkles = 4,
        santaBadge = true,
        giftBadge = true,
        silverRim = true,
        ambientLights = true,
        animated = !reduceMotion,
    )
    ChristmasEffectLevel.PERFORMANCE -> ChristmasEffectBudget(
        level = level,
        foregroundFlakes = 6,
        midgroundFlakes = 8,
        backgroundFlakes = 6,
        softGlow = false,
        sparkles = 1,
        santaBadge = true,
        giftBadge = false,
        silverRim = true,
        ambientLights = false,
        animated = !reduceMotion,
    )
    ChristmasEffectLevel.MINIMAL -> ChristmasEffectBudget(
        level = level,
        foregroundFlakes = 0,
        midgroundFlakes = 0,
        backgroundFlakes = 0,
        softGlow = false,
        sparkles = 0,
        santaBadge = true,
        giftBadge = false,
        silverRim = true,
        ambientLights = false,
        animated = false,
    )
}

/** 60 fps frame budget, the jank threshold Compose's own smoothness work uses. */
const val DEFAULT_FRAME_BUDGET_NANOS: Long = 16_666_667L

/** How much slower than the budget a window must average to be called slow. */
const val SLOW_FRAME_FACTOR: Float = 1.6f

/** Windows in a row that must be slow before the controller steps down. */
const val DOWNGRADE_WINDOWS: Int = 2

/** Clean time needed before the controller steps back up one level. */
const val UPGRADE_HOLD_NANOS: Long = 8_000_000_000L

/** Minimum time between any two level changes. */
const val QUALITY_COOLDOWN_NANOS: Long = 3_000_000_000L

/**
 * Picks the Christmas effect level from measured frame pacing.
 *
 * It starts at BALANCED. It steps down one level after [downgradeWindows]
 * consecutive windows whose average frame interval is slower than
 * [slowFactor] x the frame budget, and steps up one level only after
 * [upgradeHoldNanos] of clean windows — the asymmetry is the hysteresis, so
 * a phone near the edge settles low instead of flickering between levels.
 * Any two changes are at least [cooldownNanos] apart and evaluation happens
 * once per window (24 frames), never per frame.
 *
 * Gaps longer than [pauseGapNanos] mean the surface was not drawing (app in
 * the background, screen off, or the frame clock restarted), so they start a
 * fresh window rather than being averaged in as slow frames.
 */
class AdaptiveChristmasQuality(
    private val frameBudgetNanos: Long = DEFAULT_FRAME_BUDGET_NANOS,
    private val slowFactor: Float = SLOW_FRAME_FACTOR,
    private val windowFrames: Int = 24,
    private val downgradeWindows: Int = DOWNGRADE_WINDOWS,
    private val upgradeHoldNanos: Long = UPGRADE_HOLD_NANOS,
    private val cooldownNanos: Long = QUALITY_COOLDOWN_NANOS,
    private val pauseGapNanos: Long = 250_000_000L,
) {
    var level: ChristmasEffectLevel = ChristmasEffectLevel.BALANCED
        private set

    private var lastFrameNanos = NO_FRAME
    private var windowSumNanos = 0L
    private var framesInWindow = 0
    private var slowWindows = 0
    private var cleanStreak = true
    private var stableSinceNanos = NO_FRAME
    private var lastChangeNanos = NO_FRAME

    /** Feeds one rendered frame timestamp and returns the level to draw with. */
    fun onFrame(frameTimeNanos: Long): ChristmasEffectLevel {
        if (lastFrameNanos == NO_FRAME) {
            lastFrameNanos = frameTimeNanos
            return level
        }
        val delta = frameTimeNanos - lastFrameNanos
        lastFrameNanos = frameTimeNanos
        if (delta <= 0L || delta > pauseGapNanos) {
            resetWindow()
            return level
        }
        windowSumNanos += delta.coerceAtMost(MAX_COUNTED_FRAME_NANOS)
        framesInWindow++
        if (framesInWindow >= windowFrames) evaluate(frameTimeNanos)
        return level
    }

    private fun evaluate(nowNanos: Long) {
        val average = windowSumNanos / framesInWindow
        val slow = average > frameBudgetNanos * slowFactor
        resetWindow()
        val cooledDown = lastChangeNanos == NO_FRAME || nowNanos - lastChangeNanos >= cooldownNanos
        if (slow) {
            slowWindows++
            cleanStreak = false
            stableSinceNanos = NO_FRAME
            if (slowWindows >= downgradeWindows && cooledDown) {
                val next = level.worse()
                if (next != null) {
                    level = next
                    lastChangeNanos = nowNanos
                    slowWindows = 0
                }
            }
            return
        }
        slowWindows = 0
        if (level == ChristmasEffectLevel.QUALITY) return
        if (!cleanStreak) {
            cleanStreak = true
            stableSinceNanos = nowNanos
            return
        }
        if (stableSinceNanos == NO_FRAME) stableSinceNanos = nowNanos
        if (cooledDown && nowNanos - stableSinceNanos >= upgradeHoldNanos) {
            val next = level.better()
            if (next != null) {
                level = next
                lastChangeNanos = nowNanos
                stableSinceNanos = nowNanos
            }
        }
    }

    /** The surface stopped drawing: drop partial windows so resume starts clean. */
    fun onPause() {
        lastFrameNanos = NO_FRAME
        resetWindow()
        slowWindows = 0
        cleanStreak = true
        stableSinceNanos = NO_FRAME
    }

    /** Back to the starting level and fresh measurement state. */
    fun reset() {
        level = ChristmasEffectLevel.BALANCED
        lastFrameNanos = NO_FRAME
        resetWindow()
        slowWindows = 0
        cleanStreak = true
        stableSinceNanos = NO_FRAME
        lastChangeNanos = NO_FRAME
    }

    private fun resetWindow() {
        windowSumNanos = 0L
        framesInWindow = 0
    }

    private companion object {
        const val NO_FRAME = Long.MIN_VALUE
        const val MAX_COUNTED_FRAME_NANOS = 100_000_000L
    }
}

/**
 * Fixed-capacity snow particle pool. Positions live in plain FloatArrays, so a
 * frame step allocates nothing and changing the level only changes how many of
 * the pre-seeded particles are drawn: flakes already on screen keep their
 * place instead of jumping when the count drops or grows.
 *
 * Layers are stored in three fixed segments (background, midground,
 * foreground), so a flake never changes layer either.
 */
class Snowfield(
    private val backgroundCapacity: Int = 18,
    private val midgroundCapacity: Int = 24,
    private val foregroundCapacity: Int = 16,
) {
    val capacity: Int = backgroundCapacity + midgroundCapacity + foregroundCapacity

    private val baseX = FloatArray(capacity)
    private val y = FloatArray(capacity)
    private val speed = FloatArray(capacity)
    private val sway = FloatArray(capacity)
    private val phase = FloatArray(capacity)
    private val radius = FloatArray(capacity)
    private val activeCount = IntArray(3)

    /** Seconds the field has been stepped; frozen while the surface is not drawing. */
    var timeSeconds: Float = 0f
        private set

    init {
        var index = 0
        repeat(backgroundCapacity) { seed(index++, LAYER_BACKGROUND) }
        repeat(midgroundCapacity) { seed(index++, LAYER_MIDGROUND) }
        repeat(foregroundCapacity) { seed(index++, LAYER_FOREGROUND) }
    }

    private fun seed(index: Int, layer: Int) {
        baseX[index] = pseudo(index, 1).coerceIn(0.02f, 0.98f)
        y[index] = pseudo(index, 2)
        speed[index] = when (layer) {
            LAYER_BACKGROUND -> 0.030f + pseudo(index, 3) * 0.030f
            LAYER_MIDGROUND -> 0.060f + pseudo(index, 3) * 0.040f
            else -> 0.100f + pseudo(index, 3) * 0.060f
        }
        sway[index] = when (layer) {
            LAYER_BACKGROUND -> 0.010f + pseudo(index, 4) * 0.020f
            LAYER_MIDGROUND -> 0.015f + pseudo(index, 4) * 0.025f
            else -> 0.020f + pseudo(index, 4) * 0.030f
        }
        phase[index] = pseudo(index, 5) * TWO_PI
        radius[index] = when (layer) {
            LAYER_BACKGROUND -> 0.034f + pseudo(index, 6) * 0.016f
            LAYER_MIDGROUND -> 0.018f + pseudo(index, 6) * 0.012f
            else -> 0.009f + pseudo(index, 6) * 0.007f
        }
    }

    /** How many flakes each layer shows now. Counts above a layer's capacity clamp. */
    fun configure(foreground: Int, midground: Int, background: Int) {
        activeCount[LAYER_FOREGROUND] = foreground.coerceIn(0, foregroundCapacity)
        activeCount[LAYER_MIDGROUND] = midground.coerceIn(0, midgroundCapacity)
        activeCount[LAYER_BACKGROUND] = background.coerceIn(0, backgroundCapacity)
    }

    /** Advances every active flake. A long gap is clamped so resume never jumps. */
    fun step(deltaNanos: Long) {
        if (deltaNanos <= 0L) return
        val dt = deltaNanos.coerceAtMost(MAX_STEP_NANOS) / 1_000_000_000f
        timeSeconds += dt
        for (layer in 0..2) {
            val start = startOf(layer)
            val end = start + activeCount[layer]
            for (i in start until end) {
                var next = y[i] + speed[i] * dt
                if (next > WRAP_BOTTOM) next -= WRAP_SPAN
                y[i] = next
            }
        }
    }

    fun startOf(layer: Int): Int = when (layer) {
        LAYER_BACKGROUND -> 0
        LAYER_MIDGROUND -> backgroundCapacity
        else -> backgroundCapacity + midgroundCapacity
    }

    fun activeCount(layer: Int): Int = activeCount[layer]

    fun yAt(index: Int): Float = y[index]

    /** Normalized horizontal position including the sideways drift at the current time. */
    fun xAt(index: Int): Float {
        val w = 0.6f + (phase[index] / TWO_PI) * 0.8f
        return baseX[index] + sin(timeSeconds * w + phase[index]) * sway[index]
    }

    /** Flake radius as a fraction of the header height. */
    fun radiusAt(index: Int): Float = radius[index]

    private fun pseudo(index: Int, salt: Int): Float {
        var x = (index + 1) * 374_761_393 + (salt + 1) * 668_265_263
        x = (x xor (x ushr 13)) * 1_274_126_177
        x = x xor (x ushr 16)
        return (x and 0xFFFF) / 65_536f
    }

    companion object {
        const val LAYER_BACKGROUND = 0
        const val LAYER_MIDGROUND = 1
        const val LAYER_FOREGROUND = 2
        const val MAX_STEP_NANOS = 48_000_000L
        private const val WRAP_BOTTOM = 1.08f
        private const val WRAP_SPAN = 1.16f
        private const val TWO_PI = 6.2831855f
    }
}
