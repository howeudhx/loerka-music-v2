/*
 * The glass rendering itself is Kyant0/backdrop (Apache-2.0), vendored at
 * [com.music.bitchord.ui.components.backdrop] — see that package for the
 * upstream attribution. This file is the integration glue, adapted from
 * EchoMusicApp/Echo-Music's GlassEffectConfig/Modifier.liquidGlass
 * (GPL-3.0), cut down from Echo's full per-component/vibrancy-slider config
 * to the single on/off switch BitChord exposes in Settings. It is used by the
 * floating nav bar and, while enabled, the app-wide floating top controls.
 */
package com.music.bitchord.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.backdrop.Backdrop
import com.music.bitchord.ui.components.backdrop.GlassSnapshotIdentity
import com.music.bitchord.ui.components.backdrop.GlassSnapshotMemory
import com.music.bitchord.ui.components.backdrop.GlassSnapshotPolicy
import com.music.bitchord.ui.components.backdrop.GlassSnapshotSignature
import com.music.bitchord.ui.components.backdrop.GlassSnapshotState
import com.music.bitchord.ui.components.backdrop.GlassUiRevision
import com.music.bitchord.ui.components.backdrop.backdrops.LayerBackdrop
import com.music.bitchord.ui.components.backdrop.glassSnapshotKey
import com.music.bitchord.ui.components.backdrop.drawBackdrop
import com.music.bitchord.ui.perf.FeedClock
import com.music.bitchord.ui.perf.GlassActivity
import com.music.bitchord.ui.perf.ResourceBudget
import com.music.bitchord.ui.perf.resourceLimitedScale
import com.music.bitchord.ui.components.backdrop.effects.blur
import com.music.bitchord.ui.components.backdrop.effects.colorControls
import com.music.bitchord.ui.components.backdrop.effects.lens
import com.music.bitchord.ui.components.backdrop.highlight.Highlight
import com.music.bitchord.ui.components.backdrop.highlight.HighlightElement
import com.music.bitchord.ui.components.backdrop.internal.ShapeProvider
import com.music.bitchord.ui.components.backdrop.shadow.Shadow
import androidx.compose.ui.unit.dp

/** Whether the liquid glass nav bar is turned on — see [AppSettings.liquidGlass]. */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { false }

/** The backdrop content (app UI) that a liquid glass surface samples from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { error("No AppBackdrop provided") }

/**
 * How far the glass has come back in, 0..1.
 *
 * The full player covers the page and every glass surface drops to its flat
 * fill there. Closing it does not flip the glass on: the reveal climbs from
 * zero, and the whole surface — the blurred backdrop, the tint, the rim and the
 * shadow — is composited through it, so the glass arrives out of nothing
 * instead of appearing.
 *
 * Read in the draw phase, not in composition: a reader calls the lambda inside
 * a layer or draw block, so a fade costs frames of drawing rather than frames
 * of recomposition on every glass surface at once.
 */
val LocalGlassReveal = staticCompositionLocalOf<() -> Float> { { 1f } }

/** How long the glass takes to come back once the player closes. */
const val GLASS_REVEAL_MS = 450

/**
 * Where a [liquidGlass] surface composed under it also records the glass it
 * draws — the sampled, blurred and tinted backdrop, without its rim or shadow —
 * so a lens above it can refract that surface rather than the page behind it.
 * The tab bar's travelling selection pill is the one reader; see
 * [com.music.bitchord.ui.components.floatingtabbar.GlassSelectionPill].
 */
internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

/** Apple-matched defaults (Echo's GlassEffectConfig()), fixed rather than user sliders. */
private const val VIBRANCY = 1f
private const val BLUR_RADIUS_DP = 8f
private const val LENS_HEIGHT = 0.5f
private const val LENS_AMOUNT = 0.5f
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = 0.4f

/**
 * Light theme's tint: a little black in the frost, so the glass reads against
 * a white page or bright artwork instead of vanishing into it. Black content
 * stays well above 4.5:1 over this on white.
 */
