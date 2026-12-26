package com.retrevni.app.storage

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class AlbumQueryHelperTest {

    private fun ts(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance(Locale.US).apply {
            set(year, month, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private val sample = listOf(
        AlbumPhotoRecord(
            mediaId = 1L,
            displayName = "retrevni_sunset.jpg",
            dateAddedSec = 100L,
            dateTakenMillis = ts(2026, Calendar.NOVEMBER, 5),
            width = 2000,
            height = 1500,
            fileSizeBytes = 1_500_000L
        ),
        AlbumPhotoRecord(
            mediaId = 2L,
            displayName = "retrevni_portrait.png",
            dateAddedSec = 300L,
            dateTakenMillis = ts(2026, Calendar.DECEMBER, 24),
            width = 4000,
            height = 3000,
            fileSizeBytes = 8_200_000L
        ),
        AlbumPhotoRecord(
            mediaId = 3L,
            displayName = "retrevni_beach.jpg",
            dateAddedSec = 200L,
            dateTakenMillis = ts(2026, Calendar.DECEMBER, 10),
            width = 3000,
            height = 2000,
            fileSizeBytes = 4_000_000L
        )
    )

    @Test
    fun sortModesOrderByNewestOldestAndLargest() {
        val newest = AlbumQueryHelper.filterAndSortRecords(sample, "", AlbumSortMode.NEWEST, false, emptySet())
        assertEquals(listOf(2L, 3L, 1L), newest.map { it.mediaId })

        val oldest = AlbumQueryHelper.filterAndSortRecords(sample, "", AlbumSortMode.OLDEST, false, emptySet())
        assertEquals(listOf(1L, 3L, 2L), oldest.map { it.mediaId })

        val largest = AlbumQueryHelper.filterAndSortRecords(sample, "", AlbumSortMode.LARGEST, false, emptySet())
        assertEquals(listOf(2L, 3L, 1L), largest.map { it.mediaId })
    }

    @Test
    fun searchFiltersByFilenameDateAndFavorites() {
        val byName = AlbumQueryHelper.filterAndSortRecords(sample, "beach", AlbumSortMode.NEWEST, false, emptySet())
        assertEquals(listOf(3L), byName.map { it.mediaId })

        val byDate = AlbumQueryHelper.filterAndSortRecords(sample, "Nov 5", AlbumSortMode.NEWEST, false, emptySet())
        assertEquals(listOf(1L), byDate.map { it.mediaId })

        val favKeys = setOf(AlbumFavoritesHelper.normalizeKey("retrevni_sunset.jpg"))
        val byFav = AlbumQueryHelper.filterAndSortRecords(sample, "", AlbumSortMode.NEWEST, true, favKeys)
        assertEquals(listOf(1L), byFav.map { it.mediaId })
    }
}
