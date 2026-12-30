package uk.sotsog.werschreibt.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uk.sotsog.werschreibt.domain.GameSession
import uk.sotsog.werschreibt.domain.Player
import uk.sotsog.werschreibt.domain.SchafkopfEngine
import uk.sotsog.werschreibt.domain.formatAmount
import uk.sotsog.werschreibt.ui.theme.LocalAppDarkTheme
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val MIN_ZOOM = 4
private const val MAX_ZOOM = 18

private object FastMapTileLoader {
    private val memoryCache = object : LinkedHashMap<String, ImageBitmap>(120, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 120
    }

    fun getFromMemory(style: String, z: Int, x: Int, y: Int): ImageBitmap? = synchronized(memoryCache) {
        memoryCache["$style/$z/$x/$y"]
    }

    suspend fun loadTile(context: Context, style: String, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "$style/$z/$x/$y"
        getFromMemory(style, z, x, y)?.let { return it }

        return withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "map_tiles/$style/$z/$x")
            val tileFile = File(cacheDir, "$y.png")

            val bytes: ByteArray? = if (tileFile.exists() && tileFile.length() > 0) {
                runCatching { tileFile.readBytes() }.getOrNull()
            } else {
                // Minimalistische, sehr kleine & CDN-gecachte CARTO-Positron-Kacheln (sofortiges Laden)
                val subdomain = listOf("a", "b", "c", "d")[((x + y) and 3)]
                val primaryUrl = "https://$subdomain.basemaps.cartocdn.com/$style/$z/$x/$y.png"
                val fallbackUrl = "https://tile.openstreetmap.org/$z/$x/$y.png"

                fetchTileBytes(primaryUrl) ?: fetchTileBytes(fallbackUrl)
            }?.also { data ->
                if (!tileFile.exists()) {
                    cacheDir.mkdirs()
                    runCatching { tileFile.writeBytes(data) }
                }
            }

