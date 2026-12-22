package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageFormatDetectorTest {

    @Test
    fun detectsJpegFromMagicBytes() {
        val bytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte())
        assertEquals(DetectedImageFormat.JPEG, ImageFormatDetector.detect(bytes, "application/octet-stream"))
    }

    @Test
    fun detectsPngFromMagicBytes() {
        val bytes = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00
        )
        assertEquals(DetectedImageFormat.PNG, ImageFormatDetector.detect(bytes, null))
    }

    @Test
    fun detectsWebpFromMagicBytes() {
        val bytes = "RIFF1234WEBP".toByteArray(Charsets.US_ASCII)
        assertEquals(DetectedImageFormat.WEBP, ImageFormatDetector.detect(bytes, null))
    }

    @Test
    fun fallsBackToMimeOrOther() {
        val unknown = byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70)
        assertEquals(DetectedImageFormat.OTHER, ImageFormatDetector.detect(unknown, "image/heic"))
        assertEquals(DetectedImageFormat.JPEG, ImageFormatDetector.detect(ByteArray(0), "image/jpeg"))
    }
}
