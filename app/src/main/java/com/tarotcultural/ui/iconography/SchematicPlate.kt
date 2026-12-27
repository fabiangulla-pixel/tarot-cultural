package com.tarotcultural.ui.iconography

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.iconography.CardScheme
import com.tarotcultural.domain.iconography.Glyph
import com.tarotcultural.domain.iconography.Zone
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.PlexMono
import com.tarotcultural.ui.theme.minorRankLabel
import com.tarotcultural.ui.theme.romanNumeral
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lámina esquemática: la clave iconográfica de una carta cuyo dibujo no se
 * puede mostrar (el Rider-Waite, protegido en Colombia hasta 2032). Cada
 * elemento de la escena va en su zona como pictograma propio con su nombre:
 * se cuenta qué hay y dónde, sin copiar cómo lo dibujó Pamela Colman Smith.
 */
@Composable
fun SchematicPlate(cardId: String, cardName: String, scheme: CardScheme, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(6.dp)
    val major = CanonicalArcana.byId(cardId)
    BoxWithConstraints(
        modifier.aspectRatio(0.58f).background(Arcan.Card, shape).border(1.dp, Arcan.RuleStrong, shape)
            .semantics {
                contentDescription = "Lámina esquemática de $cardName: " +
                    scheme.elements.joinToString(", ") { it.label }
            }
    ) {
        val w = maxWidth
        val small = w < 160.dp
        Column(
            Modifier.fillMaxSize().padding(w * 0.045f)
                .border(0.75.dp, Arcan.Ink, RoundedCornerShape(2.dp))
                .padding(horizontal = w * 0.03f, vertical = w * 0.02f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                scheme.numeral ?: major?.let { romanNumeral(it.number) }
                    ?: minorRankLabel(cardId).takeIf { r -> r.isNotEmpty() && r.all { it in "IVX" } } ?: "",
                style = TextStyle(fontFamily = Cormorant, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.075f).sp),
                color = Arcan.Ink
            )
            Box(
                Modifier.fillMaxWidth().weight(1f).drawBehind {
                    // Línea de tierra entre el plano medio y el suelo, punteada.
                    val y = size.height * 2f / 3f
                    drawLine(
                        Arcan.RuleStrong, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    )
                }
            ) {
                Column(Modifier.fillMaxSize()) {
                    for (row in 0..2) {
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                            for (col in 0..2) {
                                val zone = Zone.entries.first { it.col == col && it.row == row }
                                val e = scheme.elements.firstOrNull { it.zone == zone }
                                Column(
                                    Modifier.weight(1f).fillMaxSize().padding(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (e != null) {
                                        val g = w * (if (zone == Zone.C) 0.21f else 0.16f)
                                        Canvas(Modifier.size(g)) { drawGlyph(e.glyph) }
                                        if (!small) {
                                            Text(
                                                e.label.uppercase(),
                                                style = TextStyle(
                                                    fontFamily = PlexMono, fontSize = (w.value * 0.031f).sp,
                                                    lineHeight = (w.value * 0.037f).sp, letterSpacing = 0.02.sp
                                                ),
                                                color = Arcan.InkSoft,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Arcan.Ink))
            Text(
                cardName.uppercase(),
                style = TextStyle(fontFamily = Cormorant, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.06f).sp, letterSpacing = 1.sp),
                color = Arcan.Ink,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ——— Pictogramas: trazo de tinta en una caja unitaria, con acentos del estarcido ———

private fun DrawScope.glyphStroke() = Stroke(
    width = size.minDimension * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round
)

private fun DrawScope.p(x: Float, y: Float) = Offset(x * size.width, y * size.height)

private fun DrawScope.path(vararg pts: Pair<Float, Float>, close: Boolean = false) = Path().apply {
    pts.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * size.width, y * size.height) else lineTo(x * size.width, y * size.height) }
    if (close) close()
}

private fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = Arcan.Ink) =
    drawLine(c, p(x1, y1), p(x2, y2), size.minDimension * 0.065f, StrokeCap.Round)

private fun DrawScope.ring(cx: Float, cy: Float, r: Float, c: Color = Arcan.Ink, fill: Color? = null) {
    fill?.let { drawCircle(it, r * size.minDimension, p(cx, cy)) }
    drawCircle(c, r * size.minDimension, p(cx, cy), style = glyphStroke())
}

private fun DrawScope.shape(path: Path, fill: Color? = null) {
    fill?.let { drawPath(path, it) }
    drawPath(path, Arcan.Ink, style = glyphStroke())
}

private fun DrawScope.star(cx: Float, cy: Float, r: Float, points: Int = 5, fill: Color? = Arcan.Ochre, inner: Float = 0.45f) {
    val path = Path()
    for (i in 0 until points * 2) {
        val rr = if (i % 2 == 0) r else r * inner
        val a = -PI / 2 + i * PI / points
        val x = cx + (rr * cos(a)).toFloat()
        val y = cy + (rr * sin(a)).toFloat()
        if (i == 0) path.moveTo(x * size.width, y * size.height) else path.lineTo(x * size.width, y * size.height)
    }
    path.close()
    shape(path, fill)
}

/** Figura humana de pie, a trazo: cabeza, tronco, brazos y piernas. */
private fun DrawScope.person(cx: Float = 0.5f, top: Float = 0.12f, h: Float = 0.8f, robe: Color? = Arcan.Vermilion) {
    val head = h * 0.13f
    ring(cx, top + head, head)
    val neck = top + head * 2
    shape(path(cx to neck, cx - h * 0.2f to top + h * 0.78f, cx + h * 0.2f to top + h * 0.78f, close = true), robe)
    line(cx - h * 0.08f, top + h * 0.78f, cx - h * 0.1f, top + h)
    line(cx + h * 0.08f, top + h * 0.78f, cx + h * 0.1f, top + h)
}

/** Cuadrúpedo genérico: perro, lobo, león, caballo o toro según la etiqueta. */
private fun DrawScope.beast(fill: Color? = Arcan.Flesh) {
    // Patas primero, para que el cuerpo las tape arriba: dos traseras, dos delanteras.
    line(0.26f, 0.56f, 0.22f, 0.9f); line(0.34f, 0.56f, 0.36f, 0.9f)
    line(0.62f, 0.56f, 0.6f, 0.9f); line(0.7f, 0.56f, 0.74f, 0.9f)
    line(0.2f, 0.44f, 0.06f, 0.28f) // cola
    line(0.7f, 0.44f, 0.8f, 0.3f) // cuello
    val body = Path().apply {
        addOval(Rect(p(0.16f, 0.34f), Size(size.width * 0.62f, size.height * 0.28f)))
    }
    shape(body, fill)
    shape(path(0.72f to 0.3f, 0.86f to 0.16f, 0.96f to 0.32f, 0.86f to 0.4f, close = true), fill) // cabeza
    line(0.84f, 0.18f, 0.82f, 0.06f) // oreja
}

internal fun DrawScope.drawGlyph(glyph: Glyph) {
    when (glyph) {
        Glyph.SUN -> {
            for (i in 0 until 12) {
                val a = i * PI / 6
                line(0.5f + (0.3f * cos(a)).toFloat(), 0.5f + (0.3f * sin(a)).toFloat(),
                    0.5f + (0.45f * cos(a)).toFloat(), 0.5f + (0.45f * sin(a)).toFloat(), Arcan.Ochre)
            }
            ring(0.5f, 0.5f, 0.22f, fill = Arcan.Ochre)
        }
        Glyph.MOON -> {
            val outer = Path().apply { addOval(Rect(p(0.15f, 0.15f), Size(size.width * 0.7f, size.height * 0.7f))) }
            val inner = Path().apply { addOval(Rect(p(0.32f, 0.08f), Size(size.width * 0.62f, size.height * 0.62f))) }
            val crescent = Path().apply { op(outer, inner, androidx.compose.ui.graphics.PathOperation.Difference) }
            shape(crescent, Arcan.Ochre)
        }
        Glyph.STAR -> star(0.5f, 0.52f, 0.44f, points = 8, inner = 0.5f)
        Glyph.STARS -> {
            star(0.22f, 0.3f, 0.17f); star(0.62f, 0.22f, 0.15f); star(0.42f, 0.66f, 0.16f); star(0.8f, 0.62f, 0.14f)
        }
        Glyph.CLOUD -> {
            val c = Path().apply {
                addOval(Rect(p(0.08f, 0.42f), Size(size.width * 0.4f, size.height * 0.3f)))
                addOval(Rect(p(0.3f, 0.26f), Size(size.width * 0.42f, size.height * 0.42f)))
                addOval(Rect(p(0.54f, 0.4f), Size(size.width * 0.38f, size.height * 0.32f)))
            }
            shape(c, Arcan.Card)
        }
        Glyph.LIGHTNING -> shape(path(0.58f to 0.06f, 0.28f to 0.52f, 0.5f to 0.52f, 0.36f to 0.94f, 0.74f to 0.4f, 0.52f to 0.4f, close = true), Arcan.Ochre)
        Glyph.DROPS -> listOf(0.25f to 0.25f, 0.7f to 0.2f, 0.45f to 0.55f, 0.8f to 0.65f, 0.2f to 0.75f).forEach { (x, y) ->
            shape(path(x to y - 0.12f, x + 0.07f to y + 0.04f, x - 0.07f to y + 0.04f, close = true), Arcan.Ochre)
        }
        Glyph.MOUNTAIN -> {
            shape(path(0.04f to 0.86f, 0.36f to 0.22f, 0.56f to 0.58f, 0.7f to 0.4f, 0.96f to 0.86f, close = true), Arcan.Blue.copy(alpha = 0.25f))
            shape(path(0.27f to 0.4f, 0.36f to 0.22f, 0.45f to 0.4f), null)
        }
        Glyph.CLIFF -> {
            shape(path(0.06f to 0.94f, 0.06f to 0.36f, 0.6f to 0.36f, 0.72f to 0.94f, close = true), Arcan.PaperHigh)
            line(0.6f, 0.36f, 0.92f, 0.36f, Arcan.RuleStrong)
        }
        Glyph.WATER -> for (k in 0..2) {
            val y = 0.32f + k * 0.2f
            val w = Path().apply {
                moveTo(0.08f * size.width, y * size.height)
                for (i in 0..3) {
                    val x0 = 0.08f + i * 0.21f
                    quadraticTo((x0 + 0.105f) * size.width, (y - 0.1f) * size.height, (x0 + 0.21f) * size.width, y * size.height)
                }
            }
            drawPath(w, Arcan.Blue, style = glyphStroke())
        }
        Glyph.PATH -> {
            line(0.2f, 0.94f, 0.46f, 0.12f); line(0.8f, 0.94f, 0.54f, 0.12f)
            line(0.34f, 0.6f, 0.66f, 0.6f, Arcan.RuleStrong)
        }
        Glyph.TREE -> {
            line(0.5f, 0.94f, 0.5f, 0.5f)
            ring(0.5f, 0.36f, 0.28f, fill = Arcan.Blue.copy(alpha = 0.3f))
        }
        Glyph.FLOWER -> {
            line(0.5f, 0.94f, 0.5f, 0.52f)
            for (i in 0 until 5) {
                val a = -PI / 2 + i * 2 * PI / 5
                ring(0.5f + (0.16f * cos(a)).toFloat(), 0.36f + (0.16f * sin(a)).toFloat(), 0.1f, fill = Arcan.Vermilion)
            }
            ring(0.5f, 0.36f, 0.07f, fill = Arcan.Ochre)
        }
        Glyph.WHEAT -> for (x in listOf(0.3f, 0.5f, 0.7f)) {
            line(x, 0.94f, x, 0.36f)
            for (k in 0..2) {
                val y = 0.14f + k * 0.1f
                shape(path(x to y, x - 0.07f to y + 0.08f, x to y + 0.14f, x + 0.07f to y + 0.08f, close = true), Arcan.Ochre)
            }
        }
        Glyph.FRUIT -> {
            ring(0.5f, 0.56f, 0.3f, fill = Arcan.Vermilion)
            shape(path(0.4f to 0.24f, 0.44f to 0.14f, 0.5f to 0.22f, 0.56f to 0.14f, 0.6f to 0.24f), null)
        }
        Glyph.TOWER -> {
            shape(path(0.3f to 0.94f, 0.34f to 0.24f, 0.66f to 0.24f, 0.7f to 0.94f, close = true), Arcan.PaperHigh)
            shape(path(0.28f to 0.24f, 0.28f to 0.1f, 0.38f to 0.1f, 0.38f to 0.17f, 0.46f to 0.17f, 0.46f to 0.1f,
                0.54f to 0.1f, 0.54f to 0.17f, 0.62f to 0.17f, 0.62f to 0.1f, 0.72f to 0.1f, 0.72f to 0.24f, close = true), Arcan.PaperHigh)
            shape(path(0.44f to 0.94f, 0.44f to 0.72f, 0.56f to 0.72f, 0.56f to 0.94f), null)
        }
        Glyph.PILLAR -> {
            shape(path(0.36f to 0.18f, 0.64f to 0.18f, 0.64f to 0.86f, 0.36f to 0.86f, close = true), Arcan.PaperHigh)
            line(0.26f, 0.12f, 0.74f, 0.12f); line(0.26f, 0.92f, 0.74f, 0.92f)
            line(0.5f, 0.24f, 0.5f, 0.8f, Arcan.RuleStrong)
        }
        Glyph.CITY -> {
            shape(path(0.06f to 0.9f, 0.06f to 0.5f, 0.24f to 0.5f, 0.24f to 0.3f, 0.4f to 0.3f, 0.4f to 0.5f, 0.6f to 0.5f,
                0.6f to 0.2f, 0.78f to 0.2f, 0.78f to 0.5f, 0.94f to 0.5f, 0.94f to 0.9f, close = true), Arcan.PaperHigh)
        }
        Glyph.WALL -> {
            for (r in 0..2) {
                val y = 0.34f + r * 0.18f
                line(0.08f, y, 0.92f, y)
                var x = 0.08f + if (r % 2 == 0) 0f else 0.14f
                while (x < 0.92f) {
                    line(x, y, x, y + 0.18f)
                    x += 0.28f
                }
            }
            line(0.08f, 0.88f, 0.92f, 0.88f)
        }
        Glyph.THRONE -> {
            shape(path(0.24f to 0.92f, 0.24f to 0.1f, 0.76f to 0.1f, 0.76f to 0.92f), null)
            shape(path(0.24f to 0.56f, 0.76f to 0.56f, 0.76f to 0.66f, 0.24f to 0.66f, close = true), Arcan.Vermilion)
        }
        Glyph.TABLE -> {
            shape(path(0.08f to 0.38f, 0.92f to 0.38f, 0.92f to 0.5f, 0.08f to 0.5f, close = true), Arcan.Flesh)
            line(0.18f, 0.5f, 0.18f, 0.9f); line(0.82f, 0.5f, 0.82f, 0.9f)
        }
        Glyph.COFFIN -> shape(path(0.36f to 0.08f, 0.64f to 0.08f, 0.76f to 0.3f, 0.64f to 0.92f, 0.36f to 0.92f, 0.24f to 0.3f, close = true), Arcan.PaperHigh)
        Glyph.FIGURE -> person()
        Glyph.SEATED -> {
            ring(0.5f, 0.2f, 0.1f)
            shape(path(0.5f to 0.3f, 0.3f to 0.62f, 0.7f to 0.62f, close = true), Arcan.Blue)
            shape(path(0.28f to 0.62f, 0.78f to 0.62f, 0.78f to 0.72f, 0.28f to 0.72f, close = true), Arcan.Vermilion)
            line(0.36f, 0.72f, 0.36f, 0.92f); line(0.66f, 0.72f, 0.66f, 0.92f)
        }
        Glyph.ANGEL -> {
            shape(path(0.46f to 0.36f, 0.06f to 0.18f, 0.2f to 0.6f, close = true), Arcan.Card)
            shape(path(0.54f to 0.36f, 0.94f to 0.18f, 0.8f to 0.6f, close = true), Arcan.Card)
            person(robe = Arcan.Blue)
        }
        Glyph.SKELETON -> {
            ring(0.5f, 0.2f, 0.12f, fill = Arcan.Card)
            line(0.5f, 0.32f, 0.5f, 0.7f)
            for (k in 0..2) line(0.38f, 0.4f + k * 0.08f, 0.62f, 0.4f + k * 0.08f)
            line(0.5f, 0.7f, 0.38f, 0.94f); line(0.5f, 0.7f, 0.62f, 0.94f)
        }
        Glyph.HANGED -> {
            line(0.5f, 0.04f, 0.5f, 0.14f, Arcan.RuleStrong)
            rotate(180f, p(0.5f, 0.55f)) { person(top = 0.14f, h = 0.8f, robe = Arcan.Blue) }
        }
        Glyph.FALLING -> {
            rotate(150f, p(0.32f, 0.5f)) { person(cx = 0.32f, top = 0.2f, h = 0.6f, robe = Arcan.Vermilion) }
            rotate(-150f, p(0.7f, 0.55f)) { person(cx = 0.7f, top = 0.25f, h = 0.6f, robe = Arcan.Blue) }
        }
        Glyph.HALO -> {
            for (i in 0 until 10) {
                val a = i * PI / 5
                line(0.5f + (0.28f * cos(a)).toFloat(), 0.5f + (0.28f * sin(a)).toFloat(),
                    0.5f + (0.42f * cos(a)).toFloat(), 0.5f + (0.42f * sin(a)).toFloat(), Arcan.Ochre)
            }
            ring(0.5f, 0.5f, 0.18f)
        }
        Glyph.BEAST -> beast()
        Glyph.BIRD -> {
            shape(path(0.1f to 0.5f, 0.36f to 0.3f, 0.5f to 0.46f, 0.64f to 0.3f, 0.9f to 0.5f, 0.64f to 0.42f, 0.5f to 0.6f, 0.36f to 0.42f, close = true), Arcan.Blue.copy(alpha = 0.35f))
        }
        Glyph.SERPENT -> {
            val s = Path().apply {
                moveTo(0.2f * size.width, 0.9f * size.height)
                cubicTo(0.9f * size.width, 0.8f * size.height, 0.1f * size.width, 0.45f * size.height, 0.7f * size.width, 0.3f * size.height)
                lineTo(0.8f * size.width, 0.14f * size.height)
            }
            drawPath(s, Arcan.Ink, style = Stroke(size.minDimension * 0.09f, cap = StrokeCap.Round))
            ring(0.8f, 0.14f, 0.05f, fill = Arcan.Vermilion)
        }
        Glyph.SPHINX -> {
            beast(fill = Arcan.PaperHigh)
            shape(path(0.72f to 0.3f, 0.8f to 0.12f, 0.9f to 0.3f, close = true), Arcan.Blue)
        }
        Glyph.CRAYFISH -> {
            shape(Path().apply { addOval(Rect(p(0.38f, 0.3f), Size(size.width * 0.24f, size.height * 0.5f))) }, Arcan.Vermilion)
            line(0.42f, 0.32f, 0.22f, 0.1f); line(0.58f, 0.32f, 0.78f, 0.1f)
            ring(0.2f, 0.1f, 0.06f); ring(0.8f, 0.1f, 0.06f)
            for (k in 0..2) { line(0.38f, 0.46f + k * 0.1f, 0.22f, 0.52f + k * 0.1f); line(0.62f, 0.46f + k * 0.1f, 0.78f, 0.52f + k * 0.1f) }
            shape(path(0.44f to 0.8f, 0.5f to 0.94f, 0.56f to 0.8f), null)
        }
        Glyph.HORNS -> {
            ring(0.5f, 0.58f, 0.22f, fill = Arcan.Flesh)
            val l = Path().apply { moveTo(0.36f * size.width, 0.42f * size.height); quadraticTo(0.1f * size.width, 0.3f * size.height, 0.22f * size.width, 0.08f * size.height) }
            val r = Path().apply { moveTo(0.64f * size.width, 0.42f * size.height); quadraticTo(0.9f * size.width, 0.3f * size.height, 0.78f * size.width, 0.08f * size.height) }
            drawPath(l, Arcan.Ink, style = glyphStroke()); drawPath(r, Arcan.Ink, style = glyphStroke())
        }
        Glyph.WAND -> {
            line(0.3f, 0.92f, 0.7f, 0.08f)
            line(0.5f, 0.5f, 0.6f, 0.46f, Arcan.Blue); line(0.42f, 0.66f, 0.34f, 0.6f, Arcan.Blue)
        }
        Glyph.CUP -> {
            shape(path(0.24f to 0.12f, 0.76f to 0.12f, 0.64f to 0.48f, 0.36f to 0.48f, close = true), Arcan.Ochre)
            line(0.5f, 0.48f, 0.5f, 0.8f); line(0.32f, 0.86f, 0.68f, 0.86f)
        }
        Glyph.SWORD -> {
            shape(path(0.5f to 0.04f, 0.57f to 0.16f, 0.57f to 0.66f, 0.43f to 0.66f, 0.43f to 0.16f, close = true), Arcan.Card)
            line(0.28f, 0.68f, 0.72f, 0.68f, Arcan.Ochre); line(0.5f, 0.68f, 0.5f, 0.9f)
        }
        Glyph.PENTACLE -> { ring(0.5f, 0.5f, 0.4f, fill = Arcan.Ochre); star(0.5f, 0.52f, 0.28f, fill = Arcan.Card, inner = 0.4f) }
        Glyph.CROWN -> shape(path(0.14f to 0.78f, 0.14f to 0.3f, 0.32f to 0.52f, 0.5f to 0.22f, 0.68f to 0.52f, 0.86f to 0.3f, 0.86f to 0.78f, close = true), Arcan.Ochre)
        Glyph.ORB -> { ring(0.5f, 0.58f, 0.3f, fill = Arcan.Ochre); line(0.5f, 0.28f, 0.5f, 0.06f); line(0.4f, 0.14f, 0.6f, 0.14f) }
        Glyph.ANKH -> { drawOval(Arcan.Ink, p(0.36f, 0.06f), Size(size.width * 0.28f, size.height * 0.3f), style = glyphStroke()); line(0.5f, 0.36f, 0.5f, 0.94f); line(0.26f, 0.42f, 0.74f, 0.42f) }
        Glyph.CROSS -> { line(0.5f, 0.06f, 0.5f, 0.94f); line(0.38f, 0.2f, 0.62f, 0.2f); line(0.3f, 0.34f, 0.7f, 0.34f); line(0.22f, 0.48f, 0.78f, 0.48f) }
        Glyph.KEYS -> for ((a, c) in listOf(35f to Arcan.Ochre, -35f to Arcan.Card)) {
            rotate(a, p(0.5f, 0.5f)) {
                ring(0.5f, 0.18f, 0.1f, fill = c); line(0.5f, 0.28f, 0.5f, 0.9f); line(0.5f, 0.8f, 0.6f, 0.8f); line(0.5f, 0.7f, 0.6f, 0.7f)
            }
        }
        Glyph.SCALES -> {
            line(0.5f, 0.1f, 0.5f, 0.9f); line(0.14f, 0.24f, 0.86f, 0.24f); line(0.3f, 0.9f, 0.7f, 0.9f)
            shape(path(0.04f to 0.52f, 0.24f to 0.52f, 0.14f to 0.24f, close = true), Arcan.Ochre)
            shape(path(0.76f to 0.52f, 0.96f to 0.52f, 0.86f to 0.24f, close = true), Arcan.Ochre)
        }
        Glyph.LANTERN -> {
            line(0.5f, 0.06f, 0.5f, 0.16f)
            shape(path(0.32f to 0.22f, 0.68f to 0.22f, 0.72f to 0.82f, 0.28f to 0.82f, close = true), Arcan.PaperHigh)
            star(0.5f, 0.52f, 0.17f, points = 6)
        }
        Glyph.BANNER -> {
            line(0.24f, 0.06f, 0.24f, 0.94f)
            shape(path(0.24f to 0.1f, 0.84f to 0.18f, 0.7f to 0.32f, 0.84f to 0.46f, 0.24f to 0.5f, close = true), Arcan.Vermilion)
        }
        Glyph.TRUMPET -> {
            line(0.1f, 0.8f, 0.62f, 0.34f, Arcan.Ochre)
            shape(path(0.56f to 0.3f, 0.92f to 0.06f, 0.94f to 0.5f, 0.66f to 0.4f, close = true), Arcan.Ochre)
        }
        Glyph.SCROLL -> {
            shape(path(0.22f to 0.2f, 0.78f to 0.2f, 0.78f to 0.8f, 0.22f to 0.8f, close = true), Arcan.Card)
            ring(0.22f, 0.5f, 0.08f); ring(0.78f, 0.5f, 0.08f)
            for (k in 0..2) line(0.34f, 0.36f + k * 0.14f, 0.66f, 0.36f + k * 0.14f, Arcan.RuleStrong)
        }
        Glyph.VEIL -> {
            line(0.06f, 0.12f, 0.94f, 0.12f)
            for (x in listOf(0.18f, 0.38f, 0.62f, 0.82f)) line(x, 0.12f, x - 0.04f, 0.9f, Arcan.Vermilion)
        }
        Glyph.CHAIN -> for (k in 0..3) {
            drawOval(Arcan.Ink, p(0.36f, 0.04f + k * 0.22f), Size(size.width * 0.28f, size.height * 0.26f), style = glyphStroke())
        }
        Glyph.FLAME -> {
            shape(path(0.5f to 0.06f, 0.78f to 0.5f, 0.68f to 0.86f, 0.32f to 0.86f, 0.22f to 0.5f, close = true), Arcan.Vermilion)
            shape(path(0.5f to 0.42f, 0.62f to 0.66f, 0.56f to 0.84f, 0.44f to 0.84f, 0.38f to 0.66f, close = true), Arcan.Ochre)
        }
        Glyph.WHEEL -> {
            ring(0.5f, 0.5f, 0.42f, fill = Arcan.Ochre.copy(alpha = 0.35f)); ring(0.5f, 0.5f, 0.12f)
            for (i in 0 until 8) {
                val a = i * PI / 4
                line(0.5f + (0.12f * cos(a)).toFloat(), 0.5f + (0.12f * sin(a)).toFloat(),
                    0.5f + (0.42f * cos(a)).toFloat(), 0.5f + (0.42f * sin(a)).toFloat())
            }
        }
        Glyph.WREATH -> {
            drawOval(Arcan.Blue.copy(alpha = 0.6f), p(0.2f, 0.06f), Size(size.width * 0.6f, size.height * 0.88f), style = Stroke(size.minDimension * 0.12f))
            line(0.42f, 0.06f, 0.58f, 0.06f, Arcan.Vermilion); line(0.42f, 0.94f, 0.58f, 0.94f, Arcan.Vermilion)
        }
        Glyph.INFINITY -> {
            val inf = Path().apply {
                moveTo(0.5f * size.width, 0.5f * size.height)
                cubicTo(0.3f * size.width, 0.2f * size.height, 0.04f * size.width, 0.3f * size.height, 0.1f * size.width, 0.5f * size.height)
                cubicTo(0.16f * size.width, 0.75f * size.height, 0.36f * size.width, 0.7f * size.height, 0.5f * size.width, 0.5f * size.height)
                cubicTo(0.64f * size.width, 0.3f * size.height, 0.84f * size.width, 0.25f * size.height, 0.9f * size.width, 0.5f * size.height)
                cubicTo(0.96f * size.width, 0.7f * size.height, 0.7f * size.width, 0.8f * size.height, 0.5f * size.width, 0.5f * size.height)
            }
            drawPath(inf, Arcan.Ink, style = glyphStroke())
        }
        Glyph.VENUS -> { ring(0.5f, 0.36f, 0.24f, fill = Arcan.Flesh); line(0.5f, 0.6f, 0.5f, 0.94f); line(0.34f, 0.78f, 0.66f, 0.78f) }
        Glyph.TRIANGLE -> {
            shape(path(0.16f to 0.16f, 0.84f to 0.16f, 0.84f to 0.84f, 0.16f to 0.84f, close = true), Arcan.Card)
            shape(path(0.5f to 0.26f, 0.74f to 0.74f, 0.26f to 0.74f, close = true), Arcan.Ochre)
        }
        Glyph.PENTAGRAM -> rotate(180f, p(0.5f, 0.5f)) { star(0.5f, 0.52f, 0.42f, fill = null, inner = 0.38f) }
        Glyph.HAND -> {
            // Mano abierta que sale de la izquierda, como de una nube.
            shape(path(0.06f to 0.62f, 0.4f to 0.56f, 0.4f to 0.8f, 0.06f to 0.78f, close = true), Arcan.Card)
            shape(path(0.4f to 0.54f, 0.4f to 0.84f, 0.7f to 0.84f, 0.76f to 0.6f, 0.62f to 0.5f, close = true), Arcan.Flesh)
            for (k in 0..3) line(0.46f + k * 0.08f, 0.52f, 0.48f + k * 0.09f, 0.2f + k * 0.04f)
            line(0.74f, 0.66f, 0.92f, 0.5f)
        }
        Glyph.BOAT -> {
            shape(path(0.06f to 0.56f, 0.94f to 0.56f, 0.78f to 0.8f, 0.22f to 0.8f, close = true), Arcan.Flesh)
            line(0.5f, 0.56f, 0.5f, 0.1f)
            shape(path(0.54f to 0.14f, 0.54f to 0.5f, 0.84f to 0.5f, close = true), Arcan.Card)
            line(0.02f, 0.9f, 0.98f, 0.9f, Arcan.Blue)
        }
        Glyph.RAINBOW -> for ((k, c) in listOf(Arcan.Vermilion, Arcan.Ochre, Arcan.Blue).withIndex()) {
            val r = 0.42f - k * 0.1f
            drawArc(c, 180f, 180f, false, p(0.5f - r, 0.82f - r), Size(size.width * r * 2, size.height * r * 2), style = glyphStroke())
        }
        Glyph.BED -> {
            shape(path(0.08f to 0.5f, 0.92f to 0.5f, 0.92f to 0.74f, 0.08f to 0.74f, close = true), Arcan.Vermilion.copy(alpha = 0.6f))
            line(0.08f, 0.3f, 0.08f, 0.92f); line(0.92f, 0.42f, 0.92f, 0.92f)
            ring(0.24f, 0.4f, 0.09f, fill = Arcan.Card)
        }
        Glyph.HEART -> {
            val h = Path().apply {
                moveTo(0.5f * size.width, 0.88f * size.height)
                cubicTo(0.02f * size.width, 0.56f * size.height, 0.12f * size.width, 0.12f * size.height, 0.5f * size.width, 0.3f * size.height)
                cubicTo(0.88f * size.width, 0.12f * size.height, 0.98f * size.width, 0.56f * size.height, 0.5f * size.width, 0.88f * size.height)
                close()
            }
            shape(h, Arcan.Vermilion)
        }
        Glyph.FISH -> {
            shape(Path().apply { addOval(Rect(p(0.12f, 0.34f), Size(size.width * 0.6f, size.height * 0.32f))) }, Arcan.Blue.copy(alpha = 0.45f))
            shape(path(0.7f to 0.5f, 0.94f to 0.3f, 0.94f to 0.7f, close = true), Arcan.Blue.copy(alpha = 0.45f))
            ring(0.26f, 0.46f, 0.03f, fill = Arcan.Ink)
        }
        Glyph.BUTTERFLY -> {
            shape(Path().apply { addOval(Rect(p(0.1f, 0.16f), Size(size.width * 0.38f, size.height * 0.4f))) }, Arcan.Ochre)
            shape(Path().apply { addOval(Rect(p(0.52f, 0.16f), Size(size.width * 0.38f, size.height * 0.4f))) }, Arcan.Ochre)
            shape(Path().apply { addOval(Rect(p(0.18f, 0.5f), Size(size.width * 0.28f, size.height * 0.3f))) }, Arcan.Vermilion)
            shape(Path().apply { addOval(Rect(p(0.54f, 0.5f), Size(size.width * 0.28f, size.height * 0.3f))) }, Arcan.Vermilion)
            line(0.5f, 0.18f, 0.5f, 0.86f)
        }
        Glyph.BUNDLE -> {
            line(0.14f, 0.9f, 0.7f, 0.24f)
            shape(Path().apply { addOval(Rect(p(0.56f, 0.06f), Size(size.width * 0.34f, size.height * 0.3f))) }, Arcan.Vermilion)
        }
    }
}
