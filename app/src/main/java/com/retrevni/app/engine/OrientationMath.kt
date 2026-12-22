package com.retrevni.app.engine

/**
 * TurboJPEG lossless transform operation codes matching jpeg_lossless_jni.cpp.
 */
enum class JpegTransformOp(val nativeCode: Int, val swapsDimensions: Boolean) {
    NONE(0, swapsDimensions = false),
    HFLIP(1, swapsDimensions = false),
    VFLIP(2, swapsDimensions = false),
    TRANSPOSE(3, swapsDimensions = true),
    TRANSVERSE(4, swapsDimensions = true),
    ROT90(5, swapsDimensions = true),
    ROT180(6, swapsDimensions = false),
    ROT270(7, swapsDimensions = true),
}

/**
 * Pure Dihedral Group (D4) orientation math for EXIF-aware horizontal mirroring.
 *
 * EXIF orientation values (1..8) specify the transform required to render raw
 * sensor pixels upright. Composing a visual horizontal mirror (H) after the
 * EXIF display transform yields a single lossless DCT operation, after which
 * the output EXIF orientation is normalized to ORIENTATION_NORMAL (1).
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

    /**
     * Returns the exact TurboJPEG DCT operation equivalent to:
     *   (render upright using [exifOrientation]) followed by (visual horizontal flip).
     */
    fun jpegOpForHorizontalFlip(exifOrientation: Int): JpegTransformOp = when (exifOrientation) {
        EXIF_FLIP_HORIZONTAL -> JpegTransformOp.NONE
        EXIF_ROTATE_180 -> JpegTransformOp.VFLIP
        EXIF_FLIP_VERTICAL -> JpegTransformOp.ROT180
        EXIF_TRANSPOSE -> JpegTransformOp.ROT90
        EXIF_ROTATE_90 -> JpegTransformOp.TRANSPOSE
        EXIF_TRANSVERSE -> JpegTransformOp.ROT270
        EXIF_ROTATE_270 -> JpegTransformOp.TRANSVERSE
        else -> JpegTransformOp.HFLIP
    }

    /**
     * Computes upright visual dimensions (width, height) from raw encoded dimensions
     * and EXIF orientation.
     */
    fun displayDimensions(rawWidth: Int, rawHeight: Int, exifOrientation: Int): Pair<Int, Int> {
        return when (exifOrientation) {
            EXIF_TRANSPOSE, EXIF_ROTATE_90, EXIF_TRANSVERSE, EXIF_ROTATE_270 -> rawHeight to rawWidth
            else -> rawWidth to rawHeight
        }
    }
}
