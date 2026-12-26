package com.retrevni.app.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Images
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Images
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.GalleryBucketBuilder
import com.retrevni.app.storage.PhotoDateGrouping
import com.retrevni.app.storage.PhotoGridEntry
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.delay

@Composable
fun InAppPhotoPickerDialog(
    devicePhotos: List<DevicePhoto>,
    isLoading: Boolean,
    hasFullAccess: Boolean,
    hasAnyAccess: Boolean,
    onRequestAccess: () -> Unit,
    onConfirmSelection: (List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val haptic = LocalHapticFeedback.current
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var activeBucket by remember { mutableStateOf(GalleryBucketBuilder.ALL_BUCKET) }
    var albumMenuExpanded by remember { mutableStateOf(false) }
    var columnCount by remember { mutableIntStateOf(3) }
    var columnChangeToken by remember { mutableIntStateOf(0) }
    var showColumnBadge by remember { mutableStateOf(false) }
    var livePinchFeedback by remember { mutableFloatStateOf(1f) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(columnChangeToken) {
        if (columnChangeToken > 0) {
            showColumnBadge = true
            delay(950L)
            showColumnBadge = false
        }
    }

    val buckets = remember(devicePhotos) {
        GalleryBucketBuilder.buildBuckets(devicePhotos.map { it.bucketName })
    }

    val activeBucketInfo = remember(buckets, activeBucket) {
        buckets.firstOrNull { it.name == activeBucket } ?: buckets.first()
    }

    val filteredPhotos = remember(devicePhotos, activeBucket) {
        if (activeBucket == GalleryBucketBuilder.ALL_BUCKET) {
            devicePhotos
        } else {
            devicePhotos.filter { it.bucketName == activeBucket }
        }
    }

    LaunchedEffect(activeBucket) {
        gridState.scrollToItem(0)
    }

    val thumbSizePx = when (columnCount) {
        2 -> 380
        3 -> 260
        4 -> 200
        else -> 160
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
    ) {
        LightThemeDotBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InteractiveIconButton(
                    icon = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Back",
                    nudgeXOnPressPx = -6f,
                    onClick = onDismiss
                )

                if (hasAnyAccess) {
                    Box(modifier = Modifier.weight(1f)) {
                        val folderInteraction = remember { MutableInteractionSource() }
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (albumMenuExpanded) 180f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "picker_chevron_rot"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .springPressScale(folderInteraction, enabled = buckets.isNotEmpty(), pressedScale = 0.92f)
                                .clip(CircleShape)
                                .background(StudioColors.Surface)
                                .border(1.dp, StudioColors.Border, CircleShape)
                                .clickable(
                                    interactionSource = folderInteraction,
                                    indication = null,
                                    enabled = buckets.isNotEmpty(),
                                    onClick = { albumMenuExpanded = true }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${activeBucketInfo.name} (${activeBucketInfo.count})",
                                color = StudioColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = PhosphorIcons.Regular.CaretDown,
                                contentDescription = "Albums",
                                tint = StudioColors.TextSecondary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer {
                                        rotationZ = chevronRotation
                                    }
                            )
                        }

                        DropdownMenu(
                            expanded = albumMenuExpanded,
                            onDismissRequest = { albumMenuExpanded = false },
                            offset = DpOffset(x = 0.dp, y = 10.dp),
                            containerColor = StudioColors.SurfaceElevated,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, StudioColors.Border),
                            modifier = Modifier
                                .widthIn(min = 220.dp)
                                .heightIn(max = 380.dp)
                                .padding(vertical = 6.dp)
                        ) {
                            buckets.forEach { bucket ->
                                val isCurrent = bucket.name == activeBucket
                                DropdownMenuItem(
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = bucket.name,
                                                color = if (isCurrent) StudioColors.AccentBlueSoft else StudioColors.TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            Text(
                                                text = "${bucket.count}",
                                                color = StudioColors.TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            Icon(
                                                imageVector = PhosphorIcons.Regular.Check,
                                                contentDescription = null,
                                                tint = StudioColors.AccentBlueSoft,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        activeBucket = bucket.name
                                        albumMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Photos",
                        color = StudioColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (hasAnyAccess && !hasFullAccess) {
                    TextButton(onClick = onRequestAccess) {
                        Text(
                            text = "Access",
                            color = StudioColors.AccentBlueSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (hasAnyAccess && filteredPhotos.isNotEmpty() && selectedUris.size < filteredPhotos.size) {
                    TextButton(
                        onClick = {
                            selectedUris.clear()
                            selectedUris.addAll(filteredPhotos.map { it.uri })
                        }
                    ) {
                        Text(
                            text = "Select All",
                            color = StudioColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (!hasAnyAccess) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.Images,
                            contentDescription = null,
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Photo Access",
                            color = StudioColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = onRequestAccess,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.PrimaryButtonBg,
                                contentColor = StudioColors.PrimaryButtonFg
                            ),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Allow Access", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                val animatedGridScale by animateFloatAsState(
                    targetValue = livePinchFeedback,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "picker_grid_pinch_scale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pinchAccum = 1f
                                var multiTouchActive = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        multiTouchActive = true
                                        val zoomDelta = event.calculateZoom()
                                        if (zoomDelta.isFinite() && zoomDelta > 0f) {
                                            pinchAccum *= zoomDelta
                                            livePinchFeedback = (1f + (pinchAccum - 1f) * 0.25f).coerceIn(0.95f, 1.05f)
                                            // Zoom in -> increase columns smoothly up to 5
                                            if (pinchAccum >= 1.18f) {
                                                if (columnCount < 5) {
                                                    columnCount += 1
                                                    columnChangeToken += 1
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                pinchAccum = 1f
                                                livePinchFeedback = 1f
                                            }
                                            // Zoom out -> decrease columns smoothly down to 2
                                            else if (pinchAccum <= 0.84f) {
                                                if (columnCount > 2) {
                                                    columnCount -= 1
                                                    columnChangeToken += 1
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                pinchAccum = 1f
                                                livePinchFeedback = 1f
                                            }
                                        }
                                        event.changes.forEach { it.consume() }
                                    } else if (multiTouchActive) {
                                        livePinchFeedback = 1f
                                    }
                                } while (event.changes.any { it.pressed })
                                livePinchFeedback = 1f
                            }
                        }
                ) {
                    when {
                        isLoading && devicePhotos.isEmpty() -> {
                            CircularProgressIndicator(
                                color = StudioColors.TextPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        filteredPhotos.isEmpty() -> {
                            EmptyStateBadge(
                                icon = PhosphorIcons.Regular.Images,
                                label = "No Photos",
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        else -> {
                            val groupedEntries = remember(filteredPhotos) {
                                PhotoDateGrouping.groupPhotos(filteredPhotos)
                            }
                            val flatKeys = remember(groupedEntries) {
                                groupedEntries.map { entry ->
                                    when (entry) {
                                        is PhotoGridEntry.Header -> null
                                        is PhotoGridEntry.Item -> entry.photo.uri
                                    }
                                }
                            }
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(columnCount),
                                contentPadding = PaddingValues(
                                    start = 4.dp,
                                    end = 4.dp,
                                    top = 4.dp,
                                    bottom = 98.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = animatedGridScale
                                        scaleY = animatedGridScale
                                    }
                                    .dragToSelectGrid(
                                        gridState = gridState,
                                        keys = flatKeys,
                                        currentSelection = selectedUris.toSet(),
                                        enabled = flatKeys.isNotEmpty(),
                                        onSelectionChanged = { next ->
                                            selectedUris.clear()
                                            selectedUris.addAll(next)
                                        }
                                    )
                            ) {
                                items(
                                    items = groupedEntries,
                                    key = { it.gridKey },
                                    span = { entry ->
                                        when (entry) {
                                            is PhotoGridEntry.Header -> GridItemSpan(maxLineSpan)
                                            is PhotoGridEntry.Item -> GridItemSpan(1)
                                        }
                                    }
                                ) { entry ->
                                    when (entry) {
                                        is PhotoGridEntry.Header -> {
                                            Text(
                                                text = entry.label,
                                                color = StudioColors.TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)
                                            )
                                        }
                                        is PhotoGridEntry.Item -> {
                                            val photo = entry.photo
                                            val selectionIndex = selectedUris.indexOf(photo.uri)
                                            val isSelected = selectionIndex >= 0
                                            val tileScale by animateFloatAsState(
                                                targetValue = if (isSelected) 0.93f else 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "picker_tile_scale"
                                            )
                                            val badgeScale by animateFloatAsState(
                                                targetValue = if (isSelected) 1.12f else 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "picker_badge_scale"
                                            )
                                            val tileBorder by animateColorAsState(
                                                targetValue = if (isSelected) StudioColors.AccentBlue else Color.Transparent,
                                                animationSpec = tween(180),
                                                label = "picker_tile_border"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .animateItem(
                                                        placementSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessLow
                                                        )
                                                    )
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .graphicsLayer {
                                                        scaleX = tileScale
                                                        scaleY = tileScale
                                                    }
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(StudioColors.Surface)
                                                    .border(
                                                        width = if (isSelected) 2.dp else 0.dp,
                                                        color = tileBorder,
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (isSelected) {
                                                            selectedUris.remove(photo.uri)
                                                        } else {
                                                            selectedUris.add(photo.uri)
                                                        }
                                                    }
                                            ) {
                                                SkeletonPhotoThumbnail(
                                                    data = photo.uri,
                                                    contentDescription = photo.displayName,
                                                    thumbnailSizePx = thumbSizePx,
                                                    modifier = Modifier.fillMaxSize()
                                                )

                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color.Black.copy(alpha = 0.28f))
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(if (columnCount >= 5) 4.dp else 6.dp)
                                                        .size(if (columnCount >= 5) 18.dp else 21.dp)
                                                        .graphicsLayer {
                                                            scaleX = badgeScale
                                                            scaleY = badgeScale
                                                        }
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) StudioColors.AccentBlue
                                                            else Color.Black.copy(alpha = 0.42f)
                                                        )
                                                        .border(
                                                            width = 1.25.dp,
                                                            color = if (isSelected) StudioColors.AccentBlue
                                                            else Color.White.copy(alpha = 0.65f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Text(
                                                            text = "${selectionIndex + 1}",
                                                            color = StudioColors.AccentWhite,
                                                            fontSize = if (columnCount >= 5) 9.sp else 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            GridFastScroller(
                                gridState = gridState,
                                totalItemCount = groupedEntries.size,
                                sectionLabelForIndex = { idx ->
                                    when (val entry = groupedEntries.getOrNull(idx)) {
                                        is PhotoGridEntry.Header -> entry.label
                                        is PhotoGridEntry.Item -> entry.sectionLabel
                                        null -> null
                                    }
                                },
                                modifier = Modifier.align(Alignment.CenterEnd)
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showColumnBadge,
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.86f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                        exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.90f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioColors.SurfaceElevated.copy(alpha = 0.92f))
                                .border(1.dp, StudioColors.Border, CircleShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$columnCount Columns",
                                color = StudioColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Frosted glass floating nav bar: Red Cancel (unselect) & Regular Check Select
                    val hasSelection = selectedUris.isNotEmpty()
                    val cancelTint by animateColorAsState(
                        targetValue = if (hasSelection) {
                            StudioColors.Danger
                        } else {
                            StudioColors.Danger.copy(alpha = 0.42f)
                        },
                        animationSpec = tween(200),
                        label = "picker_cancel_nav_tint"
                    )
                    val selectTint by animateColorAsState(
                        targetValue = if (hasSelection) {
                            StudioColors.AccentBlueSoft
                        } else {
                            StudioColors.TextSecondary.copy(alpha = 0.45f)
                        },
                        animationSpec = tween(200),
                        label = "picker_select_nav_tint"
                    )

                    FrostedFloatingNavBar(
                        horizontalPadding = 4.dp,
                        itemSpacing = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    ) {
                        FrostedNavActionItem(
                            icon = PhosphorIcons.Regular.X,
                            label = "Cancel",
                            enabled = hasSelection,
                            tint = cancelTint,
                            minWidth = 104.dp,
                            highlightColor = StudioColors.Danger,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedUris.clear()
                            }
                        )
                        FrostedNavActionItem(
                            icon = PhosphorIcons.Regular.Check,
                            label = if (hasSelection) "Select (${selectedUris.size})" else "Select",
                            enabled = hasSelection,
                            tint = selectTint,
                            minWidth = 108.dp,
                            highlightColor = StudioColors.AccentBlue,
                            onClick = { onConfirmSelection(selectedUris.toList()) }
                        )
                    }
                }
            }
        }
    }
}
