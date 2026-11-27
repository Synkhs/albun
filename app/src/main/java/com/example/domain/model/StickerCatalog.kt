package com.example.domain.model

enum class StickerCategory(val labelEs: String) {
  NATURALEZA("Flores y Hojas"),
  VIAJES("Viajes y Sellos"),
  AMOR("Corazones"),
  CELEBRACION("Celebración"),
  FORMAS("Estrellas y Flechas"),
  MASCOTAS("Huellas y Amigos"),
}

data class StickerItem(
  val id: String,
  val glyph: String,
  val labelEs: String,
  val category: StickerCategory,
  val tintHex: Long? = null,
)

data class WashiTapeStyle(
  val id: String,
  val labelEs: String,
  val baseColorHex: Long,
  val accentColorHex: Long,
  val patternType: String, // STRIPES, DOTS, FLORAL, GOLD_FOIL, CHECKER, KRAFT
)

object StickerCatalog {

  val stickers: List<StickerItem> =
    listOf(
      // Flores y Hojas (20)
      StickerItem("fl_1", "🌸", "Flor cerezo", StickerCategory.NATURALEZA),
      StickerItem("fl_2", "🌹", "Rosa", StickerCategory.NATURALEZA),
      StickerItem("fl_3", "🌺", "Hibisco", StickerCategory.NATURALEZA),
      StickerItem("fl_4", "🌻", "Girasol", StickerCategory.NATURALEZA),
      StickerItem("fl_5", "🌼", "Margarita", StickerCategory.NATURALEZA),
      StickerItem("fl_6", "🌷", "Tulipán", StickerCategory.NATURALEZA),
      StickerItem("fl_7", "🪷", "Loto", StickerCategory.NATURALEZA),
      StickerItem("fl_8", "💐", "Ramo", StickerCategory.NATURALEZA),
      StickerItem("fl_9", "🌿", "Rama verde", StickerCategory.NATURALEZA),
      StickerItem("fl_10", "🍃", "Hojas al viento", StickerCategory.NATURALEZA),
      StickerItem("fl_11", "🍂", "Hoja otoño", StickerCategory.NATURALEZA),
      StickerItem("fl_12", "🍁", "Hoja arce", StickerCategory.NATURALEZA),
      StickerItem("fl_13", "🍀", "Trébol", StickerCategory.NATURALEZA),
      StickerItem("fl_14", "🌾", "Espiga", StickerCategory.NATURALEZA),
      StickerItem("fl_15", "🪴", "Maceta", StickerCategory.NATURALEZA),
      StickerItem("fl_16", "🌲", "Pino", StickerCategory.NATURALEZA),
      StickerItem("fl_17", "🌴", "Palmera", StickerCategory.NATURALEZA),
      StickerItem("fl_18", "🦋", "Mariposa", StickerCategory.NATURALEZA),
      StickerItem("fl_19", "🐝", "Abeja", StickerCategory.NATURALEZA),
      StickerItem("fl_20", "🐚", "Concha", StickerCategory.NATURALEZA),

      // Viajes y Sellos (20)
      StickerItem("tr_1", "✈️", "Avión", StickerCategory.VIAJES),
      StickerItem("tr_2", "🎫", "Billete", StickerCategory.VIAJES),
      StickerItem("tr_3", "🎟️", "Ticket", StickerCategory.VIAJES),
      StickerItem("tr_4", "🧭", "Brújula", StickerCategory.VIAJES),
      StickerItem("tr_5", "🗺️", "Mapa", StickerCategory.VIAJES),
      StickerItem("tr_6", "🧳", "Maleta", StickerCategory.VIAJES),
      StickerItem("tr_7", "🚂", "Tren", StickerCategory.VIAJES),
      StickerItem("tr_8", "⛵", "Velero", StickerCategory.VIAJES),
      StickerItem("tr_9", "🚗", "Coche", StickerCategory.VIAJES),
      StickerItem("tr_10", "🚲", "Bicicleta", StickerCategory.VIAJES),
      StickerItem("tr_11", "⛰️", "Montaña", StickerCategory.VIAJES),
      StickerItem("tr_12", "🏖️", "Playa", StickerCategory.VIAJES),
      StickerItem("tr_13", "📷", "Cámara", StickerCategory.VIAJES),
      StickerItem("tr_14", "📮", "Buzón", StickerCategory.VIAJES),
      StickerItem("tr_15", "✉️", "Carta", StickerCategory.VIAJES),
      StickerItem("tr_16", "🏷️", "Etiqueta", StickerCategory.VIAJES),
      StickerItem("tr_17", "📍", "Chincheta", StickerCategory.VIAJES),
      StickerItem("tr_18", "🗼", "Torre", StickerCategory.VIAJES),
      StickerItem("tr_19", "🌅", "Amanecer", StickerCategory.VIAJES),
      StickerItem("tr_20", "☕", "Café", StickerCategory.VIAJES),

      // Corazones (16)
      StickerItem("lv_1", "❤️", "Corazón rojo", StickerCategory.AMOR),
      StickerItem("lv_2", "🩷", "Corazón rosa", StickerCategory.AMOR),
      StickerItem("lv_3", "🤍", "Corazón blanco", StickerCategory.AMOR),
      StickerItem("lv_4", "🤎", "Corazón marrón", StickerCategory.AMOR),
      StickerItem("lv_5", "💛", "Corazón dorado", StickerCategory.AMOR),
      StickerItem("lv_6", "💕", "Dos corazones", StickerCategory.AMOR),
      StickerItem("lv_7", "💞", "Corazones giro", StickerCategory.AMOR),
      StickerItem("lv_8", "💓", "Latido", StickerCategory.AMOR),
      StickerItem("lv_9", "💘", "Flechado", StickerCategory.AMOR),
      StickerItem("lv_10", "💝", "Lazo", StickerCategory.AMOR),
      StickerItem("lv_11", "💌", "Carta amor", StickerCategory.AMOR),
      StickerItem("lv_12", "💍", "Anillo", StickerCategory.AMOR),
      StickerItem("lv_13", "🥂", "Brindis", StickerCategory.AMOR),
      StickerItem("lv_14", "🕊️", "Paloma", StickerCategory.AMOR),
      StickerItem("lv_15", "🫂", "Abrazo", StickerCategory.AMOR),
      StickerItem("lv_16", "∞", "Infinito", StickerCategory.AMOR, 0xFFC8A24B),

      // Celebración y Banderines (18)
      StickerItem("cb_1", "🎉", "Confeti", StickerCategory.CELEBRACION),
      StickerItem("cb_2", "🎊", "Bola fiesta", StickerCategory.CELEBRACION),
      StickerItem("cb_3", "🎈", "Globo", StickerCategory.CELEBRACION),
      StickerItem("cb_4", "🎂", "Tarta", StickerCategory.CELEBRACION),
      StickerItem("cb_5", "🧁", "Cupcake", StickerCategory.CELEBRACION),
      StickerItem("cb_6", "🕯️", "Vela", StickerCategory.CELEBRACION),
      StickerItem("cb_7", "🎁", "Regalo", StickerCategory.CELEBRACION),
      StickerItem("cb_8", "🎀", "Lazo", StickerCategory.CELEBRACION),
      StickerItem("cb_9", "🎏", "Banderín", StickerCategory.CELEBRACION),
      StickerItem("cb_10", "🏳️", "Banderín blanco", StickerCategory.CELEBRACION),
      StickerItem("cb_11", "🚩", "Bandera", StickerCategory.CELEBRACION),
      StickerItem("cb_12", "👑", "Corona", StickerCategory.CELEBRACION),
      StickerItem("cb_13", "🥇", "Medalla", StickerCategory.CELEBRACION),
      StickerItem("cb_14", "🏆", "Trofeo", StickerCategory.CELEBRACION),
      StickerItem("cb_15", "🎵", "Nota musical", StickerCategory.CELEBRACION),
      StickerItem("cb_16", "🎶", "Música", StickerCategory.CELEBRACION),
      StickerItem("cb_17", "🍼", "Biberón", StickerCategory.CELEBRACION),
      StickerItem("cb_18", "🧸", "Osito", StickerCategory.CELEBRACION),

      // Estrellas, Sellos y Flechas (18)
      StickerItem("sh_1", "⭐", "Estrella", StickerCategory.FORMAS),
      StickerItem("sh_2", "🌟", "Estrella brillo", StickerCategory.FORMAS),
      StickerItem("sh_3", "✨", "Destellos", StickerCategory.FORMAS),
      StickerItem("sh_4", "💫", "Estela", StickerCategory.FORMAS),
      StickerItem("sh_5", "☀️", "Sol", StickerCategory.FORMAS),
      StickerItem("sh_6", "🌙", "Luna", StickerCategory.FORMAS),
      StickerItem("sh_7", "☁️", "Nube", StickerCategory.FORMAS),
      StickerItem("sh_8", "🌈", "Arcoíris", StickerCategory.FORMAS),
      StickerItem("sh_9", "➡️", "Flecha der.", StickerCategory.FORMAS),
      StickerItem("sh_10", "⬅️", "Flecha izq.", StickerCategory.FORMAS),
      StickerItem("sh_11", "↗️", "Flecha diag.", StickerCategory.FORMAS),
      StickerItem("sh_12", "↪️", "Flecha curva", StickerCategory.FORMAS),
      StickerItem("sh_13", "✦", "Sello estrella", StickerCategory.FORMAS, 0xFFC8A24B),
      StickerItem("sh_14", "❖", "Ornamento", StickerCategory.FORMAS, 0xFF5A181F),
      StickerItem("sh_15", "❦", "Florón editorial", StickerCategory.FORMAS, 0xFF5A181F),
      StickerItem("sh_16", "✒️", "Pluma", StickerCategory.FORMAS),
      StickerItem("sh_17", "📌", "Chincheta roja", StickerCategory.FORMAS),
      StickerItem("sh_18", "📎", "Clip", StickerCategory.FORMAS),

      // Huellas y Mascotas (14)
      StickerItem("pt_1", "🐾", "Huellas", StickerCategory.MASCOTAS),
      StickerItem("pt_2", "🐶", "Perrito", StickerCategory.MASCOTAS),
      StickerItem("pt_3", "🐱", "Gatito", StickerCategory.MASCOTAS),
      StickerItem("pt_4", "🦴", "Hueso", StickerCategory.MASCOTAS),
      StickerItem("pt_5", "🐟", "Pez", StickerCategory.MASCOTAS),
      StickerItem("pt_6", "🐰", "Conejito", StickerCategory.MASCOTAS),
      StickerItem("pt_7", "🦊", "Zorro", StickerCategory.MASCOTAS),
      StickerItem("pt_8", "🐻", "Oso", StickerCategory.MASCOTAS),
      StickerItem("pt_9", "🦆", "Pato", StickerCategory.MASCOTAS),
      StickerItem("pt_10", "🐴", "Caballo", StickerCategory.MASCOTAS),
      StickerItem("pt_11", "🦜", "Loro", StickerCategory.MASCOTAS),
      StickerItem("pt_12", "🐢", "Tortuga", StickerCategory.MASCOTAS),
      StickerItem("pt_13", "🦔", "Erizo", StickerCategory.MASCOTAS),
      StickerItem("pt_14", "🧶", "Ovillo", StickerCategory.MASCOTAS),
    )

  val washiTapes: List<WashiTapeStyle> =
    listOf(
      WashiTapeStyle("washi_gold", "Dorado clásico", 0xFFD9BC72, 0xFF8F6B24, "GOLD_FOIL"),
      WashiTapeStyle("washi_burgundy", "Rayas burdeos", 0xFF7D2932, 0xFFF5E6D3, "STRIPES"),
      WashiTapeStyle("washi_kraft", "Kraft natural", 0xFFC8A57B, 0xFF6B4828, "KRAFT"),
      WashiTapeStyle("washi_sage", "Puntos salvia", 0xFF8CA18E, 0xFFFDFBF7, "DOTS"),
      WashiTapeStyle("washi_navy", "Cuadros marino", 0xFF334B66, 0xFFEAE2D6, "CHECKER"),
      WashiTapeStyle("washi_blush", "Floral pastel", 0xFFE8B4B8, 0xFF8C3B47, "FLORAL"),
      WashiTapeStyle("washi_cream", "Crema minimal", 0xFFF2E6D0, 0xFFB89763, "STRIPES"),
      WashiTapeStyle("washi_charcoal", "Tinta y oro", 0xFF2B2420, 0xFFD4B062, "DOTS"),
    )
}
