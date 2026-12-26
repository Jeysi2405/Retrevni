package com.retrevni.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.Check
import com.adamglin.phosphoricons.fill.FlipHorizontal
import com.adamglin.phosphoricons.fill.FlipVertical
import com.adamglin.phosphoricons.fill.Images
import com.adamglin.phosphoricons.regular.ArrowArcLeft
import com.adamglin.phosphoricons.regular.ArrowArcRight
import com.adamglin.phosphoricons.regular.ArrowClockwise
import com.adamglin.phosphoricons.regular.ArrowCounterClockwise
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.ArrowsOutSimple
import com.adamglin.phosphoricons.regular.Camera
import com.adamglin.phosphoricons.regular.DotsThreeVertical
import com.adamglin.phosphoricons.regular.DownloadSimple
import com.adamglin.phosphoricons.regular.FlipHorizontal
import com.adamglin.phosphoricons.regular.FlipVertical
import com.adamglin.phosphoricons.regular.GearSix
import com.adamglin.phosphoricons.regular.Images
import com.adamglin.phosphoricons.regular.Moon
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.ShareNetwork
import com.adamglin.phosphoricons.regular.SplitHorizontal
import com.adamglin.phosphoricons.regular.Sun
import com.adamglin.phosphoricons.regular.X
import com.retrevni.app.engine.JpegTransformOp
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.ThemeMode
import com.retrevni.app.ui.components.AnimatedRollingCounter
import com.retrevni.app.ui.components.AnimatedSaveButton
import com.retrevni.app.ui.components.FlipCardPhoto
import com.retrevni.app.ui.components.InAppPhotoPickerDialog
import com.retrevni.app.ui.components.InteractiveIconButton
import com.retrevni.app.ui.components.LightningProgressBar
import com.retrevni.app.ui.components.OutlinedThreeDotButton
import com.retrevni.app.ui.components.PhotoInfoSheetOverlay
import com.retrevni.app.ui.components.RetrevniAlbumOverlay
import com.retrevni.app.ui.components.SaveConfettiOverlay
import com.retrevni.app.ui.components.SettingsUpdateDialog
import com.retrevni.app.ui.components.StudioMotion
import com.retrevni.app.ui.components.springPressScale
import com.retrevni.app.ui.components.staggeredPopEntrance
import com.retrevni.app.ui.theme.LocalStudioColors
import com.retrevni.app.ui.theme.StudioColors
import java.io.File

