package com.tarotcultural.ui.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarotcultural.ui.cabala.LocalCabala
import com.tarotcultural.ui.iconography.CardImage
import com.tarotcultural.ui.iconography.LocalIconography
import com.tarotcultural.ui.theme.Arcan
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Las cuatro salas de la portada. Cada palo presta su emblema (los ases de un Minchiate
 * de Florencia) y un material. El reparto de palos y salas es de ArcanApp, no una
 * tradición histórica: lo dice assets/legal/creditos.md.
 */
internal enum class Hall(
    val suit: String,
    val title: String,
    val texture: String,
    /** Color medio de la textura: se ve mientras carga. */
    val base: Color,
    val emblem: String,
    val emblemHeight: Dp,
    /** Cuánto sobresale por encima de la banda. */
    val emblemRise: Dp,
    val emblemAtEnd: Boolean
) {
    COINS("Oros", "La colección", "oro", Color(0xFFCB993F), "oros", 156.dp, 14.dp, true),
    CUPS("Copas", "Las tradiciones", "ceramica", Color(0xFF1B6A60), "copa", 172.dp, 22.dp, false),
    SWORDS("Espadas", "Leer las imágenes", "acero", Color(0xFF3B5688), "espada", 180.dp, 28.dp, true),
    WANDS("Bastos", "El taller", "madera", Color(0xFFB8895C), "basto", 180.dp, 28.dp, false)
}

/** Una entrada de la portada. [art] se dibuja en un recuadro de alto fijo. */
internal class HallTile(
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
    val art: @Composable BoxScope.() -> Unit
)

/**
 * Cuántos recuadros caben por fila. Cada uno necesita unos 92 dp de texto con la letra
 * normal, y más cuanto más grande sea la letra; si no caben dos, van en lista.
 */
internal fun hallColumns(tiles: Int, contentWidthDp: Float, fontScale: Float): Int {
    val needed = 92f * fontScale.coerceAtLeast(1f)
    val fit = ((contentWidthDp + TILE_GAP) / (needed + TILE_GAP)).toInt()
    // Dos y uno se vería como un hueco: o caben todos, o van en lista.
    return if (fit >= tiles) tiles else 1
}

private const val TILE_GAP = 12f

@Composable
internal fun SuitHall(hall: Hall, tiles: List<HallTile>, contentWidth: Dp) {
    HallBanner(hall)
    val columns = hallColumns(tiles.size, contentWidth.value, LocalDensity.current.fontScale)
    val frame = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 34.dp).fillMaxWidth()
    if (columns > 1) {
        Row(frame, horizontalArrangement = Arrangement.spacedBy(TILE_GAP.dp)) {
            tiles.forEach { TileView(it, Modifier.weight(1f)) }
        }
    } else {
        Column(frame, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            tiles.forEach { TileView(it, Modifier.fillMaxWidth()) }
        }
    }
}

/** Banda de material con el emblema del palo y una cartela de papel, como el frente de un cajón. */
@Composable
internal fun HallBanner(hall: Hall, title: String = hall.title) {
    Box(Modifier.fillMaxWidth().heightIn(min = 136.dp)) {
        Box(Modifier.matchParentSize().clipToBounds().background(hall.base)) {
            ArtImage("portada/${hall.texture}", Modifier.fillMaxSize(), ContentScale.Crop)
        }
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(2.dp).background(Arcan.Ink))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(Arcan.Ink))
        // El emblema sobresale por arriba de la banda. Va antes que la cartela: con letra
        // grande es el texto el que queda encima.
        val emblemSide = if (hall.emblemAtEnd) Alignment.TopEnd else Alignment.TopStart
        Box(
            Modifier.matchParentSize().padding(horizontal = 22.dp)
                .wrapContentSize(emblemSide, unbounded = true).offset(y = -hall.emblemRise)
        ) {
            val path = "taller/${hall.emblem}"
            ArtImage(path, Modifier.height(hall.emblemHeight).offset(y = 3.dp), ContentScale.Fit, ColorFilter.tint(Color(0x66140C04)))
            ArtImage(path, Modifier.height(hall.emblemHeight), ContentScale.Fit)
        }
        Column(
            Modifier.align(if (hall.emblemAtEnd) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .background(Arcan.Card).border(1.dp, Arcan.Ink).padding(4.dp).border(1.dp, Arcan.Ink)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) { heading() }
        ) {
            Text(hall.suit, style = MaterialTheme.typography.labelMedium, color = Arcan.InkSoft)
            Text(title, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun TileView(tile: HallTile, modifier: Modifier) {
    Column(modifier.clickable(role = Role.Button, onClick = tile.onClick)) {
        Box(
            Modifier.fillMaxWidth().height(150.dp).clipToBounds().background(Arcan.PaperHigh).border(1.dp, Arcan.RuleStrong),
            contentAlignment = Alignment.Center,
            content = tile.art
        )
        Text(tile.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 9.dp))
        Text(tile.subtitle, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 2.dp))
    }
}

