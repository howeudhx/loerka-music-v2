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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Samsung DeX and other desktop environments.
 *
 * The app answers a desktop session as a temporary episode on the phone's own
 * display, never as a saved setting: Liquid Glass and the heavy effects are
 * held off there for as long as the session lasts, and the listener's own
 * switches are left exactly as they were so they come back on disconnect
 * without anyone having to turn them on again. The screen Samsung DeX itself
 * draws on keeps Liquid Glass at full strength and shows no notice.
 */
object DesktopMode {
    /**
     * Whether this activity is running in a desktop environment.
     *
     * DeX moves the activity onto its own display and reports the desk UI mode;
     * a desktop-windowing tablet reports the desk mode without leaving the
     * built-in display. Either is a desktop display, not the phone display.
     */
    fun isDesktop(activity: Activity): Boolean {
        val displayId = displayIdOf(activity)
        val manager = activity.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return isDesktopEnvironment(
            configUiMode = activity.resources.configuration.uiMode,
            managerModeType = manager?.currentModeType,
            displayId = displayId,
        )
    }

    fun update(activity: Activity, session: DesktopSession) {
        val detected = runCatching { conservesInSession(activity) }.getOrDefault(false)
        session.update(detected)
    }

    private fun conservesInSession(activity: Activity): Boolean {
        val displays = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val hasExternalDisplay =
            displays?.displays?.any { it.displayId != Display.DEFAULT_DISPLAY } == true
        val manager = activity.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return conservesLiquidGlass(
            configUiMode = activity.resources.configuration.uiMode,
            managerModeType = manager?.currentModeType,
            displayId = displayIdOf(activity),
            hasExternalDisplay = hasExternalDisplay,
        )
    }

    private fun displayIdOf(activity: Activity): Int = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display?.displayId ?: Display.DEFAULT_DISPLAY
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay?.displayId ?: Display.DEFAULT_DISPLAY
        }
    }.getOrDefault(Display.DEFAULT_DISPLAY)
}

/**
 * The DeX conservation state of one activity's screen. Each display has its
 * own instance, so the phone can hold Liquid Glass off while the DeX screen
 * beside it keeps it on.
 */
@Stable
class DesktopSession {
    var conserves by mutableStateOf(false)
        private set

    var showNotice by mutableStateOf(false)
        private set

    private var acknowledged = false

    /**
     * A newly entered session raises the notice again, once; leaving it clears
     * the acknowledgement so the next connection is announced just the same.
     */
    @Synchronized
    internal fun update(detected: Boolean) {
        val wasActive = conserves
        conserves = detected
        if (!detected) {
            acknowledged = false
            showNotice = false
        } else if (!wasActive || !acknowledged) {
            showNotice = true
        }
    }

    /** The listener read the notice: keep it away until this session ends. */
    @Synchronized
    fun acknowledge() {
        acknowledged = true
        showNotice = false
    }
}

val LocalDesktopConservation = compositionLocalOf { false }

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
 * Whether this screen holds Liquid Glass off for a desktop session.
 *
 * The phone's own display conserves while DeX is connected or active elsewhere
 * (the desk UI mode, or a second display). The DeX display itself — a second
 * display, or the built-in display running desk UI — runs Liquid Glass fully.
 */
internal fun conservesLiquidGlass(
    configUiMode: Int,
    managerModeType: Int?,
    displayId: Int,
    hasExternalDisplay: Boolean,
): Boolean {
    val configType = configUiMode and Configuration.UI_MODE_TYPE_MASK
    val onDesktopDisplay = configType == Configuration.UI_MODE_TYPE_DESK ||
        displayId != Display.DEFAULT_DISPLAY
    if (onDesktopDisplay) return false
    return managerModeType == Configuration.UI_MODE_TYPE_DESK || hasExternalDisplay
}

/**
 * Keeps [DesktopSession] in step with the activity for as long as it is
 * composed: checked on entry, on every resume, when the UI mode changes and
 * when a display is added, removed or reconfigured (DeX connecting or
 * disconnecting).
 */
@Composable
fun rememberDesktopMode(activity: Activity): DesktopSession {
    val session = remember(activity) { DesktopSession() }
    val configuration = LocalConfiguration.current
    DisposableEffect(activity) {
        runCatching { DesktopMode.update(activity, session) }
        val displays = activity.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = refresh()
            override fun onDisplayRemoved(displayId: Int) = refresh()
            override fun onDisplayChanged(displayId: Int) = refresh()
            private fun refresh() {
                runCatching { DesktopMode.update(activity, session) }
            }
        }
        displays?.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { displays?.unregisterDisplayListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        runCatching { DesktopMode.update(activity, session) }
    }
    LaunchedEffect(configuration.uiMode, configuration.screenWidthDp) {
        runCatching { DesktopMode.update(activity, session) }
    }
    return session
}
