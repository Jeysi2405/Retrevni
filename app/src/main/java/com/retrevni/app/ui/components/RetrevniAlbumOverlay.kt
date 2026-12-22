package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.adamglin.phosphoricons.fill.Trash
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.RecycleBinRetention
import com.retrevni.app.storage.TrashedPhoto
import com.retrevni.app.ui.theme.StudioColors

/**
 * Full-screen in-app Inverted Album with:
 * - Hold (long-press) to select photos -> top-right Edit, Save, and Delete actions
 * - Integrated 30-day Recycle Bin with Restore & Permanent Delete
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetrevniAlbumOverlay(
    albumPhotos: List<DevicePhoto>,
    trashedPhotos: List<TrashedPhoto>,
    isLoading: Boolean,
    albumBanner: String?,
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

    var showingBin by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<DevicePhoto?>(null) }

    val selectedAlbumIds = remember { mutableStateListOf<Long>() }
    val selectedBinIds = remember { mutableStateListOf<String>() }

    val isAlbumSelectionMode = selectedAlbumIds.isNotEmpty()
    val isBinSelectionMode = selectedBinIds.isNotEmpty()

    BackHandler {
        when {
            previewPhoto != null -> previewPhoto = null
            showingBin && isBinSelectionMode -> selectedBinIds.clear()
            showingBin -> showingBin = false
            isAlbumSelectionMode -> selectedAlbumIds.clear()
            else -> onDismiss()
        }
    }

    val albumEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = showingBin,
            transitionSpec = {
                val toBin = targetState
                (slideInHorizontally(tween(220, easing = albumEase)) { if (toBin) it / 10 else -it / 10 } + fadeIn(tween(190)))
                    .togetherWith(slideOutHorizontally(tween(180, easing = albumEase)) { if (toBin) -it / 10 else it / 10 } + fadeOut(tween(150)))
            },
            label = "album_bin_transition",
            modifier = Modifier.fillMaxSize()
        ) { inBin ->
        if (!inBin) {
            // === INVERTED ALBUM VIEW ===
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAlbumSelectionMode) {
                        IconButton(onClick = { selectedAlbumIds.clear() }) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.X,
                                contentDescription = "Cancel",
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = "${selectedAlbumIds.size}",
                            color = StudioColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )

                        val selectedPhotos = albumPhotos.filter { it.mediaId in selectedAlbumIds }

                        // Top-right Edit, Save, Delete buttons
                        IconButton(
                            onClick = {
                                selectedAlbumIds.clear()
                                onEditPhotos(selectedPhotos)
                            }
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.PencilSimple,
                                contentDescription = "Edit",
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                selectedAlbumIds.clear()
                                onSavePhotos(selectedPhotos)
                            }
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.DownloadSimple,
                                contentDescription = "Save",
                                tint = StudioColors.AccentBlueSoft,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                selectedAlbumIds.clear()
                                onDeletePhotosToBin(selectedPhotos)
                            }
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.Trash,
                                contentDescription = "Delete",
                                tint = StudioColors.Danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.ArrowLeft,
                                contentDescription = "Back",
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = if (albumPhotos.isEmpty()) "Inverted" else "Inverted (${albumPhotos.size})",
                            color = StudioColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )

                        // Recycle Bin button with clean dot indicator
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(onClick = { showingBin = true }) {
                                Icon(
                                    imageVector = if (trashedPhotos.isNotEmpty()) PhosphorIcons.Fill.Trash else PhosphorIcons.Regular.Trash,
                                    contentDescription = "Recycle Bin",
                                    tint = if (trashedPhotos.isNotEmpty()) StudioColors.TextPrimary else StudioColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (trashedPhotos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(StudioColors.AccentBlue)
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
                            color = StudioColors.AccentBlueSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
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
                                color = StudioColors.AccentWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        albumPhotos.isEmpty() -> {
                            Text(
                                text = "No Inverted Photos",
                                color = StudioColors.TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(
                                    start = 4.dp,
                                    end = 4.dp,
                                    top = 4.dp,
                                    bottom = 16.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(albumPhotos, key = { it.mediaId }) { photo ->
                                    val isSelected = photo.mediaId in selectedAlbumIds

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(StudioColors.Surface)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 2.dp,
                                                        color = StudioColors.AccentBlue,
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                } else {
                                                    Modifier
                                                }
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
                                                    .background(Color.Black.copy(alpha = 0.30f))
                                            )
                                        }

                                        if (isAlbumSelectionMode) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBinSelectionMode) {
                        IconButton(onClick = { selectedBinIds.clear() }) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.X,
                                contentDescription = "Cancel",
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = "${selectedBinIds.size}",
                            color = StudioColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val ids = selectedBinIds.toSet()
                                selectedBinIds.clear()
                                onRestoreFromBin(ids)
                            }
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.ArrowCounterClockwise,
                                contentDescription = "Restore",
                                tint = StudioColors.AccentBlueSoft,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val ids = selectedBinIds.toSet()
                                selectedBinIds.clear()
                                onDeletePermanently(ids)
                            }
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.Trash,
                                contentDescription = "Delete Permanently",
                                tint = StudioColors.Danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = { showingBin = false }) {
                            Icon(
                                imageVector = PhosphorIcons.Regular.ArrowLeft,
                                contentDescription = "Back",
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = if (trashedPhotos.isEmpty()) "Recycle Bin" else "Recycle Bin (${trashedPhotos.size})",
                            color = StudioColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (trashedPhotos.isNotEmpty()) {
                            TextButton(onClick = onEmptyBin) {
                                Text(
                                    text = "Empty",
                                    color = StudioColors.Danger,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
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
                            color = StudioColors.TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(
                                start = 4.dp,
                                end = 4.dp,
                                top = 4.dp,
                                bottom = 16.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(trashedPhotos, key = { it.id }) { item ->
                                val isSelected = item.id in selectedBinIds
                                val daysLeft = RecycleBinRetention.daysRemaining(item.deletedAtMillis, nowMs)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(StudioColors.Surface)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.dp,
                                                    color = StudioColors.AccentBlue,
                                                    shape = RoundedCornerShape(6.dp)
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
                                                .background(Color.Black.copy(alpha = 0.32f))
                                        )
                                    }

                                    // Days remaining badge (auto-purged after 30 days)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(5.dp)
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

                                    if (isBinSelectionMode) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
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

        // Full-screen photo preview inside the Inverted Album with smooth micro-transition
        AnimatedVisibility(
            visible = previewPhoto != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200, easing = albumEase)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150))
        ) {
        previewPhoto?.let { photo ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioColors.Background)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { previewPhoto = null }) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowLeft,
                            contentDescription = "Back",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = photo.displayName,
                            color = StudioColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (photo.width > 0 && photo.height > 0) {
                            Text(
                                text = "${photo.width} × ${photo.height}",
                                color = StudioColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            previewPhoto = null
                            onEditPhotos(listOf(photo))
                        }
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.PencilSimple,
                            contentDescription = "Edit",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = { onSavePhotos(listOf(photo)) }) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.DownloadSimple,
                            contentDescription = "Save",
                            tint = StudioColors.AccentBlueSoft,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            previewPhoto = null
                            onDeletePhotosToBin(listOf(photo))
                        }
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.Trash,
                            contentDescription = "Delete",
                            tint = StudioColors.Danger,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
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
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
            }
        }
        }
    }
}
