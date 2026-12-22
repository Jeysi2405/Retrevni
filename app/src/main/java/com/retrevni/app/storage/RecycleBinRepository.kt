package com.retrevni.app.storage

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.ceil

data class TrashedPhoto(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val deletedAtMillis: Long,
    val filePath: String,
    val width: Int = 0,
    val height: Int = 0,
) {
    val file: File get() = File(filePath)
    val uri: Uri get() = Uri.fromFile(file)
}

data class RestoredPhotoRef(
    val uri: Uri,
    val displayName: String,
)

object RecycleBinRetention {
    const val RETENTION_DAYS = 30
    const val RETENTION_MILLIS = RETENTION_DAYS * 24L * 60L * 60L * 1000L

    fun isExpired(deletedAtMillis: Long, nowMillis: Long): Boolean {
        return (nowMillis - deletedAtMillis) >= RETENTION_MILLIS
    }

    fun daysRemaining(deletedAtMillis: Long, nowMillis: Long): Int {
        val remaining = (deletedAtMillis + RETENTION_MILLIS) - nowMillis
        if (remaining <= 0L) return 0
        val dayMs = 24.0 * 60.0 * 60.0 * 1000.0
        return ceil(remaining.toDouble() / dayMs).toInt().coerceIn(1, RETENTION_DAYS)
    }
}

/**
 * Local 30-day Recycle Bin for deleted inverted photos.
 * Stores lossless original bytes in app-private storage and automatically purges
 * items older than 30 days.
 */
class RecycleBinRepository(private val context: Context) {

    private val binDir: File
        get() = File(context.filesDir, "recycle_bin").apply { mkdirs() }

    private val metadataFile: File
        get() = File(binDir, "metadata.json")

    /**
     * Purges any trashed items older than 30 days and returns remaining items newest-first.
     */
    suspend fun loadAndPurgeExpired(nowMillis: Long = System.currentTimeMillis()): List<TrashedPhoto> =
        withContext(Dispatchers.IO) {
            val all = readManifest()
            val kept = ArrayList<TrashedPhoto>(all.size)
            var changed = false

            for (item in all) {
                val fileExists = item.file.exists()
                if (!fileExists || RecycleBinRetention.isExpired(item.deletedAtMillis, nowMillis)) {
                    if (fileExists) item.file.delete()
                    changed = true
                } else {
                    kept.add(item)
                }
            }

            if (changed) {
                writeManifest(kept)
            }

            kept.sortedByDescending { it.deletedAtMillis }
        }

    /**
     * Copies a photo's full lossless bytes into the 30-day Recycle Bin.
     * Caller removes the MediaStore entry after this succeeds.
     */
    suspend fun moveToBin(photo: DevicePhoto, nowMillis: Long = System.currentTimeMillis()): TrashedPhoto =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(photo.uri) ?: inferMimeType(photo.displayName)
            val ext = photo.displayName.substringAfterLast('.', "").lowercase().ifBlank {
                when (mimeType) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
            }
            val id = UUID.randomUUID().toString()
            val targetFile = File(binDir, "$id.$ext")

            resolver.openInputStream(photo.uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: throw IOException("Unable to read photo for recycle bin")

            val entry = TrashedPhoto(
                id = id,
                displayName = photo.displayName,
                mimeType = mimeType,
                deletedAtMillis = nowMillis,
                filePath = targetFile.absolutePath,
                width = photo.width,
                height = photo.height
            )

            val updated = readManifest().toMutableList().apply { add(0, entry) }
            writeManifest(updated)
            entry
        }

    /**
     * Restores trashed photos back into Pictures/Retrevni/ losslessly and removes them from bin.
     */
    suspend fun restoreFromBin(ids: Set<String>, outputTreeUri: Uri? = null): List<RestoredPhotoRef> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val current = readManifest()
        val remaining = ArrayList<TrashedPhoto>(current.size)
        val restored = ArrayList<RestoredPhotoRef>()

        for (item in current) {
            if (item.id in ids) {
                if (item.file.exists()) {
                    val savedUri = GallerySaver.saveImage(
                        context = context,
                        displayName = item.displayName,
                        mimeType = item.mimeType,
                        outputTreeUri = outputTreeUri
                    ) { out ->
                        item.file.inputStream().use { input -> input.copyTo(out) }
                    }
                    item.file.delete()
                    restored.add(RestoredPhotoRef(uri = savedUri, displayName = item.displayName))
                }
            } else {
                remaining.add(item)
            }
        }

        writeManifest(remaining)
        restored
    }

    /**
     * Permanently deletes selected items from the Recycle Bin immediately.
     */
    suspend fun deletePermanently(ids: Set<String>): Int = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext 0
        val current = readManifest()
        val remaining = ArrayList<TrashedPhoto>(current.size)
        var deletedCount = 0

        for (item in current) {
            if (item.id in ids) {
                item.file.delete()
                deletedCount++
            } else {
                remaining.add(item)
            }
        }

        writeManifest(remaining)
        deletedCount
    }

    suspend fun emptyBin(): Int = withContext(Dispatchers.IO) {
        val current = readManifest()
        current.forEach { it.file.delete() }
        writeManifest(emptyList())
        current.size
    }

    private fun readManifest(): List<TrashedPhoto> {
        if (!metadataFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(metadataFile.readText())
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                TrashedPhoto(
                    id = obj.getString("id"),
                    displayName = obj.getString("displayName"),
                    mimeType = obj.optString("mimeType", "image/jpeg"),
                    deletedAtMillis = obj.getLong("deletedAtMillis"),
                    filePath = obj.getString("filePath"),
                    width = obj.optInt("width", 0),
                    height = obj.optInt("height", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun writeManifest(items: List<TrashedPhoto>) {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("displayName", item.displayName)
                    put("mimeType", item.mimeType)
                    put("deletedAtMillis", item.deletedAtMillis)
                    put("filePath", item.filePath)
                    put("width", item.width)
                    put("height", item.height)
                }
            )
        }
        metadataFile.writeText(array.toString())
    }

    private fun inferMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }
}
