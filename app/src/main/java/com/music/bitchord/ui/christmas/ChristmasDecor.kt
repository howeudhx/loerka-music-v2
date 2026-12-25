package com.music.bitchord.ui.christmas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.music.bitchord.R
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Palette for the Christmas Beta surfaces; kept here so every decoration matches. */
internal object ChristmasColors {
    val panelStart = Color(0xE60E2E2A)
    val panelMid = Color(0xE61B2148)
    val panelEnd = Color(0xE6331A2A)
    val frost = Color(0xFFEAF4FB)
    val gold = Color(0xFFFFD58A)
    val warmWhite = Color(0xFFFFF6E6)
    val red = Color(0xFFD9383A)
    val pine = Color(0xFF2F9E68)
}

private val HeaderShape = RoundedCornerShape(28.dp)

/**
 * The Beta Design header with the Christmas treatment: a frosted pine panel
 * with slow-drifting coloured lights, snow falling only inside the panel, and
 * a silver rim. The snow is one fixed [Snowfield] pool stepped by one
 * `withFrameNanos` loop that exists only while the panel is on screen, the
 * theme is on and motion is allowed; every redraw writes the frame clock that
 * the draw scope reads, so a frame redraws and never recomposes.
 */
@Composable
fun ChristmasHeader(
    ui: ChristmasUiState,
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!ui.enabled) {
        Box(modifier) { content() }
        return
    }
    val budget = ui.budget
    val snow = remember { Snowfield() }
    snow.configure(budget.foregroundFlakes, budget.midgroundFlakes, budget.backgroundFlakes)
    val clock = remember { mutableLongStateOf(0L) }
    val resumed = rememberResumed()
    val wantsMotion = visible && resumed && !ui.reduceMotion
    val animatesSnow = wantsMotion && budget.animated
    // At MINIMAL the snow stops but Adaptive keeps sampling frames so it can
    // step back up once the device holds its budget again.
    val measuresFrames = wantsMotion && ui.adaptive
    val loopActive = animatesSnow || measuresFrames
    LaunchedEffect(loopActive, animatesSnow) {
        if (!loopActive) {
            ChristmasQualityRuntime.shared.onPause()
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        if (animatesSnow) clock.longValue = last
        while (isActive) {
            val now = withFrameNanos { it }
            if (animatesSnow) {
                snow.step(now - last)
                clock.longValue = now
            }
            last = now
            if (measuresFrames) ChristmasQualityRuntime.shared.onFrame(now)
        }
    }
    Box(
        modifier = modifier
            .clip(HeaderShape)
            .christmasHeaderBackdrop(budget, snow, clock),
    ) {
        content()
    }
}

@Composable
private fun rememberResumed(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return resumed
}

