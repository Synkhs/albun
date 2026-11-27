package com.example.ui.albumcreate

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AlbumRepository
import com.example.domain.model.CoverDecorConfig
import com.example.domain.model.CoverStyle
import com.example.domain.model.EmbossStyle
import com.example.domain.model.PageEdgeStyle
import com.example.domain.model.TextFontStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AlbumEditorState(
  val isEditing: Boolean = false,
  val title: String = "",
  val subtitle: String = "",
  val createdBy: String = "",
  val coverStyle: CoverStyle = CoverStyle.CUERO_BURDEOS,
  val coverColorHex: Long = CoverStyle.CUERO_BURDEOS.defaultColorHex,
  val embossStyle: EmbossStyle = EmbossStyle.DORADO,
  val titleFont: TextFontStyle = TextFontStyle.PLAYFAIR,
  val coverDecor: CoverDecorConfig = CoverDecorConfig(),
  val tags: List<String> = emptyList(),
  val pickedCoverPhotoUri: Uri? = null,
  val pageCount: Int = 2,
)

@HiltViewModel
class AlbumEditorViewModel @Inject constructor(
  savedStateHandle: SavedStateHandle,
  private val albumRepository: AlbumRepository,
  private val mediaStorageManager: MediaStorageManager,
  private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

  private val editAlbumId: String? = savedStateHandle.get<String>("albumId")?.takeIf { it.isNotBlank() }

  private val _state = MutableStateFlow(AlbumEditorState(isEditing = editAlbumId != null))
  val state: StateFlow<AlbumEditorState> = _state.asStateFlow()

  init {
    viewModelScope.launch {
      if (editAlbumId != null) {
        val album = albumRepository.getAlbumOnce(editAlbumId) ?: return@launch
        _state.value =
          AlbumEditorState(
            isEditing = true,
            title = album.title,
            subtitle = album.subtitle,
            createdBy = album.createdBy,
            coverStyle = album.coverStyle,
            coverColorHex = album.coverColorHex,
            embossStyle = album.embossStyle,
            titleFont = album.titleFont,
            coverDecor = album.coverDecor,
            tags = album.tags,
            pageCount = album.pages.size,
          )
      } else {
        val settings = settingsDataStore.settingsFlow.first()
        val defaultAuthor = settings.signedInName ?: settings.signedInEmail ?: ""
        _state.value = _state.value.copy(createdBy = defaultAuthor)
      }
    }
  }

  fun resolveExistingCoverPhoto(): File? {
    val id = editAlbumId ?: return null
    val name = _state.value.coverDecor.coverPhotoName ?: return null
    return mediaStorageManager.getOriginalFile(id, name).takeIf { it.exists() }
  }

  fun updateTitle(v: String) {
    _state.value = _state.value.copy(title = v)
  }

  fun updateSubtitle(v: String) {
    _state.value = _state.value.copy(subtitle = v)
  }

  fun updateAuthor(v: String) {
    _state.value = _state.value.copy(createdBy = v)
  }

  fun updateCoverStyle(style: CoverStyle) {
    _state.value = _state.value.copy(coverStyle = style, coverColorHex = style.defaultColorHex)
  }

  fun updateCoverColor(hex: Long) {
    _state.value = _state.value.copy(coverColorHex = hex)
  }

  fun updateEmbossStyle(style: EmbossStyle) {
    _state.value = _state.value.copy(embossStyle = style)
  }

  fun updateTitleFont(font: TextFontStyle) {
    _state.value = _state.value.copy(titleFont = font)
  }

  fun updateDecor(transform: (CoverDecorConfig) -> CoverDecorConfig) {
    _state.value = _state.value.copy(coverDecor = transform(_state.value.coverDecor))
  }

  fun setCoverPhotoUri(uri: Uri?) {
    _state.value = _state.value.copy(pickedCoverPhotoUri = uri)
  }

  fun clearCoverPhoto() {
    _state.value =
      _state.value.copy(
        pickedCoverPhotoUri = null,
        coverDecor = _state.value.coverDecor.copy(coverPhotoName = null),
      )
  }

  fun toggleTag(tag: String) {
    val clean = tag.trim()
    if (clean.isBlank()) return
    val current = _state.value.tags
    val next = if (clean in current) current - clean else current + clean
    _state.value = _state.value.copy(tags = next)
  }

  fun setPageEdgeStyle(style: PageEdgeStyle) {
    _state.value = _state.value.copy(coverDecor = _state.value.coverDecor.copy(pageEdgeStyle = style))
  }

  fun saveAlbum(onSaved: (String) -> Unit) {
    val current = _state.value
    viewModelScope.launch {
      if (editAlbumId != null) {
        albumRepository.updateAlbumCover(
          albumId = editAlbumId,
          title = current.title,
          subtitle = current.subtitle,
          createdBy = current.createdBy,
          coverStyle = current.coverStyle,
          coverColorHex = current.coverColorHex,
          embossStyle = current.embossStyle,
          titleFont = current.titleFont,
          coverDecor = current.coverDecor,
          tags = current.tags,
          coverPhotoUri = current.pickedCoverPhotoUri,
        )
        onSaved(editAlbumId)
      } else {
        val newId =
          albumRepository.createAlbum(
            title = current.title,
            subtitle = current.subtitle,
            createdBy = current.createdBy,
            coverStyle = current.coverStyle,
            coverColorHex = current.coverColorHex,
            embossStyle = current.embossStyle,
            titleFont = current.titleFont,
            coverDecor = current.coverDecor,
            tags = current.tags,
            coverPhotoUri = current.pickedCoverPhotoUri,
          )
        onSaved(newId)
      }
    }
  }
}
