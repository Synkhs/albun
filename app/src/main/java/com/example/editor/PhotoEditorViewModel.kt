package com.example.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaStorageManager
import com.example.data.repository.AlbumRepository
import com.example.domain.model.CropAspectPreset
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoFilter
import com.example.domain.model.PhotoFrame
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class PhotoEditorViewModel @Inject constructor(
  savedStateHandle: SavedStateHandle,
  private val albumRepository: AlbumRepository,
  private val mediaStorageManager: MediaStorageManager,
) : ViewModel() {

  companion object {
    private val copiedAdjustments = MutableStateFlow<PhotoEditConfig?>(null)
  }

  val albumId: String = savedStateHandle["albumId"] ?: ""
  val pageId: String = savedStateHandle["pageId"] ?: ""
  val elementId: String = savedStateHandle["elementId"] ?: ""

  private val _config = MutableStateFlow(PhotoEditConfig())
  val config: StateFlow<PhotoEditConfig> = _config.asStateFlow()

  private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
  val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  val hasCopiedAdjustments: StateFlow<Boolean> =
    copiedAdjustments
      .map { it != null }
      .stateIn(viewModelScope, SharingStarted.Eagerly, copiedAdjustments.value != null)

  init {
    viewModelScope.launch {
      val album = albumRepository.getAlbumOnce(albumId) ?: return@launch
      val element =
        album.pages.find { it.id == pageId }?.elements?.find { it.id == elementId } ?: return@launch
      _config.value = element.editConfig
      val origName = element.originalImageName ?: return@launch
      val file = mediaStorageManager.getOriginalFile(albumId, origName)
      if (file.exists()) {
        val bmp =
          withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
          }
        _previewBitmap.value = bmp
      }
    }
  }

  fun updateConfig(transform: (PhotoEditConfig) -> PhotoEditConfig) {
    _config.value = transform(_config.value)
  }

  fun applyAspectPreset(preset: CropAspectPreset) {
    val bmp = _previewBitmap.value
    if (preset.ratio == null || bmp == null) {
      _config.value =
        _config.value.copy(
          aspectPreset = preset,
          cropLeft = 0f,
          cropTop = 0f,
          cropRight = 1f,
          cropBottom = 1f,
        )
      return
    }
    val imgRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
    val target = preset.ratio
    val (wFrac, hFrac) =
      if (target > imgRatio) {
        1f to (imgRatio / target).coerceIn(0.2f, 1f)
      } else {
        (target / imgRatio).coerceIn(0.2f, 1f) to 1f
      }
    val left = (1f - wFrac) / 2f
    val top = (1f - hFrac) / 2f
    _config.value =
      _config.value.copy(
        aspectPreset = preset,
        cropLeft = left,
        cropTop = top,
        cropRight = left + wFrac,
        cropBottom = top + hFrac,
      )
  }

  fun rotate90() {
    _config.value =
      _config.value.copy(rotationQuarterTurns = (_config.value.rotationQuarterTurns + 1) % 4)
  }

  fun toggleMirror() {
    _config.value = _config.value.copy(mirrorHorizontal = !_config.value.mirrorHorizontal)
  }

  fun setFilter(filter: PhotoFilter) {
    _config.value = _config.value.copy(filter = filter)
  }

  fun setFilterIntensity(intensity: Float) {
    _config.value = _config.value.copy(filterIntensity = intensity.coerceIn(0f, 1f))
  }

  fun setFrame(frame: PhotoFrame) {
    _config.value = _config.value.copy(frame = frame)
  }

  fun autoEnhance() {
    _config.value = PhotoFilterEngine.autoEnhance(_config.value)
  }

  fun copyAdjustments() {
    copiedAdjustments.value = _config.value
  }

  fun pasteAdjustments() {
    val src = copiedAdjustments.value ?: return
    val cur = _config.value
    _config.value =
      src.copy(
        cropLeft = cur.cropLeft,
        cropTop = cur.cropTop,
        cropRight = cur.cropRight,
        cropBottom = cur.cropBottom,
        aspectPreset = cur.aspectPreset,
        rotationQuarterTurns = cur.rotationQuarterTurns,
        straightenDegrees = cur.straightenDegrees,
        mirrorHorizontal = cur.mirrorHorizontal,
        perspectiveX = cur.perspectiveX,
        perspectiveY = cur.perspectiveY,
      )
  }

  fun revertToOriginal() {
    _config.value = PhotoEditConfig()
  }

  fun saveChanges(onComplete: () -> Unit) {
    viewModelScope.launch {
      _isSaving.value = true
      albumRepository.updatePhotoEditConfig(albumId, pageId, elementId, _config.value)
      _isSaving.value = false
      onComplete()
    }
  }

  override fun onCleared() {
    super.onCleared()
    _previewBitmap.value?.recycle()
  }
}
