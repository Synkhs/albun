package com.example.ui.bookviewer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AlbumRepository
import com.example.domain.model.Album
import com.example.domain.model.AppSettings
import com.example.domain.model.BookPage
import com.example.domain.model.DrawingBrushTool
import com.example.domain.model.DrawingStroke
import com.example.domain.model.ElementTextAlign
import com.example.domain.model.ElementType
import com.example.domain.model.PageBackground
import com.example.domain.model.PageElement
import com.example.domain.model.PageTemplate
import com.example.domain.model.PhotoCornerStyle
import com.example.domain.model.PrintPageSize
import com.example.domain.model.TextFontStyle
import com.example.drive.BackupProgressState
import com.example.drive.DriveAuthState
import com.example.drive.DriveBackupRepository
import com.example.drive.GoogleAuthManager
import com.example.drive.SignInOutcome
import com.example.share.AlbumPackageManager
import com.example.share.PdfExporter
import com.example.share.ShareManager
import com.example.util.BookSoundEffects
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed class ViewerUiEvent {
  data class ShowMessage(val text: String) : ViewerUiEvent()
  data class LaunchIntent(val intent: Intent) : ViewerUiEvent()
  data class LaunchDriveConsent(
    val pendingIntent: android.app.PendingIntent,
    val pendingAction: PendingDriveAction,
  ) : ViewerUiEvent()
}

enum class PendingDriveAction {
  BACKUP,
  SHARE_EMAIL,
  SHARE_LINK,
  INVITE_COLLABORATOR,
}

