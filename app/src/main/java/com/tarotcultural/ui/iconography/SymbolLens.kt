package com.tarotcultural.ui.iconography

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tarotcultural.domain.iconography.CardLens
import com.tarotcultural.domain.iconography.DeckInfo
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.domain.iconography.LensKind
import com.tarotcultural.domain.iconography.LensSpot
import com.tarotcultural.domain.iconography.MotifHit
import com.tarotcultural.domain.iconography.lensFrame
import com.tarotcultural.domain.iconography.tourDwellMillis
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.home.breakAfterHyphens
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.PlexMono
import com.tarotcultural.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

/** Cuántas veces amplía la lupa. */
private const val ZOOM = 2.6f

/** Selecciones especiales: la nube muestra la carta entera o su título en la Golden Dawn. */
private const val OVERALL = -2
private const val GOLDEN = -3
private const val NONE = -1

/** Color de la marca (sobre el cuarto oscuro) y de la etiqueta (sobre la nube de papel). */
internal fun LensKind.mark(): Color = when (this) {
    LensKind.SOURCE -> Arcan.Ochre
    LensKind.SEEN -> Arcan.OnDarkMuted
    LensKind.COMPARISON -> Arcan.LensCompare
}

private fun LensKind.ink(): Color = when (this) {
    LensKind.SOURCE -> Arcan.LensSourceInk
    LensKind.SEEN -> Arcan.InkMuted
    LensKind.COMPARISON -> Arcan.LensCompareInk
}

/** Etiqueta de la nube: de dónde sale lo que dice. */
internal fun kindLabel(kind: LensKind, source: String): String = when (kind) {
    LensKind.SOURCE -> if (source.startsWith("Waite")) "Según Waite" else "Según la fuente"
    LensKind.SEEN -> "Se ve · Waite no lo comenta"
    LensKind.COMPARISON -> "Comparación"
}

/** Nombre de la leyenda. */
private fun LensKind.legend(): String = when (this) {
    LensKind.SOURCE -> "Waite"
    LensKind.SEEN -> "Se ve"
    LensKind.COMPARISON -> "Otro mazo"
}

