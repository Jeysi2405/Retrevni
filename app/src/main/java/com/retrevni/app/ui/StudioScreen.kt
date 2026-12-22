package com.retrevni.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrevni.app.ui.components.AnimatedSaveButton
import com.retrevni.app.ui.components.FlipCardPhoto
import com.retrevni.app.ui.components.InAppPhotoPickerDialog
import com.retrevni.app.ui.components.RetrevniAlbumOverlay
import com.retrevni.app.ui.components.RetrevniLogo
import com.retrevni.app.ui.components.SettingsUpdateDialog
import com.retrevni.app.ui.theme.StudioColors
import java.io.File

private val SnappyEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    hasFullPhotoAccess: Boolean,
    hasAnyPhotoAccess: Boolean,
    onPickPhotos: () -> Unit,
    onRequestPhotoAccess: () -> Unit,
    onRefreshDevicePhotos: () -> Unit,
    onConfirmPickedPhotos: (List<Uri>) -> Unit,
    onClosePhotoPicker: () -> Unit,
    onOpenAlbum: () -> Unit,
    onCloseAlbum: () -> Unit,
    onRefreshAlbum: () -> Unit,
    onToggleInvert: (Long) -> Unit,
    onToggleInvertAll: () -> Unit,
    onSaveSingle: (Long) -> Unit,
    onSaveAll: () -> Unit,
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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioColors.Background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.photos.isEmpty() -> {
                    EmptyStudioHome(
                        onPickPhotos = onPickPhotos,
                        onOpenAlbum = onOpenAlbum,
                        onOpenSettings = onOpenSettings
                    )
                }
                uiState.photos.size == 1 -> {
                    val photo = uiState.photos.first()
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
                else -> {
                    BatchPhotoStudio(
                        uiState = uiState,
                        onBack = onClearAll,
                        onPickMore = onPickPhotos,
                        onOpenAlbum = onOpenAlbum,
                        onOpenSettings = onOpenSettings,
                        onToggleSingle = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleInvert(id)
                        },
                        onToggleInvertAll = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleInvertAll()
                        },
                        onSaveAll = onSaveAll,
                        onRemovePhoto = onRemovePhoto,
                        onInspectPhoto = onInspectPhoto,
                        onDismissBanner = onDismissBanner
                    )
                }
            }

            // Fullscreen inspect overlay for batch items
            val inspected = uiState.inspectedPhotoId?.let { id ->
                uiState.photos.firstOrNull { it.id == id }
            }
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

            AnimatedVisibility(
                visible = uiState.isPhotoPickerOpen,
                enter = slideInVertically(tween(200, easing = SnappyEase)) { it / 8 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(170, easing = SnappyEase)) { it / 8 } + fadeOut(tween(150))
            ) {
                InAppPhotoPickerDialog(
                    devicePhotos = uiState.devicePhotos,
                    isLoading = uiState.isLoadingDevicePhotos,
                    hasFullAccess = hasFullPhotoAccess,
                    hasAnyAccess = hasAnyPhotoAccess,
                    onRequestAccess = onRequestPhotoAccess,
                    onRefresh = onRefreshDevicePhotos,
                    onConfirmSelection = onConfirmPickedPhotos,
                    onDismiss = onClosePhotoPicker
                )
            }

            AnimatedVisibility(
                visible = uiState.isAlbumOpen,
                enter = slideInVertically(tween(200, easing = SnappyEase)) { it / 8 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(170, easing = SnappyEase)) { it / 8 } + fadeOut(tween(150))
            ) {
                RetrevniAlbumOverlay(
                    albumPhotos = uiState.albumPhotos,
                    isLoading = uiState.isLoadingAlbum,
                    onRefresh = onRefreshAlbum,
                    onDismiss = onCloseAlbum
                )
            }

            if (uiState.isSettingsOpen) {
                SettingsUpdateDialog(
                    updateState = uiState.updateState,
                    onCheckUpdates = onCheckUpdates,
                    onDownloadAndInstall = onDownloadUpdate,
                    onInstallDownloaded = onInstallApk,
                    onDismiss = onCloseSettings
                )
            }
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
        // Minimal top header: Album icon top-left, brand center, Settings top-right
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            IconButton(
                onClick = onOpenAlbum,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoAlbum,
                    contentDescription = "Inverted Album",
                    tint = StudioColors.TextSecondary
                )
            }
            Text(
                text = "RETREVNI",
                color = StudioColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 4.sp,
                modifier = Modifier.align(Alignment.Center)
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = StudioColors.TextSecondary
                )
            }
        }

        // Center studio area — clean on pure dark background (no card, no logo outline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetrevniLogo(size = 84.dp, withTileFrame = false)

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Retrevni",
                color = StudioColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = onPickPhotos,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentWhite,
                    contentColor = StudioColors.Background
                ),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Select Photos",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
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
        // Minimal Top Bar: Back arrow top-left + Three-dot overflow menu top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, enabled = !photo.isSaving) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary
                )
            }

            StudioOverflowMenu(
                enabled = !photo.isSaving,
                onPickMore = onPickMore,
                onOpenAlbum = onOpenAlbum,
                onOpenSettings = onOpenSettings
            )
        }

        // Photo Stage: resolution outside top + invert animation strictly on photo bounds + badges on photo corners
        FittedPhotoStage(
            photo = photo,
            onUndo = onToggleInvert,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Feedback Banner
        StatusBanner(
            message = bannerMessage,
            isError = isBannerError,
            onDismiss = onDismissBanner
        )

        // Bottom Dock: Invert when original -> swaps cleanly to Save when inverted
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AnimatedContent(
                targetState = photo.isInverted,
                transitionSpec = {
                    (fadeIn(tween(160, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180, easing = SnappyEase)))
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
                            imageVector = Icons.Rounded.Flip,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Invert",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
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
 * Fits the photo to its exact intrinsic aspect ratio inside the stage so that:
 * - Resolution sits cleanly outside the top edge of the photo
 * - The 0.5s invert animation covers ONLY the photo itself (zero empty-screen bleed)
 * - Original/Inverted badge anchors to the photo's top-left corner
 * - Undo button anchors to the photo's top-right corner when inverted
 */
@Composable
private fun FittedPhotoStage(
    photo: PhotoItem,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var fallbackAspectRatio by remember(photo.uri) { mutableFloatStateOf(3f / 4f) }

    val aspectRatio = remember(photo.width, photo.height, fallbackAspectRatio) {
        if (photo.width > 0 && photo.height > 0) {
            (photo.width.toFloat() / photo.height.toFloat()).coerceIn(0.25f, 4.0f)
        } else {
            fallbackAspectRatio
        }
    }

    val resolutionText = remember(photo.width, photo.height, photo.format) {
        buildString {
            photo.resolutionLabel?.let { append(it) }
            photo.format?.let {
                if (isNotEmpty()) append(" · ")
                append(it.extension.uppercase())
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val labelReserve = if (resolutionText.isNotEmpty()) 30.dp else 0.dp
        val availWidth = maxWidth
        val availHeight = (maxHeight - labelReserve).coerceAtLeast(80.dp)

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
            // Resolution outside top of photo
            if (resolutionText.isNotEmpty()) {
                Text(
                    text = resolutionText,
                    color = StudioColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            // Exact photo-sized frame
            FlipCardPhoto(
                uri = photo.uri,
                isInverted = photo.isInverted,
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
            ) {
                // Top-left corner of the photo: Original / Inverted badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    PhotoOverlayStatusPill(isInverted = photo.isInverted)
                }

                // Top-right corner of the photo: Undo button (visible when inverted)
                androidx.compose.animation.AnimatedVisibility(
                    visible = photo.isInverted && !photo.isSaving,
                    enter = fadeIn(tween(160, easing = SnappyEase)) + scaleIn(initialScale = 0.85f, animationSpec = tween(160)),
                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(onClick = onUndo),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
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
    onToggleSingle: (Long) -> Unit,
    onToggleInvertAll: () -> Unit,
    onSaveAll: () -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
) {
    BackHandler(enabled = !uiState.isSavingAny, onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal Top Batch Bar: Back arrow top-left + count + Three-dot menu top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, enabled = !uiState.isSavingAny) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${uiState.photos.size} Photos",
                    color = StudioColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${uiState.invertedCount} Inverted",
                    color = StudioColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            StudioOverflowMenu(
                enabled = !uiState.isSavingAny,
                onPickMore = onPickMore,
                onOpenAlbum = onOpenAlbum,
                onOpenSettings = onOpenSettings
            )
        }

        // Photo Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(uiState.photos, key = { it.id }) { photo ->
                BatchPhotoTile(
                    photo = photo,
                    isBatchSaving = uiState.isSavingAny,
                    onClick = { onToggleSingle(photo.id) },
                    onUndo = { onToggleSingle(photo.id) },
                    onRemove = { onRemovePhoto(photo.id) },
                    onInspect = { onInspectPhoto(photo.id) }
                )
            }
        }

        // Live Save Progress Bar
        uiState.batchSaveProgress?.let { progress ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saving",
                        color = StudioColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${progress.completed} / ${progress.total}",
                        color = StudioColors.AccentMint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = {
                        if (progress.total > 0) progress.completed.toFloat() / progress.total else 0f
                    },
                    color = StudioColors.AccentMint,
                    trackColor = StudioColors.SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            }
        }

        // Feedback Banner
        StatusBanner(
            message = bannerMessageOrNull(uiState),
            isError = uiState.isBannerError,
            onDismiss = onDismissBanner
        )

        // Bottom Batch Dock:
        // - None inverted -> ONLY Invert All
        // - All inverted -> ONLY Save (N)
        // - Partial -> Invert All + Save (N)
        val allInvertedSaved = uiState.invertedCount > 0 &&
            uiState.photos.filter { it.isInverted }.all { it.savedResult != null }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!uiState.allInverted) {
                Button(
                    onClick = onToggleInvertAll,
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
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Invert All",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (uiState.invertedCount > 0) {
                AnimatedSaveButton(
                    label = "Save (${uiState.invertedCount})",
                    enabled = !uiState.isSavingAny,
                    isSaving = uiState.isSavingAny,
                    isSaved = allInvertedSaved,
                    onClick = onSaveAll,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun bannerMessageOrNull(uiState: StudioUiState): String? = uiState.bannerMessage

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
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Menu",
                tint = StudioColors.TextPrimary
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
                text = { Text("Add Photos", color = StudioColors.TextPrimary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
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
                text = { Text("Inverted Album", color = StudioColors.TextPrimary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PhotoAlbum,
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
                text = { Text("Settings", color = StudioColors.TextPrimary, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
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
                width = if (photo.isInverted) 1.5.dp else 1.dp,
                color = when {
                    photo.savedResult != null -> StudioColors.AccentMint
                    photo.isInverted -> StudioColors.AccentWhite.copy(alpha = 0.7f)
                    else -> StudioColors.Border
                },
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
            // Top-left status badge on the photo
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                when {
                    photo.isSaving -> {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = StudioColors.AccentMint,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    photo.savedResult != null -> {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioColors.AccentMint)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Saved",
                                color = StudioColors.Background,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    else -> {
                        PhotoOverlayStatusPill(isInverted = photo.isInverted, compact = true)
                    }
                }
            }

            // Top-right: Undo when inverted, or Remove when original
            if (!isBatchSaving) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .clickable(onClick = if (photo.isInverted) onUndo else onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (photo.isInverted) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.Close,
                        contentDescription = if (photo.isInverted) "Undo" else "Remove",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Bottom-right inspect button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onInspect),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = StudioColors.TextPrimary
                )
            }
        }

        FittedPhotoStage(
            photo = photo,
            onUndo = onToggleInvert,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AnimatedContent(
                targetState = photo.isInverted,
                transitionSpec = {
                    (fadeIn(tween(160, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)))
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
                        Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invert", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
private fun PhotoOverlayStatusPill(
    isInverted: Boolean,
    compact: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.62f))
            .border(
                width = 1.dp,
                color = if (isInverted) StudioColors.AccentMint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 5.dp
            )
    ) {
        if (isInverted) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 6.dp)
                    .clip(CircleShape)
                    .background(StudioColors.AccentMint)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = if (isInverted) "Inverted" else "Original",
            color = if (isInverted) StudioColors.AccentMint else Color.White.copy(alpha = 0.9f),
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = FontWeight.SemiBold
        )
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
            val accent = if (isError) StudioColors.Danger else StudioColors.AccentMint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
