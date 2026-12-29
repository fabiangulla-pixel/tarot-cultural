package com.tarotcultural.ui.theme

import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.model.MinorArcana
import kotlin.math.cos
import kotlin.math.sin

/** Filete con rombo central: separa bloques como en un libro impreso. */
@Composable
fun Ornament(modifier: Modifier = Modifier, color: Color = Arcan.RuleStrong) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(color))
        Canvas(Modifier.padding(horizontal = 10.dp).size(8.dp)) {
            val p = Path().apply {
                moveTo(size.width / 2, 0f); lineTo(size.width, size.height / 2)
                lineTo(size.width / 2, size.height); lineTo(0f, size.height / 2); close()
            }
            drawPath(p, color)
        }
        Box(Modifier.weight(1f).height(1.dp).background(color))
    }
}

/** Rótulo en versalitas espaciadas, dorado: «ARCANO MAYOR · XVI». */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Arcan.Vermilion) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

/** Barra superior mínima: volver + título opcional. */
@Composable
fun TopBar(onBack: () -> Unit, title: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Arcan.Vermilion)
        }
        if (title != null) {
            Eyebrow(title, color = Arcan.InkSoft)
        }
    }
}

fun romanNumeral(n: Int): String {
    if (n == 0) return "0"
    val table = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    var rest = n
    return buildString {
        for ((value, symbol) in table) while (rest >= value) { append(symbol); rest -= value }
    }
}

/**
 * Miniatura de carta: marco a tinta con el número romano (mayores) o el
 * símbolo del palo (menores). No reproduce ningún mazo: es un emblema propio.
 */
