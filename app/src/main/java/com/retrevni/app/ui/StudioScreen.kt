package com.retrevni.app.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.retrevni.app.ui.components.FlipCardPhoto
import com.retrevni.app.ui.components.InAppPhotoPickerDialog
import com.retrevni.app.ui.components.RetrevniLogo
import com.retrevni.app.ui.components.SettingsUpdateDialog
import com.retrevni.app.ui.theme.StudioColors
import java.io.File

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    currentVersionName: String,
    hasFullPhotoAccess: Boolean,
    hasAnyPhotoAccess: Boolean,
    onPickPhotos: () -> Unit,
    onRequestPhotoAccess: () -> Unit,
    onRefreshDevicePhotos: () -> Unit,
    onConfirmPickedPhotos: (List<Uri>) -> Unit,
    onClosePhotoPicker: () -> Unit,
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
                        onOpenSettings = onOpenSettings
                    )
                }
                uiState.photos.size == 1 -> {
                    val photo = uiState.photos.first()
                    SinglePhotoStudio(
                        photo = photo,
                        bannerMessage = uiState.bannerMessage,
                        isBannerError = uiState.isBannerError,
                        onPickMore = onPickPhotos,
                        onClear = onClearAll,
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
                        onPickMore = onPickPhotos,
                        onClear = onClearAll,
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
                InspectPhotoDialog(
                    photo = inspected,
                    onDismiss = { onInspectPhoto(null) },
                    onToggleInvert = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleInvert(inspected.id)
                    },
                    onSave = { onSaveSingle(inspected.id) }
                )
            }

            if (uiState.isPhotoPickerOpen) {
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

            if (uiState.isSettingsOpen) {
                SettingsUpdateDialog(
                    currentVersion = currentVersionName,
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
        // Minimal top header with Settings icon on top-right
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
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
                    contentDescription = "Settings and updates",
                    tint = StudioColors.TextSecondary
                )
            }
        }

        // Center studio card — labels only
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(StudioColors.Surface)
                .border(1.dp, StudioColors.Border, RoundedCornerShape(28.dp))
                .clickable(onClick = onPickPhotos)
                .padding(vertical = 52.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RetrevniLogo(size = 84.dp, withTileFrame = true)

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Retrevni",
                color = StudioColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onPickPhotos,
                shape = RoundedCornerShape(16.dp),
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
    onPickMore: () -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleInvert: () -> Unit,
    onSave: () -> Unit,
    onDismissBanner: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RetrevniLogo(size = 34.dp, withTileFrame = true)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = if (photo.isInverted) "Inverted" else "Original",
                        isActive = photo.isInverted
                    )
                    val meta = buildString {
                        photo.resolutionLabel?.let { append(it) }
                        photo.format?.let {
                            if (isNotEmpty()) append(" · ")
                            append(it.extension.uppercase())
                        }
                    }
                    if (meta.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = meta,
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(onClick = onPickMore) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "Add more photos",
                    tint = StudioColors.TextPrimary
                )
            }
            IconButton(onClick = onClear, enabled = !photo.isSaving) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = StudioColors.TextSecondary
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings and updates",
                    tint = StudioColors.TextSecondary
                )
            }
        }

        // Photo Stage (tap photo directly or tap Invert button to flip!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleInvert
                ),
            contentAlignment = Alignment.Center
        ) {
            FlipCardPhoto(
                uri = photo.uri,
                isInverted = photo.isInverted,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Fit,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Feedback Banner
        StatusBanner(
            message = bannerMessage,
            isError = isBannerError,
            onDismiss = onDismissBanner
        )

        // Bottom Studio Action Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggleInvert,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentWhite,
                    contentColor = StudioColors.Background
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.weight(1.25f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (photo.isInverted) "Original" else "Invert",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onSave,
                enabled = photo.isInverted && !photo.isSaving,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (photo.isInverted) StudioColors.AccentMint else StudioColors.Border
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (photo.isInverted) {
                        StudioColors.AccentMint.copy(alpha = 0.14f)
                    } else {
                        StudioColors.Surface
                    },
                    contentColor = if (photo.isInverted) StudioColors.AccentMint else StudioColors.TextSecondary,
                    disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.45f)
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (photo.isSaving) {
                    CircularProgressIndicator(
                        color = StudioColors.AccentMint,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (photo.savedResult != null) Icons.Rounded.Check else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (photo.savedResult != null) "Saved" else "Save",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchPhotoStudio(
    uiState: StudioUiState,
    onPickMore: () -> Unit,
    onClear: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleSingle: (Long) -> Unit,
    onToggleInvertAll: () -> Unit,
    onSaveAll: () -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Batch Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RetrevniLogo(size = 34.dp, withTileFrame = true)
            Spacer(modifier = Modifier.width(12.dp))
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
            IconButton(onClick = onPickMore, enabled = !uiState.isSavingAny) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "Add more photos",
                    tint = StudioColors.TextPrimary
                )
            }
            IconButton(onClick = onClear, enabled = !uiState.isSavingAny) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear all",
                    tint = StudioColors.TextSecondary
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings and updates",
                    tint = StudioColors.TextSecondary
                )
            }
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
            message = uiState.bannerMessage,
            isError = uiState.isBannerError,
            onDismiss = onDismissBanner
        )

        // Bottom Batch Action Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggleInvertAll,
                enabled = !uiState.isSavingAny,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentWhite,
                    contentColor = StudioColors.Background
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.weight(1.15f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.allInverted) "Reset All" else "Invert All",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            val canSave = uiState.invertedCount > 0 && !uiState.isSavingAny
            OutlinedButton(
                onClick = onSaveAll,
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (canSave) StudioColors.AccentMint else StudioColors.Border
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (canSave) {
                        StudioColors.AccentMint.copy(alpha = 0.14f)
                    } else {
                        StudioColors.Surface
                    },
                    contentColor = if (canSave) StudioColors.AccentMint else StudioColors.TextSecondary,
                    disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.45f)
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.isSavingAny) {
                    CircularProgressIndicator(
                        color = StudioColors.AccentMint,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.invertedCount > 0) "Save (${uiState.invertedCount})" else "Save All",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchPhotoTile(
    photo: PhotoItem,
    isBatchSaving: Boolean,
    onClick: () -> Unit,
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
        )

        // Top-left status badge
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
                photo.isInverted -> {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Inverted",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Top-right remove button
        if (!isBatchSaving) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove photo",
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
                contentDescription = "Inspect photo",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun InspectPhotoDialog(
    photo: PhotoItem,
    onDismiss: () -> Unit,
    onToggleInvert: () -> Unit,
    onSave: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioColors.Background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    label = if (photo.isInverted) "Inverted" else "Original",
                    isActive = photo.isInverted
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = photo.resolutionLabel ?: photo.displayName,
                    color = StudioColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = StudioColors.TextPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleInvert
                    ),
                contentAlignment = Alignment.Center
            ) {
                FlipCardPhoto(
                    uri = photo.uri,
                    isInverted = photo.isInverted,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Fit,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onToggleInvert,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioColors.AccentWhite,
                        contentColor = StudioColors.Background
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (photo.isInverted) "Original" else "Invert",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onSave,
                    enabled = photo.isInverted && !photo.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (photo.isInverted) StudioColors.AccentMint else StudioColors.Border
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StudioColors.AccentMint,
                        disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.45f)
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (photo.isSaving) {
                        CircularProgressIndicator(
                            color = StudioColors.AccentMint,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (photo.savedResult != null) Icons.Rounded.Check else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (photo.savedResult != null) "Saved" else "Save",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, isActive: Boolean) {
    val bg = if (isActive) StudioColors.AccentMint.copy(alpha = 0.16f) else StudioColors.SurfaceElevated
    val borderColor = if (isActive) StudioColors.AccentMint.copy(alpha = 0.55f) else StudioColors.Border
    val textColor = if (isActive) StudioColors.AccentMint else StudioColors.TextSecondary

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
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
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        if (message != null) {
            val accent = if (isError) StudioColors.Danger else StudioColors.AccentMint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
