package com.retrevni.app

import android.Manifest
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.retrevni.app.ui.StudioScreen
import com.retrevni.app.ui.StudioViewModel
import com.retrevni.app.ui.theme.RetrevniTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            RetrevniTheme {
                val studioViewModel: StudioViewModel = viewModel()
                val uiState by studioViewModel.uiState.collectAsState()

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

                // Android 11+ MediaStore delete consent launcher for older photos not owned by this install
                val mediaDeleteConsentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) {
                    studioViewModel.refreshAlbumPhotos()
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

                // Legacy storage write permission only required on Android 8–9 (API 26–28).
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

                // Handles "Install unknown apps" permission return flow on Android 8+.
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
                    onRequestPhotoAccess = {
                        photoAccessLauncher.launch(requiredPhotoPermissions())
                    },
                    onRefreshDevicePhotos = {
                        studioViewModel.refreshDevicePhotos()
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
                    onRefreshAlbum = {
                        studioViewModel.refreshAlbumPhotos()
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
                    onToggleInvert = { id -> studioViewModel.toggleInvert(id) },
                    onTogglePhotoSelection = { id -> studioViewModel.togglePhotoSelection(id) },
                    onInvertAllRemaining = { studioViewModel.invertAllRemaining() },
                    onUndoSelectedInverted = { studioViewModel.undoSelectedInverted() },
                    onSaveSingle = { id -> runWithSavePermission { studioViewModel.saveSingle(id) } },
                    onSaveSelected = { runWithSavePermission { studioViewModel.saveSelectedInverted() } },
                    onRemovePhoto = { id -> studioViewModel.removePhoto(id) },
                    onClearAll = { studioViewModel.clearAll() },
                    onInspectPhoto = { id -> studioViewModel.openInspect(id) },
                    onDismissBanner = { studioViewModel.dismissBanner() },
                    onOpenSettings = { studioViewModel.openSettings() },
                    onCloseSettings = { studioViewModel.closeSettings() },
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
}
