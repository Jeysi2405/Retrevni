package com.retrevni.app.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun detectsNewerSemVerReleases() {
        assertTrue(VersionComparator.isNewer("1.0.0", "1.1.0"))
        assertTrue(VersionComparator.isNewer("1.0.0", "v1.0.1"))
        assertTrue(VersionComparator.isNewer("1.2.0", "1.10.0"))
        assertTrue(VersionComparator.isNewer("1.9.9", "2.0.0"))
    }

    @Test
    fun returnsFalseForEqualOrOlderVersions() {
        assertFalse(VersionComparator.isNewer("1.1.0", "1.1.0"))
        assertFalse(VersionComparator.isNewer("1.1.0", "v1.1.0"))
        assertFalse(VersionComparator.isNewer("1.2.0", "1.1.9"))
        assertFalse(VersionComparator.isNewer("2.0.0", "1.99.99"))
    }
}
