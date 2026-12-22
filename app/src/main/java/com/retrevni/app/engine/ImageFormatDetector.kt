package com.retrevni.app.engine

enum class DetectedImageFormat(val extension: String, val mimeType: String, val losslessLabel: String) {
    JPEG("jpg", "image/jpeg", "Lossless JPG"),
    PNG("png", "image/png", "Lossless PNG"),
    WEBP("webp", "image/webp", "Lossless WebP"),
    OTHER("png", "image/png", "Lossless PNG"),
}

object ImageFormatDetector {

    /**
     * Detects image container format from leading magic bytes, with MIME fallback.
     */
    fun detect(headerBytes: ByteArray, mimeType: String? = null): DetectedImageFormat {
        if (headerBytes.size >= 3 &&
            headerBytes[0] == 0xFF.toByte() &&
            headerBytes[1] == 0xD8.toByte() &&
            headerBytes[2] == 0xFF.toByte()
        ) {
            return DetectedImageFormat.JPEG
        }

        if (headerBytes.size >= 8 &&
            headerBytes[0] == 0x89.toByte() &&
            headerBytes[1] == 0x50.toByte() &&
            headerBytes[2] == 0x4E.toByte() &&
            headerBytes[3] == 0x47.toByte() &&
            headerBytes[4] == 0x0D.toByte() &&
            headerBytes[5] == 0x0A.toByte() &&
            headerBytes[6] == 0x1A.toByte() &&
            headerBytes[7] == 0x0A.toByte()
        ) {
            return DetectedImageFormat.PNG
        }

        if (headerBytes.size >= 12 &&
            headerBytes[0] == 'R'.code.toByte() &&
            headerBytes[1] == 'I'.code.toByte() &&
            headerBytes[2] == 'F'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte() &&
            headerBytes[8] == 'W'.code.toByte() &&
            headerBytes[9] == 'E'.code.toByte() &&
            headerBytes[10] == 'B'.code.toByte() &&
            headerBytes[11] == 'P'.code.toByte()
        ) {
            return DetectedImageFormat.WEBP
        }

        return when (mimeType?.lowercase()) {
            "image/jpeg", "image/jpg" -> DetectedImageFormat.JPEG
            "image/png" -> DetectedImageFormat.PNG
            "image/webp" -> DetectedImageFormat.WEBP
            else -> DetectedImageFormat.OTHER
        }
    }
}
