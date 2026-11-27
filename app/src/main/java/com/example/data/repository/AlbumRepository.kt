package com.example.data.repository

import android.net.Uri
import com.example.data.local.MediaStorageManager
import com.example.data.local.SettingsDataStore
import com.example.data.local.entity.AlbumDao
import com.example.data.local.entity.toDomain
import com.example.data.local.entity.toEntity
import com.example.domain.model.Album
import com.example.domain.model.BookPage
import com.example.domain.model.CoverDecorConfig
import com.example.domain.model.CoverStyle
import com.example.domain.model.DrawingStroke
import com.example.domain.model.ElementTextAlign
import com.example.domain.model.ElementType
import com.example.domain.model.EmbossStyle
import com.example.domain.model.PageBackground
import com.example.domain.model.PageElement
import com.example.domain.model.PageTemplate
import com.example.domain.model.PageTemplateDefaults
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.TextFontStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class MagicAutoAlbumReport(
  val albumId: String,
  val totalSelected: Int,
  val importedCount: Int,
  val skippedDuplicates: Int,
  val skippedBlurry: Int,
  val mapPageCreated: Boolean,
)

interface AlbumRepository {
  fun observeAllAlbums(): Flow<List<Album>>
  fun observeAlbum(albumId: String): Flow<Album?>
  suspend fun getAlbumOnce(albumId: String): Album?
  suspend fun createAlbum(
    title: String,
    subtitle: String,
    createdBy: String,
    coverStyle: CoverStyle,
    coverColorHex: Long,
    embossStyle: EmbossStyle,
    titleFont: TextFontStyle,
    coverDecor: CoverDecorConfig = CoverDecorConfig(),
    tags: List<String> = emptyList(),
    coverPhotoUri: Uri? = null,
  ): String

  suspend fun updateAlbumCover(
    albumId: String,
    title: String,
    subtitle: String,
    createdBy: String,
    coverStyle: CoverStyle,
    coverColorHex: Long,
    embossStyle: EmbossStyle,
    titleFont: TextFontStyle,
    coverDecor: CoverDecorConfig = CoverDecorConfig(),
    tags: List<String> = emptyList(),
    coverPhotoUri: Uri? = null,
  )

  suspend fun renameAlbum(albumId: String, newTitle: String)
  suspend fun duplicateAlbum(albumId: String): String?
  suspend fun deleteAlbum(albumId: String)
  suspend fun toggleBookmark(albumId: String, pageIndex: Int)
  suspend fun toggleFavorite(albumId: String)
  suspend fun updateAlbumTags(albumId: String, tags: List<String>)
  suspend fun toggleAlbumLock(albumId: String)
  suspend fun reorderAlbums(orderedIds: List<String>)
  suspend fun addCollaborator(albumId: String, email: String)

  suspend fun addPage(albumId: String, template: PageTemplate = PageTemplate.SINGLE_LARGE): String
  suspend fun duplicatePage(albumId: String, pageId: String)
  suspend fun deletePage(albumId: String, pageId: String)
  suspend fun movePage(albumId: String, pageId: String, delta: Int)
  suspend fun applyPageTemplate(albumId: String, pageId: String, template: PageTemplate)
  suspend fun updatePageBackground(
    albumId: String,
    pageId: String,
    background: PageBackground,
    colorHex: Long = background.defaultColorHex,
  )

  suspend fun updatePageDrawStrokes(albumId: String, pageId: String, strokes: List<DrawingStroke>)
  suspend fun replacePageState(albumId: String, page: BookPage)
  suspend fun addMapPageIfHasLocations(albumId: String): String?

  suspend fun addPhotosToPage(albumId: String, pageId: String, uris: List<Uri>)
  suspend fun addTextToPage(
    albumId: String,
    pageId: String,
    text: String,
    fontStyle: TextFontStyle,
    fontSizeSp: Float,
    colorHex: Long,
    align: ElementTextAlign,
    hasShadow: Boolean = false,
    hasOutline: Boolean = false,
    curveAmount: Float = 0f,
  )

