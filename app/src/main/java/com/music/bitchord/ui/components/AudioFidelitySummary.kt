package com.music.bitchord.ui.components

import android.media.AudioFormat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.NerdStats
import com.music.bitchord.playback.AudioOutputStatus
import com.music.bitchord.playback.AudioRouting
import com.music.bitchord.playback.audio.bitperfect.BitPerfectOutput
import kotlin.math.roundToInt

internal data class FidelityDeduction(val label: String, val points: Int)

internal data class FidelityResult(
    val score: Int,
    val grade: String,
    val outputLabel: String,
    val badgeColor: Color,
    val accent: Color,
    val deductions: List<FidelityDeduction>,
) {
    val verified: Boolean get() = deductions.isEmpty()
}

/**
 * Scores the playback path from the live pipeline state. The lossy source is
 * never counted against the score: only what this device does to the decoded
 * PCM (re-encoding, resampling, narrowing precision, DSP) does.
 */
internal fun assessAudioFidelity(
    nerdStats: NerdStats.Snapshot?,
    outputStatus: AudioOutputStatus.Snapshot?,
    bitPerfect: BitPerfectOutput.Status?,
    equalizerActive: Boolean,
    spatialActive: Boolean,
    loudnessActive: Boolean,
): FidelityResult {
    val route = outputStatus?.routeKind ?: AudioRouting.Kind.PHONE
    val bluetooth = route == AudioRouting.Kind.BLUETOOTH
    val deductions = ArrayList<FidelityDeduction>(5)

    if (bluetooth) {
        deductions += FidelityDeduction("Bluetooth re-encodes PCM", 12)
    }

    if (bitPerfect?.active == true) {
        val sourceRate = bitPerfect.sourceRateHz.takeIf { it > 0 }
        val outputRate = bitPerfect.sampleRateHz.takeIf { it > 0 }
        if (sourceRate != null && outputRate != null && sourceRate != outputRate) {
            deductions += FidelityDeduction(
                "Resampled ${rateLabel(sourceRate)} → ${rateLabel(outputRate)}",
                8,
            )
        }
        if (bitPerfect.outputBits > 0 && bitPerfect.sourceBits > 0 && bitPerfect.outputBits < bitPerfect.sourceBits) {
            deductions += FidelityDeduction(
                "Output keeps ${bitPerfect.outputBits} of ${bitPerfect.sourceBits} bits",
                12,
            )
        }
    } else {
        val sourceRate = nerdStats?.sampleRateHz?.takeIf { it > 0 }
        val outputRate = outputStatus?.actualSampleRateHz?.takeIf { it > 0 }
        if (!bluetooth && sourceRate != null && outputRate != null && sourceRate != outputRate) {
            deductions += FidelityDeduction(
                "Resampled ${rateLabel(sourceRate)} → ${rateLabel(outputRate)}",
                8,
            )
        }
        val sourceBits = nerdStats?.bitDepth?.takeIf { it > 0 }
        val sinkBits = outputStatus?.actualEncoding?.let(::encodingBits)
        if (!bluetooth && sourceBits != null && sinkBits != null && sinkBits < sourceBits) {
            deductions += FidelityDeduction(
                "Output cannot preserve ${sourceBits}-bit PCM",
                12,
            )
        }
    }

    if (outputStatus?.dspAvailable != false) {
        if (equalizerActive) deductions += FidelityDeduction("Equalizer", 8)
        if (spatialActive) deductions += FidelityDeduction("Spatial audio", 8)
        if (loudnessActive) deductions += FidelityDeduction("Loudness normalization", 4)
    }

    val score = (100 - deductions.sumOf { it.points }).coerceIn(0, 100)
    val grade = when {
        score >= 85 -> "High fidelity"
        score >= 70 -> "Good fidelity"
        score >= 50 -> "Fair fidelity"
        else -> "Low fidelity"
    }
    val outputLabel = when {
        bluetooth -> "Bluetooth"
        bitPerfect?.active == true && route == AudioRouting.Kind.USB -> "USB Audio"
        bitPerfect?.active == true -> "Bit-perfect PCM"
        outputStatus?.directPlaybackActual == true -> "Direct PCM"
        route == AudioRouting.Kind.USB -> "USB Audio"
        route == AudioRouting.Kind.WIRED -> "Wired"
        route == AudioRouting.Kind.HDMI -> "HDMI"
        route == AudioRouting.Kind.PHONE -> "Device output"
        else -> "Audio output"
    }
    val verified = deductions.isEmpty() && (bitPerfect?.active == true || outputStatus?.directPlaybackActual == true)
    val badgeColor = when {
        verified -> Color(0xFF84D9AE)
        bluetooth -> Color(0xFF9DB4FF)
        deductions.isNotEmpty() -> Color(0xFFFFB86B)
        route == AudioRouting.Kind.USB || route == AudioRouting.Kind.HDMI -> Color(0xFF74C7FF)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val accent = when {
        verified -> Color(0xFF84D9AE)
        bluetooth -> Color(0xFF9DB4FF)
        deductions.isNotEmpty() -> Color(0xFFFFB86B)
        route == AudioRouting.Kind.USB || route == AudioRouting.Kind.HDMI -> Color(0xFF74C7FF)
        else -> Color.White
    }
    return FidelityResult(
        score = score,
        grade = if (verified) "Verified path" else grade,
        outputLabel = outputLabel,
        badgeColor = badgeColor,
        accent = accent,
        deductions = deductions.sortedByDescending { it.points },
    )
}

private fun encodingBits(encoding: Int): Int? = when (encoding) {
    AudioFormat.ENCODING_PCM_8BIT -> 8
    AudioFormat.ENCODING_PCM_16BIT -> 16
    21 /* ENCODING_PCM_24BIT_PACKED */ -> 24
    22 /* ENCODING_PCM_32BIT */ -> 32
    AudioFormat.ENCODING_PCM_FLOAT -> 32
    else -> null
}

private fun rateLabel(hz: Int): String = when {
    hz % 1000 == 0 -> "${hz / 1000} kHz"
    else -> "${(hz / 1000f * 10).roundToInt() / 10f} kHz"
}

@Composable
internal fun FidelitySummaryCard(result: FidelityResult, reduceAnimation: Boolean) {
    val animatedTarget by animateFloatAsState(
        targetValue = result.score.toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "fidelityScore",
    )
    val animatedScore = if (reduceAnimation) result.score.toFloat() else animatedTarget

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val stroke = 5.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val topLeft = Offset(inset, inset)
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    val sweep = 270f * (animatedScore / 100f).coerceIn(0f, 1f)
                    if (sweep > 0f) {
                        drawArc(
                            color = result.accent.copy(alpha = 0.14f),
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke * 2.4f, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = result.accent.copy(alpha = 0.92f),
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = animatedScore.roundToInt().toString(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.W700,
                        ),
                        color = result.accent,
                    )
                    Text(
                        text = "/ 100",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White.copy(alpha = 0.45f),
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = "FIDELITY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = Color.White.copy(alpha = 0.5f),
                )
                Text(
                    text = result.grade,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(top = 1.dp),
                )
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .background(result.badgeColor.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                        .border(0.5.dp, result.badgeColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = result.outputLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = result.badgeColor,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
        Spacer(Modifier.height(10.dp))

        val top = result.deductions.firstOrNull()
        if (top == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (result.verified) "No re-encoding or DSP in the path" else "No quality loss detected",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = top.label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "-${top.points}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFFFB86B),
                )
            }
            val rest = result.deductions.drop(1)
            if (rest.isNotEmpty()) {
                Text(
                    text = rest.joinToString(" · ") { "${it.label} -${it.points}" },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = Color.White.copy(alpha = 0.58f),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
