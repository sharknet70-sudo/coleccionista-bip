package cl.coleccionistabip.app.ui

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.coleccionistabip.app.data.AlbumTab
import cl.coleccionistabip.app.data.BipCard
import cl.coleccionistabip.app.data.CATEGORIES
import cl.coleccionistabip.app.data.ImageStore
import cl.coleccionistabip.app.data.SortOrder
import cl.coleccionistabip.app.data.compareByOrderNumber
import cl.coleccionistabip.app.data.compareDateKeys
import cl.coleccionistabip.app.data.dateSortKey
import cl.coleccionistabip.app.data.yearOfDate
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    cards: List<BipCard>,
    imageStore: ImageStore,
    loading: Boolean,
    sortOrder: SortOrder,
    soloColumns: Int,
    showBackupBanner: Boolean,
    onSortChange: (SortOrder) -> Unit,
    onOpenCard: (BipCard) -> Unit,
    onOpenRepeatCard: (BipCard) -> Unit,
    onAddCard: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickExport: () -> Unit,
    onSnoozeBackup: () -> Unit,
    onQuickImport: () -> Unit
) {
    val palette = LocalBipPalette.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var tab by remember { mutableStateOf(AlbumTab.CATALOGO) }
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var soloMode by remember { mutableStateOf(false) }
    val expandedYears = remember { mutableStateMapOf<String, Boolean>() }

    var showSortMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }

    val totalCount = cards.size
    val ownedCount = remember(cards) { cards.count { it.tengo } }
    val pct = if (totalCount > 0) ((ownedCount.toFloat() / totalCount.toFloat()) * 100f).roundToInt() else 0

    val visibleCards = remember(cards, tab, search, category, sortOrder) {
        val q = search.trim().lowercase()
        val filtered = cards.filter { c ->
            if (tab == AlbumTab.COLECCION && !c.tengo) return@filter false
            if (tab == AlbumTab.CONSEGUIR && c.tengo) return@filter false
            if (tab == AlbumTab.REPETIDAS && c.repetidas <= 0) return@filter false
            if (category != "Todos" && c.tipo != category) return@filter false
            if (q.isNotEmpty()) {
                val hay = c.titulo.lowercase().contains(q) ||
                    c.descripcion.lowercase().contains(q) ||
                    c.numSerie.lowercase().contains(q)
                if (!hay) return@filter false
            }
            true
        }
        filtered.sortedWith { a, b ->
            when (sortOrder) {
                SortOrder.FECHA_ASC, SortOrder.ANIOS_CARPETAS -> {
                    val cmp = compareDateKeys(dateSortKey(a.fecha), dateSortKey(b.fecha))
                    if (cmp != 0) cmp else compareByOrderNumber(a, b)
                }
                SortOrder.FECHA_DESC -> {
                    val cmp = compareDateKeys(dateSortKey(b.fecha), dateSortKey(a.fecha))
                    if (cmp != 0) cmp else compareByOrderNumber(a, b)
                }
                SortOrder.NOMBRE_ASC -> a.titulo.compareTo(b.titulo, ignoreCase = true)
                SortOrder.NOMBRE_DESC -> b.titulo.compareTo(a.titulo, ignoreCase = true)
                SortOrder.NRO_ORDEN -> {
                    val nro = compareByOrderNumber(a, b)
                    if (nro != 0) nro else compareDateKeys(dateSortKey(a.fecha), dateSortKey(b.fecha))
                }
            }
        }
    }

    val yearGroups = remember(visibleCards) {
        val map = linkedMapOf<String, MutableList<BipCard>>()
        for (c in visibleCards) {
            val y = yearOfDate(c.fecha)
            map.getOrPut(y) { mutableListOf() }.add(c)
        }
        map.entries.sortedWith { a, b ->
            when {
                a.key == "Sin fecha" -> 1
                b.key == "Sin fecha" -> -1
                else -> (b.key.toIntOrNull() ?: 0).compareTo(a.key.toIntOrNull() ?: 0)
            }
        }
    }

    val columns = if (soloMode && isLandscape) soloColumns else 2
    val categoryLabel = if (category == "Todos") "Todos"
    else CATEGORIES.find { it.key == category }?.plural ?: category

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Header + integrated Progress band
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.headerBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Slight left balance so the title remains near visual center
                    Spacer(Modifier.width(18.dp))
                    IconButton(
                        onClick = onOpenStats,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = "Estadísticas",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Coleccionista bip!",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    IconButton(
                        onClick = { soloMode = !soloMode },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (soloMode) Color(0x33FFFFFF) else Color.Transparent)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Modo solo tarjetas",
                            tint = if (soloMode) Color(0xFFFDE047) else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Configuración",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (!soloMode) {
                    // Progress card integrated directly inside the header band
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Progreso de Colección",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$ownedCount de $totalCount ($pct%)",
                                    color = palette.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { if (totalCount > 0) ownedCount.toFloat() / totalCount.toFloat() else 0f },
                                color = palette.success,
                                trackColor = palette.surfaceAlt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // Backup reminder banner
            if (!soloMode && showBackupBanner) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x1AF59E0B),
                    border = BorderStroke(1.dp, Color(0x59B45309)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Hace tiempo que no guardas una copia de seguridad.",
                            color = palette.amberText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = onQuickExport,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Guardar respaldo", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = onSnoozeBackup,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Más tarde", color = palette.textSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            if (!soloMode) {
                // Flush 1-row 4-Tab bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AlbumTab.entries.forEach { t ->
                            val active = tab == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .background(if (active) palette.primarySoft else Color.Transparent)
                                    .clickable { tab = t },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Text(text = t.icon, fontSize = 12.sp, lineHeight = 13.sp)
                                    Text(
                                        text = t.label,
                                        color = if (active) palette.primary else palette.textSecondary,
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .background(palette.primary)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = palette.border)
                }

                // Compact Search + inline Filter toolbar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceAlt,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (search.isEmpty()) {
                                    Text(
                                        text = "Buscar tarjeta...",
                                        color = palette.textMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                BasicTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = palette.textPrimary,
                                        fontSize = 12.sp
                                    ),
                                    cursorBrush = SolidColor(palette.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (search.isNotEmpty()) {
                                IconButton(
                                    onClick = { search = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Limpiar",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Orden:",
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    onClick = { showSortMenu = true },
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = sortOrder.label,
                                            color = palette.textPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    modifier = Modifier.background(palette.surface)
                                ) {
                                    SortOrder.entries.forEach { o ->
                                        DropdownMenuItem(
                                            text = { Text(o.label, color = palette.textPrimary, fontSize = 13.sp) },
                                            onClick = {
                                                showSortMenu = false
                                                onSortChange(o)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Categoría:",
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    onClick = { showCategoryMenu = true },
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = categoryLabel,
                                            color = palette.textPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showCategoryMenu,
                                    onDismissRequest = { showCategoryMenu = false },
                                    modifier = Modifier.background(palette.surface)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Todos", color = palette.textPrimary, fontSize = 13.sp) },
                                        onClick = {
                                            showCategoryMenu = false
                                            category = "Todos"
                                        }
                                    )
                                    CATEGORIES.forEach { c ->
                                        DropdownMenuItem(
                                            text = { Text(c.plural, color = c.color, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                            onClick = {
                                                showCategoryMenu = false
                                                category = c.key
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.border)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    top = 10.dp,
                    bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                // Content area
                when {
                    loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cargando tu álbum…", color = palette.textSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                    visibleCards.isEmpty() -> {
                        item(key = "empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when {
                                            cards.isEmpty() -> "Tu álbum está listo"
                                            search.isNotBlank() -> "Sin resultados para tu búsqueda"
                                            tab == AlbumTab.COLECCION -> "Aún no tienes tarjetas obtenidas"
                                            tab == AlbumTab.REPETIDAS -> "No tienes tarjetas repetidas"
                                            else -> "No hay tarjetas en esta vista"
                                        },
                                        color = palette.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = if (cards.isEmpty())
                                            "Carga tu archivo de respaldo .json de siempre o agrega tu primera tarjeta bip! para empezar."
                                        else
                                            "Prueba cambiando el filtro o limpiando el buscador.",
                                        color = palette.textSecondary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    if (cards.isEmpty()) {
                                        Spacer(Modifier.height(18.dp))
                                        Button(
                                            onClick = onQuickImport,
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Upload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Importar mi respaldo .json", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = onAddCard,
                                            border = BorderStroke(1.dp, palette.border),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Agregar primera tarjeta", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    sortOrder == SortOrder.ANIOS_CARPETAS && !soloMode -> {
                        items(yearGroups, key = { "year_${it.key}" }) { (year, list) ->
                            val open = expandedYears[year] == true
                            val ownedYear = list.count { it.tengo }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surface,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .clickable { expandedYears[year] = !open }
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (open) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
                                                contentDescription = null,
                                                tint = palette.textSecondary
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = year,
                                                color = palette.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "$ownedYear/${list.size}",
                                            color = palette.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (open) {
                                        HorizontalDivider(color = palette.border)
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val rows = list.chunked(2)
                                            rows.forEach { rowItems ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    rowItems.forEach { card ->
                                                        Box(modifier = Modifier.weight(1f)) {
                                                            CardGridItem(
                                                                card = card,
                                                                imageStore = imageStore,
                                                                isRepeatsTab = tab == AlbumTab.REPETIDAS,
                                                                soloMode = false,
                                                                onOpen = {
                                                                    if (tab == AlbumTab.REPETIDAS) onOpenRepeatCard(card) else onOpenCard(card)
                                                                }
                                                            )
                                                        }
                                                    }
                                                    if (rowItems.size == 1) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val rows = visibleCards.chunked(columns)
                        items(
                            items = rows,
                            key = { row -> row.joinToString("_") { it.id } },
                            contentType = { "card_row" }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (soloMode) 8.dp else 10.dp)
                            ) {
                                rowItems.forEach { card ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        CardGridItem(
                                            card = card,
                                            imageStore = imageStore,
                                            isRepeatsTab = tab == AlbumTab.REPETIDAS,
                                            soloMode = soloMode,
                                            onOpen = {
                                                if (tab == AlbumTab.REPETIDAS) onOpenRepeatCard(card) else onOpenCard(card)
                                            }
                                        )
                                    }
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!soloMode) {
            FloatingActionButton(
                onClick = onAddCard,
                containerColor = if (palette.isDark) Color(0xFFFACC15) else palette.primary,
                contentColor = if (palette.isDark) Color(0xFF0A0A0A) else Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = 16.dp)
                    .size(52.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Agregar tarjeta", modifier = Modifier.size(26.dp))
            }
        }
    }
}
