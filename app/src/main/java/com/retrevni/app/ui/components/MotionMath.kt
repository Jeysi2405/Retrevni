package com.retrevni.app.ui.components

import com.retrevni.app.engine.JpegTransformOp
import com.retrevni.app.engine.OrientationMath
import kotlin.math.exp

enum class FlipAxisMotion {
    HORIZONTAL_FLIP,
    VERTICAL_FLIP,
    ROTATE_CW,
    ROTATE_CCW,
    GENERIC,
}

/**
 * Pure animation math helpers for 3D directional transform kicks and rubber-band pinch elasticity.
 */
object MotionMath {

    fun inferTransformAxis(
        from: JpegTransformOp,
        to: JpegTransformOp,
    ): FlipAxisMotion {
        if (from == to) return FlipAxisMotion.GENERIC
        return when {
            OrientationMath.compose(from, JpegTransformOp.HFLIP) == to -> FlipAxisMotion.HORIZONTAL_FLIP
            OrientationMath.compose(from, JpegTransformOp.VFLIP) == to -> FlipAxisMotion.VERTICAL_FLIP
            OrientationMath.compose(from, JpegTransformOp.ROT90) == to -> FlipAxisMotion.ROTATE_CW
            OrientationMath.compose(from, JpegTransformOp.ROT270) == to -> FlipAxisMotion.ROTATE_CCW
            else -> FlipAxisMotion.GENERIC
        }
    }

    /**
     * Soft exponential rubber-band resistance when pinching below [minScale] or above [maxScale].
     */
    fun applyElasticZoom(
        rawScale: Float,
        minScale: Float = 1f,
        maxScale: Float = 5f,
        maxUnderOvershoot: Float = 0.14f,
        maxOverOvershoot: Float = 0.65f,
    ): Float {
        if (!rawScale.isFinite()) return minScale
        if (rawScale in minScale..maxScale) return rawScale
        return if (rawScale < minScale) {
            val delta = (minScale - rawScale).coerceAtLeast(0f)
            (minScale - (1f - exp(-delta * 2.4f)) * maxUnderOvershoot).coerceAtLeast(minScale - maxUnderOvershoot)
        } else {
            val delta = (rawScale - maxScale).coerceAtLeast(0f)
            (maxScale + (1f - exp(-delta * 0.85f)) * maxOverOvershoot).coerceAtMost(maxScale + maxOverOvershoot)
        }
    }

    /**
     * Soft rubber-band scale feedback when a photo grid hits its min or max column boundary.
     */
    fun applyGridBoundaryResistance(
        pinchAccum: Float,
        atMinColumns: Boolean,
        atMaxColumns: Boolean,
    ): Float {
        if (!pinchAccum.isFinite() || pinchAccum <= 0f) return 1f
        val delta = pinchAccum - 1f
        return when {
            atMaxColumns && delta > 0f -> 1f + (1f - exp(-delta * 2.6f)) * 0.065f
            atMinColumns && delta < 0f -> 1f - (1f - exp(-(-delta) * 2.6f)) * 0.065f
            else -> (1f + delta * 0.25f).coerceIn(0.95f, 1.05f)
        }
    }
}
