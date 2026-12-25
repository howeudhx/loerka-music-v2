package com.music.bitchord.ui.christmas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings

/**
 * Holds the level the adaptive controller has currently chosen, so the
 * header, the shelf titles and the glass bar all read one number instead of
 * each monitoring frames on their own. Only the header's frame loop feeds it.
 */
class ChristmasQualityRuntime(
    private val controller: AdaptiveChristmasQuality = AdaptiveChristmasQuality(),
) {
    private val _level = kotlinx.coroutines.flow.MutableStateFlow(ChristmasEffectLevel.BALANCED)
    val level: kotlinx.coroutines.flow.StateFlow<ChristmasEffectLevel> = _level

    private var adaptive = true
    private var configured = false
    private var lastChoice: ChristmasQualityChoice? = null

    /** A manual choice fixes the level; AUTO follows the controller. */
    fun configure(choice: ChristmasQualityChoice, adaptiveEnabled: Boolean) {
        if (configured && choice == lastChoice && adaptiveEnabled == adaptive) return
        val first = !configured
        configured = true
        adaptive = adaptiveEnabled
        lastChoice = choice
        val manual = choice.manualLevel()
        if (!adaptiveEnabled || manual != null) {
            if (!first) controller.reset()
            _level.value = manual ?: ChristmasEffectLevel.BALANCED
        } else if (!first) {
            // Back to AUTO: restart from Balanced instead of carrying a manual
            // level into the adaptive numbers.
            controller.reset()
            _level.value = controller.level
        }
    }

    /** One rendered frame timestamp from the single animation loop. */
    fun onFrame(frameTimeNanos: Long) {
        if (!adaptive || lastChoice?.manualLevel() != null) return
        _level.value = controller.onFrame(frameTimeNanos)
    }

    /** The surface stopped drawing; partial frame windows are dropped. */
    fun onPause() {
        controller.onPause()
    }

    /** Back to the starting level (theme off, gate closed, Beta Design off). */
    fun reset() {
        controller.reset()
        _level.value = controller.level
    }

    companion object {
        val shared = ChristmasQualityRuntime()
    }
}

/** The resolved state every Christmas composable reads. */
data class ChristmasUiState(
    val enabled: Boolean = false,
    val budget: ChristmasEffectBudget = christmasEffectBudget(ChristmasEffectLevel.MINIMAL, reduceMotion = true),
    /** Motion is off (Christmas Reduce Motion or the app-wide reduce animation). */
    val reduceMotion: Boolean = true,
    /** Adaptive Optimize is on with AUTO: the header keeps measuring and may climb back up. */
    val adaptive: Boolean = false,
)

/**
 * Resolves the stored Beta switches plus the remote gate into what may draw.
 * The gate is current only after the API answered `true`; `false` hides the
 * settings row and turns every effect off even if the theme was saved on.
 */
@Composable
fun rememberChristmasUi(): ChristmasUiState {
    val betaDesign by AppSettings.betaDesign.collectAsStateWithLifecycle()
    val themeOn by AppSettings.christmasTheme.collectAsStateWithLifecycle()
    val adaptive by AppSettings.christmasAdaptive.collectAsStateWithLifecycle()
    val choice by AppSettings.christmasQuality.collectAsStateWithLifecycle()
    val christmasReduceMotion by AppSettings.christmasReduceMotion.collectAsStateWithLifecycle()
    val appReduceMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val gateOpen by ChristmasGate.available.collectAsStateWithLifecycle()
    val autoLevel by ChristmasQualityRuntime.shared.level.collectAsStateWithLifecycle()
    val available = christmasAvailable(themeOn, betaDesign, gateOpen)
    LaunchedEffect(available, adaptive, choice) {
        if (available) {
            ChristmasQualityRuntime.shared.configure(choice, adaptiveEnabled = adaptive)
        } else {
            ChristmasQualityRuntime.shared.reset()
        }
    }
    if (!available) return ChristmasUiState()
    val level = if (adaptive) autoLevel else choice.manualLevel() ?: ChristmasEffectLevel.BALANCED
    val reduceMotion = christmasReduceMotion || appReduceMotion
    return ChristmasUiState(
        enabled = true,
        budget = christmasEffectBudget(level, reduceMotion = reduceMotion),
        reduceMotion = reduceMotion,
        adaptive = adaptive && choice == ChristmasQualityChoice.AUTO,
    )
}
