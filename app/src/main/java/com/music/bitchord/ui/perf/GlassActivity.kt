package com.music.bitchord.ui.perf

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

/**
 * Whether a hand is on the screen right now, for the whole app.
 *
 * The Liquid Glass idle freeze keeps a still frame of each glass surface while
 * nobody is touching the screen, and puts every surface back on the live
 * renderer the moment a finger lands. The clock settles to idle
 * [GLASS_SETTLE_MS] after the last touch — long enough for a fling to finish
 * and for the tap's own animations to play out.
 */
object GlassActivity {
    private const val GLASS_SETTLE_MS = 1200L
    private val active = mutableStateOf(false)
    private val handler = Handler(Looper.getMainLooper())
    private val settle = Runnable { active.value = false }

    /** Follow in composition: changes once per interaction burst, not per frame. */
    val state: State<Boolean> get() = active

    val isActive: Boolean get() = active.value

    fun noteTouch() {
        if (!active.value) active.value = true
        handler.removeCallbacks(settle)
        handler.postDelayed(settle, GLASS_SETTLE_MS)
    }
}
