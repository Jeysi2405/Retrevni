package com.retrevni.app.ui

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retrevni.app.BuildConfig
import com.retrevni.app.engine.DetectedImageFormat
import com.retrevni.app.engine.FlipSaveResult
import com.retrevni.app.engine.JpegTransformOp
import com.retrevni.app.engine.LosslessFlipEngine
import com.retrevni.app.engine.OrientationMath
import com.retrevni.app.engine.PhotoExifDetails
import com.retrevni.app.engine.SaveOptions
import com.retrevni.app.engine.TransformHistoryState
import com.retrevni.app.storage.AlbumFavoritesHelper
import com.retrevni.app.storage.DevicePhoto
import com.retrevni.app.storage.FilenameFormat
import com.retrevni.app.storage.GalleryMediaRepository
import com.retrevni.app.storage.GallerySaver
import com.retrevni.app.storage.PhotoDateFormatter
import com.retrevni.app.storage.RecycleBinRepository
import com.retrevni.app.storage.RetrevniPrefsRepository
import com.retrevni.app.storage.ThemeMode
import com.retrevni.app.storage.TrashedPhoto
import com.retrevni.app.storage.UserPreferences
import com.retrevni.app.updater.GitHubAppUpdater
import com.retrevni.app.updater.ReleaseInfo
import com.retrevni.app.updater.VersionComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

