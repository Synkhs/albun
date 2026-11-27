package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppSettings
import com.example.domain.model.PhotoQuality
import com.example.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "album_libro_prefs")

@Singleton
class SettingsDataStore @Inject constructor(@ApplicationContext private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val PHOTO_QUALITY = stringPreferencesKey("photo_quality")
    val AUTO_BACKUP_WIFI = booleanPreferencesKey("auto_backup_wifi")
    val LANGUAGE = stringPreferencesKey("language")
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val SLIDESHOW_INTERVAL_SEC = intPreferencesKey("slideshow_interval_sec")
    val SEEN_TIPS = stringSetPreferencesKey("seen_tips")
    val SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
    val SIGNED_IN_NAME = stringPreferencesKey("signed_in_name")
    val SIGNED_IN_PHOTO = stringPreferencesKey("signed_in_photo")
    val HAS_DRIVE_PERMISSION = booleanPreferencesKey("has_drive_permission")
    val LAST_GLOBAL_BACKUP_AT = longPreferencesKey("last_global_backup_at")
  }

  val settingsFlow: Flow<AppSettings> =
    context.dataStore.data.map { prefs ->
      AppSettings(
        themeMode =
          runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM),
        photoQuality =
          runCatching { PhotoQuality.valueOf(prefs[Keys.PHOTO_QUALITY] ?: PhotoQuality.HIGH.name) }
            .getOrDefault(PhotoQuality.HIGH),
        autoBackupWifiOnly = prefs[Keys.AUTO_BACKUP_WIFI] ?: false,
        language =
          runCatching { AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: AppLanguage.ES.name) }
            .getOrDefault(AppLanguage.ES),
        soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
        pinHash = prefs[Keys.PIN_HASH],
        biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
        slideshowIntervalSec = (prefs[Keys.SLIDESHOW_INTERVAL_SEC] ?: 5).coerceIn(2, 20),
        seenTips = prefs[Keys.SEEN_TIPS] ?: emptySet(),
        signedInEmail = prefs[Keys.SIGNED_IN_EMAIL],
        signedInName = prefs[Keys.SIGNED_IN_NAME],
        signedInPhotoUrl = prefs[Keys.SIGNED_IN_PHOTO],
        hasDrivePermission = prefs[Keys.HAS_DRIVE_PERMISSION] ?: false,
        lastGlobalBackupAt = prefs[Keys.LAST_GLOBAL_BACKUP_AT],
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setPhotoQuality(quality: PhotoQuality) {
    context.dataStore.edit { it[Keys.PHOTO_QUALITY] = quality.name }
  }

  suspend fun setAutoBackupWifiOnly(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_BACKUP_WIFI] = enabled }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
  }

  suspend fun setCompletedOnboarding(completed: Boolean) {
    context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
  }

  suspend fun setPinHash(pinHash: String?) {
    context.dataStore.edit { prefs ->
      if (pinHash.isNullOrBlank()) {
        prefs.remove(Keys.PIN_HASH)
        prefs[Keys.BIOMETRIC_ENABLED] = false
      } else {
        prefs[Keys.PIN_HASH] = pinHash
      }
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setSlideshowIntervalSec(seconds: Int) {
    context.dataStore.edit { it[Keys.SLIDESHOW_INTERVAL_SEC] = seconds.coerceIn(2, 20) }
  }

  suspend fun markTipSeen(tipId: String) {
    context.dataStore.edit { prefs ->
      val current = prefs[Keys.SEEN_TIPS] ?: emptySet()
      prefs[Keys.SEEN_TIPS] = current + tipId
    }
  }

  suspend fun saveGoogleAccount(
    email: String?,
    name: String?,
    photoUrl: String?,
    hasDrivePermission: Boolean,
  ) {
    context.dataStore.edit { prefs ->
      if (email != null) prefs[Keys.SIGNED_IN_EMAIL] = email else prefs.remove(Keys.SIGNED_IN_EMAIL)
      if (name != null) prefs[Keys.SIGNED_IN_NAME] = name else prefs.remove(Keys.SIGNED_IN_NAME)
      if (photoUrl != null) prefs[Keys.SIGNED_IN_PHOTO] = photoUrl else prefs.remove(Keys.SIGNED_IN_PHOTO)
      prefs[Keys.HAS_DRIVE_PERMISSION] = hasDrivePermission
    }
  }

  suspend fun setDrivePermission(granted: Boolean) {
    context.dataStore.edit { it[Keys.HAS_DRIVE_PERMISSION] = granted }
  }

  suspend fun setLastGlobalBackupAt(timestamp: Long) {
    context.dataStore.edit { it[Keys.LAST_GLOBAL_BACKUP_AT] = timestamp }
  }
}