// ── Lo que se ve dentro de cada recuadro ─────────────────────────────────────

/** Una carta de un mazo histórico; si el paquete no trae su imagen, no se dibuja nada. */
@Composable
private fun DeckCard(deckId: String, cardId: String, modifier: Modifier) {
    val iconography = LocalIconography.current ?: return
    val deck = iconography.decks[deckId] ?: return
    val entry = iconography.entry(deckId, cardId) ?: return
    CardImage(entry, deck, modifier)
}

/** Tres cartas en abanico. */
@Composable
internal fun BoxScope.FanArt() {
    DeckCard("minchiate-florence", "ace_of_cups", Modifier.offset(x = (-42).dp, y = 8.dp).rotate(-9f).width(70.dp))
    DeckCard("sola-busca", "ace_of_swords", Modifier.offset(x = 42.dp, y = 8.dp).rotate(9f).width(70.dp))
    DeckCard("vieville", "the_sun", Modifier.width(74.dp))
}

/** Tres mazos en fila, del más antiguo al más reciente. */
@Composable
internal fun BoxScope.DecksArt() {
    Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        DeckCard("cary-yale", "king_of_swords", Modifier.weight(1f, fill = false).width(60.dp))
        DeckCard("dodal", "the_star", Modifier.weight(1f, fill = false).width(60.dp))
        DeckCard("minchiate-florence", "ace_of_cups", Modifier.weight(1f, fill = false).width(60.dp))
    }
}

/** Un recorte del taller, entero dentro del recuadro. */
@Composable
internal fun BoxScope.PieceArt(piece: String) {
    ArtImage("taller/$piece", Modifier.fillMaxSize().padding(5.dp), ContentScale.Fit)
}

/** Tres recortes, como en la mesa del taller. */
@Composable
internal fun BoxScope.WorkshopArt() {
    Row(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
    ) {
        for (piece in listOf("sol", "leon_moneda", "unicornio")) {
            ArtImage("taller/$piece", Modifier.weight(1f).fillMaxSize(), ContentScale.Fit)
        }
    }
}

/** El Árbol de la Vida en pequeño, con las posiciones y los senderos del capítulo de cábala. */
@Composable
internal fun BoxScope.TreeArt() {
    val layer = LocalCabala.current ?: return
    Canvas(Modifier.width(92.dp).height(140.dp)) {
        val stroke = 1.3.dp.toPx()
        fun at(x: Float, y: Float) = Offset(x * size.width, y * size.height)
        layer.paths.forEach { p ->
            val a = layer.sefira(p.from) ?: return@forEach
            val b = layer.sefira(p.to) ?: return@forEach
            drawLine(Arcan.Ink, at(a.x, a.y), at(b.x, b.y), stroke)
        }
        layer.sefirot.forEach { s -> node(at(s.x, s.y), 6.5.dp.toPx(), SEFIRA_COLORS[(s.number - 1) % SEFIRA_COLORS.size], stroke) }
    }
}

