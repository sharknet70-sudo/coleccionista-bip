package cl.coleccionistabip.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class BipDatabase(context: Context) :
    SQLiteOpenHelper(context, "bip_album_native.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE tarjetas (
                id TEXT PRIMARY KEY,
                titulo TEXT NOT NULL,
                fecha TEXT NOT NULL DEFAULT '',
                nro_orden INTEGER,
                tipo TEXT NOT NULL DEFAULT 'Marca',
                descripcion TEXT NOT NULL DEFAULT '',
                franja_texto TEXT NOT NULL DEFAULT '',
                franja_color TEXT NOT NULL DEFAULT '',
                no_comercializada INTEGER NOT NULL DEFAULT 0,
                retirada INTEGER NOT NULL DEFAULT 0,
                tengo INTEGER NOT NULL DEFAULT 0,
                num_serie TEXT NOT NULL DEFAULT '',
                estado TEXT,
                repetidas INTEGER NOT NULL DEFAULT 0,
                img_file TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE fotos (
                id TEXT PRIMARY KEY,
                front_file TEXT,
                back_file TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial version
    }

    fun getAllCards(): List<BipCard> {
        val list = mutableListOf<BipCard>()
        readableDatabase.rawQuery("SELECT * FROM tarjetas", null).use { c ->
            while (c.moveToNext()) {
                val nroIdx = c.getColumnIndexOrThrow("nro_orden")
                val estIdx = c.getColumnIndexOrThrow("estado")
                val imgIdx = c.getColumnIndexOrThrow("img_file")
                list.add(
                    BipCard(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        titulo = c.getString(c.getColumnIndexOrThrow("titulo")),
                        fecha = c.getString(c.getColumnIndexOrThrow("fecha")),
                        nroOrden = if (c.isNull(nroIdx)) null else c.getInt(nroIdx),
                        tipo = c.getString(c.getColumnIndexOrThrow("tipo")),
                        descripcion = c.getString(c.getColumnIndexOrThrow("descripcion")),
                        franjaTexto = c.getString(c.getColumnIndexOrThrow("franja_texto")),
                        franjaColor = c.getString(c.getColumnIndexOrThrow("franja_color")),
                        noComercializada = c.getInt(c.getColumnIndexOrThrow("no_comercializada")) == 1,
                        retirada = c.getInt(c.getColumnIndexOrThrow("retirada")) == 1,
                        tengo = c.getInt(c.getColumnIndexOrThrow("tengo")) == 1,
                        numSerie = c.getString(c.getColumnIndexOrThrow("num_serie")),
                        estado = if (c.isNull(estIdx)) null else c.getString(estIdx),
                        repetidas = c.getInt(c.getColumnIndexOrThrow("repetidas")),
                        imgFile = if (c.isNull(imgIdx)) null else c.getString(imgIdx)
                    )
                )
            }
        }
        return list
    }

    private fun toValues(card: BipCard): ContentValues = ContentValues().apply {
        put("id", card.id)
        put("titulo", card.titulo)
        put("fecha", card.fecha)
        if (card.nroOrden != null) put("nro_orden", card.nroOrden) else putNull("nro_orden")
        put("tipo", card.tipo)
        put("descripcion", card.descripcion)
        put("franja_texto", card.franjaTexto)
        put("franja_color", card.franjaColor)
        put("no_comercializada", if (card.noComercializada) 1 else 0)
        put("retirada", if (card.retirada) 1 else 0)
        put("tengo", if (card.tengo) 1 else 0)
        put("num_serie", card.numSerie)
        if (!card.estado.isNullOrBlank()) put("estado", card.estado) else putNull("estado")
        put("repetidas", card.repetidas)
        if (!card.imgFile.isNullOrBlank()) put("img_file", card.imgFile) else putNull("img_file")
    }

    private fun toValues(photo: PhysicalPhotos): ContentValues = ContentValues().apply {
        put("id", photo.id)
        if (!photo.frontFile.isNullOrBlank()) put("front_file", photo.frontFile) else putNull("front_file")
        if (!photo.backFile.isNullOrBlank()) put("back_file", photo.backFile) else putNull("back_file")
    }

    fun putCard(card: BipCard) {
        writableDatabase.insertWithOnConflict("tarjetas", null, toValues(card), SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun putCards(cards: List<BipCard>) {
        if (cards.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (c in cards) {
                db.insertWithOnConflict("tarjetas", null, toValues(c), SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun putCardAndPhotos(card: BipCard, photos: PhysicalPhotos) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.insertWithOnConflict("tarjetas", null, toValues(card), SQLiteDatabase.CONFLICT_REPLACE)
            db.insertWithOnConflict("fotos", null, toValues(photos), SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteCardAndPhotos(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("tarjetas", "id = ?", arrayOf(id))
            db.delete("fotos", "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getPhotos(id: String): PhysicalPhotos? {
        readableDatabase.rawQuery("SELECT * FROM fotos WHERE id = ?", arrayOf(id)).use { c ->
            if (!c.moveToFirst()) return null
            val fIdx = c.getColumnIndexOrThrow("front_file")
            val bIdx = c.getColumnIndexOrThrow("back_file")
            return PhysicalPhotos(
                id = c.getString(c.getColumnIndexOrThrow("id")),
                frontFile = if (c.isNull(fIdx)) null else c.getString(fIdx),
                backFile = if (c.isNull(bIdx)) null else c.getString(bIdx)
            )
        }
    }

    fun getAllPhotos(): List<PhysicalPhotos> {
        val list = mutableListOf<PhysicalPhotos>()
        readableDatabase.rawQuery("SELECT * FROM fotos", null).use { c ->
            while (c.moveToNext()) {
                val fIdx = c.getColumnIndexOrThrow("front_file")
                val bIdx = c.getColumnIndexOrThrow("back_file")
                list.add(
                    PhysicalPhotos(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        frontFile = if (c.isNull(fIdx)) null else c.getString(fIdx),
                        backFile = if (c.isNull(bIdx)) null else c.getString(bIdx)
                    )
                )
            }
        }
        return list
    }

    fun countPhotos(): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM fotos WHERE front_file IS NOT NULL OR back_file IS NOT NULL",
            null
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun getAllReferencedFiles(): Set<String> {
        val set = mutableSetOf<String>()
        readableDatabase.rawQuery("SELECT img_file FROM tarjetas WHERE img_file IS NOT NULL", null).use { c ->
            while (c.moveToNext()) set.add(c.getString(0))
        }
        readableDatabase.rawQuery("SELECT front_file, back_file FROM fotos", null).use { c ->
            while (c.moveToNext()) {
                if (!c.isNull(0)) set.add(c.getString(0))
                if (!c.isNull(1)) set.add(c.getString(1))
            }
        }
        return set
    }

    fun replaceAllData(cards: List<BipCard>, photos: List<PhysicalPhotos>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("tarjetas", null, null)
            db.delete("fotos", null, null)
            for (c in cards) {
                db.insertWithOnConflict("tarjetas", null, toValues(c), SQLiteDatabase.CONFLICT_REPLACE)
            }
            for (p in photos) {
                db.insertWithOnConflict("fotos", null, toValues(p), SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun mergeData(cards: List<BipCard>, photos: List<PhysicalPhotos>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (c in cards) {
                db.insertWithOnConflict("tarjetas", null, toValues(c), SQLiteDatabase.CONFLICT_REPLACE)
            }
            for (p in photos) {
                db.insertWithOnConflict("fotos", null, toValues(p), SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