  suspend fun addStickerToPage(albumId: String, pageId: String, stickerId: String)
  suspend fun addWashiTapeToPage(albumId: String, pageId: String, washiId: String)
  suspend fun updateElement(albumId: String, element: PageElement)
  suspend fun updatePhotoEditConfig(
    albumId: String,
    pageId: String,
    elementId: String,
    editConfig: PhotoEditConfig,
  )

  suspend fun deleteElement(albumId: String, elementId: String)
  suspend fun duplicateElement(albumId: String, pageId: String, elementId: String)
  suspend fun toggleElementLock(albumId: String, pageId: String, elementId: String)
  suspend fun alignElementCenter(
    albumId: String,
    pageId: String,
    elementId: String,
    horizontal: Boolean,
    vertical: Boolean,
  )

  suspend fun bringElementToFront(albumId: String, pageId: String, elementId: String)
  suspend fun sendElementToBack(albumId: String, pageId: String, elementId: String)
  suspend fun createMagicAutoAlbum(
    title: String,
    author: String,
    uris: List<Uri>,
    skipDuplicates: Boolean = true,
    skipBlurry: Boolean = true,
  ): MagicAutoAlbumReport

  suspend fun saveImportedAlbum(album: Album)
  suspend fun getAlbumsNeedingBackup(): List<Album>
  suspend fun markAlbumBackedUp(albumId: String, driveFileId: String, backedUpAt: Long)
}

