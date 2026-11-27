package com.example.ui.bookshelf

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.data.repository.MagicAutoAlbumReport
import com.example.domain.model.Album
import com.example.drive.BackupProgressState
import com.example.share.ImportConflictResolution
import com.example.share.StagedImportAlbum
import com.example.ui.components.BookCoverView
import com.example.ui.components.BookSpineItem
import com.example.ui.components.EditorialBookEmblemIcon
import com.example.ui.components.GoldenConfettiBurst
import com.example.ui.components.tactilePress
import com.example.ui.theme.LocalAlbumTokens
import com.example.util.AlbumUnlockDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfScreen(
  incomingFileUri: Uri?,
  incomingDriveFileId: String?,
  onConsumedIncomingIntent: () -> Unit,
  onOpenAlbum: (String) -> Unit,
  onCreateAlbum: () -> Unit,
  onEditAlbumCover: (String) -> Unit,
  onOpenSettings: () -> Unit,
  viewModel: BookshelfViewModel = hiltViewModel(),
) {
  val allAlbums by viewModel.albums.collectAsStateWithLifecycle()
  val filteredAlbums by viewModel.filteredAlbums.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val backupProgress by viewModel.backupProgress.collectAsStateWithLifecycle()
  val stagedImport by viewModel.stagedImport.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
  val selectedTag by viewModel.selectedTag.collectAsStateWithLifecycle()
  val isGridMode by viewModel.isGridMode.collectAsStateWithLifecycle()

  val tokens = LocalAlbumTokens.current
  val context = LocalContext.current
  val activity = context as? Activity
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showSearchBar by remember { mutableStateOf(false) }
  var fabMenuExpanded by remember { mutableStateOf(false) }
  var actionSheetAlbum by remember { mutableStateOf<Album?>(null) }
  var renameTarget by remember { mutableStateOf<Album?>(null) }
  var deleteTarget by remember { mutableStateOf<Album?>(null) }
  var lockedAlbumPrompt by remember { mutableStateOf<Album?>(null) }
  var tiltedOutAlbumId by remember { mutableStateOf<String?>(null) }
  var showConfetti by remember { mutableStateOf(false) }
  var magicReportDialog by remember { mutableStateOf<MagicAutoAlbumReport?>(null) }
  var pendingMagicSetupUris by remember { mutableStateOf<List<Uri>?>(null) }
  var pendingDriveAction by remember { mutableStateOf<PendingShelfDriveAction?>(null) }

  val openFileLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
      onResult = { uri -> if (uri != null) viewModel.stageImportFromUri(uri) },
    )

  val magicPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(20),
      onResult = { uris ->
        if (uris.isNotEmpty()) pendingMagicSetupUris = uris
      },
    )

  val driveConsentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult(),
      onResult = { res ->
        pendingDriveAction?.let { act -> viewModel.handleDriveConsentResult(res.data, act) }
      },
    )

  LaunchedEffect(incomingFileUri, incomingDriveFileId) {
    if (incomingFileUri != null) {
      viewModel.stageImportFromUri(incomingFileUri)
      onConsumedIncomingIntent()
    } else if (incomingDriveFileId != null && activity != null) {
      viewModel.importFromDriveLink(activity, incomingDriveFileId)
      onConsumedIncomingIntent()
    }
  }

  LaunchedEffect(backupProgress) {
    if (backupProgress is BackupProgressState.Success) {
      showConfetti = true
    }
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is ShelfUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        is ShelfUiEvent.LaunchIntent -> context.startActivity(event.intent)
        is ShelfUiEvent.OpenAlbum -> onOpenAlbum(event.albumId)
        is ShelfUiEvent.MagicAlbumCreated -> {
          showConfetti = true
          magicReportDialog = event.report
        }
        is ShelfUiEvent.LaunchDriveConsent -> {
          pendingDriveAction = event.action
          driveConsentLauncher.launch(IntentSenderRequest.Builder(event.pendingIntent.intentSender).build())
        }
      }
    }
  }

  fun handleAlbumTap(album: Album) {
    if (album.isLocked && !settings.pinHash.isNullOrBlank()) {
      lockedAlbumPrompt = album
    } else {
      scope.launch {
        tiltedOutAlbumId = album.id
        delay(210)
        tiltedOutAlbumId = null
        onOpenAlbum(album.id)
      }
    }
  }

  val allTags = remember(allAlbums) { allAlbums.flatMap { it.tags }.distinct().sorted() }
  val onThisDay = remember(allAlbums) { viewModel.computeOnThisDayMemory(allAlbums) }

  Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              EditorialBookEmblemIcon()
              Spacer(Modifier.width(10.dp))
              Column {
                Text(
                  text = "Álbum Libro",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${allAlbums.size} libro(s) en tu biblioteca",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
          actions = {
            IconButton(
              onClick = { showSearchBar = !showSearchBar },
              modifier = Modifier.testTag("search_albums_button"),
            ) {
              Icon(Icons.Default.Search, contentDescription = "Buscar álbumes")
            }
            IconButton(
              onClick = viewModel::toggleViewMode,
              modifier = Modifier.testTag("toggle_shelf_grid_button"),
            ) {
              Icon(
                imageVector = if (isGridMode) Icons.Default.ViewCarousel else Icons.Default.GridView,
                contentDescription = if (isGridMode) "Ver estantería" else "Ver cuadrícula de portadas",
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("settings_button"),
            ) {
              Icon(Icons.Default.Settings, contentDescription = "Ajustes y Drive")
            }
          },
        )
      },
      floatingActionButton = {
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.navigationBarsPadding(),
        ) {
          AnimatedVisibility(
            visible = fabMenuExpanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
          ) {
            Column(
              horizontalAlignment = Alignment.End,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FabSubOption(
                label = "Importar .albumlibro",
                icon = Icons.Default.FileOpen,
                onClick = {
                  fabMenuExpanded = false
                  openFileLauncher.launch(arrayOf("*/*"))
                },
                testTag = "fab_import_package",
              )
              FabSubOption(
                label = "Álbum mágico (hasta 20 fotos)",
                icon = Icons.Default.AutoAwesome,
                onClick = {
                  fabMenuExpanded = false
                  magicPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                testTag = "fab_magic_album",
              )
              FabSubOption(
                label = "Crear álbum manual",
                icon = Icons.Default.MenuBook,
                onClick = {
                  fabMenuExpanded = false
                  onCreateAlbum()
                },
                testTag = "fab_new_manual_album",
              )
            }
          }

          FloatingActionButton(
            onClick = { fabMenuExpanded = !fabMenuExpanded },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.tactilePress(settings.hapticsEnabled).testTag("create_album_fab"),
          ) {
            Icon(
              imageVector = if (fabMenuExpanded) Icons.Default.Close else Icons.Default.Add,
              contentDescription = "Crear o importar álbum",
            )
          }
        }
      },
    ) { innerPadding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .background(MaterialTheme.colorScheme.background),
      ) {
        // Animated Search + Tag/Favorite Filters
        AnimatedVisibility(visible = showSearchBar || allTags.isNotEmpty() || favoritesOnly) {
          Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            AnimatedVisibility(visible = showSearchBar) {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                placeholder = { Text("Buscar por título, subtítulo o etiqueta…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                      Icon(Icons.Default.Close, contentDescription = "Limpiar")
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("shelf_search_input"),
              )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = favoritesOnly,
                  onClick = viewModel::toggleFavoritesFilter,
                  label = { Text("Favoritos") },
                  leadingIcon = {
                    Icon(
                      if (favoritesOnly) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                )
              }
              items(allTags) { tag ->
                FilterChip(
                  selected = selectedTag == tag,
                  onClick = { viewModel.selectTagFilter(tag) },
                  label = { Text(tag) },
                )
              }
            }
          }
        }

        // Google Drive progress / completion banner
        when (val progress = backupProgress) {
          is BackupProgressState.Running -> {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
              Text(progress.message, style = MaterialTheme.typography.labelLarge)
              Spacer(Modifier.height(4.dp))
              LinearProgressIndicator(progress = { progress.progress }, modifier = Modifier.fillMaxWidth())
            }
          }
          is BackupProgressState.Success -> {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBackupBanner() },
            ) {
              Text(
                text = progress.message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
          is BackupProgressState.Error -> {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBackupBanner() },
            ) {
              Text(
                text = progress.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
          BackupProgressState.Idle -> Unit
        }

        if (isBusy) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (allAlbums.isEmpty()) {
          EmptyBookshelfState(
            onCreateAlbum = onCreateAlbum,
            onMagicAlbum = {
              magicPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onImportAlbum = { openFileLauncher.launch(arrayOf("*/*")) },
          )
        } else {
          // "Un día como hoy" Memory Card
          onThisDay?.let { memory ->
            Surface(
              onClick = {
                allAlbums.find { it.id == memory.albumId }?.let { handleAlbumTap(it) }
              },
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = androidx.compose.foundation.BorderStroke(1.dp, tokens.goldAccent.copy(alpha = 0.38f)),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(10.dp),
              ) {
                Image(
                  painter = rememberAsyncImagePainter(memory.photoFile),
                  contentDescription = memory.albumTitle,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = memory.subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.goldAccent,
                  )
                  Text(
                    text = memory.albumTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = "Abrir recuerdo",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          AnimatedContent(
            targetState = isGridMode,
            label = "shelfGridToggle",
            modifier = Modifier.weight(1f),
          ) { showGrid ->
            if (showGrid) {
              CoverGridGallery(
                albums = filteredAlbums,
                tiltedOutAlbumId = tiltedOutAlbumId,
                resolveCoverPhoto = viewModel::resolveCoverPhotoFile,
                onTapAlbum = ::handleAlbumTap,
                onLongPressAlbum = { actionSheetAlbum = it },
                onToggleFavorite = viewModel::toggleFavorite,
              )
            } else {
              WoodenLibraryShelves(
                albums = filteredAlbums,
                tiltedOutAlbumId = tiltedOutAlbumId,
                resolveCoverPhoto = viewModel::resolveCoverPhotoFile,
                onTapAlbum = ::handleAlbumTap,
                onLongPressAlbum = { actionSheetAlbum = it },
              )
            }
          }
        }
      }
    }

    GoldenConfettiBurst(
      visible = showConfetti,
      onFinished = { showConfetti = false },
    )
  }

  // Long-press Album Action Sheet
  actionSheetAlbum?.let { selected ->
    ModalBottomSheet(onDismissRequest = { actionSheetAlbum = null }) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(selected.title, style = MaterialTheme.typography.headlineSmall)
            Text("${selected.pages.size} páginas", style = MaterialTheme.typography.labelMedium)
          }
          IconButton(onClick = { viewModel.toggleFavorite(selected.id) }) {
            Icon(
              if (selected.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Favorito",
              tint = if (selected.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        SheetActionRow(Icons.Default.DriveFileRenameOutline, "Renombrar") {
          renameTarget = selected
          actionSheetAlbum = null
        }
        SheetActionRow(Icons.Default.MenuBook, "Personalizar portada") {
          val id = selected.id
          actionSheetAlbum = null
          onEditAlbumCover(id)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              viewModel.moveAlbumOrder(selected.id, -1)
              actionSheetAlbum = null
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Mover izq.")
          }
          OutlinedButton(
            onClick = {
              viewModel.moveAlbumOrder(selected.id, 1)
              actionSheetAlbum = null
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Mover der.")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
          }
        }
        SheetActionRow(
          if (selected.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
          if (selected.isLocked) "Desbloquear álbum (quitar candado)" else "Proteger con PIN / Huella",
        ) {
          val id = selected.id
          actionSheetAlbum = null
          viewModel.toggleAlbumLock(id)
        }
        SheetActionRow(Icons.Default.ContentCopy, "Duplicar") {
          val id = selected.id
          actionSheetAlbum = null
          viewModel.duplicateAlbum(id)
        }
        SheetActionRow(Icons.Default.CloudUpload, "Guardar en Google Drive") {
          val id = selected.id
          actionSheetAlbum = null
          activity?.let { viewModel.backupAlbumToDrive(it, id) }
        }
        SheetActionRow(Icons.Default.Share, "Compartir (.albumlibro)") {
          val id = selected.id
          actionSheetAlbum = null
          viewModel.exportAlbumPackage(id)
        }
        SheetActionRow(Icons.Default.PictureAsPdf, "Exportar PDF") {
          val id = selected.id
          actionSheetAlbum = null
          viewModel.exportAlbumPdf(id)
        }
        SheetActionRow(Icons.Default.Delete, "Eliminar álbum", isDestructive = true) {
          deleteTarget = selected
          actionSheetAlbum = null
        }
        Spacer(Modifier.height(20.dp))
      }
    }
  }

  // Magic Auto-Album Title & Options Dialog
  pendingMagicSetupUris?.let { uris ->
    var magicTitle by remember { mutableStateOf("Recuerdos ${SimpleDateFormat("MMM yyyy", Locale("es", "ES")).format(Date())}") }
    var skipDuplicates by remember { mutableStateOf(true) }
    var skipBlurry by remember { mutableStateOf(true) }

    AlertDialog(
      onDismissRequest = { pendingMagicSetupUris = null },
      icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = tokens.goldAccent) },
      title = { Text("Álbum Mágico (${uris.size} fotos)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Ordenaremos tus fotos por fecha, elegiremos portada y maquetación automática.",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = magicTitle,
            onValueChange = { magicTitle = it },
            label = { Text("Título del álbum") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { skipDuplicates = !skipDuplicates }) {
            Checkbox(checked = skipDuplicates, onCheckedChange = { skipDuplicates = it })
            Text("Omitir fotos duplicadas", style = MaterialTheme.typography.bodyMedium)
          }
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { skipBlurry = !skipBlurry }) {
            Checkbox(checked = skipBlurry, onCheckedChange = { skipBlurry = it })
            Text("Filtrar fotos muy borrosas", style = MaterialTheme.typography.bodyMedium)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            pendingMagicSetupUris = null
            viewModel.createMagicAutoAlbum(magicTitle, uris, skipDuplicates, skipBlurry)
          }
        ) {
          Text("Crear magia")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingMagicSetupUris = null }) { Text("Cancelar") }
      },
    )
  }

  // Magic Auto-Album Report Dialog
  magicReportDialog?.let { report ->
    AlertDialog(
      onDismissRequest = {
        val id = report.albumId
        magicReportDialog = null
        onOpenAlbum(id)
      },
      title = { Text("¡Álbum Mágico listo!") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Se incluyeron ${report.importedCount} de ${report.totalSelected} fotos seleccionadas.")
          if (report.skippedDuplicates > 0) Text("• Duplicadas omitidas: ${report.skippedDuplicates}")
          if (report.skippedBlurry > 0) Text("• Borrosas filtradas: ${report.skippedBlurry}")
          if (report.mapPageCreated) Text("• Se creó automáticamente una página Mapa GPS con tus ubicaciones.")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val id = report.albumId
            magicReportDialog = null
            onOpenAlbum(id)
          }
        ) {
          Text("Abrir libro")
        }
      },
    )
  }

  // Locked Album Unlock Gate
  lockedAlbumPrompt?.let { locked ->
    AlbumUnlockDialog(
      albumTitle = locked.title,
      storedPinHash = settings.pinHash,
      biometricEnabled = settings.biometricEnabled,
      onUnlocked = {
        lockedAlbumPrompt = null
        onOpenAlbum(locked.id)
      },
      onDismiss = { lockedAlbumPrompt = null },
    )
  }

  // Rename Dialog
  renameTarget?.let { target ->
    var newTitle by remember(target.id) { mutableStateOf(target.title) }
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("Renombrar álbum") },
      text = {
        OutlinedTextField(
          value = newTitle,
          onValueChange = { newTitle = it },
          singleLine = true,
          label = { Text("Nuevo título") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.renameAlbum(target.id, newTitle)
            renameTarget = null
          }
        ) { Text("Guardar") }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("Cancelar") }
      },
    )
  }

  // Delete Confirmation Dialog
  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("¿Eliminar \"${target.title}\"?") },
      text = { Text("Se borrarán el libro y todas sus fotos locales del dispositivo.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteAlbum(target.id)
            deleteTarget = null
          }
        ) { Text("Eliminar") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
      },
    )
  }

  // Staged Import Dialog (.albumlibro or Drive)
  stagedImport?.let { staged ->
    ImportAlbumDialog(
      staged = staged,
      onConfirm = viewModel::confirmImport,
      onCancel = viewModel::cancelImport,
    )
  }
}

