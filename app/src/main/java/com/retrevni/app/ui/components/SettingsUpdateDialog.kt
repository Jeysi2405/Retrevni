package com.retrevni.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.ClockCounterClockwise
import com.adamglin.phosphoricons.regular.FileText
import com.adamglin.phosphoricons.regular.Folder
import com.retrevni.app.storage.UserPreferences
import com.retrevni.app.ui.AppHistoryAndLegal
import com.retrevni.app.ui.ChangeKind
import com.retrevni.app.ui.LegalDocument
import com.retrevni.app.ui.theme.StudioColors

private sealed interface SettingsSubPage {
    data object Root : SettingsSubPage
    data object Changelog : SettingsSubPage
    data class Legal(val document: LegalDocument) : SettingsSubPage
}

@Composable
fun SettingsUpdateDialog(
    currentVersion: String,
    preferences: UserPreferences,
    onToggleStripExif: (Boolean) -> Unit,
    onToggleAutoDeleteOriginal: (Boolean) -> Unit,
    onChooseOutputFolder: () -> Unit,
    onResetOutputFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    var subPage by remember { mutableStateOf<SettingsSubPage>(SettingsSubPage.Root) }
    val subPageEase = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }

    BackHandler {
        if (subPage != SettingsSubPage.Root) {
            subPage = SettingsSubPage.Root
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
    ) {
        LightThemeDotBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            AnimatedContent(
                targetState = subPage,
                transitionSpec = {
                    val forward = targetState != SettingsSubPage.Root
                    (slideInHorizontally(
                        spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { fullWidth ->
                        if (forward) fullWidth / 6 else -fullWidth / 6
                    } + scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = subPageEase)) + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(tween(190, easing = subPageEase)) { fullWidth ->
                                if (forward) -fullWidth / 6 else fullWidth / 6
                            } + scaleOut(targetScale = 0.96f) + fadeOut(tween(150))
                        )
                },
                label = "settings_subpage_transition",
                modifier = Modifier.fillMaxSize()
            ) { page ->
                Column(modifier = Modifier.fillMaxSize()) {
                    when (page) {
                        SettingsSubPage.Root -> {
                            SettingsTopBar(
                                title = "Settings",
                                backEnabled = true,
                                onBack = onDismiss
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Section 1: Output (Strip EXIF + Choose Output Folder)
                                SettingsSectionCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Strip EXIF Metadata",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = StudioColors.TextPrimary
                                        )
                                        Switch(
                                            checked = preferences.stripExifMetadata,
                                            onCheckedChange = onToggleStripExif,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = StudioColors.AccentBlue,
                                                uncheckedThumbColor = StudioColors.TextSecondary,
                                                uncheckedTrackColor = StudioColors.SurfaceElevated,
                                                uncheckedBorderColor = StudioColors.Border
                                            )
                                        )
                                    }

                                    HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Auto-Delete Original",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = StudioColors.TextPrimary
                                        )
                                        Switch(
                                            checked = preferences.autoDeleteOriginal,
                                            onCheckedChange = onToggleAutoDeleteOriginal,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = StudioColors.AccentBlue,
                                                uncheckedThumbColor = StudioColors.TextSecondary,
                                                uncheckedTrackColor = StudioColors.SurfaceElevated,
                                                uncheckedBorderColor = StudioColors.Border
                                            )
                                        )
                                    }

                                    HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)

                                    SettingsNavigationRow(
                                        title = "Output Folder",
                                        trailingValue = preferences.outputFolderDisplayName,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = PhosphorIcons.Regular.Folder,
                                                contentDescription = null,
                                                tint = StudioColors.TextPrimary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        },
                                        onClick = onChooseOutputFolder
                                    )

                                    if (preferences.outputTreeUri != null) {
                                        HorizontalDivider(thickness = 1.dp, color = StudioColors.Border)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(onClick = onResetOutputFolder) {
                                                Text(
                                                    text = "Reset to Pictures/Retrevni",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = StudioColors.AccentBlueSoft
                                                )
                                            }
                                        }
                                    }
                                }

                                // Section 2: Changelog
                                SettingsSectionCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                                    SettingsNavigationRow(
                                        title = "Changelog",
                                        trailingValue = null,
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

                                // Section 3: Legal
                                SettingsSectionCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                                    AppHistoryAndLegal.legalDocuments.forEachIndexed { index, doc ->
                                        SettingsNavigationRow(
                                            title = doc.title,
                                            trailingValue = null,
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

                                Spacer(modifier = Modifier.height(16.dp))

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
                            SettingsTopBar(
                                title = "Changelog",
                                backEnabled = true,
                                onBack = { subPage = SettingsSubPage.Root }
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            SettingsTopBar(
                                title = page.document.title,
                                backEnabled = true,
                                onBack = { subPage = SettingsSubPage.Root }
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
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
}

@Composable
private fun SettingsTopBar(
    title: String,
    backEnabled: Boolean,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InteractiveIconButton(
            icon = PhosphorIcons.Regular.ArrowLeft,
            contentDescription = "Back",
            enabled = backEnabled,
            nudgeXOnPressPx = -6f,
            onClick = onBack
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = StudioColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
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
private fun SettingsNavigationRow(
    title: String,
    trailingValue: String?,
    leadingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val isPressed by rowInteraction.collectIsPressedAsState()
    val caretShift by animateFloatAsState(
        targetValue = if (isPressed) 8f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "settings_row_caret"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(rowInteraction, pressedScale = 0.965f)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            )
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
        if (trailingValue != null) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = PhosphorIcons.Regular.CaretRight,
            contentDescription = null,
            tint = StudioColors.TextSecondary,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    translationX = caretShift
                }
        )
    }
}
