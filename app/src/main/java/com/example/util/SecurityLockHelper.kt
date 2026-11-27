package com.example.util

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest

object SecurityLockHelper {
  private const val SALT = "AlbumLibro_Vault_v2_"

  fun hashPin(pin: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest((SALT + pin.trim()).toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun verifyPin(pin: String, storedHash: String?): Boolean {
    if (storedHash.isNullOrBlank()) return false
    return hashPin(pin) == storedHash
  }

  fun isBiometricAvailable(activity: FragmentActivity): Boolean {
    val manager = BiometricManager.from(activity)
    return manager.canAuthenticate(
      BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.BIOMETRIC_WEAK
    ) == BiometricManager.BIOMETRIC_SUCCESS
  }

  fun promptBiometric(
    activity: FragmentActivity,
    title: String = "Desbloquear álbum privado",
    subtitle: String = "Usa tu huella o rostro para abrir este libro",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback =
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onError(errString.toString())
        }
      }
    val prompt = BiometricPrompt(activity, executor, callback)
    val info =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText("Usar PIN")
        .build()
    prompt.authenticate(info)
  }
}

@Composable
fun AlbumUnlockDialog(
  albumTitle: String,
  storedPinHash: String?,
  biometricEnabled: Boolean,
  onUnlocked: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  var pin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    icon = {
      Icon(
        Icons.Default.Lock,
        contentDescription = "Álbum protegido",
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text("Álbum protegido") },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          "Introduce tu PIN para abrir \"$albumTitle\".",
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
          value = pin,
          onValueChange = {
            if (it.length <= 6 && it.all(Char::isDigit)) {
              pin = it
              errorText = null
            }
          },
          label = { Text("PIN (4-6 dígitos)") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("unlock_pin_input"),
        )
        if (errorText != null) {
          Spacer(Modifier.height(6.dp))
          Text(
            errorText!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.labelMedium,
          )
        }
        if (biometricEnabled && activity != null && SecurityLockHelper.isBiometricAvailable(activity)) {
          Spacer(Modifier.height(12.dp))
          OutlinedButton(
            onClick = {
              SecurityLockHelper.promptBiometric(
                activity = activity,
                onSuccess = onUnlocked,
                onError = { msg -> errorText = msg },
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("biometric_unlock_button"),
          ) {
            Icon(Icons.Default.Fingerprint, contentDescription = null)
            Spacer(Modifier.padding(horizontal = 4.dp))
            Text("Desbloquear con biometría")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (SecurityLockHelper.verifyPin(pin, storedPinHash)) {
            onUnlocked()
          } else {
            errorText = "PIN incorrecto"
          }
        },
        modifier = Modifier.testTag("confirm_unlock_pin_button"),
      ) {
        Text("Abrir")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}
