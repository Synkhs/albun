package com.example.ui.bookshelf

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AlbumRepository
import com.example.data.repository.MagicAutoAlbumReport
import com.example.domain.model.Album
import com.example.domain.model.AppSettings
import com.example.domain.model.ElementType
import com.example.drive.BackupProgressState
import com.example.drive.DriveAuthState
import com.example.drive.DriveBackupRepository
import com.example.drive.GoogleAuthManager
import com.example.drive.SignInOutcome
import com.example.share.AlbumPackageManager
import com.example.share.ImportConflictResolution
import com.example.share.PdfExporter
import com.example.share.ShareManager
import com.example.share.StagedImportAlbum
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class ShelfUiEvent {
  data class ShowMessage(val message: String) : ShelfUiEvent()
  data class LaunchIntent(val intent: Intent) : ShelfUiEvent()
  data class LaunchDriveConsent(val pendingIntent: android.app.PendingIntent, val action: PendingShelfDriveAction) : ShelfUiEvent()
  data class OpenAlbum(val albumId: String) : ShelfUiEvent()
  data class MagicAlbumCreated(val report: MagicAutoAlbumReport) : ShelfUiEvent()
}

sealed class PendingShelfDriveAction {
  data class BackupAlbum(val albumId: String) : PendingShelfDriveAction()
  data class ImportFromDriveId(val fileId: String) : PendingShelfDriveAction()
}

data class OnThisDayMemory(
  val albumId: String,
  val albumTitle: String,
  val photoFile: File,
  val subtitle: String,
)

