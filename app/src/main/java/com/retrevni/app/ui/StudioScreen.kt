package com.retrevni.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Check
import com.adamglin.phosphoricons.fill.FlipHorizontal
import com.adamglin.phosphoricons.fill.Images
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.ArrowsOutSimple
import com.adamglin.phosphoricons.regular.DotsThreeVertical
import com.adamglin.phosphoricons.regular.GearSix
import com.adamglin.phosphoricons.regular.Images
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.ui.components.AnimatedSaveButton
import com.retrevni.app.ui.components.FlipCardPhoto
import com.retrevni.app.ui.components.InAppPhotoPickerDialog
import com.retrevni.app.ui.components.LightningProgressBar
import com.retrevni.app.ui.components.RetrevniAlbumOverlay
import com.retrevni.app.ui.components.SaveConfettiOverlay
import com.retrevni.app.ui.components.SettingsUpdateDialog
import com.retrevni.app.ui.theme.StudioColors
import java.io.File

private val SnappyEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private enum class RootStage {
    HOME,
    SINGLE,
    BATCH,
}

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    currentVersionName: String,
    hasFullPhotoAccess: Boolean,
    hasAnyPhotoAccess: Boolean,
    onPickPhotos: () -> Unit,
    onRequestPhotoAccess: () -> Unit,
    onConfirmPickedPhotos: (List<Uri>) -> Unit,
    onClosePhotoPicker: () -> Unit,
    onOpenAlbum: () -> Unit,
    onCloseAlbum: () -> Unit,
    onEditAlbumPhotos: (List<DevicePhoto>) -> Unit,
    onSaveAlbumPhotos: (List<DevicePhoto>) -> Unit,
    onDeleteAlbumPhotosToBin: (List<DevicePhoto>) -> Unit,
    onRestoreFromBin: (Set<String>) -> Unit,
    onDeletePermanentlyFromBin: (Set<String>) -> Unit,
    onEmptyBin: () -> Unit,
    onToggleInvert: (Long) -> Unit,
    onTogglePhotoSelection: (Long) -> Unit,
    onInvertAllRemaining: () -> Unit,
    onUndoSelectedInverted: () -> Unit,
    onSaveSingle: (Long) -> Unit,
    onSaveSelected: () -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onClearAll: () -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallApk: (File) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    val rootStage = when {
        uiState.photos.isEmpty() -> RootStage.HOME
        uiState.photos.size == 1 -> RootStage.SINGLE
        else -> RootStage.BATCH
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioColors.Background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Smooth micro animation when switching between Home, Single Studio, and Batch Studio
            AnimatedContent(
                targetState = rootStage,
                transitionSpec = {
                    val enteringStudio = targetState != RootStage.HOME && initialState == RootStage.HOME
                    val yOffset = if (enteringStudio) 28 else -28
                    (fadeIn(tween(220, easing = SnappyEase)) +
                        scaleIn(initialScale = 0.98f, animationSpec = tween(220, easing = SnappyEase)) +
                        slideInVertically(tween(220, easing = SnappyEase)) { yOffset })
                        .togetherWith(
                            fadeOut(tween(160)) +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(160))
                        )
                },
                label = "root_stage_transition",
                modifier = Modifier.fillMaxSize()
            ) { stage ->
                when (stage) {
                    RootStage.HOME -> {
                        EmptyStudioHome(
                            onPickPhotos = onPickPhotos,
                            onOpenAlbum = onOpenAlbum,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    RootStage.SINGLE -> {
                        val photo = uiState.photos.firstOrNull()
                        if (photo != null) {
                            SinglePhotoStudio(
                                photo = photo,
                                bannerMessage = uiState.bannerMessage,
                                isBannerError = uiState.isBannerError,
                                onBack = onClearAll,
                                onPickMore = onPickPhotos,
                                onOpenAlbum = onOpenAlbum,
                                onOpenSettings = onOpenSettings,
                                onToggleInvert = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleInvert(photo.id)
                                },
                                onSave = { onSaveSingle(photo.id) },
                                onDismissBanner = onDismissBanner
                            )
                        }
                    }
                    RootStage.BATCH -> {
                        BatchPhotoStudio(
                            uiState = uiState,
                            onBack = onClearAll,
                            onPickMore = onPickPhotos,
                            onOpenAlbum = onOpenAlbum,
                            onOpenSettings = onOpenSettings,
                            onTileClick = { photo ->
                                if (uiState.invertedCount > 1 && photo.isInverted) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePhotoSelection(photo.id)
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleInvert(photo.id)
                                }
                            },
                            onUndoSingle = { id ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleInvert(id)
                            },
                            onInvertAll = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onInvertAllRemaining()
                            },
                            onUndoSelected = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUndoSelectedInverted()
                            },
                            onSaveSelected = onSaveSelected,
                            onRemovePhoto = onRemovePhoto,
                            onInspectPhoto = onInspectPhoto,
                            onDismissBanner = onDismissBanner
                        )
                    }
                }
            }

            // Fullscreen inspect overlay for batch items with micro animation
            val inspected = uiState.inspectedPhotoId?.let { id ->
                uiState.photos.firstOrNull { it.id == id }
            }
            AnimatedVisibility(
                visible = inspected != null,
                enter = fadeIn(tween(190)) + scaleIn(initialScale = 0.96f, animationSpec = tween(210, easing = SnappyEase)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160))
            ) {
                if (inspected != null) {
                    InspectPhotoOverlay(
                        photo = inspected,
                        onDismiss = { onInspectPhoto(null) },
                        onToggleInvert = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleInvert(inspected.id)
                        },
                        onSave = { onSaveSingle(inspected.id) }
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.isPhotoPickerOpen,
                enter = slideInVertically(tween(220, easing = SnappyEase)) { it / 8 } + fadeIn(tween(190)),
                exit = slideOutVertically(tween(180, easing = SnappyEase)) { it / 8 } + fadeOut(tween(150))
            ) {
                InAppPhotoPickerDialog(
                    devicePhotos = uiState.devicePhotos,
                    isLoading = uiState.isLoadingDevicePhotos,
                    hasFullAccess = hasFullPhotoAccess,
                    hasAnyAccess = hasAnyPhotoAccess,
                    onRequestAccess = onRequestPhotoAccess,
                    onConfirmSelection = onConfirmPickedPhotos,
                    onDismiss = onClosePhotoPicker
                )
            }

            AnimatedVisibility(
                visible = uiState.isAlbumOpen,
                enter = slideInVertically(tween(220, easing = SnappyEase)) { it / 8 } + fadeIn(tween(190)),
                exit = slideOutVertically(tween(180, easing = SnappyEase)) { it / 8 } + fadeOut(tween(150))
            ) {
                RetrevniAlbumOverlay(
                    albumPhotos = uiState.albumPhotos,
                    trashedPhotos = uiState.trashedPhotos,
                    isLoading = uiState.isLoadingAlbum,
                    albumBanner = uiState.albumBanner,
                    onEditPhotos = onEditAlbumPhotos,
                    onSavePhotos = onSaveAlbumPhotos,
                    onDeletePhotosToBin = onDeleteAlbumPhotosToBin,
                    onRestoreFromBin = onRestoreFromBin,
                    onDeletePermanently = onDeletePermanentlyFromBin,
                    onEmptyBin = onEmptyBin,
                    onDismiss = onCloseAlbum
                )
            }

            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = slideInVertically(tween(220, easing = SnappyEase)) { it / 8 } + fadeIn(tween(190)),
                exit = slideOutVertically(tween(180, easing = SnappyEase)) { it / 8 } + fadeOut(tween(150))
            ) {
                SettingsUpdateDialog(
                    currentVersion = currentVersionName,
                    updateState = uiState.updateState,
                    onCheckUpdates = onCheckUpdates,
                    onDownloadAndInstall = onDownloadUpdate,
                    onInstallDownloaded = onInstallApk,
                    onDismiss = onCloseSettings
                )
            }

            // Slow, graceful confetti celebration after clicking Save
            SaveConfettiOverlay(triggerToken = uiState.confettiToken)
        }
    }
}

