package com.retrevni.app.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecycleBinRetentionTest {

    @Test
    fun calculates30DayRetentionAndExpirationAccurately() {
        val deletedAt = 1_700_000_000_000L
        val oneDayMs = 24L * 60L * 60L * 1000L

        assertFalse(RecycleBinRetention.isExpired(deletedAt, deletedAt))
        assertEquals(30, RecycleBinRetention.daysRemaining(deletedAt, deletedAt))

        assertFalse(RecycleBinRetention.isExpired(deletedAt, deletedAt + 15 * oneDayMs))
        assertEquals(15, RecycleBinRetention.daysRemaining(deletedAt, deletedAt + 15 * oneDayMs))

        assertFalse(RecycleBinRetention.isExpired(deletedAt, deletedAt + 29 * oneDayMs + 1000L))
        assertEquals(1, RecycleBinRetention.daysRemaining(deletedAt, deletedAt + 29 * oneDayMs + 1000L))

        assertTrue(RecycleBinRetention.isExpired(deletedAt, deletedAt + 30 * oneDayMs))
        assertEquals(0, RecycleBinRetention.daysRemaining(deletedAt, deletedAt + 30 * oneDayMs))
    }
}
