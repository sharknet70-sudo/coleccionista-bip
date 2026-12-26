package cl.coleccionistabip.app.data

import androidx.compose.ui.graphics.Color
import java.util.Locale

fun categoryMeta(tipo: String): CategoryMeta =
    CATEGORIES.find { it.key == tipo } ?: CATEGORIES.first()

fun isValidCategory(v: String?): Boolean =
    v != null && CATEGORIES.any { it.key == v }

fun isValidCondition(v: String?): Boolean =
    v != null && CONDITIONS.containsKey(v)

fun parseHexColor(hex: String?, fallback: Color = Color(0xFFB8860B)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim()
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (_: Exception) {
        fallback
    }
}

data class FranjaBanner(val texto: String, val colorHex: String, val color: Color)

fun franjaDe(card: BipCard): FranjaBanner? {
    val texto = card.franjaTexto.trim()
    if (texto.isNotEmpty()) {
        val hex = card.franjaColor.ifBlank { "#b8860b" }
        return FranjaBanner(texto, hex, parseHexColor(hex))
    }
    if (card.noComercializada) {
        return FranjaBanner("SIN VENTA PÚBLICA", "#b8860b", Color(0xFFB8860B))
    }
    if (card.retirada) {
        return FranjaBanner("RETIRADA", "#dc2626", Color(0xFFDC2626))
    }
    return null
}

fun compareByOrderNumber(a: BipCard, b: BipCard): Int {
    val na = a.nroOrden
    val nb = b.nroOrden
    return when {
        na != null && nb != null -> na.compareTo(nb)
        na != null -> -1
        nb != null -> 1
        else -> 0
    }
}

data class DateParts(val y: Int, val m: Int?, val d: Int?)

fun parseDateParts(f: String?): DateParts? {
    if (f.isNullOrBlank()) return null
    val p = f.trim().split("-")
    val y = p.getOrNull(0)?.toIntOrNull() ?: return null
    val m = p.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 }
    val d = p.getOrNull(2)?.toIntOrNull()?.takeIf { it in 1..31 }
    return DateParts(y, m, d)
}

fun dateSortKey(f: String?): Triple<Int, Int, Int> {
    val p = parseDateParts(f) ?: return Triple(9999, 13, 99)
    return Triple(p.y, p.m ?: 13, p.d ?: 99)
}

fun compareDateKeys(a: Triple<Int, Int, Int>, b: Triple<Int, Int, Int>): Int {
    if (a.first != b.first) return a.first.compareTo(b.first)
    if (a.second != b.second) return a.second.compareTo(b.second)
    return a.third.compareTo(b.third)
}

fun formatDate(f: String?): String {
    val p = parseDateParts(f) ?: return "Sin fecha"
    return when {
        p.m != null && p.d != null ->
            String.format(Locale.US, "%02d/%02d/%04d", p.d, p.m, p.y)
        p.m != null -> "${MONTH_NAMES[p.m]} ${p.y}"
        else -> p.y.toString()
    }
}

fun buildDate(anio: String, mes: String, dia: String): String {
    val a = anio.trim()
    if (a.isEmpty()) return ""
    val sb = StringBuilder(a)
    if (mes.isNotEmpty()) {
        sb.append("-").append(mes.padStart(2, '0'))
        if (dia.isNotEmpty()) {
            sb.append("-").append(dia.padStart(2, '0'))
        }
    }
    return sb.toString()
}

fun yearOfDate(f: String?): String {
    val p = parseDateParts(f) ?: return "Sin fecha"
    return p.y.toString()
}

private val KNOWN_TYPOS = mapOf(
    "dia" to "día",
    "dias" to "días",
    "mas" to "más",
    "linea" to "línea",
    "simultanea" to "simultánea",
    "especifico" to "específico",
    "orígen" to "origen",
    "psicodelico" to "psicodélico",
    "aplicandose" to "aplicándose",
    "pudu" to "pudú",
    "bibliografíca" to "biográfica o bibliográfica"
)

