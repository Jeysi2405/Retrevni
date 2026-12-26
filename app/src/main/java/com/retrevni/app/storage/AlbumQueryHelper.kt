package com.retrevni.app.storage

enum class AlbumSortMode(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    LARGEST("Largest"),
}

/**
 * Pure filtering and sorting helper for the Albums grid.
 * Operates on a lightweight snapshot ([AlbumPhotoRecord]) so it is directly unit-testable on the JVM
 * without Android Uri stubs.
 */
data class AlbumPhotoRecord(
    val mediaId: Long,
    val displayName: String,
    val dateAddedSec: Long,
    val dateTakenMillis: Long,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
) {
    val dateTakenLabel: String?
        get() = PhotoDateFormatter.format(dateTakenMillis)
}

object AlbumQueryHelper {

    fun filterAndSort(
        photos: List<DevicePhoto>,
        query: String,
        sortMode: AlbumSortMode,
        favoritesOnly: Boolean,
        favoriteKeys: Set<String>,
    ): List<DevicePhoto> {
        val recordsById = photos.associateBy { it.mediaId }
        val sortedRecords = filterAndSortRecords(
            records = photos.map { photo ->
                AlbumPhotoRecord(
                    mediaId = photo.mediaId,
                    displayName = photo.displayName,
                    dateAddedSec = photo.dateAddedSec,
                    dateTakenMillis = photo.dateTakenMillis,
                    width = photo.width,
                    height = photo.height,
                    fileSizeBytes = photo.fileSizeBytes
                )
            },
            query = query,
            sortMode = sortMode,
            favoritesOnly = favoritesOnly,
            favoriteKeys = favoriteKeys
        )
        return sortedRecords.mapNotNull { recordsById[it.mediaId] }
    }

    fun filterAndSortRecords(
        records: List<AlbumPhotoRecord>,
        query: String,
        sortMode: AlbumSortMode,
        favoritesOnly: Boolean,
        favoriteKeys: Set<String>,
    ): List<AlbumPhotoRecord> {
        val trimmed = query.trim()

        val filtered = records.filter { item ->
            if (favoritesOnly && !AlbumFavoritesHelper.isFavorite(favoriteKeys, item.displayName)) {
                return@filter false
            }
            if (trimmed.isNotEmpty()) {
                val matchesName = item.displayName.contains(trimmed, ignoreCase = true)
                val matchesDate = item.dateTakenLabel?.contains(trimmed, ignoreCase = true) == true
                if (!matchesName && !matchesDate) return@filter false
            }
            true
        }

        return when (sortMode) {
            AlbumSortMode.NEWEST -> filtered.sortedWith(
                compareByDescending<AlbumPhotoRecord> { effectiveTimestampMs(it) }
                    .thenByDescending { it.mediaId }
            )
            AlbumSortMode.OLDEST -> filtered.sortedWith(
                compareBy<AlbumPhotoRecord> { effectiveTimestampMs(it) }
                    .thenBy { it.mediaId }
            )
            AlbumSortMode.LARGEST -> filtered.sortedWith(
                compareByDescending<AlbumPhotoRecord> { sizeScore(it) }
                    .thenByDescending { effectiveTimestampMs(it) }
                    .thenByDescending { it.mediaId }
            )
        }
    }

    private fun effectiveTimestampMs(item: AlbumPhotoRecord): Long {
        return if (item.dateTakenMillis > 0L) item.dateTakenMillis else item.dateAddedSec * 1000L
    }

    private fun sizeScore(item: AlbumPhotoRecord): Long {
        if (item.fileSizeBytes > 0L) return item.fileSizeBytes
        return item.width.toLong() * item.height.toLong()
    }
}
