package com.music.bitchord.playback

/**
 * Which parts of [SpatialAudioProcessor]'s effect run while spatial audio is on.
 *
 * The original effect widens the mid/side image and mixes in a 15 ms delayed,
 * low-passed cross-feed of the opposite channel. That delay is what reads as
 * echo/reverb, so [NO_ECHO] keeps the widening and drops the cross-feed.
 * [BACKING_VOCALS_ONLY] leaves the centre untouched like the effect being off,
 * and lifts only the side channel where backing vocals sit.
 */
enum class SpatialAudioPreset {
    /** The original spatial audio: widening plus the delayed cross-feed. */
    DEFAULT,

    /** Widening only — no delayed cross-feed, so no echo/reverb tail. */
    NO_ECHO,

    /** Spatial off, with the side channel lifted so backing vocals stand out. */
    BACKING_VOCALS_ONLY,
}