private val LIGHT_GLASS_TINT = Color(0xFF2B2F36)
private const val LIGHT_SURFACE_OPACITY = 0.30f

/**
 * Resolution fraction the glass surface records and processes its backdrop at.
 *
 * A third, which is what Echo's `glassResolutionScale` comes to at this blur
 * radius. It was briefly raised to a half while the sharp-text bug was being
 * chased — wrongly, as it turned out: the cause was a transparent backdrop, not
 * the resample (see MainActivity's `paintBackdrop`). A third is nine times fewer
 * pixels than full resolution through the colour matrix, the blur and the lens
 * shader, on as many as six surfaces at once in the middle of a fold, and the
 * blur is what hides the upscale.
 */
private const val GLASS_RESOLUTION_SCALE = 0.33f

/**
 * The recording fraction under [AppSettings.glassPerformance].
 *
 * A quarter rather than a third: 44% fewer pixels go through the colour matrix,
 * the blur and the lens shader on every surface, and the lens is what breaks up
 * the coarser upscale a blur alone would smear. The radius stays [BLUR_RADIUS_DP]
 * because a wider frost is what made this mode look like plain blurred plastic
 * next to the lens it was standing in for.
 */
private const val GLASS_PERFORMANCE_RESOLUTION_SCALE = 0.25f

/**
 * The hairline along a bar's edge, and what stands in for the glass rim
 * wherever the glass itself is not drawn.
 *
 * A surface filled with the theme's own `surface` colour has no edge of its own
 * against a dark page — it is the same near-black the page is. The glass gets
 * its edge from [Highlight], and this is that edge for everything that does not.
 */
internal val GLASS_EDGE_WIDTH = 0.5.dp
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

/** The rim for the theme in force: a dark hairline on light, the pale one on dark. */
@Composable
fun glassEdgeColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.Black.copy(alpha = 0.16f)
    } else {
        GLASS_EDGE_COLOR
    }

/**
 * Icon and label colour for content sitting on a glass surface.
 *
 * Glass shows whatever is behind it rather than the theme's surface colour, so
 * the usual onSurface greys have nothing dependable to sit against. Pure black
 * or white off the theme's luminance is the only tint that holds against
 * arbitrary artwork, and it is what Echo's own glass nav bar uses.
 */
@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

/**
 * Selected-tab indicator colour for a glass surface: white in both themes.
 *
 * In light theme that is the inverse of [glassContentColor], a bright lift
 * behind a dark glyph. In dark theme it is a faint white lift over the bar's
 * dark glass rather than a black scrim pressed into it — the selected tab is
 * raised out of the bar, as on iOS, not sunk.
 */
@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    }

/** The selected tab's pill in dark theme, a step whiter than the bar. */
private const val DARK_INDICATOR_OPACITY = 0.14f

/**
 * A lightweight visual match for liquid glass over a stable background.
 *
 * This keeps the same translucent tint, directional highlight and hairline as
 * [liquidGlass], but intentionally performs no backdrop capture, blur, lens
 * refraction or shadow rendering. When Liquid Glass is disabled or unsupported,
 * [fallbackColor] preserves the control's existing filled appearance.
 */
@Composable
fun Modifier.lightweightLiquidGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val useGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        // Light theme: a smoky frost (a little black in the tint) so the glass
        // reads on a white page or bright artwork without hiding what is behind.
        LIGHT_GLASS_TINT
    } else {
        Color(0xFF121212)
    }
    val tintAlpha = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        LIGHT_SURFACE_OPACITY
    } else {
        SURFACE_OPACITY
    }
    val shapeProvider = ShapeProvider { shape }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = tintAlpha) else fallbackColor,
            shape = shape,
        )
        .then(
            if (useGlass) {
                HighlightElement(
                    shapeProvider = shapeProvider,
                    highlight = { Highlight.Default },
                )
            } else {
                Modifier
            },
        )
        .border(GLASS_EDGE_WIDTH, glassEdgeColor(), shape)
}

