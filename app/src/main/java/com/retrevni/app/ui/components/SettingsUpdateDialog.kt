package com.retrevni.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.CheckCircle
import com.adamglin.phosphoricons.fill.DownloadSimple
import com.adamglin.phosphoricons.regular.ArrowClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.ClockCounterClockwise
import com.adamglin.phosphoricons.regular.FileText
import com.retrevni.app.ui.AppHistoryAndLegal
import com.retrevni.app.ui.ChangeKind
import com.retrevni.app.ui.LegalDocument
import com.retrevni.app.ui.UpdateUiState
import com.retrevni.app.ui.theme.StudioColors
import java.io.File
import java.util.Locale

private sealed interface SettingsSubPage {
    data object Root : SettingsSubPage
    data object Changelog : SettingsSubPage
    data class Legal(val document: LegalDocument) : SettingsSubPage
}

/**
 * Full-screen edge-to-edge Settings overlay matching the Inverted Album layout:
 * - App Updates with curly (dot-free) download progress bar
 * - Complete Changelog history (+ / ~ / -) from v1.0.0 to latest
 * - Legal documents (Privacy Policy, Terms of Use, Open Source Licenses)
 * - App name and version footer
 */
@Composable
fun SettingsUpdateDialog(
    currentVersion: String,
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallDownloaded: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    var subPage by remember { mutableStateOf<SettingsSubPage>(SettingsSubPage.Root) }
    val isDownloading = updateState is UpdateUiState.Downloading

    BackHandler {
        when {
            subPage != SettingsSubPage.Root -> subPage = SettingsSubPage.Root
            !isDownloading -> onDismiss()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (val page = subPage) {
            SettingsSubPage.Root -> {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, enabled = !isDownloading) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowLeft,
                            contentDescription = "Back",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Settings",
                        color = StudioColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    // === APP UPDATES SECTION ===
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "App Updates",
                            color = StudioColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        UpdateStatusBadge(updateState = updateState)
                    }

                    when (updateState) {
                        is UpdateUiState.UpdateAvailable -> {
                            if (updateState.release.releaseNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = updateState.release.releaseNotes,
                                    color = StudioColors.TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                        is UpdateUiState.Downloading -> {
                            Spacer(modifier = Modifier.height(16.dp))
                            CurlyProgressBar(
                                progress = updateState.progress,
                                activeColor = StudioColors.AccentBlue,
                                trackColor = StudioColors.Border
                            )
                        }
                        else -> Unit
                    }

                    if (updateState !is UpdateUiState.Downloading) {
                        Spacer(modifier = Modifier.height(16.dp))
                        UpdateActionButton(
                            updateState = updateState,
                            onCheckUpdates = onCheckUpdates,
                            onDownloadAndInstall = onDownloadAndInstall,
                            onInstallDownloaded = onInstallDownloaded
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
                    Spacer(modifier = Modifier.height(20.dp))

                    // === HISTORY SECTION ===
                    Text(
                        text = "History",
                        color = StudioColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    SettingsNavigationRow(
                        title = "Changelog",
                        trailingLabel = "v1.0.0 – v$currentVersion",
                        leadingIcon = {
                            Icon(
                                imageVector = PhosphorIcons.Regular.ClockCounterClockwise,
                                contentDescription = null,
                                tint = StudioColors.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        onClick = { subPage = SettingsSubPage.Changelog }
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
                    Spacer(modifier = Modifier.height(20.dp))

                    // === LEGAL SECTION ===
                    Text(
                        text = "Legal",
                        color = StudioColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    AppHistoryAndLegal.legalDocuments.forEach { doc ->
                        SettingsNavigationRow(
                            title = doc.title,
                            trailingLabel = null,
                            leadingIcon = {
                                Icon(
                                    imageVector = PhosphorIcons.Regular.FileText,
                                    contentDescription = null,
                                    tint = StudioColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            onClick = { subPage = SettingsSubPage.Legal(doc) }
                        )
                    }

                    Spacer(modifier = Modifier.height(36.dp))

                    // App Name & Version Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Retrevni",
                            color = StudioColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Version $currentVersion",
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            SettingsSubPage.Changelog -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { subPage = SettingsSubPage.Root }) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowLeft,
                            contentDescription = "Back",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Changelog",
                        color = StudioColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    AppHistoryAndLegal.fullChangelog.forEach { release ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "v${release.version}",
                                color = StudioColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                release.entries.forEach { entry ->
                                    val prefixColor = when (entry.kind) {
                                        ChangeKind.ADDED -> StudioColors.AccentBlueSoft
                                        ChangeKind.CHANGED -> StudioColors.TextPrimary
                                        ChangeKind.REMOVED -> StudioColors.Danger
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = entry.kind.prefix,
                                            color = prefixColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(18.dp)
                                        )
                                        Text(
                                            text = entry.text,
                                            color = StudioColors.TextSecondary,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            is SettingsSubPage.Legal -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { subPage = SettingsSubPage.Root }) {
                        Icon(
                            imageVector = PhosphorIcons.Regular.ArrowLeft,
                            contentDescription = "Back",
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = page.document.title,
                        color = StudioColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = page.document.body,
                        color = StudioColors.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun UpdateStatusBadge(updateState: UpdateUiState) {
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
                    imageVector = PhosphorIcons.Fill.CheckCircle,
                    contentDescription = null,
                    tint = StudioColors.AccentBlueSoft,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Up to date",
                    color = StudioColors.AccentBlueSoft,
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
                        .background(StudioColors.AccentBlue.copy(alpha = 0.20f))
                        .border(1.dp, StudioColors.AccentBlueSoft.copy(alpha = 0.5f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "v${updateState.release.versionName}",
                        color = StudioColors.AccentBlueSoft,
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
                color = StudioColors.AccentBlueSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            Text(
                text = "Ready",
                color = StudioColors.AccentBlueSoft,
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

@Composable
private fun UpdateActionButton(
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallDownloaded: (File) -> Unit,
) {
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
                Icon(PhosphorIcons.Regular.ArrowClockwise, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Check for Updates", fontWeight = FontWeight.SemiBold)
            }
        }

        is UpdateUiState.UpToDate, is UpdateUiState.Error -> {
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
                Icon(PhosphorIcons.Regular.ArrowClockwise, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Check for Updates", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }

        is UpdateUiState.UpdateAvailable -> {
            Button(
                onClick = onDownloadAndInstall,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentBlue,
                    contentColor = StudioColors.AccentWhite
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(PhosphorIcons.Fill.DownloadSimple, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Update to v${updateState.release.versionName}",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        is UpdateUiState.ReadyToInstall -> {
            Button(
                onClick = { onInstallDownloaded(updateState.apkFile) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.AccentBlue,
                    contentColor = StudioColors.AccentWhite
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(PhosphorIcons.Fill.DownloadSimple, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Install", fontWeight = FontWeight.SemiBold)
            }
        }

        is UpdateUiState.Downloading -> Unit
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    trailingLabel: String?,
    leadingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = StudioColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                color = StudioColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = PhosphorIcons.Regular.CaretRight,
            contentDescription = null,
            tint = StudioColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.2f MB", mb)
}
