package com.retrevni.app.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Pure range-selection math for drag-to-select across photo grids (including grids with section headers).
 * Null entries in [allKeys] represent non-selectable items (such as date headers) and are skipped safely.
 */
object DragSelectHelper {

    fun <T> computeUpdatedSelection(
        initialSelection: Set<T>,
        selectMode: Boolean,
        startIndex: Int,
        currentIndex: Int,
        allKeys: List<T?>,
    ): List<T> {
        if (allKeys.isEmpty() || startIndex !in allKeys.indices || currentIndex !in allKeys.indices) {
            return initialSelection.toList()
        }
        val low = minOf(startIndex, currentIndex)
        val high = maxOf(startIndex, currentIndex)
        val result = LinkedHashSet(initialSelection)
        for (idx in low..high) {
            val key = allKeys[idx] ?: continue
            if (selectMode) {
                result.add(key)
            } else {
                result.remove(key)
            }
        }
        return result.toList()
    }
}

/**
 * Enables smooth long-press + drag range selection across any [LazyGridState] grid
 * (including date-grouped grids where header slots have null keys),
 * with automatic edge scrolling when the finger approaches the top or bottom of the viewport.
 */
fun <T> Modifier.dragToSelectGrid(
    gridState: LazyGridState,
    keys: List<T?>,
    currentSelection: Set<T>,
    enabled: Boolean = true,
    onSelectionChanged: (List<T>) -> Unit,
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val latestKeys by rememberUpdatedState(keys)
    val latestSelection by rememberUpdatedState(currentSelection)
    val latestOnChanged by rememberUpdatedState(onSelectionChanged)
    val latestEnabled by rememberUpdatedState(enabled)

    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(autoScrollSpeed) {
        if (autoScrollSpeed == 0f) return@LaunchedEffect
        while (isActive && autoScrollSpeed != 0f) {
            gridState.scrollBy(autoScrollSpeed)
            delay(16L)
        }
    }

    this.pointerInput(gridState) {
        fun hitIndexAt(pos: Offset): Int? {
            val x = pos.x.toInt()
            val y = pos.y.toInt()
            for (item in gridState.layoutInfo.visibleItemsInfo) {
                val left = item.offset.x
                val top = item.offset.y
                val right = left + item.size.width
                val bottom = top + item.size.height
                if (x in left..right && y in top..bottom) {
                    return item.index
                }
            }
            return null
        }

        var initialSnapshot: Set<T> = emptySet()
        var startIndex = -1
        var lastIndex = -1
        var selectMode = true

        detectDragGesturesAfterLongPress(
            onDragStart = { startOffset ->
                if (!latestEnabled) return@detectDragGesturesAfterLongPress
                val hit = hitIndexAt(startOffset) ?: return@detectDragGesturesAfterLongPress
                val currentKeys = latestKeys
                if (hit !in currentKeys.indices) return@detectDragGesturesAfterLongPress
                val hitKey = currentKeys[hit] ?: return@detectDragGesturesAfterLongPress

                initialSnapshot = latestSelection.toSet()
                startIndex = hit
                lastIndex = hit
                selectMode = hitKey !in initialSnapshot

                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnChanged(
                    DragSelectHelper.computeUpdatedSelection(
                        initialSelection = initialSnapshot,
                        selectMode = selectMode,
                        startIndex = startIndex,
                        currentIndex = hit,
                        allKeys = currentKeys
                    )
                )
            },
            onDrag = { change, _ ->
                if (!latestEnabled || startIndex < 0) return@detectDragGesturesAfterLongPress
                change.consume()
                val pos = change.position
                val viewportHeight = size.height.toFloat().coerceAtLeast(1f)
                val edgeThreshold = (viewportHeight * 0.14f).coerceIn(72f, 160f)

                autoScrollSpeed = when {
                    pos.y < edgeThreshold -> -((edgeThreshold - pos.y) / edgeThreshold) * 26f
                    pos.y > viewportHeight - edgeThreshold -> ((pos.y - (viewportHeight - edgeThreshold)) / edgeThreshold) * 26f
                    else -> 0f
                }

                val hit = hitIndexAt(pos) ?: return@detectDragGesturesAfterLongPress
                if (hit != lastIndex && hit in latestKeys.indices) {
                    lastIndex = hit
                    if (latestKeys[hit] != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnChanged(
                        DragSelectHelper.computeUpdatedSelection(
                            initialSelection = initialSnapshot,
                            selectMode = selectMode,
                            startIndex = startIndex,
                            currentIndex = hit,
                            allKeys = latestKeys
                        )
                    )
                }
            },
            onDragEnd = {
                autoScrollSpeed = 0f
                startIndex = -1
                lastIndex = -1
            },
            onDragCancel = {
                autoScrollSpeed = 0f
                startIndex = -1
                lastIndex = -1
            }
        )
    }
}
