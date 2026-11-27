package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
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
import com.example.domain.model.PhotoCornerStyle
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.TextFontStyle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val entityJson = Json {
  ignoreUnknownKeys = true
  encodeDefaults = true
}

@Entity(tableName = "albums")
data class AlbumEntity(
  @PrimaryKey val id: String,
  val title: String,
  val subtitle: String,
  val createdBy: String,
  val isReadOnly: Boolean,
  val coverStyle: String,
  val coverColorHex: Long,
  val embossStyle: String,
  val titleFont: String,
  val bookmarkedPageIndex: Int?,
  val driveFileId: String?,
  val lastModifiedAt: Long,
  val lastBackedUpAt: Long?,
  val needsBackup: Boolean,
  val isFavorite: Boolean = false,
  val tagsJson: String = "[]",
  val sortOrder: Int = 0,
  val isLocked: Boolean = false,
  val collaboratorsJson: String = "[]",
  val coverDecorJson: String = "{}",
)

@Entity(
  tableName = "book_pages",
  foreignKeys =
    [
      ForeignKey(
        entity = AlbumEntity::class,
        parentColumns = ["id"],
        childColumns = ["albumId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("albumId")],
)
data class BookPageEntity(
  @PrimaryKey val id: String,
  val albumId: String,
  val pageIndex: Int,
  val template: String,
  val background: String,
  val backgroundColorHex: Long,
  val drawStrokesJson: String = "[]",
  val isMapPage: Boolean = false,
)

@Entity(
  tableName = "page_elements",
  foreignKeys =
    [
      ForeignKey(
        entity = BookPageEntity::class,
        parentColumns = ["id"],
        childColumns = ["pageId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("pageId")],
)
data class PageElementEntity(
  @PrimaryKey val id: String,
  val pageId: String,
  val type: String,
  val xFraction: Float,
  val yFraction: Float,
  val widthFraction: Float,
  val heightFraction: Float,
  val rotationDegrees: Float,
  val zIndex: Int,
  val originalImageName: String?,
  val editedImageName: String?,
  val editConfigJson: String,
  val textContent: String,
  val fontStyle: String,
  val fontSizeSp: Float,
  val textColorHex: Long,
  val textAlign: String,
  val isLocked: Boolean = false,
  val photoCornerStyle: String = PhotoCornerStyle.NONE.name,
  val exifLat: Double? = null,
  val exifLon: Double? = null,
  val dateTakenMillis: Long? = null,
  val textLineHeightMultiplier: Float = 1.28f,
  val textHasShadow: Boolean = false,
  val textHasOutline: Boolean = false,
  val textCurveAmount: Float = 0f,
  val stickerId: String? = null,
  val washiPattern: String? = null,
)

data class PageWithElements(
  @Embedded val page: BookPageEntity,
  @Relation(parentColumn = "id", entityColumn = "pageId")
  val elements: List<PageElementEntity>,
)

data class AlbumWithPages(
  @Embedded val album: AlbumEntity,
  @Relation(entity = BookPageEntity::class, parentColumn = "id", entityColumn = "albumId")
  val pages: List<PageWithElements>,
)

fun AlbumEntity.toDomain(pages: List<BookPage>): Album =
  Album(
    id = id,
    title = title,
    subtitle = subtitle,
    createdBy = createdBy,
    isReadOnly = isReadOnly,
    isFavorite = isFavorite,
    tags = runCatching { entityJson.decodeFromString<List<String>>(tagsJson) }.getOrDefault(emptyList()),
    sortOrder = sortOrder,
    isLocked = isLocked,
    collaborators =
      runCatching { entityJson.decodeFromString<List<String>>(collaboratorsJson) }
        .getOrDefault(emptyList()),
    coverStyle = runCatching { CoverStyle.valueOf(coverStyle) }.getOrDefault(CoverStyle.CUERO_MARRON),
    coverColorHex = coverColorHex,
    embossStyle = runCatching { EmbossStyle.valueOf(embossStyle) }.getOrDefault(EmbossStyle.DORADO),
    titleFont = runCatching { TextFontStyle.valueOf(titleFont) }.getOrDefault(TextFontStyle.PLAYFAIR),
    coverDecor =
      runCatching { entityJson.decodeFromString<CoverDecorConfig>(coverDecorJson) }
        .getOrDefault(CoverDecorConfig()),
    bookmarkedPageIndex = bookmarkedPageIndex,
    driveFileId = driveFileId,
    lastModifiedAt = lastModifiedAt,
    lastBackedUpAt = lastBackedUpAt,
    needsBackup = needsBackup,
    pages = pages,
  )

fun AlbumWithPages.toDomain(): Album =
  album.toDomain(
    pages =
      pages
        .sortedBy { it.page.pageIndex }
        .map { pageWithElements ->
          BookPage(
            id = pageWithElements.page.id,
            albumId = pageWithElements.page.albumId,
            pageIndex = pageWithElements.page.pageIndex,
            template =
              runCatching { PageTemplate.valueOf(pageWithElements.page.template) }
                .getOrDefault(PageTemplate.SINGLE_LARGE),
            background =
              runCatching { PageBackground.valueOf(pageWithElements.page.background) }
                .getOrDefault(PageBackground.CREAM),
            backgroundColorHex = pageWithElements.page.backgroundColorHex,
            elements =
              pageWithElements.elements
                .sortedBy { it.zIndex }
                .map { it.toDomain() },
            drawStrokes =
              runCatching {
                  entityJson.decodeFromString<List<DrawingStroke>>(pageWithElements.page.drawStrokesJson)
                }
                .getOrDefault(emptyList()),
            isMapPage = pageWithElements.page.isMapPage,
          )
        }
  )

fun PageElementEntity.toDomain(): PageElement =
  PageElement(
    id = id,
    pageId = pageId,
    type = runCatching { ElementType.valueOf(type) }.getOrDefault(ElementType.PHOTO),
    xFraction = xFraction,
    yFraction = yFraction,
    widthFraction = widthFraction,
    heightFraction = heightFraction,
    rotationDegrees = rotationDegrees,
    zIndex = zIndex,
    isLocked = isLocked,
    originalImageName = originalImageName,
    editedImageName = editedImageName,
    editConfig =
      runCatching { entityJson.decodeFromString<PhotoEditConfig>(editConfigJson) }
        .getOrDefault(PhotoEditConfig()),
    photoCornerStyle =
      runCatching { PhotoCornerStyle.valueOf(photoCornerStyle) }.getOrDefault(PhotoCornerStyle.NONE),
    exifLat = exifLat,
    exifLon = exifLon,
    dateTakenMillis = dateTakenMillis,
    textContent = textContent,
    fontStyle = runCatching { TextFontStyle.valueOf(fontStyle) }.getOrDefault(TextFontStyle.LORA),
    fontSizeSp = fontSizeSp,
    textColorHex = textColorHex,
    textAlign =
      runCatching { ElementTextAlign.valueOf(textAlign) }.getOrDefault(ElementTextAlign.CENTER),
    textLineHeightMultiplier = textLineHeightMultiplier,
    textHasShadow = textHasShadow,
    textHasOutline = textHasOutline,
    textCurveAmount = textCurveAmount,
    stickerId = stickerId,
    washiPattern = washiPattern,
  )

fun Album.toEntity(): AlbumEntity =
  AlbumEntity(
    id = id,
    title = title,
    subtitle = subtitle,
    createdBy = createdBy,
    isReadOnly = isReadOnly,
    coverStyle = coverStyle.name,
    coverColorHex = coverColorHex,
    embossStyle = embossStyle.name,
    titleFont = titleFont.name,
    bookmarkedPageIndex = bookmarkedPageIndex,
    driveFileId = driveFileId,
    lastModifiedAt = lastModifiedAt,
    lastBackedUpAt = lastBackedUpAt,
    needsBackup = needsBackup,
    isFavorite = isFavorite,
    tagsJson = entityJson.encodeToString(tags),
    sortOrder = sortOrder,
    isLocked = isLocked,
    collaboratorsJson = entityJson.encodeToString(collaborators),
    coverDecorJson = entityJson.encodeToString(coverDecor),
  )

fun BookPage.toEntity(): BookPageEntity =
  BookPageEntity(
    id = id,
    albumId = albumId,
    pageIndex = pageIndex,
    template = template.name,
    background = background.name,
    backgroundColorHex = backgroundColorHex,
    drawStrokesJson = entityJson.encodeToString(drawStrokes),
    isMapPage = isMapPage,
  )

fun PageElement.toEntity(): PageElementEntity =
  PageElementEntity(
    id = id,
    pageId = pageId,
    type = type.name,
    xFraction = xFraction,
    yFraction = yFraction,
    widthFraction = widthFraction,
    heightFraction = heightFraction,
    rotationDegrees = rotationDegrees,
    zIndex = zIndex,
    originalImageName = originalImageName,
    editedImageName = editedImageName,
    editConfigJson = entityJson.encodeToString(editConfig),
    textContent = textContent,
    fontStyle = fontStyle.name,
    fontSizeSp = fontSizeSp,
    textColorHex = textColorHex,
    textAlign = textAlign.name,
    isLocked = isLocked,
    photoCornerStyle = photoCornerStyle.name,
    exifLat = exifLat,
    exifLon = exifLon,
    dateTakenMillis = dateTakenMillis,
    textLineHeightMultiplier = textLineHeightMultiplier,
    textHasShadow = textHasShadow,
    textHasOutline = textHasOutline,
    textCurveAmount = textCurveAmount,
    stickerId = stickerId,
    washiPattern = washiPattern,
  )
