package com.example

import com.example.domain.model.Album
import com.example.domain.model.CoverDecorConfig
import com.example.domain.model.CoverStyle
import com.example.domain.model.EmbossStyle
import com.example.domain.model.PageEdgeStyle
import com.example.domain.model.PageTemplate
import com.example.domain.model.PageTemplateDefaults
import com.example.domain.model.PhotoEditConfig
import com.example.domain.model.PhotoFilter
import com.example.domain.model.PhotoFrame
import com.example.domain.model.StickerCatalog
import com.example.domain.model.TextFontStyle
import com.example.editor.PhotoFilterEngine
import com.example.share.AlbumPackageManifest
import com.example.util.SecurityLockHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumLibroCoreTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun `album package manifest serializes and deserializes faithfully including v2 fields`() {
    val album =
      Album(
        id = "alb-123",
        title = "Toscana 2026",
        subtitle = "Verano en familia",
        createdBy = "Elena",
        isFavorite = true,
        tags = listOf("Viajes", "Familia"),
        collaborators = listOf("amigo@example.com"),
        coverStyle = CoverStyle.CUERO_BURDEOS,
        coverColorHex = 0xFF5A181F,
        embossStyle = EmbossStyle.DORADO,
        titleFont = TextFontStyle.PLAYFAIR,
        coverDecor =
          CoverDecorConfig(
            hasFrame = true,
            hasMetalCorners = true,
            hasWaxSeal = true,
            pageEdgeStyle = PageEdgeStyle.DORADO,
          ),
      )
    val encoded = json.encodeToString(AlbumPackageManifest(album = album))
    val decoded = json.decodeFromString<AlbumPackageManifest>(encoded)
    assertEquals("alb-123", decoded.album.id)
    assertEquals("Toscana 2026", decoded.album.title)
    assertEquals("Elena", decoded.album.createdBy)
    assertEquals(CoverStyle.CUERO_BURDEOS, decoded.album.coverStyle)
    assertTrue(decoded.album.isFavorite)
    assertEquals(listOf("Viajes", "Familia"), decoded.album.tags)
    assertTrue(decoded.album.coverDecor.hasWaxSeal)
    assertEquals(PageEdgeStyle.DORADO, decoded.album.coverDecor.pageEdgeStyle)
  }

  @Test
  fun `v2 catalog counts and template slots match specification`() {
    assertEquals(12, CoverStyle.selectableMaterials.size)
    assertEquals(4, EmbossStyle.selectableEffects.size)
    assertEquals(34, PageTemplate.entries.size)
    assertEquals(106, StickerCatalog.stickers.size)
    assertEquals(8, StickerCatalog.washiTapes.size)
    assertEquals(34, PhotoFilter.entries.size)
    assertEquals(11, PhotoFrame.entries.size)
    assertEquals(15, TextFontStyle.entries.size)

    assertEquals(1, PageTemplateDefaults.photoSlotsFor(PageTemplate.SINGLE_LARGE).size)
    assertEquals(2, PageTemplateDefaults.photoSlotsFor(PageTemplate.COLLAGE_2).size)
    assertEquals(3, PageTemplateDefaults.photoSlotsFor(PageTemplate.COLLAGE_3).size)
    assertEquals(4, PageTemplateDefaults.photoSlotsFor(PageTemplate.COLLAGE_4).size)
    assertEquals(6, PageTemplateDefaults.photoSlotsFor(PageTemplate.COLLAGE_6).size)
    assertEquals(0, PageTemplateDefaults.photoSlotsFor(PageTemplate.BLANK).size)
  }

  @Test
  fun `non-destructive photo edit config and auto enhance behave properly`() {
    val defaultConfig = PhotoEditConfig()
    assertFalse(defaultConfig.isEdited)
    val editedConfig = defaultConfig.copy(filter = PhotoFilter.SEPIA, brightness = 0.25f)
    assertTrue(editedConfig.isEdited)

    val auto = PhotoFilterEngine.autoEnhance(defaultConfig)
    assertTrue(auto.isEdited)
    assertTrue(auto.contrast > 1f)
  }

  @Test
  fun `security PIN hashing and verification works reliably`() {
    val hash = SecurityLockHelper.hashPin("4829")
    assertNotEquals("4829", hash)
    assertTrue(SecurityLockHelper.verifyPin("4829", hash))
    assertFalse(SecurityLockHelper.verifyPin("1234", hash))
    assertFalse(SecurityLockHelper.verifyPin("4829", null))
  }
}