/**
 * La carta a pantalla completa con un número sobre cada símbolo, como la
 * cartela de un museo. Al tocar uno, la imagen se acerca a ese detalle y una
 * nube cuenta qué es, de dónde sale lo que dice (el color de la marca) y en
 * qué otras cartas aparece. Abajo: recorrido guiado, la carta en conjunto, su
 * título en la Golden Dawn y la comparación con un mazo anterior.
 *
 * Es una capa para poner sobre la ficha. Atrás deshace un paso: la
 * comparación, el símbolo, la carta a la que se saltó y, al final, la lupa.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SymbolLensOverlay(
    cardId: String,
    deckId: String,
    iconography: Iconography,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    // Cartas visitadas saltando por motivos: Atrás vuelve a la anterior.
    var trail by rememberSaveable(cardId) { mutableStateOf(listOf(cardId)) }
    val current = trail.last()
    val deck = iconography.decks[deckId]
    val lens = iconography.lens(deckId, current)
    val entry = iconography.entry(deckId, current)
    var selected by rememberSaveable(cardId) { mutableIntStateOf(NONE) }
    var comparing by rememberSaveable(cardId) { mutableStateOf(false) }
    var touring by remember(cardId) { mutableStateOf(false) }

    var bitmap by remember(entry?.image) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(entry?.image) {
        val thumb = entry?.image ?: return@LaunchedEffect
        // La lupa amplía: primero la versión grande (img/<mazo>/lupa/), si viene empaquetada.
        bitmap = loadBitmap(context, lensImagePath(thumb)) ?: loadBitmap(context, thumb)
    }

    BackHandler {
        when {
            comparing -> comparing = false
            selected != NONE -> { touring = false; selected = NONE }
            trail.size > 1 -> { trail = trail.dropLast(1); selected = NONE }
            else -> onDismiss()
        }
    }
    // Fondo oscuro: íconos claros en la barra de estado mientras dure la lupa.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val antes = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (antes != null) controller.isAppearanceLightStatusBars = antes }
    }
    if (deck == null || lens == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val n = lens.spots.size
    val cardName = TarotCatalog.byId(current)?.canonicalName ?: current

    // Recorrido guiado: cada símbolo el tiempo de leerlo; al final, la carta entera.
    LaunchedEffect(touring, selected, current) {
        if (!touring) return@LaunchedEffect
        val s = lens.spots.getOrNull(selected) ?: run { touring = false; return@LaunchedEffect }
        delay(tourDwellMillis(s.text))
        if (selected < n - 1) selected += 1 else { touring = false; selected = NONE }
    }
    val select: (Int) -> Unit = { touring = false; selected = it }
    val jump: (MotifHit) -> Unit = { hit ->
        touring = false
        comparing = false
        trail = trail + hit.cardId
        selected = hit.spotIndex
    }

    val compareDeck = lens.compare?.let { iconography.decks[it.deckId] }
    val compareEntry = lens.compare?.let { iconography.entry(it.deckId, current) }

    Column(
        Modifier.fillMaxSize().background(Arcan.Darkroom)
            // La capa tapa la ficha: ningún toque debe pasar a lo de abajo.
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding()
    ) {
        // Cartela: título, mazo, lugar y fecha, autoría.
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(top = 6.dp)) {
                Text(cardName, fontFamily = Cormorant, style = MaterialTheme.typography.headlineSmall, color = Arcan.OnDark)
                Text(
                    "${deck.name} · ${deck.place}, ${deck.date}".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Arcan.Ochre
                )
                Text(deck.maker, style = MaterialTheme.typography.bodySmall, color = Arcan.OnDarkMuted)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar la lupa", tint = Arcan.OnDark)
            }
        }
        if (trail.size > 1) {
            val previous = TarotCatalog.byId(trail[trail.size - 2])?.canonicalName ?: trail[trail.size - 2]
            Text(
                "‹ Volver a $previous",
                style = MaterialTheme.typography.labelLarge,
                color = Arcan.Ochre,
                modifier = Modifier.padding(start = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { trail = trail.dropLast(1); selected = NONE; comparing = false }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            )
        }

        if (comparing && lens.compare != null && compareDeck != null) {
            Text(
                lens.compare.note,
                style = MaterialTheme.typography.bodySmall,
                color = Arcan.OnDarkMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        } else {
            Legend(lens, n, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }

        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val b = bitmap
            val ratio = if (b != null) b.width.toFloat() / b.height else 0.583f
            val cardW = min(maxWidth.value, maxHeight.value * ratio).dp
            val cardH = (cardW.value / ratio).dp
            if (comparing && compareDeck != null && compareEntry != null) {
                ComparePanel(b, deck, compareEntry.image, compareDeck, cardW, cardH, cardName)
            } else {
                LensCard(
                    bitmap = b,
                    lens = lens,
                    selected = selected,
                    onSelect = select,
                    width = cardW.value,
                    height = cardH.value,
                    cardName = cardName,
                    hits = { s -> s.motif?.let { iconography.motifHits(deckId, it, current) }.orEmpty() },
                    motifName = { iconography.motifName(it) },
                    onJump = jump
                )
            }
        }

        // Acciones: recorrido, carta en conjunto, Golden Dawn, comparación.
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 4.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (comparing) {
                LensChip("‹ Volver a la lupa", Arcan.OnDark, active = false) { comparing = false }
            } else {
                LensChip(if (touring) "❚❚ Pausar" else "▶ Recorrido", Arcan.OnDark, active = touring) {
                    if (touring) {
                        touring = false
                    } else {
                        selected = if (selected in 0 until n) selected else 0
                        touring = true
                    }
                }
                if (lens.overall != null) {
                    LensChip("En conjunto", Arcan.Ochre, active = selected == OVERALL) {
                        select(if (selected == OVERALL) NONE else OVERALL)
                    }
                }
                if (lens.goldenDawn != null) {
                    LensChip("Golden Dawn", Arcan.LensGolden, active = selected == GOLDEN) {
                        select(if (selected == GOLDEN) NONE else GOLDEN)
                    }
                }
                if (compareDeck != null && compareEntry != null) {
                    LensChip("Comparar con ${compareDeck.name}", Arcan.LensCompare, active = false) {
                        touring = false
                        selected = NONE
                        comparing = true
                    }
                }
            }
        }
    }
}

/** Leyenda de colores: solo los tipos que la carta usa. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(lens: CardLens, n: Int, modifier: Modifier = Modifier) {
    val kinds = LensKind.entries.filter { k -> lens.spots.any { it.kind == k } }
    FlowRow(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            "$n símbolos",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.OnDarkMuted,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        kinds.forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterVertically)) {
                SpotRing(k, Modifier.size(12.dp), stroke = 2.dp)
                Spacer(Modifier.width(5.dp))
                Text(k.legend(), style = MaterialTheme.typography.bodySmall, color = Arcan.OnDarkMuted)
            }
        }
    }
}

/** Aro de una marca: lleno para la fuente, discontinuo para lo que solo se ve. */
@Composable
private fun SpotRing(kind: LensKind, modifier: Modifier, stroke: Dp = 2.dp, fill: Color = Color.Transparent) {
    Canvas(modifier) {
        val w = stroke.toPx()
        val r = size.minDimension / 2f - w / 2f
        if (fill != Color.Transparent) drawCircle(fill, size.minDimension / 2f)
        val effect = if (kind == LensKind.SEEN) PathEffect.dashPathEffect(floatArrayOf(w * 1.6f, w * 1.2f)) else null
        drawCircle(kind.mark(), r, style = Stroke(w, pathEffect = effect))
    }
}

