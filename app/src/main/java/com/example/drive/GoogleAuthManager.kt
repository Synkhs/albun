package com.example.drive

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.BuildConfig
import com.example.data.local.SettingsDataStore
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

sealed class DriveAuthState {
  data class Authorized(val accessToken: String) : DriveAuthState()
  data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthState()
  data class Error(val message: String) : DriveAuthState()
}

sealed class SignInOutcome {
  data class Success(val email: String, val displayName: String, val photoUrl: String?) : SignInOutcome()
  data class Cancelled(val message: String) : SignInOutcome()
  data class Error(val message: String) : SignInOutcome()
}

@Singleton
class GoogleAuthManager @Inject constructor(
  @ApplicationContext private val appContext: Context,
  private val settingsDataStore: SettingsDataStore,
) {
  companion object {
    const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    private const val PLACEHOLDER_CLIENT_ID = "YOUR_GOOGLE_WEB_CLIENT_ID"
  }

  private val credentialManager: CredentialManager by lazy { CredentialManager.create(appContext) }

  fun isClientIdConfigured(): Boolean {
    val id = BuildConfig.GOOGLE_WEB_CLIENT_ID
    return id.isNotBlank() && id != PLACEHOLDER_CLIENT_ID
  }

  suspend fun signInWithGoogle(activity: Activity): SignInOutcome {
    if (!isClientIdConfigured()) {
      return SignInOutcome.Error(
        "Falta configurar GOOGLE_WEB_CLIENT_ID en los Secretos de AI Studio o en .env. Consulta las instrucciones en Ajustes."
      )
    }

    val signInOption =
      GetSignInWithGoogleOption.Builder(serverClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID)
        .setNonce(generateNonce())
        .build()

    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    val mutableContext = MutableContextWrapper(activity)

    return try {
      val result = credentialManager.getCredential(request = request, context = mutableContext)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val email = googleCred.id
        val name = googleCred.displayName ?: email.substringBefore("@")
        val photo = googleCred.profilePictureUri?.toString()
        settingsDataStore.saveGoogleAccount(
          email = email,
          name = name,
          photoUrl = photo,
          hasDrivePermission = false,
        )
        SignInOutcome.Success(email = email, displayName = name, photoUrl = photo)
      } else {
        SignInOutcome.Error("Tipo de credencial inesperado al iniciar sesión.")
      }
    } catch (_: GetCredentialCancellationException) {
      SignInOutcome.Cancelled("Inicio de sesión cancelado por el usuario.")
    } catch (e: GetCredentialException) {
      SignInOutcome.Error("No se pudo iniciar sesión con Google: ${e.errorMessage ?: e.localizedMessage}")
    } catch (e: Exception) {
      SignInOutcome.Error("Error al iniciar sesión: ${e.localizedMessage ?: "desconocido"}")
    }
  }

  suspend fun requestDriveAuthorization(): DriveAuthState {
    val authRequest =
      AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
        .build()

    return try {
      val result =
        suspendCancellableCoroutine { cont ->
          Identity.getAuthorizationClient(appContext)
            .authorize(authRequest)
            .addOnSuccessListener { res -> cont.resume(res) }
            .addOnFailureListener { exc -> cont.resumeWithException(exc) }
        }
      if (result.hasResolution() && result.pendingIntent != null) {
        DriveAuthState.NeedsConsent(result.pendingIntent!!)
      } else {
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
          settingsDataStore.setDrivePermission(true)
          DriveAuthState.Authorized(token)
        } else {
          DriveAuthState.Error("No se recibió token de acceso para Google Drive.")
        }
      }
    } catch (e: Exception) {
      DriveAuthState.Error(
        "Error al autorizar Google Drive: ${e.localizedMessage ?: "verifica la configuración OAuth y el SHA-1."}"
      )
    }
  }

  suspend fun handleAuthorizationIntentResult(data: Intent?): DriveAuthState {
    return try {
      val authResult = Identity.getAuthorizationClient(appContext).getAuthorizationResultFromIntent(data)
      val token = authResult.accessToken
      if (!token.isNullOrBlank()) {
        settingsDataStore.setDrivePermission(true)
        DriveAuthState.Authorized(token)
      } else {
        DriveAuthState.Error("Autorización de Google Drive cancelada o sin token.")
      }
    } catch (e: Exception) {
      DriveAuthState.Error("No se completó el permiso de Drive: ${e.localizedMessage ?: "error"}")
    }
  }

  suspend fun signOut() {
    runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
    settingsDataStore.saveGoogleAccount(
      email = null,
      name = null,
      photoUrl = null,
      hasDrivePermission = false,
    )
  }

  private fun generateNonce(): String {
    val bytes = ByteArray(24)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING)
  }
}