@HiltViewModel
class BookshelfViewModel @Inject constructor(
  private val albumRepository: AlbumRepository,
  private val albumPackageManager: AlbumPackageManager,
  private val pdfExporter: PdfExporter,
  private val shareManager: ShareManager,
  private val googleAuthManager: GoogleAuthManager,
  private val driveBackupRepository: DriveBackupRepository,
  private val mediaStorageManager: MediaStorageManager,
  private val settingsDataStore: SettingsDataStore,
) : ViewModel() {

  val albums: StateFlow<List<Album>> =
    albumRepository
      .observeAllAlbums()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings: StateFlow<AppSettings> =
    settingsDataStore.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )

  val backupProgress: StateFlow<BackupProgressState> = driveBackupRepository.progressState

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _favoritesOnly = MutableStateFlow(false)
  val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

  private val _selectedTag = MutableStateFlow<String?>(null)
  val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

  private val _isGridMode = MutableStateFlow(false)
  val isGridMode: StateFlow<Boolean> = _isGridMode.asStateFlow()

  val filteredAlbums: StateFlow<List<Album>> =
    combine(albums, _searchQuery, _favoritesOnly, _selectedTag) { list, query, favs, tag ->
      val q = query.trim().lowercase()
      list.filter { album ->
        val matchesQuery =
          q.isBlank() ||
            album.title.lowercase().contains(q) ||
            album.subtitle.lowercase().contains(q) ||
            album.tags.any { it.lowercase().contains(q) }
        val matchesFav = !favs || album.isFavorite
        val matchesTag = tag == null || tag in album.tags
        matchesQuery && matchesFav && matchesTag
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val _stagedImport = MutableStateFlow<StagedImportAlbum?>(null)
  val stagedImport: StateFlow<StagedImportAlbum?> = _stagedImport.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _events = MutableSharedFlow<ShelfUiEvent>()
  val events = _events.asSharedFlow()

  fun setSearchQuery(q: String) {
    _searchQuery.value = q
  }

  fun toggleFavoritesFilter() {
    _favoritesOnly.value = !_favoritesOnly.value
  }

  fun selectTagFilter(tag: String?) {
    _selectedTag.value = if (_selectedTag.value == tag) null else tag
  }

  fun toggleViewMode() {
    _isGridMode.value = !_isGridMode.value
  }

  fun resolveCoverPhotoFile(album: Album): File? {
    val name = album.coverDecor.coverPhotoName ?: return null
    return mediaStorageManager.getOriginalFile(album.id, name).takeIf { it.exists() }
  }

  fun computeOnThisDayMemory(allAlbums: List<Album>): OnThisDayMemory? {
    val todayCal = Calendar.getInstance()
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val photoCal = Calendar.getInstance()

    for (album in allAlbums) {
      if (album.isLocked) continue
      for (page in album.pages) {
        for (el in page.elements) {
          if (el.type == ElementType.PHOTO) {
            val file = mediaStorageManager.getBestDisplayFile(album.id, el.originalImageName, el.editedImageName)
            if (file != null && file.exists()) {
              val taken = el.dateTakenMillis
              if (taken != null) {
                photoCal.timeInMillis = taken
                if (
                  photoCal.get(Calendar.MONTH) == todayMonth &&
                  photoCal.get(Calendar.DAY_OF_MONTH) == todayDay
                ) {
                  val yr = photoCal.get(Calendar.YEAR)
                  return OnThisDayMemory(album.id, album.title, file, "Un día como hoy en $yr")
                }
              }
            }
          }
        }
      }
    }

    // Friendly featured memory fallback from user's real photos if none matches exact day
    for (album in allAlbums) {
      if (album.isLocked) continue
      val photo = album.pages.flatMap { it.elements }.firstOrNull { it.type == ElementType.PHOTO }
      val file = photo?.let { mediaStorageManager.getBestDisplayFile(album.id, it.originalImageName, it.editedImageName) }
      if (file != null && file.exists()) {
        return OnThisDayMemory(album.id, album.title, file, "Recuerdo destacado de tu biblioteca")
      }
    }
    return null
  }

  fun toggleFavorite(albumId: String) {
    viewModelScope.launch { albumRepository.toggleFavorite(albumId) }
  }

  fun toggleAlbumLock(albumId: String) {
    viewModelScope.launch {
      if (settings.value.pinHash.isNullOrBlank()) {
        _events.emit(
          ShelfUiEvent.ShowMessage("Configura primero un PIN en Ajustes para proteger álbumes.")
        )
        return@launch
      }
      albumRepository.toggleAlbumLock(albumId)
    }
  }

  fun moveAlbumOrder(albumId: String, delta: Int) {
    val list = albums.value.map { it.id }.toMutableList()
    val idx = list.indexOf(albumId)
    val target = (idx + delta).coerceIn(0, list.lastIndex)
    if (idx < 0 || idx == target) return
    val moved = list.removeAt(idx)
    list.add(target, moved)
    viewModelScope.launch { albumRepository.reorderAlbums(list) }
  }

  fun createMagicAutoAlbum(
    title: String,
    uris: List<Uri>,
    skipDuplicates: Boolean,
    skipBlurry: Boolean,
  ) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      _isBusy.value = true
      val author = settings.value.signedInName ?: settings.value.signedInEmail ?: ""
      runCatching {
        albumRepository.createMagicAutoAlbum(
          title = title,
          author = author,
          uris = uris,
          skipDuplicates = skipDuplicates,
          skipBlurry = skipBlurry,
        )
      }.onSuccess { report ->
        _events.emit(ShelfUiEvent.MagicAlbumCreated(report))
      }.onFailure {
        _events.emit(ShelfUiEvent.ShowMessage("No se pudo crear el álbum mágico: ${it.localizedMessage}"))
      }
      _isBusy.value = false
    }
  }

  fun renameAlbum(albumId: String, newTitle: String) {
    viewModelScope.launch {
      albumRepository.renameAlbum(albumId, newTitle)
    }
  }

  fun duplicateAlbum(albumId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      albumRepository.duplicateAlbum(albumId)
      _isBusy.value = false
      _events.emit(ShelfUiEvent.ShowMessage("Álbum duplicado en tu estantería."))
    }
  }

  fun deleteAlbum(albumId: String) {
    viewModelScope.launch {
      albumRepository.deleteAlbum(albumId)
      _events.emit(ShelfUiEvent.ShowMessage("Álbum eliminado."))
    }
  }

  fun exportAlbumPackage(albumId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      runCatching { albumPackageManager.exportAlbumPackage(albumId) }
        .onSuccess { file ->
          val title = albums.value.find { it.id == albumId }?.title ?: "Álbum"
          _events.emit(
            ShelfUiEvent.LaunchIntent(
              shareManager.buildShareFileIntent(
                file = file,
                mimeType = "application/vnd.albumlibro",
                chooserTitle = "Compartir álbum (.albumlibro)",
                shareSubject = "Álbum Libro: $title",
              )
            )
          )
        }
        .onFailure {
          _events.emit(ShelfUiEvent.ShowMessage("Error al exportar: ${it.localizedMessage}"))
        }
      _isBusy.value = false
    }
  }

  fun exportAlbumPdf(albumId: String) {
    viewModelScope.launch {
      _isBusy.value = true
      runCatching { pdfExporter.exportAlbumToPdf(albumId) }
        .onSuccess { file ->
          val title = albums.value.find { it.id == albumId }?.title ?: "Álbum"
          _events.emit(
            ShelfUiEvent.LaunchIntent(
              shareManager.buildShareFileIntent(
                file = file,
                mimeType = "application/pdf",
                chooserTitle = "Exportar o imprimir PDF",
                shareSubject = "$title (PDF)",
              )
            )
          )
        }
        .onFailure {
          _events.emit(ShelfUiEvent.ShowMessage("Error al generar PDF: ${it.localizedMessage}"))
        }
      _isBusy.value = false
    }
  }

  fun stageImportFromUri(uri: Uri) {
    viewModelScope.launch {
      _isBusy.value = true
      runCatching { albumPackageManager.stageImportFromUri(uri) }
        .onSuccess { staged -> _stagedImport.value = staged }
        .onFailure {
          _events.emit(
            ShelfUiEvent.ShowMessage(
              it.localizedMessage ?: "No se pudo leer el paquete .albumlibro."
            )
          )
        }
      _isBusy.value = false
    }
  }

  fun confirmImport(resolution: ImportConflictResolution, readOnly: Boolean) {
    val staged = _stagedImport.value ?: return
    viewModelScope.launch {
      _isBusy.value = true
      runCatching { albumPackageManager.finalizeImport(staged, resolution, readOnly) }
        .onSuccess { importedId ->
          _stagedImport.value = null
          _events.emit(ShelfUiEvent.ShowMessage("Álbum importado correctamente."))
          _events.emit(ShelfUiEvent.OpenAlbum(importedId))
        }
        .onFailure {
          _events.emit(ShelfUiEvent.ShowMessage("Error al importar: ${it.localizedMessage}"))
        }
      _isBusy.value = false
    }
  }

  fun cancelImport() {
    _stagedImport.value?.let { albumPackageManager.discardStaged(it) }
    _stagedImport.value = null
  }

  fun backupAlbumToDrive(activity: Activity, albumId: String) {
    launchDriveAction(activity, PendingShelfDriveAction.BackupAlbum(albumId))
  }

  fun importFromDriveLink(activity: Activity, driveFileId: String) {
    launchDriveAction(activity, PendingShelfDriveAction.ImportFromDriveId(driveFileId))
  }

  fun handleDriveConsentResult(data: Intent?, action: PendingShelfDriveAction) {
    viewModelScope.launch {
      when (val auth = googleAuthManager.handleAuthorizationIntentResult(data)) {
        is DriveAuthState.Authorized -> performDriveAction(auth.accessToken, action)
        is DriveAuthState.Error -> _events.emit(ShelfUiEvent.ShowMessage(auth.message))
        is DriveAuthState.NeedsConsent -> Unit
      }
    }
  }

  fun clearBackupBanner() {
    driveBackupRepository.clearStatus()
  }

  private fun launchDriveAction(activity: Activity, action: PendingShelfDriveAction) {
    viewModelScope.launch {
      if (!googleAuthManager.isClientIdConfigured()) {
        _events.emit(
          ShelfUiEvent.ShowMessage(
            "Configura GOOGLE_WEB_CLIENT_ID en Secretos para usar Google Drive."
          )
        )
        return@launch
      }
      when (val signIn = googleAuthManager.signInWithGoogle(activity)) {
        is SignInOutcome.Error -> {
          _events.emit(ShelfUiEvent.ShowMessage(signIn.message))
          return@launch
        }
        is SignInOutcome.Cancelled -> return@launch
        is SignInOutcome.Success -> Unit
      }
      when (val auth = googleAuthManager.requestDriveAuthorization()) {
        is DriveAuthState.Authorized -> performDriveAction(auth.accessToken, action)
        is DriveAuthState.NeedsConsent ->
          _events.emit(ShelfUiEvent.LaunchDriveConsent(auth.pendingIntent, action))
        is DriveAuthState.Error -> _events.emit(ShelfUiEvent.ShowMessage(auth.message))
      }
    }
  }

  private suspend fun performDriveAction(token: String, action: PendingShelfDriveAction) {
    when (action) {
      is PendingShelfDriveAction.BackupAlbum -> driveBackupRepository.backupAlbum(token, action.albumId)
      is PendingShelfDriveAction.ImportFromDriveId -> {
        val stagedRes = driveBackupRepository.downloadAndStageBackup(token, action.fileId)
        stagedRes
          .onSuccess { staged -> _stagedImport.value = staged }
          .onFailure {
            _events.emit(ShelfUiEvent.ShowMessage(it.localizedMessage ?: "No se pudo descargar el álbum de Drive."))
          }
      }
    }
  }
}
