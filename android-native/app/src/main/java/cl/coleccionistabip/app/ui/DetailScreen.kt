package cl.coleccionistabip.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.BipDatabase
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.PhysicalPhotos
import cl.coleccionistabip.app.data.categoryMeta
import cl.coleccionistabip.app.data.formatDate
import cl.coleccionistabip.app.data.franjaDe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DetailScreen(
    card: BipCard,
    photoRefreshKey: Int,
    db: BipDatabase,
    imageStore: ImageStore,
    onClose: () -> Unit,
    onEditCatalog: () -> Unit,
    onEditPhysical: (PhysicalPhotos?) -> Unit,
    onMarkObtained: () -> Unit,
    onRemoveObtained: () -> Unit,
    onAddDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpenViewer: (title: String, frontFile: String?, backFile: String?, initialBack: Boolean) -> Unit
) {
    BackHandler { onClose() }

    val palette = LocalBipPalette.current
    val scope = rememberCoroutineScope()

    var photos by remember(card.id) { mutableStateOf<PhysicalPhotos?>(null) }
    var flipped by remember(card.id) { mutableStateOf(false) }
    var celebrating by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(card.id, card.tengo, photoRefreshKey) {
        photos = withContext(Dispatchers.IO) { db.getPhotos(card.id) }
    }

    val banner = franjaDe(card)
    val cat = categoryMeta(card.tipo)
    val hasAnyPhysicalPhoto = !photos?.frontFile.isNullOrBlank() || !photos?.backFile.isNullOrBlank()

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "detailFlip"
    )

    val frontBmp = rememberAsyncBitmap(imageStore, photos?.frontFile, maxDim = 960)
    val backBmp = rememberAsyncBitmap(imageStore, photos?.backFile, maxDim = 960)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                    text = card.titulo,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                IconButton(onClick = onEditCatalog) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar ficha", tint = Color.White)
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
                // Catalog card image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !card.imgFile.isNullOrBlank()) {
                            onOpenViewer(card.titulo, card.imgFile, null, false)
                        }
                ) {
                    CardMedia(
                        imageStore = imageStore,
                        fileName = card.imgFile,
                        bannerText = banner?.texto,
                        bannerColor = banner?.color,
                        dimmed = !card.tengo,
                        maxDim = 1024
                    )
                    if (!card.tengo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xD9475569)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Bloqueada", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Catalog metadata
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Categoría: ",
                                    color = palette.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(cat.color)
                                        .padding(horizontal = 9.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = cat.label,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (card.nroOrden != null) {
                                Text(
                                    text = "N° de orden ${card.nroOrden}",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lanzamiento: ",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatDate(card.fecha),
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Descripción:",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = card.descripcion.ifBlank { "Sin descripción." },
                                color = palette.textPrimary.copy(alpha = 0.88f),
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                // Physical card section
                Text(
                    text = "MI TARJETA FÍSICA",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                if (card.tengo) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.successSoft,
                        border = BorderStroke(1.dp, palette.success.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Vista de mi tarjeta física",
                                    color = if (palette.isDark) Color(0xFF4ADE80) else Color(0xFF166534),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                ConditionBar(estado = card.estado)
                            }

                            // Single 3D Flip Card
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(856f / 540f)
                                        .graphicsLayer {
                                            rotationY = rotation
                                            cameraDistance = 12f * density
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.surface)
                                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                        .clickable { flipped = !flipped },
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
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = if (showBack) "Reverso — sin foto" else "Frente — sin foto",
                                                color = palette.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                if (hasAnyPhysicalPhoto) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x99000000))
                                            .clickable {
                                                onOpenViewer(card.titulo, photos?.frontFile, photos?.backFile, flipped)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = "Ampliar", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Text(
                                text = "Toca la tarjeta para voltearla",
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val activeBtnBorder = if (palette.isDark) BorderStroke(1.dp, Color(0xFF1E3A5F)) else null
                                Button(
                                    onClick = { flipped = false },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!flipped) palette.headerBg else palette.surface
                                    ),
                                    border = if (!flipped) activeBtnBorder else BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Text(
                                        "Frente",
                                        color = if (!flipped) Color.White else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = { flipped = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (flipped) palette.headerBg else palette.surface
                                    ),
                                    border = if (flipped) activeBtnBorder else BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Text(
                                        "Reverso",
                                        color = if (flipped) Color.White else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = palette.success.copy(alpha = 0.25f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "N° Serie",
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = card.numSerie.ifBlank { "Sin registrar" },
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onEditPhysical(photos) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Editar Fotos Físicas", color = palette.primary, fontWeight = FontWeight.SemiBold)
                                }

                                OutlinedButton(
                                    onClick = onAddDuplicate,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.amber.copy(alpha = 0.45f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = palette.amber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (card.repetidas > 0) "Agregar duplicado (tienes ${card.repetidas})" else "Agregar duplicado",
                                        color = palette.amber,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { confirmRemove = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Quitar de Mis Tarjetas", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = "No tienes esta tarjeta. Márcala como conseguida para agregar tus fotos físicas.",
                                color = palette.textSecondary,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    onMarkObtained()
                                    celebrating = true
                                    scope.launch {
                                        delay(1200)
                                        celebrating = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Marcar como Conseguida", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Edit & Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditCatalog,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Editar ficha", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Eliminar", color = palette.danger, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Unlock celebration overlay
        AnimatedVisibility(
            visible = celebrating,
            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut(tween(260))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Color(0x4D22C55E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                        }
                    }
                    Text(
                        text = "¡Tarjeta conseguida!",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = palette.surface,
            title = { Text("Quitar de Mis Tarjetas", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("¿Quitar «${card.titulo}» de tu colección? Seguirá en el catálogo.", color = palette.textSecondary) },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRemove = false
                        onRemoveObtained()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Quitar", color = Color.White)
                }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = palette.surface,
            title = { Text("Eliminar tarjeta", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("¿Seguro que quieres borrar «${card.titulo}» y sus fotos? Esto no se puede deshacer.", color = palette.textSecondary) },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            }
        )
    }
}
