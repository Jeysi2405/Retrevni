package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationMathTest {

    private fun applyGrid(
        grid: List<List<Int>>,
        transform: (x: Int, y: Int, w: Int, h: Int) -> Pair<Int, Int>,
        swaps: Boolean,
    ): List<List<Int>> {
        val h = grid.size
        val w = grid[0].size
        val outW = if (swaps) h else w
        val outH = if (swaps) w else h
        val out = MutableList(outH) { MutableList(outW) { 0 } }
        for (y in 0 until h) {
            for (x in 0 until w) {
                val (nx, ny) = transform(x, y, w, h)
                out[ny][nx] = grid[y][x]
            }
        }
        return out
    }

    private fun applyOp(grid: List<List<Int>>, op: JpegTransformOp): List<List<Int>> = when (op) {
        JpegTransformOp.NONE -> grid
        JpegTransformOp.HFLIP -> applyGrid(grid, { x, y, w, _ -> (w - 1 - x) to y }, swaps = false)
        JpegTransformOp.VFLIP -> applyGrid(grid, { x, y, _, h -> x to (h - 1 - y) }, swaps = false)
        JpegTransformOp.ROT90 -> applyGrid(grid, { x, y, _, h -> (h - 1 - y) to x }, swaps = true)
        JpegTransformOp.ROT180 -> applyGrid(grid, { x, y, w, h -> (w - 1 - x) to (h - 1 - y) }, swaps = false)
        JpegTransformOp.ROT270 -> applyGrid(grid, { x, y, w, _ -> y to (w - 1 - x) }, swaps = true)
        JpegTransformOp.TRANSPOSE -> applyGrid(grid, { x, y, _, _ -> y to x }, swaps = true)
        JpegTransformOp.TRANSVERSE -> applyGrid(grid, { x, y, w, h -> (h - 1 - y) to (w - 1 - x) }, swaps = true)
    }

    @Test
    fun all64DihedralCompositionsMatchPixelGridExactly() {
        val raw = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6)
        )

        for (first in JpegTransformOp.entries) {
            for (second in JpegTransformOp.entries) {
                val expected = applyOp(applyOp(raw, first), second)
                val composed = OrientationMath.compose(first, second)
                val actual = applyOp(raw, composed)
                assertEquals("Mismatch for compose($first, $second) -> $composed", expected, actual)
            }
        }
    }

    @Test
    fun allExifOrientationsComposeWithAllUserTransforms() {
        val raw = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6)
        )

        for (exif in 0..8) {
            val upright = applyOp(raw, OrientationMath.exifToOp(exif))
            for (userOp in JpegTransformOp.entries) {
                val expected = applyOp(upright, userOp)
                val combined = OrientationMath.jpegOpForUserTransform(exif, userOp)
                val actual = applyOp(raw, combined)
                assertEquals("EXIF=$exif userOp=$userOp -> $combined", expected, actual)

                val (w, h) = OrientationMath.displayDimensions(3, 2, exif, userOp)
                assertEquals(w, actual[0].size)
                assertEquals(h, actual.size)
            }
        }
    }

    @Test
    fun layerTransformDecompositionMatchesAllD4Ops() {
        val raw = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6)
        )

        for (op in JpegTransformOp.entries) {
            val layer = OrientationMath.toLayerTransform(op)
            var step = raw
            if (layer.scaleX < 0f) step = applyOp(step, JpegTransformOp.HFLIP)
            if (layer.scaleY < 0f) step = applyOp(step, JpegTransformOp.VFLIP)
            step = when (layer.rotationZ.toInt()) {
                90 -> applyOp(step, JpegTransformOp.ROT90)
                180 -> applyOp(step, JpegTransformOp.ROT180)
                270 -> applyOp(step, JpegTransformOp.ROT270)
                else -> step
            }
            assertEquals("Layer decomposition mismatch for $op", applyOp(raw, op), step)
        }
    }
}