@Composable
private fun FabSubOption(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      shadowElevation = 4.dp,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }
    SmallFloatingActionButton(
      onClick = onClick,
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.testTag(testTag),
    ) {
      Icon(icon, contentDescription = label)
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WoodenLibraryShelves(
  albums: List<Album>,
  tiltedOutAlbumId: String?,
  resolveCoverPhoto: (Album) -> java.io.File?,
  onTapAlbum: (Album) -> Unit,
  onLongPressAlbum: (Album) -> Unit,
) {
  val tokens = LocalAlbumTokens.current
  val shelfChunks = remember(albums) { albums.chunked(2) }
  val listState = rememberLazyListState()
  val parallaxOffset by remember {
    derivedStateOf { (listState.firstVisibleItemScrollOffset * 0.14f) }
  }
  val dateFormat = remember { SimpleDateFormat("MMM yyyy", Locale("es", "ES")) }

  LazyColumn(
    state = listState,
    contentPadding = PaddingValues(top = 10.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    items(shelfChunks) { rowAlbums ->
      Column(modifier = Modifier.fillMaxWidth()) {
        // Warm overhead shelf lighting
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(10.dp)
              .background(
                Brush.verticalGradient(
                  listOf(tokens.goldHighlight.copy(alpha = 0.16f), Color.Transparent)
                )
              )
        )

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp)
              .height(228.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          rowAlbums.forEach { album ->
            val isTilted = tiltedOutAlbumId == album.id
            val tiltAngle by animateFloatAsState(
              targetValue = if (isTilted) -8f else 0f,
              animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
              label = "bookPullTilt",
            )
            val liftDp by animateFloatAsState(
              targetValue = if (isTilted) -14f else 0f,
              animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
              label = "bookPullLift",
            )

            Row(
              modifier =
                Modifier.weight(1f)
                  .fillMaxHeight()
                  .graphicsLayer {
                    rotationZ = tiltAngle
                    translationY = liftDp
                  }
                  .combinedClickable(
                    onClick = { onTapAlbum(album) },
                    onLongClick = { onLongPressAlbum(album) },
                  )
                  .testTag("album_card_${album.id}"),
              verticalAlignment = Alignment.Bottom,
              horizontalArrangement = Arrangement.Center,
            ) {
              // Spine standing next to miniature angled cover
              BookSpineItem(
                title = album.title,
                coverColorHex = album.coverColorHex,
                embossStyle = album.embossStyle,
                titleFont = album.titleFont,
                pageCount = album.pages.size,
                isFavorite = album.isFavorite,
                isLocked = album.isLocked,
                bookmarkColorHex = album.coverDecor.bookmarkColorHex,
                modifier = Modifier.height(186.dp),
              )
              Spacer(Modifier.width(4.dp))
              Box(modifier = Modifier.width(126.dp)) {
                BookCoverView(
                  title = album.title,
                  subtitle = album.subtitle,
                  coverStyle = album.coverStyle,
                  coverColorHex = album.coverColorHex,
                  embossStyle = album.embossStyle,
                  titleFont = album.titleFont,
                  pageCount = album.pages.size,
                  coverDecor = album.coverDecor,
                  coverPhotoFile = resolveCoverPhoto(album),
                  showBookmarkRibbon = album.bookmarkedPageIndex != null || album.coverDecor.hasRibbon,
                  isReadOnly = album.isReadOnly,
                  isLocked = album.isLocked,
                  modifier = Modifier.fillMaxWidth(),
                )
                // Date + Pages small parchment tag & Cloud badge
                Surface(
                  color = Color(0xFFFAF5EB).copy(alpha = 0.92f),
                  shape = RoundedCornerShape(8.dp),
                  shadowElevation = 2.dp,
                  modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                ) {
                  Text(
                    text = "${album.pages.size}p · ${dateFormat.format(Date(album.lastModifiedAt))}",
                    fontSize = 9.sp,
                    color = Color(0xFF3E2D24),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
                if (album.driveFileId != null) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp),
                  ) {
                    Icon(
                      imageVector = if (album.needsBackup) Icons.Default.CloudUpload else Icons.Default.CloudDone,
                      contentDescription = "Estado en Drive",
                      tint =
                        if (album.needsBackup) MaterialTheme.colorScheme.primary
                        else Color(0xFF2E6F40),
                      modifier = Modifier.padding(4.dp),
                    )
                  }
                }
              }
            }
          }
          if (rowAlbums.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        // Realistic Wood-Grain Shelf Plank with top highlight & deep underside shadow
        WoodenShelfPlank(parallaxOffset = parallaxOffset)
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoverGridGallery(
  albums: List<Album>,
  tiltedOutAlbumId: String?,
  resolveCoverPhoto: (Album) -> java.io.File?,
  onTapAlbum: (Album) -> Unit,
  onLongPressAlbum: (Album) -> Unit,
  onToggleFavorite: (String) -> Unit,
) {
  val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale("es", "ES")) }
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 156.dp),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 100.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    items(albums, key = { it.id }) { album ->
      val isTilted = tiltedOutAlbumId == album.id
      val scale by animateFloatAsState(
        targetValue = if (isTilted) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "gridScale",
      )
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
          }.combinedClickable(
            onClick = { onTapAlbum(album) },
            onLongClick = { onLongPressAlbum(album) },
          ),
      ) {
        Box {
          BookCoverView(
            title = album.title,
            subtitle = album.subtitle,
            coverStyle = album.coverStyle,
            coverColorHex = album.coverColorHex,
            embossStyle = album.embossStyle,
            titleFont = album.titleFont,
            pageCount = album.pages.size,
            coverDecor = album.coverDecor,
            coverPhotoFile = resolveCoverPhoto(album),
            isReadOnly = album.isReadOnly,
            isLocked = album.isLocked,
            enableGyroSheen = true,
            modifier = Modifier.fillMaxWidth(),
          )
          IconButton(
            onClick = { onToggleFavorite(album.id) },
            modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
          ) {
            Icon(
              imageVector = if (album.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Favorito",
              tint = if (album.isFavorite) Color(0xFFE3C16E) else Color.White.copy(alpha = 0.78f),
            )
          }
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = album.title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${album.pages.size} págs. · ${dateFormat.format(Date(album.lastModifiedAt))}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun WoodenShelfPlank(parallaxOffset: Float = 0f) {
  val tokens = LocalAlbumTokens.current
  Column(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(22.dp)
          .padding(horizontal = 8.dp)
          .shadow(10.dp, RoundedCornerShape(4.dp))
          .clip(RoundedCornerShape(4.dp))
          .background(
            Brush.verticalGradient(
              listOf(
                tokens.shelfWoodTop,
                tokens.shelfWoodMid,
                tokens.shelfWoodBottom,
              )
            )
          )
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        // Subtle parallax wood grain lines
        val shift = (parallaxOffset % 24f)
        for (i in 0..4) {
          val y = size.height * (0.18f + i * 0.19f)
          drawLine(
            color = Color.Black.copy(alpha = 0.12f),
            start = Offset(0f, y),
            end = Offset(size.width, y + (if (i % 2 == 0) 2f else -2f) + shift * 0.05f),
            strokeWidth = 1.4f,
          )
        }
        // Top warm rim reflection
        drawLine(
          color = tokens.goldHighlight.copy(alpha = 0.22f),
          start = Offset(0f, 1.5f),
          end = Offset(size.width, 1.5f),
          strokeWidth = 2f,
        )
      }
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .padding(horizontal = 14.dp)
          .background(
            Brush.verticalGradient(
              listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent)
            )
          )
    )
  }
}

@Composable
private fun EmptyBookshelfState(
  onCreateAlbum: () -> Unit,
  onMagicAlbum: () -> Unit,
  onImportAlbum: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_empty_shelf_book_1795773911153),
      contentDescription = "Estantería vacía de Álbum Libro",
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.size(210.dp)
          .clip(RoundedCornerShape(24.dp))
          .shadow(12.dp, RoundedCornerShape(24.dp)),
    )
    Spacer(Modifier.height(22.dp))
    Text(
      text = "Tu estantería espera su primer libro",
      style = MaterialTheme.typography.headlineSmall,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "Crea un álbum artesanal desde cero, genera un Álbum Mágico en segundos o importa uno recibido.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(22.dp))
    Button(
      onClick = onCreateAlbum,
      modifier = Modifier.fillMaxWidth(0.84f).height(50.dp).testTag("empty_create_album_button"),
    ) {
      Icon(Icons.Default.Add, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Crear primer álbum")
    }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
      onClick = onMagicAlbum,
      modifier = Modifier.fillMaxWidth(0.84f).height(48.dp),
    ) {
      Icon(Icons.Default.AutoAwesome, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Álbum mágico automático")
    }
    Spacer(Modifier.height(8.dp))
    TextButton(onClick = onImportAlbum) {
      Icon(Icons.Default.FileOpen, contentDescription = null)
      Spacer(Modifier.width(6.dp))
      Text("Abrir archivo .albumlibro")
    }
  }
}

@Composable
private fun SheetActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  isDestructive: Boolean = false,
  onClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.width(14.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun ImportAlbumDialog(
  staged: StagedImportAlbum,
  onConfirm: (ImportConflictResolution, Boolean) -> Unit,
  onCancel: () -> Unit,
) {
  var readOnly by remember { mutableStateOf(true) }
  AlertDialog(
    onDismissRequest = onCancel,
    title = { Text("Importar álbum recibido") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "\"${staged.album.title}\" (${staged.album.pages.size} páginas)",
          fontWeight = FontWeight.SemiBold,
        )
        if (staged.album.createdBy.isNotBlank()) {
          Text("Creado por: ${staged.album.createdBy}", style = MaterialTheme.typography.bodySmall)
        }
        if (staged.hasExistingDuplicate) {
          Text(
            "Ya tienes un álbum con este identificador en tu estantería. ¿Cómo deseas importarlo?",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { readOnly = !readOnly },
        ) {
          Checkbox(checked = readOnly, onCheckedChange = { readOnly = it })
          Text("Abrir como solo lectura (puedes duplicarlo después)")
        }
      }
    },
    confirmButton = {
      if (staged.hasExistingDuplicate) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { onConfirm(ImportConflictResolution.CREATE_COPY, readOnly) }) {
            Text("Crear copia")
          }
          Button(onClick = { onConfirm(ImportConflictResolution.REPLACE_EXISTING, readOnly) }) {
            Text("Reemplazar")
          }
        }
      } else {
        Button(onClick = { onConfirm(ImportConflictResolution.CREATE_COPY, readOnly) }) {
          Text("Importar libro")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onCancel) { Text("Cancelar") }
    },
  )
}
