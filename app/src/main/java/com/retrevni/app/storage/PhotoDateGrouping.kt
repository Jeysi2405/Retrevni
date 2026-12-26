package com.retrevni.app.storage

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface PhotoGridEntry {
    val gridKey: String

    data class Header(
        val label: String,
        val occurrence: Int = 0,
    ) : PhotoGridEntry {
        override val gridKey: String = "header_${label}_$occurrence"
    }

    data class Item(
        val photo: DevicePhoto,
        val photoIndex: Int,
        val sectionLabel: String,
    ) : PhotoGridEntry {
        override val gridKey: String = "photo_${photo.mediaId}"
    }
}

object PhotoDateGrouping {

    fun sectionLabel(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.US,
    ): String {
        if (timestampMillis <= 0L) return "Earlier"

        val nowCal = Calendar.getInstance(locale).apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance(locale).apply { timeInMillis = timestampMillis }

        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)

        if (sameYear && dayDiff == 0) return "Today"

        val yesterdayCal = Calendar.getInstance(locale).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        if (yesterdayCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            yesterdayCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Yesterday"
        }

        return SimpleDateFormat("MMM yyyy", locale).format(Date(timestampMillis))
    }

    fun groupPhotos(
        photos: List<DevicePhoto>,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.US,
    ): List<PhotoGridEntry> {
        if (photos.isEmpty()) return emptyList()
        val entries = ArrayList<PhotoGridEntry>(photos.size + 12)
        val seenCounts = HashMap<String, Int>()
        var lastLabel: String? = null

        photos.forEachIndexed { index, photo ->
            val ts = if (photo.dateTakenMillis > 0L) photo.dateTakenMillis else photo.dateAddedSec * 1000L
            val label = sectionLabel(ts, nowMillis, locale)
            if (label != lastLabel) {
                val count = seenCounts[label] ?: 0
                seenCounts[label] = count + 1
                entries.add(PhotoGridEntry.Header(label, count))
                lastLabel = label
            }
            entries.add(PhotoGridEntry.Item(photo = photo, photoIndex = index, sectionLabel = label))
        }
        return entries
    }

    fun flatPhotos(
        photos: List<DevicePhoto>,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.US,
    ): List<PhotoGridEntry.Item> {
        return photos.mapIndexed { index, photo ->
            val ts = if (photo.dateTakenMillis > 0L) photo.dateTakenMillis else photo.dateAddedSec * 1000L
            PhotoGridEntry.Item(
                photo = photo,
                photoIndex = index,
                sectionLabel = sectionLabel(ts, nowMillis, locale)
            )
        }
    }
}
