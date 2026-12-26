package cl.coleccionistabip.app.data

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class BackupManager(
    private val context: Context,
    private val db: BipDatabase,
    private val imageStore: ImageStore
) {
    fun exportToUri(uri: Uri, cards: List<BipCard>, catalogOnly: Boolean) {
        val os = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el archivo destino.")
        os.use { stream ->
            val writer = JsonWriter(BufferedWriter(OutputStreamWriter(stream, Charsets.UTF_8)))
            writer.setIndent("  ")
            writer.beginObject()
            writer.name("version").value(2)
            if (catalogOnly) {
                writer.name("tipo").value("catalogo")
            }

            writer.name("catalogo")
            writer.beginArray()
            for (card in cards) {
                writer.beginObject()
                writer.name("id").value(card.id)
                writer.name("titulo").value(card.titulo)
                writer.name("fecha").value(card.fecha)
                if (card.nroOrden != null) writer.name("nroOrden").value(card.nroOrden)
                writer.name("tipo").value(card.tipo)
                writer.name("descripcion").value(card.descripcion)
                writer.name("franjaTexto").value(card.franjaTexto)
                writer.name("franjaColor").value(card.franjaColor)
                writer.name("noComercializada").value(card.noComercializada)
                writer.name("retirada").value(card.retirada)
                writer.name("tengo").value(if (catalogOnly) false else card.tengo)
                writer.name("numSerie").value(if (catalogOnly) "" else card.numSerie)
                if (!catalogOnly && !card.estado.isNullOrBlank()) {
                    writer.name("estado").value(card.estado)
                }
                writer.name("repetidas").value(if (catalogOnly) 0 else card.repetidas)
                val imgDataUrl = imageStore.toDataUrl(card.imgFile)
                if (imgDataUrl != null) {
                    writer.name("imgBase64").value(imgDataUrl)
                } else {
                    writer.name("imgBase64").nullValue()
                }
                writer.endObject()
            }
            writer.endArray()

            writer.name("fotos")
            writer.beginArray()
            if (!catalogOnly) {
                val allPhotos = db.getAllPhotos()
                for (p in allPhotos) {
                    val front = imageStore.toDataUrl(p.frontFile)
                    val back = imageStore.toDataUrl(p.backFile)
                    if (front == null && back == null) continue
                    writer.beginObject()
                    writer.name("id").value(p.id)
                    if (front != null) writer.name("front").value(front) else writer.name("front").nullValue()
                    if (back != null) writer.name("back").value(back) else writer.name("back").nullValue()
                    writer.endObject()
                }
            }
            writer.endArray()
            writer.endObject()
            writer.flush()
        }
    }

    fun importFromUri(uri: Uri): ParsedBackup {
        val ins = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
        val rawCards = mutableListOf<BipCard>()
        val rawPhotoRecords = mutableListOf<Triple<String, String?, String?>>()
        var foundCatalog = false

        ins.use { stream ->
            val reader = JsonReader(BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 32 * 1024))
            reader.isLenient = true
            when (reader.peek()) {
                JsonToken.BEGIN_ARRAY -> {
                    foundCatalog = true
                    readCardArray(reader, rawCards)
                }
                JsonToken.BEGIN_OBJECT -> {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        when (reader.nextName()) {
                            "catalogo" -> {
                                if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                    foundCatalog = true
                                    readCardArray(reader, rawCards)
                                } else {
                                    reader.skipValue()
                                }
                            }
                            "fotos" -> {
                                if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                    readPhotoArray(reader, rawPhotoRecords)
                                } else {
                                    reader.skipValue()
                                }
                            }
                            else -> reader.skipValue()
                        }
                    }
                    reader.endObject()
                }
                else -> throw IllegalArgumentException(
                    "Este archivo no parece un respaldo de Coleccionista bip! (no trae una lista de tarjetas)."
                )
            }
        }

        if (!foundCatalog || rawCards.isEmpty()) {
            throw IllegalArgumentException("El respaldo no contiene ninguna tarjeta.")
        }

        val validIds = rawCards.map { it.id }.toSet()
        val seenPhotoIds = mutableSetOf<String>()
        val cleanPhotos = mutableListOf<PhysicalPhotos>()
        var discarded = 0

        for ((fid, frontRaw, backRaw) in rawPhotoRecords) {
            if (fid.isBlank() || fid !in validIds || !seenPhotoIds.add(fid)) {
                discarded++
                continue
            }
            val frontFile = imageStore.saveDataUrlOrBase64(frontRaw)
            val backFile = imageStore.saveDataUrlOrBase64(backRaw)
            cleanPhotos.add(PhysicalPhotos(fid, frontFile, backFile))
        }

        return ParsedBackup(rawCards, cleanPhotos, discarded)
    }

    private fun readCardArray(reader: JsonReader, out: MutableList<BipCard>) {
        val seenIds = mutableSetOf<String>()
        reader.beginArray()
        var idx = 0
        while (reader.hasNext()) {
            idx++
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                throw IllegalArgumentException("La tarjeta $idx del respaldo no es válida.")
            }
            var id = ""
            var titulo = ""
            var fecha = ""
            var nroOrden: Int? = null
            var tipo = "Marca"
            var descripcion = ""
            var franjaTexto = ""
            var franjaColor = ""
            var noComercializada = false
            var retirada = false
            var tengo = false
            var numSerie = ""
            var estado: String? = null
            var repetidas = 0
            var imgRaw: String? = null

            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName()
                val token = reader.peek()
                if (token == JsonToken.NULL) {
                    reader.nextNull()
                    continue
                }
                when (key) {
                    "id" -> id = when (token) {
                        JsonToken.STRING -> reader.nextString().trim()
                        JsonToken.NUMBER -> {
                            val d = reader.nextDouble()
                            if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
                        }
                        else -> { reader.skipValue(); "" }
                    }
                    "titulo" -> titulo = if (token == JsonToken.STRING) reader.nextString().trim() else { reader.skipValue(); "" }
                    "fecha" -> fecha = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                    "nroOrden" -> nroOrden = if (token == JsonToken.NUMBER) {
                        val v = reader.nextDouble()
                        if (v >= 1 && v % 1.0 == 0.0) v.toInt() else null
                    } else { reader.skipValue(); null }
                    "tipo" -> tipo = if (token == JsonToken.STRING) {
                        val s = reader.nextString()
                        if (isValidCategory(s)) s else "Marca"
                    } else { reader.skipValue(); "Marca" }
                    "descripcion" -> descripcion = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                    "franjaTexto" -> franjaTexto = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                    "franjaColor" -> franjaColor = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                    "noComercializada" -> noComercializada = readBool(reader, token)
                    "retirada" -> retirada = readBool(reader, token)
                    "tengo" -> tengo = readBool(reader, token)
                    "numSerie" -> numSerie = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                    "estado" -> estado = if (token == JsonToken.STRING) {
                        val s = reader.nextString()
                        if (isValidCondition(s)) s else null
                    } else { reader.skipValue(); null }
                    "repetidas" -> repetidas = if (token == JsonToken.NUMBER) {
                        reader.nextDouble().toInt().coerceAtLeast(0)
                    } else { reader.skipValue(); 0 }
                    "imgBase64" -> imgRaw = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); null }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()

            if (id.isEmpty()) throw IllegalArgumentException("La tarjeta $idx no tiene identificador.")
            if (!seenIds.add(id)) throw IllegalArgumentException("El archivo tiene tarjetas repetidas (tarjeta $idx).")
            if (titulo.isEmpty()) throw IllegalArgumentException("La tarjeta $idx no tiene nombre.")

            val savedFile = imageStore.saveDataUrlOrBase64(imgRaw)
            out.add(
                BipCard(
                    id = id,
                    titulo = titulo,
                    fecha = fecha,
                    nroOrden = nroOrden,
                    tipo = tipo,
                    descripcion = descripcion,
                    franjaTexto = franjaTexto,
                    franjaColor = franjaColor,
                    noComercializada = noComercializada,
                    retirada = retirada,
                    tengo = tengo,
                    numSerie = numSerie,
                    estado = estado,
                    repetidas = repetidas,
                    imgFile = savedFile
                )
            )
        }
        reader.endArray()
    }

    private fun readPhotoArray(reader: JsonReader, out: MutableList<Triple<String, String?, String?>>) {
        reader.beginArray()
        while (reader.hasNext()) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                reader.skipValue()
                continue
            }
            var fid = ""
            var front: String? = null
            var back: String? = null
            reader.beginObject()
            while (reader.hasNext()) {
                val key = reader.nextName()
                val token = reader.peek()
                if (token == JsonToken.NULL) {
                    reader.nextNull()
                    continue
                }
                when (key) {
                    "id" -> fid = when (token) {
                        JsonToken.STRING -> reader.nextString().trim()
                        JsonToken.NUMBER -> {
                            val d = reader.nextDouble()
                            if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
                        }
                        else -> { reader.skipValue(); "" }
                    }
                    "front" -> front = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); null }
                    "back" -> back = if (token == JsonToken.STRING) reader.nextString() else { reader.skipValue(); null }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            out.add(Triple(fid, front, back))
        }
        reader.endArray()
    }

    private fun readBool(reader: JsonReader, token: JsonToken): Boolean = when (token) {
        JsonToken.BOOLEAN -> reader.nextBoolean()
        JsonToken.NUMBER -> reader.nextDouble() != 0.0
        else -> {
            reader.skipValue()
            false
        }
    }
}
