package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CoverStyle(val labelEs: String, val labelEn: String, val defaultColorHex: Long) {
  CUERO_MARRON("Cuero marrón", "Brown Leather", 0xFF6A3B23),
  CUERO_NEGRO("Cuero negro", "Black Leather", 0xFF1F1C1B),
  CUERO_BURDEOS("Cuero burdeos", "Burgundy Leather", 0xFF5A181F),
  LINO_BEIGE("Lino beige", "Beige Linen", 0xFFD9CBB8),
  TELA_AZUL("Tela azul marino", "Navy Cloth", 0xFF1E3046),
  TERCIOPELO_VERDE("Terciopelo verde", "Green Velvet", 0xFF214033),
  PAPEL_KRAFT("Papel kraft", "Kraft Paper", 0xFFB8926A),
  MADERA_CLARA("Madera clara", "Light Wood", 0xFFC59B6D),
  MADERA_OSCURA("Madera oscura", "Dark Wood", 0xFF472B1B),
  MARMOL_BLANCO("Mármol blanco", "White Marble", 0xFFEDEAE4),
  TAPA_BLANDA("Tapa blanda", "Softcover Minimal", 0xFFE3D8C8),
  TRANSPARENTE_FOTO("Transparente con foto", "Clear Photo Cover", 0xFF2B2420),
  // Legacy aliases preserved for backward compatibility
  CUERO("Cuero", "Leather", 0xFF6A3B23),
  TELA("Tela", "Cloth", 0xFF1E3046),
  MADERA("Madera", "Wood", 0xFF6F472B),
  LINO("Lino", "Linen", 0xFFD9CBB8),
  MINIMALISTA("Minimalista", "Minimalist", 0xFFE3D8C8);

  companion object {
    val selectableMaterials: List<CoverStyle> =
      listOf(
        CUERO_BURDEOS,
        CUERO_MARRON,
        CUERO_NEGRO,
        LINO_BEIGE,
        TELA_AZUL,
        TERCIOPELO_VERDE,
        PAPEL_KRAFT,
        MADERA_CLARA,
        MADERA_OSCURA,
        MARMOL_BLANCO,
        TAPA_BLANDA,
        TRANSPARENTE_FOTO,
      )
  }
}

@Serializable
enum class EmbossStyle(val labelEs: String, val labelEn: String) {
  DORADO("Dorado", "Gold Foil"),
  PLATEADO("Plateado", "Silver Foil"),
  RELIEVE("Relieve sin color", "Blind Deboss"),
  TINTA_HUNDIDA("Tinta hundida", "Pressed Ink"),
  CLASICO("Tinta clásica", "Classic Ink");

  companion object {
    val selectableEffects: List<EmbossStyle> =
      listOf(DORADO, PLATEADO, RELIEVE, TINTA_HUNDIDA)
  }
}

@Serializable
enum class PageEdgeStyle(val labelEs: String, val labelEn: String, val edgeColorHex: Long) {
  NATURAL("Natural", "Natural", 0xFFF1E8D6),
  DORADO("Cantos dorados", "Gilded Gold", 0xFFC9A14A),
  ROJO("Cantos rojos", "Crimson Edges", 0xFF8C1E26),
}

@Serializable
data class CoverDecorConfig(
  val hasFrame: Boolean = true,
  val hasMetalCorners: Boolean = false,
  val hasRibbon: Boolean = true,
  val hasStrapClasp: Boolean = false,
  val hasWaxSeal: Boolean = false,
  val coverPhotoName: String? = null,
  val spineColorHex: Long? = null,
  val bookmarkColorHex: Long = 0xFF9E2228,
  val pageEdgeStyle: PageEdgeStyle = PageEdgeStyle.NATURAL,
)

enum class TemplateCategory(val labelEs: String) {
  CLASICAS("Clásicas"),
  COLLAGE("Collage"),
  VIAJES("Viajes"),
  BODA("Boda"),
  BEBE("Bebé"),
  CUMPLEANOS("Cumpleaños"),
  MASCOTAS("Mascotas"),
  FAMILIA("Familia"),
  MINIMALISTAS("Minimalistas"),
  REVISTA("Revista"),
}

