package com.example.domain.model

import java.util.UUID

data class TemplateSlot(
  val xFraction: Float,
  val yFraction: Float,
  val widthFraction: Float,
  val heightFraction: Float,
)

object PageTemplateDefaults {
  fun photoSlotsFor(template: PageTemplate): List<TemplateSlot> =
    when (template) {
      PageTemplate.SINGLE_LARGE,
      PageTemplate.CLASSIC_PORTRAIT,
      PageTemplate.WEDDING_HERO,
      PageTemplate.BABY_MILESTONE,
      PageTemplate.PET_STAR,
      PageTemplate.MAGAZINE_COVER ->
        listOf(TemplateSlot(0.5f, 0.48f, 0.82f, 0.72f))

      PageTemplate.MINIMAL_MATTE ->
        listOf(TemplateSlot(0.5f, 0.46f, 0.64f, 0.56f))

      PageTemplate.PHOTO_CAPTION,
      PageTemplate.BIRTHDAY_WISHES,
      PageTemplate.FAMILY_PORTRAIT_NOTE ->
        listOf(TemplateSlot(0.5f, 0.39f, 0.80f, 0.54f))

      PageTemplate.DOUBLE_PANORAMIC ->
        listOf(TemplateSlot(0.5f, 0.50f, 0.92f, 0.82f))

      PageTemplate.COLLAGE_2,
      PageTemplate.CLASSIC_DUO_FRAME,
      PageTemplate.TRAVEL_POSTCARD,
      PageTemplate.WEDDING_VOWS,
      PageTemplate.BABY_CRADLE_DUO,
      PageTemplate.BIRTHDAY_CAKE,
      PageTemplate.MINIMAL_GALLERY_2 ->
        listOf(
          TemplateSlot(0.5f, 0.28f, 0.78f, 0.37f),
          TemplateSlot(0.5f, 0.70f, 0.78f, 0.37f),
        )

      PageTemplate.COLLAGE_SIDE_BY_SIDE,
      PageTemplate.TRAVEL_MAP_NOTE,
      PageTemplate.MAGAZINE_EDITORIAL ->
        listOf(
          TemplateSlot(0.28f, 0.48f, 0.40f, 0.64f),
          TemplateSlot(0.72f, 0.48f, 0.40f, 0.64f),
        )

      PageTemplate.COLLAGE_3,
      PageTemplate.TRAVEL_JOURNAL,
      PageTemplate.WEDDING_TRYPTICH,
      PageTemplate.PET_PAWS_3,
      PageTemplate.FAMILY_GATHERING,
      PageTemplate.MAGAZINE_SPREAD ->
        listOf(
          TemplateSlot(0.5f, 0.27f, 0.80f, 0.38f),
          TemplateSlot(0.29f, 0.70f, 0.38f, 0.36f),
          TemplateSlot(0.71f, 0.70f, 0.38f, 0.36f),
        )

      PageTemplate.COLLAGE_4,
      PageTemplate.BABY_MONTHS_4,
      PageTemplate.BIRTHDAY_PARTY_4,
      PageTemplate.FAMILY_TREE_4 ->
        listOf(
          TemplateSlot(0.29f, 0.29f, 0.38f, 0.36f),
          TemplateSlot(0.71f, 0.29f, 0.38f, 0.36f),
          TemplateSlot(0.29f, 0.71f, 0.38f, 0.36f),
          TemplateSlot(0.71f, 0.71f, 0.38f, 0.36f),
        )

      PageTemplate.COLLAGE_5_MOSAIC ->
        listOf(
          TemplateSlot(0.5f, 0.22f, 0.82f, 0.30f),
          TemplateSlot(0.29f, 0.53f, 0.39f, 0.26f),
          TemplateSlot(0.71f, 0.53f, 0.39f, 0.26f),
          TemplateSlot(0.29f, 0.81f, 0.39f, 0.24f),
          TemplateSlot(0.71f, 0.81f, 0.39f, 0.24f),
        )

      PageTemplate.COLLAGE_6 ->
        listOf(
          TemplateSlot(0.29f, 0.21f, 0.38f, 0.24f),
          TemplateSlot(0.71f, 0.21f, 0.38f, 0.24f),
          TemplateSlot(0.29f, 0.50f, 0.38f, 0.24f),
          TemplateSlot(0.71f, 0.50f, 0.38f, 0.24f),
          TemplateSlot(0.29f, 0.79f, 0.38f, 0.24f),
          TemplateSlot(0.71f, 0.79f, 0.38f, 0.24f),
        )

      PageTemplate.BLANK -> emptyList()
    }

  fun createDefaultTextFor(template: PageTemplate, pageId: String): PageElement? =
    when (template) {
      PageTemplate.PHOTO_CAPTION,
      PageTemplate.BIRTHDAY_WISHES,
      PageTemplate.FAMILY_PORTRAIT_NOTE ->
        PageElement(
          id = UUID.randomUUID().toString(),
          pageId = pageId,
          type = ElementType.TEXT,
          xFraction = 0.5f,
          yFraction = 0.78f,
          widthFraction = 0.78f,
          heightFraction = 0.16f,
          zIndex = 2,
          textContent = "Escribe un recuerdo o fecha aquí",
          fontStyle = TextFontStyle.LORA,
          fontSizeSp = 15f,
          textColorHex = 0xFF3E3028,
          textAlign = ElementTextAlign.CENTER,
        )

      PageTemplate.MAGAZINE_COVER,
      PageTemplate.WEDDING_HERO ->
        PageElement(
          id = UUID.randomUUID().toString(),
          pageId = pageId,
          type = ElementType.TEXT,
          xFraction = 0.5f,
          yFraction = 0.10f,
          widthFraction = 0.82f,
          heightFraction = 0.11f,
          zIndex = 3,
          textContent = "CAPÍTULO DE RECUERDOS",
          fontStyle = TextFontStyle.CINZEL,
          fontSizeSp = 18f,
          textColorHex = 0xFF5A181F,
          textAlign = ElementTextAlign.CENTER,
        )

      else -> null
    }

  val coverPalette: List<Pair<String, Long>> =
    listOf(
      "Burdeos" to 0xFF5A181F,
      "Cuero Marrón" to 0xFF6A3B23,
      "Carbón" to 0xFF1F1C1B,
      "Azul Noche" to 0xFF1E3046,
      "Terciopelo" to 0xFF214033,
      "Lino Arena" to 0xFFD9CBB8,
      "Kraft" to 0xFFB8926A,
      "Mármol" to 0xFFEDEAE4,
      "Salvia" to 0xFF566B58,
      "Castaño" to 0xFF472B1B,
    )

  val solidPageColors: List<Long> =
    listOf(
      0xFFFAF5EB,
      0xFFE9E2D7,
      0xFFE2D3C1,
      0xFFD7E0D8,
      0xFFD5DCE4,
      0xFF191615,
      0xFFF4DFE0,
    )

  val albumTagPresets: List<String> =
    listOf("Viajes", "Familia", "Boda", "Bebé", "Cumpleaños", "Mascotas", "Eventos", "Arte")
}
