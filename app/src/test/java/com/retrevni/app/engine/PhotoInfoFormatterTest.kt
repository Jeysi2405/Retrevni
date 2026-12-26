package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoInfoFormatterTest {

    @Test
    fun formatFileSizeFormatsUnitsCleanly() {
        assertEquals("Unknown", PhotoInfoFormatter.formatFileSize(0L))
        assertEquals("512 B", PhotoInfoFormatter.formatFileSize(512L))
        assertEquals("1.5 KB", PhotoInfoFormatter.formatFileSize(1536L))
        assertEquals("2.50 MB", PhotoInfoFormatter.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatCameraNameAvoidsDuplicateMakePrefix() {
        assertEquals("Google Pixel 9 Pro", PhotoInfoFormatter.formatCameraName("Google", "Pixel 9 Pro"))
        assertEquals("Samsung SM-S928B", PhotoInfoFormatter.formatCameraName("Samsung", "Samsung SM-S928B"))
        assertNull(PhotoInfoFormatter.formatCameraName("  ", null))
    }

    @Test
    fun formatExposureValuesCleanly() {
        assertEquals("1/250s", PhotoInfoFormatter.formatShutterSpeed("0.004"))
        assertEquals("2s", PhotoInfoFormatter.formatShutterSpeed("2.0"))
        assertEquals("1.8", PhotoInfoFormatter.formatAperture("1.80"))
        assertEquals("24mm", PhotoInfoFormatter.formatFocalLength("2400/100"))
        assertEquals("6.9mm", PhotoInfoFormatter.formatFocalLength("69/10"))
    }
}
