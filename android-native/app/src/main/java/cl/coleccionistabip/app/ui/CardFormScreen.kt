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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import cl.coleccionistabip.app.data.CATEGORIES
import cl.coleccionistabip.app.data.FRANJA_COLORES
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.MONTH_NAMES
import cl.coleccionistabip.app.data.ShiftMovement
import cl.coleccionistabip.app.data.buildDate
import cl.coleccionistabip.app.data.calculateShift
import cl.coleccionistabip.app.data.categoryMeta
import cl.coleccionistabip.app.data.checkDescription
import cl.coleccionistabip.app.data.parseDateParts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun CardFormScreen(
    existing: BipCard?,
    catalog: List<BipCard>,
    imageStore: ImageStore,
    onClose: () -> Unit,
    onSave: (card: BipCard, shifts: List<ShiftMovement>) -> Unit
) {
    val palette = LocalBipPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dateParts = remember(existing) { parseDateParts(existing?.fecha) }

    var titulo by remember { mutableStateOf(existing?.titulo ?: "") }
    var anio by remember { mutableStateOf(dateParts?.y?.toString() ?: "") }
    var mes by remember { mutableStateOf(dateParts?.m?.toString()?.padStart(2, '0') ?: "") }
    var dia by remember { mutableStateOf(dateParts?.d?.toString()?.padStart(2, '0') ?: "") }
    var nroOrdenText by remember { mutableStateOf(existing?.nroOrden?.toString() ?: "") }
    var tipo by remember { mutableStateOf(existing?.tipo ?: "Marca") }
    var descripcion by remember { mutableStateOf(existing?.descripcion ?: "") }
    var franjaTexto by remember {
        mutableStateOf(
            when {
                !existing?.franjaTexto.isNullOrBlank() -> existing!!.franjaTexto
                existing?.noComercializada == true -> "SIN VENTA PÚBLICA"
                existing?.retirada == true -> "RETIRADA"
                else -> ""
            }
        )
    }
    var franjaColor by remember {
        mutableStateOf(
            existing?.franjaColor?.ifBlank { if (existing.retirada) "#dc2626" else "#b8860b" }
                ?: "#b8860b"
        )
    }
    var tengo by remember { mutableStateOf(existing?.tengo ?: false) }
    var imgFile by remember { mutableStateOf(existing?.imgFile) }

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var showDayMenu by remember { mutableStateOf(false) }
    val yearOptions = remember(anio) {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val base = ((currentYear + 1) downTo 2000).map { it.toString() }
        if (anio.length == 4 && anio !in base) listOf(anio) + base else base
    }
    var pendingTrimBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraTempFile by remember { mutableStateOf<File?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingShift by remember { mutableStateOf<Pair<BipCard, List<ShiftMovement>>?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { imageStore.decodeUriWithExif(uri, 1600) }
                if (bmp != null) pendingTrimBitmap = bmp
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val file = cameraTempFile
        if (ok && file != null && file.exists()) {
            scope.launch {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val bmp = withContext(Dispatchers.IO) { imageStore.decodeUriWithExif(uri, 1600) }
                if (bmp != null) pendingTrimBitmap = bmp
            }
        }
    }

    if (pendingTrimBitmap != null) {
        val originalBmp = pendingTrimBitmap!!
        BgTrimScreen(
            sourceBitmap = originalBmp,
            onCancel = { pendingTrimBitmap = null },
            onUseOriginal = {
                pendingTrimBitmap = null
                pendingCropBitmap = originalBmp
            },
            onUseTrimmed = { trimmedBmp ->
                pendingTrimBitmap = null
                pendingCropBitmap = trimmedBmp
            }
        )
        return
    }

    if (pendingCropBitmap != null) {
        PhotoCropperOverlay(
            sourceBitmap = pendingCropBitmap!!,
            title = "Ajustar imagen del catálogo",
            stretchToCard = true,
            onCancel = { pendingCropBitmap = null },
            onConfirm = { cropped ->
                pendingCropBitmap = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) { imageStore.saveBitmap(cropped, 88, 1024) }
                    imgFile = saved
                }
            }
        )
        return
    }

    BackHandler { onClose() }

    val descWarnings = remember(descripcion, existing?.id, catalog) {
        checkDescription(descripcion, existing?.id, catalog)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = palette.surface,
        unfocusedContainerColor = palette.surface,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary
    )

    val imgBmp = rememberAsyncBitmap(imageStore, imgFile, maxDim = 900)

    fun submit() {
        val cleanTitle = titulo.trim()
        if (cleanTitle.isEmpty()) {
            validationError = "Escribe el nombre de la tarjeta."
            return
        }
        val cleanYear = anio.trim()
        if (cleanYear.isNotEmpty() && (cleanYear.toIntOrNull() == null || cleanYear.length != 4)) {
            validationError = "El año debe tener 4 dígitos (por ejemplo: 2024)."
            return
        }
        val cleanDia = dia.trim()
        if (cleanDia.isNotEmpty()) {
            val dInt = cleanDia.toIntOrNull()
            if (mes.isEmpty() || dInt == null || dInt !in 1..31) {
                validationError = "Para indicar el día, elige primero el mes e ingresa un día entre 1 y 31."
                return
            }
        }

        val orderNum = nroOrdenText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        if (nroOrdenText.trim().isNotEmpty() && (orderNum == null || orderNum < 1)) {
            validationError = "El N° de orden debe ser un número entero mayor o igual a 1."
            return
        }

        val builtDate = buildDate(cleanYear, mes, cleanDia)
        val newCard = BipCard(
            id = existing?.id ?: "bip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            titulo = cleanTitle,
            fecha = builtDate,
            nroOrden = orderNum,
            tipo = tipo,
            descripcion = descripcion.trim(),
            franjaTexto = franjaTexto.trim(),
            franjaColor = if (franjaTexto.trim().isNotEmpty()) franjaColor else "",
            noComercializada = false,
            retirada = false,
            tengo = tengo,
            numSerie = existing?.numSerie ?: "",
            estado = existing?.estado,
            repetidas = existing?.repetidas ?: 0,
            imgFile = imgFile
        )

        if (orderNum != null) {
            val shift = calculateShift(orderNum, existing?.id, catalog)
            if (shift != null && shift.movements.isNotEmpty()) {
                pendingShift = newCard to shift.movements
                return
            }
        }
        onSave(newCard, emptyList())
    }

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
                text = if (existing == null) "Nueva tarjeta" else "Editar tarjeta",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { submit() }) {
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
            // Image picker
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Imagen del catálogo", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.586f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceAlt)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (imgBmp != null) {
                            Image(
                                bitmap = imgBmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text("Sin imagen", color = palette.textMuted, fontSize = 13.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galería", color = palette.primary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val temp = imageStore.createCameraTempFile()
                                cameraTempFile = temp
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)
                                cameraLauncher.launch(uri)
                            },
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cámara", color = palette.primary, fontSize = 12.sp)
                        }
                        if (!imgFile.isNullOrBlank()) {
                            IconButton(onClick = { imgFile = null }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Quitar foto", tint = palette.danger)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Nombre de la tarjeta *") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Category picker
            Box(modifier = Modifier.fillMaxWidth()) {
                val catMeta = categoryMeta(tipo)
                Surface(
                    onClick = { showCategoryMenu = true },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Categoría", color = palette.textSecondary, fontSize = 11.sp)
                            Text(catMeta.label, color = catMeta.color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = palette.textSecondary)
                    }
                }
                DropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false },
                    modifier = Modifier.background(palette.surface)
                ) {
                    CATEGORIES.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.label, color = c.color, fontWeight = FontWeight.Medium) },
                            onClick = {
                                tipo = c.key
                                showCategoryMenu = false
                            }
                        )
                    }
                }
            }

            // Date (partial allowed) — Year, Month, and Day dropdown menus
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Year dropdown
                Box(modifier = Modifier.weight(0.95f)) {
                    Surface(
                        onClick = { showYearMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = anio.ifEmpty { "Año" },
                                color = if (anio.isNotEmpty()) palette.textPrimary else palette.textMuted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showYearMenu,
                        onDismissRequest = { showYearMenu = false },
                        modifier = Modifier
                            .background(palette.surface)
                            .heightIn(max = 280.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sin año", color = palette.textSecondary) },
                            onClick = { anio = ""; showYearMenu = false }
                        )
                        yearOptions.forEach { y ->
                            DropdownMenuItem(
                                text = { Text(y, color = palette.textPrimary) },
                                onClick = {
                                    anio = y
                                    showYearMenu = false
                                }
                            )
                        }
                    }
                }

                // Month dropdown
                Box(modifier = Modifier.weight(1.25f)) {
                    val mIdx = mes.toIntOrNull()
                    Surface(
                        onClick = { showMonthMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (mIdx != null && mIdx in 1..12) MONTH_NAMES[mIdx] else "Mes (opc.)",
                                color = if (mIdx != null) palette.textPrimary else palette.textMuted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = showMonthMenu,
                        onDismissRequest = { showMonthMenu = false },
                        modifier = Modifier
                            .background(palette.surface)
                            .heightIn(max = 280.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sin mes", color = palette.textSecondary) },
                            onClick = { mes = ""; dia = ""; showMonthMenu = false }
                        )
                        for (m in 1..12) {
                            DropdownMenuItem(
                                text = { Text(MONTH_NAMES[m], color = palette.textPrimary) },
                                onClick = {
                                    mes = m.toString().padStart(2, '0')
                                    showMonthMenu = false
                                }
                            )
                        }
                    }
                }

                // Day dropdown
                Box(modifier = Modifier.weight(0.85f)) {
                    val dEnabled = mes.isNotEmpty()
                    val dNum = dia.toIntOrNull()
                    Surface(
                        onClick = { if (dEnabled) showDayMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (dEnabled) palette.surface else palette.surfaceAlt,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (dNum != null && dNum in 1..31) dNum.toString() else "Día",
                                color = if (dEnabled && dNum != null) palette.textPrimary else palette.textMuted,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                            Icon(
                                Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = if (dEnabled) palette.textSecondary else palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showDayMenu,
                        onDismissRequest = { showDayMenu = false },
                        modifier = Modifier
                            .background(palette.surface)
                            .heightIn(max = 280.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sin día", color = palette.textSecondary) },
                            onClick = { dia = ""; showDayMenu = false }
                        )
                        for (d in 1..31) {
                            DropdownMenuItem(
                                text = { Text(d.toString(), color = palette.textPrimary) },
                                onClick = {
                                    dia = d.toString().padStart(2, '0')
                                    showDayMenu = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nroOrdenText,
                onValueChange = { if (it.all(Char::isDigit)) nroOrdenText = it },
                label = { Text("N° de orden (opcional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción") },
                minLines = 3,
                maxLines = 6,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (descWarnings.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1AF59E0B),
                    border = BorderStroke(1.dp, Color(0x59B45309)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = palette.amber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sugerencias de redacción", color = palette.amberText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        descWarnings.forEach { w ->
                            Text("• $w", color = palette.amberText, fontSize = 11.5.sp)
                        }
                    }
                }
            }

            // Franja banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = franjaTexto,
                        onValueChange = { franjaTexto = it },
                        label = { Text("Franja / etiqueta (opcional)") },
                        placeholder = { Text("Ej: SIN VENTA PÚBLICA, RETIRADA") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (franjaTexto.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FRANJA_COLORES.forEach { opt ->
                                val selected = franjaColor.equals(opt.hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(opt.color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) palette.textPrimary else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { franjaColor = opt.hex }
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { tengo = !tengo }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = tengo, onCheckedChange = { tengo = it })
                    Column {
                        Text("Ya tengo esta tarjeta", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("La agrega directamente a Mi Colección", color = palette.textSecondary, fontSize = 11.5.sp)
                    }
                }
            }

            Button(
                onClick = { submit() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (existing == null) "Guardar tarjeta" else "Guardar cambios",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (validationError != null) {
        AlertDialog(
            onDismissRequest = { validationError = null },
            containerColor = palette.surface,
            title = { Text("Revisa los datos", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(validationError!!, color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = { validationError = null },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("OK", color = Color.White)
                }
            }
        )
    }

    if (pendingShift != null) {
        val (cardToSave, movements) = pendingShift!!
        AlertDialog(
            onDismissRequest = { pendingShift = null },
            containerColor = palette.surface,
            title = { Text("Reordenar tarjetas", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "El N° ${cardToSave.nroOrden} ya está ocupado. ¿Correr automáticamente ${movements.size} tarjeta(s) para hacer espacio?",
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingShift = null
                    onSave(cardToSave, emptyList())
                }) {
                    Text("Sin mover otras", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingShift = null
                        onSave(cardToSave, movements)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Correr y guardar", color = Color.White)
                }
            }
        )
    }
}
