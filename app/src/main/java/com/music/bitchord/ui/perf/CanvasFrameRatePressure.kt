package com.music.bitchord.ui.perf

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.player.CanvasPlaybackLimits

/** Half the frames of a 60 fps cover: what a phone in battery saver can spare. */
internal const val PRESSURE_FRAME_RATE = 30

/**
 * The frame-rate ceiling a clip is decoded under, or null when the phone asks for
 * nothing in particular.
 *
 * Every decoded frame of a canvas cover goes through the sleeve's own blend, and
 * for as long as the bottom fade lasts, through an offscreen pass as well — so a
 * 60 fps clip costs about twice what a 30 fps one does, on a panel that is often
 * showing it at 60 anyway. Battery saver is the one thing that still cuts it to
 * [PRESSURE_FRAME_RATE]: that is the user asking for less work, not the app
 * deciding to feel worse because the phone is warm.
 */
internal fun pressureFrameRateCeiling(powerSave: Boolean): Int? =
    if (powerSave) PRESSURE_FRAME_RATE else null

/**
 * Keeps [CanvasPlaybackLimits.pressureFrameRate] in step with the phone for as
 * long as this composition is on screen.
 */
@Composable
internal fun rememberCanvasFrameRatePressure() {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    // A Beta CPU budget at or below 50% asks for the same half-rate cover decode
    // battery saver does; above it the limit leaves clips at their source rate.
    val resourceLimitsEnabled by AppSettings.resourceLimitsEnabled.collectAsStateWithLifecycle()
    val resourceCpuLimit by AppSettings.resourceCpuLimit.collectAsStateWithLifecycle()
    val cpuLimited = effectiveResourceLimitPercent(
        enabled = resourceLimitsEnabled,
        requestedPercent = resourceCpuLimit,
        axis = ResourceAxis.CPU,
        liquidGlass = false,
    ) <= CPU_LIMIT_REDUCED_DETAIL_AT_OR_BELOW_PERCENT
    DisposableEffect(power, context, cpuLimited) {
        if (power == null) return@DisposableEffect onDispose {}
        fun refresh() {
            CanvasPlaybackLimits.pressureFrameRate =
                pressureFrameRateCeiling(power.isPowerSaveMode || cpuLimited)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = refresh()
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        refresh()
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            CanvasPlaybackLimits.pressureFrameRate = null
        }
    }
}
