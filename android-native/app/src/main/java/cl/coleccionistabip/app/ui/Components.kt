package cl.coleccionistabip.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.CONDITIONS
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.categoryMeta
import cl.coleccionistabip.app.data.formatDate
import cl.coleccionistabip.app.data.franjaDe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun rememberAsyncBitmap(imageStore: ImageStore, fileName: String?, maxDim: Int = 480): Bitmap? {
    val cached = remember(fileName, maxDim) { imageStore.getCachedBitmap(fileName, maxDim) }
    val bmp by produceState<Bitmap?>(initialValue = cached, key1 = fileName, key2 = maxDim) {
        if (cached != null) {
            value = cached
        } else {
            value = if (fileName.isNullOrBlank()) null
            else withContext(Dispatchers.IO) { imageStore.loadBitmap(fileName, maxDim) }
        }
    }
    return bmp
}

@Composable
fun CardMedia(
    imageStore: ImageStore,
    fileName: String?,
    bannerText: String? = null,
    bannerColor: Color? = null,
    rounded: Boolean = true,
    dimmed: Boolean = false,
    maxDim: Int = 720,
    modifier: Modifier = Modifier
) {
    val palette = LocalBipPalette.current
    val bmp = rememberAsyncBitmap(imageStore, fileName, maxDim)
    val shape = if (rounded) RoundedCornerShape(10.dp) else RoundedCornerShape(0.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(shape)
            .background(palette.surfaceAlt)
            .border(1.dp, palette.border, shape),
        contentAlignment = Alignment.Center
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CreditCard,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Sin foto",
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (dimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x5A0F172A))
            )
        }

        if (!bannerText.isNullOrBlank()) {
            val bgColor = (bannerColor ?: Color(0xFFB8860B)).copy(alpha = 0.90f)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(bgColor)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bannerText.uppercase(),
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

@Composable
fun ConditionBar(estado: String?) {
    val palette = LocalBipPalette.current
    val info = estado?.let { CONDITIONS[it] }
    val nivel = info?.nivel ?: 0
    val emptyColor = if (palette.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (n in 1..3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (info != null && n <= nivel) info.color else emptyColor
                        )
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Estado: ",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = info?.nombre ?: "Sin registrar",
                color = if (info != null) palette.textPrimary else palette.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (info != null) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun CardGridItem(
    card: BipCard,
    imageStore: ImageStore,
    isRepeatsTab: Boolean,
    soloMode: Boolean,
    onOpen: () -> Unit
) {
    val palette = LocalBipPalette.current
    val banner = remember(card.franjaTexto, card.franjaColor, card.noComercializada, card.retirada, isRepeatsTab) {
        if (isRepeatsTab) null else franjaDe(card)
    }
    val cat = remember(card.tipo) { categoryMeta(card.tipo) }
    val isLocked = !isRepeatsTab && !card.tengo
    val bmp = rememberAsyncBitmap(imageStore, card.imgFile, maxDim = 480)
    val shape = RoundedCornerShape(10.dp)

    val borderColor = when {
        isRepeatsTab -> if (palette.isDark) Color(0xB3FBBF24) else Color(0xBFF59E0B)
        card.tengo -> palette.success.copy(alpha = 0.65f)
        else -> palette.border
    }

    val noPhotoBg = when {
        card.tengo -> cat.color
        palette.isDark -> Color(0xFF1F2937)
        else -> Color(0xFF64748B)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .clip(shape)
            .background(if (bmp != null) palette.surfaceAlt else noPhotoBg)
            .border(if (soloMode) 1.dp else 1.2.dp, borderColor, shape)
            .clickable(onClick = onOpen),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = card.titulo,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = card.titulo,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
            )
        }

        if (isLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x520F172A))
            )
        }

        if (banner != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(banner.color.copy(alpha = 0.88f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = banner.texto.uppercase(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = 0.35.sp
                )
            }
        }

        StatusCornerBadge(
            card = card,
            isRepeatsTab = isRepeatsTab,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
        )
    }
}