@Serializable
enum class PageTemplate(
  val labelEs: String,
  val labelEn: String,
  val slotCount: Int,
  val category: TemplateCategory = TemplateCategory.CLASICAS,
) {
  // Clásicas
  SINGLE_LARGE("1 foto grande", "1 Large Photo", 1, TemplateCategory.CLASICAS),
  PHOTO_CAPTION("Foto con pie", "Photo & Caption", 1, TemplateCategory.CLASICAS),
  CLASSIC_PORTRAIT("Retrato centrado", "Centered Portrait", 1, TemplateCategory.CLASICAS),
  CLASSIC_DUO_FRAME("Dúo clásico", "Classic Duo", 2, TemplateCategory.CLASICAS),

  // Collage
  COLLAGE_2("2 fotos apiladas", "2 Stacked", 2, TemplateCategory.COLLAGE),
  COLLAGE_3("3 fotos editorial", "3 Editorial", 3, TemplateCategory.COLLAGE),
  COLLAGE_4("4 fotos cuadrícula", "4 Grid", 4, TemplateCategory.COLLAGE),
  COLLAGE_6("6 fotos mosaico", "6 Mosaic", 6, TemplateCategory.COLLAGE),
  COLLAGE_SIDE_BY_SIDE("2 fotos lado a lado", "2 Side by Side", 2, TemplateCategory.COLLAGE),
  COLLAGE_5_MOSAIC("5 fotos asimétrico", "5 Asymmetric", 5, TemplateCategory.COLLAGE),

  // Viajes
  DOUBLE_PANORAMIC("Panorámica amplia", "Wide Panoramic", 1, TemplateCategory.VIAJES),
  TRAVEL_POSTCARD("Postal de viaje", "Travel Postcard", 2, TemplateCategory.VIAJES),
  TRAVEL_JOURNAL("Diario de ruta", "Route Journal", 3, TemplateCategory.VIAJES),
  TRAVEL_MAP_NOTE("Crónica + sello", "Chronicle + Stamp", 2, TemplateCategory.VIAJES),

  // Boda
  WEDDING_HERO("Portada nupcial", "Bridal Hero", 1, TemplateCategory.BODA),
  WEDDING_TRYPTICH("Tríptico ceremonial", "Ceremony Triptych", 3, TemplateCategory.BODA),
  WEDDING_VOWS("Votos y retrato", "Vows & Portrait", 2, TemplateCategory.BODA),

  // Bebé
  BABY_MILESTONE("Primer hito", "Milestone", 1, TemplateCategory.BEBE),
  BABY_MONTHS_4("4 momentos", "4 Moments", 4, TemplateCategory.BEBE),
  BABY_CRADLE_DUO("Dulce dúo", "Sweet Duo", 2, TemplateCategory.BEBE),

  // Cumpleaños
  BIRTHDAY_CAKE("Celebración", "Celebration", 2, TemplateCategory.CUMPLEANOS),
  BIRTHDAY_PARTY_4("Fiesta 4 fotos", "Party 4", 4, TemplateCategory.CUMPLEANOS),
  BIRTHDAY_WISHES("Deseos y foto", "Wishes & Photo", 1, TemplateCategory.CUMPLEANOS),

  // Mascotas
  PET_STAR("Protagonista", "Pet Star", 1, TemplateCategory.MASCOTAS),
  PET_PAWS_3("Travesuras x3", "Playful x3", 3, TemplateCategory.MASCOTAS),

  // Familia
  FAMILY_TREE_4("Álbum familiar", "Family Grid", 4, TemplateCategory.FAMILIA),
  FAMILY_GATHERING("Reunión familiar", "Gathering", 3, TemplateCategory.FAMILIA),
  FAMILY_PORTRAIT_NOTE("Retrato + historia", "Portrait + Story", 1, TemplateCategory.FAMILIA),

  // Minimalistas
  MINIMAL_MATTE("Passepartout limpio", "Clean Matte", 1, TemplateCategory.MINIMALISTAS),
  MINIMAL_GALLERY_2("Galería blanca", "White Gallery", 2, TemplateCategory.MINIMALISTAS),
  BLANK("Página en blanco", "Blank Page", 0, TemplateCategory.MINIMALISTAS),

  // Revista
  MAGAZINE_COVER("Portada revista", "Magazine Cover", 1, TemplateCategory.REVISTA),
  MAGAZINE_SPREAD("Reportaje 3 fotos", "Feature 3", 3, TemplateCategory.REVISTA),
  MAGAZINE_EDITORIAL("Editorial + columna", "Editorial Column", 2, TemplateCategory.REVISTA),
}

@Serializable
enum class PageBackground(val labelEs: String, val labelEn: String, val defaultColorHex: Long) {
  WHITE_PAPER("Blanco", "White", 0xFFFCFBF8),
  CREAM("Crema", "Cream", 0xFFF5ECD9),
  KRAFT("Kraft", "Kraft", 0xFFD2B48C),
  PARCHMENT("Pergamino", "Parchment", 0xFFEAD9BA),
  GRID("Cuadrícula", "Grid", 0xFFFAF7F0),
  LINED("Rayado", "Lined", 0xFFFAF6EC),
  BLACK_PAPER("Negro", "Black Paper", 0xFF191615),
  WATERCOLOR("Acuarela", "Watercolor", 0xFFF2ECE6),
  SOLID_COLOR("Color liso", "Solid Color", 0xFFE9E2D7),
}