            if (bytes != null) {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                if (bmp != null) {
                    synchronized(memoryCache) { memoryCache[key] = bmp }
                }
                bmp
            } else {
                null
            }
        }
    }

    private fun fetchTileBytes(urlStr: String): ByteArray? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("User-Agent", "WerSchreibtApp/1.5 (Android Schafkopf Scorekeeper)")
        }
        try {
            if (conn.responseCode in 200..299) conn.inputStream.readBytes() else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

private fun lonToWorldX(lon: Double, zoom: Int, tilePx: Int): Double {
    val n = 2.0.pow(zoom)
    return ((lon + 180.0) / 360.0) * n * tilePx
}

private fun latToWorldY(lat: Double, zoom: Int, tilePx: Int): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    val n = 2.0.pow(zoom)
    return ((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0) * n * tilePx
}

private fun worldXToLon(worldX: Double, zoom: Int, tilePx: Int): Double {
    val n = 2.0.pow(zoom)
    return (worldX / (n * tilePx)) * 360.0 - 180.0
}

private fun worldYToLat(worldY: Double, zoom: Int, tilePx: Int): Double {
    val n = 2.0.pow(zoom)
    val mercN = PI - 2.0 * PI * (worldY / (n * tilePx))
    return Math.toDegrees(atan(sinh(mercN)))
}

/**
 * Schnelle, minimalistische Kartenansicht aller Spiele mit hinterlegtem Ort.
 * Skaliert Kacheln sauber auf Display-DPI (nur ca. 6-9 Kacheln statt 40+ auf High-DPI-Handys)
 * und lädt alle sichtbaren Kacheln parallel aus einem schnellen CDN + lokalem Disk-Cache.
 */
@Composable
fun SessionsMapView(
    sessions: List<GameSession>,
    playerMap: Map<String, Player>,
    onOpenSession: (GameSession) -> Unit,
    onOpenStats: (GameSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = LocalAppDarkTheme.current
    val mapStyle = if (isDark) "dark_all" else "light_all"
    // 256 dp pro Kachel -> auf High-DPI-Displays (wie S26 Ultra) nur 6-9 statt ~45 Kacheln nötig!
    val tilePx = remember(density) { with(density) { 256.dp.roundToPx() }.coerceAtLeast(256) }

    val locatedSessions = remember(sessions) { sessions.filter { it.location != null } }

    var centerLat by remember { mutableDoubleStateOf(48.137154) }
    var centerLon by remember { mutableDoubleStateOf(11.576124) }
    var zoom by remember { mutableIntStateOf(7) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedSessionId by remember { mutableStateOf<String?>(null) }

    fun fitToMarkers() {
        if (locatedSessions.isEmpty()) {
            centerLat = 48.137154
            centerLon = 11.576124
            zoom = 7
            return
        }
        val lats = locatedSessions.map { it.location!!.latitude }
        val lons = locatedSessions.map { it.location!!.longitude }
        val minLat = lats.min()
        val maxLat = lats.max()
        val minLon = lons.min()
        val maxLon = lons.max()
        centerLat = (minLat + maxLat) / 2.0
        centerLon = (minLon + maxLon) / 2.0

        val spanLat = (maxLat - minLat).coerceAtLeast(0.005)
        val spanLon = (maxLon - minLon).coerceAtLeast(0.005)
        zoom = if (locatedSessions.size == 1) {
            12
        } else {
            val maxSpan = max(spanLat, spanLon)
            when {
                maxSpan > 10.0 -> 5
                maxSpan > 5.0 -> 6
                maxSpan > 2.5 -> 7
                maxSpan > 1.2 -> 8
                maxSpan > 0.6 -> 9
                maxSpan > 0.3 -> 10
                maxSpan > 0.15 -> 11
                maxSpan > 0.05 -> 12
                else -> 13
            }
        }
    }

    LaunchedEffect(locatedSessions) {
        fitToMarkers()
    }

    if (locatedSessions.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Noch keine Spiele mit Ort",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Gib beim Anlegen eines neuen Spiels über die Geosuche einen Ort an — dann erscheinen alle Spielorte hier auf der Karte.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val tileBitmaps = remember(mapStyle) { mutableStateMapOf<String, ImageBitmap>() }
    val centerWorldX = lonToWorldX(centerLon, zoom, tilePx)
    val centerWorldY = latToWorldY(centerLat, zoom, tilePx)
    val maxTileIndex = (1 shl zoom) - 1

    val visibleTiles = remember(centerWorldX, centerWorldY, zoom, viewportSize, tilePx) {
        if (viewportSize.width == 0 || viewportSize.height == 0) {
            emptyList()
        } else {
            val leftWorld = centerWorldX - viewportSize.width / 2.0
            val rightWorld = centerWorldX + viewportSize.width / 2.0
            val topWorld = centerWorldY - viewportSize.height / 2.0
            val bottomWorld = centerWorldY + viewportSize.height / 2.0

            val minTx = floor(leftWorld / tilePx).toInt()
            val maxTx = ceil(rightWorld / tilePx).toInt()
            val minTy = floor(topWorld / tilePx).toInt().coerceAtLeast(0)
            val maxTy = ceil(bottomWorld / tilePx).toInt().coerceAtMost(maxTileIndex)

            buildList {
                for (tx in minTx..maxTx) {
                    val wrappedX = ((tx % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
                    for (ty in minTy..maxTy) {
                        add(Triple(zoom, wrappedX, ty) to tx)
                    }
                }
            }
        }
    }

    // Alle sichtbaren Kacheln PARALLEL laden (instantan!)
    LaunchedEffect(visibleTiles, mapStyle) {
        for ((tileCoord, _) in visibleTiles) {
            val (tz, tx, ty) = tileCoord
            val key = "$mapStyle/$tz/$tx/$ty"
            if (key !in tileBitmaps) {
                val cached = FastMapTileLoader.getFromMemory(mapStyle, tz, tx, ty)
                if (cached != null) {
                    tileBitmaps[key] = cached
                } else {
                    launch {
                        val loaded = FastMapTileLoader.loadTile(context, mapStyle, tz, tx, ty)
                        if (loaded != null) {
                            tileBitmaps[key] = loaded
                        }
                    }
                }
            }
        }
    }

    val selectedSession = remember(selectedSessionId, locatedSessions) {
        selectedSessionId?.let { id -> locatedSessions.firstOrNull { it.id == id } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(if (isDark) Color(0xFF1E2226) else Color(0xFFE9ECEF))
            .onSizeChanged { viewportSize = it }
            .pointerInput(zoom, tilePx) {
                var zoomAccum = 1f
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val newWorldX = lonToWorldX(centerLon, zoom, tilePx) - pan.x
                    val newWorldY = latToWorldY(centerLat, zoom, tilePx) - pan.y
                    centerLon = worldXToLon(newWorldX, zoom, tilePx).coerceIn(-180.0, 180.0)
                    centerLat = worldYToLat(newWorldY, zoom, tilePx).coerceIn(-85.0, 85.0)

                    zoomAccum *= gestureZoom
                    if (zoomAccum >= 1.35f && zoom < MAX_ZOOM) {
                        zoom += 1
                        zoomAccum = 1f
                    } else if (zoomAccum <= 0.72f && zoom > MIN_ZOOM) {
                        zoom -= 1
                        zoomAccum = 1f
                    }
                }
            }
    ) {
        // Kacheln zeichnen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfW = size.width / 2.0
            val halfH = size.height / 2.0
            for ((tileCoord, rawTx) in visibleTiles) {
                val (tz, tx, ty) = tileCoord
                val key = "$mapStyle/$tz/$tx/$ty"
                val bmp = tileBitmaps[key] ?: continue
                val screenX = (rawTx * tilePx - centerWorldX + halfW).roundToInt()
                val screenY = (ty * tilePx - centerWorldY + halfH).roundToInt()
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(screenX, screenY),
                    dstSize = IntSize(tilePx + 1, tilePx + 1)
                )
            }
        }

        // Spiel-Pins zeichnen
        if (viewportSize.width > 0 && viewportSize.height > 0) {
            val pinHalfWidthPx = with(density) { 18.dp.roundToPx() }
            val pinHeightPx = with(density) { 36.dp.roundToPx() }

            locatedSessions.forEach { session ->
                val loc = session.location ?: return@forEach
                val sx = (lonToWorldX(loc.longitude, zoom, tilePx) - centerWorldX + viewportSize.width / 2.0).roundToInt()
                val sy = (latToWorldY(loc.latitude, zoom, tilePx) - centerWorldY + viewportSize.height / 2.0).roundToInt()
                if (sx in -64..(viewportSize.width + 64) && sy in -64..(viewportSize.height + 64)) {
                    val isSelected = session.id == selectedSessionId
                    Surface(
                        modifier = Modifier
                            .offset { IntOffset(sx - pinHalfWidthPx, sy - pinHeightPx) }
                            .size(36.dp)
                            .clickable { selectedSessionId = session.id },
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        shadowElevation = if (isSelected) 8.dp else 4.dp,
                        border = BorderStroke(2.dp, Color.White)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = session.title,
                                tint = if (isSelected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Info-Badge oben links
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 2.dp
        ) {
            Text(
                text = "${locatedSessions.size} ${if (locatedSessions.size == 1) "Spiel" else "Spiele"} auf der Karte",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Zoom- & Zentrier-Steuerung oben rechts
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { if (zoom < MAX_ZOOM) zoom += 1 },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Add, contentDescription = "Hineinzoomen")
            }
            SmallFloatingActionButton(
                onClick = { if (zoom > MIN_ZOOM) zoom -= 1 },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Herauszoomen")
            }
            SmallFloatingActionButton(
                onClick = { fitToMarkers() },
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Alle Spiele zeigen")
            }
        }

        // Attribution
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = if (selectedSession != null) 186.dp else 8.dp),
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
        ) {
            Text(
                text = "© OpenStreetMap · © CARTO",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        // Ausgewähltes Spiel als Vorschau-Karte unten
        if (selectedSession != null) {
            val derived = remember(selectedSession) { SchafkopfEngine.deriveState(selectedSession) }
            val fmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY) }
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedSession.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedSession.location?.name.orEmpty()} · ${fmt.format(Date(selectedSession.createdAtEpochMillis))} · ${selectedSession.rounds.size} Runden",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { selectedSessionId = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Schließen")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        selectedSession.playerIds.forEachIndexed { idx, id ->
                            val name = playerMap[id]?.name ?: "S${idx + 1}"
                            val score = derived.scores.getOrElse(idx) { 0 }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    formatAmount(score, selectedSession.ruleSet.displayUnit, showPlusSign = true),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { onOpenStats(selectedSession) }) {
                            Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Statistik")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { onOpenSession(selectedSession) }) {
                            Text("Öffnen")
                        }
                    }
                }
            }
        }
    }
}
