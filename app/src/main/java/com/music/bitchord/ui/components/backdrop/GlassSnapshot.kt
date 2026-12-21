package com.music.bitchord.ui.components.backdrop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.IntSize
import com.music.bitchord.ui.perf.RAM_LIMIT_GLASS_SNAPSHOT_FLOOR_BYTES
import com.music.bitchord.ui.perf.ResourceBudget
import com.music.bitchord.ui.perf.resourceLimitedBytes
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** The three states of the cached render snapshot system. */
enum class GlassRenderState {
    /** Real Liquid Glass, drawn live every frame. */
    LIVE_RENDER,
    /** The cached glass decoration is painted; live content draws on top of it. */
    SNAPSHOT_MODE,
    /** Back on the live renderer after a snapshot, waiting for a stable frame to capture. */
    RESTORING,
}

/**
 * What a snapshot belongs to. Two snapshots with different identities can never
 * stand in for each other: a different surface, shape, tint or effect parameter
 * is a different picture.
 */
data class GlassSnapshotIdentity(
    val surfaceId: Int,
    val shapeHash: Int,
    val tint: Long,
    val blurPx: Float,
    val lensHeightPx: Float,
    val lensAmountPx: Float,
    val resolutionScale: Float,
    val depthEffect: Boolean,
    val chromaticAberration: Boolean,
)

/**
 * The complete validity key of one cached glass composite. A snapshot is only
 * drawn while every field still matches the live surface: its size, the
 * backdrop content behind it, the app's UI revision (player, route, song,
 * theme, bar state), and its own shape/tint/effect parameters.
 */
data class GlassSnapshotKey(
    val surfaceId: Int,
    val widthPx: Int,
    val heightPx: Int,
    val backdropRevision: Long,
    val uiRevision: Long,
    val shapeHash: Int,
    val tint: Long,
    val blurPx: Float,
    val lensHeightPx: Float,
    val lensAmountPx: Float,
    val resolutionScale: Float,
    val depthEffect: Boolean,
    val chromaticAberration: Boolean,
)

fun glassSnapshotKey(
    identity: GlassSnapshotIdentity,
    size: IntSize,
    backdropRevision: Long,
    uiRevision: Long,
): GlassSnapshotKey? {
    if (size.width <= 0 || size.height <= 0) return null
    return GlassSnapshotKey(
        surfaceId = identity.surfaceId,
        widthPx = size.width,
        heightPx = size.height,
        backdropRevision = backdropRevision,
        uiRevision = uiRevision,
        shapeHash = identity.shapeHash,
        tint = identity.tint,
        blurPx = identity.blurPx,
        lensHeightPx = identity.lensHeightPx,
        lensAmountPx = identity.lensAmountPx,
        resolutionScale = identity.resolutionScale,
        depthEffect = identity.depthEffect,
        chromaticAberration = identity.chromaticAberration,
    )
}

/**
 * Bounded LRU cache for rendered glass snapshots. Kept generic so the eviction
 * rules are testable on the JVM without an Android bitmap.
 */
class GlassSnapshotCache<T : Any>(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    maxBytes: Long = DEFAULT_MAX_BYTES,
) {
    var maxBytes: Long = maxBytes
        private set

    /** Lower or raise the budget; lowering evicts straight away so the memory is returned now. */
    fun setMaxBytes(limit: Long) {
        maxBytes = limit.coerceAtLeast(0L)
        trimTo(maxEntries, maxBytes)
    }

    private class Entry<T>(val value: T, val bytes: Long)

    private val entries = LinkedHashMap<GlassSnapshotKey, Entry<T>>(16, 0.75f, true)

    var sizeBytes: Long = 0L
        private set

    val size: Int get() = entries.size

    fun get(key: GlassSnapshotKey): T? = entries[key]?.value

    fun put(key: GlassSnapshotKey, value: T, bytes: Long): Boolean {
        if (bytes <= 0L || bytes > maxBytes || maxEntries <= 0) return false
        entries.remove(key)?.let { sizeBytes -= it.bytes }
        entries[key] = Entry(value, bytes)
        sizeBytes += bytes
        trimTo(maxEntries, maxBytes)
        return entries.containsKey(key)
    }

    fun remove(key: GlassSnapshotKey) {
        entries.remove(key)?.let { sizeBytes -= it.bytes }
    }

    fun clear() {
        entries.clear()
        sizeBytes = 0L
    }

    fun trimTo(maxEntriesLimit: Int = maxEntries, maxBytesLimit: Long = maxBytes) {
        val iterator = entries.entries.iterator()
        while (iterator.hasNext() && (entries.size > maxEntriesLimit || sizeBytes > maxBytesLimit)) {
            val entry = iterator.next()
            sizeBytes -= entry.value.bytes
            iterator.remove()
        }
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 12
        const val DEFAULT_MAX_BYTES = 8L * 1024 * 1024
    }
}

/**
 * Process-wide memory cache of glass composites. Snapshots live only in memory
 * (no disk), bounded to a few megabytes, and are cleared when Optimize is
 * switched off, when the app goes to the background, or when memory is tight.
 */
object GlassSnapshotMemory {
    private val cache = GlassSnapshotCache<ImageBitmap>(
        maxEntries = GlassSnapshotCache.DEFAULT_MAX_ENTRIES,
        maxBytes = GlassSnapshotCache.DEFAULT_MAX_BYTES,
    )

    fun bytesOf(bitmap: ImageBitmap): Long = bitmap.width.toLong() * bitmap.height.toLong() * 4L

    fun get(key: GlassSnapshotKey): ImageBitmap? {
        val bitmap = cache.get(key) ?: return null
        if (bitmap.width != key.widthPx || bitmap.height != key.heightPx) {
            cache.remove(key)
            return null
        }
        return bitmap
    }

