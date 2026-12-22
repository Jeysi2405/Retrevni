package com.retrevni.app.ui.components

import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.GalleryBucketBuilder
import com.retrevni.app.ui.theme.StudioColors

/**
 * Dedicated in-app local photo selector backed by MediaStore.
 * Supports unlimited multi-select, album filtering, and fast thumbnail scrolling.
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
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var activeBucket by remember { mutableStateOf(GalleryBucketBuilder.ALL_BUCKET) }

    val buckets = remember(devicePhotos) {
        GalleryBucketBuilder.buildBuckets(devicePhotos.map { it.bucketName })
    }

    val filteredPhotos = remember(devicePhotos, activeBucket) {
        if (activeBucket == GalleryBucketBuilder.ALL_BUCKET) {
            devicePhotos
        } else {
            devicePhotos.filter { it.bucketName == activeBucket }
        }
    }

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
        ) {
            // Top bar — labels only
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = StudioColors.TextPrimary
                    )
                }

                Text(
                    text = "Photos",
                    color = StudioColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )

                if (hasAnyAccess && !hasFullAccess) {
                    TextButton(onClick = onRequestAccess) {
                        Text(
                            text = "Manage Access",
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
                // Permission prompt — labels only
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
                // Album Filter Row
                if (buckets.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(buckets, key = { it.name }) { bucket ->
                            val selected = bucket.name == activeBucket
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) StudioColors.AccentWhite else StudioColors.Surface
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) StudioColors.AccentWhite else StudioColors.Border,
                                        shape = CircleShape
                                    )
                                    .clickable { activeBucket = bucket.name }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "${bucket.name} (${bucket.count})",
                                    color = if (selected) StudioColors.Background else StudioColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Photo Grid
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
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
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(StudioColors.Surface)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(
                                                        width = 2.dp,
                                                        color = StudioColors.AccentMint,
                                                        shape = RoundedCornerShape(4.dp)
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

                                        // Top-right selection badge
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) StudioColors.AccentMint
                                                    else Color.Black.copy(alpha = 0.45f)
                                                )
                                                .border(
                                                    width = 1.5.dp,
                                                    color = if (isSelected) StudioColors.AccentMint
                                                    else Color.White.copy(alpha = 0.75f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Text(
                                                    text = "${selectionIndex + 1}",
                                                    color = StudioColors.Background,
                                                    fontSize = 11.sp,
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

                // Bottom Action Bar — labels only
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioColors.Surface)
                        .border(1.dp, StudioColors.Border)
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
}
