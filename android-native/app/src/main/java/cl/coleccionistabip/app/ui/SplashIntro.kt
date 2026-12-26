package cl.coleccionistabip.app.ui

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.ImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

private const val TOTAL_INTRO_CARDS = 70
private const val ENTRY_DURATION_MS = 720f
private const val MASTER_CLOCK_MS = 2120

private data class IntroSlot(
    val sx: Float,
    val sy: Float,
    val srot: Float,
    val ex: Float,
    val ey: Float,
    val erot: Float,
    val delayMs: Float,
    val widthFraction: Float
)

private val INTRO_COLORS = listOf(
    Color(0xFF0052CC),
    Color(0xFFFACC15),
    Color(0xFF16A34A),
    Color(0xFFDB2777),
    Color(0xFF6366F1),
    Color(0xFF0891B2),
    Color(0xFFEA580C),
    Color(0xFF7C3AED),
    Color(0xFFDC2626),
    Color(0xFF0EA5E9),
    Color(0xFFF59E0B),
    Color(0xFF10B981)
)

private fun pseudoRandom(seed: Int): Float {
    val x = sin(seed * 127.1 + 311.7) * 43758.5453123
    return (x - floor(x)).toFloat()
}

private fun buildIntroSlots(landscape: Boolean): List<IntroSlot> {
    val cols = if (landscape) 10 else 5
    val rows = if (landscape) 7 else 14
    val widthFraction = if (landscape) 0.134f else 0.260f

    return List(TOTAL_INTRO_CARDS) { i ->
        val row = i / cols
        val col = i % cols
        val r1 = pseudoRandom(i + 1)
        val r2 = pseudoRandom(i + 101)
        val r3 = pseudoRandom(i + 202)
        val r4 = pseudoRandom(i + 303)

        val brick = if (row % 2 == 0) -0.025f else 0.025f
        val bx = if (cols > 1) -0.02f + (col.toFloat() / (cols - 1)) * 1.04f else 0.5f
        val by = if (rows > 1) -0.01f + (row.toFloat() / (rows - 1)) * 1.02f else 0.5f

        val ex = bx + brick + (r1 - 0.5f) * 0.048f
        val ey = by + (r2 - 0.5f) * 0.032f
        val erot = (r3 - 0.5f) * 22f

        val dx = ex - 0.5f
        val dy = ey - 0.5f
        val len = hypot(dx, dy).takeIf { it > 0.001f } ?: 0.2f
        val push = 0.65f + r4 * 0.35f
        val sx = ex + (dx / len) * push
        val sy = ey + (dy / len) * push
        val srot = erot + (r4 - 0.5f) * 60f

        val colNorm = col.toFloat() / (cols - 1).coerceAtLeast(1)
        val rowNorm = row.toFloat() / (rows - 1).coerceAtLeast(1)
        val wave = colNorm * 0.42f + rowNorm * 0.58f
        val delayMs = wave * 1120f + r4 * 240f

        IntroSlot(sx, sy, srot, ex, ey, erot, delayMs, widthFraction)
    }
}

@Composable
fun SplashIntroOverlay(
    cards: List<BipCard>,
    imageStore: ImageStore,
    ready: Boolean,
    onFinish: () -> Unit
) {
    val palette = LocalBipPalette.current

    val selectedFiles = remember(cards, ready) {
        val withImg = cards.mapNotNull { it.imgFile?.takeIf(String::isNotBlank) }.shuffled()
        List(TOTAL_INTRO_CARDS) { i ->
            if (withImg.isNotEmpty()) withImg[i % withImg.size] else null
        }
    }

    // Load 70 lightweight RGB_565 thumbnails off the main thread in quick chunks
    var bitmaps by remember(selectedFiles) {
        mutableStateOf<List<Bitmap?>>(List(TOTAL_INTRO_CARDS) { null })
    }

    LaunchedEffect(selectedFiles) {
        val working = arrayOfNulls<Bitmap?>(TOTAL_INTRO_CARDS)
        withContext(Dispatchers.IO) {
            selectedFiles.forEachIndexed { idx, file ->
                if (file != null) {
                    working[idx] = imageStore.loadBitmap(file, 180)
                }
                if ((idx + 1) % 10 == 0 || idx == TOTAL_INTRO_CARDS - 1) {
                    val snapshot = working.toList()
                    withContext(Dispatchers.Main) {
                        bitmaps = snapshot
                    }
                }
            }
        }
    }

    // Single master clock drives all 70 cards smoothly on the GPU
    val masterClock = remember { Animatable(0f) }
    val mosaicDim = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleScale = remember { Animatable(0.75f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        masterClock.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = MASTER_CLOCK_MS, easing = LinearEasing)
        )
        // Brief hold to admire the full 70-card collection wall
        delay(580L)
        launch {
            mosaicDim.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
        }
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            titleScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(2000L)
        val dissolveEasing = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)
        launch {
            exitScale.animateTo(1.035f, animationSpec = tween(2200, easing = dissolveEasing))
        }
        exitAlpha.animateTo(0f, animationSpec = tween(2200, easing = dissolveEasing))
        onFinish()
    }

    val vignetteCenter = if (palette.isDark) Color(0xE00A1628) else Color(0xD1003087)
    val vignetteMid = if (palette.isDark) Color(0x6B0A1628) else Color(0x590052CC)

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
        val slots = remember(landscape) { buildIntroSlots(landscape) }
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val cardWidthDp = maxWidth * (if (landscape) 0.134f else 0.260f)
        val elapsedMs = masterClock.value * MASTER_CLOCK_MS
        val dimVal = mosaicDim.value

        // Full-screen 70-card bip! mosaic
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f - 0.035f * dimVal
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.66f * dimVal
                },
            contentAlignment = Alignment.Center
        ) {
            slots.forEachIndexed { idx, slot ->
                val raw = ((elapsedMs - slot.delayMs) / ENTRY_DURATION_MS).coerceIn(0f, 1f)
                val inv = 1f - raw
                val eased = 1f - inv * inv * inv
                val cx = (slot.sx + (slot.ex - slot.sx) * eased - 0.5f) * widthPx
                val cy = (slot.sy + (slot.ey - slot.sy) * eased - 0.5f) * heightPx
                val rot = slot.srot + (slot.erot - slot.srot) * eased
                val sc = 0.42f + 0.58f * eased
                val op = (raw * 1.8f).coerceIn(0f, 1f) * 0.98f

                val bmp = bitmaps.getOrNull(idx)
                val fallbackColor = INTRO_COLORS[idx % INTRO_COLORS.size]

                Box(
                    modifier = Modifier
                        .width(cardWidthDp)
                        .aspectRatio(1.586f)
                        .graphicsLayer {
                            translationX = cx
                            translationY = cy
                            rotationZ = rot
                            scaleX = sc
                            scaleY = sc
                            alpha = op
                        }
                        .clip(RoundedCornerShape(6.dp))
                        .background(fallbackColor)
                        .border(0.75.dp, Color(0x40FFFFFF), RoundedCornerShape(6.dp))
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(16.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x73FFFFFF))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x59FFFFFF))
                                )
                                Text(
                                    text = "bip!",
                                    color = if (fallbackColor == Color(0xFFFACC15)) Color(0xFF0A1628) else Color.White,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Soft radial vignette so the title stands out clearly over the 70-card wall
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

        // Title emerging cleanly from the full-screen mosaic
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
