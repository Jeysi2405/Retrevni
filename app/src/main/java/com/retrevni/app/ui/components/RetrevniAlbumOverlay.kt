package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Check
import com.adamglin.phosphoricons.fill.DownloadSimple
import com.adamglin.phosphoricons.fill.PencilSimple
import com.adamglin.phosphoricons.fill.ShareNetwork
import com.adamglin.phosphoricons.fill.Trash
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.RecycleBinRetention
import com.retrevni.app.storage.TrashedPhoto
import com.retrevni.app.ui.theme.StudioColors

private sealed interface AlbumConfirmAction {
    data class DeleteFromAlbum(
        val photos: List<DevicePhoto>,
        val closePreviewOnConfirm: Boolean = false,
    ) : AlbumConfirmAction

    data class RestoreFromBin(val ids: Set<String>) : AlbumConfirmAction
    data class DeletePermanently(val ids: Set<String>) : AlbumConfirmAction
    data class EmptyBin(val count: Int) : AlbumConfirmAction
}

/**
 * Full-screen in-app Albums overlay with:
 * - "Albums" title header
 * - Directly visible Edit & Delete buttons, with Save & Share tucked into an outlined 3-dot menu
 * - Confirmation prompts before deleting or restoring photos
 * - Pinch-to-Zoom fullscreen photo preview
 * - Interactive spring animations on chips, buttons, tiles, and screen transitions
 * - Integrated 30-day Recycle Bin with Restore & Permanent Delete
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetrevniAlbumOverlay(
    albumTitle: String,
    albumPhotos: List<DevicePhoto>,
    trashedPhotos: List<TrashedPhoto>,
    isLoading: Boolean,
    albumBanner: String?,
    onSharePhotos: (List<DevicePhoto>) -> Unit,
    onEditPhotos: (List<DevicePhoto>) -> Unit,
    onSavePhotos: (List<DevicePhoto>) -> Unit,
    onDeletePhotosToBin: (List<DevicePhoto>) -> Unit,
    onRestoreFromBin: (Set<String>) -> Unit,
    onDeletePermanently: (Set<String>) -> Unit,
    onEmptyBin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val albumEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    var showingBin by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<DevicePhoto?>(null) }
    var pendingConfirm by remember { mutableStateOf<AlbumConfirmAction?>(null) }

    val selectedAlbumIds = remember { mutableStateListOf<Long>() }
    val selectedBinIds = remember { mutableStateListOf<String>() }

    val isAlbumSelectionMode = selectedAlbumIds.isNotEmpty()
    val isBinSelectionMode = selectedBinIds.isNotEmpty()

    BackHandler {
        when {
            pendingConfirm != null -> pendingConfirm = null
            previewPhoto != null -> previewPhoto = null
            showingBin && isBinSelectionMode -> selectedBinIds.clear()
            showingBin -> showingBin = false
            isAlbumSelectionMode -> selectedAlbumIds.clear()
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
    ) {
        LightThemeDotBackground()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AnimatedContent(
                targetState = showingBin,
                transitionSpec = {
                    val toBin = targetState
                    (slideInHorizontally(tween(280, easing = albumEase)) { if (toBin) it / 6 else -it / 6 } +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = albumEase)) +
                        fadeIn(tween(220)))
                        .togetherWith(
                            slideOutHorizontally(tween(220, easing = albumEase)) { if (toBin) -it / 6 else it / 6 } +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(200)) +
                                fadeOut(tween(180))
                        )
                },
                label = "album_bin_transition",
                modifier = Modifier.fillMaxSize()
            ) { inBin ->
                if (!inBin) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar with animated selection mode transition
                        AnimatedContent(
                            targetState = isAlbumSelectionMode,
                            transitionSpec = {
                                (fadeIn(tween(190)) + scaleIn(initialScale = 0.96f, animationSpec = tween(210, easing = albumEase)))
                                    .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140)))
                            },
                            label = "album_topbar_mode"
                        ) { selectionActive ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionActive) {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.X,
                                        contentDescription = "Cancel",
                                        iconSize = 20.dp,
                                        onClick = { selectedAlbumIds.clear() }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedAlbumIds.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    val selectedPhotos = albumPhotos.filter { it.mediaId in selectedAlbumIds }
                                    var moreMenuExpanded by remember { mutableStateOf(false) }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LabeledIconChip(
                                            icon = PhosphorIcons.Fill.PencilSimple,
                                            label = "Edit",
                                            tint = StudioColors.AccentBlueSoft,
                                            onClick = {
                                                selectedAlbumIds.clear()
                                                onEditPhotos(selectedPhotos)
                                            }
                                        )
                                        LabeledIconChip(
                                            icon = PhosphorIcons.Fill.Trash,
                                            label = "Delete",
                                            tint = StudioColors.Danger,
                                            onClick = {
                                                pendingConfirm = AlbumConfirmAction.DeleteFromAlbum(
                                                    photos = selectedPhotos,
                                                    closePreviewOnConfirm = false
                                                )
                                            }
                                        )
                                        Box {
                                            OutlinedThreeDotButton(
                                                expanded = moreMenuExpanded,
                                                onClick = { moreMenuExpanded = true }
                                            )
                                            AlbumMoreActionsDropdown(
                                                expanded = moreMenuExpanded,
                                                onDismiss = { moreMenuExpanded = false },
                                                onSave = {
                                                    moreMenuExpanded = false
                                                    selectedAlbumIds.clear()
                                                    onSavePhotos(selectedPhotos)
                                                },
                                                onShare = {
                                                    moreMenuExpanded = false
                                                    selectedAlbumIds.clear()
                                                    onSharePhotos(selectedPhotos)
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.ArrowLeft,
                                        contentDescription = "Back",
                                        nudgeXOnPressPx = -6f,
                                        onClick = onDismiss
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))

                                    Text(
                                        text = if (albumPhotos.isEmpty()) "Albums" else "Albums (${albumPhotos.size})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    // Interactive Recycle Bin pill with pulsing blue dot when non-empty
                                    val binInteraction = remember { MutableInteractionSource() }
                                    val infiniteTransition = rememberInfiniteTransition(label = "bin_dot_pulse")
                                    val dotScale by infiniteTransition.animateFloat(
                                        initialValue = 0.85f,
                                        targetValue = 1.25f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1100),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "bin_dot_scale"
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .springPressScale(binInteraction, pressedScale = 0.90f)
                                            .clip(CircleShape)
                                            .background(StudioColors.Surface)
                                            .border(1.dp, StudioColors.Border, CircleShape)
                                            .clickable(
                                                interactionSource = binInteraction,
                                                indication = null,
                                                onClick = { showingBin = true }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = if (trashedPhotos.isNotEmpty()) PhosphorIcons.Fill.Trash else PhosphorIcons.Regular.Trash,
                                                contentDescription = "Recycle Bin",
                                                tint = if (trashedPhotos.isNotEmpty()) StudioColors.TextPrimary else StudioColors.TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            if (trashedPhotos.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .graphicsLayer {
                                                            scaleX = dotScale
                                                            scaleY = dotScale
                                                        }
                                                        .clip(CircleShape)
                                                        .background(StudioColors.AccentBlue)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Bin",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StudioColors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (albumBanner != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clip(CircleShape)
                                    .background(StudioColors.SurfaceElevated)
                                    .border(1.dp, StudioColors.Border, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = albumBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.AccentBlueSoft
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when {
                                isLoading && albumPhotos.isEmpty() -> {
                                    CircularProgressIndicator(
                                        color = StudioColors.TextPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                albumPhotos.isEmpty() -> {
                                    Text(
                                        text = "No Photos",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = StudioColors.TextSecondary,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                else -> {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(albumPhotos, key = { it.mediaId }) { photo ->
                                            val isSelected = photo.mediaId in selectedAlbumIds
                                            val tileScale by animateFloatAsState(
                                                targetValue = if (isSelected) 0.93f else 1f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                ),
                                                label = "album_tile_scale"
                                            )
                                            val borderColor by animateColorAsState(
                                                targetValue = if (isSelected) StudioColors.AccentBlue else Color.Transparent,
                                                animationSpec = tween(180),
                                                label = "album_tile_border"
                                            )

                                            Box(
                                                modifier = Modifier
                                                    .animateItem()
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .graphicsLayer {
                                                        scaleX = tileScale
                                                        scaleY = tileScale
                                                    }
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(StudioColors.Surface)
                                                    .border(
                                                        width = if (isSelected) 2.dp else 0.dp,
                                                        color = borderColor,
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (isAlbumSelectionMode) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                if (isSelected) selectedAlbumIds.remove(photo.mediaId)
                                                                else selectedAlbumIds.add(photo.mediaId)
                                                            } else {
                                                                previewPhoto = photo
                                                            }
                                                        },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            if (!isSelected) selectedAlbumIds.add(photo.mediaId)
                                                        }
                                                    )
                                            ) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(photo.uri)
                                                        .size(280)
                                                        .crossfade(80)
                                                        .build(),
                                                    contentDescription = photo.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )

                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(Color.Black.copy(alpha = 0.28f))
                                                    )
                                                }

                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = isAlbumSelectionMode,
                                                    enter = fadeIn(tween(140)) + scaleIn(
                                                        initialScale = 0.5f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    ),
                                                    exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.5f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(21.dp)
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
                                                            Icon(
                                                                imageVector = PhosphorIcons.Fill.Check,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // === 30-DAY RECYCLE BIN VIEW ===
                    val nowMs = remember(trashedPhotos) { System.currentTimeMillis() }

                    Column(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = isBinSelectionMode,
                            transitionSpec = {
                                (fadeIn(tween(190)) + scaleIn(initialScale = 0.96f, animationSpec = tween(210, easing = albumEase)))
                                    .togetherWith(fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140)))
                            },
                            label = "bin_topbar_mode"
                        ) { selectionActive ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionActive) {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.X,
                                        contentDescription = "Cancel",
                                        iconSize = 20.dp,
                                        onClick = { selectedBinIds.clear() }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedBinIds.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LabeledIconChip(
                                            icon = PhosphorIcons.Regular.ArrowCounterClockwise,
                                            label = "Restore",
                                            tint = StudioColors.AccentBlueSoft,
                                            onClick = {
                                                pendingConfirm = AlbumConfirmAction.RestoreFromBin(selectedBinIds.toSet())
                                            }
                                        )
                                        LabeledIconChip(
                                            icon = PhosphorIcons.Fill.Trash,
                                            label = "Delete",
                                            tint = StudioColors.Danger,
                                            onClick = {
                                                pendingConfirm = AlbumConfirmAction.DeletePermanently(selectedBinIds.toSet())
                                            }
                                        )
                                    }
                                } else {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.ArrowLeft,
                                        contentDescription = "Back",
                                        nudgeXOnPressPx = -6f,
                                        onClick = { showingBin = false }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (trashedPhotos.isEmpty()) "Recycle Bin" else "Recycle Bin (${trashedPhotos.size})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (trashedPhotos.isNotEmpty()) {
                                        LabeledIconChip(
                                            icon = PhosphorIcons.Fill.Trash,
                                            label = "Empty",
                                            tint = StudioColors.Danger,
                                            onClick = {
                                                pendingConfirm = AlbumConfirmAction.EmptyBin(trashedPhotos.size)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (trashedPhotos.isEmpty()) {
                                Text(
                                    text = "Recycle Bin Empty",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = StudioColors.TextSecondary,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(trashedPhotos, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedBinIds
                                        val daysLeft = RecycleBinRetention.daysRemaining(item.deletedAtMillis, nowMs)
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (isSelected) 0.93f else 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            ),
                                            label = "bin_tile_scale"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .animateItem()
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = tileScale
                                                    scaleY = tileScale
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(StudioColors.Surface)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.border(
                                                            width = 2.dp,
                                                            color = StudioColors.AccentBlue,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .combinedClickable(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (isSelected) selectedBinIds.remove(item.id)
                                                        else selectedBinIds.add(item.id)
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        if (!isSelected) selectedBinIds.add(item.id)
                                                    }
                                                )
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(item.file)
                                                    .size(280)
                                                    .crossfade(80)
                                                    .build(),
                                                contentDescription = item.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.30f))
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.68f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${daysLeft}d",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = isBinSelectionMode,
                                                enter = fadeIn(tween(140)) + scaleIn(
                                                    initialScale = 0.5f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                ),
                                                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.5f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(21.dp)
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
                                                        Icon(
                                                            imageVector = PhosphorIcons.Fill.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-screen pinch-zoomable photo preview: Edit & Delete visible + Save & Share in outlined 3-dot menu
            AnimatedVisibility(
                visible = previewPhoto != null,
                enter = fadeIn(tween(200)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160))
            ) {
                previewPhoto?.let { photo ->
                    var zoom by remember(photo.uri) { mutableFloatStateOf(1f) }
                    var pan by remember(photo.uri) { mutableStateOf(Offset.Zero) }
                    var previewMoreExpanded by remember(photo.uri) { mutableStateOf(false) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioColors.Background)
                    ) {
                        LightThemeDotBackground()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InteractiveIconButton(
                                    icon = PhosphorIcons.Regular.ArrowLeft,
                                    contentDescription = "Back",
                                    nudgeXOnPressPx = -6f,
                                    onClick = { previewPhoto = null }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = photo.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (photo.width > 0 && photo.height > 0) {
                                        Text(
                                            text = "${photo.width} × ${photo.height}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioColors.TextSecondary
                                        )
                                    }
                                }
                                Box {
                                    OutlinedThreeDotButton(
                                        expanded = previewMoreExpanded,
                                        onClick = { previewMoreExpanded = true }
                                    )
                                    AlbumMoreActionsDropdown(
                                        expanded = previewMoreExpanded,
                                        onDismiss = { previewMoreExpanded = false },
                                        onSave = {
                                            previewMoreExpanded = false
                                            onSavePhotos(listOf(photo))
                                        },
                                        onShare = {
                                            previewMoreExpanded = false
                                            onSharePhotos(listOf(photo))
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .pointerInput(photo.uri) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            do {
                                                val event = awaitPointerEvent()
                                                val pointerCount = event.changes.count { it.pressed }
                                                if (pointerCount >= 2 || zoom > 1.01f) {
                                                    val zoomChange = event.calculateZoom()
                                                    val panChange = event.calculatePan()
                                                    val nextZoom = (zoom * zoomChange).coerceIn(1f, 5f)
                                                    val maxX = (size.width * (nextZoom - 1f)) / 2f
                                                    val maxY = (size.height * (nextZoom - 1f)) / 2f
                                                    zoom = nextZoom
                                                    pan = if (nextZoom <= 1.01f) Offset.Zero else Offset(
                                                        (pan.x + panChange.x).coerceIn(-maxX, maxX),
                                                        (pan.y + panChange.y).coerceIn(-maxY, maxY)
                                                    )
                                                    event.changes.forEach { it.consume() }
                                                }
                                            } while (event.changes.any { it.pressed })
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(photo.uri)
                                        .crossfade(100)
                                        .build(),
                                    contentDescription = photo.displayName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoom
                                            scaleY = zoom
                                            translationX = pan.x
                                            translationY = pan.y
                                        }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Bottom primary actions: Edit & Delete visible (Save & Share in outlined 3-dot menu)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LabeledIconChip(
                                    icon = PhosphorIcons.Fill.PencilSimple,
                                    label = "Edit",
                                    tint = StudioColors.AccentBlueSoft,
                                    onClick = {
                                        previewPhoto = null
                                        onEditPhotos(listOf(photo))
                                    }
                                )
                                LabeledIconChip(
                                    icon = PhosphorIcons.Fill.Trash,
                                    label = "Delete",
                                    tint = StudioColors.Danger,
                                    onClick = {
                                        pendingConfirm = AlbumConfirmAction.DeleteFromAlbum(
                                            photos = listOf(photo),
                                            closePreviewOnConfirm = true
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Rounded confirmation modal for Delete / Restore / Empty actions
            AnimatedVisibility(
                visible = pendingConfirm != null,
                enter = fadeIn(tween(160)) + scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120))
            ) {
                pendingConfirm?.let { action ->
                    val (title, message, confirmLabel, isDestructive) = when (action) {
                        is AlbumConfirmAction.DeleteFromAlbum -> {
                            val count = action.photos.size
                            Quadruple(
                                first = if (count == 1) "Delete Photo?" else "Delete $count Photos?",
                                second = "Move to Recycle Bin. Photos are removed after 30 days.",
                                third = "Delete",
                                fourth = true
                            )
                        }
                        is AlbumConfirmAction.RestoreFromBin -> {
                            val count = action.ids.size
                            Quadruple(
                                first = if (count == 1) "Restore Photo?" else "Restore $count Photos?",
                                second = "Restore back to your album.",
                                third = "Restore",
                                fourth = false
                            )
                        }
                        is AlbumConfirmAction.DeletePermanently -> {
                            val count = action.ids.size
                            Quadruple(
                                first = if (count == 1) "Delete Permanently?" else "Delete $count Permanently?",
                                second = "This action cannot be undone.",
                                third = "Delete",
                                fourth = true
                            )
                        }
                        is AlbumConfirmAction.EmptyBin -> {
                            Quadruple(
                                first = "Empty Recycle Bin?",
                                second = "Permanently delete ${action.count} ${if (action.count == 1) "photo" else "photos"}. This cannot be undone.",
                                third = "Empty",
                                fourth = true
                            )
                        }
                    }

                    AlbumConfirmModal(
                        title = title,
                        message = message,
                        confirmLabel = confirmLabel,
                        isDestructive = isDestructive,
                        onCancel = { pendingConfirm = null },
                        onConfirm = {
                            when (action) {
                                is AlbumConfirmAction.DeleteFromAlbum -> {
                                    selectedAlbumIds.clear()
                                    if (action.closePreviewOnConfirm) {
                                        previewPhoto = null
                                    }
                                    onDeletePhotosToBin(action.photos)
                                }
                                is AlbumConfirmAction.RestoreFromBin -> {
                                    selectedBinIds.clear()
                                    onRestoreFromBin(action.ids)
                                }
                                is AlbumConfirmAction.DeletePermanently -> {
                                    selectedBinIds.clear()
                                    onDeletePermanently(action.ids)
                                }
                                is AlbumConfirmAction.EmptyBin -> {
                                    selectedBinIds.clear()
                                    onEmptyBin()
                                }
                            }
                            pendingConfirm = null
                        }
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@Composable
private fun AlbumMoreActionsDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = StudioColors.SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, StudioColors.Border)
    ) {
        DropdownMenuItem(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            text = {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioColors.TextPrimary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = PhosphorIcons.Fill.DownloadSimple,
                    contentDescription = null,
                    tint = StudioColors.AccentBlueSoft,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onSave
        )
        DropdownMenuItem(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            text = {
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioColors.TextPrimary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = PhosphorIcons.Fill.ShareNetwork,
                    contentDescription = null,
                    tint = StudioColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onShare
        )
    }
}

@Composable
private fun AlbumConfirmModal(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val backdropInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val cancelInteraction = remember { MutableInteractionSource() }
    val confirmInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = backdropInteraction,
                indication = null,
                onClick = onCancel
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(StudioColors.SurfaceElevated)
                .border(1.dp, StudioColors.Border, RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = StudioColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    interactionSource = cancelInteraction,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StudioColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioColors.Surface,
                        contentColor = StudioColors.TextPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .springPressScale(cancelInteraction, pressedScale = 0.92f)
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onConfirm,
                    interactionSource = confirmInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDestructive) StudioColors.Danger else StudioColors.AccentBlue,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .springPressScale(confirmInteraction, pressedScale = 0.92f)
                ) {
                    Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LabeledIconChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_icon_pop"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .springPressScale(interactionSource, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}
