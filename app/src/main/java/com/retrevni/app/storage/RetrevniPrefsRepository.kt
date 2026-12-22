package com.retrevni.app.storage

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class FilenameFormat(val label: String, val example: String) {
    SUFFIX_INVERTED("_inverted", "photo_inverted.jpg"),
    SUFFIX_MIRROR("_mirror", "photo_mirror.jpg"),
    TIMESTAMP("Timestamp", "photo_20261222_213000.jpg"),
    PREFIX_RETREVNI("retrevni_", "retrevni_photo.jpg"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val stripExifMetadata: Boolean = false,
    val outputFolderName: String = GallerySaver.DEFAULT_ALBUM_NAME,
    val filenameFormat: FilenameFormat = FilenameFormat.SUFFIX_INVERTED,
)

class RetrevniPrefsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("retrevni_prefs", Context.MODE_PRIVATE)

    fun load(): UserPreferences {
        val theme = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        val format = prefs.getString(KEY_FILENAME_FORMAT, FilenameFormat.SUFFIX_INVERTED.name)
            ?.let { runCatching { FilenameFormat.valueOf(it) }.getOrNull() }
            ?: FilenameFormat.SUFFIX_INVERTED

        val folder = sanitizeFolderName(
            prefs.getString(KEY_OUTPUT_FOLDER, GallerySaver.DEFAULT_ALBUM_NAME)
        )

        return UserPreferences(
            themeMode = theme,
            stripExifMetadata = prefs.getBoolean(KEY_STRIP_EXIF, false),
            outputFolderName = folder,
            filenameFormat = format
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun setStripExifMetadata(strip: Boolean) {
        prefs.edit().putBoolean(KEY_STRIP_EXIF, strip).apply()
    }

    fun setOutputFolderName(rawFolder: String): String {
        val clean = sanitizeFolderName(rawFolder)
        prefs.edit().putString(KEY_OUTPUT_FOLDER, clean).apply()
        return clean
    }

    fun setFilenameFormat(format: FilenameFormat) {
        prefs.edit().putString(KEY_FILENAME_FORMAT, format.name).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_STRIP_EXIF = "strip_exif"
        private const val KEY_OUTPUT_FOLDER = "output_folder"
        private const val KEY_FILENAME_FORMAT = "filename_format"

        private val invalidFolderChars = Regex("""[\\/:*?"<>|.]""")

        fun sanitizeFolderName(raw: String?): String {
            return raw?.replace(invalidFolderChars, "")
                ?.trim()
                ?.take(32)
                ?.ifBlank { GallerySaver.DEFAULT_ALBUM_NAME }
                ?: GallerySaver.DEFAULT_ALBUM_NAME
        }
    }
}
