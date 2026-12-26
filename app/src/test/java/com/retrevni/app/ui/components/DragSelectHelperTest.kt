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

    @Test
    fun dragRangeSkipsNullHeaderSlots() {
        val keysWithHeaders = listOf<Long?>(null, 10L, 20L, null, 30L)
        val selected = DragSelectHelper.computeUpdatedSelection(
            initialSelection = emptySet(),
            selectMode = true,
            startIndex = 1,
            currentIndex = 4,
            allKeys = keysWithHeaders
        )
        assertEquals(listOf(10L, 20L, 30L), selected)
    }
}
