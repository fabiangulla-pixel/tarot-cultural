package com.tarotcultural.ui.cabala

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.cabala.CabalaLayer
import com.tarotcultural.domain.cabala.Sefira
import com.tarotcultural.domain.cabala.TreeFocus
import com.tarotcultural.domain.cabala.TreePath
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.PlexMono
import com.tarotcultural.ui.theme.romanNumeral
import kotlin.math.hypot

/** Qué se escribe sobre cada sendero. */
enum class PathLabel(val label: String) { LETTER("Letras"), CARD("Cartas") }

private const val TREE_RATIO = 0.66f
private const val SEFIRA_RADIUS = 0.082f
private const val PATH_RADIUS = 0.034f

/**
 * Dónde va la marca de un sendero, en fracciones: el punto medio, salvo en los
 * senderos largos que cruzarían otra marca, que se corren hacia uno de sus extremos.
 */
internal fun pathMark(layer: CabalaLayer, p: TreePath): Pair<Float, Float> {
    val a = layer.sefira(p.from) ?: return 0f to 0f
    val b = layer.sefira(p.to) ?: return 0f to 0f
    val t = when (p.number) {
        13 -> 0.52f // Kéter-Tiféret: por debajo del travesaño Jojmá-Biná y sobre el Jésed-Guevurá
        15, 17 -> 0.42f
        25 -> 0.33f // Tiféret-Yesod: por encima del travesaño Nétsaj-Hod
        else -> 0.5f
    }
    return (a.x + (b.x - a.x) * t) to (a.y + (b.y - a.y) * t)
}

/** Lo más cercano al toque: las séfiras primero (son más grandes) y luego las marcas. */
internal fun hitTest(layer: CabalaLayer, x: Float, y: Float, w: Float, h: Float): TreeFocus? {
    fun dist(fx: Float, fy: Float) = hypot(fx * w - x, fy * h - y)
    layer.sefirot.minByOrNull { dist(it.x, it.y) }
        ?.takeIf { dist(it.x, it.y) <= SEFIRA_RADIUS * w * 1.05f }
        ?.let { return TreeFocus.OnSefira(it) }
    return layer.paths.minByOrNull { p -> pathMark(layer, p).let { (fx, fy) -> dist(fx, fy) } }
        ?.takeIf { p -> pathMark(layer, p).let { (fx, fy) -> dist(fx, fy) } <= w * 0.075f }
        ?.let { TreeFocus.OnPath(it) }
}

/**
 * El Árbol de la Vida con los veintidós senderos de la Golden Dawn. Se toca una
 * séfira o la marca de un sendero. El tamaño de la letra va con el dibujo, no con
 * el del sistema: los textos legibles están debajo, en la ficha de lo elegido.
 */
