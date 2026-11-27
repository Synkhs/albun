package com.example.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.AppLanguage
import com.example.domain.model.PhotoQuality
import com.example.domain.model.ThemeMode
import com.example.drive.BackupProgressState
import com.example.share.ImportConflictResolution
import com.example.ui.theme.frostedEditorialBar
import com.example.util.SecurityLockHelper
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  onNavigateBack: () -> Unit,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val backupProgress by viewModel.backupProgress.collectAsStateWithLifecycle()
  val driveBackups by viewModel.driveBackups.collectAsStateWithLifecycle()
  val showBackupsSheet by viewModel.showBackupsSheet.collectAsStateWithLifecycle()
  val stagedRestore by viewModel.stagedRestore.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val activity = context as? Activity
  val fragmentActivity = context as? FragmentActivity
  val snackbarHostState = remember { SnackbarHostState() }
  var pendingAction by remember { mutableStateOf(PendingSettingsDriveAction.CONNECT_DRIVE) }
  var showCloudGuide by remember { mutableStateOf(false) }
  var showPinDialog by remember { mutableStateOf(false) }

  val driveConsentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult(),
      onResult = { result -> viewModel.handleDriveConsentResult(result.data, pendingAction) },
    )

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is SettingsUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
        is SettingsUiEvent.LaunchDriveConsent -> {
          pendingAction = event.action
          driveConsentLauncher.launch(IntentSenderRequest.Builder(event.pendingIntent.intentSender).build())
        }
      }
    }
  }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        modifier = Modifier.frostedEditorialBar(),
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
          }
        },
        title = { Text("Ajustes y Biblioteca", style = MaterialTheme.typography.titleLarge) },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Apariencia
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Palette, null, tint = MaterialTheme.colorScheme.primary)
            Text("Apariencia", style = MaterialTheme.typography.titleLarge)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                label = { Text(mode.labelEs) },
              )
            }
          }
        }
      }

      // 2. Cuenta de Google y Drive
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Copia de seguridad y Drive", style = MaterialTheme.typography.titleLarge)
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (!settings.signedInPhotoUrl.isNullOrBlank()) {
              AsyncImage(
                model = settings.signedInPhotoUrl,
                contentDescription = "Avatar de Google",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(CircleShape),
              )
            } else {
              Icon(
                Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = settings.signedInName ?: "Sin cuenta conectada",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text =
                  settings.signedInEmail
                    ?: "Inicia sesión para guardar copias y restaurar en cualquier móvil.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          if (!viewModel.isGoogleClientConfigured) {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Falta configurar GOOGLE_WEB_CLIENT_ID en los Secretos de AI Studio para activar el inicio de sesión de Google Drive.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(10.dp),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (settings.signedInEmail == null) {
              Button(
                onClick = { activity?.let { viewModel.signInAndAuthorizeDrive(it) } },
                modifier = Modifier.weight(1f).testTag("google_signin_button"),
              ) {
                Text("Conectar cuenta Google")
              }
            } else {
              OutlinedButton(
                onClick = viewModel::signOut,
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Cerrar sesión")
              }
            }
          }

          HorizontalDivider()

          when (val progress = backupProgress) {
            is BackupProgressState.Running -> {
              Text(progress.message, style = MaterialTheme.typography.labelSmall)
              LinearProgressIndicator(progress = { progress.progress }, modifier = Modifier.fillMaxWidth())
            }
            is BackupProgressState.Success -> {
              Text(progress.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            is BackupProgressState.Error -> {
              Text(progress.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            BackupProgressState.Idle -> Unit
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { activity?.let { viewModel.backupAllNow(it) } },
              modifier = Modifier.weight(1f).testTag("manual_backup_button"),
            ) {
              Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Guardar ahora")
            }
            OutlinedButton(
              onClick = { activity?.let { viewModel.loadDriveBackups(it) } },
              modifier = Modifier.weight(1f).testTag("restore_drive_button"),
            ) {
              Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Restaurar")
            }
          }

          settings.lastGlobalBackupAt?.let { ts ->
            val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
            Text(
              text = "Última copia: $formatted",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Copia automática (solo Wi-Fi)", style = MaterialTheme.typography.titleMedium)
              Text(
                "Sube cambios automáticamente cuando haya conexión Wi-Fi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.autoBackupWifiOnly,
              onCheckedChange = viewModel::setAutoBackupWifiOnly,
              modifier = Modifier.testTag("auto_backup_switch"),
            )
          }
        }
      }

      // 3. Calidad, Lectura y Sonidos
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.PhotoCamera, null, tint = MaterialTheme.colorScheme.primary)
            Text("Calidad y lectura", style = MaterialTheme.typography.titleLarge)
          }
          Text("Calidad de fotografías", style = MaterialTheme.typography.titleMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PhotoQuality.entries.forEach { quality ->
              FilterChip(
                selected = settings.photoQuality == quality,
                onClick = { viewModel.setPhotoQuality(quality) },
                label = { Text(quality.labelEs) },
              )
            }
          }
          HorizontalDivider()
          Text(
            "Intervalo en presentación: ${settings.slideshowIntervalSec} s",
            style = MaterialTheme.typography.titleMedium,
          )
          Slider(
            value = settings.slideshowIntervalSec.toFloat(),
            onValueChange = { viewModel.setSlideshowIntervalSec(it.roundToInt()) },
            valueRange = 2f..15f,
          )
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.VolumeUp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text("Sonido al pasar página", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.soundEnabled, onCheckedChange = viewModel::setSoundEnabled)
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Vibration, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Text("Vibración háptica", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.hapticsEnabled, onCheckedChange = viewModel::setHapticsEnabled)
          }
        }
      }

      // 4. Privacidad y Bloqueo de Álbumes
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary)
            Text("Privacidad y bloqueo", style = MaterialTheme.typography.titleLarge)
          }
          val hasPin = !settings.pinHash.isNullOrBlank()
          Text(
            if (hasPin) "PIN de seguridad configurado para proteger tus álbumes privados."
            else "Configura un PIN para bloquear álbumes privados desde la estantería.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { showPinDialog = true },
              modifier = Modifier.weight(1f).testTag("configure_pin_button"),
            ) {
              Text(if (hasPin) "Cambiar PIN" else "Configurar PIN")
            }
            if (hasPin) {
              OutlinedButton(onClick = viewModel::clearPin, modifier = Modifier.weight(1f)) {
                Text("Quitar PIN")
              }
            }
          }
          val bioAvailable = fragmentActivity?.let { SecurityLockHelper.isBiometricAvailable(it) } == true
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Fingerprint, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Desbloqueo biométrico", style = MaterialTheme.typography.titleMedium)
              Text(
                if (hasPin && bioAvailable) "Huella o reconocimiento facial"
                else if (!hasPin) "Configura primero un PIN"
                else "Biometría no disponible en este dispositivo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.biometricEnabled,
              enabled = hasPin && bioAvailable,
              onCheckedChange = viewModel::setBiometricEnabled,
            )
          }
        }
      }

      // 5. Idioma
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Language, null, tint = MaterialTheme.colorScheme.primary)
            Text("Idioma", style = MaterialTheme.typography.titleLarge)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppLanguage.entries.forEach { lang ->
              FilterChip(
                selected = settings.language == lang,
                onClick = { viewModel.setLanguage(lang) },
                label = { Text(lang.label) },
              )
            }
          }
        }
      }

      // 6. Acerca y Guía
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_brand_logo),
              contentDescription = "Logo Álbum Libro",
              modifier = Modifier.size(44.dp),
            )
            Column {
              Text("Álbum Libro", style = MaterialTheme.typography.titleLarge)
              Text(
                "Tus recuerdos encuadernados",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          HorizontalDivider()
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { showCloudGuide = !showCloudGuide },
          ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(
              "Configuración Google Cloud y Drive",
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            Icon(if (showCloudGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
          }
          AnimatedVisibility(visible = showCloudGuide) {
            Column(modifier = Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("1. Crea un proyecto en Google Cloud Console y habilita Google Drive API.", style = MaterialTheme.typography.bodyMedium)
              Text("2. Configura la pantalla de consentimiento OAuth añadiendo el alcance .../auth/drive.file.", style = MaterialTheme.typography.bodyMedium)
              Text("3. Crea un ID de cliente OAuth para Android (paquete com.aistudio.albumlibro.krmpxq + SHA-1) y otro de tipo Aplicación Web.", style = MaterialTheme.typography.bodyMedium)
              Text("4. Copia el Client ID de Aplicación Web en GOOGLE_WEB_CLIENT_ID dentro del panel Secretos.", style = MaterialTheme.typography.bodyMedium)
            }
          }
          HorizontalDivider()
          OutlinedButton(
            onClick = {
              viewModel.replayOnboarding()
              onNavigateBack()
            },
            modifier = Modifier.fillMaxWidth().testTag("replay_onboarding_button"),
          ) {
            Icon(Icons.Default.AutoStories, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Ver introducción de bienvenida")
          }
        }
      }
    }
  }

  if (showPinDialog) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      title = { Text("PIN de seguridad") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Introduce un PIN numérico de 4 a 6 dígitos para proteger tus álbumes bloqueados.")
          OutlinedTextField(
            value = pinInput,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
            label = { Text("PIN (4–6 dígitos)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("settings_pin_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.setPin(pinInput)
            showPinDialog = false
          },
          enabled = pinInput.length in 4..6,
        ) {
          Text("Guardar PIN")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) { Text("Cancelar") }
      },
    )
  }

  if (showBackupsSheet) {
    ModalBottomSheet(onDismissRequest = viewModel::dismissBackupsSheet) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("Copias en Google Drive", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(10.dp))
        if (driveBackups.isEmpty()) {
          Text(
            "No se encontraron archivos .albumlibro en la carpeta \"Álbum Libro Backups\" de tu Drive.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier.height(300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(driveBackups, key = { it.id }) { item ->
              Card(onClick = { viewModel.restoreFromDrive(item.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    val sizeMb = (item.size?.toLongOrNull() ?: 0L) / (1024f * 1024f)
                    Text(
                      text = "${String.format("%.1f", sizeMb)} MB · ${item.modifiedTime?.take(10) ?: ""}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Icon(Icons.Default.CloudDownload, contentDescription = "Restaurar álbum")
                }
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  stagedRestore?.let { staged ->
    var readOnly by remember(staged.album.id) { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = viewModel::cancelRestore,
      title = { Text("Restaurar \"${staged.album.title}\"") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Incluye ${staged.album.pages.size} página(s) y todas sus fotos y ediciones.")
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = readOnly, onCheckedChange = { readOnly = it })
            Text("Importar como solo lectura")
          }
        }
      },
      confirmButton = {
        if (staged.hasExistingDuplicate) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { viewModel.confirmRestore(ImportConflictResolution.CREATE_COPY, readOnly) }) {
              Text("Crear copia")
            }
            Button(onClick = { viewModel.confirmRestore(ImportConflictResolution.REPLACE_EXISTING, readOnly) }) {
              Text("Reemplazar")
            }
          }
        } else {
          Button(onClick = { viewModel.confirmRestore(ImportConflictResolution.CREATE_COPY, readOnly) }) {
            Text("Restaurar")
          }
        }
      },
      dismissButton = { TextButton(onClick = viewModel::cancelRestore) { Text("Cancelar") } },
    )
  }
}
