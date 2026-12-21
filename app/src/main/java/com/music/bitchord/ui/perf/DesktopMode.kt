package com.music.bitchord.ui.perf

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Samsung DeX and other desktop environments.
 *
 * The app answers a desktop session as a temporary episode, never as a saved
 * setting: Liquid Glass and the heavy effects are held off for as long as the
 * session lasts, and the listener's own switches are left exactly as they were
 * so they come back on disconnect without anyone having to turn them on again.
 */
object DesktopMode {
    private val _active = MutableStateFlow(false)
    val active = _active.asStateFlow()

    private val _notice = MutableStateFlow(false)
    val notice = _notice.asStateFlow()

    private var acknowledged = false
    private var lastDisplayId = Display.DEFAULT_DISPLAY

    /**
     * Whether this activity is running in a desktop environment.
     *
     * DeX moves the activity onto its own display and reports the desk UI mode;
     * a desktop-windowing tablet reports the desk mode without leaving the
     * built-in display. Either is the session the conservation mode is for.
     */
    fun isDesktop(activity: Activity): Boolean {
        val displayId = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display?.displayId ?: Display.DEFAULT_DISPLAY
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay?.displayId ?: Display.DEFAULT_DISPLAY
            }
        }.getOrDefault(Display.DEFAULT_DISPLAY)
        lastDisplayId = displayId
        val manager = activity.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return isDesktopEnvironment(
            configUiMode = activity.resources.configuration.uiMode,
            managerModeType = manager?.currentModeType,
            displayId = displayId,
        )
    }

    /**
     * Re-reads the session. A newly entered session raises the notice again,
     * once; leaving it clears the acknowledgement so the next connection is
     * announced just the same.
     */
    @Synchronized
    fun update(activity: Activity) {
        val detected = runCatching { isDesktop(activity) }.getOrDefault(false)
        val wasActive = _active.value
        _active.value = detected
        if (!detected) {
            acknowledged = false
            _notice.value = false
        } else if (!wasActive || !acknowledged) {
            _notice.value = true
        }
    }

    /** The listener read the notice: keep it away until this session ends. */
    @Synchronized
    fun acknowledge() {
        acknowledged = true
        _notice.value = false
    }

    internal fun currentDisplayId(): Int = lastDisplayId

    internal fun reset() {
        acknowledged = false
        _active.value = false
        _notice.value = false
    }
}

internal fun isDesktopEnvironment(
    configUiMode: Int,
    managerModeType: Int?,
    displayId: Int,
): Boolean {
    val configType = configUiMode and Configuration.UI_MODE_TYPE_MASK
    return configType == Configuration.UI_MODE_TYPE_DESK ||
        managerModeType == Configuration.UI_MODE_TYPE_DESK ||
        displayId != Display.DEFAULT_DISPLAY
}

/**
 * Keeps [DesktopMode] in step with the activity for as long as it is composed:
 * checked on entry, on every resume, when the UI mode changes and when a
 * display is added, removed or reconfigured (DeX connecting or disconnecting).
 */
@Composable
fun rememberDesktopMode(activity: Activity): Boolean {
    val active by DesktopMode.active.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    DisposableEffect(activity) {
        runCatching { DesktopMode.update(activity) }
        val displays = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = refresh()
            override fun onDisplayRemoved(displayId: Int) = refresh()
            override fun onDisplayChanged(displayId: Int) = refresh()
            private fun refresh() {
                runCatching { DesktopMode.update(activity) }
            }
        }
        displays?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { displays?.unregisterDisplayListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        runCatching { DesktopMode.update(activity) }
    }
    LaunchedEffect(configuration.uiMode, configuration.screenWidthDp) {
        runCatching { DesktopMode.update(activity) }
    }
    return active
}
