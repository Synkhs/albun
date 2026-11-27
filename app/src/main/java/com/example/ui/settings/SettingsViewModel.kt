package com.example.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SettingsDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.PhotoQuality
import com.example.domain.model.ThemeMode
import com.example.drive.AutoBackupWorker
import com.example.drive.BackupProgressState
import com.example.drive.DriveAuthState
import com.example.drive.DriveBackupRepository
import com.example.drive.DriveFileItem
import com.example.drive.GoogleAuthManager
import com.example.drive.SignInOutcome
import com.example.share.AlbumPackageManager
import com.example.share.ImportConflictResolution
import com.example.share.StagedImportAlbum
import com.example.util.SecurityLockHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class SettingsUiEvent {
  data class ShowMessage(val text: String) : SettingsUiEvent()
  data class LaunchDriveConsent(
    val pendingIntent: android.app.PendingIntent,
    val action: PendingSettingsDriveAction,
  ) : SettingsUiEvent()
}

enum class PendingSettingsDriveAction {
  CONNECT_DRIVE,
  BACKUP_ALL,
  LIST_BACKUPS,
  RESTORE_FILE,
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
  @ApplicationContext private val appContext: Context,
  private val settingsDataStore: SettingsDataStore,
  private val googleAuthManager: GoogleAuthManager,
  private val driveBackupRepository: DriveBackupRepository,
  private val albumPackageManager: AlbumPackageManager,
) : ViewModel() {

  val settings: StateFlow<AppSettings> =
    settingsDataStore.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      AppSettings(),
    )

  val backupProgress: StateFlow<BackupProgressState> = driveBackupRepository.progressState

  private val _driveBackups = MutableStateFlow<List<DriveFileItem>>(emptyList())
  val driveBackups: StateFlow<List<DriveFileItem>> = _driveBackups.asStateFlow()

  private val _showBackupsSheet = MutableStateFlow(false)
  val showBackupsSheet: StateFlow<Boolean> = _showBackupsSheet.asStateFlow()

  private val _stagedRestore = MutableStateFlow<StagedImportAlbum?>(null)
  val stagedRestore: StateFlow<StagedImportAlbum?> = _stagedRestore.asStateFlow()

  private val _events = MutableSharedFlow<SettingsUiEvent>()
  val events = _events.asSharedFlow()

  private var pendingRestoreFileId: String? = null

  val isGoogleClientConfigured: Boolean
    get() = googleAuthManager.isClientIdConfigured()

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
  }

  fun setPhotoQuality(quality: PhotoQuality) {
    viewModelScope.launch { settingsDataStore.setPhotoQuality(quality) }
  }

  fun setAutoBackupWifiOnly(enabled: Boolean) {
    viewModelScope.launch {
      settingsDataStore.setAutoBackupWifiOnly(enabled)
      AutoBackupWorker.scheduleWifiBackup(appContext, enabled)
    }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { settingsDataStore.setLanguage(language) }
  }

  fun setSoundEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.setSoundEnabled(enabled) }
  }

  fun setHapticsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.setHapticsEnabled(enabled) }
  }

  fun setSlideshowIntervalSec(seconds: Int) {
    viewModelScope.launch { settingsDataStore.setSlideshowIntervalSec(seconds) }
  }

  fun setPin(newPin: String) {
    val clean = newPin.trim()
    if (clean.length !in 4..6 || !clean.all(Char::isDigit)) {
      viewModelScope.launch {
        _events.emit(SettingsUiEvent.ShowMessage("El PIN debe tener entre 4 y 6 dígitos."))
      }
      return
    }
    viewModelScope.launch {
      settingsDataStore.setPinHash(SecurityLockHelper.hashPin(clean))
      _events.emit(SettingsUiEvent.ShowMessage("PIN de seguridad guardado."))
    }
  }

  fun clearPin() {
    viewModelScope.launch {
      settingsDataStore.setPinHash(null)
      _events.emit(SettingsUiEvent.ShowMessage("PIN eliminado."))
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsDataStore.setBiometricEnabled(enabled) }
  }

  fun replayOnboarding() {
    viewModelScope.launch { settingsDataStore.setCompletedOnboarding(false) }
  }

  fun signInAndAuthorizeDrive(activity: Activity) {
    viewModelScope.launch {
      when (val signIn = googleAuthManager.signInWithGoogle(activity)) {
        is SignInOutcome.Success -> requestDriveFor(PendingSettingsDriveAction.CONNECT_DRIVE)
        is SignInOutcome.Cancelled -> Unit
        is SignInOutcome.Error -> _events.emit(SettingsUiEvent.ShowMessage(signIn.message))
      }
    }
  }

  fun signOut() {
    viewModelScope.launch {
      googleAuthManager.signOut()
      AutoBackupWorker.scheduleWifiBackup(appContext, false)
      _events.emit(SettingsUiEvent.ShowMessage("Sesión de Google cerrada."))
    }
  }

  fun backupAllNow(activity: Activity) {
    ensureSignedInAndRun(activity, PendingSettingsDriveAction.BACKUP_ALL)
  }

  fun loadDriveBackups(activity: Activity) {
    ensureSignedInAndRun(activity, PendingSettingsDriveAction.LIST_BACKUPS)
  }

  fun restoreFromDrive(fileId: String) {
    pendingRestoreFileId = fileId
    viewModelScope.launch { requestDriveFor(PendingSettingsDriveAction.RESTORE_FILE) }
  }

  fun dismissBackupsSheet() {
    _showBackupsSheet.value = false
  }

  fun confirmRestore(resolution: ImportConflictResolution, readOnly: Boolean) {
    val staged = _stagedRestore.value ?: return
    viewModelScope.launch {
      runCatching { albumPackageManager.finalizeImport(staged, resolution, readOnly) }
        .onSuccess {
          _stagedRestore.value = null
          _showBackupsSheet.value = false
          _events.emit(SettingsUiEvent.ShowMessage("Álbum restaurado desde Google Drive."))
        }
        .onFailure {
          _events.emit(SettingsUiEvent.ShowMessage("Error al restaurar: ${it.localizedMessage}"))
        }
    }
  }

  fun cancelRestore() {
    _stagedRestore.value?.let { albumPackageManager.discardStaged(it) }
    _stagedRestore.value = null
  }

  fun handleDriveConsentResult(data: Intent?, action: PendingSettingsDriveAction) {
    viewModelScope.launch {
      when (val auth = googleAuthManager.handleAuthorizationIntentResult(data)) {
        is DriveAuthState.Authorized -> executeWithToken(auth.accessToken, action)
        is DriveAuthState.Error -> _events.emit(SettingsUiEvent.ShowMessage(auth.message))
        is DriveAuthState.NeedsConsent -> Unit
      }
    }
  }

  private fun ensureSignedInAndRun(activity: Activity, action: PendingSettingsDriveAction) {
    viewModelScope.launch {
      if (settings.value.signedInEmail == null) {
        when (val res = googleAuthManager.signInWithGoogle(activity)) {
          is SignInOutcome.Success -> requestDriveFor(action)
          is SignInOutcome.Cancelled -> return@launch
          is SignInOutcome.Error -> _events.emit(SettingsUiEvent.ShowMessage(res.message))
        }
      } else {
        requestDriveFor(action)
      }
    }
  }

  private suspend fun requestDriveFor(action: PendingSettingsDriveAction) {
    when (val auth = googleAuthManager.requestDriveAuthorization()) {
      is DriveAuthState.Authorized -> executeWithToken(auth.accessToken, action)
      is DriveAuthState.NeedsConsent ->
        _events.emit(SettingsUiEvent.LaunchDriveConsent(auth.pendingIntent, action))
      is DriveAuthState.Error -> _events.emit(SettingsUiEvent.ShowMessage(auth.message))
    }
  }

  private suspend fun executeWithToken(token: String, action: PendingSettingsDriveAction) {
    when (action) {
      PendingSettingsDriveAction.CONNECT_DRIVE -> {
        _events.emit(SettingsUiEvent.ShowMessage("Cuenta conectada y permiso de Google Drive activo."))
      }
      PendingSettingsDriveAction.BACKUP_ALL -> {
        driveBackupRepository.backupAllPending(token)
      }
      PendingSettingsDriveAction.LIST_BACKUPS -> {
        driveBackupRepository.listAvailableBackups(token)
          .onSuccess { list ->
            _driveBackups.value = list
            _showBackupsSheet.value = true
          }
          .onFailure {
            _events.emit(SettingsUiEvent.ShowMessage(it.localizedMessage ?: "Error al consultar Drive."))
          }
      }
      PendingSettingsDriveAction.RESTORE_FILE -> {
        val fileId = pendingRestoreFileId ?: return
        driveBackupRepository.downloadAndStageBackup(token, fileId)
          .onSuccess { staged -> _stagedRestore.value = staged }
          .onFailure {
            _events.emit(SettingsUiEvent.ShowMessage(it.localizedMessage ?: "Error al descargar copia."))
          }
      }
    }
  }
}
