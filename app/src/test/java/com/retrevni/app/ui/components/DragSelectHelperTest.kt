package com.retrevni.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DragSelectHelperTest {

    @Test
    fun dragRangeSelectsForwardAndBackward() {
        val keys = listOf(10L, 20L, 30L, 40L, 50L)

        val forward = DragSelectHelper.computeUpdatedSelection(
            initialSelection = setOf(10L),
            selectMode = true,
            startIndex = 1,
            currentIndex = 3,
            allKeys = keys
        )
        assertEquals(listOf(10L, 20L, 30L, 40L), forward)

        val backwardUnselect = DragSelectHelper.computeUpdatedSelection(
            initialSelection = setOf(10L, 20L, 30L, 40L),
            selectMode = false,
            startIndex = 3,
            currentIndex = 1,
            allKeys = keys
        )
        assertEquals(listOf(10L), backwardUnselect)
    }
}
