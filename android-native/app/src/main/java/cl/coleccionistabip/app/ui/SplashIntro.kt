package cl.coleccionistabip.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// 7 x 19 = 133 exact bundled card thumbnails filling the entire screen edge-to-edge
private const val TOTAL_INTRO_CARDS = 133
private const val CARD_ASPECT = 1.586f
private const val MASTER_CLOCK_MS = 2780

private val SILK_EASING = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val DISSOLVE_EASING = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)

private data class IntroSlot(
    val sx: Float,
    val sy: Float,
    val srot: Float,
    val ex: Float,
    val ey: Float,
    val erot: Float,
    val delayMs: Float,
    val durationMs: Float,
    val z: Float
)

private fun pseudoRandom(seed: Int): Float {
    val x = sin(seed * 127.1 + 311.7) * 43758.5453123
    return (x - floor(x)).toFloat()
}

private fun buildIntroSlots(landscape: Boolean): List<IntroSlot> {
    val cols = if (landscape) 19 else 7
    val rows = if (landscape) 7 else 19

    return List(TOTAL_INTRO_CARDS) { i ->
        val row = i / cols
        val col = i % cols
        val r1 = pseudoRandom(i + 1)
        val r2 = pseudoRandom(i + 137)
        val r3 = pseudoRandom(i + 271)
        val r4 = pseudoRandom(i + 409)
        val r5 = pseudoRandom(i + 547)

        val brick = if (row % 2 == 0) -0.022f else 0.022f
        val bx = if (cols > 1) -0.02f + (col.toFloat() / (cols - 1)) * 1.04f else 0.5f
        val by = if (rows > 1) -0.02f + (row.toFloat() / (rows - 1)) * 1.04f else 0.5f

        val ex = bx + brick + (r1 - 0.5f) * 0.032f
        val ey = by + (r2 - 0.5f) * 0.022f
        val erot = (r3 - 0.5f) * 16f

        // Gentle radial swirl start position for fluid drifting entrance
        val dx = ex - 0.5f
        val dy = ey - 0.5f
        val angle = atan2(dy.toDouble(), dx.toDouble()) + (r4 - 0.5f) * 0.7
        val dist = hypot(dx, dy)
        val drift = 0.48f + r5 * 0.34f
        val sx = ex + cos(angle).toFloat() * drift
        val sy = ey + sin(angle).toFloat() * drift
        val srot = erot + (r4 - 0.5f) * 42f

        // Flowing organic ripple instead of rigid row-by-row marching
        val normDist = min(1f, dist / 0.72f)
        val delayMs = normDist * 780f + r5 * 780f
        val durationMs = 860f + r4 * 340f

        IntroSlot(sx, sy, srot, ex, ey, erot, delayMs, durationMs, r1)
    }
}

