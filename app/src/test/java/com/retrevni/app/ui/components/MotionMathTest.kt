package com.retrevni.app.ui.components

import com.retrevni.app.engine.JpegTransformOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionMathTest {

    @Test
    fun inferTransformAxisMatchesExactDirectionalStep() {
        assertEquals(
            FlipAxisMotion.HORIZONTAL_FLIP,
            MotionMath.inferTransformAxis(JpegTransformOp.NONE, JpegTransformOp.HFLIP)
        )
        assertEquals(
            FlipAxisMotion.VERTICAL_FLIP,
            MotionMath.inferTransformAxis(JpegTransformOp.HFLIP, JpegTransformOp.ROT180)
        )
        assertEquals(
            FlipAxisMotion.ROTATE_CW,
            MotionMath.inferTransformAxis(JpegTransformOp.NONE, JpegTransformOp.ROT90)
        )
        assertEquals(
            FlipAxisMotion.ROTATE_CCW,
            MotionMath.inferTransformAxis(JpegTransformOp.ROT90, JpegTransformOp.NONE)
        )
    }

    @Test
    fun elasticZoomAndGridBoundaryResistanceStaySmoothlyBounded() {
        assertEquals(2.5f, MotionMath.applyElasticZoom(2.5f, 1f, 5f), 0.0001f)

        val under = MotionMath.applyElasticZoom(0.5f, 1f, 5f)
        assertTrue(under in 0.86f..0.999f)

        val over = MotionMath.applyElasticZoom(7.0f, 1f, 5f)
        assertTrue(over in 5.01f..5.65f)

        val gridMax = MotionMath.applyGridBoundaryResistance(1.5f, atMinColumns = false, atMaxColumns = true)
        assertTrue(gridMax in 1.01f..1.066f)

        val gridMin = MotionMath.applyGridBoundaryResistance(0.6f, atMinColumns = true, atMaxColumns = false)
        assertTrue(gridMin in 0.934f..0.99f)
    }
}