data class PhotoItem(
    val id: Long,
    val uri: Uri,
    val displayName: String = "photo",
    val width: Int = 0,
    val height: Int = 0,
    val dateTakenMillis: Long = 0L,
    val format: DetectedImageFormat? = null,
    val transform: JpegTransformOp = JpegTransformOp.NONE,
    val undoStack: List<JpegTransformOp> = emptyList(),
    val redoStack: List<JpegTransformOp> = emptyList(),
    val isSelected: Boolean = true,
    val isSaving: Boolean = false,
    val savedResult: FlipSaveResult? = null,
    val errorMessage: String? = null,
) {
    val isInverted: Boolean get() = transform != JpegTransformOp.NONE
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    val historyState: TransformHistoryState
        get() = TransformHistoryState(current = transform, undoStack = undoStack, redoStack = redoStack)

    val effectiveWidth: Int get() = if (transform.swapsDimensions) height else width
    val effectiveHeight: Int get() = if (transform.swapsDimensions) width else height

    val resolutionLabel: String?
        get() = if (effectiveWidth > 0 && effectiveHeight > 0) "${effectiveWidth} × ${effectiveHeight}" else null

    val dateTakenLabel: String?
        get() = PhotoDateFormatter.format(dateTakenMillis)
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
    val trashedPhotos: List<TrashedPhoto> = emptyList(),
    val isLoadingAlbum: Boolean = false,
    val albumBanner: String? = null,
    val recentlyRestoredUris: Set<String> = emptySet(),
    val recentlyRestoredNames: Set<String> = emptySet(),
    val isPhotoInfoOpen: Boolean = false,
    val isLoadingPhotoInfo: Boolean = false,
    val photoInfoDetails: PhotoExifDetails? = null,
    val confettiToken: Long = 0L,
    val preferences: UserPreferences = UserPreferences(),
) {
    val invertedCount: Int get() = photos.count { it.isInverted }
    val selectedInvertedCount: Int get() = photos.count { it.isInverted && it.isSelected }
    val allInverted: Boolean get() = photos.isNotEmpty() && photos.all { it.isInverted }
    val allInvertedSelected: Boolean get() = invertedCount > 0 && selectedInvertedCount == invertedCount
    val isSavingAny: Boolean get() = batchSaveProgress != null || photos.any { it.isSaving }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val engine = LosslessFlipEngine(appContext)
    private val galleryRepo = GalleryMediaRepository(appContext)
    private val recycleBinRepo = RecycleBinRepository(appContext)
    private val prefsRepo = RetrevniPrefsRepository(appContext)
    val updater = GitHubAppUpdater(appContext)
    private val nextId = AtomicLong(1L)

    val currentVersionName: String = BuildConfig.VERSION_NAME

    private val _uiState = MutableStateFlow(StudioUiState(preferences = prefsRepo.load()))
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val treeUri = _uiState.value.preferences.outputTreeUri?.let(Uri::parse)
            val loadedAlbum = runCatching { galleryRepo.loadRetrevniAlbumPhotos(treeUri) }.getOrDefault(emptyList())
            val trashed = runCatching { recycleBinRepo.loadAndPurgeExpired() }.getOrDefault(emptyList())
            _uiState.update { it.copy(albumPhotos = loadedAlbum, trashedPhotos = trashed) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefsRepo.setThemeMode(mode)
        _uiState.update { it.copy(preferences = it.preferences.copy(themeMode = mode)) }
    }

    fun setStripExifMetadata(strip: Boolean) {
        prefsRepo.setStripExifMetadata(strip)
        _uiState.update { it.copy(preferences = it.preferences.copy(stripExifMetadata = strip)) }
    }

    fun setAutoDeleteOriginal(enabled: Boolean) {
        prefsRepo.setAutoDeleteOriginal(enabled)
        _uiState.update { it.copy(preferences = it.preferences.copy(autoDeleteOriginal = enabled)) }
    }

    fun toggleFavoritePhotos(photos: List<DevicePhoto>) {
        if (photos.isEmpty()) return
        val current = _uiState.value.preferences.favoritePhotoKeys
        val keys = photos.map { AlbumFavoritesHelper.normalizeKey(it.displayName) }.filter { it.isNotEmpty() }
        if (keys.isEmpty()) return
        val allAlreadyFav = keys.all { it in current }
        val updated = if (allAlreadyFav) current - keys.toSet() else current + keys.toSet()
        prefsRepo.setFavoriteKeys(updated)
        _uiState.update { it.copy(preferences = it.preferences.copy(favoritePhotoKeys = updated)) }
    }

    fun openPhotoInfo(uri: Uri) {
        _uiState.update {
            it.copy(
                isPhotoInfoOpen = true,
                isLoadingPhotoInfo = true,
                photoInfoDetails = null
            )
        }
        viewModelScope.launch {
            val details = runCatching { engine.inspectPhotoExif(uri) }.getOrNull()
            _uiState.update {
                it.copy(
                    isLoadingPhotoInfo = false,
                    photoInfoDetails = details
                )
            }
        }
    }

    fun closePhotoInfo() {
        _uiState.update {
            it.copy(
                isPhotoInfoOpen = false,
                isLoadingPhotoInfo = false,
                photoInfoDetails = null
            )
        }
    }

    /**
     * Loads a quick camera capture directly into Single Photo Studio already losslessly unmirrored (HFLIP).
     */
    fun loadCapturedPhoto(uri: Uri) {
        val capturedItem = PhotoItem(
            id = nextId.getAndIncrement(),
            uri = uri,
            displayName = "camera_${System.currentTimeMillis()}.jpg",
            transform = JpegTransformOp.HFLIP,
            undoStack = listOf(JpegTransformOp.NONE),
            isSelected = true
        )
        _uiState.update { state ->
            state.copy(
                photos = listOf(capturedItem),
                inspectedPhotoId = null,
                isAlbumOpen = false,
                isPhotoPickerOpen = false,
                isSettingsOpen = false,
                bannerMessage = null,
                isBannerError = false
            )
        }
        inspectItemsAsync(listOf(capturedItem))
    }

    fun setOutputTreeUri(treeUri: Uri) {
        val label = prefsRepo.setOutputTreeUri(treeUri)
        _uiState.update {
            it.copy(
                preferences = it.preferences.copy(
                    outputTreeUri = treeUri.toString(),
                    outputFolderDisplayName = label
                )
            )
        }
        refreshAlbumPhotos(silent = !_uiState.value.isAlbumOpen)
    }

    fun resetOutputFolderToDefault() {
        val defaultLabel = prefsRepo.resetOutputFolderToDefault()
        _uiState.update {
            it.copy(
                preferences = it.preferences.copy(
                    outputTreeUri = null,
                    outputFolderDisplayName = defaultLabel
                )
            )
        }
        refreshAlbumPhotos(silent = !_uiState.value.isAlbumOpen)
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return

        val newItems = uris.map { uri ->
            PhotoItem(
                id = nextId.getAndIncrement(),
                uri = uri,
                isSelected = true
            )
        }

        _uiState.update { state ->
            state.copy(
                photos = state.photos + newItems,
                bannerMessage = null,
                isBannerError = false
            )
        }

        inspectItemsAsync(newItems)
    }

    /**
     * Loads photos shared into Retrevni from Android's system Share sheet.
     */
    fun loadSharedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newItems = uris.map { uri ->
            PhotoItem(
                id = nextId.getAndIncrement(),
                uri = uri,
                isSelected = true
            )
        }
        _uiState.update { state ->
            state.copy(
                photos = newItems,
                inspectedPhotoId = null,
                isAlbumOpen = false,
                isPhotoPickerOpen = false,
                isSettingsOpen = false,
                bannerMessage = null,
                isBannerError = false
            )
        }
        inspectItemsAsync(newItems)
    }

    fun editAlbumPhotos(albumPhotos: List<DevicePhoto>) {
        if (albumPhotos.isEmpty()) return
        val newItems = albumPhotos.map { photo ->
            PhotoItem(
                id = nextId.getAndIncrement(),
                uri = photo.uri,
                displayName = photo.displayName,
                width = photo.width,
                height = photo.height,
                isSelected = true
            )
        }
        _uiState.update { state ->
            state.copy(
                photos = newItems,
                inspectedPhotoId = null,
                isAlbumOpen = false,
                bannerMessage = null,
                isBannerError = false
            )
        }
        inspectItemsAsync(newItems)
    }

    private fun inspectItemsAsync(items: List<PhotoItem>) {
        viewModelScope.launch {
            items.forEach { item ->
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
                                            dateTakenMillis = meta.dateTakenMillis,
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

    /**
     * Composes a lossless D4 transform (HFLIP, VFLIP, ROT90) onto the current photo transform
     * and pushes the previous state onto the undo history stack.
     */
    fun applyTransform(photoId: Long, op: JpegTransformOp) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId) {
                        val nextOp = OrientationMath.compose(item.transform, op)
                        val nextHistory = item.historyState.push(nextOp)
                        item.copy(
                            transform = nextHistory.current,
                            undoStack = nextHistory.undoStack,
                            redoStack = nextHistory.redoStack,
                            isSelected = true,
                            savedResult = null,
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

    fun undoTransform(photoId: Long) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId && item.canUndo) {
                        val nextHistory = item.historyState.undo()
                        item.copy(
                            transform = nextHistory.current,
                            undoStack = nextHistory.undoStack,
                            redoStack = nextHistory.redoStack,
                            isSelected = true,
                            savedResult = null,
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

    fun redoTransform(photoId: Long) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId && item.canRedo) {
                        val nextHistory = item.historyState.redo()
                        item.copy(
                            transform = nextHistory.current,
                            undoStack = nextHistory.undoStack,
                            redoStack = nextHistory.redoStack,
                            isSelected = true,
                            savedResult = null,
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

    fun resetTransform(photoId: Long) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId) {
                        val nextHistory = item.historyState.push(JpegTransformOp.NONE)
                        item.copy(
                            transform = nextHistory.current,
                            undoStack = nextHistory.undoStack,
                            redoStack = nextHistory.redoStack,
                            isSelected = true,
                            savedResult = null,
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

    fun toggleInvert(photoId: Long) {
        val current = _uiState.value.photos.firstOrNull { it.id == photoId } ?: return
        if (current.isInverted) {
            resetTransform(photoId)
        } else {
            applyTransform(photoId, JpegTransformOp.HFLIP)
        }
    }

    fun togglePhotoSelection(photoId: Long) {
        _uiState.update { state ->
            state.copy(
                photos = state.photos.map { item ->
                    if (item.id == photoId && item.isInverted) {
                        item.copy(isSelected = !item.isSelected)
                    } else {
                        item
                    }
                }
            )
        }
    }

    /**
     * Composes a lossless D4 transform (VFLIP, ROT90, etc.) across batch photos:
     * targets selected inverted photos when in multi-inverted mode, or all photos otherwise.
     */
    fun applyTransformToBatch(op: JpegTransformOp) {
        val state = _uiState.value
        val multiInverted = state.invertedCount > 1
        val targets = if (multiInverted) {
            state.photos.filter { it.isInverted && it.isSelected && !it.isSaving }
        } else {
            state.photos.filter { !it.isSaving }
        }
        if (targets.isEmpty()) return

        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }
        val targetIds = targets.map { it.id }.toSet()

        viewModelScope.launch {
            val cascadeLimit = 12
            val cascaded = targets.take(cascadeLimit)
            val restIds = targets.drop(cascadeLimit).map { it.id }.toSet()

            cascaded.forEachIndexed { index, item ->
                if (index > 0) delay(16L)
                _uiState.update { currentState ->
                    currentState.copy(
                        photos = currentState.photos.map { existing ->
                            if (existing.id == item.id) {
                                val nextHistory = existing.historyState.push(OrientationMath.compose(existing.transform, op))
                                existing.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
                                    errorMessage = null
                                )
                            } else {
                                existing
                            }
                        }
                    )
                }
            }

            if (restIds.isNotEmpty()) {
                _uiState.update { currentState ->
                    currentState.copy(
                        photos = currentState.photos.map { existing ->
                            if (existing.id in restIds && existing.id in targetIds) {
                                val nextHistory = existing.historyState.push(OrientationMath.compose(existing.transform, op))
                                existing.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
                                    errorMessage = null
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

    fun invertAllRemaining() {
        val snapshot = _uiState.value.photos
        if (snapshot.isEmpty()) return

        val toInvert = snapshot.filter { !it.isInverted }
        if (toInvert.isEmpty()) return

        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }

        viewModelScope.launch {
            val cascadeLimit = 12
            val cascaded = toInvert.take(cascadeLimit)
            val restIds = toInvert.drop(cascadeLimit).map { it.id }.toSet()

            cascaded.forEachIndexed { index, item ->
                if (index > 0) delay(18L)
                _uiState.update { state ->
                    state.copy(
                        photos = state.photos.map { current ->
                            if (current.id == item.id) {
                                val nextHistory = current.historyState.push(JpegTransformOp.HFLIP)
                                current.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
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
                                val nextHistory = current.historyState.push(JpegTransformOp.HFLIP)
                                current.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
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

    fun undoSelectedInverted() {
        val toUndo = _uiState.value.photos.filter { it.isInverted && it.isSelected && !it.isSaving }
        if (toUndo.isEmpty()) return

        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }

        viewModelScope.launch {
            val cascadeLimit = 12
            val cascaded = toUndo.take(cascadeLimit)
            val restIds = toUndo.drop(cascadeLimit).map { it.id }.toSet()

            cascaded.forEachIndexed { index, item ->
                if (index > 0) delay(16L)
                _uiState.update { state ->
                    state.copy(
                        photos = state.photos.map { current ->
                            if (current.id == item.id) {
                                val nextHistory = current.historyState.push(JpegTransformOp.NONE)
                                current.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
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
                                val nextHistory = current.historyState.push(JpegTransformOp.NONE)
                                current.copy(
                                    transform = nextHistory.current,
                                    undoStack = nextHistory.undoStack,
                                    redoStack = nextHistory.redoStack,
                                    isSelected = true,
                                    savedResult = null,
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
                trashedPhotos = state.trashedPhotos,
                isLoadingAlbum = state.isLoadingAlbum,
                confettiToken = state.confettiToken,
                preferences = state.preferences
            )
        }
    }

    fun openAlbum() {
        _uiState.update { it.copy(isAlbumOpen = true, albumBanner = null) }
        refreshAlbumPhotos()
    }

    fun closeAlbum() {
        _uiState.update { it.copy(isAlbumOpen = false, albumBanner = null) }
    }

    fun refreshAlbumPhotos(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isLoadingAlbum = true) }
            }
            val treeUri = _uiState.value.preferences.outputTreeUri?.let(Uri::parse)
            val loadedAlbum = runCatching { galleryRepo.loadRetrevniAlbumPhotos(treeUri) }.getOrDefault(emptyList())
            val loadedBin = runCatching { recycleBinRepo.loadAndPurgeExpired() }.getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    albumPhotos = loadedAlbum,
                    trashedPhotos = loadedBin,
                    isLoadingAlbum = false
                )
            }
        }
    }

    fun saveAlbumPhotosCopy(selected: List<DevicePhoto>) {
        if (selected.isEmpty()) return
        val treeUri = _uiState.value.preferences.outputTreeUri?.let(Uri::parse)
        viewModelScope.launch {
            val savedCount = withContext(Dispatchers.IO) {
                var count = 0
                for (photo in selected) {
                    val ok = runCatching {
                        val mime = appContext.contentResolver.getType(photo.uri) ?: "image/jpeg"
                        val dot = photo.displayName.lastIndexOf('.')
                        val base = if (dot > 0) photo.displayName.substring(0, dot) else photo.displayName
                        val ext = if (dot > 0) photo.displayName.substring(dot) else ".jpg"
                        val copyName = "${base}_copy$ext"
                        GallerySaver.saveImage(appContext, copyName, mime, outputTreeUri = treeUri) { out ->
                            appContext.contentResolver.openInputStream(photo.uri)?.use { input ->
                                input.copyTo(out)
                            }
                        }
                        true
                    }.getOrDefault(false)
                    if (ok) count++
                }
                count
            }
            refreshAlbumPhotos()
            _uiState.update { it.copy(albumBanner = "Saved ($savedCount)") }
        }
    }

    fun deleteAlbumPhotosToBin(
        selected: List<DevicePhoto>,
        onNeedSystemDeleteConsent: (List<Uri>) -> Unit,
    ) {
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val needConsent = ArrayList<Uri>()

            withContext(Dispatchers.IO) {
                for (photo in selected) {
                    val backedUp = runCatching { recycleBinRepo.moveToBin(photo) }.isSuccess
                    if (!backedUp) continue

                    if (DocumentsContract.isDocumentUri(appContext, photo.uri)) {
                        runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, photo.uri) }
                    } else {
                        try {
                            val deletedRows = appContext.contentResolver.delete(photo.uri, null, null)
                            if (deletedRows <= 0) {
                                needConsent.add(photo.uri)
                            }
                        } catch (_: SecurityException) {
                            needConsent.add(photo.uri)
                        }
                    }
                }
            }

            if (needConsent.isNotEmpty()) {
                onNeedSystemDeleteConsent(needConsent)
            }
            _uiState.update { it.copy(albumBanner = null) }
            refreshAlbumPhotos()
        }
    }

    fun restoreFromBin(ids: Set<String>) {
        if (ids.isEmpty()) return
        val treeUri = _uiState.value.preferences.outputTreeUri?.let(Uri::parse)
        viewModelScope.launch {
            val restored = runCatching { recycleBinRepo.restoreFromBin(ids, treeUri) }.getOrDefault(emptyList())
            val restoredUris = restored.map { it.uri.toString() }.toSet()
            val restoredNames = restored.map { it.displayName }.toSet()
            _uiState.update {
                it.copy(
                    albumBanner = null,
                    recentlyRestoredUris = it.recentlyRestoredUris + restoredUris,
                    recentlyRestoredNames = it.recentlyRestoredNames + restoredNames
                )
            }
            refreshAlbumPhotos()
        }
    }

    fun markRestoredAnimationConsumed() {
        _uiState.update {
            it.copy(
                recentlyRestoredUris = emptySet(),
                recentlyRestoredNames = emptySet()
            )
        }
    }

    fun deletePermanentlyFromBin(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { recycleBinRepo.deletePermanently(ids) }
            refreshAlbumPhotos()
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            runCatching { recycleBinRepo.emptyBin() }
            refreshAlbumPhotos()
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
    }

    fun closeSettings() {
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

            val minVisualDurationMs = 4600L
            val startMs = System.currentTimeMillis()
            val realProgress = AtomicReference(0f)
            val downloadFinished = AtomicBoolean(false)

            val downloadJob = async {
                runCatching {
                    updater.downloadApk(release) { progress ->
                        realProgress.set(progress.coerceIn(0f, 1f))
                    }
                }.also {
                    downloadFinished.set(true)
                }
            }

            // Pace the visual progress slowly even when the actual download finishes quickly
            var displayedProgress = 0f
            while (true) {
                val elapsed = System.currentTimeMillis() - startMs
                val timeCap = (elapsed.toFloat() / minVisualDurationMs.toFloat()).coerceIn(0f, 1f)
                val finished = downloadFinished.get()
                val target = if (finished) timeCap else minOf(realProgress.get(), timeCap)
                if (target > displayedProgress) {
                    displayedProgress = target
                    _uiState.update { state ->
                        if (state.updateState is UpdateUiState.Downloading) {
                            state.copy(updateState = UpdateUiState.Downloading(release, displayedProgress))
                        } else {
                            state
                        }
                    }
                }
                if (finished && elapsed >= minVisualDurationMs) break
                delay(40L)
            }

            val result = downloadJob.await()
            result.fold(
                onSuccess = { apkFile ->
                    _uiState.update {
                        it.copy(updateState = UpdateUiState.Downloading(release, 1f))
                    }
                    delay(280L)
                    _uiState.update {
                        it.copy(updateState = UpdateUiState.ReadyToInstall(release, apkFile))
                    }
                    onDownloaded(apkFile)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            updateState = UpdateUiState.Error(
                                error.message ?: "Download failed"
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

    fun saveSingle(
        photoId: Long,
        onNeedSystemTrashConsent: (List<Uri>) -> Unit = {},
    ) {
        val target = _uiState.value.photos.firstOrNull { it.id == photoId } ?: return
        if (target.isSaving || !target.isInverted) return
        val prefs = _uiState.value.preferences

        viewModelScope.launch {
            updatePhoto(photoId) { it.copy(isSaving = true, errorMessage = null) }
            val result = runCatching {
                engine.transformAndSave(
                    uri = target.uri,
                    displayNameHint = target.displayName,
                    saveOptions = SaveOptions(
                        userTransform = target.transform,
                        stripExifMetadata = prefs.stripExifMetadata,
                        outputTreeUri = prefs.outputTreeUri?.let(Uri::parse),
                        filenameFormat = FilenameFormat.PREFIX_RETREVNI
                    )
                )
            }
            result.fold(
                onSuccess = { saved ->
                    updatePhoto(photoId) {
                        it.copy(isSaving = false, savedResult = saved, errorMessage = null)
                    }
                    _uiState.update {
                        it.copy(
                            bannerMessage = null,
                            isBannerError = false,
                            confettiToken = it.confettiToken + 1L
                        )
                    }
                    if (prefs.autoDeleteOriginal) {
                        autoDeleteOriginals(listOf(target.uri), onNeedSystemTrashConsent)
                    }
                    refreshAlbumPhotos(silent = true)
                },
                onFailure = { error ->
                    val msg = error.message ?: "Save failed"
                    updatePhoto(photoId) { it.copy(isSaving = false, errorMessage = msg) }
                    _uiState.update {
                        it.copy(bannerMessage = msg, isBannerError = true)
                    }
                }
            )
        }
    }

    fun saveSelectedInverted(
        onNeedSystemTrashConsent: (List<Uri>) -> Unit = {},
    ) {
        val targets = _uiState.value.photos.filter { it.isInverted && it.isSelected && !it.isSaving }
        if (targets.isEmpty() || _uiState.value.batchSaveProgress != null) return
        val prefs = _uiState.value.preferences

        viewModelScope.launch {
            val total = targets.size
            val completed = AtomicInteger(0)
            val failed = AtomicInteger(0)
            val savedOriginalUris = java.util.Collections.synchronizedList(ArrayList<Uri>())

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
                        val outcome = runCatching {
                            engine.transformAndSave(
                                uri = photo.uri,
                                displayNameHint = photo.displayName,
                                saveOptions = SaveOptions(
                                    userTransform = photo.transform,
                                    stripExifMetadata = prefs.stripExifMetadata,
                                    outputTreeUri = prefs.outputTreeUri?.let(Uri::parse),
                                    filenameFormat = FilenameFormat.PREFIX_RETREVNI
                                )
                            )
                        }
                        outcome.fold(
                            onSuccess = { saved ->
                                savedOriginalUris.add(photo.uri)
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
            val errorMsg = if (failCount > 0) "Failed ($failCount)" else null

            _uiState.update {
                it.copy(
                    batchSaveProgress = null,
                    bannerMessage = errorMsg,
                    isBannerError = errorMsg != null,
                    confettiToken = if (okCount > 0) it.confettiToken + 1L else it.confettiToken
                )
            }

            if (prefs.autoDeleteOriginal && savedOriginalUris.isNotEmpty()) {
                autoDeleteOriginals(savedOriginalUris.toList(), onNeedSystemTrashConsent)
            }
            if (okCount > 0) {
                refreshAlbumPhotos(silent = true)
            }
        }
    }

    private suspend fun autoDeleteOriginals(
        uris: List<Uri>,
        onNeedSystemTrashConsent: (List<Uri>) -> Unit,
    ) {
        val ownAuthority = "${appContext.packageName}.fileprovider"
        val needConsent = ArrayList<Uri>()

        withContext(Dispatchers.IO) {
            for (uri in uris) {
                if (uri.authority == ownAuthority) {
                    runCatching { appContext.contentResolver.delete(uri, null, null) }
                    continue
                }
                if (DocumentsContract.isDocumentUri(appContext, uri)) {
                    runCatching { DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
                    continue
                }
                if (uri.scheme == "content" && uri.authority == "media") {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        needConsent.add(uri)
                    } else {
                        runCatching { appContext.contentResolver.delete(uri, null, null) }
                    }
                }
            }
        }

        if (needConsent.isNotEmpty()) {
            onNeedSystemTrashConsent(needConsent)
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