/**
 * Just the rim of liquid glass — the directional [Highlight] that catches the
 * light along a glass edge — for a control that keeps its own fill.
 *
 * Over a flat, stable page the blur and lens of [liquidGlass] would sample a
 * single colour and change nothing a reader could see; the rim is the part
 * that reads as glass. No backdrop capture, so it costs a stroke. Nothing at
 * all while Liquid Glass is off or unsupported.
 */
@Composable
fun Modifier.liquidGlassRim(shape: CornerBasedShape): Modifier {
    if (!LocalLiquidGlassEnabled.current || !isGlassSupported()) return this
    val shapeProvider = remember(shape) { ShapeProvider { shape } }
    return then(
        HighlightElement(
            shapeProvider = shapeProvider,
            highlight = { Highlight.Default },
        ),
    )
}

/**
 * Renders this composable as a liquid glass surface sampling [LocalAppBackdrop]:
 * vibrancy, blur and lens refraction, then a theme-adaptive surface tint (light
 * glass on light theme, dark on dark). Returns the receiver unchanged on devices
 * without RenderEffect support — callers should still gate on [isGlassSupported]
 * to fall back to the regular Haze treatment there.
 *
 * Under [AppSettings.glassPerformance] it is the same lens with the dear parts
 * taken out: the surface records at a quarter resolution instead of a third and
 * runs the single-sample refraction shader, without the dispersion pass or the
 * depth cue. Same shape and the same bend, for phones that can't spare the full
 * cost. The vibrancy, tint, rim and shadow are the same either way. "Reduce
 * dynamic blur" deliberately does not
 * apply here: a surface that opted into liquid glass is the one place the setting
 * would swap the material itself, and every other surface still drops its
 * sampling while the switch is on.
 *
 * [shape] is restricted to [CornerBasedShape] because the backdrop's lens effect
 * throws for any other shape type.
 */
