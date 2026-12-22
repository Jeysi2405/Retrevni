package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.adamglin.phosphoricons.regular.Checks
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.RecycleBinRetention
import com.retrevni.app.storage.TrashedPhoto
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
 * Full-screen in-app Albums & 30-day Recycle Bin overlay with:
 * - "Albums" title header and Select All in Recycle Bin
 * - Frosted glass floating action bars in Albums (Edit, Share, Save, Delete) and Recycle Bin (Restore, Delete)
 *   that appear only once at least one photo is selected
 * - Slow shimmer skeleton photo loading (viewport-lazy)
 * - Slow dust-dissolve animation when deleting photos from Albums
 * - Slow materialize-back animation when photos return from Recycle Bin into Albums
 * - Confirmation prompts before deleting or restoring photos
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetrevniAlbumOverlay(
    albumTitle: String,
    albumPhotos: List<DevicePhoto>,
    trashedPhotos: List<TrashedPhoto>,
    isLoading: Boolean,
    albumBanner: String?,
    recentlyRestoredUris: Set<String>,
    recentlyRestoredNames: Set<String>,
    onRestoredAnimationDone: () -> Unit,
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
    val scope = rememberCoroutineScope()
    val albumEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    var showingBin by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<DevicePhoto?>(null) }
    var pendingConfirm by remember { mutableStateOf<AlbumConfirmAction?>(null) }

    val selectedAlbumIds = remember { mutableStateListOf<Long>() }
    val selectedBinIds = remember { mutableStateListOf<String>() }
    val dissolvingAlbumIds = remember { mutableStateListOf<Long>() }

    val isAlbumSelectionMode = selectedAlbumIds.isNotEmpty()
    val isBinSelectionMode = selectedBinIds.isNotEmpty()

    // Clear the restored-highlight state automatically after the materialize animation completes on Albums
    val hasMatchingRestoredInAlbums = remember(showingBin, albumPhotos, recentlyRestoredUris, recentlyRestoredNames) {
        !showingBin && (recentlyRestoredUris.isNotEmpty() || recentlyRestoredNames.isNotEmpty()) &&
            albumPhotos.any { it.uri.toString() in recentlyRestoredUris || it.displayName in recentlyRestoredNames }
    }
    LaunchedEffect(hasMatchingRestoredInAlbums) {
        if (hasMatchingRestoredInAlbums) {
            delay(1450L)
            onRestoredAnimationDone()
        }
    }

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
                    val selectedPhotos = albumPhotos.filter { it.mediaId in selectedAlbumIds }
                    val allAlbumSelected = albumPhotos.isNotEmpty() && selectedAlbumIds.size == albumPhotos.size

                    Column(modifier = Modifier.fillMaxSize()) {
                        // Clean Top Bar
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
                                        contentDescription = "Unselect",
                                        iconSize = 20.dp,
                                        onClick = { selectedAlbumIds.clear() }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedAlbumIds.size} Selected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    LabeledIconChip(
                                        icon = PhosphorIcons.Regular.Checks,
                                        label = if (allAlbumSelected) "Unselect" else "Select All",
                                        tint = StudioColors.TextPrimary,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (allAlbumSelected) {
                                                selectedAlbumIds.clear()
                                            } else {
                                                selectedAlbumIds.clear()
                                                selectedAlbumIds.addAll(albumPhotos.map { it.mediaId })
                                            }
                                        }
                                    )
                                } else {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.ArrowLeft,
                                        contentDescription = "Back",
                                        nudgeXOnPressPx = -6f,
                                        onClick = onDismiss
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))

                                    Text(
                                        text = "Albums",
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

                        if (!isAlbumSelectionMode && albumPhotos.isNotEmpty()) {
                            Text(
                                text = "${albumPhotos.size} ${if (albumPhotos.size == 1) "Photo" else "Photos"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioColors.TextSecondary,
                                modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                            )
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
                                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 104.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(albumPhotos, key = { it.mediaId }) { photo ->
                                            val isSelected = photo.mediaId in selectedAlbumIds
                                            val isDissolving = photo.mediaId in dissolvingAlbumIds
                                            val isRecentlyRestored = photo.uri.toString() in recentlyRestoredUris ||
                                                photo.displayName in recentlyRestoredNames

                                            AlbumGridPhotoTile(
                                                photo = photo,
                                                isSelected = isSelected,
                                                isSelectionMode = isAlbumSelectionMode,
                                                isDissolving = isDissolving,
                                                isRecentlyRestored = isRecentlyRestored,
                                                onClick = {
                                                    if (isDissolving) return@AlbumGridPhotoTile
                                                    if (isAlbumSelectionMode) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (isSelected) selectedAlbumIds.remove(photo.mediaId)
                                                        else selectedAlbumIds.add(photo.mediaId)
                                                    } else {
                                                        previewPhoto = photo
                                                    }
                                                },
                                                onLongClick = {
                                                    if (isDissolving) return@AlbumGridPhotoTile
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    if (!isSelected) selectedAlbumIds.add(photo.mediaId)
                                                },
                                                modifier = Modifier.animateItem(
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessLow
                                                    )
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Frosted Glass Floating Nav Bar for Albums: ONLY displayed when photo(s) are selected
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isAlbumSelectionMode && selectedPhotos.isNotEmpty(),
                                enter = slideInVertically(
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { it } + scaleIn(initialScale = 0.90f) + fadeIn(tween(200)),
                                exit = slideOutVertically(tween(200)) { it } + scaleOut(targetScale = 0.92f) + fadeOut(tween(160)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
                            ) {
                                FrostedFloatingNavBar(
                                    horizontalPadding = 4.dp,
                                    itemSpacing = 2.dp
                                ) {
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.PencilSimple,
                                        label = "Edit",
                                        enabled = true,
                                        tint = StudioColors.TextPrimary,
                                        minWidth = 72.dp,
                                        onClick = {
                                            selectedAlbumIds.clear()
                                            onEditPhotos(selectedPhotos)
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.ShareNetwork,
                                        label = "Share",
                                        enabled = true,
                                        tint = StudioColors.TextPrimary,
                                        minWidth = 72.dp,
                                        onClick = {
                                            selectedAlbumIds.clear()
                                            onSharePhotos(selectedPhotos)
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.DownloadSimple,
                                        label = "Save",
                                        enabled = true,
                                        tint = StudioColors.AccentBlueSoft,
                                        minWidth = 72.dp,
                                        highlightColor = StudioColors.AccentBlue,
                                        onClick = {
                                            selectedAlbumIds.clear()
                                            onSavePhotos(selectedPhotos)
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.Trash,
                                        label = "Delete",
                                        enabled = true,
                                        tint = StudioColors.Danger,
                                        minWidth = 72.dp,
                                        highlightColor = StudioColors.Danger,
                                        onClick = {
                                            pendingConfirm = AlbumConfirmAction.DeleteFromAlbum(
                                                photos = selectedPhotos,
                                                closePreviewOnConfirm = false
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // === 30-DAY RECYCLE BIN VIEW ===
                    val nowMs = remember(trashedPhotos) { System.currentTimeMillis() }
                    val allBinSelected = trashedPhotos.isNotEmpty() && selectedBinIds.size == trashedPhotos.size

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
                                        contentDescription = "Unselect",
                                        iconSize = 20.dp,
                                        onClick = { selectedBinIds.clear() }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedBinIds.size} Selected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    LabeledIconChip(
                                        icon = PhosphorIcons.Regular.Checks,
                                        label = if (allBinSelected) "Unselect" else "Select All",
                                        tint = StudioColors.TextPrimary,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (allBinSelected) {
                                                selectedBinIds.clear()
                                            } else {
                                                selectedBinIds.clear()
                                                selectedBinIds.addAll(trashedPhotos.map { it.id })
                                            }
                                        }
                                    )
                                } else {
                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.ArrowLeft,
                                        contentDescription = "Back",
                                        nudgeXOnPressPx = -6f,
                                        onClick = { showingBin = false }
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Recycle Bin",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (trashedPhotos.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            LabeledIconChip(
                                                icon = PhosphorIcons.Regular.Checks,
                                                label = "Select All",
                                                tint = StudioColors.TextPrimary,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedBinIds.clear()
                                                    selectedBinIds.addAll(trashedPhotos.map { it.id })
                                                }
                                            )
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
                        }

                        if (!isBinSelectionMode && trashedPhotos.isNotEmpty()) {
                            Text(
                                text = "${trashedPhotos.size} ${if (trashedPhotos.size == 1) "Photo" else "Photos"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioColors.TextSecondary,
                                modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                            )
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
                                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 104.dp),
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
                                            SkeletonPhotoThumbnail(
                                                data = item.file,
                                                contentDescription = item.displayName,
                                                thumbnailSizePx = 260,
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

                            // Frosted Glass Floating Nav Bar for Recycle Bin: ONLY displayed when photo(s) are selected
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isBinSelectionMode,
                                enter = slideInVertically(
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ) { it } + scaleIn(initialScale = 0.90f) + fadeIn(tween(200)),
                                exit = slideOutVertically(tween(200)) { it } + scaleOut(targetScale = 0.92f) + fadeOut(tween(160)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp)
                            ) {
                                FrostedFloatingNavBar(
                                    horizontalPadding = 4.dp,
                                    itemSpacing = 2.dp
                                ) {
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Regular.ArrowCounterClockwise,
                                        label = "Restore",
                                        enabled = true,
                                        tint = StudioColors.AccentBlueSoft,
                                        minWidth = 104.dp,
                                        highlightColor = StudioColors.AccentBlue,
                                        onClick = {
                                            pendingConfirm = AlbumConfirmAction.RestoreFromBin(selectedBinIds.toSet())
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.Trash,
                                        label = "Delete",
                                        enabled = true,
                                        tint = StudioColors.Danger,
                                        minWidth = 104.dp,
                                        highlightColor = StudioColors.Danger,
                                        onClick = {
                                            pendingConfirm = AlbumConfirmAction.DeletePermanently(selectedBinIds.toSet())
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full-screen pinch-zoomable photo preview with Frosted Floating Nav Bar (Edit, Share, Save, Delete)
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
                                        .crossfade(160)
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

                                photo.dateTakenLabel?.let { dateTaken ->
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(14.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.58f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = dateTaken,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                FrostedFloatingNavBar(
                                    horizontalPadding = 4.dp,
                                    itemSpacing = 2.dp
                                ) {
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.PencilSimple,
                                        label = "Edit",
                                        enabled = true,
                                        tint = StudioColors.TextPrimary,
                                        minWidth = 72.dp,
                                        onClick = {
                                            previewPhoto = null
                                            onEditPhotos(listOf(photo))
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.ShareNetwork,
                                        label = "Share",
                                        enabled = true,
                                        tint = StudioColors.TextPrimary,
                                        minWidth = 72.dp,
                                        onClick = { onSharePhotos(listOf(photo)) }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.DownloadSimple,
                                        label = "Save",
                                        enabled = true,
                                        tint = StudioColors.AccentBlueSoft,
                                        minWidth = 72.dp,
                                        highlightColor = StudioColors.AccentBlue,
                                        onClick = { onSavePhotos(listOf(photo)) }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.Trash,
                                        label = "Delete",
                                        enabled = true,
                                        tint = StudioColors.Danger,
                                        minWidth = 72.dp,
                                        highlightColor = StudioColors.Danger,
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
                                    // Play slow dust-dissolve animation on the tiles before moving to Recycle Bin
                                    val ids = action.photos.map { it.mediaId }
                                    dissolvingAlbumIds.addAll(ids)
                                    scope.launch {
                                        delay(980L)
                                        onDeletePhotosToBin(action.photos)
                                        delay(180L)
                                        dissolvingAlbumIds.removeAll(ids.toSet())
                                    }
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

private data class DustParticle(
    val startXFrac: Float,
    val startYFrac: Float,
    val driftX: Float,
    val driftY: Float,
    val radiusDp: Float,
    val delayFrac: Float,
    val bright: Boolean,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumGridPhotoTile(
    photo: DevicePhoto,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isDissolving: Boolean,
    isRecentlyRestored: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Dissolve-to-dust animation progress (0f = intact, 1f = completely dissolved)
    val dissolveProgress = remember(photo.mediaId) { Animatable(0f) }
    LaunchedEffect(isDissolving) {
        if (isDissolving) {
            dissolveProgress.snapTo(0f)
            dissolveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 960, easing = FastOutSlowInEasing)
            )
        } else {
            dissolveProgress.snapTo(0f)
        }
    }

    // Materialize-back animation when restored from Recycle Bin
    val restoreProgress = remember(photo.mediaId, isRecentlyRestored) {
        Animatable(if (isRecentlyRestored) 0f else 1f)
    }
    LaunchedEffect(isRecentlyRestored) {
        if (isRecentlyRestored) {
            restoreProgress.snapTo(0f)
            restoreProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1150, easing = FastOutSlowInEasing)
            )
        }
    }

    val dustParticles = remember(photo.mediaId) {
        val rng = Random(photo.mediaId.hashCode())
        List(38) {
            val angle = rng.nextFloat() * 6.283f
            val speed = 0.25f + rng.nextFloat() * 0.75f
            DustParticle(
                startXFrac = 0.08f + rng.nextFloat() * 0.84f,
                startYFrac = 0.08f + rng.nextFloat() * 0.84f,
                driftX = (cos(angle) * 0.28f + 0.14f) * speed,
                driftY = (-0.35f - rng.nextFloat() * 0.55f) * speed + sin(angle) * 0.08f,
                radiusDp = 1.2f + rng.nextFloat() * 2.4f,
                delayFrac = rng.nextFloat() * 0.35f,
                bright = rng.nextFloat() > 0.45f
            )
        }
    }

    val selectionScale by animateFloatAsState(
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

    val dp = dissolveProgress.value
    val rp = restoreProgress.value

    val photoAlpha = ((1f - dp * 1.15f).coerceIn(0f, 1f)) * rp.coerceIn(0f, 1f)
    val photoScale = selectionScale * (1f - dp * 0.14f) * (0.78f + 0.22f * rp)
    val restoreTranslateY = (1f - rp) * 28f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = photoAlpha
                    scaleX = photoScale
                    scaleY = photoScale
                    translationY = restoreTranslateY
                }
                .clip(RoundedCornerShape(8.dp))
                .background(StudioColors.Surface)
                .border(
                    width = if (isSelected) 2.dp else 0.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(8.dp)
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            SkeletonPhotoThumbnail(
                data = photo.uri,
                contentDescription = photo.displayName,
                thumbnailSizePx = 260,
                modifier = Modifier.fillMaxSize()
            )

            // Luminous blue materialize sweep while returning from Recycle Bin
            if (isRecentlyRestored && rp < 0.99f) {
                val glowAlpha = sin(rp * Math.PI).toFloat().coerceIn(0f, 1f)
                val accentBlue = StudioColors.AccentBlue
                val softBlue = StudioColors.AccentBlueSoft
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sweepY = size.height * (1.2f - rp * 1.4f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                softBlue.copy(alpha = 0.45f * glowAlpha),
                                Color.White.copy(alpha = 0.50f * glowAlpha),
                                accentBlue.copy(alpha = 0.28f * glowAlpha),
                                Color.Transparent
                            ),
                            startY = sweepY - size.height * 0.45f,
                            endY = sweepY + size.height * 0.45f
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 2.dp,
                            color = StudioColors.AccentBlueSoft.copy(alpha = glowAlpha * 0.9f),
                            shape = RoundedCornerShape(8.dp)
                        )
                )
            }

            if (isSelected && !isDissolving) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode && !isDissolving,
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

        // Dust particle cloud drifting upward and dissipating while deleting
        if (dp > 0.01f) {
            val primaryTint = StudioColors.TextPrimary
            val secondaryTint = StudioColors.TextSecondary
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (particle in dustParticles) {
                    val localT = ((dp - particle.delayFrac) / (1f - particle.delayFrac)).coerceIn(0f, 1f)
                    if (localT <= 0f || localT >= 1f) continue
                    val alpha = sin(localT * Math.PI).toFloat().coerceIn(0f, 1f) * (1f - localT * 0.35f)
                    val cx = size.width * (particle.startXFrac + particle.driftX * localT)
                    val cy = size.height * (particle.startYFrac + particle.driftY * localT)
                    val r = particle.radiusDp.dp.toPx() * (1f - localT * 0.55f)
                    drawCircle(
                        color = (if (particle.bright) primaryTint else secondaryTint).copy(alpha = alpha * 0.85f),
                        radius = r.coerceAtLeast(0.5f),
                        center = Offset(cx, cy)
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
