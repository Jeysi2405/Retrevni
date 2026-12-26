package com.retrevni.app.storage

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumFavoritesHelperTest {

    @Test
    fun toggleAddsAndRemovesCaseInsensitively() {
        val step1 = AlbumFavoritesHelper.toggle(emptySet(), "Retrevni_Photo1.JPG")
        assertTrue(AlbumFavoritesHelper.isFavorite(step1, "retrevni_photo1.jpg"))

        val step2 = AlbumFavoritesHelper.toggle(step1, "retrevni_photo1.jpg")
        assertFalse(AlbumFavoritesHelper.isFavorite(step2, "Retrevni_Photo1.JPG"))
    }
}