@HiltViewModel
class BookViewerViewModel @Inject constructor(
  savedStateHandle: SavedStateHandle,
  private val albumRepository: AlbumRepository,
  private val mediaStorageManager: MediaStorageManager,
  private val albumPackageManager: AlbumPackageManager,
  private val pdfExporter: PdfExporter,
  private val shareManager: ShareManager,
  private val googleAuthManager: GoogleAuthManager,
  private val driveBackupRepository: DriveBackupRepository,
  private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

  val albumId: String = savedStateHandle["albumId"] ?: ""

  val album: StateFlow<Album?> =
    albumRepository
      .observeAlbum(albumId)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val settings: StateFlow<AppSettings> =
    settingsDataStore.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )

  val backupProgress: StateFlow<BackupProgressState> = driveBackupRepository.progressState

  private val _currentPageIndex = MutableStateFlow(0)
  val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

  private val _isEditMode = MutableStateFlow(false)
  val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

  private val _selectedElementId = MutableStateFlow<String?>(null)
  val selectedElementId: StateFlow<String?> = _selectedElementId.asStateFlow()

  private val _isDrawingMode = MutableStateFlow(false)
  val isDrawingMode: StateFlow<Boolean> = _isDrawingMode.asStateFlow()

  private val _activeBrushTool = MutableStateFlow(DrawingBrushTool.BRUSH)
  val activeBrushTool: StateFlow<DrawingBrushTool> = _activeBrushTool.asStateFlow()

  private val _activeBrushColorHex = MutableStateFlow(0xFF5A181F)
  val activeBrushColorHex: StateFlow<Long> = _activeBrushColorHex.asStateFlow()

  private val _snapEnabled = MutableStateFlow(true)
  val snapEnabled: StateFlow<Boolean> = _snapEnabled.asStateFlow()

  private val _isImmersive = MutableStateFlow(false)
  val isImmersive: StateFlow<Boolean> = _isImmersive.asStateFlow()

  private val _isSlideshowActive = MutableStateFlow(false)
  val isSlideshowActive: StateFlow<Boolean> = _isSlideshowActive.asStateFlow()

  private val _slideshowMusicEnabled = MutableStateFlow(true)
  val slideshowMusicEnabled: StateFlow<Boolean> = _slideshowMusicEnabled.asStateFlow()

  private val _isExporting = MutableStateFlow(false)
  val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

  private val undoStack = ArrayDeque<BookPage>()
  private val redoStack = ArrayDeque<BookPage>()

  private val _canUndo = MutableStateFlow(false)
  val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

  private val _canRedo = MutableStateFlow(false)
  val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

  private val _events = MutableSharedFlow<ViewerUiEvent>()
  val events = _events.asSharedFlow()

  private var pendingShareEmail: String? = null
  private var slideshowJob: Job? = null

  fun resolveImageFile(originalName: String?, editedName: String?): File? =
    mediaStorageManager.getBestDisplayFile(albumId, originalName, editedName)

  fun setCurrentPageIndex(index: Int) {
    val maxIdx = (album.value?.pages?.lastIndex ?: 0).coerceAtLeast(0)
    _currentPageIndex.value = index.coerceIn(0, maxIdx)
    _selectedElementId.value = null
  }

  fun toggleEditMode() {
    val currentAlbum = album.value ?: return
    if (currentAlbum.isReadOnly) {
      viewModelScope.launch {
        _events.emit(
          ViewerUiEvent.ShowMessage("Este álbum es de solo lectura. Duplícalo desde la estantería para editarlo.")
        )
      }
      return
    }
    stopSlideshow()
    _isImmersive.value = false
    val next = !_isEditMode.value
    _isEditMode.value = next
    if (!next) {
      _isDrawingMode.value = false
    }
    _selectedElementId.value = null
  }

  fun selectElement(elementId: String?) {
    _selectedElementId.value = elementId
  }

  fun toggleDrawingMode() {
    if (!_isEditMode.value) return
    _isDrawingMode.value = !_isDrawingMode.value
    if (_isDrawingMode.value) {
      _selectedElementId.value = null
    }
  }

  fun setBrushTool(tool: DrawingBrushTool) {
    _activeBrushTool.value = tool
  }

  fun setBrushColor(colorHex: Long) {
    _activeBrushColorHex.value = colorHex
  }

  fun toggleSnapEnabled() {
    _snapEnabled.value = !_snapEnabled.value
  }

  fun toggleImmersive() {
    if (_isEditMode.value) return
    _isImmersive.value = !_isImmersive.value
  }

  fun exitImmersive() {
    _isImmersive.value = false
  }

  fun toggleSlideshow() {
    if (_isSlideshowActive.value) {
      stopSlideshow()
    } else {
      startSlideshow()
    }
  }

  private fun startSlideshow() {
    val total = album.value?.pages?.size ?: 0
    if (total <= 1) {
      viewModelScope.launch {
        _events.emit(ViewerUiEvent.ShowMessage("Añade más páginas para reproducir la presentación."))
      }
      return
    }
    _isEditMode.value = false
    _isDrawingMode.value = false
    _isImmersive.value = true
    _isSlideshowActive.value = true
    if (_slideshowMusicEnabled.value) {
      BookSoundEffects.startSlideshowAmbient()
    }
    slideshowJob?.cancel()
    slideshowJob =
      viewModelScope.launch {
        while (isActive && _isSlideshowActive.value) {
          val intervalSec = settings.value.slideshowIntervalSec.coerceIn(2, 20)
          delay(intervalSec * 1000L)
          if (!_isSlideshowActive.value) break
          val count = album.value?.pages?.size ?: 1
          val next = (_currentPageIndex.value + 1) % count.coerceAtLeast(1)
          if (settings.value.soundEnabled) BookSoundEffects.playPageTurnSound()
          _currentPageIndex.value = next
        }
      }
  }

  fun stopSlideshow() {
    _isSlideshowActive.value = false
    slideshowJob?.cancel()
    slideshowJob = null
    BookSoundEffects.stopSlideshowAmbient()
  }

  fun toggleSlideshowMusic() {
    val next = !_slideshowMusicEnabled.value
    _slideshowMusicEnabled.value = next
    if (_isSlideshowActive.value && next) {
      BookSoundEffects.startSlideshowAmbient()
    } else {
      BookSoundEffects.stopSlideshowAmbient()
    }
  }

  fun toggleBookmark(pageIndex: Int) {
    viewModelScope.launch {
      albumRepository.toggleBookmark(albumId, pageIndex)
    }
  }

  fun jumpToBookmark() {
    val bm = album.value?.bookmarkedPageIndex ?: return
    setCurrentPageIndex(bm)
  }

  private fun currentPage(): BookPage? = album.value?.pages?.getOrNull(_currentPageIndex.value)

  private fun pushUndoSnapshot(page: BookPage) {
    undoStack.addLast(page)
    if (undoStack.size > 40) undoStack.removeFirst()
    redoStack.clear()
    refreshUndoFlags()
  }

  private fun refreshUndoFlags() {
    _canUndo.value = undoStack.isNotEmpty()
    _canRedo.value = redoStack.isNotEmpty()
  }

  fun undo() {
    val prevPage = undoStack.removeLastOrNull() ?: return
    val current = album.value?.pages?.find { it.id == prevPage.id }
    if (current != null) {
      redoStack.addLast(current)
    }
    refreshUndoFlags()
    viewModelScope.launch {
      albumRepository.replacePageState(albumId, prevPage)
      val idx = album.value?.pages?.indexOfFirst { it.id == prevPage.id }
      if (idx != null && idx >= 0) _currentPageIndex.value = idx
      _selectedElementId.value = null
    }
  }

  fun redo() {
    val nextPage = redoStack.removeLastOrNull() ?: return
    val current = album.value?.pages?.find { it.id == nextPage.id }
    if (current != null) {
      undoStack.addLast(current)
    }
    refreshUndoFlags()
    viewModelScope.launch {
      albumRepository.replacePageState(albumId, nextPage)
      val idx = album.value?.pages?.indexOfFirst { it.id == nextPage.id }
      if (idx != null && idx >= 0) _currentPageIndex.value = idx
      _selectedElementId.value = null
    }
  }

  fun addPhotosToCurrentPage(uris: List<Uri>) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      runCatching { albumRepository.addPhotosToPage(albumId, page.id, uris) }
        .onFailure { _events.emit(ViewerUiEvent.ShowMessage(it.localizedMessage ?: "Error al añadir fotos.")) }
    }
  }

  fun addTextToCurrentPage(
    text: String,
    fontStyle: TextFontStyle,
    fontSizeSp: Float,
    colorHex: Long,
    align: ElementTextAlign,
    hasShadow: Boolean = false,
    hasOutline: Boolean = false,
    curveAmount: Float = 0f,
  ) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.addTextToPage(
        albumId = albumId,
        pageId = page.id,
        text = text,
        fontStyle = fontStyle,
        fontSizeSp = fontSizeSp,
        colorHex = colorHex,
        align = align,
        hasShadow = hasShadow,
        hasOutline = hasOutline,
        curveAmount = curveAmount,
      )
    }
  }

  fun updateTextElement(
    element: PageElement,
    text: String,
    fontStyle: TextFontStyle,
    fontSizeSp: Float,
    colorHex: Long,
    align: ElementTextAlign,
    lineHeightMultiplier: Float = element.textLineHeightMultiplier,
    hasShadow: Boolean = element.textHasShadow,
    hasOutline: Boolean = element.textHasOutline,
    curveAmount: Float = element.textCurveAmount,
  ) {
    currentPage()?.let { pushUndoSnapshot(it) }
    viewModelScope.launch {
      albumRepository.updateElement(
        albumId,
        element.copy(
          textContent = text,
          fontStyle = fontStyle,
          fontSizeSp = fontSizeSp,
          textColorHex = colorHex,
          textAlign = align,
          textLineHeightMultiplier = lineHeightMultiplier,
          textHasShadow = hasShadow,
          textHasOutline = hasOutline,
          textCurveAmount = curveAmount,
        ),
      )
    }
  }

  fun addSticker(stickerId: String) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.addStickerToPage(albumId, page.id, stickerId)
    }
  }

  fun addWashiTape(washiId: String) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.addWashiTapeToPage(albumId, page.id, washiId)
    }
  }

  fun addDrawStroke(stroke: DrawingStroke) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    val updated = page.drawStrokes + stroke
    viewModelScope.launch {
      albumRepository.updatePageDrawStrokes(albumId, page.id, updated)
    }
  }

  fun clearPageDrawings() {
    val page = currentPage() ?: return
    if (page.drawStrokes.isEmpty()) return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.updatePageDrawStrokes(albumId, page.id, emptyList())
    }
  }

  fun updateElementTransform(element: PageElement) {
    if (element.isLocked) return
    currentPage()?.let { pushUndoSnapshot(it) }
    viewModelScope.launch {
      albumRepository.updateElement(albumId, element)
    }
  }

  fun rotateSelectedElementBy(degrees: Float) {
    val page = currentPage() ?: return
    val el = page.elements.find { it.id == _selectedElementId.value } ?: return
    if (el.isLocked) return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.updateElement(
        albumId,
        el.copy(rotationDegrees = (el.rotationDegrees + degrees) % 360f),
      )
    }
  }

  fun setPhotoCornerStyle(style: PhotoCornerStyle) {
    val page = currentPage() ?: return
    val el = page.elements.find { it.id == _selectedElementId.value && it.type == ElementType.PHOTO } ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.updateElement(albumId, el.copy(photoCornerStyle = style))
    }
  }

  fun duplicateSelectedElement() {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.duplicateElement(albumId, page.id, id)
    }
  }

  fun toggleSelectedElementLock() {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.toggleElementLock(albumId, page.id, id)
    }
  }

  fun centerSelectedElement(horizontal: Boolean = true, vertical: Boolean = false) {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.alignElementCenter(albumId, page.id, id, horizontal, vertical)
    }
  }

  fun deleteSelectedElement() {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.deleteElement(albumId, id)
      _selectedElementId.value = null
    }
  }

  fun bringSelectedToFront() {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.bringElementToFront(albumId, page.id, id)
    }
  }

  fun sendSelectedToBack() {
    val page = currentPage() ?: return
    val id = _selectedElementId.value ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.sendElementToBack(albumId, page.id, id)
    }
  }

  fun applyTemplate(template: PageTemplate) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.applyPageTemplate(albumId, page.id, template)
    }
  }

  fun updatePageBackground(background: PageBackground, colorHex: Long) {
    val page = currentPage() ?: return
    pushUndoSnapshot(page)
    viewModelScope.launch {
      albumRepository.updatePageBackground(albumId, page.id, background, colorHex)
    }
  }

  fun addNewPage(template: PageTemplate = PageTemplate.SINGLE_LARGE) {
    viewModelScope.launch {
      albumRepository.addPage(albumId, template)
      val lastIdx = album.value?.pages?.size ?: 0
      _currentPageIndex.value = lastIdx
    }
  }

  fun duplicateCurrentPage() {
    val page = currentPage() ?: return
    viewModelScope.launch {
      albumRepository.duplicatePage(albumId, page.id)
      _currentPageIndex.value = (_currentPageIndex.value + 1)
    }
  }

  fun moveCurrentPage(delta: Int) {
    val page = currentPage() ?: return
    val total = album.value?.pages?.size ?: return
    val nextIdx = (_currentPageIndex.value + delta).coerceIn(0, (total - 1).coerceAtLeast(0))
    viewModelScope.launch {
      albumRepository.movePage(albumId, page.id, delta)
      _currentPageIndex.value = nextIdx
    }
  }

  fun deleteCurrentPage() {
    val pages = album.value?.pages ?: return
    if (pages.size <= 1) {
      viewModelScope.launch {
        _events.emit(ViewerUiEvent.ShowMessage("El álbum debe conservar al menos una página."))
      }
      return
    }
    val page = pages.getOrNull(_currentPageIndex.value) ?: return
    viewModelScope.launch {
      albumRepository.deletePage(albumId, page.id)
      _currentPageIndex.value = (_currentPageIndex.value - 1).coerceAtLeast(0)
    }
  }

  fun openOrGenerateMapPage() {
    viewModelScope.launch {
      val mapPageId = albumRepository.addMapPageIfHasLocations(albumId)
      if (mapPageId == null) {
        _events.emit(
          ViewerUiEvent.ShowMessage("Añade fotos con ubicación GPS para generar el mapa de recuerdos.")
        )
        return@launch
      }
      val freshAlbum = albumRepository.getAlbumOnce(albumId)
      val mapIdx = freshAlbum?.pages?.indexOfFirst { it.id == mapPageId } ?: -1
      if (mapIdx >= 0) {
        _currentPageIndex.value = mapIdx
      }
    }
  }

  fun markTipSeen(tipId: String) {
    viewModelScope.launch { settingsDataStore.markTipSeen(tipId) }
  }

  fun exportPdfWithSize(printSize: PrintPageSize = PrintPageSize.A4) {
    viewModelScope.launch {
      _isExporting.value = true
      runCatching { pdfExporter.exportAlbumToPdf(albumId, printSize) }
        .onSuccess { pdfFile ->
          val title = album.value?.title ?: "Álbum"
          val intent =
            shareManager.buildShareFileIntent(
              file = pdfFile,
              mimeType = "application/pdf",
              chooserTitle = "Exportar o imprimir PDF (${printSize.labelEs})",
              shareSubject = "$title (PDF)",
            )
          _events.emit(ViewerUiEvent.LaunchIntent(intent))
        }
        .onFailure {
          _events.emit(ViewerUiEvent.ShowMessage("Error al exportar PDF: ${it.localizedMessage}"))
        }
      _isExporting.value = false
    }
  }

  fun exportPagesAsImages(printSize: PrintPageSize = PrintPageSize.PHOTO_15X21) {
    viewModelScope.launch {
      _isExporting.value = true
      runCatching { pdfExporter.exportPagesAsImages(albumId, printSize) }
        .onSuccess { files ->
          if (files.isEmpty()) {
            _events.emit(ViewerUiEvent.ShowMessage("No hay páginas para exportar."))
          } else {
            val title = album.value?.title ?: "Álbum"
            val intent =
              shareManager.buildShareMultipleFilesIntent(
                files = files,
                mimeType = "image/jpeg",
                chooserTitle = "Exportar ${files.size} página(s) JPEG",
                shareSubject = "$title (Páginas JPEG)",
              )
            _events.emit(ViewerUiEvent.LaunchIntent(intent))
          }
        }
        .onFailure {
          _events.emit(ViewerUiEvent.ShowMessage("Error al exportar imágenes: ${it.localizedMessage}"))
        }
      _isExporting.value = false
    }
  }

  fun shareAlbumPackageFile() {
    viewModelScope.launch {
      _isExporting.value = true
      runCatching { albumPackageManager.exportAlbumPackage(albumId) }
        .onSuccess { pkgFile ->
          val title = album.value?.title ?: "Álbum"
          val intent =
            shareManager.buildShareFileIntent(
              file = pkgFile,
              mimeType = "application/vnd.albumlibro",
              chooserTitle = "Enviar álbum (.albumlibro)",
              shareSubject = "Álbum Libro: $title",
            )
          _events.emit(ViewerUiEvent.LaunchIntent(intent))
        }
        .onFailure {
          _events.emit(ViewerUiEvent.ShowMessage("Error al empaquetar álbum: ${it.localizedMessage}"))
        }
      _isExporting.value = false
    }
  }

  fun backupToDrive(activity: Activity) {
    executeDriveAction(activity, PendingDriveAction.BACKUP, recipientEmail = null)
  }

  fun shareViaDrive(activity: Activity, recipientEmail: String?) {
    val action =
      if (recipientEmail.isNullOrBlank()) PendingDriveAction.SHARE_LINK else PendingDriveAction.SHARE_EMAIL
    executeDriveAction(activity, action, recipientEmail)
  }

  fun inviteCollaborator(activity: Activity, collaboratorEmail: String) {
    if (collaboratorEmail.isBlank()) return
    executeDriveAction(activity, PendingDriveAction.INVITE_COLLABORATOR, collaboratorEmail.trim())
  }

  fun continueDriveActionWithIntentResult(data: Intent?, action: PendingDriveAction) {
    viewModelScope.launch {
      when (val auth = googleAuthManager.handleAuthorizationIntentResult(data)) {
        is DriveAuthState.Authorized -> performAuthorizedDriveAction(auth.accessToken, action)
        is DriveAuthState.Error -> _events.emit(ViewerUiEvent.ShowMessage(auth.message))
        is DriveAuthState.NeedsConsent -> Unit
      }
    }
  }

  fun dismissBackupBanner() {
    driveBackupRepository.clearStatus()
  }

  private fun executeDriveAction(
    activity: Activity,
    action: PendingDriveAction,
    recipientEmail: String?,
  ) {
    pendingShareEmail = recipientEmail
    viewModelScope.launch {
      if (!googleAuthManager.isClientIdConfigured()) {
        _events.emit(
          ViewerUiEvent.ShowMessage(
            "Configura GOOGLE_WEB_CLIENT_ID en Secretos para usar Google Drive."
          )
        )
        return@launch
      }

      when (val signIn = googleAuthManager.signInWithGoogle(activity)) {
        is SignInOutcome.Error -> {
          _events.emit(ViewerUiEvent.ShowMessage(signIn.message))
          return@launch
        }
        is SignInOutcome.Cancelled -> return@launch
        is SignInOutcome.Success -> Unit
      }

      when (val auth = googleAuthManager.requestDriveAuthorization()) {
        is DriveAuthState.Authorized -> performAuthorizedDriveAction(auth.accessToken, action)
        is DriveAuthState.NeedsConsent ->
          _events.emit(ViewerUiEvent.LaunchDriveConsent(auth.pendingIntent, action))
        is DriveAuthState.Error -> _events.emit(ViewerUiEvent.ShowMessage(auth.message))
      }
    }
  }

  private suspend fun performAuthorizedDriveAction(token: String, action: PendingDriveAction) {
    when (action) {
      PendingDriveAction.BACKUP -> {
        driveBackupRepository.backupAlbum(token, albumId)
      }
      PendingDriveAction.SHARE_EMAIL, PendingDriveAction.SHARE_LINK -> {
        val res = driveBackupRepository.shareAlbumOnDrive(token, albumId, pendingShareEmail)
        res.onSuccess { link ->
          val title = album.value?.title ?: "Álbum"
          _events.emit(ViewerUiEvent.LaunchIntent(shareManager.buildShareLinkIntent(link, title)))
        }
      }
      PendingDriveAction.INVITE_COLLABORATOR -> {
        val email = pendingShareEmail ?: return
        val res = driveBackupRepository.inviteCollaboratorOnDrive(token, albumId, email)
        res.onSuccess { link ->
          val title = album.value?.title ?: "Álbum"
          _events.emit(ViewerUiEvent.LaunchIntent(shareManager.buildShareLinkIntent(link, title)))
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    slideshowJob?.cancel()
    BookSoundEffects.stopSlideshowAmbient()
  }
}
