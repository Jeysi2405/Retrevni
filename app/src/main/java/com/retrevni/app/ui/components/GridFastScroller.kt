package com.retrevni.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Right-edge draggable fast-scroller thumb with a floating date pill bubble while scrubbing
 * through large photo grids.
 */
@Composable
fun GridFastScroller(
    gridState: LazyGridState,
    totalItemCount: Int,
    sectionLabelForIndex: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    if (totalItemCount < 12) return

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var visible by remember { mutableStateOf(false) }

    val isScrolling by remember { derivedStateOf { gridState.isScrollInProgress } }

    LaunchedEffect(isScrolling, isDragging) {
        if (isScrolling || isDragging) {
            visible = true
        } else {
            delay(1350L)
            visible = false
        }
    }

    val listFraction by remember(totalItemCount) {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val total = layout.totalItemsCount
            val visibleCount = layout.visibleItemsInfo.size
            if (total <= visibleCount || total <= 1) {
                0f
            } else {
                val maxFirst = (total - visibleCount).coerceAtLeast(1)
                (gridState.firstVisibleItemIndex.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    val activeFraction = if (isDragging) dragFraction else listFraction
    val smoothFraction by animateFloatAsState(
        targetValue = activeFraction,
        animationSpec = tween(durationMillis = if (isDragging) 16 else 90),
        label = "fast_scroll_thumb_frac"
    )

    val currentIndex = ((activeFraction * (totalItemCount - 1)).roundToInt()).coerceIn(0, (totalItemCount - 1).coerceAtLeast(0))
    val activeSectionLabel = remember(currentIndex, totalItemCount) {
        sectionLabelForIndex(currentIndex)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(300)),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxHeight()
                .padding(top = 12.dp, bottom = 104.dp, end = 4.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            val thumbHeightDp = 46.dp
            val trackHeightPx = with(density) { (maxHeight - thumbHeightDp).toPx().coerceAtLeast(1f) }
            val thumbOffsetY = (trackHeightPx * smoothFraction).roundToInt()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.offset { IntOffset(0, thumbOffsetY) }
            ) {
                AnimatedVisibility(
                    visible = isDragging && !activeSectionLabel.isNullOrBlank(),
                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.90f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioColors.SurfaceElevated)
                            .border(1.dp, StudioColors.Border, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = activeSectionLabel.orEmpty(),
                            color = StudioColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Wide touch target containing a sleek visible pill thumb
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(thumbHeightDp)
                        .pointerInput(totalItemCount, trackHeightPx) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    dragFraction = listFraction
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = (dragFraction + dragAmount / trackHeightPx).coerceIn(0f, 1f)
                                    dragFraction = next
                                    val targetIdx = ((next * (totalItemCount - 1)).roundToInt())
                                        .coerceIn(0, (totalItemCount - 1).coerceAtLeast(0))
                                    scope.launch {
                                        gridState.scrollToItem(targetIdx)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(if (isDragging) 10.dp else 6.dp)
                            .height(thumbHeightDp)
                            .clip(CircleShape)
                            .background(if (isDragging) StudioColors.AccentBlue else StudioColors.TextSecondary.copy(alpha = 0.55f))
                            .border(
                                width = 1.dp,
                                color = if (isDragging) Color.White.copy(alpha = 0.45f) else StudioColors.Border,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}