@Composable
fun TreeOfLife(
    layer: CabalaLayer,
    focus: TreeFocus?,
    labels: PathLabel,
    onFocus: (TreeFocus) -> Unit,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer(cacheSize = 80)
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(TREE_RATIO)) {
        Canvas(
            Modifier.fillMaxSize()
                .pointerInput(layer) {
                    detectTapGestures { tap ->
                        hitTest(layer, tap.x, tap.y, size.width.toFloat(), size.height.toFloat())?.let(onFocus)
                    }
                }
        ) {
            val w = size.width
            fun at(s: Sefira) = Offset(s.x * w, s.y * size.height)
            fun px(fraction: Float) = (fraction * w / density / fontScale).sp

            val litPath = (focus as? TreeFocus.OnPath)?.path
            val litSefira = (focus as? TreeFocus.OnSefira)?.sefira
            fun lit(p: TreePath) = p == litPath || litSefira?.id == p.from || litSefira?.id == p.to

            // 1. Senderos: doble filete de tinta, como en una lámina grabada.
            for (p in layer.paths.sortedBy { lit(it) }) {
                val a = at(layer.sefira(p.from) ?: continue)
                val b = at(layer.sefira(p.to) ?: continue)
                val on = lit(p)
                drawLine(if (on) Arcan.Vermilion else Arcan.RuleStrong, a, b, w * 0.021f, StrokeCap.Butt)
                drawLine(if (on) Arcan.Card else Arcan.Paper, a, b, w * 0.014f, StrokeCap.Butt)
            }
            // 2. Marcas de sendero: la letra hebrea o el número de la carta.
            for (p in layer.paths) {
                val (fx, fy) = pathMark(layer, p)
                val c = Offset(fx * w, fy * size.height)
                val on = lit(p)
                drawCircle(if (p == litPath) Arcan.Vermilion else Arcan.Card, w * PATH_RADIUS, c)
                drawCircle(if (on) Arcan.Vermilion else Arcan.RuleStrong, w * PATH_RADIUS, c, style = Stroke(w * 0.004f))
                val text = when (labels) {
                    PathLabel.LETTER -> layer.letter(p.letter)?.hebrew.orEmpty()
                    PathLabel.CARD -> CanonicalArcana.byId(p.card)?.let { romanNumeral(it.number) }.orEmpty()
                }
                val sizeFraction = when {
                    labels == PathLabel.LETTER -> 0.044f
                    text.length >= 4 -> 0.022f
                    else -> 0.028f
                }
                val layout = measurer.measure(
                    text,
                    TextStyle(
                        color = if (p == litPath) Arcan.Card else Arcan.Ink, fontSize = px(sizeFraction),
                        fontFamily = if (labels == PathLabel.LETTER) FontFamily.Serif else Cormorant,
                        fontWeight = FontWeight.Bold
                    )
                )
                drawText(layout, topLeft = c - Offset(layout.size.width / 2f, layout.size.height / 2f))
            }
            // 3. Séfiras: disco de papel, aro del color de su pilar, nombre hebreo y castellano.
            for (s in layer.sefirot) {
                val c = at(s)
                val r = w * SEFIRA_RADIUS
                val on = s == litSefira || litPath?.from == s.id || litPath?.to == s.id
                val ring = when (s.column) { -1 -> Arcan.Vermilion; 1 -> Arcan.Blue; else -> Arcan.Ochre }
                drawCircle(if (s == litSefira) Arcan.Ink else Arcan.Card, r, c)
                drawCircle(ring, r, c, style = Stroke(w * (if (on) 0.013f else 0.007f)))
                val ink = if (s == litSefira) Arcan.Card else Arcan.Ink
                val name = measurer.measure(
                    s.name,
                    TextStyle(color = ink, fontSize = px(0.036f), fontFamily = Cormorant, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    softWrap = false, maxLines = 1
                )
                val hebrew = measurer.measure(
                    s.hebrew, TextStyle(color = ink, fontSize = px(0.03f), fontFamily = FontFamily.Serif), softWrap = false, maxLines = 1
                )
                drawText(hebrew, topLeft = Offset(c.x - hebrew.size.width / 2f, c.y - hebrew.size.height * 0.98f))
                drawText(name, topLeft = Offset(c.x - name.size.width / 2f, c.y - name.size.height * 0.12f))
                // El número, en una pestaña sobre el aro.
                val number = measurer.measure(
                    "${s.number}", TextStyle(color = Arcan.Card, fontSize = px(0.022f), fontFamily = PlexMono, fontWeight = FontWeight.Medium)
                )
                val tab = Offset(c.x, c.y - r)
                val tabSize = Size(w * 0.05f, w * 0.034f)
                drawRoundRect(
                    ring.copy(alpha = 1f), tab - Offset(tabSize.width / 2, tabSize.height / 2), tabSize,
                    androidx.compose.ui.geometry.CornerRadius(tabSize.height / 2)
                )
                drawText(
                    number, color = if (s.column == 0) Arcan.Ink else Arcan.Card,
                    topLeft = tab - Offset(number.size.width / 2f, number.size.height / 2f)
                )
            }
        }
        for (s in layer.sefirot) {
            TalkBackSpot(
                s.x, s.y, SEFIRA_RADIUS, "Séfira ${s.number}, ${s.name}: ${s.meaning}",
                (focus as? TreeFocus.OnSefira)?.sefira == s
            ) { onFocus(TreeFocus.OnSefira(s)) }
        }
        for (p in layer.paths) {
            val (x, y) = pathMark(layer, p)
            TalkBackSpot(
                x, y, PATH_RADIUS,
                "Sendero ${p.number}, letra ${layer.letter(p.letter)?.name}, ${CanonicalArcana.byId(p.card)?.canonicalName}",
                (focus as? TreeFocus.OnPath)?.path == p
            ) { onFocus(TreeFocus.OnPath(p)) }
        }
    }
}

/**
 * Punto del Árbol para el lector de pantalla. Uno por elemento y no acciones del
 * dibujo: Android admite menos de 32 acciones por vista y cierra la app si hay más.
 * No recibe toques: esos los resuelve el lienzo, con más margen.
 */
@Composable
private fun BoxWithConstraintsScope.TalkBackSpot(
    x: Float, y: Float, radius: Float, label: String, isSelected: Boolean, onSelect: () -> Unit
) {
    val r = maxWidth * radius
    Box(
        Modifier.offset(maxWidth * x - r, maxHeight * y - r).size(r * 2).semantics {
            contentDescription = label
            role = Role.Button
            selected = isSelected
            onClick { onSelect(); true }
        }
    )
}
