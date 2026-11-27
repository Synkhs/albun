package com.example.ui.bookviewer

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FlipToBack
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.DrawingBrushTool
import com.example.domain.model.ElementType
import com.example.domain.model.PageElement
import com.example.domain.model.PhotoCornerStyle
import com.example.drive.BackupProgressState
import com.example.ui.components.ContextualTipBanner
import com.example.ui.theme.frostedEditorialBar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookViewerScreen(
  onNavigateBack: () -> Unit,
  onOpenPhotoEditor: (albumId: String, pageId: String, elementId: String) -> Unit,
  onOpenAlbumCoverEditor: (albumId: String) -> Unit,
  viewModel: BookViewerViewModel = hiltViewModel(),
) {
  val album by viewModel.album.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val currentPageIndex by viewModel.currentPageIndex.collectAsStateWithLifecycle()
  val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
  val selectedElementId by viewModel.selectedElementId.collectAsStateWithLifecycle()
  val isDrawingMode by viewModel.isDrawingMode.collectAsStateWithLifecycle()
  val activeBrushTool by viewModel.activeBrushTool.collectAsStateWithLifecycle()
  val activeBrushColorHex by viewModel.activeBrushColorHex.collectAsStateWithLifecycle()
  val snapEnabled by viewModel.snapEnabled.collectAsStateWithLifecycle()
  val isImmersive by viewModel.isImmersive.collectAsStateWithLifecycle()
  val isSlideshowActive by viewModel.isSlideshowActive.collectAsStateWithLifecycle()
  val slideshowMusicEnabled by viewModel.slideshowMusicEnabled.collectAsStateWithLifecycle()
  val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
  val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
  val backupProgress by viewModel.backupProgress.collectAsStateWithLifecycle()
  val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val activity = context as? Activity
  val snackbarHostState = remember { SnackbarHostState() }

  var showMenu by remember { mutableStateOf(false) }
  var showThumbnailSheet by remember { mutableStateOf(false) }
  var showTemplateSheet by remember { mutableStateOf(false) }
  var showBackgroundSheet by remember { mutableStateOf(false) }
  var showStickersSheet by remember { mutableStateOf(false) }
  var showTimelineSheet by remember { mutableStateOf(false) }
  var showExportDialog by remember { mutableStateOf(false) }
  var showCollaboratorDialog by remember { mutableStateOf(false) }
  var showTextDialog by remember { mutableStateOf<PageElement?>(null) }
  var showNewTextDialog by remember { mutableStateOf(false) }
  var showShareDialog by remember { mutableStateOf(false) }
  var showPrivacyWarning by remember { mutableStateOf<ShareMode?>(null) }
  var showDriveEmailDialog by remember { mutableStateOf(false) }
  var pendingDriveAction by remember { mutableStateOf(PendingDriveAction.BACKUP) }
  var zoomPhotoElement by remember { mutableStateOf<PageElement?>(null) }

  BackHandler(enabled = isSlideshowActive || isImmersive || isDrawingMode || isEditMode) {
    when {
      isSlideshowActive -> {
        viewModel.stopSlideshow()
        viewModel.exitImmersive()
      }
      isImmersive -> viewModel.exitImmersive()
      isDrawingMode -> viewModel.toggleDrawingMode()
      isEditMode -> viewModel.toggleEditMode()
    }
  }

  var bookOpened by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { bookOpened = true }
  val bookScale by animateFloatAsState(
    targetValue = if (bookOpened) 1f else 0.90f,
    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
    label = "bookOpenScale",
  )

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickMultipleVisualMedia(6),
      onResult = { uris ->
        if (uris.isNotEmpty()) viewModel.addPhotosToCurrentPage(uris)
      },
    )

  val driveConsentLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult(),
      onResult = { result ->
        viewModel.continueDriveActionWithIntentResult(result.data, pendingDriveAction)
      },
    )

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is ViewerUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
        is ViewerUiEvent.LaunchIntent -> context.startActivity(event.intent)
        is ViewerUiEvent.LaunchDriveConsent -> {
          pendingDriveAction = event.pendingAction
          driveConsentLauncher.launch(IntentSenderRequest.Builder(event.pendingIntent.intentSender).build())
        }
      }
    }
  }

  val currentAlbum = album
  if (currentAlbum == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("Abriendo álbum…", style = MaterialTheme.typography.titleMedium)
    }
    return
  }

  val currentPage = currentAlbum.pages.getOrNull(currentPageIndex)
  val selectedElement = currentPage?.elements?.find { it.id == selectedElementId }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      AnimatedVisibility(
        visible = !isImmersive,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
      ) {
        TopAppBar(
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          modifier = Modifier.frostedEditorialBar(),
          navigationIcon = {
            IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("viewer_back_button")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a la estantería")
            }
          },
          title = {
            Column {
              Text(
                text = currentAlbum.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val authorSuffix =
                if (currentAlbum.createdBy.isNotBlank()) " · ${currentAlbum.createdBy}" else ""
              val readOnlySuffix = if (currentAlbum.isReadOnly) " · Solo lectura" else ""
              Text(
                text = "Pág. ${currentPageIndex + 1}/${currentAlbum.pages.size}$authorSuffix$readOnlySuffix",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          actions = {
            if (isEditMode) {
              IconButton(onClick = viewModel::undo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer")
              }
              IconButton(onClick = viewModel::redo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Rehacer")
              }
            } else {
              if (currentAlbum.bookmarkedPageIndex != null) {
                IconButton(onClick = viewModel::jumpToBookmark) {
                  Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = "Ir al marcapáginas",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              IconButton(onClick = viewModel::toggleSlideshow, modifier = Modifier.testTag("slideshow_button")) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Modo presentación")
              }
              IconButton(onClick = { showThumbnailSheet = true }, modifier = Modifier.testTag("open_index_button")) {
                Icon(Icons.Default.GridView, contentDescription = "Índice de páginas")
              }
            }
            if (!currentAlbum.isReadOnly) {
              IconButton(
                onClick = viewModel::toggleEditMode,
                modifier = Modifier.testTag("toggle_edit_mode_button"),
              ) {
                Icon(
                  imageVector = if (isEditMode) Icons.Default.Check else Icons.Default.Edit,
                  contentDescription = if (isEditMode) "Finalizar edición" else "Editar página",
                  tint = if (isEditMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
            if (!isEditMode) {
              IconButton(onClick = { showShareDialog = true }, modifier = Modifier.testTag("share_album_button")) {
                Icon(Icons.Default.Share, contentDescription = "Compartir álbum")
              }
              Box {
                IconButton(onClick = { showMenu = true }) {
                  Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                  if (!currentAlbum.isReadOnly) {
                    DropdownMenuItem(
                      text = { Text("Editar portada") },
                      leadingIcon = { Icon(Icons.Default.Edit, null) },
                      onClick = {
                        showMenu = false
                        onOpenAlbumCoverEditor(currentAlbum.id)
                      },
                    )
                  }
                  DropdownMenuItem(
                    text = { Text("Línea temporal") },
                    leadingIcon = { Icon(Icons.Default.Timeline, null) },
                    onClick = {
                      showMenu = false
                      showTimelineSheet = true
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Mapa de recuerdos (GPS)") },
                    leadingIcon = { Icon(Icons.Default.Map, null) },
                    onClick = {
                      showMenu = false
                      viewModel.openOrGenerateMapPage()
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Invitar colaborador (Drive)") },
                    leadingIcon = { Icon(Icons.Default.GroupAdd, null) },
                    onClick = {
                      showMenu = false
                      showCollaboratorDialog = true
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Guardar en Google Drive") },
                    leadingIcon = { Icon(Icons.Default.CloudUpload, null) },
                    onClick = {
                      showMenu = false
                      activity?.let { viewModel.backupToDrive(it) }
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Exportar PDF / Imágenes") },
                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                    onClick = {
                      showMenu = false
                      showExportDialog = true
                    },
                  )
                }
              }
            }
          },
        )
      }
    },
    bottomBar = {
      if (isEditMode && currentPage != null) {
        EditModeBottomBar(
          selectedElement = selectedElement,
          isDrawingMode = isDrawingMode,
          activeBrushTool = activeBrushTool,
          activeBrushColorHex = activeBrushColorHex,
          snapEnabled = snapEnabled,
          canMoveLeft = currentPageIndex > 0,
          canMoveRight = currentPageIndex < currentAlbum.pages.lastIndex,
          canDeletePage = currentAlbum.pages.size > 1,
          hasStrokes = currentPage.drawStrokes.isNotEmpty(),
          onAddPhotos = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          onAddText = { showNewTextDialog = true },
          onOpenStickers = { showStickersSheet = true },
          onToggleDrawing = viewModel::toggleDrawingMode,
          onSelectBrushTool = viewModel::setBrushTool,
          onSelectBrushColor = viewModel::setBrushColor,
          onClearDrawings = viewModel::clearPageDrawings,
          onToggleSnap = viewModel::toggleSnapEnabled,
          onOpenTemplates = { showTemplateSheet = true },
          onOpenBackgrounds = { showBackgroundSheet = true },
          onAddPage = { viewModel.addNewPage() },
          onDuplicatePage = viewModel::duplicateCurrentPage,
          onMovePageLeft = { viewModel.moveCurrentPage(-1) },
          onMovePageRight = { viewModel.moveCurrentPage(1) },
          onDeletePage = viewModel::deleteCurrentPage,
          onEditSelectedPhoto = { el -> onOpenPhotoEditor(currentAlbum.id, currentPage.id, el.id) },
          onSetPhotoCornerStyle = viewModel::setPhotoCornerStyle,
          onEditSelectedText = { el -> showTextDialog = el },
          onRotateSelected = { viewModel.rotateSelectedElementBy(15f) },
          onDuplicateSelected = viewModel::duplicateSelectedElement,
          onToggleLockSelected = viewModel::toggleSelectedElementLock,
          onCenterSelected = { viewModel.centerSelectedElement(horizontal = true, vertical = false) },
          onBringFront = viewModel::bringSelectedToFront,
          onSendBack = viewModel::sendSelectedToBack,
          onDeleteSelected = viewModel::deleteSelectedElement,
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .background(MaterialTheme.colorScheme.background),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        when (val progress = backupProgress) {
          is BackupProgressState.Running -> {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
              Text(progress.message, style = MaterialTheme.typography.labelSmall)
              Spacer(Modifier.height(4.dp))
              LinearProgressIndicator(progress = { progress.progress }, modifier = Modifier.fillMaxWidth())
            }
          }
          is BackupProgressState.Success -> {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              modifier = Modifier.fillMaxWidth().clickable { viewModel.dismissBackupBanner() },
            ) {
              Text(
                text = progress.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          }
          is BackupProgressState.Error -> {
            Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = progress.message,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f),
                )
                if (progress.retryAlbumId != null && activity != null) {
                  TextButton(onClick = { viewModel.backupToDrive(activity) }) { Text("Reintentar") }
                }
              }
            }
          }
          BackupProgressState.Idle -> Unit
        }

        if (isExporting) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val tipId = if (isEditMode) "viewer_edit_tip" else "viewer_read_tip"
        ContextualTipBanner(
          visible = !isImmersive && !settings.seenTips.contains(tipId),
          text =
            if (isEditMode) {
              "Toca con 2 dedos para deshacer. Arrastra fotos o usa las guías magnéticas."
            } else {
              "Toca la página para pantalla completa, doble toque para zoom o desliza el borde."
            },
          onDismiss = { viewModel.markTipSeen(tipId) },
        )

        BoxWithConstraints(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .graphicsLayer {
                scaleX = bookScale
                scaleY = bookScale
              },
        ) {
          val isDoubleSpread = !isEditMode && (maxWidth > maxHeight || maxWidth >= 700.dp)
          PageCurlBookCanvas(
            album = currentAlbum,
            currentPageIndex = currentPageIndex,
            isDoubleSpread = isDoubleSpread,
            isEditMode = isEditMode,
            selectedElementId = selectedElementId,
            resolveImageFile = viewModel::resolveImageFile,
            onPageChanged = viewModel::setCurrentPageIndex,
            onSelectElement = viewModel::selectElement,
            onMoveResizeRotateElement = viewModel::updateElementTransform,
            onTapPhotoInReadMode = { el -> zoomPhotoElement = el },
            onTapEmptySlotInEditMode = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onToggleBookmark = viewModel::toggleBookmark,
            isDrawingMode = isDrawingMode,
            activeBrushTool = activeBrushTool,
            activeBrushColorHex = activeBrushColorHex,
            snapEnabled = snapEnabled,
            soundEnabled = settings.soundEnabled,
            hapticsEnabled = settings.hapticsEnabled,
            onAddDrawStroke = viewModel::addDrawStroke,
            onToggleImmersive = viewModel::toggleImmersive,
            onTwoFingerUndo = viewModel::undo,
          )
        }

        AnimatedVisibility(
          visible = !isEditMode && !isImmersive,
          enter = fadeIn() + slideInVertically { it },
          exit = fadeOut() + slideOutVertically { it },
        ) {
          Surface(
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().frostedEditorialBar().navigationBarsPadding(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (currentAlbum.pages.size > 1) {
                Slider(
                  value = currentPageIndex.toFloat(),
                  onValueChange = { viewModel.setCurrentPageIndex(it.roundToInt()) },
                  valueRange = 0f..(currentAlbum.pages.lastIndex.coerceAtLeast(1)).toFloat(),
                  modifier = Modifier.weight(1f),
                )
              } else {
                Text(
                  text = "Desliza o toca los bordes para pasar página",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.weight(1f),
                )
              }
              Spacer(Modifier.width(12.dp))
              Text(
                text = "${currentPageIndex + 1}/${currentAlbum.pages.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      // Slideshow Floating Control Bar
      if (isSlideshowActive) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          tonalElevation = 8.dp,
          shadowElevation = 10.dp,
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(bottom = 18.dp)
              .frostedEditorialBar(RoundedCornerShape(24.dp), withBorder = true),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(onClick = viewModel::toggleSlideshow) {
              Icon(Icons.Default.Pause, contentDescription = "Detener presentación")
            }
            Text(
              text = "Presentación · ${currentPageIndex + 1}/${currentAlbum.pages.size}",
              style = MaterialTheme.typography.labelLarge,
            )
            IconButton(onClick = viewModel::toggleSlideshowMusic) {
              Icon(
                imageVector = if (slideshowMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                contentDescription = "Música ambiente",
              )
            }
          }
        }
      }
    }
  }

  // Sheets & Dialogs
  if (showThumbnailSheet) {
    ThumbnailIndexSheet(
      album = currentAlbum,
      currentPageIndex = currentPageIndex,
      resolveImageFile = viewModel::resolveImageFile,
      onSelectPage = viewModel::setCurrentPageIndex,
      onDismiss = { showThumbnailSheet = false },
    )
  }

  if (showTemplateSheet && currentPage != null) {
    CategorizedTemplateSheet(
      currentPage = currentPage,
      onSelectTemplate = viewModel::applyTemplate,
      onDismiss = { showTemplateSheet = false },
    )
  }

  if (showBackgroundSheet && currentPage != null) {
    BackgroundSelectorSheet(
      currentPage = currentPage,
      onSelectBackground = viewModel::updatePageBackground,
      onDismiss = { showBackgroundSheet = false },
    )
  }

  if (showStickersSheet) {
    StickersAndWashiSheet(
      onAddSticker = viewModel::addSticker,
      onAddWashiTape = viewModel::addWashiTape,
      onDismiss = { showStickersSheet = false },
    )
  }

  if (showTimelineSheet) {
    TimelineSheet(
      album = currentAlbum,
      resolveImageFile = viewModel::resolveImageFile,
      onJumpToPage = viewModel::setCurrentPageIndex,
      onDismiss = { showTimelineSheet = false },
    )
  }

  if (showExportDialog) {
    PrintExportDialog(
      onExportPdf = { size -> viewModel.exportPdfWithSize(size) },
      onExportImages = { size -> viewModel.exportPagesAsImages(size) },
      onDismiss = { showExportDialog = false },
    )
  }

  if (showCollaboratorDialog) {
    InviteCollaboratorDialog(
      existingCollaborators = currentAlbum.collaborators,
      onInvite = { email -> activity?.let { viewModel.inviteCollaborator(it, email) } },
      onDismiss = { showCollaboratorDialog = false },
    )
  }

  val editingTextEl = showTextDialog
  if (showNewTextDialog || editingTextEl != null) {
    RichTextElementEditorDialog(
      initialElement = editingTextEl,
      onDismiss = {
        showNewTextDialog = false
        showTextDialog = null
      },
      onConfirm = { text, font, sizeSp, colorHex, align, lineHeight, hasShadow, hasOutline, curve ->
        if (editingTextEl != null) {
          viewModel.updateTextElement(
            element = editingTextEl,
            text = text,
            fontStyle = font,
            fontSizeSp = sizeSp,
            colorHex = colorHex,
            align = align,
            lineHeightMultiplier = lineHeight,
            hasShadow = hasShadow,
            hasOutline = hasOutline,
            curveAmount = curve,
          )
        } else {
          viewModel.addTextToCurrentPage(
            text = text,
            fontStyle = font,
            fontSizeSp = sizeSp,
            colorHex = colorHex,
            align = align,
            hasShadow = hasShadow,
            hasOutline = hasOutline,
            curveAmount = curve,
          )
        }
        showNewTextDialog = false
        showTextDialog = null
      },
    )
  }

  zoomPhotoElement?.let { photoEl ->
    val file = viewModel.resolveImageFile(photoEl.originalImageName, photoEl.editedImageName)
    AlertDialog(
      onDismissRequest = { zoomPhotoElement = null },
      confirmButton = {
        if (!currentAlbum.isReadOnly && currentPage != null) {
          Button(
            onClick = {
              zoomPhotoElement = null
              onOpenPhotoEditor(currentAlbum.id, currentPage.id, photoEl.id)
            }
          ) {
            Icon(Icons.Default.Tune, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Editar foto")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { zoomPhotoElement = null }) { Text("Cerrar") }
      },
      text = {
        Box(modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(10.dp))) {
          PhotoElementView(imageFile = file, element = photoEl, modifier = Modifier.fillMaxSize())
        }
      },
    )
  }

  if (showShareDialog) {
    AlertDialog(
      onDismissRequest = { showShareDialog = false },
      title = { Text("Compartir álbum") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "La otra persona recibirá exactamente las mismas páginas, fotos, ediciones, tapa y orden.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Button(
            onClick = {
              showShareDialog = false
              showPrivacyWarning = ShareMode.DRIVE_EMAIL
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Compartir por Google Drive (correo o enlace)")
          }
          OutlinedButton(
            onClick = {
              showShareDialog = false
              showPrivacyWarning = ShareMode.PACKAGE_INTENT
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Enviar archivo .albumlibro (WhatsApp, correo…)")
          }
          OutlinedButton(
            onClick = {
              showShareDialog = false
              showCollaboratorDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.GroupAdd, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Invitar colaborador (Drive)")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showShareDialog = false }) { Text("Cancelar") }
      },
    )
  }

  showPrivacyWarning?.let { mode ->
    AlertDialog(
      onDismissRequest = { showPrivacyWarning = null },
      title = { Text("Aviso de privacidad") },
      text = {
        Text(
          "Estás dando acceso a las fotos de este álbum. Quien reciba el archivo o el enlace podrá ver y guardar una copia del libro completo."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showPrivacyWarning = null
            when (mode) {
              ShareMode.DRIVE_EMAIL -> showDriveEmailDialog = true
              ShareMode.PACKAGE_INTENT -> viewModel.shareAlbumPackageFile()
            }
          }
        ) {
          Text("Continuar y compartir")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPrivacyWarning = null }) { Text("Cancelar") }
      },
    )
  }

  if (showDriveEmailDialog) {
    var emailInput by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showDriveEmailDialog = false },
      title = { Text("Permisos en Google Drive") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Escribe el correo de la persona para darle acceso de lectura, o déjalo vacío para generar un enlace compartible.",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it },
            label = { Text("Correo (opcional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showDriveEmailDialog = false
            activity?.let { viewModel.shareViaDrive(it, emailInput.trim().ifBlank { null }) }
          }
        ) {
          Text(if (emailInput.isBlank()) "Generar enlace" else "Compartir con correo")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDriveEmailDialog = false }) { Text("Cancelar") }
      },
    )
  }
}

private enum class ShareMode {
  DRIVE_EMAIL,
  PACKAGE_INTENT,
}

@Composable
private fun EditModeBottomBar(
  selectedElement: PageElement?,
  isDrawingMode: Boolean,
  activeBrushTool: DrawingBrushTool,
  activeBrushColorHex: Long,
  snapEnabled: Boolean,
  canMoveLeft: Boolean,
  canMoveRight: Boolean,
  canDeletePage: Boolean,
  hasStrokes: Boolean,
  onAddPhotos: () -> Unit,
  onAddText: () -> Unit,
  onOpenStickers: () -> Unit,
  onToggleDrawing: () -> Unit,
  onSelectBrushTool: (DrawingBrushTool) -> Unit,
  onSelectBrushColor: (Long) -> Unit,
  onClearDrawings: () -> Unit,
  onToggleSnap: () -> Unit,
  onOpenTemplates: () -> Unit,
  onOpenBackgrounds: () -> Unit,
  onAddPage: () -> Unit,
  onDuplicatePage: () -> Unit,
  onMovePageLeft: () -> Unit,
  onMovePageRight: () -> Unit,
  onDeletePage: () -> Unit,
  onEditSelectedPhoto: (PageElement) -> Unit,
  onSetPhotoCornerStyle: (PhotoCornerStyle) -> Unit,
  onEditSelectedText: (PageElement) -> Unit,
  onRotateSelected: () -> Unit,
  onDuplicateSelected: () -> Unit,
  onToggleLockSelected: () -> Unit,
  onCenterSelected: () -> Unit,
  onBringFront: () -> Unit,
  onSendBack: () -> Unit,
  onDeleteSelected: () -> Unit,
) {
  val brushColors = listOf(0xFF5A181F, 0xFF1B1614, 0xFFC8A24B, 0xFF1E3046, 0xFF214033, 0xFFFDFBF7)

  Surface(
    tonalElevation = 6.dp,
    shadowElevation = 8.dp,
    modifier = Modifier.fillMaxWidth().frostedEditorialBar(),
  ) {
    Column(modifier = Modifier.navigationBarsPadding().padding(vertical = 8.dp)) {
      AnimatedVisibility(visible = isDrawingMode) {
        Column(modifier = Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(DrawingBrushTool.entries) { tool ->
              FilterChip(
                selected = activeBrushTool == tool,
                onClick = { onSelectBrushTool(tool) },
                label = { Text(tool.labelEs) },
              )
            }
            if (hasStrokes) {
              item {
                OutlinedButton(onClick = onClearDrawings) {
                  Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Limpiar")
                }
              }
            }
          }
          LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(brushColors) { hex ->
              Box(
                modifier =
                  Modifier.size(28.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                      width = if (activeBrushColorHex == hex) 2.5.dp else 1.dp,
                      color = MaterialTheme.colorScheme.primary,
                      shape = CircleShape,
                    )
                    .clickable { onSelectBrushColor(hex) }
              )
            }
          }
        }
      }

      AnimatedVisibility(
        visible = !isDrawingMode && selectedElement != null,
        enter = fadeIn() + slideInVertically { it / 2 },
      ) {
        selectedElement?.let { el ->
          Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            LazyRow(
              contentPadding = PaddingValues(horizontal = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (el.type == ElementType.PHOTO) {
                item {
                  Button(onClick = { onEditSelectedPhoto(el) }, modifier = Modifier.testTag("edit_photo_action")) {
                    Icon(Icons.Default.Tune, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Editar foto")
                  }
                }
              } else if (el.type == ElementType.TEXT) {
                item {
                  Button(onClick = { onEditSelectedText(el) }) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Editar texto")
                  }
                }
              }
              item {
                OutlinedButton(onClick = onRotateSelected, enabled = !el.isLocked) {
                  Icon(Icons.AutoMirrored.Filled.RotateRight, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("+15°")
                }
              }
              item {
                OutlinedButton(onClick = onCenterSelected, enabled = !el.isLocked) {
                  Icon(Icons.Default.CenterFocusStrong, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Centrar")
                }
              }
              item {
                OutlinedButton(onClick = onDuplicateSelected) {
                  Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Duplicar")
                }
              }
              item {
                OutlinedButton(onClick = onToggleLockSelected) {
                  Icon(
                    if (el.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(if (el.isLocked) "Desbloquear" else "Fijar")
                }
              }
              item {
                OutlinedButton(onClick = onBringFront) {
                  Icon(Icons.Default.FlipToFront, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Frente")
                }
              }
              item {
                OutlinedButton(onClick = onSendBack) {
                  Icon(Icons.Default.FlipToBack, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Atrás")
                }
              }
              item {
                OutlinedButton(onClick = onDeleteSelected) {
                  Icon(
                    Icons.Default.Delete,
                    contentDescription = "Eliminar elemento",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }

            if (el.type == ElementType.PHOTO) {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                items(PhotoCornerStyle.entries) { style ->
                  FilterChip(
                    selected = el.photoCornerStyle == style,
                    onClick = { onSetPhotoCornerStyle(style) },
                    label = { Text(style.labelEs) },
                  )
                }
              }
            }
          }
        }
      }

      LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = false,
            onClick = onAddPhotos,
            label = { Text("Fotos") },
            leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("add_photos_chip"),
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onAddText,
            label = { Text("Texto") },
            leadingIcon = { Icon(Icons.Default.TextFields, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("add_text_chip"),
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onOpenStickers,
            label = { Text("Pegatinas") },
            leadingIcon = { Icon(Icons.Default.EmojiEmotions, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("add_stickers_chip"),
          )
        }
        item {
          FilterChip(
            selected = isDrawingMode,
            onClick = onToggleDrawing,
            label = { Text("Dibujar") },
            leadingIcon = { Icon(Icons.Default.Brush, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("toggle_draw_chip"),
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onOpenTemplates,
            label = { Text("Plantilla") },
            leadingIcon = { Icon(Icons.Default.Layers, null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("open_templates_chip"),
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onOpenBackgrounds,
            label = { Text("Fondo") },
            leadingIcon = { Icon(Icons.Default.Palette, null, modifier = Modifier.size(18.dp)) },
          )
        }
        item {
          FilterChip(
            selected = snapEnabled,
            onClick = onToggleSnap,
            label = { Text("Guías") },
            leadingIcon = { Icon(Icons.Default.Grid4x4, null, modifier = Modifier.size(18.dp)) },
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onAddPage,
            label = { Text("Nueva pág.") },
            leadingIcon = { Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp)) },
          )
        }
        item {
          FilterChip(
            selected = false,
            onClick = onDuplicatePage,
            label = { Text("Duplicar") },
            leadingIcon = { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(18.dp)) },
          )
        }
        if (canMoveLeft) {
          item {
            FilterChip(selected = false, onClick = onMovePageLeft, label = { Text("← Mover") })
          }
        }
        if (canMoveRight) {
          item {
            FilterChip(selected = false, onClick = onMovePageRight, label = { Text("Mover →") })
          }
        }
        if (canDeletePage) {
          item {
            FilterChip(
              selected = false,
              onClick = onDeletePage,
              label = { Text("Eliminar pág.") },
              leadingIcon = { Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp)) },
            )
          }
        }
      }
    }
  }
}
