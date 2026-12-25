package com.music.bitchord.ui.perf

/** LOD setting: how much drawing detail the app keeps. */
enum class LodLevel {
    Auto,
    Full,
    Reduced,
    Minimal,
}

/**
 * The detail level the LOD setting asks for. Off means no cap, and [LodLevel.Auto]
 * lowers a low-RAM device to [DetailLevel.Reduced] and leaves others at
 * [DetailLevel.Full].
 */
fun lodDetailFor(enabled: Boolean, level: LodLevel, lowRam: Boolean): DetailLevel {
    if (!enabled) return DetailLevel.Full
    return when (level) {
        LodLevel.Auto -> if (lowRam) DetailLevel.Reduced else DetailLevel.Full
        LodLevel.Full -> DetailLevel.Full
        LodLevel.Reduced -> DetailLevel.Reduced
        LodLevel.Minimal -> DetailLevel.Minimal
    }
}

/** The more reduced of two levels. */
fun lowerDetail(a: DetailLevel, b: DetailLevel): DetailLevel =
    if (a.ordinal >= b.ordinal) a else b