@Composable
fun SplashIntroOverlay(
    ready: Boolean,
    onFinish: () -> Unit
) {
    val palette = LocalBipPalette.current
    val context = LocalContext.current
    val density = LocalDensity.current

    // Load all 133 bundled JPEG thumbnails directly from APK assets (100% offline & fixed forever)
    var bitmaps by remember {
        mutableStateOf<List<Bitmap?>>(List(TOTAL_INTRO_CARDS) { null })
    }

    LaunchedEffect(Unit) {
        val working = arrayOfNulls<Bitmap?>(TOTAL_INTRO_CARDS)
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        withContext(Dispatchers.IO) {
            for (idx in 0 until TOTAL_INTRO_CARDS) {
                val assetName = String.format(Locale.US, "intro/card_%03d.jpg", idx)
                try {
                    context.assets.open(assetName).use { stream ->
                        working[idx] = BitmapFactory.decodeStream(stream, null, opts)
                    }
                } catch (_: Exception) {
                    // Leave null if an asset is missing
                }
                if ((idx + 1) % 14 == 0 || idx == TOTAL_INTRO_CARDS - 1) {
                    val snapshot = working.toList()
                    withContext(Dispatchers.Main) {
                        bitmaps = snapshot
                    }
                }
            }
        }
    }

    val masterClock = remember { Animatable(0f) }
    val mosaicDim = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleScale = remember { Animatable(0.8f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        masterClock.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = MASTER_CLOCK_MS, easing = LinearEasing)
        )
        delay(450L)
        launch {
            mosaicDim.animateTo(1f, animationSpec = tween(900, easing = DISSOLVE_EASING))
        }
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
        }
        launch {
            titleScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessVeryLow
                )
            )
        }
        delay(2000L)
        launch {
            exitScale.animateTo(1.035f, animationSpec = tween(2200, easing = DISSOLVE_EASING))
        }
        exitAlpha.animateTo(0f, animationSpec = tween(2200, easing = DISSOLVE_EASING))
        onFinish()
    }

    val vignetteCenter = if (palette.isDark) Color(0xE60A1628) else Color(0xD9003087)
    val vignetteMid = if (palette.isDark) Color(0x730A1628) else Color(0x610052CC)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(palette.headerBg)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinish
            ),
        contentAlignment = Alignment.Center
    ) {
        val landscape = maxWidth > maxHeight
        val cols = if (landscape) 19 else 7
        val rows = if (landscape) 7 else 19
        val slots = remember(landscape) { buildIntroSlots(landscape) }
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        // Compute card width dynamically from BOTH axes so cards ALWAYS overlap
        // generously with ZERO blue gaps between rows or columns on any screen
        val colStepPx = widthPx / (cols - 1).coerceAtLeast(1)
        val rowStepPx = heightPx / (rows - 1).coerceAtLeast(1)
        val cardWidthPx = max(colStepPx * 1.36f, rowStepPx * 1.44f * CARD_ASPECT)
        val cardWidthDp = with(density) { cardWidthPx.toDp() }

        val elapsedMs = masterClock.value * MASTER_CLOCK_MS
        val dimVal = mosaicDim.value

        // Seamless gap-free 133-card overlapping collage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1.01f - 0.06f * dimVal
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.66f * dimVal
                },
            contentAlignment = Alignment.Center
        ) {
            slots.forEachIndexed { idx, slot ->
                val raw = ((elapsedMs - slot.delayMs) / slot.durationMs).coerceIn(0f, 1f)
                val eased = SILK_EASING.transform(raw)
                val cx = (slot.sx + (slot.ex - slot.sx) * eased - 0.5f) * widthPx
                val cy = (slot.sy + (slot.ey - slot.sy) * eased - 0.5f) * heightPx
                val rot = slot.srot + (slot.erot - slot.srot) * eased
                val sc = 0.72f + 0.28f * eased
                val op = (raw * 1.65f).coerceIn(0f, 1f)
                val bmp = bitmaps.getOrNull(idx)

                Box(
                    modifier = Modifier
                        .zIndex(slot.z)
                        .width(cardWidthDp)
                        .aspectRatio(CARD_ASPECT)
                        .graphicsLayer {
                            translationX = cx
                            translationY = cy
                            rotationZ = rot
                            scaleX = sc
                            scaleY = sc
                            alpha = op
                        }
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0A1628))
                        .border(0.5.dp, Color(0x26FFFFFF), RoundedCornerShape(6.dp))
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Soft radial vignette so the title stands out clearly over the full-bleed wall
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dimVal }
                .background(
                    Brush.radialGradient(
                        0.0f to vignetteCenter,
                        0.46f to vignetteMid,
                        0.82f to Color.Transparent
                    )
                )
        )

        // Title emerging smoothly from the collage
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                alpha = titleAlpha.value
                scaleX = titleScale.value
                scaleY = titleScale.value
            }
        ) {
            Text(
                text = "Coleccionista",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFACC15))
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "bip!",
                    color = Color(0xFF0A1628),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
        }

        Text(
            text = "Toca para omitir",
            color = Color(0xB3FFFFFF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
        )
    }
}
