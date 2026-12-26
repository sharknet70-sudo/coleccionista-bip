package cl.coleccionistabip.app.data

import androidx.compose.ui.graphics.Color

enum class AlbumTab(val icon: String, val label: String) {
    CATALOGO("\uD83D\uDCCB", "Catálogo"),
    COLECCION("\u2B50", "Mi Colección"),
    CONSEGUIR("\uD83C\uDFAF", "Por Conseguir"),
    REPETIDAS("\uD83D\uDD01", "Repetidas")
}

enum class SortOrder(val key: String, val label: String) {
    FECHA_ASC("fecha_asc", "Fecha (antiguo)"),
    FECHA_DESC("fecha_desc", "Fecha (reciente)"),
    NOMBRE_ASC("nombre_asc", "Nombre A-Z"),
    NOMBRE_DESC("nombre_desc", "Nombre Z-A"),
    ANIOS_CARPETAS("anios_carpetas", "Año"),
    NRO_ORDEN("nro_orden", "N° de orden");

    companion object {
        fun fromKey(key: String?): SortOrder = entries.find { it.key == key } ?: FECHA_ASC
    }
}

enum class FontPreset(val key: String, val label: String, val scale: Float) {
    SMALL("small", "Pequeña", 0.90f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Grande", 1.14f);

    companion object {
        fun fromKey(key: String?): FontPreset = entries.find { it.key == key } ?: NORMAL
    }
}

data class CategoryMeta(
    val key: String,
    val label: String,
    val plural: String,
    val colorHex: String,
    val color: Color
)

val CATEGORIES: List<CategoryMeta> = listOf(
    CategoryMeta("Marca", "Marca", "Marcas", "#6366f1", Color(0xFF6366F1)),
    CategoryMeta("Pelicula", "Película/Serie", "Películas/Series", "#db2777", Color(0xFFDB2777)),
    CategoryMeta("Personaje", "Personaje", "Personajes", "#a855f7", Color(0xFFA855F7)),
    CategoryMeta("Evento", "Evento", "Eventos", "#0052cc", Color(0xFF0052CC)),
    CategoryMeta("Conmemoracion", "Conmemoración", "Conmemoraciones", "#0891b2", Color(0xFF0891B2)),
    CategoryMeta("CampanaSocial", "Campaña Social", "Campañas Sociales", "#16a34a", Color(0xFF16A34A)),
    CategoryMeta("Organizacion", "Organización", "Organizaciones", "#ea580c", Color(0xFFEA580C))
)

data class ConditionMeta(
    val key: String,
    val nombre: String,
    val nivel: Int,
    val color: Color,
    val desc: String
)

val CONDITIONS: Map<String, ConditionMeta> = linkedMapOf(
    "excelente" to ConditionMeta(
        key = "excelente",
        nombre = "Excelente",
        nivel = 3,
        color = Color(0xFF16A34A),
        desc = "Como nueva: brillo intacto, sin desgaste, rayas ni marcas, y con los bordes perfectos."
    ),
    "bueno" to ConditionMeta(
        key = "bueno",
        nombre = "Bueno",
        nivel = 2,
        color = Color(0xFFEAB308),
        desc = "Tiene desgaste por uso, pero está bien cuidada. Puede tener rayas leves, alguna picadura pequeña o el film de los bordes un poco gastado."
    ),
    "danado" to ConditionMeta(
        key = "danado",
        nombre = "Dañada",
        nivel = 1,
        color = Color(0xFFDC2626),
        desc = "Tiene daños a simple vista: film despegado o roto, rayas profundas, picaduras notorias o bordes muy gastados."
    )
)

data class FranjaColorOption(val nombre: String, val hex: String, val color: Color)

val FRANJA_COLORES: List<FranjaColorOption> = listOf(
    FranjaColorOption("Dorado", "#b8860b", Color(0xFFB8860B)),
    FranjaColorOption("Rojo", "#dc2626", Color(0xFFDC2626)),
    FranjaColorOption("Azul", "#0052cc", Color(0xFF0052CC)),
    FranjaColorOption("Verde", "#16a34a", Color(0xFF16A34A)),
    FranjaColorOption("Morado", "#7c3aed", Color(0xFF7C3AED)),
    FranjaColorOption("Naranjo", "#ea580c", Color(0xFFEA580C)),
    FranjaColorOption("Gris", "#64748b", Color(0xFF64748B))
)

val MONTH_NAMES: List<String> = listOf(
    "", "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

data class BipCard(
    val id: String,
    val titulo: String,
    val fecha: String = "",
    val nroOrden: Int? = null,
    val tipo: String = "Marca",
    val descripcion: String = "",
    val franjaTexto: String = "",
    val franjaColor: String = "",
    val noComercializada: Boolean = false,
    val retirada: Boolean = false,
    val tengo: Boolean = false,
    val numSerie: String = "",
    val estado: String? = null,
    val repetidas: Int = 0,
    val imgFile: String? = null
)

data class PhysicalPhotos(
    val id: String,
    val frontFile: String? = null,
    val backFile: String? = null
)

data class ParsedBackup(
    val cards: List<BipCard>,
    val photos: List<PhysicalPhotos>,
    val discardedPhotos: Int
)

data class ShiftMovement(val card: BipCard, val delta: Int)

data class ShiftPlan(
    val occupant: BipCard,
    val direction: String,
    val from: Int,
    val to: Int,
    val movements: List<ShiftMovement>
)
