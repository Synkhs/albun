package com.example.ui.bookviewer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.Album
import com.example.domain.model.BookPage
import com.example.domain.model.ElementTextAlign
import com.example.domain.model.ElementType
import com.example.domain.model.PageBackground
import com.example.domain.model.PageElement
import com.example.domain.model.PageTemplate
import com.example.domain.model.PageTemplateDefaults
import com.example.domain.model.PrintPageSize
import com.example.domain.model.StickerCatalog
import com.example.domain.model.StickerCategory
import com.example.domain.model.TemplateCategory
import com.example.domain.model.TextFontStyle
import com.example.domain.model.TextStylePreset
import com.example.ui.theme.toFontFamily
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThumbnailIndexSheet(
  album: Album,
  currentPageIndex: Int,
  resolveImageFile: (String?, String?) -> File?,
  onSelectPage: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Índice de páginas (${album.pages.size})", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.height(360.dp),
      ) {
        items(album.pages, key = { it.id }) { page ->
          val isCurrent = page.pageIndex == currentPageIndex
          val isBookmarked = album.bookmarkedPageIndex == page.pageIndex
          val firstPhoto = page.elements.firstOrNull { it.type == ElementType.PHOTO }
          val thumbFile = firstPhoto?.let { resolveImageFile(it.originalImageName, it.editedImageName) }
          Box(
            modifier =
              Modifier.height(132.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(page.backgroundColorHex))
                .border(
                  width = if (isCurrent) 2.5.dp else 1.dp,
                  color =
                    if (isCurrent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                  shape = RoundedCornerShape(8.dp),
                )
                .clickable {
                  onSelectPage(page.pageIndex)
                  onDismiss()
                },
          ) {
            if (thumbFile != null && thumbFile.exists()) {
              Image(
                painter = rememberAsyncImagePainter(thumbFile),
                contentDescription = "Miniatura página ${page.pageIndex + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else if (page.isMapPage) {
              Icon(
                Icons.Default.LocationOn,
                contentDescription = "Mapa de recuerdos",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
              )
            }
            Surface(
              color = Color.Black.copy(alpha = 0.58f),
              shape = RoundedCornerShape(topEnd = 6.dp),
              modifier = Modifier.align(Alignment.BottomStart),
            ) {
              Text(
                text = if (page.isMapPage) "Mapa" else "Pág. ${page.pageIndex + 1}",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (isBookmarked) {
              Icon(
                Icons.Filled.Bookmark,
                contentDescription = "Marcapáginas",
                tint = Color(album.coverDecor.bookmarkColorHex),
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp),
              )
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorizedTemplateSheet(
  currentPage: BookPage,
  onSelectTemplate: (PageTemplate) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedCategory by remember { mutableStateOf<TemplateCategory?>(null) }
  val filtered =
    remember(selectedCategory) {
      if (selectedCategory == null) PageTemplate.entries
      else PageTemplate.entries.filter { it.category == selectedCategory }
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Plantillas editoriales (${PageTemplate.entries.size})", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(10.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("Todas") },
          )
        }
        items(TemplateCategory.entries) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat.labelEs) },
          )
        }
      }
      Spacer(Modifier.height(12.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.height(320.dp),
      ) {
        items(filtered) { tpl ->
          val selected = currentPage.template == tpl
          Surface(
            onClick = {
              onSelectTemplate(tpl)
              onDismiss()
            },
            color =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border =
              BorderStroke(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(tpl.labelEs, style = MaterialTheme.typography.titleMedium, maxLines = 1)
              Text(
                text =
                  if (tpl.slotCount == 0) "${tpl.category.labelEs} · Libre"
                  else "${tpl.category.labelEs} · ${tpl.slotCount} foto(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundSelectorSheet(
  currentPage: BookPage,
  onSelectBackground: (PageBackground, Long) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Papel y fondo de página", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(12.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(PageBackground.entries) { _, bg ->
          FilterChip(
            selected = currentPage.background == bg,
            onClick = { onSelectBackground(bg, bg.defaultColorHex) },
            label = { Text(bg.labelEs) },
          )
        }
      }
      Spacer(Modifier.height(14.dp))
      Text("Colores de papel", style = MaterialTheme.typography.labelLarge)
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PageTemplateDefaults.solidPageColors.forEach { colorHex ->
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(CircleShape)
                .background(Color(colorHex))
                .border(
                  width = if (currentPage.backgroundColorHex == colorHex) 2.5.dp else 1.dp,
                  color = MaterialTheme.colorScheme.primary,
                  shape = CircleShape,
                )
                .clickable { onSelectBackground(PageBackground.SOLID_COLOR, colorHex) }
          )
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickersAndWashiSheet(
  onAddSticker: (String) -> Unit,
  onAddWashiTape: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var activeTab by remember { mutableIntStateOf(0) }
  var selectedCat by remember { mutableStateOf(StickerCategory.NATURALEZA) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
      Text("Pegatinas y cinta washi", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(8.dp))
      TabRow(selectedTabIndex = activeTab) {
        Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Pegatinas (${StickerCatalog.stickers.size})") })
        Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Cinta Washi (${StickerCatalog.washiTapes.size})") })
      }
      Spacer(Modifier.height(10.dp))
      if (activeTab == 0) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(StickerCategory.entries) { cat ->
            FilterChip(
              selected = selectedCat == cat,
              onClick = { selectedCat = cat },
              label = { Text(cat.labelEs) },
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        val itemsForCat = remember(selectedCat) { StickerCatalog.stickers.filter { it.category == selectedCat } }
        LazyVerticalGrid(
          columns = GridCells.Fixed(5),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.height(270.dp),
        ) {
          items(itemsForCat, key = { it.id }) { sticker ->
            Surface(
              onClick = {
                onAddSticker(sticker.id)
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.size(56.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = sticker.glyph,
                  fontSize = 26.sp,
                  color = sticker.tintHex?.let { Color(it) } ?: Color.Unspecified,
                )
              }
            }
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.height(280.dp),
        ) {
          items(StickerCatalog.washiTapes, key = { it.id }) { washi ->
            Surface(
              onClick = {
                onAddWashiTape(washi.id)
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(24.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(Color(washi.baseColorHex))
                      .border(1.dp, Color(washi.accentColorHex).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                )
                Text(washi.labelEs, style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun RichTextElementEditorDialog(
  initialElement: PageElement?,
  onDismiss: () -> Unit,
  onConfirm: (
    text: String,
    fontStyle: TextFontStyle,
    fontSizeSp: Float,
    colorHex: Long,
    align: ElementTextAlign,
    lineHeightMultiplier: Float,
    hasShadow: Boolean,
    hasOutline: Boolean,
    curveAmount: Float,
  ) -> Unit,
) {
  var text by remember { mutableStateOf(initialElement?.textContent ?: "") }
  var fontStyle by remember { mutableStateOf(initialElement?.fontStyle ?: TextFontStyle.LORA) }
  var fontSize by remember { mutableFloatStateOf(initialElement?.fontSizeSp ?: 16f) }
  var colorHex by remember { mutableStateOf(initialElement?.textColorHex ?: 0xFF2B211B) }
  var align by remember { mutableStateOf(initialElement?.textAlign ?: ElementTextAlign.CENTER) }
  var lineHeight by remember { mutableFloatStateOf(initialElement?.textLineHeightMultiplier ?: 1.28f) }
  var hasShadow by remember { mutableStateOf(initialElement?.textHasShadow ?: false) }
  var hasOutline by remember { mutableStateOf(initialElement?.textHasOutline ?: false) }
  var curveAmount by remember { mutableFloatStateOf(initialElement?.textCurveAmount ?: 0f) }

  val textColors =
    listOf(0xFF2B211B, 0xFF5A181F, 0xFFC8A24B, 0xFF1F3249, 0xFF2E4E3D, 0xFF8C6239, 0xFFFDFBF7)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initialElement == null) "Añadir texto editorial" else "Editar texto") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text("Pie de foto, fecha o título") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Estilos rápidos", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(TextStylePreset.entries) { preset ->
            FilterChip(
              selected = fontStyle == preset.font && kotlin.math.abs(fontSize - preset.sizeSp) < 1.5f,
              onClick = {
                fontStyle = preset.font
                fontSize = preset.sizeSp
                hasShadow = preset.hasShadow
              },
              label = { Text(preset.labelEs) },
            )
          }
        }
        Text("Tipografía (${TextFontStyle.entries.size})", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(TextFontStyle.entries) { style ->
            FilterChip(
              selected = fontStyle == style,
              onClick = { fontStyle = style },
              label = { Text(style.labelEs, fontFamily = style.toFontFamily()) },
            )
          }
        }
        Text("Tamaño: ${fontSize.roundToInt()} sp", style = MaterialTheme.typography.labelLarge)
        Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 11f..38f)

        Text("Interlineado: ${String.format("%.2f", lineHeight)}x", style = MaterialTheme.typography.labelLarge)
        Slider(value = lineHeight, onValueChange = { lineHeight = it }, valueRange = 1.0f..1.8f)

        Text("Texto curvado: ${(curveAmount * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = curveAmount, onValueChange = { curveAmount = it }, valueRange = -1f..1f)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sombra", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(6.dp))
            Switch(checked = hasShadow, onCheckedChange = { hasShadow = it })
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Contorno", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(6.dp))
            Switch(checked = hasOutline, onCheckedChange = { hasOutline = it })
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          textColors.forEach { hex ->
            Box(
              modifier =
                Modifier.size(26.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .border(
                    width = if (colorHex == hex) 2.5.dp else 1.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                  )
                  .clickable { colorHex = hex }
            )
          }
          Spacer(Modifier.weight(1f))
          IconButton(onClick = { align = ElementTextAlign.START }) {
            Icon(
              Icons.AutoMirrored.Filled.FormatAlignLeft,
              contentDescription = "Alinear izquierda",
              tint =
                if (align == ElementTextAlign.START) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { align = ElementTextAlign.CENTER }) {
            Icon(
              Icons.Default.FormatAlignCenter,
              contentDescription = "Centrar",
              tint =
                if (align == ElementTextAlign.CENTER) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { align = ElementTextAlign.END }) {
            Icon(
              Icons.AutoMirrored.Filled.FormatAlignRight,
              contentDescription = "Alinear derecha",
              tint =
                if (align == ElementTextAlign.END) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (text.isNotBlank()) {
            onConfirm(
              text.trim(),
              fontStyle,
              fontSize,
              colorHex,
              align,
              lineHeight,
              hasShadow,
              hasOutline,
              curveAmount,
            )
          }
        },
        enabled = text.isNotBlank(),
      ) {
        Text("Guardar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineSheet(
  album: Album,
  resolveImageFile: (String?, String?) -> File?,
  onJumpToPage: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val datedItems =
    remember(album.pages) {
      album.pages
        .flatMap { page ->
          page.elements
            .filter { it.type == ElementType.PHOTO }
            .map { el -> page.pageIndex to el }
        }
        .sortedBy { it.second.dateTakenMillis ?: Long.MAX_VALUE }
    }
  val dateFmt = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Text("Línea temporal de recuerdos", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(10.dp))
      if (datedItems.isEmpty()) {
        Text(
          "Añade fotografías al álbum para verlas ordenadas cronológicamente aquí.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(vertical = 24.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.height(340.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(datedItems, key = { it.second.id }) { (pageIdx, el) ->
            val file = resolveImageFile(el.originalImageName, el.editedImageName)
            val dateText =
              el.dateTakenMillis?.let { dateFmt.format(Date(it)) } ?: "Página ${pageIdx + 1}"
            Card(
              onClick = {
                onJumpToPage(pageIdx)
                onDismiss()
              },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(56.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                  if (file != null && file.exists()) {
                    Image(
                      painter = rememberAsyncImagePainter(file),
                      contentDescription = dateText,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(dateText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                  Text(
                    text =
                      if (el.exifLat != null && el.exifLon != null) "Página ${pageIdx + 1} · Con GPS"
                      else "Página ${pageIdx + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun PrintExportDialog(
  onExportPdf: (PrintPageSize) -> Unit,
  onExportImages: (PrintPageSize) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedSize by remember { mutableStateOf(PrintPageSize.A4) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Exportar para impresión") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Formato de página", style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          PrintPageSize.entries.forEach { size ->
            FilterChip(
              selected = selectedSize == size,
              onClick = { selectedSize = size },
              label = { Text(size.labelEs) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = {
            onDismiss()
            onExportPdf(selectedSize)
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Exportar libro completo en PDF")
        }
        OutlinedButton(
          onClick = {
            onDismiss()
            onExportImages(selectedSize)
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Exportar páginas como imágenes JPEG")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Cerrar") }
    },
  )
}

@Composable
fun InviteCollaboratorDialog(
  existingCollaborators: List<String>,
  onInvite: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var email by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(Icons.Default.GroupAdd, contentDescription = null) },
    title = { Text("Colaboración en Google Drive") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Invita a otro miembro de tu familia o amigo con permiso de edición sobre el archivo del álbum en Drive.",
          style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Correo de Google del colaborador") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (existingCollaborators.isNotEmpty()) {
          Text(
            "Colaboradores: ${existingCollaborators.joinToString()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onDismiss()
          onInvite(email.trim())
        },
        enabled = email.contains("@"),
      ) {
        Text("Invitar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}