fun checkDescription(text: String, currentId: String?, catalog: List<BipCard>): List<String> {
    val warnings = mutableListOf<String>()

    Regex("(\\S+)( {2,})(\\S+)").findAll(text).forEach { m ->
        warnings.add("Hay ${m.groupValues[2].length} espacios seguidos entre «${m.groupValues[1]}» y «${m.groupValues[3]}».")
    }

    val wordRegex = Regex("[\\p{L}\\p{N}]+")
    val matches = wordRegex.findAll(text).toList()
    for (i in 0 until matches.size - 1) {
        val a = matches[i]
        val b = matches[i + 1]
        val between = text.substring(a.range.last + 1, b.range.first)
        if (between.isNotEmpty() && between.all { it == ' ' || it == '\t' }) {
            if (!a.value.all { it.isDigit() } && a.value.equals(b.value, ignoreCase = true)) {
                warnings.add("La palabra «${a.value}» está repetida seguida.")
            }
        }
    }

    val seenTypos = mutableSetOf<String>()
    for (m in matches) {
        val w = m.value
        val key = w.lowercase(Locale("es", "CL"))
        if (key in seenTypos || !KNOWN_TYPOS.containsKey(key)) continue
        seenTypos.add(key)
        var sug = KNOWN_TYPOS.getValue(key)
        if (w.isNotEmpty() && w[0].isUpperCase()) {
            sug = sug.replaceFirstChar { it.uppercaseChar() }
        }
        warnings.add("«$w» parece mal escrita; ¿quisiste decir «$sug»?")
    }

    val tt = text.trim()
    if (tt.isNotEmpty()) {
        if (!Regex("^Tarjeta\\b", RegexOption.IGNORE_CASE).containsMatchIn(tt)) {
            warnings.add("No empieza con «Tarjeta» (regla 1 de la guía).")
        }
        if (tt.length > 450) {
            warnings.add("Tiene ${tt.length} caracteres; el máximo sugerido es unos 450.")
        }
        val relSeen = mutableSetOf<String>()
        Regex("\\beste año\\b|\\bpróxim[oa]s?\\b|\\besperad[oa]s?\\b", RegexOption.IGNORE_CASE)
            .findAll(tt).forEach { m ->
                val k = m.value.lowercase(Locale("es", "CL"))
                if (relSeen.add(k)) {
                    warnings.add("«${m.value}» depende de cuándo se lea; mejor indicar el año o quitarla.")
                }
            }
        if (Regex("\\bBip!").containsMatchIn(tt) || Regex("\\bbip\\b(?!!)", RegexOption.IGNORE_CASE).containsMatchIn(tt)) {
            warnings.add("Escribe «bip!» siempre en minúscula y con signo de exclamación.")
        }
        if (Regex("\\bComic Con\\b", RegexOption.IGNORE_CASE).containsMatchIn(tt)) {
            warnings.add("Escribe «Comic-Con» con guion.")
        }
        fun norm(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase(Locale("es", "CL"))
        val target = norm(tt)
        val equal = catalog.filter { it.id != currentId && norm(it.descripcion) == target }
        if (equal.isNotEmpty()) {
            val more = if (equal.size > 1) " (y ${equal.size - 1} más)" else ""
            warnings.add("Es igual a la descripción de «${equal.first().titulo}»$more.")
        }
    }

    return if (warnings.size > 6) warnings.take(6) + "…y ${warnings.size - 6} más." else warnings
}

fun calculateShift(newNumber: Int, editId: String?, catalog: List<BipCard>): ShiftPlan? {
    val others = catalog.filter { it.id != editId && it.nroOrden != null }
    val occupant = others.filter { it.nroOrden == newNumber }.sortedWith(::compareByOrderNumber).firstOrNull()
        ?: return null

    val own = editId?.let { id -> catalog.find { it.id == id } }
    val before = own?.nroOrden
    val used = others.mapNotNull { it.nroOrden }.toSet()

    if (before != null && newNumber > before) {
        var hole = before
        while (hole < newNumber && hole in used) hole++
        if (hole < newNumber) {
            val moves = others
                .filter { (it.nroOrden ?: 0) > hole && (it.nroOrden ?: 0) <= newNumber }
                .map { ShiftMovement(it, -1) }
            return ShiftPlan(occupant, "atras", hole + 1, newNumber, moves)
        }
    }

    var gap = newNumber
    while (gap in used) gap++
    val moves = others
        .filter { (it.nroOrden ?: 0) >= newNumber && (it.nroOrden ?: 0) < gap }
        .map { ShiftMovement(it, 1) }
    return ShiftPlan(occupant, "adelante", newNumber, gap - 1, moves)
}

fun autoNumberAllByDate(catalog: List<BipCard>): List<BipCard> {
    val sorted = catalog.sortedWith { a, b ->
        val cmp = compareDateKeys(dateSortKey(a.fecha), dateSortKey(b.fecha))
        if (cmp != 0) cmp
        else {
            val nro = compareByOrderNumber(a, b)
            if (nro != 0) nro else a.titulo.compareTo(b.titulo, ignoreCase = true)
        }
    }
    return sorted.mapIndexed { idx, c -> c.copy(nroOrden = idx + 1) }
}

fun autoNumberMissingByDate(catalog: List<BipCard>): List<BipCard> {
    val existing = catalog.filter { it.nroOrden != null }.sortedWith(::compareByOrderNumber)
    val missing = catalog.filter { it.nroOrden == null }.sortedWith { a, b ->
        val cmp = compareDateKeys(dateSortKey(a.fecha), dateSortKey(b.fecha))
        if (cmp != 0) cmp else a.titulo.compareTo(b.titulo, ignoreCase = true)
    }
    if (missing.isEmpty()) return catalog
    if (existing.isEmpty()) return autoNumberAllByDate(catalog)

    val combined = existing.toMutableList()
    for (card in missing) {
        val key = dateSortKey(card.fecha)
        val idx = combined.indexOfFirst { compareDateKeys(dateSortKey(it.fecha), key) > 0 }
        if (idx == -1) combined.add(card) else combined.add(idx, card)
    }
    return combined.mapIndexed { idx, c -> c.copy(nroOrden = idx + 1) }
}
