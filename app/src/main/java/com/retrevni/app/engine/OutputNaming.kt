package com.retrevni.app.engine

import com.retrevni.app.storage.FilenameFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OutputNaming {
    private val invalidCharsRegex = Regex("""[\\/:*?"<>|]""")

    /**
     * Builds a safe output filename according to the user's chosen [format].
     */
    fun buildOutputFileName(
        sourceDisplayName: String?,
        targetExtension: String,
        format: FilenameFormat = FilenameFormat.SUFFIX_INVERTED,
        timestampMillis: Long = System.currentTimeMillis(),
    ): String {
        val cleanExt = targetExtension.trimStart('.').lowercase().ifBlank { "png" }
        val raw = sourceDisplayName?.trim().orEmpty()
        val withoutExt = if (raw.contains('.')) {
            val dotIndex = raw.lastIndexOf('.')
            if (dotIndex > 0) raw.substring(0, dotIndex) else raw
        } else {
            raw
        }
        val sanitizedBase = withoutExt
            .replace(invalidCharsRegex, "_")
            .trim()
            .ifBlank { "photo" }

        val finalBase = when (format) {
            FilenameFormat.SUFFIX_INVERTED -> {
                if (sanitizedBase.endsWith("_inverted", ignoreCase = true)) sanitizedBase
                else "${sanitizedBase}_inverted"
            }
            FilenameFormat.SUFFIX_MIRROR -> {
                if (sanitizedBase.endsWith("_mirror", ignoreCase = true)) sanitizedBase
                else "${sanitizedBase}_mirror"
            }
            FilenameFormat.TIMESTAMP -> {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
                "${sanitizedBase}_$stamp"
            }
            FilenameFormat.PREFIX_RETREVNI -> {
                if (sanitizedBase.startsWith("retrevni_", ignoreCase = true)) sanitizedBase
                else "retrevni_$sanitizedBase"
            }
        }

        return "$finalBase.$cleanExt"
    }

    fun buildInvertedFileName(sourceDisplayName: String?, targetExtension: String): String =
        buildOutputFileName(sourceDisplayName, targetExtension, FilenameFormat.SUFFIX_INVERTED)
}
