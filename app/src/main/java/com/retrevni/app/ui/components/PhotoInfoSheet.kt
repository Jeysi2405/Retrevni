package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Aperture
import com.adamglin.phosphoricons.regular.CalendarBlank
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.FileImage
import com.adamglin.phosphoricons.regular.HardDrive
import com.adamglin.phosphoricons.regular.MapPin
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.engine.PhotoExifDetails
import com.retrevni.app.engine.PhotoInfoFormatter
import com.retrevni.app.storage.PhotoDateFormatter
import com.retrevni.app.ui.theme.StudioColors

/**
 * Clean bottom sheet showing file size, resolution, date taken, camera model, lens, exposure,
 * and GPS metadata status so the user can review EXIF details before saving/stripping.
 */
@Composable
fun PhotoInfoSheetOverlay(
    visible: Boolean,
    details: PhotoExifDetails?,
    isLoading: Boolean,
    stripExifEnabled: Boolean,
    onDismiss: () -> Unit,
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        val backdropInteraction = remember { MutableInteractionSource() }
        val cardInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it / 2 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(130))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(StudioColors.SurfaceElevated)
                        .border(1.dp, StudioColors.Border, RoundedCornerShape(26.dp))
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {}
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Photo Info",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        InteractiveIconButton(
                            icon = PhosphorIcons.Regular.X,
                            contentDescription = "Close",
                            iconSize = 18.dp,
                            buttonSize = 36.dp,
                            outlined = true,
                            onClick = onDismiss
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isLoading && details == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = StudioColors.AccentBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else if (details != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InfoRow(
                                icon = PhosphorIcons.Regular.FileImage,
                                label = "File",
                                value = details.displayName
                            )
                            val dimText = if (details.width > 0 && details.height > 0) {
                                "${details.width} × ${details.height} · ${details.formatLabel}"
                            } else {
                                details.formatLabel
                            }
                            InfoRow(
                                icon = PhosphorIcons.Regular.HardDrive,
                                label = "Size",
                                value = "${PhotoInfoFormatter.formatFileSize(details.fileSizeBytes)} · $dimText"
                            )
                            PhotoDateFormatter.format(details.dateTakenMillis)?.let { dateText ->
                                InfoRow(
                                    icon = PhosphorIcons.Regular.CalendarBlank,
                                    label = "Date Taken",
                                    value = dateText
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)

                            details.cameraDisplayName?.let { camera ->
                                InfoRow(
                                    icon = PhosphorIcons.Regular.Camera,
                                    label = "Camera",
                                    value = camera
                                )
                            }
                            details.lensModel?.let { lens ->
                                InfoRow(
                                    icon = PhosphorIcons.Regular.Aperture,
                                    label = "Lens",
                                    value = lens
                                )
                            }
                            details.exposureSummary?.let { exposure ->
                                InfoRow(
                                    icon = PhosphorIcons.Regular.Aperture,
                                    label = "Exposure",
                                    value = exposure
                                )
                            }

                            val gpsText = when {
                                details.hasGps && stripExifEnabled -> "Present (will be stripped)"
                                details.hasGps -> "Present"
                                else -> "None"
                            }
                            InfoRow(
                                icon = PhosphorIcons.Regular.MapPin,
                                label = "GPS Location",
                                value = gpsText,
                                valueColor = if (details.hasGps) StudioColors.AccentBlueSoft else StudioColors.TextSecondary
                            )

                            if (!details.hasAnyExifDetails) {
                                Text(
                                    text = "No camera EXIF tags found",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = StudioColors.TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(StudioColors.Surface)
                .border(1.dp, StudioColors.Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StudioColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = StudioColors.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