    fun put(key: GlassSnapshotKey, bitmap: ImageBitmap): Boolean {
        if (bitmap.width != key.widthPx || bitmap.height != key.heightPx) return false
        return cache.put(key, bitmap, bytesOf(bitmap))
    }

    fun remove(key: GlassSnapshotKey) = cache.remove(key)

    fun clear() = cache.clear()

    /** Applies the Beta RAM limit; lowering the budget evicts snapshots beyond it immediately. */
    fun applyRamBudget(budget: ResourceBudget) {
        cache.setMaxBytes(
            resourceLimitedBytes(
                baseBytes = GlassSnapshotCache.DEFAULT_MAX_BYTES,
                budget = budget,
                floorBytes = RAM_LIMIT_GLASS_SNAPSHOT_FLOOR_BYTES,
            ),
        )
    }

    val sizeBytes: Long get() = cache.sizeBytes
    val size: Int get() = cache.size
}

/**
 * Monotonic revision of UI state a glass snapshot must not survive: track,
 * route, player open/close, theme, bar fold, settings. Bumped from composition
 * effects; observed by every surface's snapshot flow.
 */
object GlassUiRevision {
    private var counter by mutableLongStateOf(0L)
    val revision: Long get() = counter

    fun bump() {
        counter += 1L
    }
}

/** What a surface's snapshot flow observes: size, backdrop, UI revision and reveal. */
data class GlassSnapshotSignature(
    val width: Int,
    val height: Int,
    val backdropRevision: Long,
    val uiRevision: Long,
    val reveal: Float,
)

/** Pure decisions for the snapshot state machine, kept out of Compose for tests. */
object GlassSnapshotPolicy {
    /** Quiet time after the last UI/backdrop change before a snapshot may be captured. */
    const val SETTLE_MS = 140L

    /** How close to fully revealed the glass must be before it is captured. */
    const val REVEAL_COMPLETE = 0.999f

    fun isValidSnapshot(
        key: GlassSnapshotKey,
        captured: GlassSnapshotKey?,
        width: Int,
        height: Int,
    ): Boolean =
        captured == key && width == key.widthPx && height == key.heightPx && width > 0 && height > 0

    fun canCapture(
        optimizeOn: Boolean,
        interactive: Boolean,
        revealComplete: Boolean,
        settled: Boolean,
        sizeValid: Boolean,
    ): Boolean = optimizeOn && !interactive && revealComplete && settled && sizeValid

    fun nextState(
        optimizeOn: Boolean,
        interactive: Boolean,
        current: GlassRenderState,
        hasValidSnapshot: Boolean,
    ): GlassRenderState = when {
        !optimizeOn -> GlassRenderState.LIVE_RENDER
        interactive -> if (current == GlassRenderState.SNAPSHOT_MODE) {
            GlassRenderState.RESTORING
        } else {
            GlassRenderState.LIVE_RENDER
        }
        hasValidSnapshot -> GlassRenderState.SNAPSHOT_MODE
        else -> GlassRenderState.RESTORING
    }
}

/**
 * Per-surface snapshot state. The draw node paints [frame] only while [state]
 * is [GlassRenderState.SNAPSHOT_MODE] and [frameKey] still equals the key it
 * computed for the current frame; otherwise it renders live. Real-time content
 * is never part of [frame] — only the glass decoration (behind, blurred
 * backdrop, surface tint) is captured, and content always draws live on top.
 */
class GlassSnapshotState(val surfaceId: Int = nextSurfaceId()) {
    var state by mutableStateOf(GlassRenderState.LIVE_RENDER)
        private set

    var frame by mutableStateOf<ImageBitmap?>(null)
        private set

    var frameKey by mutableStateOf<GlassSnapshotKey?>(null)
        private set

    /** Read by the draw node: true asks it to record one live glass composite. */
    internal var captureRequested by mutableStateOf(false)

    /** Raised by the draw node after it recorded the glass into [captureLayer]. */
    internal val recorded = AtomicBoolean(false)

    /** The layer the draw node records one glass composite into. */
    internal var captureLayer: GraphicsLayer? = null

    /** The key the draw node actually recorded, for the caller to verify. */
    internal var captureKey: GlassSnapshotKey? = null

    /** The key the exported backdrop layer was last recorded for in snapshot mode. */
    internal var exportedKey: GlassSnapshotKey? = null

    fun showSnapshot(key: GlassSnapshotKey, bitmap: ImageBitmap) {
        frameKey = key
        frame = bitmap
        state = GlassRenderState.SNAPSHOT_MODE
    }

    /** Input arrived (touch, scroll) or the UI changed: go live immediately. */
    fun onInteractive() {
        state = if (state == GlassRenderState.SNAPSHOT_MODE) {
            GlassRenderState.RESTORING
        } else {
            GlassRenderState.LIVE_RENDER
        }
        frame = null
        frameKey = null
        captureRequested = false
        exportedKey = null
    }

    /** Optimize is on and we are drawing live while waiting for a stable frame. */
    fun beginRestoring() {
        state = GlassRenderState.RESTORING
        frame = null
        frameKey = null
        exportedKey = null
    }

    fun stayLive() {
        state = GlassRenderState.RESTORING
        frame = null
        frameKey = null
        captureRequested = false
        exportedKey = null
    }

    /** Optimize is off: back to the normal renderer with nothing held. */
    fun reset() {
        state = GlassRenderState.LIVE_RENDER
        frame = null
        frameKey = null
        captureRequested = false
        recorded.set(false)
        captureKey = null
        exportedKey = null
    }

    companion object {
        private val ids = AtomicInteger(1)
        fun nextSurfaceId(): Int = ids.getAndIncrement()
    }
}
