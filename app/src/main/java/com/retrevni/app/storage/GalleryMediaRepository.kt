package com.retrevni.app.storage

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DevicePhoto(
    val mediaId: Long,
    val uri: Uri,
    val displayName: String,
    val bucketName: String,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long,
    val dateTakenMillis: Long = dateAddedSec * 1000L,
    val fileSizeBytes: Long = 0L,
) {
    val dateTakenLabel: String?
        get() = PhotoDateFormatter.format(dateTakenMillis)
}

object PhotoDateFormatter {
    fun format(millis: Long): String? {
        if (millis <= 0L) return null
        return runCatching {
            val fmt = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
            fmt.format(java.util.Date(millis))
        }.getOrNull()
    }
}

data class PhotoBucket(
    val name: String,
    val count: Int,
)

object GalleryBucketBuilder {
    const val ALL_BUCKET = "All"

    fun buildBuckets(bucketNames: List<String>): List<PhotoBucket> {
        if (bucketNames.isEmpty()) return listOf(PhotoBucket(ALL_BUCKET, 0))
        val counts = LinkedHashMap<String, Int>()
        for (raw in bucketNames) {
            val clean = raw.trim().ifBlank { "Other" }
            counts[clean] = (counts[clean] ?: 0) + 1
        }
        val sortedAlbums = counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .map { PhotoBucket(it.key, it.value) }
        return listOf(PhotoBucket(ALL_BUCKET, bucketNames.size)) + sortedAlbums
    }
}

class GalleryMediaRepository(private val context: Context) {

    /**
     * Loads all local device photos from MediaStore sorted newest-first.
     */
    suspend fun loadDevicePhotos(): List<DevicePhoto> = queryPhotos(
        selection = null,
        selectionArgs = null
    )

    /**
     * Loads photos saved by Retrevni either from a user-chosen SAF folder ([outputTreeUri])
     * or from Pictures/Retrevni/ via MediaStore.
     */
    suspend fun loadRetrevniAlbumPhotos(
        outputTreeUri: Uri? = null,
    ): List<DevicePhoto> {
        if (outputTreeUri != null) {
            return queryDocumentTreePhotos(outputTreeUri)
        }
        return queryPhotos(
            selection = "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} = ?",
            selectionArgs = arrayOf(GallerySaver.DEFAULT_ALBUM_NAME)
        )
    }

    private suspend fun queryDocumentTreePhotos(treeUri: Uri): List<DevicePhoto> =
        withContext(Dispatchers.IO) {
            val photos = ArrayList<DevicePhoto>()
            val parentDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return@withContext emptyList()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            )

            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                    while (cursor.moveToNext()) {
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else ""
                        if (!mime.startsWith("image/", ignoreCase = true)) continue

                        val docId = cursor.getString(idCol)
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "photo.jpg" else "photo.jpg"
                        val modifiedMs = if (modCol >= 0) cursor.getLong(modCol) else 0L
                        val modifiedSec = modifiedMs / 1000L
                        val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L

                        photos.add(
                            DevicePhoto(
                                mediaId = docId.hashCode().toLong() and 0x7FFFFFFFL,
                                uri = docUri,
                                displayName = name,
                                bucketName = RetrevniPrefsRepository.extractReadableFolderPath(treeUri),
                                width = 0,
                                height = 0,
                                dateAddedSec = modifiedSec,
                                dateTakenMillis = modifiedMs,
                                fileSizeBytes = sizeBytes
                            )
                        )
                    }
                }
            }
            photos.sortedByDescending { it.dateAddedSec }
        }

    private suspend fun queryPhotos(
        selection: String?,
        selectionArgs: Array<String>?,
    ): List<DevicePhoto> = withContext(Dispatchers.IO) {
        val photos = ArrayList<DevicePhoto>(256)
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media._ID} DESC"

        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
            val dateCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                val name = if (nameCol >= 0) cursor.getString(nameCol) ?: "photo.jpg" else "photo.jpg"
                val bucket = if (bucketCol >= 0) {
                    cursor.getString(bucketCol)?.trim().orEmpty().ifBlank { "Other" }
                } else {
                    "Other"
                }
                val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                val rawTaken = if (takenCol >= 0) cursor.getLong(takenCol) else 0L
                val dateTakenMs = if (rawTaken > 0L) rawTaken else dateAdded * 1000L
                val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L

                photos.add(
                    DevicePhoto(
                        mediaId = id,
                        uri = uri,
                        displayName = name,
                        bucketName = bucket,
                        width = width,
                        height = height,
                        dateAddedSec = dateAdded,
                        dateTakenMillis = dateTakenMs,
                        fileSizeBytes = sizeBytes
                    )
                )
            }
        }
        photos
    }
}
