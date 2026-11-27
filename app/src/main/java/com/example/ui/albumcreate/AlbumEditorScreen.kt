package com.example.ui.albumcreate

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.CoverStyle
import com.example.domain.model.EmbossStyle
import com.example.domain.model.PageEdgeStyle
import com.example.domain.model.PageTemplateDefaults
import com.example.domain.model.TextFontStyle
import com.example.ui.components.Interactive3DBookPreview
import com.example.ui.components.tactilePress
import com.example.ui.theme.toFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlbumEditorScreen(
  onNavigateBack: () -> Unit,
  onAlbumSaved: (String) -> Unit,
  viewModel: AlbumEditorViewModel = hiltViewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()

  val coverPhotoPicker =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> if (uri != null) viewModel.setCoverPhotoUri(uri) },
    )

  val suggestedTags = listOf("Viajes", "Familia", "Boda", "Bebé", "Cumpleaños", "Mascotas", "Recuerdos")
  val ribbonColors = listOf(0xFF9E2228, 0xFFC8A24B, 0xFF1E3046, 0xFF214033, 0xFF5A181F, 0xFF2B211B)

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
          }
        },
        title = {
          Text(
            text = if (state.isEditing) "Taller de Encuadernación" else "Nuevo Álbum Libro",
            style = MaterialTheme.typography.titleLarge,
          )
        },
        actions = {
          IconButton(
            onClick = { viewModel.saveAlbum(onAlbumSaved) },
            modifier = Modifier.testTag("save_album_button"),
          ) {
            Icon(Icons.Default.Check, contentDescription = "Guardar álbum")
          }
        },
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
      // Live 3D Interactive Rotatable Book Preview
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
        ) {
          val previewFile: File? = viewModel.resolveExistingCoverPhoto()
          Box(contentAlignment = Alignment.Center) {
            Interactive3DBookPreview(
              title = state.title.ifBlank { "Viaje de Verano" },
              subtitle = state.subtitle,
              coverStyle = state.coverStyle,
              coverColorHex = state.coverColorHex,
              embossStyle = state.embossStyle,
              titleFont = state.titleFont,
              pageCount = state.pageCount,
              coverDecor = state.coverDecor,
              coverPhotoFile = previewFile,
            )
            // If newly picked URI not yet saved to disk, preview overlay
            if (state.pickedCoverPhotoUri != null) {
              androidx.compose.foundation.Image(
                painter = rememberAsyncImagePainter(state.pickedCoverPhotoUri),
                contentDescription = "Vista previa foto de portada",
                modifier = Modifier.size(64.dp).align(Alignment.BottomEnd).clip(RoundedCornerShape(8.dp)),
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Arrastra sobre el libro para girarlo en 3D",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = state.title,
        onValueChange = viewModel::updateTitle,
        label = { Text("Nombre del álbum") },
        placeholder = { Text("Ej. Toscana 2026") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("album_title_input"),
      )

      OutlinedTextField(
        value = state.subtitle,
        onValueChange = viewModel::updateSubtitle,
        label = { Text("Subtítulo (opcional)") },
        placeholder = { Text("Ej. Recuerdos en familia") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = state.createdBy,
        onValueChange = viewModel::updateAuthor,
        label = { Text("Creado por (autor)") },
        placeholder = { Text("Tu nombre") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      // 12 Cover Materials
      Text("Material de la tapa (12 acabados)", style = MaterialTheme.typography.titleMedium)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(CoverStyle.selectableMaterials) { style ->
          FilterChip(
            selected = state.coverStyle == style,
            onClick = { viewModel.updateCoverStyle(style) },
            label = { Text(style.labelEs) },
          )
        }
      }

      // Cover color palette
      Text("Color de encuadernación", style = MaterialTheme.typography.titleMedium)
      LazyRow(
        contentPadding = PaddingValues(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(PageTemplateDefaults.coverPalette) { (label, hex) ->
          val selected = state.coverColorHex == hex
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  )
                  .clickable { viewModel.updateCoverColor(hex) }
            )
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
          }
        }
      }

      // 4 Engraving Effects
      Text("Grabado del título", style = MaterialTheme.typography.titleMedium)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(EmbossStyle.selectableEffects) { emboss ->
          FilterChip(
            selected = state.embossStyle == emboss,
            onClick = { viewModel.updateEmbossStyle(emboss) },
            label = { Text(emboss.labelEs) },
          )
        }
      }

      // Cover Decorations
      Text("Detalles de portada y cierre", style = MaterialTheme.typography.titleMedium)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = state.coverDecor.hasFrame,
          onClick = { viewModel.updateDecor { it.copy(hasFrame = !it.hasFrame) } },
          label = { Text("Marco grabado") },
        )
        FilterChip(
          selected = state.coverDecor.hasMetalCorners,
          onClick = { viewModel.updateDecor { it.copy(hasMetalCorners = !it.hasMetalCorners) } },
          label = { Text("Esquineros metálicos") },
        )
        FilterChip(
          selected = state.coverDecor.hasRibbon,
          onClick = { viewModel.updateDecor { it.copy(hasRibbon = !it.hasRibbon) } },
          label = { Text("Cinta marcapáginas") },
        )
        FilterChip(
          selected = state.coverDecor.hasStrapClasp,
          onClick = { viewModel.updateDecor { it.copy(hasStrapClasp = !it.hasStrapClasp) } },
          label = { Text("Correa y hebilla") },
        )
        FilterChip(
          selected = state.coverDecor.hasWaxSeal,
          onClick = { viewModel.updateDecor { it.copy(hasWaxSeal = !it.hasWaxSeal) } },
          label = { Text("Sello de lacre") },
        )
      }

      // Cover Photo Window
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            coverPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Foto en portada")
        }
        if (state.pickedCoverPhotoUri != null || state.coverDecor.coverPhotoName != null) {
          TextButton(onClick = viewModel::clearCoverPhoto) {
            Icon(Icons.Default.Close, contentDescription = "Quitar foto", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Quitar")
          }
        }
      }

      // Spine & Bookmark Ribbon & Page Edge Styles
      Text("Cantos de las páginas", style = MaterialTheme.typography.titleMedium)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PageEdgeStyle.entries.forEach { edge ->
          FilterChip(
            selected = state.coverDecor.pageEdgeStyle == edge,
            onClick = { viewModel.setPageEdgeStyle(edge) },
            label = { Text(edge.labelEs) },
          )
        }
      }

      Text("Color de lomo y cinta", style = MaterialTheme.typography.titleMedium)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          FilterChip(
            selected = state.coverDecor.spineColorHex == null,
            onClick = { viewModel.updateDecor { it.copy(spineColorHex = null) } },
            label = { Text("Lomo igual") },
          )
        }
        items(PageTemplateDefaults.coverPalette.take(5)) { (lbl, hex) ->
          FilterChip(
            selected = state.coverDecor.spineColorHex == hex,
            onClick = { viewModel.updateDecor { it.copy(spineColorHex = hex) } },
            label = { Text("Lomo $lbl") },
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Cinta:", style = MaterialTheme.typography.labelLarge)
        ribbonColors.forEach { hex ->
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .border(
                  width = if (state.coverDecor.bookmarkColorHex == hex) 2.5.dp else 1.dp,
                  color = MaterialTheme.colorScheme.primary,
                  shape = CircleShape,
                )
                .clickable { viewModel.updateDecor { it.copy(bookmarkColorHex = hex) } }
          )
        }
      }

      // Title Typography
      Text("Tipografía de portada", style = MaterialTheme.typography.titleMedium)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(TextFontStyle.entries) { font ->
          FilterChip(
            selected = state.titleFont == font,
            onClick = { viewModel.updateTitleFont(font) },
            label = { Text(font.labelEs, fontFamily = font.toFontFamily()) },
          )
        }
      }

      // Tags
      Text("Etiquetas / colección", style = MaterialTheme.typography.titleMedium)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        suggestedTags.forEach { tag ->
          FilterChip(
            selected = tag in state.tags,
            onClick = { viewModel.toggleTag(tag) },
            label = { Text(tag) },
          )
        }
      }

      Button(
        onClick = { viewModel.saveAlbum(onAlbumSaved) },
        modifier =
          Modifier.fillMaxWidth()
            .height(54.dp)
            .tactilePress()
            .testTag("create_album_submit"),
      ) {
        Text(if (state.isEditing) "Guardar encuadernación" else "Crear libro y abrir")
      }
    }
  }
}