private val SnappyEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private enum class RootStage {
    HOME,
    SINGLE,
    BATCH,
}

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    currentVersionName: String,
    hasFullPhotoAccess: Boolean,
    hasAnyPhotoAccess: Boolean,
    onPickPhotos: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRequestPhotoAccess: () -> Unit,
    onConfirmPickedPhotos: (List<Uri>) -> Unit,
    onClosePhotoPicker: () -> Unit,
    onOpenAlbum: () -> Unit,
    onCloseAlbum: () -> Unit,
    onMarkRestoredConsumed: () -> Unit,
    onShareAlbumPhotos: (List<DevicePhoto>) -> Unit,
    onEditAlbumPhotos: (List<DevicePhoto>) -> Unit,
    onSaveAlbumPhotos: (List<DevicePhoto>) -> Unit,
    onDeleteAlbumPhotosToBin: (List<DevicePhoto>) -> Unit,
    onRestoreFromBin: (Set<String>) -> Unit,
    onDeletePermanentlyFromBin: (Set<String>) -> Unit,
    onEmptyBin: () -> Unit,
    onToggleFavoritePhotos: (List<DevicePhoto>) -> Unit,
    onOpenPhotoInfo: (Uri) -> Unit,
    onClosePhotoInfo: () -> Unit,
    onApplyTransform: (Long, JpegTransformOp) -> Unit,
    onUndoTransform: (Long) -> Unit,
    onRedoTransform: (Long) -> Unit,
    onResetTransform: (Long) -> Unit,
    onToggleInvert: (Long) -> Unit,
    onTogglePhotoSelection: (Long) -> Unit,
    onApplyBatchTransform: (JpegTransformOp) -> Unit,
    onInvertAllRemaining: () -> Unit,
    onUndoSelectedInverted: () -> Unit,
    onSaveSingle: (Long) -> Unit,
    onSaveSelected: () -> Unit,
    onShareSavedUris: (List<Uri>) -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onClearAll: () -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleStripExif: (Boolean) -> Unit,
    onToggleAutoDeleteOriginal: (Boolean) -> Unit,
    onChooseOutputFolder: () -> Unit,
    onResetOutputFolder: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallApk: (File) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    val rootStage = when {
        uiState.photos.isEmpty() -> RootStage.HOME
        uiState.photos.size == 1 -> RootStage.SINGLE
        else -> RootStage.BATCH
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = StudioColors.Background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = rootStage,
                transitionSpec = {
                    val enteringStudio = targetState != RootStage.HOME && initialState == RootStage.HOME
                    val yOffset = if (enteringStudio) 32 else -32
                    (fadeIn(tween(260, easing = StudioMotion.ScreenEase)) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec = tween(260, easing = StudioMotion.ScreenEase)
                        ) +
                        slideInVertically(
                            tween(260, easing = StudioMotion.ScreenEase)
                        ) { yOffset })
                        .togetherWith(
                            fadeOut(tween(180, easing = StudioMotion.ExitEase)) +
                                scaleOut(targetScale = 0.98f, animationSpec = tween(180))
                        )
                },
                label = "root_stage_transition",
                modifier = Modifier.fillMaxSize()
            ) { stage ->
                when (stage) {
                    RootStage.HOME -> {
                        EmptyStudioHome(
                            updateState = uiState.updateState,
                            albumCount = uiState.albumPhotos.size,
                            hasTrashedPhotos = uiState.trashedPhotos.isNotEmpty(),
                            onSelectThemeMode = onSelectThemeMode,
                            onPickPhotos = onPickPhotos,
                            onOpenAlbum = onOpenAlbum,
                            onCaptureCamera = onCaptureCamera,
                            onOpenSettings = onOpenSettings,
                            onCheckUpdates = onCheckUpdates,
                            onDownloadUpdate = onDownloadUpdate,
                            onInstallApk = onInstallApk
                        )
                    }
                    RootStage.SINGLE -> {
                        val photo = uiState.photos.firstOrNull()
                        if (photo != null) {
                            SinglePhotoStudio(
                                photo = photo,
                                bannerMessage = uiState.bannerMessage,
                                isBannerError = uiState.isBannerError,
                                onBack = onClearAll,
                                onPickMore = onPickPhotos,
                                onOpenAlbum = onOpenAlbum,
                                onOpenSettings = onOpenSettings,
                                onOpenPhotoInfo = { onOpenPhotoInfo(photo.uri) },
                                onApplyTransform = { op ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onApplyTransform(photo.id, op)
                                },
                                onUndo = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUndoTransform(photo.id)
                                },
                                onRedo = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRedoTransform(photo.id)
                                },
                                onReset = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResetTransform(photo.id)
                                },
                                onSave = { onSaveSingle(photo.id) },
                                onShareSaved = { uri -> onShareSavedUris(listOf(uri)) },
                                onDismissBanner = onDismissBanner
                            )
                        }
                    }
                    RootStage.BATCH -> {
                        BatchPhotoStudio(
                            uiState = uiState,
                            onBack = onClearAll,
                            onPickMore = onPickPhotos,
                            onOpenAlbum = onOpenAlbum,
                            onOpenSettings = onOpenSettings,
                            onTileClick = { photo ->
                                if (uiState.invertedCount > 1 && photo.isInverted) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePhotoSelection(photo.id)
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleInvert(photo.id)
                                }
                            },
                            onUndoSingle = { id ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onResetTransform(id)
                            },
                            onApplyBatchTransform = { op ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onApplyBatchTransform(op)
                            },
                            onInvertAll = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onInvertAllRemaining()
                            },
                            onUndoSelected = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUndoSelectedInverted()
                            },
                            onSaveSelected = onSaveSelected,
                            onShareSaved = onShareSavedUris,
                            onRemovePhoto = onRemovePhoto,
                            onInspectPhoto = onInspectPhoto,
                            onDismissBanner = onDismissBanner
                        )
                    }
                }
            }

            val inspected = uiState.inspectedPhotoId?.let { id ->
                uiState.photos.firstOrNull { it.id == id }
            }
            AnimatedVisibility(
                visible = inspected != null,
                enter = fadeIn(tween(240, easing = StudioMotion.ScreenEase)) +
                    scaleIn(initialScale = 0.95f, animationSpec = tween(260, easing = StudioMotion.ScreenEase)),
                exit = fadeOut(tween(170, easing = StudioMotion.ExitEase)) +
                    scaleOut(targetScale = 0.96f, animationSpec = tween(170))
            ) {
                if (inspected != null) {
                    InspectPhotoOverlay(
                        photo = inspected,
                        onDismiss = { onInspectPhoto(null) },
                        onOpenPhotoInfo = { onOpenPhotoInfo(inspected.uri) },
                        onApplyTransform = { op ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onApplyTransform(inspected.id, op)
                        },
                        onUndo = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUndoTransform(inspected.id)
                        },
                        onRedo = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRedoTransform(inspected.id)
                        },
                        onReset = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetTransform(inspected.id)
                        },
                        onSave = { onSaveSingle(inspected.id) },
                        onShareSaved = { uri -> onShareSavedUris(listOf(uri)) }
                    )
                }
            }

            AnimatedVisibility(
                visible = uiState.isPhotoPickerOpen,
                enter = slideInVertically(tween(280, easing = StudioMotion.ScreenEase)) { it / 8 } +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = StudioMotion.ScreenEase)) +
                    fadeIn(tween(220, easing = StudioMotion.ScreenEase)),
                exit = slideOutVertically(tween(200, easing = StudioMotion.ExitEase)) { it / 10 } +
                    fadeOut(tween(170))
            ) {
                InAppPhotoPickerDialog(
                    devicePhotos = uiState.devicePhotos,
                    isLoading = uiState.isLoadingDevicePhotos,
                    hasFullAccess = hasFullPhotoAccess,
                    hasAnyAccess = hasAnyPhotoAccess,
                    onRequestAccess = onRequestPhotoAccess,
                    onConfirmSelection = onConfirmPickedPhotos,
                    onDismiss = onClosePhotoPicker
                )
            }

            AnimatedVisibility(
                visible = uiState.isAlbumOpen,
                enter = slideInVertically(tween(280, easing = StudioMotion.ScreenEase)) { it / 8 } +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = StudioMotion.ScreenEase)) +
                    fadeIn(tween(220, easing = StudioMotion.ScreenEase)),
                exit = slideOutVertically(tween(200, easing = StudioMotion.ExitEase)) { it / 10 } +
                    fadeOut(tween(170))
            ) {
                RetrevniAlbumOverlay(
                    albumTitle = uiState.preferences.albumTitle,
                    albumPhotos = uiState.albumPhotos,
                    trashedPhotos = uiState.trashedPhotos,
                    favoritePhotoKeys = uiState.preferences.favoritePhotoKeys,
                    isLoading = uiState.isLoadingAlbum,
                    albumBanner = uiState.albumBanner,
                    recentlyRestoredUris = uiState.recentlyRestoredUris,
                    recentlyRestoredNames = uiState.recentlyRestoredNames,
                    onRestoredAnimationDone = onMarkRestoredConsumed,
                    onToggleFavoritePhotos = onToggleFavoritePhotos,
                    onOpenPhotoInfo = onOpenPhotoInfo,
                    onSharePhotos = onShareAlbumPhotos,
                    onEditPhotos = onEditAlbumPhotos,
                    onSavePhotos = onSaveAlbumPhotos,
                    onDeletePhotosToBin = onDeleteAlbumPhotosToBin,
                    onRestoreFromBin = onRestoreFromBin,
                    onDeletePermanently = onDeletePermanentlyFromBin,
                    onEmptyBin = onEmptyBin,
                    onDismiss = onCloseAlbum
                )
            }

            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = slideInVertically(tween(280, easing = StudioMotion.ScreenEase)) { it / 8 } +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(280, easing = StudioMotion.ScreenEase)) +
                    fadeIn(tween(220, easing = StudioMotion.ScreenEase)),
                exit = slideOutVertically(tween(200, easing = StudioMotion.ExitEase)) { it / 10 } +
                    fadeOut(tween(170))
            ) {
                SettingsUpdateDialog(
                    currentVersion = currentVersionName,
                    preferences = uiState.preferences,
                    onToggleStripExif = onToggleStripExif,
                    onToggleAutoDeleteOriginal = onToggleAutoDeleteOriginal,
                    onChooseOutputFolder = onChooseOutputFolder,
                    onResetOutputFolder = onResetOutputFolder,
                    onDismiss = onCloseSettings
                )
            }

            PhotoInfoSheetOverlay(
                visible = uiState.isPhotoInfoOpen,
                details = uiState.photoInfoDetails,
                isLoading = uiState.isLoadingPhotoInfo,
                stripExifEnabled = uiState.preferences.stripExifMetadata,
                onDismiss = onClosePhotoInfo
            )

            SaveConfettiOverlay(triggerToken = uiState.confettiToken)
        }
    }
}