private fun Modifier.christmasHeaderBackdrop(
    budget: ChristmasEffectBudget,
    snow: Snowfield,
    clock: MutableLongState,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val corner = CornerRadius(28.dp.toPx(), 28.dp.toPx())
    val panelBrush = Brush.linearGradient(
        colors = listOf(ChristmasColors.panelStart, ChristmasColors.panelMid, ChristmasColors.panelEnd),
        start = Offset.Zero,
        end = Offset(w, h),
    )
    val frostBrush = Brush.verticalGradient(
        colors = listOf(Color(0x3DE8F4FF), Color(0x00E8F4FF)),
        startY = 0f,
        endY = h * 0.55f,
    )
    val rimBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFFEAF4FB),
            Color(0x66EAF4FB),
            Color(0xFFF4D48A),
            Color(0x66EAF4FB),
            Color(0xFFEAF4FB),
        ),
        startX = 0f,
        endX = w,
    )
    val redGlow = Brush.radialGradient(
        colors = listOf(Color(0x66E05252), Color(0x22E05252), Color.Transparent),
        center = Offset(w * 0.86f, -h * 0.08f),
        radius = h * 1.05f,
    )
    val greenGlow = Brush.radialGradient(
        colors = listOf(Color(0x5541C98B), Color(0x1A41C98B), Color.Transparent),
        center = Offset(w * 0.06f, h * 0.72f),
        radius = h * 1.15f,
    )
    val goldGlow = Brush.radialGradient(
        colors = listOf(Color(0x44FFD98A), Color.Transparent),
        center = Offset(w * 0.42f, h * 0.04f),
        radius = h * 0.85f,
    )
    val softGlow = Brush.radialGradient(
        colors = listOf(Color(0x30FFFFFF), Color.Transparent),
        center = Offset(w * 0.22f, h * 0.28f),
        radius = h * 0.9f,
    )
    val strokePx = 1.dp.toPx()
    onDrawBehind {
        val t = (clock.longValue % 1_000_000_000_000L) / 1_000_000_000f
        drawRoundRect(brush = panelBrush, cornerRadius = corner)
        if (budget.ambientLights) {
            if (budget.animated) {
                translate(left = sin(t * 0.35f) * w * 0.03f, top = cos(t * 0.27f) * h * 0.05f) { drawRect(redGlow) }
                translate(left = sin(t * 0.22f + 1.7f) * w * 0.04f, top = cos(t * 0.31f + 0.6f) * h * 0.05f) {
                    drawRect(greenGlow)
                }
                translate(left = cos(t * 0.19f + 2.4f) * w * 0.035f) { drawRect(goldGlow) }
            } else {
                drawRect(redGlow)
                drawRect(greenGlow)
                drawRect(goldGlow)
            }
        }
        if (budget.softGlow) drawRect(softGlow)
        drawRect(frostBrush)
        if (budget.totalFlakes > 0) drawSnowfield(budget, snow)
        if (budget.sparkles > 0) drawSparkles(budget.sparkles, t, budget.animated, w, h)
        if (budget.silverRim) {
            drawRoundRect(
                brush = rimBrush,
                topLeft = Offset(strokePx / 2f, strokePx / 2f),
                size = Size(w - strokePx, h - strokePx),
                cornerRadius = corner,
                style = Stroke(width = strokePx),
            )
        }
    }
}