@Singleton
class AlbumRepositoryImpl @Inject constructor(
  private val albumDao: AlbumDao,
  private val mediaStorageManager: MediaStorageManager,
  private val settingsDataStore: SettingsDataStore,
) : AlbumRepository {

  private val repoJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  override fun observeAllAlbums(): Flow<List<Album>> =
    albumDao.observeAllAlbumsWithPages().map { list -> list.map { it.toDomain() } }

  override fun observeAlbum(albumId: String): Flow<Album?> =
    albumDao.observeAlbumWithPages(albumId).map { it?.toDomain() }

  override suspend fun getAlbumOnce(albumId: String): Album? =
    albumDao.getAlbumWithPages(albumId)?.toDomain()

  override suspend fun createAlbum(
    title: String,
    subtitle: String,
    createdBy: String,
    coverStyle: CoverStyle,
    coverColorHex: Long,
    embossStyle: EmbossStyle,
    titleFont: TextFontStyle,
    coverDecor: CoverDecorConfig,
    tags: List<String>,
    coverPhotoUri: Uri?,
  ): String {
    val albumId = UUID.randomUUID().toString()
    val quality = settingsDataStore.settingsFlow.first().photoQuality
    val savedCoverPhoto =
      coverPhotoUri?.let { mediaStorageManager.importCoverPhoto(albumId, it, quality) }
        ?: coverDecor.coverPhotoName
    val finalDecor = coverDecor.copy(coverPhotoName = savedCoverPhoto)

    val firstPageId = UUID.randomUUID().toString()
    val secondPageId = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    val album =
      Album(
        id = albumId,
        title = title.trim().ifEmpty { "Mi Álbum" },
        subtitle = subtitle.trim(),
        createdBy = createdBy.trim(),
        tags = tags,
        coverStyle = coverStyle,
        coverColorHex = coverColorHex,
        embossStyle = embossStyle,
        titleFont = titleFont,
        coverDecor = finalDecor,
        lastModifiedAt = now,
        needsBackup = true,
        pages =
          listOf(
            BookPage(
              id = firstPageId,
              albumId = albumId,
              pageIndex = 0,
              template = PageTemplate.PHOTO_CAPTION,
              background = PageBackground.CREAM,
              backgroundColorHex = PageBackground.CREAM.defaultColorHex,
              elements =
                listOfNotNull(
                  PageTemplateDefaults.createDefaultTextFor(PageTemplate.PHOTO_CAPTION, firstPageId)
                ),
            ),
            BookPage(
              id = secondPageId,
              albumId = albumId,
              pageIndex = 1,
              template = PageTemplate.COLLAGE_2,
              background = PageBackground.CREAM,
              backgroundColorHex = PageBackground.CREAM.defaultColorHex,
            ),
          ),
      )
    saveImportedAlbum(album)
    return albumId
  }

  override suspend fun updateAlbumCover(
    albumId: String,
    title: String,
    subtitle: String,
    createdBy: String,
    coverStyle: CoverStyle,
    coverColorHex: Long,
    embossStyle: EmbossStyle,
    titleFont: TextFontStyle,
    coverDecor: CoverDecorConfig,
    tags: List<String>,
    coverPhotoUri: Uri?,
  ) {
    val existing = albumDao.getAlbumWithPages(albumId)?.toDomain() ?: return
    val quality = settingsDataStore.settingsFlow.first().photoQuality
    val savedCoverPhoto =
      coverPhotoUri?.let { mediaStorageManager.importCoverPhoto(albumId, it, quality) }
        ?: coverDecor.coverPhotoName
    val updated =
      existing.copy(
        title = title.trim().ifEmpty { existing.title },
        subtitle = subtitle.trim(),
        createdBy = createdBy.trim(),
        coverStyle = coverStyle,
        coverColorHex = coverColorHex,
        embossStyle = embossStyle,
        titleFont = titleFont,
        coverDecor = coverDecor.copy(coverPhotoName = savedCoverPhoto),
        tags = tags,
        lastModifiedAt = System.currentTimeMillis(),
        needsBackup = true,
      )
    albumDao.upsertAlbum(updated.toEntity())
  }

  override suspend fun renameAlbum(albumId: String, newTitle: String) {
    val existing = albumDao.getAlbumWithPages(albumId)?.album ?: return
    val trimmed = newTitle.trim()
    if (trimmed.isNotEmpty()) {
      albumDao.upsertAlbum(
        existing.copy(title = trimmed, lastModifiedAt = System.currentTimeMillis(), needsBackup = true)
      )
    }
  }

  override suspend fun duplicateAlbum(albumId: String): String? {
    val source = getAlbumOnce(albumId) ?: return null
    val newAlbumId = UUID.randomUUID().toString()
    mediaStorageManager.copyAlbumMedia(albumId, newAlbumId)
    val copiedPages =
      source.pages.map { page ->
        val newPageId = UUID.randomUUID().toString()
        page.copy(
          id = newPageId,
          albumId = newAlbumId,
          elements =
            page.elements.map { el ->
              el.copy(id = UUID.randomUUID().toString(), pageId = newPageId)
            },
        )
      }
    val duplicated =
      source.copy(
        id = newAlbumId,
        title = "${source.title} (Copia)",
        isReadOnly = false,
        driveFileId = null,
        lastBackedUpAt = null,
        lastModifiedAt = System.currentTimeMillis(),
        needsBackup = true,
        pages = copiedPages,
      )
    saveImportedAlbum(duplicated)
    return newAlbumId
  }

  override suspend fun deleteAlbum(albumId: String) {
    albumDao.deleteAlbumById(albumId)
    mediaStorageManager.deleteAlbumMedia(albumId)
  }

  override suspend fun toggleBookmark(albumId: String, pageIndex: Int) {
    val existing = albumDao.getAlbumWithPages(albumId)?.album ?: return
    val nextBookmark = if (existing.bookmarkedPageIndex == pageIndex) null else pageIndex
    albumDao.updateBookmark(albumId, nextBookmark, System.currentTimeMillis())
  }

  override suspend fun toggleFavorite(albumId: String) {
    val existing = albumDao.getAlbumWithPages(albumId)?.album ?: return
    albumDao.updateFavorite(albumId, !existing.isFavorite, System.currentTimeMillis())
  }

  override suspend fun updateAlbumTags(albumId: String, tags: List<String>) {
    albumDao.updateTags(albumId, repoJson.encodeToString(tags.distinct()), System.currentTimeMillis())
  }

  override suspend fun toggleAlbumLock(albumId: String) {
    val existing = albumDao.getAlbumWithPages(albumId)?.album ?: return
    albumDao.updateLocked(albumId, !existing.isLocked, System.currentTimeMillis())
  }

  override suspend fun reorderAlbums(orderedIds: List<String>) {
    albumDao.updateSortOrders(orderedIds)
  }

  override suspend fun addCollaborator(albumId: String, email: String) {
    val existing = albumDao.getAlbumWithPages(albumId)?.toDomain() ?: return
    val clean = email.trim().lowercase(Locale.ROOT)
    if (clean.isBlank()) return
    val updated = (existing.collaborators + clean).distinct()
    albumDao.updateCollaborators(albumId, repoJson.encodeToString(updated), System.currentTimeMillis())
  }

  override suspend fun addPage(albumId: String, template: PageTemplate): String {
    val album = getAlbumOnce(albumId) ?: throw IllegalArgumentException("Álbum no encontrado")
    val nextIndex = album.pages.size
    val pageId = UUID.randomUUID().toString()
    val defaultText = PageTemplateDefaults.createDefaultTextFor(template, pageId)
    val page =
      BookPage(
        id = pageId,
        albumId = albumId,
        pageIndex = nextIndex,
        template = template,
        background = PageBackground.CREAM,
        backgroundColorHex = PageBackground.CREAM.defaultColorHex,
        elements = listOfNotNull(defaultText),
      )
    albumDao.upsertPage(page.toEntity())
    if (page.elements.isNotEmpty()) {
      albumDao.upsertElements(page.elements.map { it.toEntity() })
    }
    albumDao.markDirty(albumId, System.currentTimeMillis())
    return pageId
  }

  override suspend fun duplicatePage(albumId: String, pageId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val idx = album.pages.indexOfFirst { it.id == pageId }
    if (idx < 0) return
    val sourcePage = album.pages[idx]
    val newPageId = UUID.randomUUID().toString()
    val cloned =
      sourcePage.copy(
        id = newPageId,
        pageIndex = idx + 1,
        elements = sourcePage.elements.map { it.copy(id = UUID.randomUUID().toString(), pageId = newPageId) },
      )
    val updatedPages =
      album.pages.toMutableList().apply { add(idx + 1, cloned) }.mapIndexed { i, p -> p.copy(pageIndex = i) }
    albumDao.upsertPages(updatedPages.map { it.toEntity() })
    albumDao.upsertElements(cloned.elements.map { it.toEntity() })
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun deletePage(albumId: String, pageId: String) {
    val album = getAlbumOnce(albumId) ?: return
    if (album.pages.size <= 1) return
    albumDao.deletePageById(pageId)
    val remaining = album.pages.filterNot { it.id == pageId }.mapIndexed { idx, p -> p.copy(pageIndex = idx) }
    albumDao.upsertPages(remaining.map { it.toEntity() })
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun movePage(albumId: String, pageId: String, delta: Int) {
    val album = getAlbumOnce(albumId) ?: return
    val idx = album.pages.indexOfFirst { it.id == pageId }
    val targetIdx = (idx + delta).coerceIn(0, album.pages.lastIndex)
    if (idx < 0 || idx == targetIdx) return
    val mutable = album.pages.toMutableList()
    val moved = mutable.removeAt(idx)
    mutable.add(targetIdx, moved)
    val reindexed = mutable.mapIndexed { i, page -> page.copy(pageIndex = i) }
    albumDao.upsertPages(reindexed.map { it.toEntity() })
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun applyPageTemplate(albumId: String, pageId: String, template: PageTemplate) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val slots = PageTemplateDefaults.photoSlotsFor(template)
    val existingPhotos = page.elements.filter { it.type == ElementType.PHOTO }
    val existingOthers = page.elements.filter { it.type != ElementType.PHOTO }

    val updatedPhotos =
      existingPhotos.mapIndexed { idx, photo ->
        val slot = slots.getOrNull(idx)
        if (slot != null) {
          photo.copy(
            xFraction = slot.xFraction,
            yFraction = slot.yFraction,
            widthFraction = slot.widthFraction,
            heightFraction = slot.heightFraction,
            rotationDegrees = 0f,
          )
        } else {
          photo
        }
      }

    val existingTexts = existingOthers.filter { it.type == ElementType.TEXT }
    val finalOthers =
      if (existingTexts.isEmpty()) {
        val defaultTxt = PageTemplateDefaults.createDefaultTextFor(template, pageId)
        if (defaultTxt != null) existingOthers + defaultTxt else existingOthers
      } else {
        existingOthers
      }

    albumDao.upsertPage(page.copy(template = template).toEntity())
    albumDao.deleteElementsByPageId(pageId)
    albumDao.upsertElements((updatedPhotos + finalOthers).map { it.toEntity() })
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun updatePageBackground(
    albumId: String,
    pageId: String,
    background: PageBackground,
    colorHex: Long,
  ) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    albumDao.upsertPage(page.copy(background = background, backgroundColorHex = colorHex).toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun updatePageDrawStrokes(
    albumId: String,
    pageId: String,
    strokes: List<DrawingStroke>,
  ) {
    albumDao.updateDrawStrokes(pageId, repoJson.encodeToString(strokes))
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun replacePageState(albumId: String, page: BookPage) {
    albumDao.upsertPage(page.toEntity())
    albumDao.deleteElementsByPageId(page.id)
    if (page.elements.isNotEmpty()) {
      albumDao.upsertElements(page.elements.map { it.toEntity() })
    }
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun addMapPageIfHasLocations(albumId: String): String? {
    val album = getAlbumOnce(albumId) ?: return null
    val alreadyMap = album.pages.find { it.isMapPage }
    if (alreadyMap != null) return alreadyMap.id
    val hasGps =
      album.pages.flatMap { it.elements }.any { it.exifLat != null && it.exifLon != null }
    if (!hasGps) return null

    val pageId = UUID.randomUUID().toString()
    val mapPage =
      BookPage(
        id = pageId,
        albumId = albumId,
        pageIndex = album.pages.size,
        template = PageTemplate.BLANK,
        background = PageBackground.PARCHMENT,
        backgroundColorHex = PageBackground.PARCHMENT.defaultColorHex,
        isMapPage = true,
      )
    albumDao.upsertPage(mapPage.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
    return pageId
  }

  override suspend fun addPhotosToPage(albumId: String, pageId: String, uris: List<Uri>) {
    if (uris.isEmpty()) return
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val quality = settingsDataStore.settingsFlow.first().photoQuality
    val slots = PageTemplateDefaults.photoSlotsFor(page.template)
    val currentPhotoCount = page.elements.count { it.type == ElementType.PHOTO }
    var maxZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1

    val newElements =
      uris.mapIndexed { offset, uri ->
        val imported = mediaStorageManager.importPhotoWithMetadata(albumId, uri, quality)
        val slotIndex = currentPhotoCount + offset
        val slot = slots.getOrNull(slotIndex)
        val x = slot?.xFraction ?: (0.35f + (slotIndex % 3) * 0.15f).coerceIn(0.22f, 0.78f)
        val y = slot?.yFraction ?: (0.35f + (slotIndex % 3) * 0.14f).coerceIn(0.22f, 0.78f)
        val w = slot?.widthFraction ?: 0.56f
        val h = slot?.heightFraction ?: 0.42f
        PageElement(
          id = UUID.randomUUID().toString(),
          pageId = pageId,
          type = ElementType.PHOTO,
          xFraction = x,
          yFraction = y,
          widthFraction = w,
          heightFraction = h,
          zIndex = maxZ++,
          originalImageName = imported.fileName,
          exifLat = imported.exifLat,
          exifLon = imported.exifLon,
          dateTakenMillis = imported.dateTakenMillis,
        )
      }
    albumDao.upsertElements(newElements.map { it.toEntity() })
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun addTextToPage(
    albumId: String,
    pageId: String,
    text: String,
    fontStyle: TextFontStyle,
    fontSizeSp: Float,
    colorHex: Long,
    align: ElementTextAlign,
    hasShadow: Boolean,
    hasOutline: Boolean,
    curveAmount: Float,
  ) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val nextZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
    val element =
      PageElement(
        id = UUID.randomUUID().toString(),
        pageId = pageId,
        type = ElementType.TEXT,
        xFraction = 0.5f,
        yFraction = 0.80f,
        widthFraction = 0.78f,
        heightFraction = 0.14f,
        zIndex = nextZ,
        textContent = text,
        fontStyle = fontStyle,
        fontSizeSp = fontSizeSp,
        textColorHex = colorHex,
        textAlign = align,
        textHasShadow = hasShadow,
        textHasOutline = hasOutline,
        textCurveAmount = curveAmount,
      )
    albumDao.upsertElement(element.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun addStickerToPage(albumId: String, pageId: String, stickerId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val nextZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
    val element =
      PageElement(
        id = UUID.randomUUID().toString(),
        pageId = pageId,
        type = ElementType.STICKER,
        xFraction = 0.5f,
        yFraction = 0.45f,
        widthFraction = 0.16f,
        heightFraction = 0.12f,
        zIndex = nextZ,
        stickerId = stickerId,
      )
    albumDao.upsertElement(element.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun addWashiTapeToPage(albumId: String, pageId: String, washiId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val nextZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
    val element =
      PageElement(
        id = UUID.randomUUID().toString(),
        pageId = pageId,
        type = ElementType.WASHI_TAPE,
        xFraction = 0.5f,
        yFraction = 0.25f,
        widthFraction = 0.28f,
        heightFraction = 0.055f,
        rotationDegrees = -6f,
        zIndex = nextZ,
        washiPattern = washiId,
      )
    albumDao.upsertElement(element.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun updateElement(albumId: String, element: PageElement) {
    albumDao.upsertElement(element.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun updatePhotoEditConfig(
    albumId: String,
    pageId: String,
    elementId: String,
    editConfig: PhotoEditConfig,
  ) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val element = page.elements.find { it.id == elementId } ?: return
    val quality = settingsDataStore.settingsFlow.first().photoQuality
    val editedFileName =
      if (editConfig.isEdited && element.originalImageName != null) {
        mediaStorageManager.renderEditedCopy(
          albumId = albumId,
          originalName = element.originalImageName,
          editConfig = editConfig,
          quality = quality,
        )
      } else {
        null
      }
    albumDao.upsertElement(
      element.copy(editConfig = editConfig, editedImageName = editedFileName).toEntity()
    )
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun deleteElement(albumId: String, elementId: String) {
    albumDao.deleteElementById(elementId)
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun duplicateElement(albumId: String, pageId: String, elementId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val target = page.elements.find { it.id == elementId } ?: return
    val maxZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
    val copy =
      target.copy(
        id = UUID.randomUUID().toString(),
        xFraction = (target.xFraction + 0.05f).coerceIn(0.1f, 0.9f),
        yFraction = (target.yFraction + 0.05f).coerceIn(0.1f, 0.9f),
        zIndex = maxZ,
        isLocked = false,
      )
    albumDao.upsertElement(copy.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun toggleElementLock(albumId: String, pageId: String, elementId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val target = page.elements.find { it.id == elementId } ?: return
    albumDao.upsertElement(target.copy(isLocked = !target.isLocked).toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun alignElementCenter(
    albumId: String,
    pageId: String,
    elementId: String,
    horizontal: Boolean,
    vertical: Boolean,
  ) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val target = page.elements.find { it.id == elementId } ?: return
    if (target.isLocked) return
    val aligned =
      target.copy(
        xFraction = if (horizontal) 0.5f else target.xFraction,
        yFraction = if (vertical) 0.5f else target.yFraction,
      )
    albumDao.upsertElement(aligned.toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun bringElementToFront(albumId: String, pageId: String, elementId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val maxZ = (page.elements.maxOfOrNull { it.zIndex } ?: 0) + 1
    val target = page.elements.find { it.id == elementId } ?: return
    albumDao.upsertElement(target.copy(zIndex = maxZ).toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun sendElementToBack(albumId: String, pageId: String, elementId: String) {
    val album = getAlbumOnce(albumId) ?: return
    val page = album.pages.find { it.id == pageId } ?: return
    val minZ = (page.elements.minOfOrNull { it.zIndex } ?: 0) - 1
    val target = page.elements.find { it.id == elementId } ?: return
    albumDao.upsertElement(target.copy(zIndex = minZ).toEntity())
    albumDao.markDirty(albumId, System.currentTimeMillis())
  }

  override suspend fun createMagicAutoAlbum(
    title: String,
    author: String,
    uris: List<Uri>,
    skipDuplicates: Boolean,
    skipBlurry: Boolean,
  ): MagicAutoAlbumReport {
    val limited = uris.take(20)
    val albumId = UUID.randomUUID().toString()
    val quality = settingsDataStore.settingsFlow.first().photoQuality

    data class InspectedUri(
      val uri: Uri,
      val dateMillis: Long,
      val hash: Long,
      val blur: Float,
    )

    val inspected =
      limited.mapIndexed { idx, uri ->
        val (date, hash, blur) = mediaStorageManager.inspectUriMetadataOnly(uri)
        InspectedUri(uri, date ?: (System.currentTimeMillis() + idx), hash, blur)
      }.sortedBy { it.dateMillis }

    val keptHashes = mutableListOf<Long>()
    val chosen = mutableListOf<InspectedUri>()
    var skippedDup = 0
    var skippedBlur = 0

    for (item in inspected) {
      if (skipBlurry && item.blur < 4.5f) {
        skippedBlur++
        continue
      }
      if (skipDuplicates && keptHashes.any { mediaStorageManager.hammingDistance(it, item.hash) <= 4 }) {
        skippedDup++
        continue
      }
      keptHashes.add(item.hash)
      chosen.add(item)
    }

    if (chosen.isEmpty() && inspected.isNotEmpty()) {
      chosen.add(inspected.first())
    }

    val importedPhotos =
      chosen.map { item ->
        mediaStorageManager.importPhotoWithMetadata(albumId, item.uri, quality)
      }

    // Partition imported photos into balanced editorial pages (1, 2, 3, or 4 per page)
    val pages = mutableListOf<BookPage>()
    var cursor = 0
    var pageIdx = 0
    val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale("es", "ES"))
    val firstDateStr =
      importedPhotos.firstOrNull()?.dateTakenMillis?.let { dateFmt.format(Date(it)) } ?: ""

    while (cursor < importedPhotos.size) {
      val remaining = importedPhotos.size - cursor
      val (template, takeCount) =
        when {
          pageIdx == 0 -> PageTemplate.PHOTO_CAPTION to 1
          remaining >= 4 -> PageTemplate.COLLAGE_4 to 4
          remaining == 3 -> PageTemplate.COLLAGE_3 to 3
          remaining == 2 -> PageTemplate.COLLAGE_2 to 2
          else -> PageTemplate.SINGLE_LARGE to 1
        }
      val slice = importedPhotos.subList(cursor, cursor + takeCount)
      val pageId = UUID.randomUUID().toString()
      val slots = PageTemplateDefaults.photoSlotsFor(template)
      var z = 1
      val elements =
        slice.mapIndexed { slotIdx, photo ->
          val slot = slots.getOrNull(slotIdx)
          PageElement(
            id = UUID.randomUUID().toString(),
            pageId = pageId,
            type = ElementType.PHOTO,
            xFraction = slot?.xFraction ?: 0.5f,
            yFraction = slot?.yFraction ?: 0.5f,
            widthFraction = slot?.widthFraction ?: 0.72f,
            heightFraction = slot?.heightFraction ?: 0.62f,
            zIndex = z++,
            originalImageName = photo.fileName,
            exifLat = photo.exifLat,
            exifLon = photo.exifLon,
            dateTakenMillis = photo.dateTakenMillis,
          )
        }.toMutableList()

      if (pageIdx == 0) {
        val subtitleText = if (firstDateStr.isNotBlank()) "$title · $firstDateStr" else title
        elements.add(
          PageElement(
            id = UUID.randomUUID().toString(),
            pageId = pageId,
            type = ElementType.TEXT,
            xFraction = 0.5f,
            yFraction = 0.80f,
            widthFraction = 0.80f,
            heightFraction = 0.14f,
            zIndex = z,
            textContent = subtitleText,
            fontStyle = TextFontStyle.PLAYFAIR,
            fontSizeSp = 17f,
            textColorHex = 0xFF2B211B,
            textAlign = ElementTextAlign.CENTER,
          )
        )
      }

      pages.add(
        BookPage(
          id = pageId,
          albumId = albumId,
          pageIndex = pageIdx++,
          template = template,
          background = if (pageIdx % 2 == 1) PageBackground.CREAM else PageBackground.WHITE_PAPER,
          backgroundColorHex =
            if (pageIdx % 2 == 1) PageBackground.CREAM.defaultColorHex
            else PageBackground.WHITE_PAPER.defaultColorHex,
          elements = elements,
        )
      )
      cursor += takeCount
    }

    val hasGps = importedPhotos.any { it.exifLat != null && it.exifLon != null }
    if (hasGps) {
      pages.add(
        BookPage(
          id = UUID.randomUUID().toString(),
          albumId = albumId,
          pageIndex = pageIdx,
          template = PageTemplate.BLANK,
          background = PageBackground.PARCHMENT,
          backgroundColorHex = PageBackground.PARCHMENT.defaultColorHex,
          isMapPage = true,
        )
      )
    }

    val coverStyles = listOf(CoverStyle.CUERO_BURDEOS, CoverStyle.TERCIOPELO_VERDE, CoverStyle.TELA_AZUL, CoverStyle.LINO_BEIGE)
    val chosenCover = coverStyles[kotlin.math.abs(title.hashCode()) % coverStyles.size]
    val album =
      Album(
        id = albumId,
        title = title.trim().ifBlank { "Álbum Mágico" },
        subtitle = firstDateStr,
        createdBy = author.trim(),
        tags = listOf("Mágico"),
        coverStyle = chosenCover,
        coverColorHex = chosenCover.defaultColorHex,
        embossStyle = EmbossStyle.DORADO,
        titleFont = TextFontStyle.PLAYFAIR,
        coverDecor =
          CoverDecorConfig(
            hasFrame = true,
            hasRibbon = true,
            hasMetalCorners = true,
            coverPhotoName = importedPhotos.firstOrNull()?.fileName,
          ),
        lastModifiedAt = System.currentTimeMillis(),
        needsBackup = true,
        pages = pages,
      )
    saveImportedAlbum(album)

    return MagicAutoAlbumReport(
      albumId = albumId,
      totalSelected = limited.size,
      importedCount = importedPhotos.size,
      skippedDuplicates = skippedDup,
      skippedBlurry = skippedBlur,
      mapPageCreated = hasGps,
    )
  }

  override suspend fun saveImportedAlbum(album: Album) {
    val albumEntity = album.toEntity()
    val pageEntities = album.pages.map { it.toEntity() }
    val elementEntities = album.pages.flatMap { page -> page.elements.map { it.toEntity() } }
    albumDao.saveCompleteAlbum(albumEntity, pageEntities, elementEntities)
  }

  override suspend fun getAlbumsNeedingBackup(): List<Album> =
    albumDao.getAlbumsNeedingBackup().map { it.toDomain() }

  override suspend fun markAlbumBackedUp(albumId: String, driveFileId: String, backedUpAt: Long) {
    albumDao.markBackedUp(albumId, driveFileId, backedUpAt)
  }
}
