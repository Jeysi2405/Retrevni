package com.retrevni.app.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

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

object AlbumFavoritesHelper {
    fun normalizeKey(displayName: String): String = displayName.trim().lowercase()

    fun toggle(current: Set<String>, key: String): Set<String> {
        val clean = normalizeKey(key)
        if (clean.isEmpty()) return current
        return if (clean in current) current - clean else current + clean
    }

    fun isFavorite(favorites: Set<String>, displayName: String): Boolean {
        val clean = normalizeKey(displayName)
        return clean.isNotEmpty() && clean in favorites
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val stripExifMetadata: Boolean = false,
    val autoDeleteOriginal: Boolean = false,
    val outputTreeUri: String? = null,
    val outputFolderDisplayName: String = "Pictures/Retrevni",
    val favoritePhotoKeys: Set<String> = emptySet(),
) {
    val albumTitle: String
        get() = outputFolderDisplayName.substringAfterLast('/').ifBlank { GallerySaver.DEFAULT_ALBUM_NAME }
}

class RetrevniPrefsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("retrevni_prefs", Context.MODE_PRIVATE)

    fun load(): UserPreferences {
        val theme = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

        val treeUri = prefs.getString(KEY_OUTPUT_TREE_URI, null)?.takeIf { it.isNotBlank() }
        val display = prefs.getString(KEY_OUTPUT_DISPLAY, null)?.takeIf { it.isNotBlank() }
            ?: "Pictures/${GallerySaver.DEFAULT_ALBUM_NAME}"
        val favs = prefs.getStringSet(KEY_FAVORITES, emptySet())
            ?.map { AlbumFavoritesHelper.normalizeKey(it) }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        return UserPreferences(
            themeMode = theme,
            stripExifMetadata = prefs.getBoolean(KEY_STRIP_EXIF, false),
            autoDeleteOriginal = prefs.getBoolean(KEY_AUTO_DELETE_ORIGINAL, false),
            outputTreeUri = treeUri,
            outputFolderDisplayName = display,
            favoritePhotoKeys = favs
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun setStripExifMetadata(strip: Boolean) {
        prefs.edit().putBoolean(KEY_STRIP_EXIF, strip).apply()
    }

    fun setAutoDeleteOriginal(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_DELETE_ORIGINAL, enabled).apply()
    }

    fun setFavoriteKeys(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_FAVORITES, keys.toSet()).apply()
    }

    fun setOutputTreeUri(treeUri: Uri): String {
        val label = extractReadableFolderPath(treeUri)
        prefs.edit()
            .putString(KEY_OUTPUT_TREE_URI, treeUri.toString())
            .putString(KEY_OUTPUT_DISPLAY, label)
            .apply()
        return label
    }

    fun resetOutputFolderToDefault(): String {
        val defaultLabel = "Pictures/${GallerySaver.DEFAULT_ALBUM_NAME}"
        prefs.edit()
            .remove(KEY_OUTPUT_TREE_URI)
            .putString(KEY_OUTPUT_DISPLAY, defaultLabel)
            .apply()
        return defaultLabel
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_STRIP_EXIF = "strip_exif"
        private const val KEY_AUTO_DELETE_ORIGINAL = "auto_delete_original"
        private const val KEY_OUTPUT_TREE_URI = "output_tree_uri"
        private const val KEY_OUTPUT_DISPLAY = "output_display_name"
        private const val KEY_FAVORITES = "favorite_photo_keys"

        private val invalidFolderChars = Regex("""[\\/:*?"<>|.]""")

        fun sanitizeFolderName(raw: String?): String {
            return raw?.replace(invalidFolderChars, "")
                ?.trim()
                ?.take(32)
                ?.ifBlank { GallerySaver.DEFAULT_ALBUM_NAME }
                ?: GallerySaver.DEFAULT_ALBUM_NAME
        }

        fun extractReadableFolderPath(treeUri: Uri): String {
            val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            if (!docId.isNullOrBlank()) {
                val pathPart = docId.substringAfter(':', docId).trim('/')
                if (pathPart.isNotBlank()) return pathPart
            }
            return treeUri.lastPathSegment?.substringAfter(':')?.trim('/')?.ifBlank { "Custom Folder" }
                ?: "Custom Folder"
        }
    }
}
