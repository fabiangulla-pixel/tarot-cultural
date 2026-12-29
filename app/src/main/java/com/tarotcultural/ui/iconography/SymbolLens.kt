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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tarotcultural.domain.iconography.CardLens
import com.tarotcultural.domain.iconography.DeckInfo
import com.tarotcultural.domain.iconography.IconographyEntry
import com.tarotcultural.domain.iconography.LensSpot
import com.tarotcultural.domain.iconography.lensFrame
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.PlexMono
import com.tarotcultural.ui.theme.rememberReducedMotion
import kotlin.math.min
import kotlin.math.roundToInt

/** Cuántas veces amplía la lupa. */
private const val ZOOM = 2.6f

/** Selección especial: la nube muestra la carta en conjunto, sin ampliar. */
private const val OVERALL = -2
private const val NONE = -1

/**
 * La carta a pantalla completa con un número sobre cada símbolo. Al tocar uno,
 * la imagen se acerca a ese detalle como bajo una lupa y una nube cuenta qué
 * es y qué dice la fuente; las flechas pasan al símbolo siguiente.
 *
 * Es una capa para poner sobre la ficha. El botón Atrás primero vuelve a la
 * carta entera y luego cierra la lupa.
 */
@Composable
fun SymbolLensOverlay(
    cardName: String,
    deck: DeckInfo,
    entry: IconographyEntry,
    lens: CardLens,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(entry.image) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(entry.image) {
        val thumb = entry.image ?: return@LaunchedEffect
        // La lupa amplía: primero la versión grande (img/<mazo>/lupa/), si viene empaquetada.
        bitmap = loadBitmap(context, lensImagePath(thumb)) ?: loadBitmap(context, thumb)
    }
    var selected by rememberSaveable(deck.id, cardName) { mutableIntStateOf(NONE) }
    BackHandler { if (selected != NONE) selected = NONE else onDismiss() }
    // Fondo oscuro: íconos claros en la barra de estado mientras dure la lupa.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val antes = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (antes != null) controller.isAppearanceLightStatusBars = antes }
    }
    val n = lens.spots.size

    Column(
        Modifier.fillMaxSize().background(Arcan.Darkroom)
            // La capa tapa la ficha: ningún toque debe pasar a lo de abajo.
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(cardName, fontFamily = Cormorant, style = MaterialTheme.typography.headlineSmall, color = Arcan.OnDark)
                Text(
                    "${deck.name} · ${deck.date} · con lupa".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Arcan.Ochre
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar la lupa", tint = Arcan.OnDark)
            }
        }

        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val b = bitmap
            val ratio = if (b != null) b.width.toFloat() / b.height else 0.583f
            val cardW = min(maxWidth.value, maxHeight.value * ratio).dp
            val cardH = (cardW.value / ratio).dp
            LensCard(
                bitmap = b,
                lens = lens,
                selected = selected,
                onSelect = { selected = it },
                width = cardW.value,
                height = cardH.value,
                cardName = cardName
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (selected == NONE) "Toque un número para verlo de cerca · $n símbolos" else "Atrás o la X: carta entera",
                style = MaterialTheme.typography.bodySmall,
                color = Arcan.OnDarkMuted,
                modifier = Modifier.weight(1f)
            )
            if (lens.overall != null) {
                OutlinedButton(onClick = { selected = if (selected == OVERALL) NONE else OVERALL }) {
                    Text("La carta en conjunto", color = Arcan.Ochre, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** Lo que enseña la nube: un símbolo o la carta entera. */
private data class Bubble(val tag: String, val title: String, val text: String, val quote: String, val source: String, val isSpot: Boolean)

@Composable
private fun LensCard(
    bitmap: ImageBitmap?,
    lens: CardLens,
    selected: Int,
    onSelect: (Int) -> Unit,
    width: Float,
    height: Float,
    cardName: String
) {
    val density = LocalDensity.current
    val wPx = with(density) { width.dp.toPx() }
    val hPx = with(density) { height.dp.toPx() }
    val n = lens.spots.size
    val spot: LensSpot? = lens.spots.getOrNull(selected)
    // El símbolo va al tercio superior si está arriba en la carta y al inferior
    // si está abajo; la nube se pone en la otra mitad para no taparlo.
    val frame = spot?.let {
        lensFrame(it.x, it.y, ZOOM, wPx, hPx, wPx / 2f, if (it.y < 0.6f) hPx * 0.3f else hPx * 0.7f)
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
            if (ring > 0f) drawCircle(Arcan.Ochre, r * ring, Offset(fx, fy), style = Stroke(3.dp.toPx()))
        }

        if (selected == NONE) {
            lens.spots.forEachIndexed { i, s ->
                val half = with(density) { 22.dp.toPx() }
                Box(
                    Modifier.offset { IntOffset((s.x * wPx - half).roundToInt(), (s.y * hPx - half).roundToInt()) }
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onSelect(i) }
                        .semantics { contentDescription = "${i + 1}. ${s.title}" },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(26.dp).background(Arcan.Darkroom.copy(alpha = 0.82f), CircleShape)
                            .border(2.dp, Arcan.Ochre, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", fontFamily = PlexMono, fontSize = 11.sp, color = Arcan.OnDark)
                    }
                }
            }
        }

        val bubble = when {
            spot != null -> Bubble("${selected + 1}/$n", spot.title, spot.text, spot.quote, spot.source, true)
            selected == OVERALL && lens.overall != null ->
                lens.overall.let { Bubble("I", "La carta en conjunto", it.text, it.quote, it.source, false) }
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
                    maxHeight = (height * 0.48f).dp,
                    onClose = { onSelect(NONE) },
                    onPrev = { onSelect(if (selected <= 0) n - 1 else selected - 1) },
                    onNext = { onSelect(if (selected < 0 || selected >= n - 1) 0 else selected + 1) }
                )
            }
        }
    }
}

@Composable
private fun LensBubble(
    b: Bubble,
    maxHeight: androidx.compose.ui.unit.Dp,
    onClose: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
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
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 10.dp)) {
                Text(b.text, style = MaterialTheme.typography.bodyMedium, color = Arcan.Ink)
                if (b.quote.isNotBlank()) {
                    Spacer(Modifier.size(6.dp))
                    Text(
                        "«${b.quote}»",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = Arcan.InkSoft
                    )
                }
            }
            Spacer(Modifier.size(8.dp))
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