@Composable
private fun EmptyStudioHome(
    onPickPhotos: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal top bar: App name top-left, Settings top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Retrevni",
                style = MaterialTheme.typography.titleLarge,
                color = StudioColors.TextPrimary,
                fontSize = 20.sp
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = PhosphorIcons.Regular.GearSix,
                    contentDescription = "Settings",
                    tint = StudioColors.TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Centered matching full-pill buttons: Select Photos + Album directly below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Button(
                onClick = onPickPhotos,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentWhite,
                    contentColor = StudioColors.Background
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(
                    imageVector = PhosphorIcons.Fill.Images,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Select Photos",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 16.sp
                )
            }

            Button(
                onClick = onOpenAlbum,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentWhite,
                    contentColor = StudioColors.Background
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(
                    imageVector = PhosphorIcons.Regular.Images,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Album",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun SinglePhotoStudio(
    photo: PhotoItem,
    bannerMessage: String?,
    isBannerError: Boolean,
    onBack: () -> Unit,
    onPickMore: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleInvert: () -> Unit,
    onSave: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    BackHandler(enabled = !photo.isSaving, onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, enabled = !photo.isSaving) {
                Icon(
                    imageVector = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            StudioOverflowMenu(
                enabled = !photo.isSaving,
                onPickMore = onPickMore,
                onOpenAlbum = onOpenAlbum,
                onOpenSettings = onOpenSettings
            )
        }

        FittedPhotoStage(
            photo = photo,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )

        // Only errors show here; save notifications are removed
        if (isBannerError && bannerMessage != null) {
            StatusBanner(
                message = bannerMessage,
                isError = true,
                onDismiss = onDismissBanner
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            AnimatedContent(
                targetState = photo.isInverted,
                transitionSpec = {
                    (fadeIn(tween(170, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(190, easing = SnappyEase)))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                },
                label = "single_dock_action"
            ) { inverted ->
                if (!inverted) {
                    Button(
                        onClick = onToggleInvert,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentWhite,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.FlipHorizontal,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Invert",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    AnimatedSaveButton(
                        label = "Save",
                        enabled = true,
                        isSaving = photo.isSaving,
                        isSaved = photo.savedResult != null,
                        onClick = onSave,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Exact photo-sized stage:
 * - Outside top-left: clean blue "Inverted" or muted "Original" label (no dot, no border)
 * - Outside top-right: resolution only (e.g. "3072 × 4096")
 * - Inside top-right of the photo: file type badge (e.g. "JPG") with respectable spacing
 * - Press and hold anywhere on an inverted photo to peek at the original un-inverted photo
 * - Pure black-and-white dot invert animation bounded strictly to the photo
 */
@Composable
private fun FittedPhotoStage(
    photo: PhotoItem,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var fallbackAspectRatio by remember(photo.uri) { mutableFloatStateOf(3f / 4f) }
    var isPeekingOriginal by remember(photo.uri, photo.isInverted) { mutableStateOf(false) }

    val aspectRatio = remember(photo.width, photo.height, fallbackAspectRatio) {
        if (photo.width > 0 && photo.height > 0) {
            (photo.width.toFloat() / photo.height.toFloat()).coerceIn(0.25f, 4.0f)
        } else {
            fallbackAspectRatio
        }
    }

    val showingInvertedLabel = photo.isInverted && !isPeekingOriginal
    val indicatorColor by animateColorAsState(
        targetValue = if (showingInvertedLabel) StudioColors.AccentBlueSoft else StudioColors.TextSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "status_indicator_color"
    )
    val fileTypeLabel = photo.format?.extension?.uppercase()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val headerReserve = 34.dp
        val availWidth = maxWidth
        val availHeight = (maxHeight - headerReserve).coerceAtLeast(80.dp)

        val containerRatio = if (availHeight.value > 0f) availWidth.value / availHeight.value else 1f
        val (photoW, photoH) = if (aspectRatio >= containerRatio) {
            availWidth to (availWidth / aspectRatio)
        } else {
            (availHeight * aspectRatio) to availHeight
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Outside top header row aligned precisely to the photo's edges
            Row(
                modifier = Modifier
                    .width(photoW)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Clean Inverted/Original label — blue when Inverted, no dot, no outline
                Text(
                    text = if (showingInvertedLabel) "Inverted" else "Original",
                    style = MaterialTheme.typography.titleSmall,
                    color = indicatorColor,
                    fontWeight = FontWeight.SemiBold
                )

                // Resolution only (no file type)
                photo.resolutionLabel?.let { resolution ->
                    Text(
                        text = resolution,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                }
            }

            // Photo frame — hold to peek original un-inverted photo
            FlipCardPhoto(
                uri = photo.uri,
                isInverted = photo.isInverted,
                peekOriginal = isPeekingOriginal,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                shape = RoundedCornerShape(20.dp),
                onIntrinsicSizeResolved = { w, h ->
                    if (w > 0 && h > 0) {
                        fallbackAspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.25f, 4.0f)
                    }
                },
                modifier = Modifier
                    .width(photoW)
                    .height(photoH)
                    .pointerInput(photo.uri, photo.isInverted) {
                        if (photo.isInverted) {
                            detectTapGestures(
                                onPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isPeekingOriginal = true
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        isPeekingOriginal = false
                                    }
                                }
                            )
                        }
                    }
            ) {
                // Inside top-right corner of the photo: file type badge with respectable spacing
                if (fileTypeLabel != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = fileTypeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchPhotoStudio(
    uiState: StudioUiState,
    onBack: () -> Unit,
    onPickMore: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit,
    onTileClick: (PhotoItem) -> Unit,
    onUndoSingle: (Long) -> Unit,
    onInvertAll: () -> Unit,
    onUndoSelected: () -> Unit,
    onSaveSelected: () -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
) {
    BackHandler(enabled = !uiState.isSavingAny, onBack = onBack)

    val multiInvertedMode = uiState.invertedCount > 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !uiState.isSavingAny) {
                Icon(
                    imageVector = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${uiState.photos.size} Photos",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = if (multiInvertedMode) {
                        "${uiState.selectedInvertedCount} / ${uiState.invertedCount} Selected"
                    } else {
                        "${uiState.invertedCount} Inverted"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }

            StudioOverflowMenu(
                enabled = !uiState.isSavingAny,
                onPickMore = onPickMore,
                onOpenAlbum = onOpenAlbum,
                onOpenSettings = onOpenSettings
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(uiState.photos, key = { it.id }) { photo ->
                BatchPhotoTile(
                    photo = photo,
                    showSelectionCheck = multiInvertedMode && photo.isInverted,
                    isBatchSaving = uiState.isSavingAny,
                    onClick = { onTileClick(photo) },
                    onUndo = { onUndoSingle(photo.id) },
                    onRemove = { onRemovePhoto(photo.id) },
                    onInspect = { onInspectPhoto(photo.id) }
                )
            }
        }

        uiState.batchSaveProgress?.let { progress ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saving",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                    Text(
                        text = "${progress.completed} / ${progress.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioColors.AccentBlueSoft
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LightningProgressBar(
                    progress = if (progress.total > 0) progress.completed.toFloat() / progress.total else 0f
                )
            }
        }

        if (uiState.isBannerError && uiState.bannerMessage != null) {
            StatusBanner(
                message = uiState.bannerMessage,
                isError = true,
                onDismiss = onDismissBanner
            )
        }

        val selectedInverted = uiState.photos.filter { it.isInverted && it.isSelected }
        val allSelectedSaved = selectedInverted.isNotEmpty() && selectedInverted.all { it.savedResult != null }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (multiInvertedMode) {
                OutlinedButton(
                    onClick = onUndoSelected,
                    enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StudioColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioColors.Surface,
                        contentColor = StudioColors.TextPrimary,
                        disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.4f)
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = PhosphorIcons.Regular.ArrowCounterClockwise,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.allInvertedSelected) {
                            "Undo All"
                        } else {
                            "Undo (${uiState.selectedInvertedCount})"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                AnimatedSaveButton(
                    label = if (uiState.selectedInvertedCount > 0) {
                        "Save (${uiState.selectedInvertedCount})"
                    } else {
                        "Save"
                    },
                    enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                    isSaving = uiState.isSavingAny,
                    isSaved = allSelectedSaved,
                    onClick = onSaveSelected,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!uiState.allInverted) {
                        Button(
                            onClick = onInvertAll,
                            enabled = !uiState.isSavingAny,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.AccentWhite,
                                contentColor = StudioColors.Background
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.FlipHorizontal,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Invert All",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (uiState.invertedCount > 0) {
                        AnimatedSaveButton(
                            label = "Save (${uiState.selectedInvertedCount})",
                            enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                            isSaving = uiState.isSavingAny,
                            isSaved = allSelectedSaved,
                            onClick = onSaveSelected,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioOverflowMenu(
    enabled: Boolean,
    onPickMore: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                imageVector = PhosphorIcons.Regular.DotsThreeVertical,
                contentDescription = "Menu",
                tint = StudioColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = StudioColors.SurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, StudioColors.Border)
        ) {
            DropdownMenuItem(
                text = { Text("Add Photos", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.Plus,
                        contentDescription = null,
                        tint = StudioColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onPickMore()
                }
            )
            DropdownMenuItem(
                text = { Text("Inverted Album", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.Images,
                        contentDescription = null,
                        tint = StudioColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onOpenAlbum()
                }
            )
            DropdownMenuItem(
                text = { Text("Settings", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.GearSix,
                        contentDescription = null,
                        tint = StudioColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
private fun BatchPhotoTile(
    photo: PhotoItem,
    showSelectionCheck: Boolean,
    isBatchSaving: Boolean,
    onClick: () -> Unit,
    onUndo: () -> Unit,
    onRemove: () -> Unit,
    onInspect: () -> Unit,
) {
    val tileShape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(tileShape)
            .background(StudioColors.Surface)
            .border(
                width = if (photo.isInverted && photo.isSelected) 1.5.dp else 1.dp,
                color = if (photo.isInverted && photo.isSelected) StudioColors.AccentBlue else StudioColors.Border,
                shape = tileShape
            )
            .clickable(enabled = !isBatchSaving, onClick = onClick)
    ) {
        FlipCardPhoto(
            uri = photo.uri,
            isInverted = photo.isInverted,
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            shape = tileShape,
            modifier = Modifier.fillMaxSize()
        ) {
            if (showSelectionCheck && !photo.isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                when {
                    photo.isSaving -> {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = StudioColors.AccentBlueSoft,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    showSelectionCheck -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (photo.isSelected) StudioColors.AccentBlue
                                        else Color.Black.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = 1.25.dp,
                                        color = if (photo.isSelected) StudioColors.AccentBlue
                                        else Color.White.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (photo.isSelected) {
                                    Icon(
                                        imageVector = PhosphorIcons.Fill.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            if (photo.savedResult != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(StudioColors.AccentBlue)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Saved",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    photo.savedResult != null -> {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioColors.AccentBlue)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Saved",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = if (photo.isInverted) "Inverted" else "Original",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (photo.isInverted) StudioColors.AccentBlueSoft else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!isBatchSaving) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f))
                        .clickable(onClick = if (photo.isInverted) onUndo else onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (photo.isInverted) {
                            PhosphorIcons.Regular.ArrowCounterClockwise
                        } else {
                            PhosphorIcons.Regular.X
                        },
                        contentDescription = if (photo.isInverted) "Undo" else "Remove",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f))
                    .clickable(onClick = onInspect),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = PhosphorIcons.Regular.ArrowsOutSimple,
                    contentDescription = "Inspect",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun InspectPhotoOverlay(
    photo: PhotoItem,
    onDismiss: () -> Unit,
    onToggleInvert: () -> Unit,
    onSave: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        FittedPhotoStage(
            photo = photo,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            AnimatedContent(
                targetState = photo.isInverted,
                transitionSpec = {
                    (fadeIn(tween(170, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(190)))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                },
                label = "inspect_dock_action"
            ) { inverted ->
                if (!inverted) {
                    Button(
                        onClick = onToggleInvert,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentWhite,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(PhosphorIcons.Fill.FlipHorizontal, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invert", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    AnimatedSaveButton(
                        label = "Save",
                        enabled = true,
                        isSaving = photo.isSaving,
                        isSaved = photo.savedResult != null,
                        onClick = onSave,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    message: String?,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(150)) + slideInVertically(tween(160, easing = SnappyEase)) { it / 2 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(130)) { it / 2 }
    ) {
        if (message != null) {
            val textColor = if (isError) StudioColors.Danger else StudioColors.TextPrimary
            val borderColor = if (isError) StudioColors.Danger.copy(alpha = 0.4f) else StudioColors.Border
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(CircleShape)
                    .background(StudioColors.Surface)
                    .border(1.dp, borderColor, CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = PhosphorIcons.Regular.X,
                    contentDescription = "Dismiss",
                    tint = StudioColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
