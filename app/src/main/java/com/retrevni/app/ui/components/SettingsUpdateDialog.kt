package com.retrevni.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.retrevni.app.ui.UpdateUiState
import com.retrevni.app.ui.theme.StudioColors
import java.io.File
import java.util.Locale

@Composable
fun SettingsUpdateDialog(
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallDownloaded: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = {
            if (updateState !is UpdateUiState.Downloading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(StudioColors.Surface)
                .border(1.dp, StudioColors.Border, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            // Simple header: Settings label only (no logo, no version subtitle) + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    color = StudioColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = updateState !is UpdateUiState.Downloading
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = StudioColors.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
            Spacer(modifier = Modifier.height(16.dp))

            // App Updates row — status aligned to the right of "App Updates"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "App Updates",
                    color = StudioColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                when (updateState) {
                    UpdateUiState.Idle -> Unit

                    UpdateUiState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = StudioColors.AccentWhite,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Checking",
                                color = StudioColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    is UpdateUiState.UpToDate -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = StudioColors.AccentMint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Up to date",
                                color = StudioColors.AccentMint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    is UpdateUiState.UpdateAvailable -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (updateState.release.apkSizeBytes > 0L) {
                                Text(
                                    text = formatMb(updateState.release.apkSizeBytes),
                                    color = StudioColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(StudioColors.AccentMint.copy(alpha = 0.16f))
                                    .border(1.dp, StudioColors.AccentMint.copy(alpha = 0.5f), CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "v${updateState.release.versionName}",
                                    color = StudioColors.AccentMint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        val percent = (updateState.progress * 100).toInt().coerceIn(0, 100)
                        Text(
                            text = "$percent%",
                            color = StudioColors.AccentMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "Ready",
                            color = StudioColors.AccentMint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    is UpdateUiState.Error -> {
                        Text(
                            text = updateState.message,
                            color = StudioColors.Danger,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Optional release notes / progress bar
            when (updateState) {
                is UpdateUiState.UpdateAvailable -> {
                    if (updateState.release.releaseNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = updateState.release.releaseNotes,
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 150.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
                is UpdateUiState.Downloading -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { updateState.progress },
                        color = StudioColors.AccentMint,
                        trackColor = StudioColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )
                }
                else -> Unit
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Fully rounded action pill button
            when (updateState) {
                UpdateUiState.Idle, UpdateUiState.Checking -> {
                    Button(
                        onClick = onCheckUpdates,
                        enabled = updateState !is UpdateUiState.Checking,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentWhite,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates", fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateUiState.UpToDate -> {
                    OutlinedButton(
                        onClick = onCheckUpdates,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StudioColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = StudioColors.TextPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                is UpdateUiState.UpdateAvailable -> {
                    Button(
                        onClick = onDownloadAndInstall,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentWhite,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Update to v${updateState.release.versionName}",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                is UpdateUiState.Downloading -> Unit

                is UpdateUiState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallDownloaded(updateState.apkFile) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AccentMint,
                            contentColor = StudioColors.Background
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install", fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateUiState.Error -> {
                    OutlinedButton(
                        onClick = onCheckUpdates,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StudioColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = StudioColors.TextPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check for Updates", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.2f MB", mb)
}