@Composable
private fun EmptyStudioHome(
    updateState: UpdateUiState,
    albumCount: Int,
    hasTrashedPhotos: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onPickPhotos: () -> Unit,
    onOpenAlbum: () -> Unit,
    onCaptureCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallApk: (File) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = LocalStudioColors.current.isDark

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Retrevni",
                style = MaterialTheme.typography.titleLarge,
                color = StudioColors.TextPrimary,
                fontSize = 20.sp,
                modifier = Modifier.staggeredPopEntrance(delayMillis = 0, slideOffsetPx = 14f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val themeInteraction = remember { MutableInteractionSource() }
                val themePressed by themeInteraction.collectIsPressedAsState()
                val themeScale by animateFloatAsState(
                    targetValue = if (themePressed) 0.86f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "home_theme_scale"
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = themeScale
                            scaleY = themeScale
                        }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = themeInteraction,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectThemeMode(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isDark,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.65f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )).togetherWith(fadeOut(tween(130)) + scaleOut(targetScale = 0.65f))
                        },
                        label = "home_theme_toggle_icon"
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) PhosphorIcons.Regular.Moon else PhosphorIcons.Regular.Sun,
                            contentDescription = if (dark) "Switch to Light Mode" else "Switch to Dark Mode",
                            tint = StudioColors.TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                InteractiveIconButton(
                    icon = PhosphorIcons.Regular.GearSix,
                    contentDescription = "Settings",
                    tint = StudioColors.TextSecondary,
                    iconSize = 21.dp,
                    buttonSize = 40.dp,
                    outlined = false,
                    rotateOnClickDegrees = 60f,
                    onClick = onOpenSettings
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val pickInteraction = remember { MutableInteractionSource() }
            val pickPressed by pickInteraction.collectIsPressedAsState()
            val pickIconScale by animateFloatAsState(
                targetValue = if (pickPressed) 1.15f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "home_pick_icon_scale"
            )

            Button(
                onClick = onPickPhotos,
                interactionSource = pickInteraction,
                shape = CircleShape,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.PrimaryButtonBg,
                    contentColor = StudioColors.PrimaryButtonFg
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .staggeredPopEntrance(delayMillis = 40, slideOffsetPx = 22f)
                    .springPressScale(pickInteraction, pressedScale = 0.94f)
            ) {
                Icon(
                    imageVector = PhosphorIcons.Fill.Images,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = pickIconScale
                            scaleY = pickIconScale
                        }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Select Photos",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 16.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeQuickTile(
                    icon = PhosphorIcons.Regular.Images,
                    label = "Albums",
                    countValue = if (albumCount > 0) albumCount else null,
                    countSuffix = if (albumCount == 1) " Photo" else " Photos",
                    showBadgeDot = hasTrashedPhotos,
                    delayMillis = 90,
                    onClick = onOpenAlbum,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = PhosphorIcons.Regular.Camera,
                    label = "Camera",
                    delayMillis = 140,
                    onClick = onCaptureCamera,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        HomeBottomUpdateButton(
            updateState = updateState,
            onCheckUpdates = onCheckUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onInstallApk = onInstallApk,
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun HomeQuickTile(
    icon: ImageVector,
    label: String,
    delayMillis: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    countValue: Int? = null,
    countSuffix: String = "",
    showBadgeDot: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "home_tile_icon_scale"
    )
    val tileShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .height(92.dp)
            .staggeredPopEntrance(delayMillis = delayMillis, slideOffsetPx = 22f)
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .clip(tileShape)
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, tileShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(StudioColors.AccentBlue)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = StudioColors.TextPrimary,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = StudioColors.TextPrimary
            )
            if (countValue != null) {
                Spacer(modifier = Modifier.height(1.dp))
                AnimatedRollingCounter(
                    count = countValue,
                    suffix = countSuffix,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun HomeBottomUpdateButton(
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallApk: (File) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "home_update_icon_scale"
    )

    if (updateState is UpdateUiState.Downloading) {
        val percent = (updateState.progress * 100).toInt().coerceIn(0, 100)
        Column(
            modifier = modifier.fillMaxWidth(0.76f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LightningProgressBar(progress = updateState.progress)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = PhosphorIcons.Regular.DownloadSimple,
                    contentDescription = null,
                    tint = StudioColors.AccentBlueSoft,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Downloading $percent%",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioColors.AccentBlueSoft
                )
            }
        }
        return
    }

    val isChecking = updateState is UpdateUiState.Checking
    val label = when (updateState) {
        UpdateUiState.Idle -> "Check for Updates"
        UpdateUiState.Checking -> "Checking..."
        is UpdateUiState.UpToDate -> "Up to date"
        is UpdateUiState.UpdateAvailable -> "Update v${updateState.release.versionName}"
        is UpdateUiState.ReadyToInstall -> "Install v${updateState.release.versionName}"
        is UpdateUiState.Error -> updateState.message
        is UpdateUiState.Downloading -> ""
    }
    val tint = when (updateState) {
        is UpdateUiState.UpdateAvailable, is UpdateUiState.ReadyToInstall -> StudioColors.AccentBlueSoft
        is UpdateUiState.Error -> StudioColors.Danger
        else -> StudioColors.TextSecondary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .springPressScale(interactionSource, enabled = !isChecking, pressedScale = 0.92f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isChecking,
                onClick = {
                    when (updateState) {
                        is UpdateUiState.UpdateAvailable -> onDownloadUpdate()
                        is UpdateUiState.ReadyToInstall -> onInstallApk(updateState.apkFile)
                        else -> onCheckUpdates()
                    }
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (isChecking) {
            CircularProgressIndicator(
                color = StudioColors.TextSecondary,
                strokeWidth = 1.8.dp,
                modifier = Modifier.size(15.dp)
            )
        } else {
            Icon(
                imageVector = PhosphorIcons.Regular.DownloadSimple,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .size(17.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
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
    onOpenPhotoInfo: () -> Unit,
    onApplyTransform: (JpegTransformOp) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onShareSaved: (Uri) -> Unit,
    onDismissBanner: () -> Unit,
) {
    BackHandler(enabled = !photo.isSaving, onBack = onBack)
    var splitCompareEnabled by remember(photo.uri) { mutableStateOf(false) }
    var splitFraction by remember(photo.uri) { mutableFloatStateOf(0.5f) }

    if (!photo.isInverted && splitCompareEnabled) {
        splitCompareEnabled = false
        splitFraction = 0.5f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InteractiveIconButton(
                icon = PhosphorIcons.Regular.ArrowLeft,
                contentDescription = "Back",
                enabled = !photo.isSaving,
                nudgeXOnPressPx = -6f,
                onClick = onBack
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AnimatedVisibility(
                    visible = photo.canUndo || photo.canRedo,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.90f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        InteractiveIconButton(
                            icon = PhosphorIcons.Regular.ArrowArcLeft,
                            contentDescription = "Undo",
                            enabled = photo.canUndo && !photo.isSaving,
                            iconSize = 20.dp,
                            buttonSize = 38.dp,
                            onClick = onUndo
                        )
                        InteractiveIconButton(
                            icon = PhosphorIcons.Regular.ArrowArcRight,
                            contentDescription = "Redo",
                            enabled = photo.canRedo && !photo.isSaving,
                            iconSize = 20.dp,
                            buttonSize = 38.dp,
                            onClick = onRedo
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }

                StudioOverflowMenu(
                    enabled = !photo.isSaving,
                    onPickMore = onPickMore,
                    onOpenAlbum = onOpenAlbum,
                    onOpenSettings = onOpenSettings
                )
            }
        }

        // Photo slightly elevated to leave generous breathing room for slider & 2-col tools below
        FittedPhotoStage(
            photo = photo,
            splitCompareEnabled = splitCompareEnabled,
            splitFraction = splitFraction,
            onSplitFractionChange = { splitFraction = it },
            onOpenPhotoInfo = onOpenPhotoInfo,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 2.dp, bottom = 6.dp)
        )

        if (isBannerError && bannerMessage != null) {
            StatusBanner(
                message = bannerMessage,
                isError = true,
                onDismiss = onDismissBanner
            )
        }

        // Dedicated Split Compare Slider directly below the photo
        AnimatedVisibility(
            visible = splitCompareEnabled && photo.isInverted,
            enter = fadeIn(tween(160)) + slideInVertically(tween(180, easing = SnappyEase)) { it / 3 },
            exit = fadeOut(tween(120))
        ) {
            SplitCompareSliderRow(
                fraction = splitFraction,
                onFractionChange = { splitFraction = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }

        // 2-column tools grid below the photo
        TwoColumnToolsGrid(
            isTransformed = photo.isInverted,
            splitCompareEnabled = splitCompareEnabled,
            enabled = !photo.isSaving,
            onFlipH = { onApplyTransform(JpegTransformOp.HFLIP) },
            onFlipV = { onApplyTransform(JpegTransformOp.VFLIP) },
            onRotate90 = { onApplyTransform(JpegTransformOp.ROT90) },
            onToggleSplit = {
                splitCompareEnabled = !splitCompareEnabled
                if (splitCompareEnabled) splitFraction = 0.5f
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 16.dp)
        ) {
            AnimatedContent(
                targetState = photo.isInverted,
                transitionSpec = {
                    (fadeIn(tween(170, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(190, easing = SnappyEase)))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                },
                label = "single_dock_action"
            ) { inverted ->
                if (!inverted) {
                    val invertInteraction = remember { MutableInteractionSource() }
                    val invertPressed by invertInteraction.collectIsPressedAsState()
                    val invertIconScale by animateFloatAsState(
                        targetValue = if (invertPressed) 1.20f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "single_invert_icon_pop"
                    )
                    Button(
                        onClick = { onApplyTransform(JpegTransformOp.HFLIP) },
                        interactionSource = invertInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.PrimaryButtonBg,
                            contentColor = StudioColors.PrimaryButtonFg
                        ),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .springPressScale(invertInteraction, pressedScale = 0.93f)
                    ) {
                        Icon(
                            imageVector = PhosphorIcons.Fill.FlipHorizontal,
                            contentDescription = null,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = invertIconScale
                                    scaleY = invertIconScale
                                }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Invert",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ResetPillButton(
                            enabled = !photo.isSaving,
                            onClick = onReset,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedSaveButton(
                            label = "Save",
                            enabled = true,
                            isSaving = photo.isSaving,
                            isSaved = photo.savedResult != null,
                            onClick = onSave,
                            modifier = Modifier.weight(1f)
                        )
                        val savedUri = photo.savedResult?.savedUri
                        AnimatedVisibility(
                            visible = savedUri != null && !photo.isSaving,
                            enter = fadeIn(tween(220, easing = StudioMotion.ScreenEase)) +
                                expandHorizontally(tween(240, easing = StudioMotion.ScreenEase)) +
                                scaleIn(initialScale = 0.86f, animationSpec = tween(220, easing = StudioMotion.ScreenEase)),
                            exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180))
                        ) {
                            QuickShareCircleButton(
                                enabled = savedUri != null && !photo.isSaving,
                                onClick = { savedUri?.let(onShareSaved) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitCompareSliderRow(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var wasSnappedCenter by remember { mutableStateOf(abs(fraction - 0.5f) < 0.015f) }
    val clamped = fraction.coerceIn(0.05f, 0.95f)
    val smoothFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "split_scrubber_smooth"
    )
    val percent = (clamped * 100f).roundToInt()

    fun updateWithCenterDetent(raw: Float) {
        val bounded = raw.coerceIn(0.05f, 0.95f)
        val inCenterZone = abs(bounded - 0.5f) <= 0.022f
        val snapped = if (inCenterZone) 0.5f else bounded
        if (inCenterZone && !wasSnappedCenter) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasSnappedCenter = inCenterZone
        onFractionChange(snapped)
    }

    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Before",
                style = MaterialTheme.typography.labelSmall,
                color = StudioColors.TextSecondary
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (percent == 50) StudioColors.AccentBlueSoft else StudioColors.TextPrimary
            )
            Text(
                text = "After",
                style = MaterialTheme.typography.labelSmall,
                color = StudioColors.AccentBlueSoft
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(CircleShape)
                .background(StudioColors.Surface)
                .border(1.dp, StudioColors.Border, CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        updateWithCenterDetent(offset.x / w)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        updateWithCenterDetent(change.position.x / w)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val thumbSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
            val usablePx = (trackW - thumbSizePx - 10f).coerceAtLeast(1f)
            val normalized = ((smoothFraction - 0.05f) / 0.90f).coerceIn(0f, 1f)
            val thumbX = (5f + usablePx * normalized).roundToInt()

            // Active blue fill segment
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothFraction)
                    .fillMaxHeight()
                    .background(StudioColors.AccentBlue.copy(alpha = 0.22f))
            )

            // Center 50% detent tick
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (percent == 50) StudioColors.AccentBlueSoft
                        else StudioColors.TextSecondary.copy(alpha = 0.40f)
                    )
            )

            // Sleek draggable pill thumb
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbX, 0) }
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(StudioColors.AccentBlue)
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun ResetPillButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var spinDegrees by remember { mutableFloatStateOf(0f) }
    val animatedSpin by animateFloatAsState(
        targetValue = spinDegrees,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "reset_icon_spin"
    )

    Button(
        onClick = {
            spinDegrees -= 360f
            onClick()
        },
        interactionSource = interactionSource,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = StudioColors.AccentBlue,
            contentColor = Color.White,
            disabledContainerColor = StudioColors.Surface,
            disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.45f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier
            .height(54.dp)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.92f)
    ) {
        Icon(
            imageVector = PhosphorIcons.Regular.ArrowCounterClockwise,
            contentDescription = null,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer {
                    rotationZ = animatedSpin
                }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Reset",
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun QuickShareCircleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quick_share_icon_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(54.dp)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.92f)
            .clip(CircleShape)
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = PhosphorIcons.Regular.ShareNetwork,
            contentDescription = "Share Saved Photo",
            tint = StudioColors.AccentBlueSoft,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}

private enum class ToolIconMotion {
    FLIP_V,
    ROTATE_90,
    FLIP_H,
    SPLIT_POP,
}

@Composable
private fun TwoColumnToolsGrid(
    isTransformed: Boolean,
    splitCompareEnabled: Boolean,
    enabled: Boolean,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onRotate90: () -> Unit,
    onToggleSplit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolGridButton(
                icon = PhosphorIcons.Regular.FlipVertical,
                label = "Flip V",
                active = false,
                enabled = enabled,
                iconMotion = ToolIconMotion.FLIP_V,
                onClick = onFlipV,
                modifier = Modifier.weight(1f)
            )
            ToolGridButton(
                icon = PhosphorIcons.Regular.ArrowClockwise,
                label = "Rotate",
                active = false,
                enabled = enabled,
                iconMotion = ToolIconMotion.ROTATE_90,
                onClick = onRotate90,
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = isTransformed,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.95f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolGridButton(
                    icon = PhosphorIcons.Regular.FlipHorizontal,
                    label = "Flip H",
                    active = false,
                    enabled = enabled,
                    iconMotion = ToolIconMotion.FLIP_H,
                    onClick = onFlipH,
                    modifier = Modifier.weight(1f)
                )
                ToolGridButton(
                    icon = PhosphorIcons.Regular.SplitHorizontal,
                    label = "Split",
                    active = splitCompareEnabled,
                    enabled = enabled,
                    iconMotion = ToolIconMotion.SPLIT_POP,
                    onClick = onToggleSplit,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ToolGridButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    iconMotion: ToolIconMotion,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var tapCount by remember { mutableStateOf(0) }

    val bg by animateColorAsState(
        targetValue = if (active) StudioColors.AccentBlue else StudioColors.Surface,
        animationSpec = tween(200),
        label = "tool_bg"
    )
    val border by animateColorAsState(
        targetValue = if (active) StudioColors.AccentBlue else StudioColors.Border,
        animationSpec = tween(200),
        label = "tool_border"
    )
    val fg by animateColorAsState(
        targetValue = if (active) Color.White else StudioColors.TextPrimary,
        animationSpec = tween(200),
        label = "tool_fg"
    )

    val rotZ by animateFloatAsState(
        targetValue = if (iconMotion == ToolIconMotion.ROTATE_90) tapCount * 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tool_rot_z"
    )
    val rotX by animateFloatAsState(
        targetValue = if (iconMotion == ToolIconMotion.FLIP_V) tapCount * 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tool_rot_x"
    )
    val rotY by animateFloatAsState(
        targetValue = if (iconMotion == ToolIconMotion.FLIP_H) tapCount * 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tool_rot_y"
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed && enabled -> 1.18f
            iconMotion == ToolIconMotion.SPLIT_POP && active -> 1.12f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tool_icon_scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(46.dp)
            .springPressScale(interactionSource, enabled = enabled, pressedScale = 0.91f)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    tapCount++
                    onClick()
                }
            )
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier
                .size(17.dp)
                .graphicsLayer {
                    rotationZ = rotZ
                    rotationX = rotX
                    rotationY = rotY
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = fg
        )
    }
}

/**
 * Exact photo-sized stage:
 * - Outside top-left: clean blue transform label ("Inverted", "Flipped V", "Rotated 90°", etc.) or muted "Original"
 * - Outside top-right: resolution only (live-updated on 90° rotate!)
 * - Inside top-right: file type badge ("JPG", "PNG", "WEBP") with respectable spacing
 * - Pinch-to-Zoom & Pan + Hold-to-Peek original + Split-Slider Before/After Loupe
 */
@Composable
private fun FittedPhotoStage(
    photo: PhotoItem,
    splitCompareEnabled: Boolean,
    splitFraction: Float,
    onSplitFractionChange: (Float) -> Unit,
    onOpenPhotoInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var fallbackAspectRatio by remember(photo.uri) { mutableFloatStateOf(3f / 4f) }
    var isPeekingOriginal by remember(photo.uri, photo.transform) { mutableStateOf(false) }

    val aspectRatio = remember(photo.effectiveWidth, photo.effectiveHeight, photo.transform, fallbackAspectRatio) {
        if (photo.effectiveWidth > 0 && photo.effectiveHeight > 0) {
            (photo.effectiveWidth.toFloat() / photo.effectiveHeight.toFloat()).coerceIn(0.25f, 4.0f)
        } else {
            val base = fallbackAspectRatio
            if (photo.transform.swapsDimensions) (1f / base).coerceIn(0.25f, 4.0f) else base
        }
    }

    val showingTransformed = photo.isInverted && !isPeekingOriginal
    val indicatorColor by animateColorAsState(
        targetValue = if (showingTransformed) StudioColors.AccentBlueSoft else StudioColors.TextSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "status_indicator_color"
    )
    val fileTypeLabel = photo.format?.extension?.uppercase()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        val headerReserve = 32.dp
        val availWidth = maxWidth
        val availHeight = (maxHeight - headerReserve).coerceAtLeast(80.dp)

        val containerRatio = if (availHeight.value > 0f) availWidth.value / availHeight.value else 1f
        val (photoW, photoH) = if (aspectRatio >= containerRatio) {
            availWidth to (availWidth / aspectRatio)
        } else {
            (availHeight * aspectRatio) to availHeight
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Row(
                modifier = Modifier
                    .width(photoW)
                    .padding(horizontal = 4.dp)
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showingTransformed) photo.transform.displayLabel else "Original",
                    style = MaterialTheme.typography.titleSmall,
                    color = indicatorColor,
                    fontWeight = FontWeight.SemiBold
                )

                photo.resolutionLabel?.let { resolution ->
                    Text(
                        text = resolution,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenPhotoInfo)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            FlipCardPhoto(
                uri = photo.uri,
                transformOp = photo.transform,
                peekOriginal = isPeekingOriginal,
                allowPeekOriginal = photo.isInverted && !splitCompareEnabled,
                onPeekOriginalChanged = { isPeekingOriginal = it },
                splitCompareEnabled = splitCompareEnabled,
                splitFraction = splitFraction,
                onSplitFractionChange = onSplitFractionChange,
                zoomEnabled = true,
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
                photo.dateTakenLabel?.let { dateTaken ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .clickable(onClick = onOpenPhotoInfo)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = dateTaken,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (fileTypeLabel != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = fileTypeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.SemiBold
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
    onTileClick: (PhotoItem) -> Unit,
    onUndoSingle: (Long) -> Unit,
    onApplyBatchTransform: (JpegTransformOp) -> Unit,
    onInvertAll: () -> Unit,
    onUndoSelected: () -> Unit,
    onSaveSelected: () -> Unit,
    onShareSaved: (List<Uri>) -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onInspectPhoto: (Long?) -> Unit,
    onDismissBanner: () -> Unit,
) {
    BackHandler(enabled = !uiState.isSavingAny, onBack = onBack)

    val multiInvertedMode = uiState.invertedCount > 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InteractiveIconButton(
                icon = PhosphorIcons.Regular.ArrowLeft,
                contentDescription = "Back",
                enabled = !uiState.isSavingAny,
                nudgeXOnPressPx = -6f,
                onClick = onBack
            )

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                AnimatedRollingCounter(
                    count = uiState.photos.size,
                    suffix = " Photos",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioColors.TextPrimary
                )
                if (multiInvertedMode) {
                    AnimatedRollingCounter(
                        count = uiState.selectedInvertedCount,
                        suffix = " / ${uiState.invertedCount} Selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                } else {
                    AnimatedRollingCounter(
                        count = uiState.invertedCount,
                        suffix = " Inverted",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                }
            }

            StudioOverflowMenu(
                enabled = !uiState.isSavingAny,
                onPickMore = onPickMore,
                onOpenAlbum = onOpenAlbum,
                onOpenSettings = onOpenSettings
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(uiState.photos, key = { it.id }) { photo ->
                BatchPhotoTile(
                    photo = photo,
                    showSelectionCheck = multiInvertedMode && photo.isInverted,
                    isBatchSaving = uiState.isSavingAny,
                    onClick = { onTileClick(photo) },
                    onUndo = { onUndoSingle(photo.id) },
                    onRemove = { onRemovePhoto(photo.id) },
                    onInspect = { onInspectPhoto(photo.id) }
                )
            }
        }

        uiState.batchSaveProgress?.let { progress ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saving",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                    AnimatedRollingCounter(
                        count = progress.completed,
                        suffix = " / ${progress.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioColors.AccentBlueSoft
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LightningProgressBar(
                    progress = if (progress.total > 0) progress.completed.toFloat() / progress.total else 0f
                )
            }
        }

        if (uiState.isBannerError && uiState.bannerMessage != null) {
            StatusBanner(
                message = uiState.bannerMessage,
                isError = true,
                onDismiss = onDismissBanner
            )
        }

        val selectedInverted = uiState.photos.filter { it.isInverted && it.isSelected }
        val allSelectedSaved = selectedInverted.isNotEmpty() && selectedInverted.all { it.savedResult != null }
        val savedBatchUris = selectedInverted.mapNotNull { it.savedResult?.savedUri }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Batch Mode Tool Bar: Flip V & Rotate across selected/all photos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolGridButton(
                    icon = PhosphorIcons.Regular.FlipVertical,
                    label = "Flip V",
                    active = false,
                    enabled = !uiState.isSavingAny,
                    iconMotion = ToolIconMotion.FLIP_V,
                    onClick = { onApplyBatchTransform(JpegTransformOp.VFLIP) },
                    modifier = Modifier.weight(1f)
                )
                ToolGridButton(
                    icon = PhosphorIcons.Regular.ArrowClockwise,
                    label = "Rotate",
                    active = false,
                    enabled = !uiState.isSavingAny,
                    iconMotion = ToolIconMotion.ROTATE_90,
                    onClick = { onApplyBatchTransform(JpegTransformOp.ROT90) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (multiInvertedMode) {
                val undoInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onUndoSelected,
                    interactionSource = undoInteraction,
                    enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StudioColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StudioColors.Surface,
                        contentColor = StudioColors.TextPrimary,
                        disabledContentColor = StudioColors.TextSecondary.copy(alpha = 0.4f)
                    ),
                    contentPadding = PaddingValues(vertical = 13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .springPressScale(
                            undoInteraction,
                            enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                            pressedScale = 0.93f
                        )
                ) {
                    Icon(
                        imageVector = PhosphorIcons.Regular.ArrowCounterClockwise,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.allInvertedSelected) {
                            "Undo All"
                        } else {
                            "Undo (${uiState.selectedInvertedCount})"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedSaveButton(
                        label = if (uiState.selectedInvertedCount > 0) {
                            "Save (${uiState.selectedInvertedCount})"
                        } else {
                            "Save"
                        },
                        enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                        isSaving = uiState.isSavingAny,
                        isSaved = allSelectedSaved,
                        onClick = onSaveSelected,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedVisibility(
                        visible = allSelectedSaved && savedBatchUris.isNotEmpty() && !uiState.isSavingAny,
                        enter = fadeIn(tween(220, easing = StudioMotion.ScreenEase)) +
                            expandHorizontally(tween(240, easing = StudioMotion.ScreenEase)) +
                            scaleIn(initialScale = 0.86f, animationSpec = tween(220, easing = StudioMotion.ScreenEase)),
                        exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180))
                    ) {
                        QuickShareCircleButton(
                            enabled = savedBatchUris.isNotEmpty() && !uiState.isSavingAny,
                            onClick = { onShareSaved(savedBatchUris) }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!uiState.allInverted) {
                        val invertAllInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onInvertAll,
                            interactionSource = invertAllInteraction,
                            enabled = !uiState.isSavingAny,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.PrimaryButtonBg,
                                contentColor = StudioColors.PrimaryButtonFg
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .springPressScale(invertAllInteraction, enabled = !uiState.isSavingAny, pressedScale = 0.93f)
                        ) {
                            Icon(
                                imageVector = PhosphorIcons.Fill.FlipHorizontal,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Invert All",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (uiState.invertedCount > 0) {
                        AnimatedSaveButton(
                            label = "Save (${uiState.selectedInvertedCount})",
                            enabled = uiState.selectedInvertedCount > 0 && !uiState.isSavingAny,
                            isSaving = uiState.isSavingAny,
                            isSaved = allSelectedSaved,
                            onClick = onSaveSelected,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedVisibility(
                            visible = allSelectedSaved && savedBatchUris.isNotEmpty() && !uiState.isSavingAny,
                            enter = fadeIn(tween(220, easing = StudioMotion.ScreenEase)) +
                                expandHorizontally(tween(240, easing = StudioMotion.ScreenEase)) +
                                scaleIn(initialScale = 0.86f, animationSpec = tween(220, easing = StudioMotion.ScreenEase)),
                            exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180))
                        ) {
                            QuickShareCircleButton(
                                enabled = savedBatchUris.isNotEmpty() && !uiState.isSavingAny,
                                onClick = { onShareSaved(savedBatchUris) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioOverflowMenu(
    enabled: Boolean,
    onPickMore: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedThreeDotButton(
            expanded = expanded,
            enabled = enabled,
            onClick = { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = StudioColors.SurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, StudioColors.Border)
        ) {
            DropdownMenuItem(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                text = { Text("Add Photos", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.Plus,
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                text = { Text("Album", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.Images,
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                text = { Text("Settings", style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextPrimary) },
                leadingIcon = {
                    Icon(
                        imageVector = PhosphorIcons.Regular.GearSix,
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
    showSelectionCheck: Boolean,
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
                width = if (photo.isInverted && photo.isSelected) 1.5.dp else 1.dp,
                color = if (photo.isInverted && photo.isSelected) StudioColors.AccentBlue else StudioColors.Border,
                shape = tileShape
            )
            .clickable(enabled = !isBatchSaving, onClick = onClick)
    ) {
        FlipCardPhoto(
            uri = photo.uri,
            transformOp = photo.transform,
            contentDescription = photo.displayName,
            contentScale = ContentScale.Crop,
            shape = tileShape,
            modifier = Modifier.fillMaxSize()
        ) {
            if (showSelectionCheck && !photo.isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                when {
                    photo.isSaving -> {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = StudioColors.AccentBlueSoft,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    showSelectionCheck -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (photo.isSelected) StudioColors.AccentBlue
                                        else Color.Black.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = 1.25.dp,
                                        color = if (photo.isSelected) StudioColors.AccentBlue
                                        else Color.White.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (photo.isSelected) {
                                    Icon(
                                        imageVector = PhosphorIcons.Fill.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            if (photo.savedResult != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(StudioColors.AccentBlue)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Saved",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    photo.savedResult != null -> {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioColors.AccentBlue)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Saved",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = photo.transform.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (photo.isInverted) StudioColors.AccentBlueSoft else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!isBatchSaving) {
                InteractiveIconButton(
                    icon = if (photo.isInverted) {
                        PhosphorIcons.Regular.ArrowCounterClockwise
                    } else {
                        PhosphorIcons.Regular.X
                    },
                    contentDescription = if (photo.isInverted) "Undo" else "Remove",
                    tint = Color.White,
                    iconSize = 18.dp,
                    buttonSize = 34.dp,
                    onClick = if (photo.isInverted) onUndo else onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                )
            }

            InteractiveIconButton(
                icon = PhosphorIcons.Regular.ArrowsOutSimple,
                contentDescription = "Inspect",
                tint = Color.White,
                iconSize = 18.dp,
                buttonSize = 34.dp,
                onClick = onInspect,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            )
        }
    }
}

@Composable
private fun InspectPhotoOverlay(
    photo: PhotoItem,
    onDismiss: () -> Unit,
    onOpenPhotoInfo: () -> Unit,
    onApplyTransform: (JpegTransformOp) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onShareSaved: (Uri) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var splitCompareEnabled by remember(photo.uri) { mutableStateOf(false) }
    var splitFraction by remember(photo.uri) { mutableFloatStateOf(0.5f) }
    if (!photo.isInverted && splitCompareEnabled) {
        splitCompareEnabled = false
        splitFraction = 0.5f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InteractiveIconButton(
                    icon = PhosphorIcons.Regular.ArrowLeft,
                    contentDescription = "Back",
                    nudgeXOnPressPx = -6f,
                    onClick = onDismiss
                )

                AnimatedVisibility(
                    visible = photo.canUndo || photo.canRedo,
                    enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.90f),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.90f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        InteractiveIconButton(
                            icon = PhosphorIcons.Regular.ArrowArcLeft,
                            contentDescription = "Undo",
                            enabled = photo.canUndo && !photo.isSaving,
                            iconSize = 20.dp,
                            buttonSize = 38.dp,
                            onClick = onUndo
                        )
                        InteractiveIconButton(
                            icon = PhosphorIcons.Regular.ArrowArcRight,
                            contentDescription = "Redo",
                            enabled = photo.canRedo && !photo.isSaving,
                            iconSize = 20.dp,
                            buttonSize = 38.dp,
                            onClick = onRedo
                        )
                    }
                }
            }

            FittedPhotoStage(
                photo = photo,
                splitCompareEnabled = splitCompareEnabled,
                splitFraction = splitFraction,
                onSplitFractionChange = { splitFraction = it },
                onOpenPhotoInfo = onOpenPhotoInfo,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 2.dp, bottom = 6.dp)
            )

            AnimatedVisibility(
                visible = splitCompareEnabled && photo.isInverted,
                enter = fadeIn(tween(160)) + slideInVertically(tween(180, easing = SnappyEase)) { it / 3 },
                exit = fadeOut(tween(120))
            ) {
                SplitCompareSliderRow(
                    fraction = splitFraction,
                    onFractionChange = { splitFraction = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp)
                )
            }

            TwoColumnToolsGrid(
                isTransformed = photo.isInverted,
                splitCompareEnabled = splitCompareEnabled,
                enabled = !photo.isSaving,
                onFlipH = { onApplyTransform(JpegTransformOp.HFLIP) },
                onFlipV = { onApplyTransform(JpegTransformOp.VFLIP) },
                onRotate90 = { onApplyTransform(JpegTransformOp.ROT90) },
                onToggleSplit = {
                    splitCompareEnabled = !splitCompareEnabled
                    if (splitCompareEnabled) splitFraction = 0.5f
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                AnimatedContent(
                    targetState = photo.isInverted,
                    transitionSpec = {
                        (fadeIn(tween(170, easing = SnappyEase)) + scaleIn(initialScale = 0.96f, animationSpec = tween(190)))
                            .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                    },
                    label = "inspect_dock_action"
                ) { inverted ->
                    if (!inverted) {
                        val inspectInvertInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onApplyTransform(JpegTransformOp.HFLIP) },
                            interactionSource = inspectInvertInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.PrimaryButtonBg,
                                contentColor = StudioColors.PrimaryButtonFg
                            ),
                            contentPadding = PaddingValues(vertical = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .springPressScale(inspectInvertInteraction, pressedScale = 0.93f)
                        ) {
                            Icon(PhosphorIcons.Fill.FlipHorizontal, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Invert", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ResetPillButton(
                                enabled = !photo.isSaving,
                                onClick = onReset,
                                modifier = Modifier.weight(1f)
                            )
                            AnimatedSaveButton(
                                label = "Save",
                                enabled = true,
                                isSaving = photo.isSaving,
                                isSaved = photo.savedResult != null,
                                onClick = onSave,
                                modifier = Modifier.weight(1f)
                            )
                            val savedUri = photo.savedResult?.savedUri
                            AnimatedVisibility(
                                visible = savedUri != null && !photo.isSaving,
                                enter = fadeIn(tween(220, easing = StudioMotion.ScreenEase)) +
                                    expandHorizontally(tween(240, easing = StudioMotion.ScreenEase)) +
                                    scaleIn(initialScale = 0.86f, animationSpec = tween(220, easing = StudioMotion.ScreenEase)),
                                exit = fadeOut(tween(150)) + shrinkHorizontally(tween(180))
                            ) {
                                QuickShareCircleButton(
                                    enabled = savedUri != null && !photo.isSaving,
                                    onClick = { savedUri?.let(onShareSaved) }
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
            val textColor = if (isError) StudioColors.Danger else StudioColors.TextPrimary
            val borderColor = if (isError) StudioColors.Danger.copy(alpha = 0.4f) else StudioColors.Border
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(CircleShape)
                    .background(StudioColors.Surface)
                    .border(1.dp, borderColor, CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = PhosphorIcons.Regular.X,
                    contentDescription = "Dismiss",
                    tint = StudioColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
