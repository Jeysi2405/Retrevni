package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationMathTest {

    /**
     * Simulates exact 2D pixel grid transforms on a 3x2 asymmetric image so we
     * mathematically prove H ∘ EXIF == TurboJPEG op for every EXIF orientation 1..8!
     */
    private fun applyGrid(grid: List<List<Int>>, transform: (x: Int, y: Int, w: Int, h: Int) -> Pair<Int, Int>, swaps: Boolean): List<List<Int>> {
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

    private fun hFlip(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, w, _ -> (w - 1 - x) to y }, swaps = false)

    private fun vFlip(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, _, h -> x to (h - 1 - y) }, swaps = false)

    private fun rot90(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, _, h -> (h - 1 - y) to x }, swaps = true)

    private fun rot180(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, w, h -> (w - 1 - x) to (h - 1 - y) }, swaps = false)

    private fun rot270(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, w, _ -> y to (w - 1 - x) }, swaps = true)

    private fun transpose(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, _, _ -> y to x }, swaps = true)

    private fun transverse(grid: List<List<Int>>) =
        applyGrid(grid, { x, y, w, h -> (h - 1 - y) to (w - 1 - x) }, swaps = true)

    private fun applyExifDisplay(grid: List<List<Int>>, exif: Int): List<List<Int>> = when (exif) {
        OrientationMath.EXIF_FLIP_HORIZONTAL -> hFlip(grid)
        OrientationMath.EXIF_ROTATE_180 -> rot180(grid)
        OrientationMath.EXIF_FLIP_VERTICAL -> vFlip(grid)
        OrientationMath.EXIF_TRANSPOSE -> transpose(grid)
        OrientationMath.EXIF_ROTATE_90 -> rot90(grid)
        OrientationMath.EXIF_TRANSVERSE -> transverse(grid)
        OrientationMath.EXIF_ROTATE_270 -> rot270(grid)
        else -> grid
    }

    private fun applyJpegOp(grid: List<List<Int>>, op: JpegTransformOp): List<List<Int>> = when (op) {
        JpegTransformOp.NONE -> grid
        JpegTransformOp.HFLIP -> hFlip(grid)
        JpegTransformOp.VFLIP -> vFlip(grid)
        JpegTransformOp.TRANSPOSE -> transpose(grid)
        JpegTransformOp.TRANSVERSE -> transverse(grid)
        JpegTransformOp.ROT90 -> rot90(grid)
        JpegTransformOp.ROT180 -> rot180(grid)
        JpegTransformOp.ROT270 -> rot270(grid)
    }

    @Test
    fun allExifOrientationsComposeExactlyWithHorizontalFlip() {
        // Asymmetric 3x2 raw sensor pixel grid:
        // [1, 2, 3]
        // [4, 5, 6]
        val raw = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6)
        )

        for (exif in 0..8) {
            val expected = hFlip(applyExifDisplay(raw, exif))
            val op = OrientationMath.jpegOpForHorizontalFlip(exif)
            val actual = applyJpegOp(raw, op)
            assertEquals("Mismatch for EXIF orientation $exif (op=$op)", expected, actual)

            val (dispW, dispH) = OrientationMath.displayDimensions(3, 2, exif)
            assertEquals("Width mismatch for EXIF $exif", dispW, actual[0].size)
            assertEquals("Height mismatch for EXIF $exif", dispH, actual.size)
        }
    }

    @Test
    fun doubleHorizontalFlipRestoresOriginalGrid() {
        val raw = listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6)
        )
        val once = applyJpegOp(raw, OrientationMath.jpegOpForHorizontalFlip(OrientationMath.EXIF_NORMAL))
        val twice = applyJpegOp(once, OrientationMath.jpegOpForHorizontalFlip(OrientationMath.EXIF_NORMAL))
        assertEquals(raw, twice)
    }
}
