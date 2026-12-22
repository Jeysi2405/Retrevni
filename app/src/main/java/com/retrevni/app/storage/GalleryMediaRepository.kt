package com.retrevni.app.storage

import android.content.ContentUris
import android.content.Context
import android.net.Uri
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
)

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
     * Loads photos saved by Retrevni in Pictures/<albumName>/.
     */
    suspend fun loadRetrevniAlbumPhotos(
        albumName: String = GallerySaver.DEFAULT_ALBUM_NAME,
    ): List<DevicePhoto> = queryPhotos(
        selection = "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} = ?",
        selectionArgs = arrayOf(RetrevniPrefsRepository.sanitizeFolderName(albumName))
    )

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

                photos.add(
                    DevicePhoto(
                        mediaId = id,
                        uri = uri,
                        displayName = name,
                        bucketName = bucket,
                        width = width,
                        height = height,
                        dateAddedSec = dateAdded
                    )
                )
            }
        }
        photos
    }
}
