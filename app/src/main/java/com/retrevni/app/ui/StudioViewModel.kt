package com.retrevni.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retrevni.app.engine.DetectedImageFormat
import com.retrevni.app.engine.FlipSaveResult
import com.retrevni.app.engine.LosslessFlipEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

data class StudioUiState(
    val photos: List<PhotoItem> = emptyList(),
    val inspectedPhotoId: Long? = null,
    val batchSaveProgress: BatchSaveProgress? = null,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
) {
    val invertedCount: Int get() = photos.count { it.isInverted }
    val allInverted: Boolean get() = photos.isNotEmpty() && photos.all { it.isInverted }
    val isSavingAny: Boolean get() = batchSaveProgress != null || photos.any { it.isSaving }
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = LosslessFlipEngine(application.applicationContext)
    private val nextId = AtomicLong(1L)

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
                if (index > 0) delay(30L)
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
        _uiState.value = StudioUiState()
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
                            bannerMessage = "Saved ${saved.formatLabel} · ${saved.elapsedMs}ms · Pictures/Retrevni",
                            isBannerError = false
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
                failCount == 0 && okCount == 1 -> "Saved 1 lossless photo to Pictures/Retrevni"
                failCount == 0 -> "Saved $okCount lossless photos to Pictures/Retrevni"
                okCount == 0 -> "Failed to save $failCount photo(s)"
                else -> "Saved $okCount lossless photo(s) · $failCount failed"
            }

            _uiState.update {
                it.copy(
                    batchSaveProgress = null,
                    bannerMessage = message,
                    isBannerError = failCount > 0 && okCount == 0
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
