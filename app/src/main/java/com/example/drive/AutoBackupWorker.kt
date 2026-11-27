package com.example.drive

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.SettingsDataStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

@HiltWorker
class AutoBackupWorker @AssistedInject constructor(
  @Assisted appContext: Context,
  @Assisted params: WorkerParameters,
  private val googleAuthManager: GoogleAuthManager,
  private val driveBackupRepository: DriveBackupRepository,
  private val settingsDataStore: SettingsDataStore,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val settings = settingsDataStore.settingsFlow.first()
    if (!settings.autoBackupWifiOnly || settings.signedInEmail == null) {
      return Result.success()
    }
    return when (val auth = googleAuthManager.requestDriveAuthorization()) {
      is DriveAuthState.Authorized -> {
        val backupRes = driveBackupRepository.backupAllPending(auth.accessToken)
        if (backupRes.isSuccess) Result.success() else Result.retry()
      }
      is DriveAuthState.NeedsConsent -> Result.success()
      is DriveAuthState.Error -> Result.retry()
    }
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "album_libro_wifi_auto_backup"
    private const val IMMEDIATE_WORK_NAME = "album_libro_wifi_immediate_backup"

    fun scheduleWifiBackup(context: Context, enabled: Boolean) {
      val wm = WorkManager.getInstance(context)
      if (!enabled) {
        wm.cancelUniqueWork(PERIODIC_WORK_NAME)
        wm.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        return
      }
      val constraints =
        Constraints.Builder()
          .setRequiredNetworkType(NetworkType.UNMETERED)
          .build()
      val periodic =
        PeriodicWorkRequestBuilder<AutoBackupWorker>(6, TimeUnit.HOURS)
          .setConstraints(constraints)
          .build()
      wm.enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        periodic,
      )
    }

    fun triggerImmediateIfEnabled(context: Context) {
      val constraints =
        Constraints.Builder()
          .setRequiredNetworkType(NetworkType.UNMETERED)
          .build()
      val request =
        OneTimeWorkRequestBuilder<AutoBackupWorker>()
          .setConstraints(constraints)
          .build()
      WorkManager.getInstance(context)
        .enqueueUniqueWork(IMMEDIATE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
  }
}