@Composable
private fun LensChip(text: String, color: Color, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) Arcan.Darkroom else color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .background(if (active) color else Color.Transparent, RoundedCornerShape(20.dp))
                .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/** Lo que enseña la nube: un símbolo, la carta entera o su título en la Golden Dawn. */
private data class Bubble(
    val tag: String,
    val title: String,
    val text: String,
    val quote: String,
    val source: String,
    val label: String,
    val labelColor: Color,
    val isSpot: Boolean,
    val motif: String? = null,
    val hits: List<MotifHit> = emptyList()
)

@Composable
private fun LensCard(
    bitmap: ImageBitmap?,
    lens: CardLens,
    selected: Int,
    onSelect: (Int) -> Unit,
    width: Float,
    height: Float,
    cardName: String,
    hits: (LensSpot) -> List<MotifHit>,
    motifName: (String) -> String?,
    onJump: (MotifHit) -> Unit
) {
    val density = LocalDensity.current
    val wPx = with(density) { width.dp.toPx() }
    val hPx = with(density) { height.dp.toPx() }
    val n = lens.spots.size
    val spot: LensSpot? = lens.spots.getOrNull(selected)
    // El símbolo va al tercio superior si está arriba en la carta y al inferior
    // si está abajo; la nube se pone en la otra mitad para no taparlo.
    val frame = spot?.let {
        lensFrame(it.x, it.y, ZOOM, wPx, hPx, wPx / 2f, if (it.y < 0.6f) hPx * 0.26f else hPx * 0.76f)
    }
    val bubbleOnTop = frame != null && frame.focusY > hPx / 2f

    val reduced = rememberReducedMotion()
    val spec: AnimationSpec<Float> = if (reduced) snap() else tween(550, easing = FastOutSlowInEasing)
    val scale by animateFloatAsState(if (frame != null) ZOOM else 1f, spec, label = "zoom")
    val tx by animateFloatAsState(frame?.translateX ?: 0f, spec, label = "tx")
    val ty by animateFloatAsState(frame?.translateY ?: 0f, spec, label = "ty")
    val fx by animateFloatAsState(frame?.focusX ?: (wPx / 2f), spec, label = "fx")
    val fy by animateFloatAsState(frame?.focusY ?: (hPx / 2f), spec, label = "fy")
    val dim by animateFloatAsState(if (selected != NONE) 1f else 0f, spec, label = "velo")
    val ring by animateFloatAsState(if (frame != null) 1f else 0f, spec, label = "aro")
    val ringColor = spot?.kind?.mark() ?: Arcan.Ochre
    // La nube ocupa todo el alto libre entre el borde y el aro del zoom (10 dp de
    // margen a cada lado); sin zoom, la mayor parte de la carta.
    val bubbleMax: Dp = with(density) {
        val margin = (66 + 20).dp.toPx()
        val free = when {
            frame == null -> hPx * 0.7f
            bubbleOnTop -> frame.focusY - margin
            else -> hPx - frame.focusY - margin
        }
        free.coerceAtLeast(hPx * 0.4f).toDp()
    }

    Box(Modifier.size(width.dp, height.dp).clip(RoundedCornerShape(6.dp)).background(Arcan.DarkroomRaised)) {
        if (bitmap != null) {
            Image(
                bitmap,
                contentDescription = "$cardName, con $n símbolos marcados",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = tx
                    translationY = ty
                }
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            if (dim <= 0f) return@Canvas
            val r = 66.dp.toPx()
            val veil = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                if (ring > 0f) addOval(Rect(Offset(fx, fy), r * ring))
            }
            drawPath(veil, Color.Black.copy(alpha = (if (ring > 0f) 0.42f else 0.55f) * dim))
            if (ring > 0f) drawCircle(ringColor, r * ring, Offset(fx, fy), style = Stroke(3.dp.toPx()))
        }

        if (selected == NONE) {
            lens.spots.forEachIndexed { i, s ->
                val half = with(density) { 22.dp.toPx() }
                Box(
                    Modifier.offset { IntOffset((s.x * wPx - half).roundToInt(), (s.y * hPx - half).roundToInt()) }
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onSelect(i) }
                        .semantics { contentDescription = "${i + 1}. ${s.title}. ${s.kind.legend()}" },
                    contentAlignment = Alignment.Center
                ) {
                    SpotRing(s.kind, Modifier.size(26.dp), stroke = 2.dp, fill = Arcan.Darkroom.copy(alpha = 0.82f))
                    Text("${i + 1}", fontFamily = PlexMono, fontSize = 11.sp, color = Arcan.OnDark)
                }
            }
        }

        val bubble = when {
            spot != null -> Bubble(
                "${selected + 1}/$n", spot.title, spot.text, spot.quote, spot.source,
                kindLabel(spot.kind, spot.source), spot.kind.ink(), true,
                motif = spot.motif?.let(motifName), hits = hits(spot)
            )
            selected == OVERALL && lens.overall != null -> lens.overall.let {
                Bubble("I", "La carta en conjunto", it.text, it.quote, it.source, "Según Waite", Arcan.LensSourceInk, false)
            }
            selected == GOLDEN && lens.goldenDawn != null -> lens.goldenDawn.let {
                Bubble("GD", "En la Golden Dawn", it.text, it.quote, it.source, "Según el Libro T", Arcan.LensGoldenInk, false)
            }
            else -> null
        }
        // La nube conserva su último contenido mientras se desvanece.
        var last by remember { mutableStateOf<Bubble?>(null) }
        if (bubble != null) last = bubble
        AnimatedVisibility(
            visible = bubble != null,
            enter = fadeIn(tween(if (reduced) 0 else 250)) +
                slideInVertically(tween(if (reduced) 0 else 300)) { if (bubbleOnTop) -it / 6 else it / 6 },
            exit = fadeOut(tween(if (reduced) 0 else 150)),
            modifier = Modifier.align(if (bubbleOnTop) Alignment.TopCenter else Alignment.BottomCenter).padding(10.dp)
        ) {
            last?.let { shown ->
                LensBubble(
                    shown,
                    maxHeight = bubbleMax,
                    onClose = { onSelect(NONE) },
                    onPrev = { onSelect(if (selected <= 0) n - 1 else selected - 1) },
                    onNext = { onSelect(if (selected < 0 || selected >= n - 1) 0 else selected + 1) },
                    onJump = onJump
                )
            }
        }
    }
}

