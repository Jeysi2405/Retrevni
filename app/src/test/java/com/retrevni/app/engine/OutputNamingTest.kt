package com.retrevni.app.engine

import com.retrevni.app.storage.FilenameFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputNamingTest {

    @Test
    fun appendsInvertedAndMirrorSuffixesCleanly() {
        assertEquals("selfie_inverted.jpg", OutputNaming.buildOutputFileName("selfie.jpg", "jpg", FilenameFormat.SUFFIX_INVERTED))
        assertEquals("selfie_mirror.png", OutputNaming.buildOutputFileName("selfie.heic", "png", FilenameFormat.SUFFIX_MIRROR))
        assertEquals("retrevni_selfie.jpg", OutputNaming.buildOutputFileName("selfie.jpg", "jpg", FilenameFormat.PREFIX_RETREVNI))
    }

    @Test
    fun supportsTimestampFormatAndSanitizesEdgeCases() {
        val tsName = OutputNaming.buildOutputFileName("IMG.123.jpg", "jpg", FilenameFormat.TIMESTAMP, 1_766_400_000_000L)
        assertTrue("Expected timestamp pattern, got $tsName", tsName.matches(Regex("""IMG\.123_\d{8}_\d{6}\.jpg""")))

        assertEquals("photo_inverted.jpg", OutputNaming.buildInvertedFileName(null, "jpg"))
        assertEquals("photo_inverted.png", OutputNaming.buildInvertedFileName("   ", ".PNG"))
        assertEquals("my_pic_inverted.webp", OutputNaming.buildInvertedFileName("my:pic", "webp"))
        assertEquals("shot_inverted.jpg", OutputNaming.buildInvertedFileName("shot_inverted.jpg", "jpg"))
    }
}
