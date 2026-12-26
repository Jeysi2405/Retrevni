package com.retrevni.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.ThemeMode
import com.retrevni.app.ui.StudioScreen
import com.retrevni.app.ui.StudioViewModel
import com.retrevni.app.ui.theme.RetrevniTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val studioViewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        handleShareIntent(intent)

        setContent {
            val uiState by studioViewModel.uiState.collectAsState()
            val themeMode = uiState.preferences.themeMode
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep system status bar & navigation bar icons crisp in both Light and Dark mode.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            RetrevniTheme(themeMode = themeMode) {
                var permissionRefreshTick by remember { mutableIntStateOf(0) }

                fun hasFullPhotoAccess(): Boolean {
                    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.READ_MEDIA_IMAGES
                        ) == PackageManager.PERMISSION_GRANTED
                    } else {
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        ) == PackageManager.PERMISSION_GRANTED
                    }
                }

                fun hasAnyPhotoAccess(): Boolean {
                    if (hasFullPhotoAccess()) return true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        return ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                        ) == PackageManager.PERMISSION_GRANTED
                    }
                    return false
                }

                fun requiredPhotoPermissions(): Array<String> = when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                    )
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES
                    )
                    else -> arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    )
                }

                val photoAccessLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    permissionRefreshTick++
                    val granted = hasAnyPhotoAccess()
                    studioViewModel.openPhotoPicker(loadPhotos = granted)
                }

                // Real Android folder picker (SAF) so the user can choose where saved photos go
                val outputFolderPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    if (treeUri != null) {
                        runCatching {
                            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            contentResolver.takePersistableUriPermission(treeUri, flags)
                        }
                        studioViewModel.setOutputTreeUri(treeUri)
                    }
                }

                val mediaDeleteConsentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) {
                    studioViewModel.refreshAlbumPhotos()
                    if (hasAnyPhotoAccess()) {
                        studioViewModel.refreshDevicePhotos()
                    }
                }

                fun requestSystemMediaDelete(uris: List<Uri>) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
                        runCatching {
                            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
                            mediaDeleteConsentLauncher.launch(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        }
                    }
                }

                fun requestSystemMediaTrash(uris: List<Uri>) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
                        runCatching {
                            val pendingIntent = MediaStore.createTrashRequest(contentResolver, uris, true)
                            mediaDeleteConsentLauncher.launch(
                                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                            )
                        }
                    }
                }

                var pendingCameraCaptureUri by remember { mutableStateOf<Uri?>(null) }
                val cameraCaptureLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.TakePicture()
                ) { success ->
                    val capturedUri = pendingCameraCaptureUri
                    pendingCameraCaptureUri = null
                    if (success && capturedUri != null) {
                        studioViewModel.loadCapturedPhoto(capturedUri)
                    }
                }

                fun launchQuickCamera() {
                    runCatching {
                        val cameraDir = File(cacheDir, "camera").apply { mkdirs() }
                        val photoFile = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            photoFile
                        )
                        pendingCameraCaptureUri = uri
                        cameraCaptureLauncher.launch(uri)
                    }
                }

                var pendingSaveAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val action = pendingSaveAction
                    pendingSaveAction = null
                    if (granted) {
                        action?.invoke()
                    }
                }

                var pendingInstallApk by remember { mutableStateOf<File?>(null) }
                val installPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    val file = pendingInstallApk
                    pendingInstallApk = null
                    if (file != null && file.exists() && studioViewModel.updater.canRequestPackageInstalls()) {
                        startActivity(studioViewModel.updater.buildInstallApkIntent(file))
                    }
                }

                fun launchApkInstaller(apkFile: File) {
                    if (studioViewModel.updater.canRequestPackageInstalls()) {
                        startActivity(studioViewModel.updater.buildInstallApkIntent(apkFile))
                    } else {
                        pendingInstallApk = apkFile
                        installPermissionLauncher.launch(
                            studioViewModel.updater.buildInstallPermissionSettingsIntent()
                        )
                    }
                }

                fun runWithSavePermission(action: () -> Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        action()
                        return
                    }
                    val granted = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        action()
                    } else {
                        pendingSaveAction = action
                        legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }

                val fullAccess = remember(permissionRefreshTick) { hasFullPhotoAccess() }
                val anyAccess = remember(permissionRefreshTick) { hasAnyPhotoAccess() }

                StudioScreen(
                    uiState = uiState,
                    currentVersionName = studioViewModel.currentVersionName,
                    hasFullPhotoAccess = fullAccess,
                    hasAnyPhotoAccess = anyAccess,
                    onPickPhotos = {
                        if (hasAnyPhotoAccess()) {
                            studioViewModel.openPhotoPicker(loadPhotos = true)
                        } else {
                            photoAccessLauncher.launch(requiredPhotoPermissions())
                        }
                    },
                    onCaptureCamera = { launchQuickCamera() },
                    onRequestPhotoAccess = {
                        photoAccessLauncher.launch(requiredPhotoPermissions())
                    },
                    onConfirmPickedPhotos = { uris ->
                        studioViewModel.addPhotos(uris)
                        studioViewModel.closePhotoPicker()
                    },
                    onClosePhotoPicker = {
                        studioViewModel.closePhotoPicker()
                    },
                    onOpenAlbum = {
                        studioViewModel.openAlbum()
                    },
                    onCloseAlbum = {
                        studioViewModel.closeAlbum()
                    },
                    onMarkRestoredConsumed = {
                        studioViewModel.markRestoredAnimationConsumed()
                    },
                    onShareAlbumPhotos = { photos ->
                        sharePhotos(photos)
                    },
                    onEditAlbumPhotos = { photos ->
                        studioViewModel.editAlbumPhotos(photos)
                    },
                    onSaveAlbumPhotos = { photos ->
                        runWithSavePermission { studioViewModel.saveAlbumPhotosCopy(photos) }
                    },
                    onDeleteAlbumPhotosToBin = { photos ->
                        studioViewModel.deleteAlbumPhotosToBin(photos) { needConsent ->
                            requestSystemMediaDelete(needConsent)
                        }
                    },
                    onRestoreFromBin = { ids ->
                        runWithSavePermission { studioViewModel.restoreFromBin(ids) }
                    },
                    onDeletePermanentlyFromBin = { ids ->
                        studioViewModel.deletePermanentlyFromBin(ids)
                    },
                    onEmptyBin = {
                        studioViewModel.emptyRecycleBin()
                    },
                    onToggleFavoritePhotos = { photos ->
                        studioViewModel.toggleFavoritePhotos(photos)
                    },
                    onOpenPhotoInfo = { uri ->
                        studioViewModel.openPhotoInfo(uri)
                    },
                    onClosePhotoInfo = {
                        studioViewModel.closePhotoInfo()
                    },
                    onApplyTransform = { id, op -> studioViewModel.applyTransform(id, op) },
                    onUndoTransform = { id -> studioViewModel.undoTransform(id) },
                    onRedoTransform = { id -> studioViewModel.redoTransform(id) },
                    onResetTransform = { id -> studioViewModel.resetTransform(id) },
                    onToggleInvert = { id -> studioViewModel.toggleInvert(id) },
                    onTogglePhotoSelection = { id -> studioViewModel.togglePhotoSelection(id) },
                    onApplyBatchTransform = { op -> studioViewModel.applyTransformToBatch(op) },
                    onInvertAllRemaining = { studioViewModel.invertAllRemaining() },
                    onUndoSelectedInverted = { studioViewModel.undoSelectedInverted() },
                    onSaveSingle = { id ->
                        runWithSavePermission {
                            studioViewModel.saveSingle(id) { needTrash ->
                                requestSystemMediaTrash(needTrash)
                            }
                        }
                    },
                    onSaveSelected = {
                        runWithSavePermission {
                            studioViewModel.saveSelectedInverted { needTrash ->
                                requestSystemMediaTrash(needTrash)
                            }
                        }
                    },
                    onShareSavedUris = { uris -> shareUris(uris) },
                    onRemovePhoto = { id -> studioViewModel.removePhoto(id) },
                    onClearAll = { studioViewModel.clearAll() },
                    onInspectPhoto = { id -> studioViewModel.openInspect(id) },
                    onDismissBanner = { studioViewModel.dismissBanner() },
                    onOpenSettings = { studioViewModel.openSettings() },
                    onCloseSettings = { studioViewModel.closeSettings() },
                    onSelectThemeMode = { mode -> studioViewModel.setThemeMode(mode) },
                    onToggleStripExif = { strip -> studioViewModel.setStripExifMetadata(strip) },
                    onToggleAutoDeleteOriginal = { enabled -> studioViewModel.setAutoDeleteOriginal(enabled) },
                    onChooseOutputFolder = { outputFolderPickerLauncher.launch(null) },
                    onResetOutputFolder = { studioViewModel.resetOutputFolderToDefault() },
                    onCheckUpdates = { studioViewModel.checkForUpdates() },
                    onDownloadUpdate = {
                        studioViewModel.downloadUpdate { apkFile ->
                            launchApkInstaller(apkFile)
                        }
                    },
                    onInstallApk = { apkFile -> launchApkInstaller(apkFile) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (uri != null) {
                    studioViewModel.loadSharedPhotos(listOf(uri))
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                if (!uris.isNullOrEmpty()) {
                    studioViewModel.loadSharedPhotos(uris)
                }
            }
        }
    }

    private fun sharePhotos(photos: List<DevicePhoto>) {
        shareUris(photos.map { it.uri })
    }

    private fun shareUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val uriList = ArrayList<Uri>(uris)
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uriList)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        startActivity(Intent.createChooser(shareIntent, "Share"))
    }
}
