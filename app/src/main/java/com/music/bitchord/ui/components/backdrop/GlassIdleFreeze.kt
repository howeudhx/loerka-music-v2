package com.music.bitchord.ui.components.backdrop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Idle freeze for one liquid glass surface — "Liquid glass extension optimize (Beta)".
 *
 * While nobody is touching the screen, [frozen] is true and the draw node paints
 * [frame] (the last glass composite, tint and effects included) instead of
 * re-recording the backdrop and re-running the blur and lens passes every frame.
 * The first touch or scroll clears [frozen] and the surface renders live again
 * from that frame.
 */
class GlassIdleFreeze {
    /** True while the surface should show [frame] instead of rendering. */
    var frozen by mutableStateOf(false)

    /** The last rendered glass composite, or null until the first one is captured. */
    var frame by mutableStateOf<ImageBitmap?>(null)

    /** Read by the draw node: true asks it to record one live frame. */
    internal var captureRequested by mutableStateOf(false)

    /** Raised by the draw node after it recorded the glass into [captureLayer]. */
    internal val recorded = AtomicBoolean(false)

    /** The layer the draw node records one glass composite into. */
    internal var captureLayer: GraphicsLayer? = null
}