@Composable
fun CardEmblem(cardId: String, modifier: Modifier = Modifier, width: Dp = 44.dp, selected: Boolean = false) {
    val shape = RoundedCornerShape(width * 0.12f)
    val major = CanonicalArcana.byId(cardId)
    Box(
        modifier = modifier
            .width(width)
            .aspectRatio(0.58f)
            .background(if (selected) Arcan.PaperHigh else Arcan.Card, shape)
            .border(BorderStroke(1.dp, if (selected) Arcan.Ink else Arcan.RuleStrong), shape)
            .padding(width * 0.09f)
            .border(BorderStroke(0.5.dp, Arcan.RuleStrong.copy(alpha = 0.6f)), RoundedCornerShape(width * 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        if (major != null) {
            val numeral = romanNumeral(major.number)
            // Los numerales largos (XVIII, XXI) se encogen para no tocar el marco.
            val factor = when (numeral.length) {
                in 0..2 -> 0.34f
                3 -> 0.30f
                4 -> 0.25f
                else -> 0.21f
            }
            Text(
                numeral,
                style = emblemStyle((width.value * factor).sp),
                maxLines = 1,
                softWrap = false,
                color = Arcan.Ink
            )
        } else {
            MinorArcana.suitOf(cardId)?.let { suit ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SuitGlyph(suit, Modifier.width(width * 0.42f))
                    Text(
                        minorRankLabel(cardId),
                        style = emblemStyle((width.value * 0.2f).sp),
                        color = Arcan.Ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun emblemStyle(size: TextUnit) = TextStyle(
    fontFamily = Cormorant,
    fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "lnum",
    fontSize = size,
    lineHeight = size * 1.2f
)

/** Rango de un menor como en el mazo Waite-Smith: números romanos y figuras por nombre. */
fun minorRankLabel(cardId: String): String = when (cardId.substringBefore("_of_")) {
    "ace" -> "As"
    "two" -> "II"
    "three" -> "III"
    "four" -> "IV"
    "five" -> "V"
    "six" -> "VI"
    "seven" -> "VII"
    "eight" -> "VIII"
    "nine" -> "IX"
    "ten" -> "X"
    "page" -> "Sota"
    "knight" -> "Caballo"
    "queen" -> "Reina"
    "king" -> "Rey"
    else -> ""
}

/** Símbolos de los cuatro palos dibujados a trazo, en oro. */
@Composable
fun SuitGlyph(suit: MinorArcana.Suit, modifier: Modifier = Modifier, color: Color = Arcan.Ink) {
    Canvas(modifier.aspectRatio(1f)) {
        val stroke = Stroke(width = size.minDimension * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (suit) {
            MinorArcana.Suit.CUPS -> drawCup(color, stroke)
            MinorArcana.Suit.SWORDS -> drawSword(color, stroke)
            MinorArcana.Suit.PENTACLES -> drawPentacle(color, stroke)
            MinorArcana.Suit.WANDS -> drawWand(color, stroke)
        }
    }
}

private fun DrawScope.drawCup(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val bowl = Path().apply {
        moveTo(w * 0.2f, h * 0.12f)
        lineTo(w * 0.8f, h * 0.12f)
        cubicTo(w * 0.8f, h * 0.45f, w * 0.65f, h * 0.55f, w * 0.5f, h * 0.55f)
        cubicTo(w * 0.35f, h * 0.55f, w * 0.2f, h * 0.45f, w * 0.2f, h * 0.12f)
        close()
    }
    drawPath(bowl, color, style = stroke)
    drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.82f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.3f, h * 0.86f), Offset(w * 0.7f, h * 0.86f), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawSword(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val blade = Path().apply {
        moveTo(w * 0.5f, h * 0.06f)
        lineTo(w * 0.58f, h * 0.2f); lineTo(w * 0.58f, h * 0.66f)
        lineTo(w * 0.42f, h * 0.66f); lineTo(w * 0.42f, h * 0.2f); close()
    }
    drawPath(blade, color, style = stroke)
    drawLine(color, Offset(w * 0.24f, h * 0.68f), Offset(w * 0.76f, h * 0.68f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.5f, h * 0.7f), Offset(w * 0.5f, h * 0.88f), stroke.width, StrokeCap.Round)
    drawCircle(color, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.93f))
}

private fun DrawScope.drawPentacle(color: Color, stroke: Stroke) {
    val c = Offset(size.width / 2, size.height / 2)
    val r = size.minDimension * 0.44f
    drawCircle(color, radius = r, center = c, style = stroke)
    val inner = r * 0.82f
    val pts = (0 until 5).map { i ->
        val a = Math.toRadians(-90.0 + i * 144.0)
        Offset(c.x + inner * cos(a).toFloat(), c.y + inner * sin(a).toFloat())
    }
    val star = Path().apply {
        moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close()
    }
    drawPath(star, color, style = Stroke(width = stroke.width * 0.8f, join = StrokeJoin.Round))
}

private fun DrawScope.drawWand(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    drawLine(color, Offset(w * 0.32f, h * 0.9f), Offset(w * 0.68f, h * 0.1f), stroke.width * 1.3f, StrokeCap.Round)
    // brotes
    drawLine(color, Offset(w * 0.55f, h * 0.38f), Offset(w * 0.72f, h * 0.34f), stroke.width, StrokeCap.Round)
    drawLine(color, Offset(w * 0.45f, h * 0.6f), Offset(w * 0.3f, h * 0.52f), stroke.width, StrokeCap.Round)
    drawCircle(color, radius = w * 0.045f, center = Offset(w * 0.74f, h * 0.33f))
    drawCircle(color, radius = w * 0.045f, center = Offset(w * 0.28f, h * 0.51f))
}

/** Marcas de esquina doradas para encuadrar la carta en la cámara. */
fun DrawScope.drawCornerMarks(topLeft: Offset, frame: Size, color: Color, length: Float, width: Float) {
    val (x, y) = topLeft
    val r = x + frame.width; val b = y + frame.height
    fun l(a: Offset, c: Offset) = drawLine(color, a, c, width, StrokeCap.Round)
    l(Offset(x, y), Offset(x + length, y)); l(Offset(x, y), Offset(x, y + length))
    l(Offset(r, y), Offset(r - length, y)); l(Offset(r, y), Offset(r, y + length))
    l(Offset(x, b), Offset(x + length, b)); l(Offset(x, b), Offset(x, b - length))
    l(Offset(r, b), Offset(r - length, b)); l(Offset(r, b), Offset(r, b - length))
}

/**
 * Alto máximo del contenido de una hoja inferior: la hoja crece hasta quedar
 * justo debajo de la barra de estado, nunca detrás del reloj. Cuando es corta
 * no añade ningún margen.
 */
@Composable
fun Modifier.sheetMaxHeight(): Modifier {
    val density = LocalDensity.current
    val rootHeightPx = LocalView.current.rootView.height
    val windowHeight: Dp = with(density) { rootHeightPx.toDp() }
    val statusBar: Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 72 dp: el asa de arrastre que la hoja dibuja encima del contenido, más aire bajo el reloj.
    // Antes del primer dibujo la raíz mide 0: entonces no se limita nada.
    if (rootHeightPx <= 0) return this
    return heightIn(max = maxOf(windowHeight - statusBar - 72.dp, 200.dp))
}