@Composable
fun Modifier.liquidGlass(
    shape: CornerBasedShape,
    /** Drawn over the glass in place of the theme's default tint, when set. */
    surfaceTint: Color? = null,
): Modifier {
    if (!isGlassSupported()) return this
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val idleOptimize by AppSettings.glassIdleOptimize.collectAsStateWithLifecycle()
    val touchActive by GlassActivity.state
    val feedMoving by FeedClock.state
    val liveGlass = !idleOptimize || touchActive || feedMoving
    val freeze = remember { GlassSnapshotState() }
    var glassSize by remember { mutableStateOf(IntSize.Zero) }
    val backdrop = LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resourceLimitsEnabled by AppSettings.resourceLimitsEnabled.collectAsStateWithLifecycle()
    val resourceGpuLimit by AppSettings.resourceGpuLimit.collectAsStateWithLifecycle()
    val baseResolutionScale =
        if (glassPerformance) GLASS_PERFORMANCE_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE
    // Beta GPU limit: lowers the recording scale, floored at the glass performance
    // resolution so Liquid Glass keeps its look while the limiter is on.
    val resolutionScale = resourceLimitedScale(
        baseScale = baseResolutionScale,
        budget = ResourceBudget(enabled = resourceLimitsEnabled, gpuPercent = resourceGpuLimit),
        liquidGlass = true,
    )
    val blurPx = with(density) { BLUR_RADIUS_DP.dp.toPx() } * resolutionScale
    val lensHeightPx = with(density) { (LENS_HEIGHT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (LENS_AMOUNT * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val themeTint = if (lightTheme) LIGHT_GLASS_TINT else Color(0xFF121212)
    val surfaceTintColor = surfaceTint ?: themeTint.copy(
        alpha = if (lightTheme) LIGHT_SURFACE_OPACITY else SURFACE_OPACITY,
    )
    val reveal = LocalGlassReveal.current
    val identity = remember(
        freeze.surfaceId,
        shape,
        surfaceTintColor,
        blurPx,
        lensHeightPx,
        lensAmountPx,
        resolutionScale,
        glassPerformance,
    ) {
        GlassSnapshotIdentity(
            surfaceId = freeze.surfaceId,
            shapeHash = shape.hashCode(),
            tint = surfaceTintColor.value.toLong(),
            blurPx = blurPx,
            lensHeightPx = lensHeightPx,
            lensAmountPx = lensAmountPx,
            resolutionScale = resolutionScale,
            depthEffect = !glassPerformance,
            chromaticAberration = !glassPerformance,
        )
    }

    LaunchedEffect(freeze, idleOptimize, liveGlass, identity) {
        if (!idleOptimize) {
            freeze.reset()
            return@LaunchedEffect
        }
        if (liveGlass) {
            // Touch or scroll: the first live frame renders normally, and any
            // snapshot is dropped so old glass can never sit under the live UI.
            freeze.onInteractive()
            return@LaunchedEffect
        }
        val backdropLayer = backdrop as? LayerBackdrop
        snapshotFlow {
            GlassSnapshotSignature(
                width = glassSize.width,
                height = glassSize.height,
                backdropRevision = backdropLayer?.revision ?: 0L,
                uiRevision = GlassUiRevision.revision,
                reveal = reveal(),
            )
        }.collectLatest { signature ->
            val key = glassSnapshotKey(
                identity = identity,
                size = IntSize(signature.width, signature.height),
                backdropRevision = signature.backdropRevision,
                uiRevision = signature.uiRevision,
            )
            if (key == null || signature.reveal < GlassSnapshotPolicy.REVEAL_COMPLETE) {
                freeze.beginRestoring()
                return@collectLatest
            }
            // Quiet window: any backdrop, layout, UI or reveal change cancels
            // this collection and starts over with the new signature.
            delay(GlassSnapshotPolicy.SETTLE_MS)
            val cached = GlassSnapshotMemory.get(key)
            if (cached != null) {
                freeze.showSnapshot(key, cached)
                return@collectLatest
            }
            if (!GlassSnapshotPolicy.canCapture(
                    optimizeOn = idleOptimize,
                    interactive = false,
                    revealComplete = true,
                    settled = true,
                    sizeValid = key.widthPx > 0 && key.heightPx > 0,
                )
            ) {
                freeze.beginRestoring()
                return@collectLatest
            }
            // Draw live while one frame is recorded and rasterized; until the
            // bitmap is in place the node keeps rendering the live glass.
            freeze.beginRestoring()
            freeze.recorded.set(false)
            freeze.captureKey = null
            freeze.captureRequested = true
            var waited = 0
            while (!freeze.recorded.get() && waited < 4) {
                withFrameNanos { }
                waited++
            }
            freeze.captureRequested = false
            val capturedKey = freeze.captureKey
            val captured = if (freeze.recorded.get() && capturedKey == key) {
                runCatching { freeze.captureLayer?.toImageBitmap() }.getOrNull()
            } else {
                null
            }
            // Confirm nothing moved while the frame was rasterized.
            val currentKey = glassSnapshotKey(
                identity = identity,
                size = glassSize,
                backdropRevision = backdropLayer?.revision ?: 0L,
                uiRevision = GlassUiRevision.revision,
            )
            if (captured != null && currentKey == key &&
                GlassSnapshotPolicy.isValidSnapshot(key, capturedKey, captured.width, captured.height)
            ) {
                GlassSnapshotMemory.put(key, captured)
                freeze.showSnapshot(key, captured)
            } else {
                // No clean frame: stay live, never hold a blank or stale one.
                freeze.stayLive()
            }
        }
    }

    val shown = Modifier.graphicsLayer { alpha = reveal() }

    return shown
        .onSizeChanged { glassSize = it }
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = 1f + 0.5f * VIBRANCY)
                blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = !glassPerformance,
                        chromaticAberration = !glassPerformance,
                    )
                }
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            onDrawSurface = {
                drawRect(color = surfaceTintColor, size = size)
            },
            exportedBackdrop = exportedBackdrop,
            backdropScale = resolutionScale,
            freeze = freeze,
            snapshotIdentity = identity,
        )
}