@Composable
private fun LensBubble(
    b: Bubble,
    maxHeight: Dp,
    onClose: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJump: (MotifHit) -> Unit
) {
    Surface(color = Arcan.Card, shape = RoundedCornerShape(14.dp), shadowElevation = 10.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.heightIn(max = maxHeight).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(b.tag, fontFamily = PlexMono, fontSize = 12.sp, color = Arcan.Vermilion)
                Spacer(Modifier.width(8.dp))
                Text(
                    b.title,
                    fontFamily = Cormorant,
                    style = MaterialTheme.typography.titleLarge,
                    color = Arcan.Ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Ver la carta entera", tint = Arcan.InkSoft)
                }
            }
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f, fill = false)
                    // Si queda texto abajo, un desvanecido lo avisa.
                    .drawWithContent {
                        drawContent()
                        if (scroll.canScrollForward) {
                            val h = 28.dp.toPx()
                            drawRect(
                                Brush.verticalGradient(listOf(Color.Transparent, Arcan.Card), startY = size.height - h, endY = size.height),
                                topLeft = Offset(0f, size.height - h)
                            )
                        }
                    }
                    .verticalScroll(scroll)
                    .padding(end = 10.dp)
            ) {
                Text(
                    b.label.uppercase(),
                    fontFamily = PlexMono,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = b.labelColor
                )
                Spacer(Modifier.size(2.dp))
                Text(b.text, style = MaterialTheme.typography.bodyMedium, color = Arcan.Ink)
                if (b.quote.isNotBlank()) {
                    Spacer(Modifier.size(6.dp))
                    Text(
                        "«${b.quote}»",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = Arcan.InkSoft
                    )
                }
                if (b.hits.isNotEmpty() && b.motif != null) {
                    Spacer(Modifier.size(8.dp))
                    MotifStrip(b.motif, b.hits, onJump)
                }
            }
            Spacer(Modifier.size(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.heightIn(min = 40.dp).padding(bottom = if (b.isSpot) 0.dp else 8.dp)
            ) {
                Text(
                    b.source,
                    fontFamily = PlexMono,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    color = Arcan.InkMuted,
                    modifier = Modifier.weight(1f)
                )
                if (b.isSpot) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Símbolo anterior", tint = Arcan.Ink)
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Símbolo siguiente", tint = Arcan.Ink)
                    }
                }
            }
        }
    }
}

