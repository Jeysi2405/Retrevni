package com.retrevni.app.storage

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class PhotoDateGroupingTest {

    @Test
    fun sectionLabelsClassifyTodayYesterdayAndMonthYear() {
        val now = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val todayTs = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 8, 30, 0)
        }.timeInMillis

        val yesterdayTs = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.DECEMBER, 25, 22, 0, 0)
        }.timeInMillis

        val olderTs = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 10, 12, 0, 0)
        }.timeInMillis

        assertEquals("Today", PhotoDateGrouping.sectionLabel(todayTs, now, Locale.US))
        assertEquals("Yesterday", PhotoDateGrouping.sectionLabel(yesterdayTs, now, Locale.US))
        assertEquals("Nov 2026", PhotoDateGrouping.sectionLabel(olderTs, now, Locale.US))
        assertEquals("Earlier", PhotoDateGrouping.sectionLabel(0L, now, Locale.US))
    }
}
