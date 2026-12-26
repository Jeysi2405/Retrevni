package com.retrevni.app.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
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
import com.adamglin.phosphoricons.fill.Star
import com.adamglin.phosphoricons.fill.Trash
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.ArrowsDownUp
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Checks
import com.adamglin.phosphoricons.regular.Images
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.adamglin.phosphoricons.regular.Star
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.AlbumFavoritesHelper
import com.retrevni.app.storage.AlbumQueryHelper
import com.retrevni.app.storage.AlbumSortMode
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.PhotoDateGrouping
import com.retrevni.app.storage.PhotoGridEntry
import com.retrevni.app.storage.RecycleBinRetention
import com.retrevni.app.storage.TrashedPhoto
import com.retrevni.app.ui.theme.StudioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val FavoriteGold = Color(0xFFF59E0B)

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
 * - "Albums" header with Favorites filter toggle & count below the back arrow
 * - Drag-to-select across both Albums and Recycle Bin grids
 * - Swipeable HorizontalPager full-screen preview with Star favorite toggle & tappable Photo Info
 * - Solid floating action bars in Albums (Edit, Share, Save, Delete) and Recycle Bin (Restore, Delete)
 * - Slow shimmer skeleton photo loading, dust-dissolve delete, and materialize-back restore animations
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetrevniAlbumOverlay(
    albumTitle: String,
    albumPhotos: List<DevicePhoto>,
    trashedPhotos: List<TrashedPhoto>,
    favoritePhotoKeys: Set<String>,
    isLoading: Boolean,
    albumBanner: String?,
    recentlyRestoredUris: Set<String>,
    recentlyRestoredNames: Set<String>,
    onRestoredAnimationDone: () -> Unit,
    onToggleFavoritePhotos: (List<DevicePhoto>) -> Unit,
    onOpenPhotoInfo: (Uri) -> Unit,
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
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val albumEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    var showingBin by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(AlbumSortMode.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var previewStartIndex by remember { mutableStateOf<Int?>(null) }
    var pendingConfirm by remember { mutableStateOf<AlbumConfirmAction?>(null) }

    // Shared-element photo zoom state (tile <-> full-screen preview)
    var overlayRootOrigin by remember { mutableStateOf(Offset.Zero) }
    val albumTileBounds = remember { mutableStateMapOf<Long, Rect>() }
    var pagerBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var heroOpening by remember { mutableStateOf(false) }
    var heroClosing by remember { mutableStateOf(false) }
    var heroPhotoId by remember { mutableStateOf<Long?>(null) }
    var heroPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var heroPhotoW by remember { mutableIntStateOf(0) }
    var heroPhotoH by remember { mutableIntStateOf(0) }
    var heroFromRect by remember { mutableStateOf<Rect?>(null) }
    var heroToRect by remember { mutableStateOf<Rect?>(null) }
    val heroAnim = remember { Animatable(1f) }

    var activePreviewPhotoRef by remember { mutableStateOf<DevicePhoto?>(null) }
    var activePreviewDismissYRef by remember { mutableFloatStateOf(0f) }
    var activePreviewScaleRef by remember { mutableFloatStateOf(1f) }

    fun openPreviewWithHero(photo: DevicePhoto, photoIndex: Int) {
        val origin = albumTileBounds[photo.mediaId]
        previewStartIndex = photoIndex
        if (origin != null) {
            heroPhotoId = photo.mediaId
            heroPhotoUri = photo.uri
            heroPhotoW = photo.width
            heroPhotoH = photo.height
            heroFromRect = origin
            heroToRect = null
            heroClosing = false
            heroOpening = true
        } else {
            heroOpening = false
            heroClosing = false
            heroPhotoId = null
        }
    }

    fun dismissPreviewWithHero(
        photo: DevicePhoto?,
        currentDismissY: Float = 0f,
        currentScale: Float = 1f,
    ) {
        if (heroClosing) return
        val stage = pagerBoundsInRoot
        val destTile = photo?.let { albumTileBounds[it.mediaId] }
        if (photo != null && stage != null && destTile != null) {
            val baseRect = fitRectForAspect(stage, photo.width, photo.height)
            val cx = stage.center.x
            val cy = stage.center.y + currentDismissY
            val fromW = baseRect.width * currentScale
            val fromH = baseRect.height * currentScale
            val currentVisualRect = Rect(
                left = cx - fromW / 2f,
                top = cy - fromH / 2f,
                right = cx + fromW / 2f,
                bottom = cy + fromH / 2f
            )
            heroOpening = false
            heroClosing = true
            heroPhotoId = photo.mediaId
            heroPhotoUri = photo.uri
            heroPhotoW = photo.width
            heroPhotoH = photo.height
            heroFromRect = currentVisualRect
            heroToRect = destTile
            scope.launch {
                heroAnim.snapTo(0f)
                heroAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 270, easing = StudioMotion.ScreenEase)
                )
                previewStartIndex = null
                heroClosing = false
                heroPhotoId = null
                heroFromRect = null
                heroToRect = null
            }
        } else {
            previewStartIndex = null
            heroOpening = false
            heroClosing = false
            heroPhotoId = null
        }
    }

    LaunchedEffect(previewStartIndex, heroOpening) {
        if (heroOpening && previewStartIndex != null && heroFromRect != null) {
            var stage = pagerBoundsInRoot
            var waits = 0
            while (stage == null && waits < 6) {
                withFrameNanos { }
                stage = pagerBoundsInRoot
                waits++
            }
            if (stage != null) {
                heroToRect = fitRectForAspect(stage, heroPhotoW, heroPhotoH)
                heroAnim.snapTo(0f)
                heroAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = StudioMotion.ScreenEase)
                )
            }
            heroOpening = false
            heroPhotoId = null
        }
    }

    var albumColumnCount by remember { mutableIntStateOf(3) }
    var albumColumnToken by remember { mutableIntStateOf(0) }
    var showAlbumColumnBadge by remember { mutableStateOf(false) }
    var albumPinchFeedback by remember { mutableFloatStateOf(1f) }

    var binColumnCount by remember { mutableIntStateOf(3) }
    var binColumnToken by remember { mutableIntStateOf(0) }
    var showBinColumnBadge by remember { mutableStateOf(false) }
    var binPinchFeedback by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(albumColumnToken) {
        if (albumColumnToken > 0) {
            showAlbumColumnBadge = true
            delay(950L)
            showAlbumColumnBadge = false
        }
    }
    LaunchedEffect(binColumnToken) {
        if (binColumnToken > 0) {
            showBinColumnBadge = true
            delay(950L)
            showBinColumnBadge = false
        }
    }

    val selectedAlbumIds = remember { mutableStateListOf<Long>() }
    val selectedBinIds = remember { mutableStateListOf<String>() }
    val dissolvingAlbumIds = remember { mutableStateListOf<Long>() }

    val albumGridState = rememberLazyGridState()
    val binGridState = rememberLazyGridState()

    val displayedAlbumPhotos = remember(albumPhotos, favoritePhotoKeys, favoritesOnly, searchQuery, sortMode) {
        AlbumQueryHelper.filterAndSort(
            photos = albumPhotos,
            query = searchQuery,
            sortMode = sortMode,
            favoritesOnly = favoritesOnly,
            favoriteKeys = favoritePhotoKeys
        )
    }

    LaunchedEffect(sortMode, favoritesOnly) {
        albumGridState.scrollToItem(0)
    }

    val isAlbumSelectionMode = selectedAlbumIds.isNotEmpty()
    val isBinSelectionMode = selectedBinIds.isNotEmpty()

    // Close preview safely if displayed list becomes empty
    LaunchedEffect(displayedAlbumPhotos.size) {
        if (previewStartIndex != null && displayedAlbumPhotos.isEmpty()) {
            previewStartIndex = null
        }
    }

    // Clear restored-highlight state automatically after materialize animation completes on Albums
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
            previewStartIndex != null -> dismissPreviewWithHero(
                photo = activePreviewPhotoRef,
                currentDismissY = activePreviewDismissYRef,
                currentScale = activePreviewScaleRef
            )
            showingBin && isBinSelectionMode -> selectedBinIds.clear()
            showingBin -> showingBin = false
            isAlbumSelectionMode -> selectedAlbumIds.clear()
            searchExpanded -> {
                searchExpanded = false
                searchQuery = ""
            }
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .onGloballyPositioned { coords ->
                    overlayRootOrigin = coords.positionInRoot()
                }
        ) {
            AnimatedContent(
                targetState = showingBin,
                transitionSpec = {
                    val toBin = targetState
                    (slideInHorizontally(tween(260, easing = StudioMotion.ScreenEase)) { if (toBin) it / 5 else -it / 5 } +
                        fadeIn(tween(220, easing = StudioMotion.ScreenEase)))
                        .togetherWith(
                            slideOutHorizontally(tween(200, easing = StudioMotion.ExitEase)) { if (toBin) -it / 5 else it / 5 } +
                                fadeOut(tween(160))
                        )
                },
                label = "album_bin_transition",
                modifier = Modifier.fillMaxSize()
            ) { inBin ->
                if (!inBin) {
                    val selectedPhotos = displayedAlbumPhotos.filter { it.mediaId in selectedAlbumIds }
                    val allAlbumSelected = displayedAlbumPhotos.isNotEmpty() && selectedAlbumIds.size == displayedAlbumPhotos.size
                    val allSelectedFav = selectedPhotos.isNotEmpty() &&
                        selectedPhotos.all { AlbumFavoritesHelper.isFavorite(favoritePhotoKeys, it.displayName) }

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
                                    AnimatedRollingCounter(
                                        count = selectedAlbumIds.size,
                                        suffix = " Selected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        InteractiveIconButton(
                                            icon = if (allSelectedFav) PhosphorIcons.Fill.Star else PhosphorIcons.Regular.Star,
                                            contentDescription = if (allSelectedFav) "Unstar" else "Favorite",
                                            tint = if (allSelectedFav) FavoriteGold else StudioColors.TextPrimary,
                                            iconSize = 18.dp,
                                            buttonSize = 38.dp,
                                            outlined = true,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleFavoritePhotos(selectedPhotos)
                                            }
                                        )
                                        InteractiveIconButton(
                                            icon = PhosphorIcons.Regular.Checks,
                                            contentDescription = if (allAlbumSelected) "Unselect All" else "Select All",
                                            tint = if (allAlbumSelected) StudioColors.AccentBlueSoft else StudioColors.TextPrimary,
                                            iconSize = 18.dp,
                                            buttonSize = 38.dp,
                                            outlined = true,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (allAlbumSelected) {
                                                    selectedAlbumIds.clear()
                                                } else {
                                                    selectedAlbumIds.clear()
                                                    selectedAlbumIds.addAll(displayedAlbumPhotos.map { it.mediaId })
                                                }
                                            }
                                        )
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
                                        text = "Albums",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        InteractiveIconButton(
                                            icon = PhosphorIcons.Regular.MagnifyingGlass,
                                            contentDescription = "Search",
                                            tint = if (searchExpanded || searchQuery.isNotBlank()) {
                                                StudioColors.AccentBlueSoft
                                            } else {
                                                StudioColors.TextSecondary
                                            },
                                            iconSize = 20.dp,
                                            buttonSize = 38.dp,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (searchExpanded) {
                                                    searchExpanded = false
                                                    searchQuery = ""
                                                } else {
                                                    searchExpanded = true
                                                }
                                            }
                                        )

                                        Box {
                                            InteractiveIconButton(
                                                icon = PhosphorIcons.Regular.ArrowsDownUp,
                                                contentDescription = "Sort",
                                                tint = if (sortMode != AlbumSortMode.NEWEST || sortMenuExpanded) {
                                                    StudioColors.AccentBlueSoft
                                                } else {
                                                    StudioColors.TextSecondary
                                                },
                                                iconSize = 20.dp,
                                                buttonSize = 38.dp,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    sortMenuExpanded = true
                                                }
                                            )

                                            DropdownMenu(
                                                expanded = sortMenuExpanded,
                                                onDismissRequest = { sortMenuExpanded = false },
                                                offset = DpOffset(x = 0.dp, y = 8.dp),
                                                containerColor = StudioColors.SurfaceElevated,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(1.dp, StudioColors.Border)
                                            ) {
                                                AlbumSortMode.entries.forEach { mode ->
                                                    val isCurrent = mode == sortMode
                                                    DropdownMenuItem(
                                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                        text = {
                                                            Text(
                                                                text = mode.label,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                                                color = if (isCurrent) StudioColors.AccentBlueSoft else StudioColors.TextPrimary
                                                            )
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
                                                            sortMode = mode
                                                            sortMenuExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(2.dp))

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
                        }

                        // Expandable clean flat Search bar
                        AnimatedVisibility(
                            visible = searchExpanded && !isAlbumSelectionMode,
                            enter = expandVertically(tween(220, easing = StudioMotion.ScreenEase)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(170, easing = StudioMotion.ExitEase)) + fadeOut(tween(130))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .clip(CircleShape)
                                    .background(StudioColors.Surface)
                                    .border(1.dp, StudioColors.Border, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = PhosphorIcons.Regular.MagnifyingGlass,
                                    contentDescription = null,
                                    tint = StudioColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search by name or date",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StudioColors.TextSecondary.copy(alpha = 0.7f)
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        cursorBrush = SolidColor(StudioColors.AccentBlue),
                                        textStyle = TextStyle(
                                            color = StudioColors.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Normal,
                                            fontFamily = MaterialTheme.typography.bodyMedium.fontFamily
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = PhosphorIcons.Regular.X,
                                        contentDescription = "Clear",
                                        tint = StudioColors.TextSecondary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable { searchQuery = "" }
                                    )
                                }
                            }
                        }

                        // Sub-row below back arrow: rolling photo count + active sort on left, sliding All / Favorites segmented pill on right
                        if (!isAlbumSelectionMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 14.dp, top = 2.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (displayedAlbumPhotos.isNotEmpty()) {
                                    val photoWord = if (displayedAlbumPhotos.size == 1) " Photo" else " Photos"
                                    val sortSuffix = if (sortMode != AlbumSortMode.NEWEST) " · ${sortMode.label}" else ""
                                    AnimatedRollingCounter(
                                        count = displayedAlbumPhotos.size,
                                        suffix = "$photoWord$sortSuffix",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioColors.TextSecondary
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                SlidingAlbumFilterBar(
                                    favoritesOnly = favoritesOnly,
                                    onSelectFavorites = { nextFav ->
                                        if (nextFav != favoritesOnly) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            favoritesOnly = nextFav
                                        }
                                    }
                                )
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

                        val animatedAlbumGridScale by animateFloatAsState(
                            targetValue = albumPinchFeedback,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "album_grid_pinch_scale"
                        )
                        val albumThumbSizePx = when (albumColumnCount) {
                            2 -> 380
                            3 -> 260
                            4 -> 200
                            else -> 160
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pinchGridColumns(
                                    columnCount = albumColumnCount,
                                    minColumns = 2,
                                    maxColumns = 5,
                                    enabled = displayedAlbumPhotos.isNotEmpty() && dissolvingAlbumIds.isEmpty(),
                                    onLiveScaleChange = { albumPinchFeedback = it },
                                    onColumnCountChange = { next ->
                                        albumColumnCount = next
                                        albumColumnToken += 1
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                        ) {
                            when {
                                isLoading && albumPhotos.isEmpty() -> {
                                    CircularProgressIndicator(
                                        color = StudioColors.TextPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                displayedAlbumPhotos.isEmpty() -> {
                                    EmptyStateBadge(
                                        icon = when {
                                            searchQuery.isNotBlank() -> PhosphorIcons.Regular.MagnifyingGlass
                                            favoritesOnly -> PhosphorIcons.Regular.Star
                                            else -> PhosphorIcons.Regular.Images
                                        },
                                        label = when {
                                            searchQuery.isNotBlank() -> "No Matches"
                                            favoritesOnly -> "No Favorites"
                                            else -> "No Photos"
                                        },
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                                else -> {
                                    val groupedAlbumEntries = remember(displayedAlbumPhotos, sortMode) {
                                        if (sortMode == AlbumSortMode.LARGEST) {
                                            PhotoDateGrouping.flatPhotos(displayedAlbumPhotos)
                                        } else {
                                            PhotoDateGrouping.groupPhotos(displayedAlbumPhotos)
                                        }
                                    }
                                    val flatAlbumKeys = remember(groupedAlbumEntries) {
                                        groupedAlbumEntries.map { entry ->
                                            when (entry) {
                                                is PhotoGridEntry.Header -> null
                                                is PhotoGridEntry.Item -> entry.photo.mediaId
                                            }
                                        }
                                    }
                                    LazyVerticalGrid(
                                        state = albumGridState,
                                        columns = GridCells.Fixed(albumColumnCount),
                                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 104.dp),
                                        horizontalArrangement = Arrangement.spacedBy(if (albumColumnCount >= 5) 3.dp else 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(if (albumColumnCount >= 5) 3.dp else 4.dp),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = animatedAlbumGridScale
                                                scaleY = animatedAlbumGridScale
                                            }
                                            .dragToSelectGrid(
                                                gridState = albumGridState,
                                                keys = flatAlbumKeys,
                                                currentSelection = selectedAlbumIds.toSet(),
                                                enabled = flatAlbumKeys.isNotEmpty() && dissolvingAlbumIds.isEmpty(),
                                                onSelectionChanged = { next ->
                                                    selectedAlbumIds.clear()
                                                    selectedAlbumIds.addAll(next)
                                                }
                                            )
                                    ) {
                                        items(
                                            items = groupedAlbumEntries,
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
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = StudioColors.TextPrimary,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)
                                                    )
                                                }
                                                is PhotoGridEntry.Item -> {
                                                    val photo = entry.photo
                                                    val isSelected = photo.mediaId in selectedAlbumIds
                                                    val isDissolving = photo.mediaId in dissolvingAlbumIds
                                                    val isFavorite = AlbumFavoritesHelper.isFavorite(favoritePhotoKeys, photo.displayName)
                                                    val isRecentlyRestored = photo.uri.toString() in recentlyRestoredUris ||
                                                        photo.displayName in recentlyRestoredNames

                                                    val isHiddenForHero = (heroOpening || heroClosing) && heroPhotoId == photo.mediaId

                                                    AlbumGridPhotoTile(
                                                        photo = photo,
                                                        isSelected = isSelected,
                                                        isSelectionMode = isAlbumSelectionMode,
                                                        isFavorite = isFavorite,
                                                        isDissolving = isDissolving,
                                                        isRecentlyRestored = isRecentlyRestored,
                                                        thumbnailSizePx = albumThumbSizePx,
                                                        compactTile = albumColumnCount >= 5,
                                                        onClick = {
                                                            if (isDissolving) return@AlbumGridPhotoTile
                                                            if (isAlbumSelectionMode) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                if (isSelected) selectedAlbumIds.remove(photo.mediaId)
                                                                else selectedAlbumIds.add(photo.mediaId)
                                                            } else {
                                                                openPreviewWithHero(photo, entry.photoIndex)
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .animateItem(
                                                                placementSpec = spring(
                                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                                    stiffness = Spring.StiffnessLow
                                                                )
                                                            )
                                                            .onGloballyPositioned { coords ->
                                                                albumTileBounds[photo.mediaId] = coords.boundsInRoot()
                                                            }
                                                            .graphicsLayer {
                                                                alpha = if (isHiddenForHero) 0f else 1f
                                                            }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    GridFastScroller(
                                        gridState = albumGridState,
                                        totalItemCount = groupedAlbumEntries.size,
                                        sectionLabelForIndex = { idx ->
                                            when (val entry = groupedAlbumEntries.getOrNull(idx)) {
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
                                visible = showAlbumColumnBadge,
                                enter = fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.88f,
                                    animationSpec = tween(200, easing = StudioMotion.ScreenEase)
                                ),
                                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(StudioColors.SurfaceElevated.copy(alpha = 0.94f))
                                        .border(1.dp, StudioColors.Border, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "$albumColumnCount Columns",
                                        color = StudioColors.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Solid Floating Nav Bar for Albums: ONLY displayed when photo(s) are selected
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isAlbumSelectionMode && selectedPhotos.isNotEmpty(),
                                enter = slideInVertically(tween(240, easing = StudioMotion.ScreenEase)) { it } +
                                    fadeIn(tween(200, easing = StudioMotion.ScreenEase)),
                                exit = slideOutVertically(tween(180, easing = StudioMotion.ExitEase)) { it } +
                                    fadeOut(tween(150)),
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
                                    AnimatedRollingCounter(
                                        count = selectedBinIds.size,
                                        suffix = " Selected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    InteractiveIconButton(
                                        icon = PhosphorIcons.Regular.Checks,
                                        contentDescription = if (allBinSelected) "Unselect All" else "Select All",
                                        tint = if (allBinSelected) StudioColors.AccentBlueSoft else StudioColors.TextPrimary,
                                        iconSize = 18.dp,
                                        buttonSize = 38.dp,
                                        outlined = true,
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
                            AnimatedRollingCounter(
                                count = trashedPhotos.size,
                                suffix = if (trashedPhotos.size == 1) " Photo" else " Photos",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioColors.TextSecondary,
                                modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                            )
                        }

                        val animatedBinGridScale by animateFloatAsState(
                            targetValue = binPinchFeedback,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "bin_grid_pinch_scale"
                        )
                        val binThumbSizePx = when (binColumnCount) {
                            2 -> 380
                            3 -> 260
                            4 -> 200
                            else -> 160
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pinchGridColumns(
                                    columnCount = binColumnCount,
                                    minColumns = 2,
                                    maxColumns = 5,
                                    enabled = trashedPhotos.isNotEmpty(),
                                    onLiveScaleChange = { binPinchFeedback = it },
                                    onColumnCountChange = { next ->
                                        binColumnCount = next
                                        binColumnToken += 1
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                        ) {
                            if (trashedPhotos.isEmpty()) {
                                EmptyStateBadge(
                                    icon = PhosphorIcons.Regular.Trash,
                                    label = "Recycle Bin Empty",
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                val binKeys = remember(trashedPhotos) { trashedPhotos.map { it.id } }
                                LazyVerticalGrid(
                                    state = binGridState,
                                    columns = GridCells.Fixed(binColumnCount),
                                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 104.dp),
                                    horizontalArrangement = Arrangement.spacedBy(if (binColumnCount >= 5) 3.dp else 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (binColumnCount >= 5) 3.dp else 4.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = animatedBinGridScale
                                            scaleY = animatedBinGridScale
                                        }
                                        .dragToSelectGrid(
                                            gridState = binGridState,
                                            keys = binKeys,
                                            currentSelection = selectedBinIds.toSet(),
                                            enabled = binKeys.isNotEmpty(),
                                            onSelectionChanged = { next ->
                                                selectedBinIds.clear()
                                                selectedBinIds.addAll(next)
                                            }
                                        )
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
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (isSelected) selectedBinIds.remove(item.id)
                                                    else selectedBinIds.add(item.id)
                                                }
                                        ) {
                                            SkeletonPhotoThumbnail(
                                                data = item.file,
                                                contentDescription = item.displayName,
                                                thumbnailSizePx = binThumbSizePx,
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

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showBinColumnBadge,
                                enter = fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.88f,
                                    animationSpec = tween(200, easing = StudioMotion.ScreenEase)
                                ),
                                exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(StudioColors.SurfaceElevated.copy(alpha = 0.94f))
                                        .border(1.dp, StudioColors.Border, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "$binColumnCount Columns",
                                        color = StudioColors.TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Solid Floating Nav Bar for Recycle Bin: ONLY displayed when photo(s) are selected
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isBinSelectionMode,
                                enter = slideInVertically(tween(240, easing = StudioMotion.ScreenEase)) { it } +
                                    fadeIn(tween(200, easing = StudioMotion.ScreenEase)),
                                exit = slideOutVertically(tween(180, easing = StudioMotion.ExitEase)) { it } +
                                    fadeOut(tween(150)),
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

            // Full-screen swipeable HorizontalPager preview with Shared-Element Zoom, Elastic Pinch-to-Zoom, Star favorite, & Photo Info
            val previewVisible = previewStartIndex != null && displayedAlbumPhotos.isNotEmpty()
            if (previewVisible) {
                val startIdx = (previewStartIndex ?: 0).coerceIn(0, (displayedAlbumPhotos.size - 1).coerceAtLeast(0))
                val pagerState = rememberPagerState(
                    initialPage = startIdx,
                    pageCount = { displayedAlbumPhotos.size }
                )
                var activePageZoomed by remember { mutableStateOf(false) }

                LaunchedEffect(pagerState.currentPage) {
                    activePageZoomed = false
                }

                val activePhoto = displayedAlbumPhotos.getOrNull(pagerState.currentPage)
                if (activePhoto != null) {
                    var dismissDragY by remember { mutableFloatStateOf(0f) }
                    val smoothDismissY by animateFloatAsState(
                        targetValue = dismissDragY,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "preview_dismiss_y"
                    )
                    val dismissProgress = (smoothDismissY / 360f).coerceIn(0f, 1f)
                    val dragBgAlpha = (1f - dismissProgress * 0.65f).coerceIn(0.35f, 1f)
                    val previewDragScale = (1f - dismissProgress * 0.14f).coerceIn(0.86f, 1f)

                    activePreviewPhotoRef = activePhoto
                    activePreviewDismissYRef = smoothDismissY
                    activePreviewScaleRef = previewDragScale

                    val heroActive = heroOpening || heroClosing
                    val heroT = heroAnim.value
                    val previewBgAlpha = when {
                        heroOpening -> heroT.coerceIn(0f, 1f)
                        heroClosing -> ((1f - heroT) * dragBgAlpha).coerceIn(0f, 1f)
                        else -> dragBgAlpha
                    }
                    val chromeAlpha = when {
                        heroOpening -> ((heroT - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        heroClosing -> (1f - heroT * 1.8f).coerceIn(0f, 1f)
                        else -> (1f - dismissProgress * 1.6f).coerceIn(0f, 1f)
                    }

                    val isFav = AlbumFavoritesHelper.isFavorite(favoritePhotoKeys, activePhoto.displayName)
                    val starInteraction = remember { MutableInteractionSource() }
                    val starPressed by starInteraction.collectIsPressedAsState()
                    val starScale by animateFloatAsState(
                        targetValue = when {
                            starPressed -> 0.80f
                            isFav -> 1.12f
                            else -> 1f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "preview_star_scale"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioColors.Background.copy(alpha = previewBgAlpha))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = chromeAlpha },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InteractiveIconButton(
                                    icon = PhosphorIcons.Regular.ArrowLeft,
                                    contentDescription = "Back",
                                    nudgeXOnPressPx = -6f,
                                    onClick = {
                                        dismissPreviewWithHero(
                                            photo = activePhoto,
                                            currentDismissY = smoothDismissY,
                                            currentScale = previewDragScale
                                        )
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenPhotoInfo(activePhoto.uri) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = activePhoto.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StudioColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subLine = buildString {
                                        if (activePhoto.width > 0 && activePhoto.height > 0) {
                                            append("${activePhoto.width} × ${activePhoto.height}")
                                            append(" · ")
                                        }
                                        append("${pagerState.currentPage + 1} / ${displayedAlbumPhotos.size}")
                                    }
                                    Text(
                                        text = subLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioColors.TextSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .graphicsLayer {
                                            scaleX = starScale
                                            scaleY = starScale
                                        }
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = starInteraction,
                                            indication = null,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleFavoritePhotos(listOf(activePhoto))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isFav) PhosphorIcons.Fill.Star else PhosphorIcons.Regular.Star,
                                        contentDescription = if (isFav) "Remove Favorite" else "Favorite",
                                        tint = if (isFav) FavoriteGold else StudioColors.TextSecondary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !heroActive && !activePageZoomed && dismissDragY <= 4f,
                                pageSpacing = 12.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        pagerBoundsInRoot = coords.boundsInRoot()
                                    }
                                    .graphicsLayer {
                                        alpha = if (heroActive) 0f else 1f
                                        translationY = smoothDismissY
                                        scaleX = previewDragScale
                                        scaleY = previewDragScale
                                    }
                            ) { page ->
                                val pagePhoto = displayedAlbumPhotos[page]
                                val zoomAnim = remember(pagePhoto.uri) { Animatable(1f) }
                                val panXAnim = remember(pagePhoto.uri) { Animatable(0f) }
                                val panYAnim = remember(pagePhoto.uri) { Animatable(0f) }
                                var activeGesture by remember(pagePhoto.uri) { mutableStateOf(false) }
                                var liveZoom by remember(pagePhoto.uri) { mutableFloatStateOf(1f) }
                                var livePan by remember(pagePhoto.uri) { mutableStateOf(Offset.Zero) }

                                val renderZoom = if (activeGesture) liveZoom else zoomAnim.value
                                val renderPanX = if (activeGesture) livePan.x else panXAnim.value
                                val renderPanY = if (activeGesture) livePan.y else panYAnim.value

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .pointerInput(pagePhoto.uri) {
                                            awaitEachGesture {
                                                val firstDown = awaitFirstDown(
                                                    requireUnconsumed = false,
                                                    pass = PointerEventPass.Initial
                                                )
                                                var multiTouch = false
                                                var panningZoomed = false
                                                val startZoom = zoomAnim.value
                                                var rawPinchZoom = startZoom
                                                val downPos = firstDown.position
                                                val slop = viewConfiguration.touchSlop

                                                do {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val pressed = event.changes.filter { it.pressed }

                                                    if (pressed.size >= 2) {
                                                        dismissDragY = 0f
                                                        if (!activeGesture) {
                                                            liveZoom = zoomAnim.value
                                                            rawPinchZoom = zoomAnim.value
                                                            livePan = Offset(panXAnim.value, panYAnim.value)
                                                            activeGesture = true
                                                        }
                                                        multiTouch = true
                                                        val zoomDelta = event.calculateZoom()
                                                        val panDelta = event.calculatePan()
                                                        val centroid = event.calculateCentroid(useCurrent = true)
                                                        if (zoomDelta.isFinite() && zoomDelta > 0f) {
                                                            val oldZ = liveZoom
                                                            rawPinchZoom = (rawPinchZoom * zoomDelta).coerceIn(0.45f, 7.5f)
                                                            val nextZ = MotionMath.applyElasticZoom(rawPinchZoom, 1f, 5f)
                                                            val panZ = nextZ.coerceIn(1f, 5f)
                                                            val maxX = (size.width * (panZ - 1f)) / 2f
                                                            val maxY = (size.height * (panZ - 1f)) / 2f
                                                            val center = Offset(size.width / 2f, size.height / 2f)
                                                            val cRel = if (centroid != Offset.Unspecified) centroid - center else Offset.Zero
                                                            val scaleFactor = if (oldZ > 0f) nextZ / oldZ else 1f
                                                            val rawPan = livePan + panDelta + (cRel - livePan) * (1f - scaleFactor)
                                                            liveZoom = nextZ
                                                            activePageZoomed = nextZ > 1.02f
                                                            livePan = if (nextZ <= 1.01f) {
                                                                Offset.Zero
                                                            } else {
                                                                Offset(
                                                                    x = rawPan.x.coerceIn(-maxX, maxX),
                                                                    y = rawPan.y.coerceIn(-maxY, maxY)
                                                                )
                                                            }
                                                        }
                                                        event.changes.forEach { it.consume() }
                                                    } else if (pressed.size == 1) {
                                                        if (multiTouch) {
                                                            event.changes.forEach { it.consume() }
                                                        } else if (startZoom > 1.02f || (activeGesture && liveZoom > 1.02f)) {
                                                            val single = pressed.first()
                                                            val moved = (single.position - downPos).getDistance()
                                                            val panDelta = event.calculatePan()
                                                            if (!panningZoomed && moved > slop * 0.45f) {
                                                                panningZoomed = true
                                                                if (!activeGesture) {
                                                                    liveZoom = zoomAnim.value
                                                                    rawPinchZoom = zoomAnim.value
                                                                    livePan = Offset(panXAnim.value, panYAnim.value)
                                                                    activeGesture = true
                                                                }
                                                            }
                                                            if (panningZoomed) {
                                                                val z = liveZoom.coerceIn(1f, 5f)
                                                                val maxX = (size.width * (z - 1f)) / 2f
                                                                val maxY = (size.height * (z - 1f)) / 2f
                                                                livePan = Offset(
                                                                    x = (livePan.x + panDelta.x).coerceIn(-maxX, maxX),
                                                                    y = (livePan.y + panDelta.y).coerceIn(-maxY, maxY)
                                                                )
                                                                event.changes.forEach { it.consume() }
                                                            }
                                                        }
                                                    } else if (multiTouch || panningZoomed) {
                                                        event.changes.forEach { it.consume() }
                                                    }
                                                } while (event.changes.any { it.pressed })

                                                if (activeGesture) {
                                                    val finalZoom = liveZoom
                                                    val finalPan = livePan
                                                    scope.launch {
                                                        zoomAnim.snapTo(finalZoom)
                                                        panXAnim.snapTo(finalPan.x)
                                                        panYAnim.snapTo(finalPan.y)
                                                        activeGesture = false
                                                        val elasticSpec = spring<Float>(
                                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                        if (finalZoom < 1.04f) {
                                                            activePageZoomed = false
                                                            launch { zoomAnim.animateTo(1f, elasticSpec) }
                                                            launch { panXAnim.animateTo(0f, elasticSpec) }
                                                            launch { panYAnim.animateTo(0f, elasticSpec) }
                                                        } else if (finalZoom > 5f) {
                                                            activePageZoomed = true
                                                            val maxX = (size.width * 4f) / 2f
                                                            val maxY = (size.height * 4f) / 2f
                                                            launch { zoomAnim.animateTo(5f, elasticSpec) }
                                                            launch { panXAnim.animateTo(finalPan.x.coerceIn(-maxX, maxX), elasticSpec) }
                                                            launch { panYAnim.animateTo(finalPan.y.coerceIn(-maxY, maxY), elasticSpec) }
                                                        } else {
                                                            activePageZoomed = true
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .pointerInput(pagePhoto.uri) {
                                            detectTapGestures(
                                                onDoubleTap = { tapOffset ->
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val currentZ = if (activeGesture) liveZoom else zoomAnim.value
                                                    val spec = spring<Float>(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                    if (currentZ > 1.15f) {
                                                        activePageZoomed = false
                                                        scope.launch {
                                                            activeGesture = false
                                                            launch { zoomAnim.animateTo(1f, spec) }
                                                            launch { panXAnim.animateTo(0f, spec) }
                                                            launch { panYAnim.animateTo(0f, spec) }
                                                        }
                                                    } else {
                                                        val targetZ = 2.5f
                                                        val center = Offset(size.width / 2f, size.height / 2f)
                                                        val maxX = (size.width * (targetZ - 1f)) / 2f
                                                        val maxY = (size.height * (targetZ - 1f)) / 2f
                                                        val rel = tapOffset - center
                                                        val targetX = (rel.x * (1f - targetZ)).coerceIn(-maxX, maxX)
                                                        val targetY = (rel.y * (1f - targetZ)).coerceIn(-maxY, maxY)
                                                        activePageZoomed = true
                                                        scope.launch {
                                                            activeGesture = false
                                                            launch { zoomAnim.animateTo(targetZ, spec) }
                                                            launch { panXAnim.animateTo(targetX, spec) }
                                                            launch { panYAnim.animateTo(targetY, spec) }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        .pointerInput(pagePhoto.uri) {
                                            detectVerticalDragGestures(
                                                onVerticalDrag = { change, dragAmount ->
                                                    val currentZ = if (activeGesture) liveZoom else zoomAnim.value
                                                    if (!heroActive && currentZ <= 1.02f) {
                                                        val nextY = (dismissDragY + dragAmount).coerceAtLeast(0f)
                                                        if (nextY > 0f) {
                                                            change.consume()
                                                            dismissDragY = nextY
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (dismissDragY > 155f) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val startY = smoothDismissY
                                                        val startScale = previewDragScale
                                                        dismissDragY = 0f
                                                        dismissPreviewWithHero(
                                                            photo = activePhoto,
                                                            currentDismissY = startY,
                                                            currentScale = startScale
                                                        )
                                                    } else {
                                                        dismissDragY = 0f
                                                    }
                                                },
                                                onDragCancel = {
                                                    dismissDragY = 0f
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(pagePhoto.uri)
                                            .crossfade(160)
                                            .build(),
                                        contentDescription = pagePhoto.displayName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = renderZoom
                                                scaleY = renderZoom
                                                translationX = renderPanX
                                                translationY = renderPanY
                                            }
                                    )

                                    pagePhoto.dateTakenLabel?.let { dateTaken ->
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(14.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.58f))
                                                .clickable { onOpenPhotoInfo(pagePhoto.uri) }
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
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .graphicsLayer { alpha = chromeAlpha },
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
                                            previewStartIndex = null
                                            onEditPhotos(listOf(activePhoto))
                                        }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.ShareNetwork,
                                        label = "Share",
                                        enabled = true,
                                        tint = StudioColors.TextPrimary,
                                        minWidth = 72.dp,
                                        onClick = { onSharePhotos(listOf(activePhoto)) }
                                    )
                                    FrostedNavActionItem(
                                        icon = PhosphorIcons.Fill.DownloadSimple,
                                        label = "Save",
                                        enabled = true,
                                        tint = StudioColors.AccentBlueSoft,
                                        minWidth = 72.dp,
                                        highlightColor = StudioColors.AccentBlue,
                                        onClick = { onSavePhotos(listOf(activePhoto)) }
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
                                                photos = listOf(activePhoto),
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

            // Flying Shared-Element Hero Layer (grid tile <-> full-screen preview)
            if ((heroOpening || heroClosing) && heroFromRect != null && heroToRect != null && heroPhotoUri != null) {
                val fromR = heroFromRect!!
                val toR = heroToRect!!
                val t = heroAnim.value.coerceIn(0f, 1f)
                val left = fromR.left + (toR.left - fromR.left) * t - overlayRootOrigin.x
                val top = fromR.top + (toR.top - fromR.top) * t - overlayRootOrigin.y
                val widthPx = (fromR.width + (toR.width - fromR.width) * t).coerceAtLeast(1f)
                val heightPx = (fromR.height + (toR.height - fromR.height) * t).coerceAtLeast(1f)
                val cornerDp = if (heroOpening) {
                    (8f + (18f - 8f) * t).dp
                } else {
                    (18f + (8f - 18f) * t).dp
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                        .width(with(density) { widthPx.toDp() })
                        .height(with(density) { heightPx.toDp() })
                        .clip(RoundedCornerShape(cornerDp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(heroPhotoUri)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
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
                                        previewStartIndex = null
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

private fun fitRectForAspect(stage: Rect, photoWidth: Int, photoHeight: Int): Rect {
    if (photoWidth <= 0 || photoHeight <= 0 || stage.width <= 0f || stage.height <= 0f) {
        return stage
    }
    val photoRatio = photoWidth.toFloat() / photoHeight.toFloat()
    val stageRatio = stage.width / stage.height
    val fittedW: Float
    val fittedH: Float
    if (photoRatio >= stageRatio) {
        fittedW = stage.width
        fittedH = stage.width / photoRatio
    } else {
        fittedH = stage.height
        fittedW = stage.height * photoRatio
    }
    val left = stage.center.x - fittedW / 2f
    val top = stage.center.y - fittedH / 2f
    return Rect(left, top, left + fittedW, top + fittedH)
}

@Composable
private fun SlidingAlbumFilterBar(
    favoritesOnly: Boolean,
    onSelectFavorites: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    var allWidthPx by remember { mutableIntStateOf(0) }
    var favWidthPx by remember { mutableIntStateOf(0) }
    var pillHeightPx by remember { mutableIntStateOf(0) }
    val gapPx = with(density) { 2.dp.roundToPx() }

    val targetOffsetX = if (favoritesOnly) (allWidthPx + gapPx).toFloat() else 0f
    val targetWidth = if (favoritesOnly) favWidthPx.toFloat() else allWidthPx.toFloat()

    val animOffsetX by animateFloatAsState(
        targetValue = targetOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sliding_filter_offset"
    )
    val animWidth by animateFloatAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sliding_filter_width"
    )

    val allFg by animateColorAsState(
        targetValue = if (!favoritesOnly) Color.White else StudioColors.TextSecondary,
        animationSpec = tween(200),
        label = "sliding_all_fg"
    )
    val favFg by animateColorAsState(
        targetValue = if (favoritesOnly) Color.White else StudioColors.TextSecondary,
        animationSpec = tween(200),
        label = "sliding_fav_fg"
    )

    val allInteraction = remember { MutableInteractionSource() }
    val favInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, CircleShape)
            .padding(3.dp)
    ) {
        if (animWidth > 0f && pillHeightPx > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(animOffsetX.roundToInt(), 0) }
                    .width(with(density) { animWidth.toDp() })
                    .height(with(density) { pillHeightPx.toDp() })
                    .clip(CircleShape)
                    .background(StudioColors.AccentBlue)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .onSizeChanged { sz ->
                        allWidthPx = sz.width
                        if (sz.height > pillHeightPx) pillHeightPx = sz.height
                    }
                    .springPressScale(allInteraction, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = allInteraction,
                        indication = null,
                        onClick = { onSelectFavorites(false) }
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "All",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = allFg
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .onSizeChanged { sz ->
                        favWidthPx = sz.width
                        if (sz.height > pillHeightPx) pillHeightPx = sz.height
                    }
                    .springPressScale(favInteraction, pressedScale = 0.94f)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = favInteraction,
                        indication = null,
                        onClick = { onSelectFavorites(true) }
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = if (favoritesOnly) PhosphorIcons.Fill.Star else PhosphorIcons.Regular.Star,
                    contentDescription = null,
                    tint = if (favoritesOnly) FavoriteGold else StudioColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = favFg
                )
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

@Composable
private fun AlbumGridPhotoTile(
    photo: DevicePhoto,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    isFavorite: Boolean,
    isDissolving: Boolean,
    isRecentlyRestored: Boolean,
    thumbnailSizePx: Int = 260,
    compactTile: Boolean = false,
    onClick: () -> Unit,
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
                .clickable(onClick = onClick)
        ) {
            SkeletonPhotoThumbnail(
                data = photo.uri,
                contentDescription = photo.displayName,
                thumbnailSizePx = thumbnailSizePx,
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

            // Starred indicator icon in bottom-right corner (clean icon, no background fill)
            if (isFavorite && !isDissolving) {
                Icon(
                    imageVector = PhosphorIcons.Fill.Star,
                    contentDescription = "Favorite",
                    tint = FavoriteGold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(if (compactTile) 4.dp else 7.dp)
                        .size(if (compactTile) 12.dp else 15.dp)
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
                    .padding(if (compactTile) 4.dp else 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compactTile) 18.dp else 21.dp)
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
