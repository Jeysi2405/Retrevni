package com.retrevni.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retrevni.app.BuildConfig
import com.retrevni.app.engine.DetectedImageFormat
import com.retrevni.app.engine.FlipSaveResult
import com.retrevni.app.engine.LosslessFlipEngine
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.GalleryMediaRepository
import com.retrevni.app.updater.GitHubAppUpdater
import com.retrevni.app.updater.ReleaseInfo
import com.retrevni.app.updater.VersionComparator
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val displayName: String = "photo",
    val width: Int = 0,
    val height: Int = 0,
    val format: DetectedImageFormat? = null,
    val isInverted: Boolean = false,
    val isSaving: Boolean = false,
    val savedResult: FlipSaveResult? = null,
    val errorMessage: String? = null,
) {
    val resolutionLabel: String?
        get() = if (width > 0 && height > 0) "${width} × ${height}" else null
}

data class BatchSaveProgress(
    val completed: Int,
    val total: Int,
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val latestVersion: String) : UpdateUiState
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateUiState
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

data class StudioUiState(
    val photos: List<PhotoItem> = emptyList(),
    val inspectedPhotoId: Long? = null,
    val batchSaveProgress: BatchSaveProgress? = null,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val isPhotoPickerOpen: Boolean = false,
    val devicePhotos: List<DevicePhoto> = emptyList(),
    val isLoadingDevicePhotos: Boolean = false,
    val isAlbumOpen: Boolean = false,
    val albumPhotos: List<DevicePhoto> = emptyList(),
    val isLoadingAlbum: Boolean = false,
    val saveCelebrationToken: Long = 0L,
) {
    val invertedCount: Int get() = photos.count { it.isInverted }
    val allInverted: Boolean get() = photos.isNotEmpty() && photos.all { it.isInverted }
    val isSavingAny: Boolean get() = batchSaveProgress != null || photos.any { it.isSaving }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = LosslessFlipEngine(application.applicationContext)
    private val galleryRepo = GalleryMediaRepository(application.applicationContext)
    val updater = GitHubAppUpdater(application.applicationContext)
    private val nextId = AtomicLong(1L)

    val currentVersionName: String = BuildConfig.VERSION_NAME

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return

        val newItems = uris.map { uri ->
            PhotoItem(
                id = nextId.getAndIncrement(),
                uri = uri
            )
        }

        _uiState.update { state ->
            state.copy(
                photos = state.photos + newItems,
                bannerMessage = null,
                isBannerError = false
            )
        }

        // Populate exact dimensions & format asynchronously without blocking UI.
        viewModelScope.launch {
            newItems.forEach { item ->
                launch {
                    val meta = runCatching { engine.inspectPhoto(item.uri) }.getOrNull()
                    if (meta != null) {
                        _uiState.update { state ->
                            state.copy(
                                photos = state.photos.map { existing ->
                                    if (existing.id == item.id) {
                                        existing.copy(
                                            displayName = meta.displayName,
                                            width = meta.width,
                                            height = meta.height,
                                            format = meta.format
                                        )
                                    } else {
                                        existing
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    fun toggleInvert(photoId: Long) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId) {
                        val nextInverted = !item.isInverted
                        item.copy(
                            isInverted = nextInverted,
                            savedResult = if (nextInverted) item.savedResult else null,
                            errorMessage = null
                        )
                    } else {
                        item
                    }
                },
                bannerMessage = null,
                isBannerError = false
            )
        }
    }

    fun toggleInvertAll() {
        val snapshot = _uiState.value.photos
        if (snapshot.isEmpty()) return

        val targetInverted = !snapshot.all { it.isInverted }
        val toChange = snapshot.filter { it.isInverted != targetInverted }
        if (toChange.isEmpty()) return

        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }

        viewModelScope.launch {
            // Cascade first 12 visible tiles smoothly, then snap the rest immediately
            // so even 500-photo batches finish flipping in under 400ms.
            val cascadeLimit = 12
            val cascaded = toChange.take(cascadeLimit)
            val restIds = toChange.drop(cascadeLimit).map { it.id }.toSet()

            cascaded.forEachIndexed { index, item ->
                if (index > 0) delay(55L)
                _uiState.update { state ->
                    state.copy(
                        photos = state.photos.map { current ->
                            if (current.id == item.id) {
                                current.copy(
                                    isInverted = targetInverted,
                                    savedResult = if (targetInverted) current.savedResult else null,
                                    errorMessage = null
                                )
                            } else {
                                current
                            }
                        }
                    )
                }
            }

            if (restIds.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(
                        photos = state.photos.map { current ->
                            if (current.id in restIds) {
                                current.copy(
                                    isInverted = targetInverted,
                                    savedResult = if (targetInverted) current.savedResult else null,
                                    errorMessage = null
                                )
                            } else {
                                current
                            }
                        }
                    )
                }
            }
        }
    }

    fun removePhoto(photoId: Long) {
        _uiState.update { state ->
            val updated = state.photos.filterNot { it.id == photoId }
            state.copy(
                photos = updated,
                inspectedPhotoId = if (state.inspectedPhotoId == photoId) null else state.inspectedPhotoId,
                bannerMessage = if (updated.isEmpty()) null else state.bannerMessage
            )
        }
    }

    fun clearAll() {
        if (_uiState.value.isSavingAny) return
        _uiState.update { state ->
            StudioUiState(
                isSettingsOpen = state.isSettingsOpen,
                updateState = state.updateState,
                isPhotoPickerOpen = state.isPhotoPickerOpen,
                devicePhotos = state.devicePhotos,
                isLoadingDevicePhotos = state.isLoadingDevicePhotos,
                isAlbumOpen = state.isAlbumOpen,
                albumPhotos = state.albumPhotos,
                isLoadingAlbum = state.isLoadingAlbum,
                saveCelebrationToken = state.saveCelebrationToken
            )
        }
    }

    fun openAlbum() {
        _uiState.update { it.copy(isAlbumOpen = true) }
        refreshAlbumPhotos()
    }

    fun closeAlbum() {
        _uiState.update { it.copy(isAlbumOpen = false) }
    }

    fun refreshAlbumPhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAlbum = true) }
            val loaded = runCatching { galleryRepo.loadRetrevniAlbumPhotos() }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    albumPhotos = loaded,
                    isLoadingAlbum = false
                )
            }
        }
    }

    fun openPhotoPicker(loadPhotos: Boolean) {
        _uiState.update { it.copy(isPhotoPickerOpen = true) }
        if (loadPhotos) {
            refreshDevicePhotos()
        }
    }

    fun closePhotoPicker() {
        _uiState.update { it.copy(isPhotoPickerOpen = false) }
    }

    fun refreshDevicePhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDevicePhotos = true) }
            val loaded = runCatching { galleryRepo.loadDevicePhotos() }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    devicePhotos = loaded,
                    isLoadingDevicePhotos = false
                )
            }
        }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
        val current = _uiState.value.updateState
        if (current is UpdateUiState.Idle || current is UpdateUiState.Error) {
            checkForUpdates()
        }
    }

    fun closeSettings() {
        if (_uiState.value.updateState is UpdateUiState.Downloading) return
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun checkForUpdates() {
        if (_uiState.value.updateState is UpdateUiState.Checking ||
            _uiState.value.updateState is UpdateUiState.Downloading
        ) return

        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateUiState.Checking) }
            val result = runCatching { updater.fetchLatestRelease() }
            result.fold(
                onSuccess = { release ->
                    val newer = VersionComparator.isNewer(currentVersionName, release.versionName)
                    _uiState.update {
                        it.copy(
                            updateState = if (newer) {
                                UpdateUiState.UpdateAvailable(release)
                            } else {
                                UpdateUiState.UpToDate(release.versionName)
                            }
                        )
                    }
                },
                onFailure = { error ->
                    val friendly = if (error is UnknownHostException) {
                        "Offline"
                    } else {
                        error.message ?: "Check failed"
                    }
                    _uiState.update { it.copy(updateState = UpdateUiState.Error(friendly)) }
                }
            )
        }
    }

    fun downloadUpdate(onDownloaded: (File) -> Unit) {
        val available = _uiState.value.updateState as? UpdateUiState.UpdateAvailable ?: return
        val release = available.release

        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateUiState.Downloading(release, 0f)) }
            val result = runCatching {
                updater.downloadApk(release) { progress ->
                    _uiState.update { state ->
                        if (state.updateState is UpdateUiState.Downloading) {
                            state.copy(updateState = UpdateUiState.Downloading(release, progress))
                        } else {
                            state
                        }
                    }
                }
            }
            result.fold(
                onSuccess = { apkFile ->
                    _uiState.update {
                        it.copy(updateState = UpdateUiState.ReadyToInstall(release, apkFile))
                    }
                    onDownloaded(apkFile)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            updateState = UpdateUiState.Error(
                                error.message ?: "Failed to download update."
                            )
                        )
                    }
                }
            )
        }
    }

    fun openInspect(photoId: Long?) {
        _uiState.update { it.copy(inspectedPhotoId = photoId) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }
    }

    fun saveSingle(photoId: Long) {
        val target = _uiState.value.photos.firstOrNull { it.id == photoId } ?: return
        if (target.isSaving || !target.isInverted) return

        viewModelScope.launch {
            updatePhoto(photoId) { it.copy(isSaving = true, errorMessage = null) }
            val result = runCatching { engine.flipAndSave(target.uri, target.displayName) }
            result.fold(
                onSuccess = { saved ->
                    updatePhoto(photoId) {
                        it.copy(isSaving = false, savedResult = saved, errorMessage = null)
                    }
                    _uiState.update {
                        it.copy(
                            bannerMessage = "Saved · ${saved.formatLabel} · ${saved.elapsedMs}ms",
                            isBannerError = false,
                            saveCelebrationToken = it.saveCelebrationToken + 1L
                        )
                    }
                },
                onFailure = { error ->
                    val msg = error.message ?: "Could not save photo"
                    updatePhoto(photoId) { it.copy(isSaving = false, errorMessage = msg) }
                    _uiState.update {
                        it.copy(bannerMessage = msg, isBannerError = true)
                    }
                }
            )
        }
    }

    fun saveAllInverted() {
        val targets = _uiState.value.photos.filter { it.isInverted && !it.isSaving }
        if (targets.isEmpty() || _uiState.value.batchSaveProgress != null) return

        viewModelScope.launch {
            val total = targets.size
            val completed = AtomicInteger(0)
            val failed = AtomicInteger(0)

            _uiState.update {
                it.copy(
                    batchSaveProgress = BatchSaveProgress(0, total),
                    bannerMessage = null,
                    isBannerError = false
                )
            }

            coroutineScope {
                targets.map { photo ->
                    async {
                        updatePhoto(photo.id) { it.copy(isSaving = true, errorMessage = null) }
                        val outcome = runCatching { engine.flipAndSave(photo.uri, photo.displayName) }
                        outcome.fold(
                            onSuccess = { saved ->
                                updatePhoto(photo.id) {
                                    it.copy(isSaving = false, savedResult = saved, errorMessage = null)
                                }
                            },
                            onFailure = { error ->
                                failed.incrementAndGet()
                                updatePhoto(photo.id) {
                                    it.copy(isSaving = false, errorMessage = error.message ?: "Save failed")
                                }
                            }
                        )
                        val done = completed.incrementAndGet()
                        _uiState.update { state ->
                            state.copy(batchSaveProgress = BatchSaveProgress(done, total))
                        }
                    }
                }.awaitAll()
            }

            val failCount = failed.get()
            val okCount = total - failCount
            val message = when {
                failCount == 0 && okCount == 1 -> "Saved (1)"
                failCount == 0 -> "Saved ($okCount)"
                okCount == 0 -> "Failed ($failCount)"
                else -> "Saved ($okCount) · Failed ($failCount)"
            }

            _uiState.update {
                it.copy(
                    batchSaveProgress = null,
                    bannerMessage = message,
                    isBannerError = failCount > 0 && okCount == 0,
                    saveCelebrationToken = if (okCount > 0) it.saveCelebrationToken + 1L else it.saveCelebrationToken
                )
            }
        }
    }

    private fun updatePhoto(photoId: Long, transform: (PhotoItem) -> PhotoItem) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId) transform(item) else item
                }
            )
        }
    }
}