@Serializable
enum class ElementType {
  PHOTO,
  TEXT,
  STICKER,
  WASHI_TAPE,
}

@Serializable
enum class TextFontStyle(val labelEs: String, val labelEn: String) {
  PLAYFAIR("Playfair", "Playfair"),
  CORMORANT("Cormorant", "Cormorant"),
  LORA("Lora", "Lora"),
  BASKERVILLE("Baskerville", "Baskerville"),
  CINZEL("Cinzel", "Cinzel"),
  MERRIWEATHER("Merriweather", "Merriweather"),
  SANS("Inter", "Inter"),
  JAKARTA("Jakarta Sans", "Jakarta Sans"),
  MONTSERRAT("Montserrat", "Montserrat"),
  CAVEAT("Caveat", "Caveat"),
  DANCING("Dancing Script", "Dancing Script"),
  PACIFICO("Pacifico", "Pacifico"),
  SHADOWS("Shadows", "Shadows"),
  AMATIC("Amatic", "Amatic"),
  MONO("Máquina", "Typewriter"),
}

@Serializable
enum class ElementTextAlign {
  START,
  CENTER,
  END,
}

@Serializable
enum class TextStylePreset(val labelEs: String, val font: TextFontStyle, val sizeSp: Float, val hasShadow: Boolean) {
  CUSTOM("Personalizado", TextFontStyle.LORA, 16f, false),
  TRAVEL_TITLE("Título de viaje", TextFontStyle.CINZEL, 24f, true),
  HANDWRITTEN_NOTE("Nota manuscrita", TextFontStyle.DANCING, 20f, false),
  PHOTO_CAPTION("Pie de foto", TextFontStyle.LORA, 14f, false),
  STAMP_LABEL("Etiqueta", TextFontStyle.MONO, 13f, false),
}

@Serializable
enum class PhotoCornerStyle(val labelEs: String) {
  NONE("Sin adorno"),
  PAPER_CORNERS("Esquinas papel"),
  WASHI_TOP("Cinta washi"),
  PUSHPIN("Chincheta"),
  PAPERCLIP("Clip metálico"),
}

@Serializable
enum class DrawingBrushTool(val labelEs: String) {
  BRUSH("Pincel"),
  MARKER("Rotulador"),
  PENCIL("Lápiz"),
  HIGHLIGHTER("Resaltador"),
}

@Serializable
data class DrawingPoint(val x: Float, val y: Float)

@Serializable
data class DrawingStroke(
  val id: String,
  val tool: DrawingBrushTool = DrawingBrushTool.BRUSH,
  val colorHex: Long = 0xFF5A181F,
  val strokeWidthFraction: Float = 0.008f,
  val points: List<DrawingPoint> = emptyList(),
)

@Serializable
enum class CropAspectPreset(val label: String, val ratio: Float?) {
  FREE("Libre", null),
  SQUARE_1_1("1:1", 1f),
  PORTRAIT_4_5("4:5", 4f / 5f),
  RATIO_4_3("4:3", 4f / 3f),
  RATIO_3_2("3:2", 3f / 2f),
  RATIO_16_9("16:9", 16f / 9f),
}

enum class FilterCollection(val labelEs: String) {
  CLASICO("Clásico"),
  VINTAGE("Vintage"),
  CINE("Cine"),
  RETRATO("Retrato"),
  PAISAJE("Paisaje"),
  BLANCO_NEGRO("Blanco y Negro"),
  PELICULA("Película"),
}