/** Flat translucent dots per layer — no blur, no per-flake allocation. */
private fun DrawScope.drawSnowfield(budget: ChristmasEffectBudget, snow: Snowfield) {
    val w = size.width
    val h = size.height
    for (layer in 0..2) {
        val start = snow.startOf(layer)
        val end = start + snow.activeCount(layer)
        val alpha = when (layer) {
            Snowfield.LAYER_BACKGROUND -> 0.34f
            Snowfield.LAYER_MIDGROUND -> 0.62f
            else -> 0.92f
        }
        val glowAlpha = when (layer) {
            Snowfield.LAYER_BACKGROUND -> 0f
            Snowfield.LAYER_MIDGROUND -> 0.10f
            else -> 0.18f
        }
        for (i in start until end) {
            val r = snow.radiusAt(i) * h
            val cy = snow.yAt(i) * h
            if (cy < -r || cy > h + r) continue
            val cx = snow.xAt(i) * w
            if (budget.softGlow && glowAlpha > 0f) {
                drawCircle(Color.White.copy(alpha = glowAlpha), radius = r * 2.1f, center = Offset(cx, cy))
            }
            drawCircle(Color.White.copy(alpha = alpha), radius = r, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawSparkles(count: Int, timeSeconds: Float, animated: Boolean, w: Float, h: Float) {
    val n = count.coerceAtMost(SPARKLE_X.size)
    val stroke = 1.2.dp.toPx()
    for (i in 0 until n) {
        val cx = SPARKLE_X[i] * w
        val cy = SPARKLE_Y[i] * h
        val pulse = if (animated) {
            0.35f + 0.65f * (0.5f + 0.5f * sin(timeSeconds * 1.4f + SPARKLE_PHASE[i]))
        } else {
            0.65f
        }
        val arm = SPARKLE_ARM[i] * h
        val color = if (SPARKLE_GOLD[i]) ChristmasColors.gold else Color.White
        val tinted = color.copy(alpha = pulse)
        drawLine(tinted, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tinted, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(tinted, radius = arm * 0.22f, center = Offset(cx, cy))
    }
}

private val SPARKLE_X = floatArrayOf(0.12f, 0.30f, 0.46f, 0.62f, 0.74f, 0.20f, 0.56f, 0.70f)
private val SPARKLE_Y = floatArrayOf(0.12f, 0.30f, 0.08f, 0.40f, 0.18f, 0.56f, 0.60f, 0.68f)
private val SPARKLE_PHASE = floatArrayOf(0.4f, 2.1f, 3.7f, 1.2f, 4.6f, 5.3f, 0.9f, 2.9f)
private val SPARKLE_ARM = floatArrayOf(0.030f, 0.022f, 0.034f, 0.020f, 0.030f, 0.018f, 0.022f, 0.026f)
private val SPARKLE_GOLD = booleanArrayOf(true, false, false, true, false, false, true, false)

/** Santa hat for icons and artwork corners. */
@Composable
fun SantaHatBadge(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val hat = Path().apply {
            moveTo(w * 0.16f, h * 0.74f)
            cubicTo(w * 0.26f, h * 0.30f, w * 0.48f, h * 0.04f, w * 0.74f, h * 0.22f)
            cubicTo(w * 0.64f, h * 0.36f, w * 0.80f, h * 0.54f, w * 0.86f, h * 0.74f)
            close()
        }
        drawPath(hat, ChristmasColors.red)
        val shine = Path().apply {
            moveTo(w * 0.30f, h * 0.70f)
            cubicTo(w * 0.36f, h * 0.42f, w * 0.50f, h * 0.20f, w * 0.64f, h * 0.22f)
        }
        drawPath(shine, Color(0x55FFFFFF), style = Stroke(width = h * 0.07f, cap = StrokeCap.Round))
        drawRoundRect(
            color = Color(0xFFF9FBFD),
            topLeft = Offset(w * 0.10f, h * 0.62f),
            size = Size(w * 0.80f, h * 0.24f),
            cornerRadius = CornerRadius(h * 0.12f),
        )
        drawCircle(Color(0xFFF9FBFD), radius = h * 0.15f, center = Offset(w * 0.80f, h * 0.26f))
    }
}

/** Small wrapped gift for the mini player corner. */
@Composable
fun GiftBadge(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = ChristmasColors.pine,
            topLeft = Offset(w * 0.14f, h * 0.38f),
            size = Size(w * 0.72f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.08f),
        )
        drawRoundRect(
            color = Color(0xFF268A5A),
            topLeft = Offset(w * 0.08f, h * 0.30f),
            size = Size(w * 0.84f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f),
        )
        drawRect(ChristmasColors.gold, Offset(w * 0.45f, h * 0.30f), Size(w * 0.10f, h * 0.60f))
        drawCircle(ChristmasColors.gold, w * 0.12f, Offset(w * 0.38f, h * 0.24f), style = Stroke(w * 0.07f))
        drawCircle(ChristmasColors.gold, w * 0.12f, Offset(w * 0.62f, h * 0.24f), style = Stroke(w * 0.07f))
    }
}

/** Tiny four-point star used before Christmas shelf titles. */
@Composable
fun StarMark(modifier: Modifier = Modifier, size: Dp = 12.dp, color: Color = ChristmasColors.gold) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val cx = w / 2f
        val cy = w / 2f
        val arm = w * 0.46f
        val stroke = 1.6.dp.toPx()
        drawLine(color, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(Color.White.copy(alpha = 0.9f), radius = w * 0.12f, center = Offset(cx, cy))
    }
}

/** "Christmas Edition" chip shown next to the NEBULA wordmark. */
@Composable
fun ChristmasEditionBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0x33FFD58A))
            .border(1.dp, Color(0x66FFF0CC), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.christmas_badge),
            color = Color(0xFFFFE7BA),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
        )
    }
}

/**
 * A silver / gold glass rim along any shape's outline (the bottom bar's pill).
 * Drawn over content as a hairline stroke; it takes no input, so touch
 * targets underneath are unchanged. No blur layer is added.
 */
fun Modifier.christmasGlassRim(budget: ChristmasEffectBudget): Modifier =
    if (!budget.silverRim) {
        this
    } else {
        drawWithCache {
            val stroke = 1.25.dp.toPx()
            val radius = min(size.width, size.height) / 2f
            val brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xCCF2F8FC),
                    Color(0x33F2F8FC),
                    Color(0xAAFFD98A),
                    Color(0x33F2F8FC),
                    Color(0xCCF2F8FC),
                ),
                startX = 0f,
                endX = size.width,
            )
            onDrawWithContent {
                drawContent()
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(stroke),
                )
            }
        }
    }
