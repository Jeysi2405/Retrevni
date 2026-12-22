package com.retrevni.app.engine

/**
 * TurboJPEG lossless transform operation codes matching jpeg_lossless_jni.cpp.
 * Forms the complete 8-element Dihedral Group (D4) of symmetries of a rectangle.
 */
enum class JpegTransformOp(
    val nativeCode: Int,
    val swapsDimensions: Boolean,
    val displayLabel: String,
) {
    NONE(0, swapsDimensions = false, displayLabel = "Original"),
    HFLIP(1, swapsDimensions = false, displayLabel = "Inverted"),
    VFLIP(2, swapsDimensions = false, displayLabel = "Flipped V"),
    TRANSPOSE(3, swapsDimensions = true, displayLabel = "Mirrored 90°"),
    TRANSVERSE(4, swapsDimensions = true, displayLabel = "Mirrored 270°"),
    ROT90(5, swapsDimensions = true, displayLabel = "Rotated 90°"),
    ROT180(6, swapsDimensions = false, displayLabel = "Rotated 180°"),
    ROT270(7, swapsDimensions = true, displayLabel = "Rotated 270°"),
}

/**
 * Exact Compose graphicsLayer decomposition (scale applied BEFORE rotationZ).
 */
data class LayerTransform(
    val scaleX: Float,
    val scaleY: Float,
    val rotationZ: Float,
)

/**
 * Pure Dihedral Group (D4) orientation math using exact 2x2 signed permutation matrices
 * on centered screen coordinates (+x right, +y down).
 */
object OrientationMath {
    const val EXIF_UNDEFINED = 0
    const val EXIF_NORMAL = 1
    const val EXIF_FLIP_HORIZONTAL = 2
    const val EXIF_ROTATE_180 = 3
    const val EXIF_FLIP_VERTICAL = 4
    const val EXIF_TRANSPOSE = 5
    const val EXIF_ROTATE_90 = 6
    const val EXIF_TRANSVERSE = 7
    const val EXIF_ROTATE_270 = 8

    private data class Mat2(val a: Int, val b: Int, val c: Int, val d: Int) {
        // Matrix multiplication: (this ∘ other) applies `other` first, then `this`.
        fun after(other: Mat2): Mat2 = Mat2(
            a = a * other.a + b * other.c,
            b = a * other.b + b * other.d,
            c = c * other.a + d * other.c,
            d = c * other.b + d * other.d,
        )
    }

    private val opToMat: Map<JpegTransformOp, Mat2> = mapOf(
        JpegTransformOp.NONE to Mat2(1, 0, 0, 1),
        JpegTransformOp.HFLIP to Mat2(-1, 0, 0, 1),
        JpegTransformOp.VFLIP to Mat2(1, 0, 0, -1),
        JpegTransformOp.ROT90 to Mat2(0, -1, 1, 0),
        JpegTransformOp.ROT180 to Mat2(-1, 0, 0, -1),
        JpegTransformOp.ROT270 to Mat2(0, 1, -1, 0),
        JpegTransformOp.TRANSPOSE to Mat2(0, 1, 1, 0),
        JpegTransformOp.TRANSVERSE to Mat2(0, -1, -1, 0),
    )

    private val matToOp: Map<Mat2, JpegTransformOp> = opToMat.entries.associate { (k, v) -> v to k }

    /**
     * Maps an EXIF Orientation tag (1..8) to the D4 op that renders raw pixels upright.
     */
    fun exifToOp(exifOrientation: Int): JpegTransformOp = when (exifOrientation) {
        EXIF_FLIP_HORIZONTAL -> JpegTransformOp.HFLIP
        EXIF_ROTATE_180 -> JpegTransformOp.ROT180
        EXIF_FLIP_VERTICAL -> JpegTransformOp.VFLIP
        EXIF_TRANSPOSE -> JpegTransformOp.TRANSPOSE
        EXIF_ROTATE_90 -> JpegTransformOp.ROT90
        EXIF_TRANSVERSE -> JpegTransformOp.TRANSVERSE
        EXIF_ROTATE_270 -> JpegTransformOp.ROT270
        else -> JpegTransformOp.NONE
    }

    /**
     * Composes [first] followed by [second] in D4 (i.e. second ∘ first).
     */
    fun compose(first: JpegTransformOp, second: JpegTransformOp): JpegTransformOp {
        val m1 = opToMat.getValue(first)
        val m2 = opToMat.getValue(second)
        return matToOp.getValue(m2.after(m1))
    }

    /**
     * Exact combined TurboJPEG DCT op for (EXIF display upright) followed by [userOp].
     */
    fun jpegOpForUserTransform(
        exifOrientation: Int,
        userOp: JpegTransformOp,
    ): JpegTransformOp = compose(first = exifToOp(exifOrientation), second = userOp)

    /**
     * Convenience wrapper for horizontal mirror only.
     */
    fun jpegOpForHorizontalFlip(exifOrientation: Int): JpegTransformOp =
        jpegOpForUserTransform(exifOrientation, JpegTransformOp.HFLIP)

    /**
     * Returns exact Compose graphicsLayer parameters (scale BEFORE rotationZ) for any D4 op.
     */
    fun toLayerTransform(op: JpegTransformOp): LayerTransform = when (op) {
        JpegTransformOp.NONE -> LayerTransform(1f, 1f, 0f)
        JpegTransformOp.HFLIP -> LayerTransform(-1f, 1f, 0f)
        JpegTransformOp.VFLIP -> LayerTransform(1f, -1f, 0f)
        JpegTransformOp.ROT90 -> LayerTransform(1f, 1f, 90f)
        JpegTransformOp.ROT180 -> LayerTransform(1f, 1f, 180f)
        JpegTransformOp.ROT270 -> LayerTransform(1f, 1f, 270f)
        JpegTransformOp.TRANSPOSE -> LayerTransform(-1f, 1f, 270f)
        JpegTransformOp.TRANSVERSE -> LayerTransform(-1f, 1f, 90f)
    }

    /**
     * Computes visual dimensions (width, height) from raw dimensions, EXIF orientation,
     * and optional user transform.
     */
    fun displayDimensions(
        rawWidth: Int,
        rawHeight: Int,
        exifOrientation: Int,
        userOp: JpegTransformOp = JpegTransformOp.NONE,
    ): Pair<Int, Int> {
        val combined = jpegOpForUserTransform(exifOrientation, userOp)
        return if (combined.swapsDimensions) rawHeight to rawWidth else rawWidth to rawHeight
    }
}