@Composable
private fun StatusCornerBadge(card: BipCard, isRepeatsTab: Boolean, modifier: Modifier = Modifier) {
    if (isRepeatsTab) {
        if (card.repetidas > 0) {
            Box(
                modifier = modifier
                    .clip(CircleShape)
                    .background(Color(0xE6F59E0B))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "×${card.repetidas}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else if (card.tengo) {
        Box(
            modifier = modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0xE622C55E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Obtenida",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0xCC475569)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Bloqueada",
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun FlipViewerOverlay(
    title: String,
    imageStore: ImageStore,
    frontFile: String?,
    backFile: String?,
    initialBack: Boolean,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val hasBoth = !frontFile.isNullOrBlank() && !backFile.isNullOrBlank()
    var flipped by remember { androidx.compose.runtime.mutableStateOf(initialBack && !backFile.isNullOrBlank()) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "viewerFlip"
    )

    val frontBmp = rememberAsyncBitmap(imageStore, frontFile, maxDim = 1400)
    val backBmp = rememberAsyncBitmap(imageStore, backFile, maxDim = 1400)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5050505))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                        zoom = nextZoom
                        if (nextZoom > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
                .clickable {
                    if (hasBoth && zoom <= 1.05f) flipped = !flipped
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(856f / 540f)
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = offsetX
                        translationY = offsetY
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141414))
                    .border(1.dp, Color(0xFF2A2A2A), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val showBack = rotation > 90f
                val activeBmp = if (showBack) backBmp else frontBmp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = if (showBack) 180f else 0f },
                    contentAlignment = Alignment.Center
                ) {
                    if (activeBmp != null) {
                        Image(
                            bitmap = activeBmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = if (showBack) "Reverso sin foto" else "Frente sin foto",
                            color = Color(0xFFA0A0A0),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasBoth) {
                val palette = LocalBipPalette.current
                val activeBorder = if (palette.isDark) BorderStroke(1.dp, Color(0xFF1E3A5F)) else null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { flipped = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!flipped) palette.headerBg else Color(0xFF222222)
                        ),
                        border = if (!flipped) activeBorder else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Frente", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { flipped = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (flipped) palette.headerBg else Color(0xFF222222)
                        ),
                        border = if (flipped) activeBorder else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reverso", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(onClick = {
                    zoom = (zoom - 0.5f).coerceAtLeast(1f)
                    if (zoom <= 1f) {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Alejar", tint = Color.White)
                }
                Text(
                    text = "${(zoom * 100).roundToInt()}%",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { zoom = (zoom + 0.5f).coerceAtMost(4f) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Acercar", tint = Color.White)
                }
                if (zoom > 1f) {
                    TextButton(onClick = {
                        zoom = 1f
                        offsetX = 0f
                        offsetY = 0f
                    }) {
                        Text("Restablecer", color = Color(0xFF93C5FD))
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoCropperOverlay(
    sourceBitmap: Bitmap,
    title: String,
    stretchToCard: Boolean = false,
    onCancel: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    BackHandler { onCancel() }

    val palette = LocalBipPalette.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var rotate90 by remember { mutableFloatStateOf(0f) }
    var levelDeg by remember { mutableFloatStateOf(0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var frameSize by remember { androidx.compose.runtime.mutableStateOf(IntSize(1, 1)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(palette.headerBg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, contentDescription = "Cancelar", tint = Color.White)
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
                val cropped = renderCroppedCardBitmap(
                    source = sourceBitmap,
                    frameWidth = frameSize.width.coerceAtLeast(1),
                    frameHeight = frameSize.height.coerceAtLeast(1),
                    zoom = zoom,
                    panX = panX,
                    panY = panY,
                    rotationDeg = rotate90 + levelDeg,
                    stretchToCard = stretchToCard
                )
                onConfirm(cropped)
            }) {
                Text("Usar foto", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(856f / 540f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A1A1A))
                    .onSizeChanged { frameSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            zoom = (zoom * gestureZoom).coerceIn(0.6f, 4f)
                            panX += pan.x
                            panY += pan.y
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = sourceBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = if (stretchToCard) ContentScale.FillBounds else ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX
                            translationY = panY
                            rotationZ = rotate90 + levelDeg
                        }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141414))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Arrastra o pellizca para encuadrar la tarjeta",
                color = Color(0xFFA0A0A0),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TextButton(onClick = { rotate90 = (rotate90 - 90f) % 360f }) {
                    Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("Girar izq.", color = Color.White)
                }
                TextButton(onClick = { rotate90 = (rotate90 + 90f) % 360f }) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("Girar der.", color = Color.White)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Zoom: ${(zoom * 100).roundToInt()}%",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { zoom = (zoom - 0.01f).coerceIn(0.6f, 4f) },
                        shape = CircleShape,
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Remove, contentDescription = "Reducir zoom", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 0.6f..4f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6)),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { zoom = (zoom + 0.01f).coerceIn(0.6f, 4f) },
                        shape = CircleShape,
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = "Aumentar zoom", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Nivelar: ${String.format(java.util.Locale.US, "%.1f", levelDeg)}°",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { levelDeg = (levelDeg - 0.1f).coerceIn(-15f, 15f) },
                        shape = CircleShape,
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Remove, contentDescription = "Disminuir ángulo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Slider(
                        value = levelDeg,
                        onValueChange = { levelDeg = it },
                        valueRange = -15f..15f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF3B82F6), activeTrackColor = Color(0xFF3B82F6)),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { levelDeg = (levelDeg + 0.1f).coerceIn(-15f, 15f) },
                        shape = CircleShape,
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = "Aumentar ángulo", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun renderCroppedCardBitmap(
    source: Bitmap,
    frameWidth: Int,
    frameHeight: Int,
    zoom: Float,
    panX: Float,
    panY: Float,
    rotationDeg: Float,
    stretchToCard: Boolean = false
): Bitmap {
    val outW = 1024
    val outH = (outW * 540f / 856f).roundToInt()
    val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    canvas.drawColor(android.graphics.Color.WHITE)

    val scaleToOutX = outW.toFloat() / frameWidth.toFloat()
    val scaleToOutY = outH.toFloat() / frameHeight.toFloat()
    val baseScaleX = if (stretchToCard) {
        outW.toFloat() / source.width.toFloat()
    } else {
        maxOf(
            frameWidth.toFloat() / source.width.toFloat(),
            frameHeight.toFloat() / source.height.toFloat()
        ) * scaleToOutX
    }
    val baseScaleY = if (stretchToCard) {
        outH.toFloat() / source.height.toFloat()
    } else {
        maxOf(
            frameWidth.toFloat() / source.width.toFloat(),
            frameHeight.toFloat() / source.height.toFloat()
        ) * scaleToOutX
    }

    val matrix = Matrix()
    matrix.postTranslate(-source.width / 2f, -source.height / 2f)
    matrix.postScale(baseScaleX * zoom, baseScaleY * zoom)
    matrix.postRotate(rotationDeg)
    matrix.postTranslate(outW / 2f + panX * scaleToOutX, outH / 2f + panY * scaleToOutY)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, matrix, paint)
    return output
}
