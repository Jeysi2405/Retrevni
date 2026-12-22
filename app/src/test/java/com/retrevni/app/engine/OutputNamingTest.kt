package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class OutputNamingTest {

    @Test
    fun appendsInvertedSuffixBeforeExtension() {
        assertEquals("selfie_inverted.jpg", OutputNaming.buildInvertedFileName("selfie.jpg", "jpg"))
        assertEquals("IMG.2026.12.22_inverted.png", OutputNaming.buildInvertedFileName("IMG.2026.12.22.heic", "png"))
    }

    @Test
    fun handlesEdgeCasesAndSanitizesInvalidChars() {
        assertEquals("photo_inverted.jpg", OutputNaming.buildInvertedFileName(null, "jpg"))
        assertEquals("photo_inverted.png", OutputNaming.buildInvertedFileName("   ", ".PNG"))
        assertEquals("my_pic_inverted.webp", OutputNaming.buildInvertedFileName("my:pic", "webp"))
        assertEquals("shot_inverted.jpg", OutputNaming.buildInvertedFileName("shot_inverted.jpg", "jpg"))
    }
}
