package com.retrevni.app.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryBucketTest {

    @Test
    fun groupsAndSortsBucketsByCountDescendingWithAllFirst() {
        val buckets = GalleryBucketBuilder.buildBuckets(
            listOf("Camera", "Screenshots", "Camera", "Camera", "Screenshots", "Download")
        )
        assertEquals(
            listOf(
                PhotoBucket("All", 6),
                PhotoBucket("Camera", 3),
                PhotoBucket("Screenshots", 2),
                PhotoBucket("Download", 1)
            ),
            buckets
        )
    }

    @Test
    fun handlesEmptyAndBlankBucketNames() {
        assertEquals(listOf(PhotoBucket("All", 0)), GalleryBucketBuilder.buildBuckets(emptyList()))
        assertEquals(
            listOf(PhotoBucket("All", 2), PhotoBucket("Other", 2)),
            GalleryBucketBuilder.buildBuckets(listOf("", "   "))
        )
    }
}
