package cl.coleccionistabip.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.FontPreset

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    fontPreset: FontPreset,
    soloColumns: Int,
    totalCards: Int,
    photoCount: Int,
    onClose: () -> Unit,
    onToggleDark: (Boolean) -> Unit,
    onSetFont: (FontPreset) -> Unit,
    onSetSoloColumns: (Int) -> Unit,
    onNumberAll: () -> Unit,
    onNumberMissing: () -> Unit,
    onClearNumbers: () -> Unit,
    onExportFull: () -> Unit,
    onExportCatalog: () -> Unit,
    onImportBackup: () -> Unit,
    onReplayIntro: () -> Unit
) {
    BackHandler { onClose() }
    val palette = LocalBipPalette.current

    var showNumberChoice by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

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
                text = "Configuración",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "APARIENCIA",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDark(!darkMode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Modo oscuro", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Cambia a tema oscuro", color = palette.textSecondary, fontSize = 12.sp)
                        }
                        Switch(checked = darkMode, onCheckedChange = onToggleDark)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tamaño de fuente", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FontPreset.entries.forEach { preset ->
                                val selected = preset == fontPreset
                                Button(
                                    onClick = { onSetFont(preset) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) palette.primary else palette.surface
                                    ),
                                    border = if (!selected) BorderStroke(1.dp, palette.border) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        color = if (selected) Color.White else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Columnas — Modo solo tarjetas", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Al ver la colección en pantalla horizontal", color = palette.textSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4).forEach { cols ->
                                val selected = soloColumns == cols
                                Button(
                                    onClick = { onSetSoloColumns(cols) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) palette.primary else palette.surface
                                    ),
                                    border = if (!selected) BorderStroke(1.dp, palette.border) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text(
                                        text = "$cols columnas",
                                        color = if (selected) Color.White else palette.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onReplayIntro,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ver intro de bienvenida", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            // Numbering
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "NUMERACIÓN",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                OutlinedButton(
                    onClick = { showNumberChoice = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Filled.Tag, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Numerar por fecha", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Quitar todos los números", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            }

            // Data & backups
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "MIS DATOS ($totalCards tarjetas · $photoCount con fotos)",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Button(
                    onClick = onExportFull,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar colección (hacer respaldo)", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Importar colección (cargar respaldo .json)", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onExportCatalog,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir solo el catálogo", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "Aplicación 100% nativa de Android: sin navegador, sin WebView y sin permiso de internet. Compatible con tus respaldos .json anteriores.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }

    if (showNumberChoice) {
        AlertDialog(
            onDismissRequest = { showNumberChoice = false },
            containerColor = palette.surface,
            title = { Text("Numerar por fecha", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Quieres asignar número solo a las tarjetas que aún no tienen o renumerar todo desde cero?",
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showNumberChoice = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showNumberChoice = false
                            onNumberMissing()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Solo las que no tienen número", color = Color.White, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            showNumberChoice = false
                            onNumberAll()
                        },
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Numerar todo desde 1", color = palette.textPrimary, fontSize = 12.sp)
                    }
                }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = palette.surface,
            title = { Text("Quitar todos los números", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Las tarjetas no se borrarán; solo perderán su N° de orden. Esta acción no se puede deshacer.",
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearNumbers()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text("Quitar", color = Color.White)
                }
            }
        )
    }
}
