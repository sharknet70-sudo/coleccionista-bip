package cl.coleccionistabip.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.SampledRgb
import cl.coleccionistabip.app.data.TrimBgPreset
import cl.coleccionistabip.app.data.TrimResult
import cl.coleccionistabip.app.data.sampleBitmapRgb
import cl.coleccionistabip.app.data.trimBitmapByColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun BgTrimScreen(
    sourceBitmap: Bitmap,
    onCancel: () -> Unit,
    onUseOriginal: () -> Unit,
    onUseTrimmed: (Bitmap) -> Unit
) {
    BackHandler { onCancel() }

    val palette = LocalBipPalette.current
    var selectedPreset by remember(sourceBitmap) { mutableStateOf<TrimBgPreset?>(null) }
    var sampledRgb by remember(sourceBitmap) { mutableStateOf<SampledRgb?>(null) }
    var tolerance by remember(sourceBitmap) { mutableIntStateOf(65) }
    var showOriginalPreview by remember(sourceBitmap) { mutableStateOf(true) }
    var trimResult by remember(sourceBitmap) { mutableStateOf<TrimResult?>(null) }
    var previewBoxSize by remember { mutableStateOf(IntSize(1, 1)) }

    val hasSelection = selectedPreset != null || sampledRgb != null

    LaunchedEffect(sourceBitmap, selectedPreset, sampledRgb, tolerance) {
        if (selectedPreset == null && sampledRgb == null) {
            trimResult = null
        } else {
            trimResult = withContext(Dispatchers.Default) {
                trimBitmapByColor(
                    source = sourceBitmap,
                    preset = selectedPreset,
                    customRgb = sampledRgb,
                    tolerance = tolerance
                )
            }
        }
    }

    val showingTrimmed = trimResult != null && !showOriginalPreview

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.headerBg)
                .statusBarsPadding()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Cancelar",
                    tint = Color.White
                )
            }
            Text(
                text = "Recortar fondo",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive preview / eyedropper area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0F172A))
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showingTrimmed && trimResult != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(856f / 540f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black)
                            .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(8.dp))
                    ) {
                        Image(
                            bitmap = trimResult!!.trimmedBitmap.asImageBitmap(),
                            contentDescription = "Vista previa recortada",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        onClick = { showOriginalPreview = true },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xBF000000),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Colorize,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Elegir otro punto",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .onSizeChanged { previewBoxSize = it }
                            .pointerInput(sourceBitmap, previewBoxSize) {
                                detectTapGestures { offset ->
                                    val boxW = previewBoxSize.width.toFloat().coerceAtLeast(1f)
                                    val boxH = previewBoxSize.height.toFloat().coerceAtLeast(1f)
                                    val imgAspect = sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()
                                    val boxAspect = boxW / boxH

                                    val drawW: Float
                                    val drawH: Float
                                    val offX: Float
                                    val offY: Float
                                    if (imgAspect > boxAspect) {
                                        drawW = boxW
                                        drawH = boxW / imgAspect
                                        offX = 0f
                                        offY = (boxH - drawH) / 2f
                                    } else {
                                        drawH = boxH
                                        drawW = boxH * imgAspect
                                        offX = (boxW - drawW) / 2f
                                        offY = 0f
                                    }

                                    val localX = offset.x - offX
                                    val localY = offset.y - offY
                                    if (localX in 0f..drawW && localY in 0f..drawH) {
                                        val rgb = sampleBitmapRgb(
                                            source = sourceBitmap,
                                            normX = localX / drawW,
                                            normY = localY / drawH
                                        )
                                        selectedPreset = null
                                        sampledRgb = rgb
                                        showOriginalPreview = false
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = sourceBitmap.asImageBitmap(),
                            contentDescription = "Toca el fondo para elegir color",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Status hint
            Text(
                text = when {
                    !hasSelection -> "Toca el fondo en la imagen (gotero) o elige un color rápido abajo."
                    trimResult != null -> {
                        val label = if (sampledRgb != null) "elegido en la foto" else trimResult!!.colorLabel
                        "Recortando fondo $label. Revisa la vista previa antes de continuar."
                    }
                    else -> "No encontramos un margen de ese color en los bordes. Prueba tocando directo el fondo o sube la tolerancia."
                },
                color = palette.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick color preset grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COLOR A RECORTAR",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    if (sampledRgb != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(sampledRgb!!.toComposeColorInt()))
                                    .border(1.dp, palette.border, CircleShape)
                            )
                            Text(
                                text = "Gotero activo",
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                TrimBgPreset.entries.chunked(3).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val active = selectedPreset == preset && sampledRgb == null
                            Surface(
                                onClick = {
                                    sampledRgb = null
                                    selectedPreset = preset
                                    showOriginalPreview = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) palette.primarySoft else palette.surface,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) palette.primary else palette.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.swatchHex))
                                            .border(1.dp, Color(0x40000000), CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = preset.label,
                                        color = if (active) palette.primary else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasSelection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable {
                                    selectedPreset = null
                                    sampledRgb = null
                                    showOriginalPreview = true
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ver imagen original",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (trimResult != null && showOriginalPreview) {
                            Text(
                                text = "Ver recorte",
                                color = palette.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable { showOriginalPreview = false }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Tolerance slider
            if (hasSelection) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tolerancia del color",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = tolerance.toString(),
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = tolerance.toFloat(),
                            onValueChange = {
                                tolerance = it.roundToInt()
                                showOriginalPreview = false
                            },
                            valueRange = 20f..120f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primary,
                                activeTrackColor = palette.primary
                            )
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = palette.border)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (trimResult != null) {
                Button(
                    onClick = { onUseTrimmed(trimResult!!.trimmedBitmap) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Usar esta imagen (recortada)",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onUseOriginal,
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text(
                        text = "Usar imagen original",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Button(
                    onClick = onUseOriginal,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(
                        text = "Usar imagen original",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