@Serializable
enum class PhotoFilter(
  val labelEs: String,
  val labelEn: String,
  val collection: FilterCollection = FilterCollection.CLASICO,
) {
  NONE("Original", "Original", FilterCollection.CLASICO),
  VIVID("Vivo", "Vivid", FilterCollection.CLASICO),
  WARM("Cálido", "Warm", FilterCollection.CLASICO),
  COOL("Frío", "Cool", FilterCollection.CLASICO),
  CRISP_DAY("Día claro", "Crisp Day", FilterCollection.CLASICO),

  SEPIA("Sepia", "Sepia", FilterCollection.VINTAGE),
  VINTAGE("Vintage", "Vintage", FilterCollection.VINTAGE),
  RETRO_70("Retro 70", "Retro 70", FilterCollection.VINTAGE),
  FADED_INK("Tinta suave", "Faded", FilterCollection.VINTAGE),
  POLAROID_90("Instantánea", "Instant", FilterCollection.VINTAGE),

  CINE_TEAL("Cine Ámbar", "Cine Teal", FilterCollection.CINE),
  NOCTURNE("Nocturno", "Nocturne", FilterCollection.CINE),
  GOLDEN_HOUR("Hora dorada", "Golden Hour", FilterCollection.CINE),
  DRAMATIC("Dramático", "Dramatic", FilterCollection.CINE),
  VELVET_NIGHT("Terciopelo", "Velvet", FilterCollection.CINE),

  PORTRAIT_SOFT("Retrato suave", "Soft Portrait", FilterCollection.RETRATO),
  PORCELAIN("Porcelana", "Porcelain", FilterCollection.RETRATO),
  SUN_KISSED("Luz cálida", "Sun Kissed", FilterCollection.RETRATO),
  STUDIO_GLOW("Estudio", "Studio Glow", FilterCollection.RETRATO),
  ROSEWOOD("Palo rosa", "Rosewood", FilterCollection.RETRATO),

  ALPINE("Alpino", "Alpine", FilterCollection.PAISAJE),
  MEADOW("Pradera", "Meadow", FilterCollection.PAISAJE),
  MEDITERRANEAN("Mediterráneo", "Mediterranean", FilterCollection.PAISAJE),
  AUTUMN_OAK("Otoño", "Autumn", FilterCollection.PAISAJE),
  HORIZON("Horizonte", "Horizon", FilterCollection.PAISAJE),

  BW("B/N Clásico", "Classic B&W", FilterCollection.BLANCO_NEGRO),
  NOIR("Noir", "Noir", FilterCollection.BLANCO_NEGRO),
  SILVER_PRINT("Plata", "Silver Print", FilterCollection.BLANCO_NEGRO),
  HIGH_KEY_BW("Clave alta", "High Key", FilterCollection.BLANCO_NEGRO),
  CHARCOAL_BW("Carbón", "Charcoal", FilterCollection.BLANCO_NEGRO),

  KODAK_WARM("Portra 400", "Portra 400", FilterCollection.PELICULA),
  FUJI_CHROMA("Velvia", "Velvia", FilterCollection.PELICULA),
  KODACHROME("Kodachrome", "Kodachrome", FilterCollection.PELICULA),
  CINE_STILL("Cinestill", "Cinestill", FilterCollection.PELICULA),
}

@Serializable
enum class PhotoFrame(val labelEs: String, val labelEn: String) {
  NONE("Sin marco", "None"),
  POLAROID("Polaroid", "Polaroid"),
  WOOD("Madera", "Wood"),
  GOLD("Dorado", "Gold"),
  ROUND("Redondo", "Round"),
  OVAL("Ovalado", "Oval"),
  HEART("Corazón", "Heart"),
  FILM_35MM("35 mm", "35mm Film"),
  SHADOW("Sombra", "Shadow"),
  THIN("Fino", "Thin"),
  THICK("Grueso", "Thick"),
}

@Serializable
data class PhotoEditConfig(
  val cropLeft: Float = 0f,
  val cropTop: Float = 0f,
  val cropRight: Float = 1f,
  val cropBottom: Float = 1f,
  val aspectPreset: CropAspectPreset = CropAspectPreset.FREE,
  val rotationQuarterTurns: Int = 0,
  val straightenDegrees: Float = 0f,
  val mirrorHorizontal: Boolean = false,
  val perspectiveX: Float = 0f,
  val perspectiveY: Float = 0f,
  val exposure: Float = 0f,
  val brightness: Float = 0f,
  val contrast: Float = 1f,
  val highlights: Float = 0f,
  val shadows: Float = 0f,
  val whites: Float = 0f,
  val blacks: Float = 0f,
  val saturation: Float = 1f,
  val vibrance: Float = 0f,
  val warmth: Float = 0f,
  val tint: Float = 0f,
  val sharpness: Float = 0f,
  val clarity: Float = 0f,
  val grain: Float = 0f,
  val vignette: Float = 0f,
  val noiseReduction: Float = 0f,
  val toneCurveMid: Float = 0.5f,
  val colorWheelHue: Float = 0f,
  val colorWheelStrength: Float = 0f,
  val backgroundBlur: Float = 0f,
  val localBrushBright: Float = 0f,
  val redEyeFix: Boolean = false,
  val filter: PhotoFilter = PhotoFilter.NONE,
  val filterIntensity: Float = 1f,
  val frame: PhotoFrame = PhotoFrame.NONE,
  val overlayCaption: String = "",
  val overlaySticker: String = "",
) {
  val isEdited: Boolean
    get() = this != PhotoEditConfig()
}

