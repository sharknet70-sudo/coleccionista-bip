package cl.coleccionistabip.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.BackupManager
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.BipDatabase
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.ParsedBackup
import cl.coleccionistabip.app.data.PhysicalPhotos
import cl.coleccionistabip.app.data.Prefs
import cl.coleccionistabip.app.data.autoNumberAllByDate
import cl.coleccionistabip.app.data.autoNumberMissingByDate
import cl.coleccionistabip.app.ui.BipTheme
import cl.coleccionistabip.app.ui.CardFormScreen
import cl.coleccionistabip.app.ui.DetailScreen
import cl.coleccionistabip.app.ui.FlipViewerOverlay
import cl.coleccionistabip.app.ui.LocalBipPalette
import cl.coleccionistabip.app.ui.MainScreen
import cl.coleccionistabip.app.ui.PhysicalFormScreen
import cl.coleccionistabip.app.ui.RepeatScreen
import cl.coleccionistabip.app.ui.SettingsScreen
import cl.coleccionistabip.app.ui.SplashIntroOverlay
import cl.coleccionistabip.app.ui.StatsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = BipDatabase(applicationContext)
        val imageStore = ImageStore(applicationContext)
        val prefs = Prefs(applicationContext)
        val backupManager = BackupManager(applicationContext, db, imageStore)

        setContent {
            ColeccionistaBipApp(
                db = db,
                imageStore = imageStore,
                prefs = prefs,
                backupManager = backupManager
            )
        }
    }
}

private data class ViewerState(
    val title: String,
    val frontFile: String?,
    val backFile: String?,
    val initialBack: Boolean
)

