package cl.coleccionistabip.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.CONDITIONS
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.PhysicalPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhysicalFormScreen(
    card: BipCard,
    initialPhotos: PhysicalPhotos?,
    imageStore: ImageStore,
    onClose: () -> Unit,
    onSave: (card: BipCard, photos: PhysicalPhotos) -> Unit
) {
    val palette = LocalBipPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var frontFile by remember { mutableStateOf(initialPhotos?.frontFile) }
    var backFile by remember { mutableStateOf(initialPhotos?.backFile) }
    var numSerie by remember { mutableStateOf(card.numSerie) }
    var estado by remember { mutableStateOf(card.estado ?: "") }
    var repetidasText by remember { mutableStateOf(card.repetidas.toString()) }

    var activeSide by remember { mutableStateOf<String?>(null) } // "front" or "back"
    var pendingCropBitmap by remember { mutableStateOf<Pair<String, Bitmap>?>(null) }
    var cameraTempFile by remember { mutableStateOf<File?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val side = activeSide
        if (uri != null && side != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { imageStore.decodeUriWithExif(uri, 1600) }
                if (bmp != null) pendingCropBitmap = side to bmp
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val side = activeSide
        val file = cameraTempFile
        if (ok && side != null && file != null && file.exists()) {
            scope.launch {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val bmp = withContext(Dispatchers.IO) { imageStore.decodeUriWithExif(uri, 1600) }
                if (bmp != null) pendingCropBitmap = side to bmp
            }
        }
    }

    if (pendingCropBitmap != null) {
        val (side, bmp) = pendingCropBitmap!!
        PhotoCropperOverlay(
            sourceBitmap = bmp,
            title = if (side == "front") "Recortar frente" else "Recortar reverso",
            onCancel = { pendingCropBitmap = null },
            onConfirm = { cropped ->
                pendingCropBitmap = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) { imageStore.saveBitmap(cropped, 88, 1280) }
                    if (side == "front") frontFile = saved else backFile = saved
                }
            }
        )
        return
    }

    BackHandler { onClose() }

    fun save() {
        val reps = repetidasText.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val updatedCard = card.copy(
            tengo = true,
            numSerie = numSerie.trim(),
            estado = estado.ifBlank { null },
            repetidas = reps
        )
        val updatedPhotos = PhysicalPhotos(
            id = card.id,
            frontFile = frontFile,
            backFile = backFile
        )
        onSave(updatedCard, updatedPhotos)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = palette.surface,
        unfocusedContainerColor = palette.surface,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary
    )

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
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
            }
            Text(
                text = "Fotos físicas",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { save() }) {
                Text("Guardar", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PhotoSlotCard(
                label = "Frente de mi tarjeta",
                fileName = frontFile,
                imageStore = imageStore,
                onPickGallery = {
                    activeSide = "front"
                    galleryLauncher.launch("image/*")
                },
                onTakePhoto = {
                    activeSide = "front"
                    val temp = imageStore.createCameraTempFile()
                    cameraTempFile = temp
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)
                    cameraLauncher.launch(uri)
                },
                onClear = { frontFile = null }
            )

            PhotoSlotCard(
                label = "Reverso de mi tarjeta",
                fileName = backFile,
                imageStore = imageStore,
                onPickGallery = {
                    activeSide = "back"
                    galleryLauncher.launch("image/*")
                },
                onTakePhoto = {
                    activeSide = "back"
                    val temp = imageStore.createCameraTempFile()
                    cameraTempFile = temp
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)
                    cameraLauncher.launch(uri)
                },
                onClear = { backFile = null }
            )

            OutlinedTextField(
                value = numSerie,
                onValueChange = { numSerie = it },
                label = { Text("N° de serie (opcional)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = repetidasText,
                onValueChange = { if (it.all(Char::isDigit)) repetidasText = it },
                label = { Text("Cantidad de repetidas") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Condition selector
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estado de conservación", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        if (estado.isNotEmpty()) {
                            TextButton(onClick = { estado = "" }) {
                                Text("Quitar", color = palette.textSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                    CONDITIONS.values.forEach { info ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { estado = info.key }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(selected = estado == info.key, onClick = { estado = info.key })
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Text(info.nombre, color = info.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(info.desc, color = palette.textSecondary, fontSize = 11.5.sp, lineHeight = 15.sp)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { save() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Guardar fotos físicas", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PhotoSlotCard(
    label: String,
    fileName: String?,
    imageStore: ImageStore,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalBipPalette.current
    val bmp = rememberAsyncBitmap(imageStore, fileName, maxDim = 900)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(label, color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(856f / 540f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceAlt)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp)),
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
                    Text("Sin foto", color = palette.textMuted, fontSize = 13.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onPickGallery,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galería", color = palette.primary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onTakePhoto,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cámara", color = palette.primary, fontSize = 12.sp)
                }
                if (!fileName.isNullOrBlank()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Delete, contentDescription = "Quitar", tint = palette.danger)
                    }
                }
            }
        }
    }
}