@Serializable
data class PageElement(
  val id: String,
  val pageId: String,
  val type: ElementType,
  val xFraction: Float,
  val yFraction: Float,
  val widthFraction: Float,
  val heightFraction: Float,
  val rotationDegrees: Float = 0f,
  val zIndex: Int = 0,
  val isLocked: Boolean = false,
  val originalImageName: String? = null,
  val editedImageName: String? = null,
  val editConfig: PhotoEditConfig = PhotoEditConfig(),
  val photoCornerStyle: PhotoCornerStyle = PhotoCornerStyle.NONE,
  val exifLat: Double? = null,
  val exifLon: Double? = null,
  val dateTakenMillis: Long? = null,
  val textContent: String = "",
  val fontStyle: TextFontStyle = TextFontStyle.LORA,
  val fontSizeSp: Float = 16f,
  val textColorHex: Long = 0xFF2B211B,
  val textAlign: ElementTextAlign = ElementTextAlign.CENTER,
  val textLineHeightMultiplier: Float = 1.28f,
  val textHasShadow: Boolean = false,
  val textHasOutline: Boolean = false,
  val textCurveAmount: Float = 0f,
  val stickerId: String? = null,
  val washiPattern: String? = null,
)

@Serializable
data class BookPage(
  val id: String,
  val albumId: String,
  val pageIndex: Int,
  val template: PageTemplate = PageTemplate.SINGLE_LARGE,
  val background: PageBackground = PageBackground.CREAM,
  val backgroundColorHex: Long = PageBackground.CREAM.defaultColorHex,
  val elements: List<PageElement> = emptyList(),
  val drawStrokes: List<DrawingStroke> = emptyList(),
  val isMapPage: Boolean = false,
)

@Serializable
data class Album(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val createdBy: String = "",
  val isReadOnly: Boolean = false,
  val isFavorite: Boolean = false,
  val tags: List<String> = emptyList(),
  val sortOrder: Int = 0,
  val isLocked: Boolean = false,
  val collaborators: List<String> = emptyList(),
  val coverStyle: CoverStyle = CoverStyle.CUERO_BURDEOS,
  val coverColorHex: Long = 0xFF5A181F,
  val embossStyle: EmbossStyle = EmbossStyle.DORADO,
  val titleFont: TextFontStyle = TextFontStyle.PLAYFAIR,
  val coverDecor: CoverDecorConfig = CoverDecorConfig(),
  val bookmarkedPageIndex: Int? = null,
  val driveFileId: String? = null,
  val lastModifiedAt: Long = System.currentTimeMillis(),
  val lastBackedUpAt: Long? = null,
  val needsBackup: Boolean = true,
  val pages: List<BookPage> = emptyList(),
)

enum class ThemeMode(val labelEs: String, val labelEn: String) {
  SYSTEM("Sistema", "System"),
  LIGHT("Claro", "Light"),
  DARK("Oscuro", "Dark"),
}

enum class PhotoQuality(val labelEs: String, val labelEn: String, val maxDimensionPx: Int, val jpegQuality: Int) {
  ORIGINAL("Original", "Original", 4096, 95),
  HIGH("Alta (2048 px)", "High (2048 px)", 2048, 88),
  STANDARD("Estándar (1280 px)", "Standard (1280 px)", 1280, 80),
}

enum class AppLanguage(val code: String, val label: String) {
  ES("es", "Español"),
  EN("en", "English"),
  FR("fr", "Français"),
}

enum class PrintPageSize(val labelEs: String, val widthPx: Int, val heightPx: Int) {
  A4("A4 (Vertical)", 794, 1123),
  SQUARE_20X20("Cuadrado 20×20 cm", 850, 850),
  PHOTO_15X21("Foto 15×21 cm", 720, 1008),
}

data class AppSettings(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val photoQuality: PhotoQuality = PhotoQuality.HIGH,
  val autoBackupWifiOnly: Boolean = false,
  val language: AppLanguage = AppLanguage.ES,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val hasCompletedOnboarding: Boolean = false,
  val pinHash: String? = null,
  val biometricEnabled: Boolean = false,
  val slideshowIntervalSec: Int = 5,
  val seenTips: Set<String> = emptySet(),
  val signedInEmail: String? = null,
  val signedInName: String? = null,
  val signedInPhotoUrl: String? = null,
  val hasDrivePermission: Boolean = false,
  val lastGlobalBackupAt: Long? = null,
)