@Composable
private fun ColeccionistaBipApp(
    db: BipDatabase,
    imageStore: ImageStore,
    prefs: Prefs,
    backupManager: BackupManager
) {
    val scope = rememberCoroutineScope()

    var cards by remember { mutableStateOf<List<BipCard>>(emptyList()) }
    var photoCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(true) }

    var darkMode by remember { mutableStateOf(prefs.darkMode) }
    var fontPreset by remember { mutableStateOf(prefs.fontPreset) }
    var sortOrder by remember { mutableStateOf(prefs.sortOrder) }
    var soloColumns by remember { mutableIntStateOf(prefs.soloColumns) }
    var changesSinceExport by remember { mutableIntStateOf(prefs.changesSinceExport) }
    var lastExport by remember { mutableLongStateOf(prefs.lastExport) }
    var snoozeUntil by remember { mutableLongStateOf(prefs.snoozeUntil) }

    var detailId by remember { mutableStateOf<String?>(null) }
    var repeatId by remember { mutableStateOf<String?>(null) }
    var editCardOpen by remember { mutableStateOf(false) }
    var editCardTarget by remember { mutableStateOf<BipCard?>(null) }
    var physicalEdit by remember { mutableStateOf<Pair<BipCard, PhysicalPhotos?>?>(null) }
    var showStats by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<ViewerState?>(null) }

    var pendingImport by remember { mutableStateOf<ParsedBackup?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var exportCatalogOnly by remember { mutableStateOf(false) }
    var photoRefreshKey by remember { mutableIntStateOf(0) }

    suspend fun reloadFromDb() {
        val (loaded, pCount) = withContext(Dispatchers.IO) {
            db.getAllCards() to db.countPhotos()
        }
        cards = loaded
        photoCount = pCount
        loading = false
    }

    fun recordChange() {
        prefs.recordChange()
        changesSinceExport = prefs.changesSinceExport
    }

    fun markExported() {
        prefs.markExported()
        lastExport = prefs.lastExport
        changesSinceExport = 0
        snoozeUntil = 0L
    }

    LaunchedEffect(Unit) { reloadFromDb() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val catalogOnly = exportCatalogOnly
            scope.launch {
                busy = true
                try {
                    withContext(Dispatchers.IO) {
                        backupManager.exportToUri(uri, cards, catalogOnly)
                    }
                    if (!catalogOnly) markExported()
                    notice = if (catalogOnly) "Catálogo guardado correctamente."
                    else "Copia de seguridad guardada (${cards.size} tarjetas)."
                } catch (e: Exception) {
                    notice = e.message ?: "No se pudo guardar el respaldo."
                } finally {
                    busy = false
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val parsed = withContext(Dispatchers.IO) {
                        backupManager.importFromUri(uri)
                    }
                    pendingImport = parsed
                } catch (e: Exception) {
                    notice = e.message ?: "El archivo seleccionado no es un respaldo JSON válido."
                } finally {
                    busy = false
                }
            }
        }
    }

    fun startExport(catalogOnly: Boolean) {
        exportCatalogOnly = catalogOnly
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val name = if (catalogOnly) "album-bip-catalogo-$dateStr.json" else "album-bip-respaldo-$dateStr.json"
        exportLauncher.launch(name)
    }

    val showBackupBanner = remember(cards.size, snoozeUntil, lastExport, changesSinceExport) {
        if (cards.size < 3) false
        else {
            val now = System.currentTimeMillis()
            if (now < snoozeUntil) false
            else {
                val days = if (lastExport > 0L) (now - lastExport) / (1000.0 * 60.0 * 60.0 * 24.0) else Double.POSITIVE_INFINITY
                changesSinceExport >= 10 || (lastExport > 0L && days >= 30.0)
            }
        }
    }

    val detailCard = detailId?.let { id -> cards.find { it.id == id } }
    val repeatCard = repeatId?.let { id -> cards.find { it.id == id } }

    BipTheme(darkMode = darkMode, fontPreset = fontPreset) {
        val palette = LocalBipPalette.current

        Box(modifier = Modifier.fillMaxSize()) {
            MainScreen(
                cards = cards,
                imageStore = imageStore,
                loading = loading,
                sortOrder = sortOrder,
                soloColumns = soloColumns,
                showBackupBanner = showBackupBanner,
                onSortChange = {
                    sortOrder = it
                    prefs.sortOrder = it
                },
                onOpenCard = { detailId = it.id },
                onOpenRepeatCard = { repeatId = it.id },
                onAddCard = {
                    editCardTarget = null
                    editCardOpen = true
                },
                onOpenStats = { showStats = true },
                onOpenSettings = { showSettings = true },
                onQuickExport = { startExport(false) },
                onSnoozeBackup = {
                    prefs.snoozeBackupWeek()
                    snoozeUntil = prefs.snoozeUntil
                },
                onQuickImport = { importLauncher.launch(arrayOf("application/json", "*/*")) }
            )

            if (detailCard != null) {
                DetailScreen(
                    card = detailCard,
                    photoRefreshKey = photoRefreshKey,
                    db = db,
                    imageStore = imageStore,
                    onClose = { detailId = null },
                    onEditCatalog = {
                        editCardTarget = detailCard
                        editCardOpen = true
                    },
                    onEditPhysical = { photos -> physicalEdit = detailCard to photos },
                    onMarkObtained = {
                        scope.launch {
                            val next = detailCard.copy(tengo = true)
                            withContext(Dispatchers.IO) { db.putCard(next) }
                            cards = cards.map { if (it.id == next.id) next else it }
                            recordChange()
                        }
                    },
                    onRemoveObtained = {
                        scope.launch {
                            val next = detailCard.copy(tengo = false, repetidas = 0)
                            withContext(Dispatchers.IO) { db.putCard(next) }
                            cards = cards.map { if (it.id == next.id) next else it }
                            recordChange()
                        }
                    },
                    onAddDuplicate = {
                        scope.launch {
                            val next = detailCard.copy(repetidas = detailCard.repetidas + 1)
                            withContext(Dispatchers.IO) { db.putCard(next) }
                            cards = cards.map { if (it.id == next.id) next else it }
                            recordChange()
                        }
                    },
                    onDelete = {
                        scope.launch {
                            busy = true
                            try {
                                withContext(Dispatchers.IO) {
                                    db.deleteCardAndPhotos(detailCard.id)
                                    imageStore.clearUnreferenced(db.getAllReferencedFiles())
                                }
                                detailId = null
                                reloadFromDb()
                                recordChange()
                            } finally {
                                busy = false
                            }
                        }
                    },
                    onOpenViewer = { title, front, back, initBack ->
                        viewer = ViewerState(title, front, back, initBack)
                    }
                )
            }

            if (repeatCard != null) {
                RepeatScreen(
                    card = repeatCard,
                    imageStore = imageStore,
                    onClose = { repeatId = null },
                    onUpdateRepeats = { newQty ->
                        val safeQty = newQty.coerceAtLeast(0)
                        val next = repeatCard.copy(repetidas = safeQty)
                        cards = cards.map { if (it.id == next.id) next else it }
                        if (safeQty <= 0) {
                            repeatId = null
                        }
                        scope.launch {
                            withContext(Dispatchers.IO) { db.putCard(next) }
                            recordChange()
                        }
                    },
                    onOpenViewer = { title, front ->
                        viewer = ViewerState(title, front, null, false)
                    }
                )
            }

            if (editCardOpen) {
                CardFormScreen(
                    existing = editCardTarget,
                    catalog = cards,
                    imageStore = imageStore,
                    onClose = { editCardOpen = false },
                    onSave = { card, shifts ->
                        scope.launch {
                            busy = true
                            try {
                                withContext(Dispatchers.IO) {
                                    val shifted = shifts.map { it.card.copy(nroOrden = (it.card.nroOrden ?: 0) + it.delta) }
                                    db.putCards(listOf(card) + shifted)
                                    imageStore.clearUnreferenced(db.getAllReferencedFiles())
                                }
                                editCardOpen = false
                                reloadFromDb()
                                recordChange()
                            } catch (e: Exception) {
                                notice = e.message ?: "No se pudo guardar la tarjeta."
                            } finally {
                                busy = false
                            }
                        }
                    }
                )
            }

            if (physicalEdit != null) {
                val (card, photos) = physicalEdit!!
                PhysicalFormScreen(
                    card = card,
                    initialPhotos = photos,
                    imageStore = imageStore,
                    onClose = { physicalEdit = null },
                    onSave = { updatedCard, updatedPhotos ->
                        scope.launch {
                            busy = true
                            try {
                                withContext(Dispatchers.IO) {
                                    db.putCardAndPhotos(updatedCard, updatedPhotos)
                                    imageStore.clearUnreferenced(db.getAllReferencedFiles())
                                }
                                physicalEdit = null
                                photoRefreshKey += 1
                                reloadFromDb()
                                recordChange()
                            } catch (e: Exception) {
                                notice = e.message ?: "No se pudo guardar la copia física."
                            } finally {
                                busy = false
                            }
                        }
                    }
                )
            }

            if (showStats) {
                StatsScreen(catalog = cards, onClose = { showStats = false })
            }

            if (showSettings) {
                SettingsScreen(
                    darkMode = darkMode,
                    fontPreset = fontPreset,
                    soloColumns = soloColumns,
                    totalCards = cards.size,
                    photoCount = photoCount,
                    onClose = { showSettings = false },
                    onToggleDark = {
                        darkMode = it
                        prefs.darkMode = it
                    },
                    onSetFont = {
                        fontPreset = it
                        prefs.fontPreset = it
                    },
                    onSetSoloColumns = {
                        soloColumns = it
                        prefs.soloColumns = it
                    },
                    onNumberAll = {
                        scope.launch {
                            busy = true
                            try {
                                val numbered = autoNumberAllByDate(cards)
                                withContext(Dispatchers.IO) { db.putCards(numbered) }
                                reloadFromDb()
                                recordChange()
                                notice = "Se numeraron ${numbered.size} tarjetas por fecha."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    onNumberMissing = {
                        scope.launch {
                            busy = true
                            try {
                                val missing = cards.count { it.nroOrden == null }
                                if (missing == 0) {
                                    notice = "Todas las tarjetas ya tienen N° de orden."
                                } else {
                                    val numbered = autoNumberMissingByDate(cards)
                                    withContext(Dispatchers.IO) { db.putCards(numbered) }
                                    reloadFromDb()
                                    recordChange()
                                    notice = "Se asignó N° de orden a $missing tarjeta(s)."
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                    onClearNumbers = {
                        scope.launch {
                            busy = true
                            try {
                                val cleared = cards.map { it.copy(nroOrden = null) }
                                withContext(Dispatchers.IO) { db.putCards(cleared) }
                                reloadFromDb()
                                recordChange()
                                notice = "Se quitaron todos los números de orden."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    onExportFull = { startExport(false) },
                    onExportCatalog = { startExport(true) },
                    onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    onReplayIntro = {
                        showSettings = false
                        showIntro = true
                    }
                )
            }

            if (viewer != null) {
                FlipViewerOverlay(
                    title = viewer!!.title,
                    imageStore = imageStore,
                    frontFile = viewer!!.frontFile,
                    backFile = viewer!!.backFile,
                    initialBack = viewer!!.initialBack,
                    onClose = { viewer = null }
                )
            }

            if (pendingImport != null) {
                val parsed = pendingImport!!
                AlertDialog(
                    onDismissRequest = { pendingImport = null },
                    containerColor = palette.surface,
                    title = { Text("Importar respaldo", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
                    text = {
                        val extra = if (parsed.discardedPhotos > 0)
                            " (${parsed.discardedPhotos} fotos descartadas por no coincidir)." else ""
                        Text(
                            "Se encontraron ${parsed.cards.size} tarjetas y ${parsed.photos.size} juegos de fotos.$extra ¿Cómo quieres cargarlas?",
                            color = palette.textSecondary
                        )
                    },
                    confirmButton = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    pendingImport = null
                                    scope.launch {
                                        busy = true
                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                val existingMap = cards.associateBy { it.id }
                                                val mergedCards = mutableListOf<BipCard>()
                                                var added = 0
                                                var updated = 0
                                                for (inc in parsed.cards) {
                                                    val cur = existingMap[inc.id]
                                                    if (cur == null) {
                                                        mergedCards.add(inc)
                                                        added++
                                                    } else {
                                                        mergedCards.add(
                                                            cur.copy(
                                                                titulo = inc.titulo,
                                                                fecha = inc.fecha.ifBlank { cur.fecha },
                                                                nroOrden = inc.nroOrden ?: cur.nroOrden,
                                                                tipo = inc.tipo,
                                                                descripcion = inc.descripcion.ifBlank { cur.descripcion },
                                                                franjaTexto = inc.franjaTexto.ifBlank { cur.franjaTexto },
                                                                franjaColor = inc.franjaColor.ifBlank { cur.franjaColor },
                                                                imgFile = cur.imgFile ?: inc.imgFile
                                                            )
                                                        )
                                                        updated++
                                                    }
                                                }
                                                val mergedPhotos = parsed.photos.map { ft ->
                                                    val cur = db.getPhotos(ft.id)
                                                    PhysicalPhotos(
                                                        id = ft.id,
                                                        frontFile = cur?.frontFile ?: ft.frontFile,
                                                        backFile = cur?.backFile ?: ft.backFile
                                                    )
                                                }
                                                db.mergeData(mergedCards, mergedPhotos)
                                                imageStore.clearUnreferenced(db.getAllReferencedFiles())
                                                added to updated
                                            }
                                            reloadFromDb()
                                            recordChange()
                                            notice = "Fusión lista: ${result.first} nuevas y ${result.second} actualizadas."
                                        } catch (e: Exception) {
                                            notice = e.message ?: "No se pudo fusionar el respaldo."
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Fusionar con las que tengo", color = Color.White, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingImport = null
                                    scope.launch {
                                        busy = true
                                        try {
                                            val count = parsed.cards.size
                                            withContext(Dispatchers.IO) {
                                                db.replaceAllData(parsed.cards, parsed.photos)
                                                imageStore.clearUnreferenced(db.getAllReferencedFiles())
                                            }
                                            reloadFromDb()
                                            markExported()
                                            notice = "Respaldo restaurado: $count tarjetas cargadas."
                                        } catch (e: Exception) {
                                            notice = e.message ?: "No se pudo restaurar el respaldo."
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reemplazar toda mi colección", color = palette.danger, fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = { pendingImport = null },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancelar", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                )
            }

            if (notice != null) {
                AlertDialog(
                    onDismissRequest = { notice = null },
                    containerColor = palette.surface,
                    title = { Text("Coleccionista bip!", color = palette.textPrimary, fontWeight = FontWeight.Bold) },
                    text = { Text(notice!!, color = palette.textSecondary) },
                    confirmButton = {
                        Button(
                            onClick = { notice = null },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                        ) {
                            Text("OK", color = Color.White)
                        }
                    }
                )
            }

            if (busy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x73000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = palette.primary)
                            Text("Procesando…", color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (showIntro) {
                SplashIntroOverlay(
                    ready = !loading,
                    onFinish = { showIntro = false }
                )
            }
        }
    }
}