/** «También en otras cartas:» y las cartas, que se tocan para saltar a ese símbolo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotifStrip(motif: String, hits: List<MotifHit>, onJump: (MotifHit) -> Unit) {
    Text(
        "También en otras cartas:",
        style = MaterialTheme.typography.bodySmall,
        color = Arcan.InkSoft,
        modifier = Modifier.semantics { contentDescription = "${motif.replaceFirstChar { it.uppercase() }}, también en otras cartas" }
    )
    // Todas a la vista, en renglones: una tira que se desliza de lado escondía las últimas.
    FlowRow(
        Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        hits.forEach { hit ->
            val name = TarotCatalog.byId(hit.cardId)?.canonicalName ?: hit.cardId
            Box(
                Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
                    .clickable(role = Role.Button) { onJump(hit) }
                    .semantics { contentDescription = "Ir a $name" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$name ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Vermilion,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 220.dp)
                        .border(1.dp, Arcan.Rule, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Comparación con un mazo anterior: las dos cartas una sobre otra y una
 * cortina que se arrastra (o se toca) para descubrir más de una o de otra.
 */
@Composable
private fun ComparePanel(
    base: ImageBitmap?,
    baseDeck: DeckInfo,
    otherImage: String?,
    otherDeck: DeckInfo,
    width: Dp,
    height: Dp,
    cardName: String
) {
    val context = LocalContext.current
    var other by remember(otherImage) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(otherImage) {
        val path = otherImage ?: return@LaunchedEffect
        other = loadBitmap(context, lensImagePath(path)) ?: loadBitmap(context, path)
    }
    var split by rememberSaveable(otherImage) { mutableFloatStateOf(0.5f) }
    val density = LocalDensity.current
    val wPx = with(density) { width.toPx() }

    Box(
        Modifier.size(width, height).clip(RoundedCornerShape(6.dp)).background(Arcan.DarkroomRaised)
            .pointerInput(wPx) { detectTapGestures { split = (it.x / wPx).coerceIn(0f, 1f) } }
            .pointerInput(wPx) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    split = (change.position.x / wPx).coerceIn(0f, 1f)
                }
            }
            .semantics {
                contentDescription = "$cardName: ${baseDeck.name} a la izquierda y ${otherDeck.name} a la derecha. " +
                    "Arrastra para comparar."
            }
    ) {
        other?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        }
        base?.let {
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    clipRect(right = size.width * split) { this@drawWithContent.drawContent() }
                }
            )
        }
        // La cortina: una línea y un asa.
        val x = with(density) { (wPx * split).toDp() }
        Box(Modifier.offset(x = x - 1.dp).width(2.dp).fillMaxHeight().background(Arcan.OnDark))
        Box(
            Modifier.offset(x = x - 18.dp).align(Alignment.CenterStart).size(36.dp)
                .background(Arcan.Darkroom, CircleShape).border(2.dp, Arcan.OnDark, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("‹›", color = Arcan.OnDark, fontFamily = PlexMono, fontSize = 13.sp)
        }
        // Cada etiqueta, en su mitad: con letra grande pasan a dos líneas en vez de pisarse.
        val tagMax = width / 2
        CompareTag("${breakAfterHyphens(baseDeck.name)}\n${baseDeck.date}", Modifier.align(Alignment.TopStart).widthIn(max = tagMax))
        CompareTag("${breakAfterHyphens(otherDeck.name)}\n${otherDeck.date}", Modifier.align(Alignment.TopEnd).widthIn(max = tagMax), end = true)
    }
}

@Composable
private fun CompareTag(text: String, modifier: Modifier, end: Boolean = false) {
    Text(
        text,
        fontFamily = PlexMono,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        color = Arcan.OnDark,
        textAlign = if (end) TextAlign.End else TextAlign.Start,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(6.dp)
            .background(Arcan.Darkroom.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** «img/rider-waite/the_sun.webp» → «img/rider-waite/lupa/the_sun.webp». */
internal fun lensImagePath(thumbnail: String): String {
    val corte = thumbnail.lastIndexOf('/')
    return if (corte < 0) "lupa/$thumbnail" else thumbnail.substring(0, corte) + "/lupa" + thumbnail.substring(corte)
}
