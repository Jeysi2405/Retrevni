package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.MaterialTheme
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

    val subPageEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = subPage,
            transitionSpec = {
                val forward = targetState != SettingsSubPage.Root
                (slideInHorizontally(tween(220, easing = subPageEase)) { fullWidth ->
                    if (forward) fullWidth / 10 else -fullWidth / 10
                } + fadeIn(tween(200)))
                    .togetherWith(
                        slideOutHorizontally(tween(180, easing = subPageEase)) { fullWidth ->
                            if (forward) -fullWidth / 10 else fullWidth / 10
                        } + fadeOut(tween(150))
                    )
            },
            label = "settings_subpage_transition",
            modifier = Modifier.fillMaxSize()
        ) { page ->
        Column(modifier = Modifier.fillMaxSize()) {
        when (page) {
            SettingsSubPage.Root -> {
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
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: App Updates (rounded outline)
                    SettingsSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "App Updates",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioColors.TextPrimary
                            )

                            UpdateStatusBadge(updateState = updateState)
                        }

                        when (updateState) {
                            is UpdateUiState.UpdateAvailable -> {
                                if (updateState.release.releaseNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = updateState.release.releaseNotes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioColors.TextSecondary
                                    )
                                }
                            }
                            is UpdateUiState.Downloading -> {
                                Spacer(modifier = Modifier.height(16.dp))
                                LightningProgressBar(progress = updateState.progress)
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
                    }

                    // Section 2: History / Changelog (rounded outline, no hint text)
                    SettingsSectionCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        SettingsNavigationRow(
                            title = "Changelog",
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
                    }

                    // Section 3: Legal (rounded outline)
                    SettingsSectionCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                        AppHistoryAndLegal.legalDocuments.forEachIndexed { index, doc ->
                            SettingsNavigationRow(
                                title = doc.title,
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
                            if (index < AppHistoryAndLegal.legalDocuments.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // App Name & Version Footer
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Retrevni",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Version $currentVersion",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioColors.TextSecondary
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
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioColors.TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppHistoryAndLegal.fullChangelog.forEach { release ->
                        SettingsSectionCard {
                            Text(
                                text = "v${release.version}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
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
                                            style = MaterialTheme.typography.titleSmall,
                                            color = prefixColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(18.dp)
                                        )
                                        Text(
                                            text = entry.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = StudioColors.TextSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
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
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioColors.TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SettingsSectionCard {
                        Text(
                            text = page.document.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioColors.TextSecondary,
                            lineHeight = 21.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
        }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, shape)
            .padding(contentPadding)
    ) {
        content()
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
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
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
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioColors.AccentBlueSoft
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
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.TextSecondary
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
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.AccentBlueSoft,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        is UpdateUiState.Downloading -> {
            val percent = (updateState.progress * 100).toInt().coerceIn(0, 100)
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium,
                color = StudioColors.AccentBlueSoft
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            Text(
                text = "Ready",
                style = MaterialTheme.typography.labelMedium,
                color = StudioColors.AccentBlueSoft
            )
        }

        is UpdateUiState.Error -> {
            Text(
                text = updateState.message,
                style = MaterialTheme.typography.bodySmall,
                color = StudioColors.Danger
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
                Text("Check for Updates", style = MaterialTheme.typography.labelLarge)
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
                Text("Check for Updates", style = MaterialTheme.typography.titleSmall)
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
                    style = MaterialTheme.typography.labelLarge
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
                Text("Install", style = MaterialTheme.typography.labelLarge)
            }
        }

        is UpdateUiState.Downloading -> Unit
    }
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    leadingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = StudioColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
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
