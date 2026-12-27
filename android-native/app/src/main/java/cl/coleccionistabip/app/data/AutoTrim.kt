package cl.coleccionistabip.app.data

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class TrimBgPreset(val label: String, val swatchHex: Long) {
    WHITE("Blanco", 0xFFFFFFFF),
    YELLOW("Amarillo", 0xFFFACC15),
    CELESTE("Celeste", 0xFF38BDF8),
    RED("Rojo", 0xFFEF4444),
    GREEN("Verde", 0xFF22C55E),
    BLACK("Negro", 0xFF171717)
}

data class SampledRgb(val r: Int, val g: Int, val b: Int) {
    fun toComposeColorInt(): Int = Color.rgb(r, g, b)
    fun toHexString(): String = "#%02X%02X%02X".format(r, g, b)
}

data class TrimResult(
    val trimmedBitmap: Bitmap,
    val colorLabel: String,
    val top: Int,
    val bottom: Int,
    val left: Int,
    val right: Int
)

private fun colorDist(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Double {
    val dr = (r1 - r2).toDouble()
    val dg = (g1 - g2).toDouble()
    val db = (b1 - b2).toDouble()
    return sqrt(dr * dr + dg * dg + db * db)
}

private fun matchesPreset(pixel: Int, preset: TrimBgPreset, tolerance: Int): Boolean {
    val a = Color.alpha(pixel)
    if (a < 10) return true

    val r = Color.red(pixel)
    val g = Color.green(pixel)
    val b = Color.blue(pixel)

    val rf = r / 255.0
    val gf = g / 255.0
    val bf = b / 255.0
    val mx = max(rf, max(gf, bf))
    val mn = min(rf, min(gf, bf))
    val l = (mx + mn) / 2.0

    val s: Double
    val h: Double
    if (mx == mn) {
        s = 0.0
        h = 0.0
    } else {
        val d = mx - mn
        s = if (l > 0.5) d / (2.0 - mx - mn) else d / (mx + mn)
        val rawH = when (mx) {
            rf -> (gf - bf) / d + (if (gf < bf) 6.0 else 0.0)
            gf -> (bf - rf) / d + 2.0
            else -> (rf - gf) / d + 4.0
        }
        h = rawH * 60.0
    }

    val flex = (tolerance - 65).toDouble() / 550.0

    return when (preset) {
        TrimBgPreset.WHITE -> {
            val rgbMin = (220.0 - (tolerance - 65) * 0.45).roundToInt().coerceIn(175, 245)
            (r >= rgbMin && g >= rgbMin && b >= rgbMin) ||
                (l >= 0.90 - flex && s <= 0.16 + max(0.0, flex))
        }
        TrimBgPreset.BLACK -> {
            val rgbMax = (48.0 + (tolerance - 65) * 0.45).roundToInt().coerceIn(18, 95)
            (r <= rgbMax && g <= rgbMax && b <= rgbMax) || l <= 0.15 + flex
        }
        TrimBgPreset.YELLOW -> {
            h in (36.0 - flex * 25.0)..(70.0 + flex * 25.0) &&
                s >= max(0.20, 0.36 - flex) &&
                l in max(0.22, 0.34 - flex)..min(0.95, 0.89 + flex)
        }
        TrimBgPreset.CELESTE -> {
            s >= max(0.14, 0.22 - flex) && (
                (h in (170.0 - flex * 20.0)..(212.0 + flex * 20.0) &&
                    l in max(0.26, 0.36 - flex)..min(0.95, 0.92 + flex)) ||
                    (h > 212.0 && h <= 224.0 + flex * 20.0 &&
                        l in max(0.48, 0.62 - flex)..min(0.96, 0.92 + flex))
                )
        }
        TrimBgPreset.RED -> {
            (h >= 338.0 - flex * 20.0 || h <= 20.0 + flex * 20.0) &&
                s >= max(0.20, 0.36 - flex) &&
                l in max(0.14, 0.22 - flex)..min(0.84, 0.72 + flex)
        }
        TrimBgPreset.GREEN -> {
            h in (75.0 - flex * 25.0)..(165.0 + flex * 25.0) &&
                s >= max(0.16, 0.26 - flex) &&
                l in max(0.14, 0.20 - flex)..min(0.88, 0.80 + flex)
        }
    }
}

/**
 * Samples a 3x3 average RGB color at normalized coordinates (0..1, 0..1).
 */
fun sampleBitmapRgb(source: Bitmap, normX: Float, normY: Float): SampledRgb {
    val w = source.width
    val h = source.height
    val cx = (normX * (w - 1)).roundToInt().coerceIn(0, w - 1)
    val cy = (normY * (h - 1)).roundToInt().coerceIn(0, h - 1)

    var sr = 0
    var sg = 0
    var sb = 0
    var count = 0
    for (dy in -1..1) {
        for (dx in -1..1) {
            val x = (cx + dx).coerceIn(0, w - 1)
            val y = (cy + dy).coerceIn(0, h - 1)
            val p = source.getPixel(x, y)
            if (Color.alpha(p) >= 10) {
                sr += Color.red(p)
                sg += Color.green(p)
                sb += Color.blue(p)
                count++
            }
        }
    }
    return if (count == 0) SampledRgb(255, 255, 255)
    else SampledRgb((sr / count), (sg / count), (sb / count))
}

/**
 * Trims surrounding borders matching either a chosen preset family or an exact sampled RGB color.
 * Returns null if no meaningful margin matching that color is found on the edges.
 */
fun trimBitmapByColor(
    source: Bitmap,
    preset: TrimBgPreset? = null,
    customRgb: SampledRgb? = null,
    tolerance: Int = 65
): TrimResult? {
    if (preset == null && customRgb == null) return null
    val w = source.width
    val h = source.height
    if (w < 30 || h < 30) return null

    return try {
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val stepX = max(1, w / 300)
        val stepY = max(1, h / 300)
        val tolD = tolerance.toDouble()
        val threshold = if (customRgb != null) 0.62 else 0.65

        fun isBg(x: Int, y: Int): Boolean {
            val p = pixels[y * w + x]
            if (Color.alpha(p) < 10) return true
            if (customRgb != null) {
                return colorDist(
                    Color.red(p),
                    Color.green(p),
                    Color.blue(p),
                    customRgb.r,
                    customRgb.g,
                    customRgb.b
                ) <= tolD
            }
            return preset != null && matchesPreset(p, preset, tolerance)
        }

        fun rowIsBg(y: Int): Boolean {
            var bg = 0
            var n = 0
            var x = 0
            while (x < w) {
                n++
                if (isBg(x, y)) bg++
                x += stepX
            }
            return n > 0 && bg.toDouble() / n.toDouble() > threshold
        }

        fun colIsBg(x: Int): Boolean {
            var bg = 0
            var n = 0
            var y = 0
            while (y < h) {
                n++
                if (isBg(x, y)) bg++
                y += stepY
            }
            return n > 0 && bg.toDouble() / n.toDouble() > threshold
        }

        var top = 0
        var bottom = h - 1
        var left = 0
        var right = w - 1

        val maxY = (h * 0.38).toInt()
        val maxX = (w * 0.38).toInt()

        while (top < maxY && rowIsBg(top)) top++
        while (bottom > h - 1 - maxY && rowIsBg(bottom)) bottom--
        while (left < maxX && colIsBg(left)) left++
        while (right > w - 1 - maxX && colIsBg(right)) right--

        val trimTop = top
        val trimBottom = h - 1 - bottom
        val trimLeft = left
        val trimRight = w - 1 - right
        val cropW = right - left + 1
        val cropH = bottom - top + 1
        val maxTrim = max(max(trimTop, trimBottom), max(trimLeft, trimRight))

        if (maxTrim < 2 || cropW <= 20 || cropH <= 20) return null

        val cropped = Bitmap.createBitmap(source, left, top, cropW, cropH)
        val label = customRgb?.toHexString() ?: preset?.label?.lowercase() ?: "elegido"

        TrimResult(
            trimmedBitmap = cropped,
            colorLabel = label,
            top = trimTop,
            bottom = trimBottom,
            left = trimLeft,
            right = trimRight
        )
    } catch (_: Exception) {
        null
    }
}
