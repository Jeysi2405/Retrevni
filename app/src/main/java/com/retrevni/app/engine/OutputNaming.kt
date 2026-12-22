package com.retrevni.app.engine

object OutputNaming {
    private val invalidCharsRegex = Regex("""[\\/:*?"<>|]""")

    /**
     * Builds a safe output filename like "selfie_inverted.jpg" from an arbitrary display name.
     */
    fun buildInvertedFileName(sourceDisplayName: String?, targetExtension: String): String {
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

        val finalBase = if (sanitizedBase.endsWith("_inverted", ignoreCase = true)) {
            sanitizedBase
        } else {
            "${sanitizedBase}_inverted"
        }

        return "$finalBase.$cleanExt"
    }
}