/** Una carta y sus vínculos: línea continua y discontinua, como en La red. */
@Composable
internal fun BoxScope.NetworkArt() {
    Canvas(Modifier.width(300.dp).height(150.dp)) {
        val stroke = 1.6.dp.toPx()
        val center = Offset(size.width / 2, size.height / 2)
        val points = NET_POINTS.map { (x, y) -> Offset(x * size.width, y * size.height) }
        listOf(0 to 2, 2 to 4, 1 to 3, 3 to 5).forEach { (a, b) -> drawLine(Arcan.RuleStrong, points[a], points[b], stroke / 2) }
        points.forEachIndexed { i, p ->
            val dashed = if (i % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null
            drawLine(NET_LINES[i % NET_LINES.size], center, p, stroke, pathEffect = dashed)
        }
        points.forEachIndexed { i, p -> node(p, 8.5.dp.toPx(), NET_NODES[i], 1.3.dp.toPx()) }
    }
    DeckCard("dodal", "the_moon", Modifier.width(44.dp))
}

private fun DrawScope.node(center: Offset, radius: Float, fill: Color, stroke: Float) {
    drawCircle(fill, radius, center)
    drawCircle(Arcan.Ink, radius, center, style = Stroke(stroke))
}

/** La cruz celta en pequeño: naipes vistos por el dorso. */
@Composable
internal fun BoxScope.SpreadArt(positions: List<Pair<Offset, Boolean>>) {
    Canvas(Modifier.width(150.dp).height(140.dp)) {
        val card = Size(19.dp.toPx(), 30.dp.toPx())
        val inset = 2.8.dp.toPx()
        positions.forEach { (at, crossing) ->
            val center = Offset(at.x * size.width, at.y * size.height)
            rotate(if (crossing) 90f else 0f, center) {
                val corner = center - Offset(card.width / 2, card.height / 2)
                drawRect(if (crossing) Arcan.Vermilion else Arcan.Blue, corner, card)
                drawRect(Arcan.Ink, corner, card, style = Stroke(1.2.dp.toPx()))
                drawRect(Arcan.Paper, corner + Offset(inset, inset), Size(card.width - 2 * inset, card.height - 2 * inset), style = Stroke(0.9.dp.toPx()))
            }
        }
    }
}

private val SEFIRA_COLORS = listOf(
    Arcan.Card, Arcan.OnDarkMuted, Arcan.Ink, Arcan.Blue, Arcan.Vermilion,
    Arcan.Ochre, Arcan.Faience, Color(0xFFC46A2B), Arcan.LensGoldenInk, Arcan.OchreDim
)
private val NET_POINTS = listOf(0.10f to 0.24f, 0.90f to 0.20f, 0.30f to 0.14f, 0.72f to 0.84f, 0.17f to 0.78f, 0.92f to 0.66f)
private val NET_LINES = listOf(Arcan.Vermilion, Arcan.Blue, Arcan.Faience)
private val NET_NODES = listOf(Arcan.Ochre, Arcan.Card, Arcan.Blue, Arcan.Flesh, Arcan.Vermilion, Arcan.Faience)

// ── Imágenes de la portada ───────────────────────────────────────────────────

/** Imagen decorativa de assets: el texto de al lado ya dice lo mismo. */
@Composable
private fun ArtImage(path: String, modifier: Modifier, scale: ContentScale, filter: ColorFilter? = null) {
    val assets = LocalContext.current.assets
    // Lo ya leído se pinta en el primer cuadro: al volver a la portada no parpadea.
    var bitmap by remember(path) { mutableStateOf(HomeArt.cached(path)) }
    LaunchedEffect(path) {
        if (bitmap == null) bitmap = withContext(Dispatchers.IO) { HomeArt.load(path) { assets.open(it) } }
    }
    bitmap?.let { b ->
        val image = remember(b) { b.asImageBitmap() }
        Image(image, contentDescription = null, modifier = modifier, contentScale = scale, colorFilter = filter)
    }
}

private object HomeArt {
    /** Cuatro texturas de 1200 × 500 (2,3 MB cada una) y nueve recortes caben enteros. */
    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    fun cached(path: String): Bitmap? = cache.get(path)

    @Synchronized
    fun load(path: String, open: (String) -> java.io.InputStream): Bitmap? = cache.get(path) ?: try {
        open("$path.webp").use { BitmapFactory.decodeStream(it) }?.also { cache.put(path, it) }
    } catch (e: IOException) {
        Log.w("HomeArt", "falta $path", e)
        null
    }
}
