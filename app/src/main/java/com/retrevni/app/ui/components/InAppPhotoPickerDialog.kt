package com.retrevni.app.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.GalleryBucketBuilder
import com.retrevni.app.ui.theme.StudioColors

/**
 * Dedicated full-screen in-app local photo selector backed by MediaStore.
 * Features a dropdown album selector in the top bar, unlimited multi-select,
 * and a bottom action bar cleanly pinned above the system navigation bar.
 */
@Composable
fun InAppPhotoPickerDialog(
    devicePhotos: List<DevicePhoto>,
    isLoading: Boolean,
    hasFullAccess: Boolean,
    hasAnyAccess: Boolean,
    onRequestAccess: () -> Unit,
    onRefresh: () -> Unit,
    onConfirmSelection: (List<Uri>) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var activeBucket by remember { mutableStateOf(GalleryBucketBuilder.ALL_BUCKET) }
    var albumMenuExpanded by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar — Close + Album Dropdown Selector + Clear/Select All + Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = StudioColors.TextPrimary
                )
            }

            if (hasAnyAccess) {
                Box(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioColors.Surface)
                            .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
                            .clickable(enabled = buckets.isNotEmpty()) { albumMenuExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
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
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Albums",
                            tint = StudioColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = albumMenuExpanded,
                        onDismissRequest = { albumMenuExpanded = false },
                        containerColor = StudioColors.SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, StudioColors.Border),
                        modifier = Modifier.heightIn(max = 360.dp)
                    ) {
                        buckets.forEach { bucket ->
                            val isCurrent = bucket.name == activeBucket
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = bucket.name,
                                            color = if (isCurrent) StudioColors.AccentMint else StudioColors.TextPrimary,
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
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = StudioColors.AccentMint,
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
                        color = StudioColors.AccentMint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (selectedUris.isNotEmpty()) {
                TextButton(onClick = { selectedUris.clear() }) {
                    Text(
                        text = "Clear",
                        color = StudioColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (hasAnyAccess && filteredPhotos.isNotEmpty()) {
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

            if (hasAnyAccess) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = StudioColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(StudioColors.Surface)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(24.dp))
                        .padding(vertical = 40.dp, horizontal = 24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = StudioColors.AccentWhite,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Photo Access",
                        color = StudioColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onRequestAccess,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentWhite,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Access", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            // Photo Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading && devicePhotos.isEmpty() -> {
                        CircularProgressIndicator(
                            color = StudioColors.AccentWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    filteredPhotos.isEmpty() -> {
                        Text(
                            text = "No Photos",
                            color = StudioColors.TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    else -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(
                                start = 4.dp,
                                end = 4.dp,
                                top = 4.dp,
                                bottom = 12.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredPhotos, key = { it.mediaId }) { photo ->
                                val selectionIndex = selectedUris.indexOf(photo.uri)
                                val isSelected = selectionIndex >= 0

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
                                                    color = StudioColors.AccentMint,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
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

                                    // Crisp compact top-right selection badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(21.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) StudioColors.AccentMint
                                                else Color.Black.copy(alpha = 0.42f)
                                            )
                                            .border(
                                                width = 1.25.dp,
                                                color = if (isSelected) StudioColors.AccentMint
                                                else Color.White.copy(alpha = 0.65f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Text(
                                                text = "${selectionIndex + 1}",
                                                color = StudioColors.Background,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned Bottom Action Bar — always visible cleanly above nav bar
            HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioColors.Surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = StudioColors.TextPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(0.75f)
                ) {
                    Text("Cancel", fontWeight = FontWeight.Medium)
                }

                Button(
                    onClick = { onConfirmSelection(selectedUris.toList()) },
                    enabled = selectedUris.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioColors.AccentWhite,
                        contentColor = StudioColors.Background,
                        disabledContainerColor = StudioColors.SurfaceElevated,
                        disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.45f)
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedUris.isEmpty()) "Select" else "Add (${selectedUris.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
