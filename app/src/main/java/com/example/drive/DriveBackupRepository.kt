package com.example.drive

import android.content.Context
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AlbumRepository
import com.example.share.AlbumPackageManager
import com.example.share.StagedImportAlbum
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

sealed class BackupProgressState {
  data object Idle : BackupProgressState()
  data class Running(val message: String, val progress: Float) : BackupProgressState()
  data class Success(val message: String) : BackupProgressState()
  data class Error(val message: String, val retryAlbumId: String? = null) : BackupProgressState()
}

@Singleton
class DriveBackupRepository @Inject constructor(
  @ApplicationContext private val context: Context,
  private val driveApiService: DriveApiService,
  private val albumRepository: AlbumRepository,
  private val albumPackageManager: AlbumPackageManager,
  private val mediaStorageManager: MediaStorageManager,
  private val settingsDataStore: SettingsDataStore,
) {
  private val _progressState = MutableStateFlow<BackupProgressState>(BackupProgressState.Idle)
  val progressState: StateFlow<BackupProgressState> = _progressState.asStateFlow()

  fun clearStatus() {
    _progressState.value = BackupProgressState.Idle
  }

  suspend fun backupAlbum(accessToken: String, albumId: String): Result<String> {
    val album = albumRepository.getAlbumOnce(albumId)
      ?: return Result.failure(IllegalStateException("Álbum no encontrado."))
    val settings = settingsDataStore.settingsFlow.first()
    val author = album.createdBy.ifBlank { settings.signedInName ?: settings.signedInEmail ?: "" }

    return try {
      _progressState.value = BackupProgressState.Running("Empaquetando \"${album.title}\"…", 0.1f)
      val pkg = albumPackageManager.exportAlbumPackage(albumId = albumId, overrideCreatedBy = author)
      try {
        val uploaded =
          retryWithBackoff(maxAttempts = 3) { attempt ->
            _progressState.value =
              BackupProgressState.Running(
                if (attempt > 1) "Reintentando subida (${attempt}/3)…" else "Subiendo a Google Drive…",
                0.2f,
              )
            driveApiService.uploadAlbumPackage(
              accessToken = accessToken,
              albumId = album.id,
              albumTitle = album.title,
              packageFile = pkg,
              existingDriveFileId = album.driveFileId,
            ) { pct ->
              _progressState.value =
                BackupProgressState.Running("Subiendo \"${album.title}\"…", 0.2f + pct * 0.78f)
            }
          }

        val now = System.currentTimeMillis()
        albumRepository.markAlbumBackedUp(albumId, uploaded.id, now)
        settingsDataStore.setLastGlobalBackupAt(now)
        _progressState.value = BackupProgressState.Success("Copia de \"${album.title}\" guardada en Drive.")
        Result.success(uploaded.id)
      } finally {
        pkg.delete()
      }
    } catch (e: Exception) {
      val msg = e.localizedMessage ?: "Error de conexión con Google Drive."
      _progressState.value = BackupProgressState.Error(msg, retryAlbumId = albumId)
      Result.failure(e)
    }
  }

  suspend fun backupAllPending(accessToken: String): Result<Int> {
    val pending = albumRepository.getAlbumsNeedingBackup()
    if (pending.isEmpty()) {
      _progressState.value = BackupProgressState.Success("Todos los álbumes están al día en Drive.")
      return Result.success(0)
    }
    var count = 0
    for (album in pending) {
      val res = backupAlbum(accessToken, album.id)
      if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IOException("Error de respaldo"))
      count++
    }
    _progressState.value = BackupProgressState.Success("Se respaldaron $count álbum(es) en Drive.")
    return Result.success(count)
  }

  suspend fun listAvailableBackups(accessToken: String): Result<List<DriveFileItem>> =
    runCatching {
      retryWithBackoff(2) { driveApiService.listAlbumBackups(accessToken) }
    }

  suspend fun downloadAndStageBackup(accessToken: String, driveFileId: String): Result<StagedImportAlbum> {
    val tempFile = File(context.cacheDir, "drive_dl_${UUID.randomUUID()}.albumlibro")
    return try {
      _progressState.value = BackupProgressState.Running("Descargando desde Google Drive…", 0.1f)
      retryWithBackoff(3) {
        driveApiService.downloadFile(accessToken, driveFileId, tempFile) { pct ->
          _progressState.value = BackupProgressState.Running("Descargando álbum…", 0.1f + pct * 0.8f)
        }
      }
      val staged = albumPackageManager.stageImportFromFile(tempFile)
      _progressState.value = BackupProgressState.Idle
      Result.success(staged)
    } catch (e: Exception) {
      _progressState.value = BackupProgressState.Error(e.localizedMessage ?: "No se pudo descargar desde Drive.")
      Result.failure(e)
    } finally {
      tempFile.delete()
    }
  }

  suspend fun shareAlbumOnDrive(
    accessToken: String,
    albumId: String,
    recipientEmail: String?,
  ): Result<String> {
    return try {
      val uploadResult = backupAlbum(accessToken, albumId)
      val fileId = uploadResult.getOrThrow()
      _progressState.value = BackupProgressState.Running("Configurando permisos en Drive…", 0.92f)
      val link = driveApiService.grantReadPermission(accessToken, fileId, recipientEmail)
      _progressState.value = BackupProgressState.Success("Enlace de lectura generado correctamente.")
      Result.success(link)
    } catch (e: Exception) {
      val msg = e.localizedMessage ?: "No se pudo compartir en Google Drive."
      _progressState.value = BackupProgressState.Error(msg, retryAlbumId = albumId)
      Result.failure(e)
    }
  }

  suspend fun inviteCollaboratorOnDrive(
    accessToken: String,
    albumId: String,
    collaboratorEmail: String,
  ): Result<String> {
    return try {
      val uploadResult = backupAlbum(accessToken, albumId)
      val fileId = uploadResult.getOrThrow()
      _progressState.value = BackupProgressState.Running("Invitando colaborador…", 0.92f)
      val link =
        driveApiService.grantReadPermission(
          accessToken = accessToken,
          fileId = fileId,
          recipientEmail = collaboratorEmail,
          role = "writer",
        )
      albumRepository.addCollaborator(albumId, collaboratorEmail)
      _progressState.value = BackupProgressState.Success("Colaborador invitado a editar en Drive.")
      Result.success(link)
    } catch (e: Exception) {
      val msg = e.localizedMessage ?: "No se pudo invitar al colaborador."
      _progressState.value = BackupProgressState.Error(msg, retryAlbumId = albumId)
      Result.failure(e)
    }
  }

  private suspend fun <T> retryWithBackoff(maxAttempts: Int, block: suspend (Int) -> T): T {
    var attempt = 1
    var delayMs = 800L
    while (true) {
      try {
        return block(attempt)
      } catch (e: IOException) {
        if (attempt >= maxAttempts) throw e
        delay(delayMs)
        delayMs *= 2
        attempt++
      }
    }
  }
}
