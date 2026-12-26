package cl.coleccionistabip.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ImageStore(private val context: Context) {
    private val imgDir: File = File(context.filesDir, "img").apply { mkdirs() }

    private val memoryCache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 6L).toInt().coerceAtLeast(12 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun getCachedBitmap(name: String?, maxDim: Int = 480): Bitmap? {
        if (name.isNullOrBlank()) return null
        return memoryCache.get("${name}_$maxDim")
    }

    fun fileFor(name: String?): File? {
        if (name.isNullOrBlank()) return null
        val f = File(imgDir, name)
        return if (f.exists()) f else null
    }

    fun saveDataUrlOrBase64(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val commaIdx = raw.indexOf(',')
            val b64 = if (raw.startsWith("data:") && commaIdx != -1) {
                raw.substring(commaIdx + 1)
            } else {
                raw
            }
            val bytes = Base64.decode(b64.trim(), Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            val ext = when {
                raw.startsWith("data:image/png") -> "png"
                raw.startsWith("data:image/webp") -> "webp"
                else -> "jpg"
            }
            val filename = "${UUID.randomUUID()}.$ext"
            val out = File(imgDir, filename)
            FileOutputStream(out).use { it.write(bytes) }
            filename
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmap(bitmap: Bitmap, quality: Int = 88, maxWidth: Int = 1280): String {
        val scaled = if (bitmap.width > maxWidth) {
            val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
            Bitmap.createScaledBitmap(bitmap, maxWidth, (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
        } else {
            bitmap
        }
        val filename = "${UUID.randomUUID()}.jpg"
        val out = File(imgDir, filename)
        FileOutputStream(out).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }
        if (scaled !== bitmap) scaled.recycle()
        return filename
    }

    fun loadBitmap(name: String?, maxDim: Int = 1024): Bitmap? {
        if (name.isNullOrBlank()) return null
        val cacheKey = "${name}_$maxDim"
        memoryCache.get(cacheKey)?.let { return it }

        val f = fileFor(name) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                if (maxDim <= 640) {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
            }
            val bmp = BitmapFactory.decodeFile(f.absolutePath, opts) ?: return null
            memoryCache.put(cacheKey, bmp)
            bmp
        } catch (_: OutOfMemoryError) {
            memoryCache.evictAll()
            null
        } catch (_: Exception) {
            null
        }
    }

    fun decodeUriWithExif(uri: Uri, maxDim: Int = 1600): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val orientation = try {
                context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return raw
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        } catch (_: Exception) {
            null
        }
    }

    fun toDataUrl(name: String?): String? {
        val f = fileFor(name) ?: return null
        return try {
            val bytes = f.readBytes()
            val mime = when (f.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:$mime;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFile(name: String?) {
        if (name.isNullOrBlank()) return
        try {
            File(imgDir, name).delete()
        } catch (_: Exception) {
        }
    }

    fun clearUnreferenced(usedFiles: Set<String>) {
        imgDir.listFiles()?.forEach { file ->
            if (file.name !in usedFiles) {
                try {
                    file.delete()
                } catch (_: Exception) {
                }
            }
        }
        memoryCache.evictAll()
    }

    fun createCameraTempFile(): File {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 88): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }
}
