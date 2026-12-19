package com.music.bitchord.ui.perf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How much detail a surface may spend on its drawing right now.
 *
 * The app decides it once, at the root, from the Low Performance switch and the
 * system's battery saver. Surfaces read it and give up the expensive half of what
 * they draw; they never decide for themselves, so one switch moves the whole app.
 */
enum class DetailLevel {
    /** Everything: clips, backdrops, motion. */
    Full,

    /** Still pictures, no backdrop blur, no clip decoding, no artwork motion. */
    Reduced,

    /** Low Performance: nothing that redraws itself, nothing fetched bigger than it shows. */
    Minimal,
}

/**
 * The app's answer, provided once near the root.
 *
 * A regular [compositionLocalOf], not a static one. A static local invalidates
 * every composable under its provider when the value changes, and the provider
 * here wraps the whole app, so one change is a full-app recomposition. The answer
 * does change on a phone that is already under load — battery saver switched on —
 * and recomposing everything on exactly those frames is a hitch of its own. As a
 * regular local only the surfaces that read it recompose: the player host, the
 * mesh backdrop and the shelf.
 */
val LocalDetailLevel = compositionLocalOf { DetailLevel.Full }

/**
 * Whether the app is in its heat/low-battery mode right now: the panel is held
 * at a fixed rate, and surfaces give up the effects the user was told would go.
 *
 * A value, provided once at the root, so a surface reads it instead of watching
 * the battery itself. The player's mesh draws one flat colour while it is true
 * — the single-colour player the mode promises — and the app is drawn at
 * [DetailLevel.Minimal] with the glass off, the same effects the Low Performance
 * switch stands for, taken for the episode instead of written into the switch.
 */
val LocalThermalPerformance = compositionLocalOf { false }

/**
 * Whether the list this is read in is moving. Provided by
 * [com.music.bitchord.ui.screens.PausedWhileScrolling] around a feed, for a
 * surface that chooses to drop detail on the frames a scroll owns. A value
 * rather than a question: it changes twice per gesture (start, end).
 */
val LocalFeedMoving = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

/**
 * What to draw at right now, from the app's level and whether the feed is moving.
 *
 * [DetailLevel.Minimal] is the user's Low Performance switch — and the heat
 * episode, which takes that same mode for as long as it lasts — and no scroll
 * gets to lift it. Any other level drops to [DetailLevel.Reduced] while the feed
 * moves, for a surface that asks; the Top Picks shelf reads [LocalDetailLevel]
 * directly so its blurred backdrop stays up through a scroll.
 */
fun drawnLevel(requested: DetailLevel, feedMoving: Boolean): DetailLevel {
    if (requested == DetailLevel.Minimal) return DetailLevel.Minimal
    return if (feedMoving) DetailLevel.Reduced else requested
}

/** What to draw at right now: the app's level, or [DetailLevel.Reduced] while the feed moves. */
@Composable
fun effectiveDetailLevel(): DetailLevel = drawnLevel(LocalDetailLevel.current, LocalFeedMoving.current.value)
