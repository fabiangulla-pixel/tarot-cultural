package com.tarotcultural.domain.iconography

/**
 * Lupa de símbolos: dónde está cada elemento en la imagen de una carta y qué
 * dice de él la fuente (en el Rider-Waite, A. E. Waite, 1910). Las coordenadas
 * son fracciones de la imagen que se muestra (0 = borde izquierdo o superior).
 */
data class CardLens(val overall: LensNote?, val spots: List<LensSpot>)

/** Lo que la fuente dice de la carta entera. */
data class LensNote(val text: String, val quote: String, val source: String)

/**
 * Un símbolo: su posición, su nombre, la glosa en español y la cita original.
 * Si la fuente no lo comenta, [quote] va vacío y [text] lo dice.
 */
data class LensSpot(
    val x: Float,
    val y: Float,
    val title: String,
    val text: String,
    val quote: String,
    val source: String
)

/** Desplazamiento de la imagen ampliada y dónde queda el símbolo en pantalla. */
data class LensFrame(val translateX: Float, val translateY: Float, val focusX: Float, val focusY: Float)

/**
 * Encuadre de la lupa: amplía la imagen [zoom] veces con origen en la esquina
 * superior izquierda y la desplaza para llevar el símbolo a ([targetX],
 * [targetY]) del visor, sin dejar nunca a la vista nada fuera de la carta. Si
 * el símbolo está cerca de un borde, la imagen se detiene en ese borde y el
 * símbolo queda donde caiga: [LensFrame.focusX]/[LensFrame.focusY] dicen dónde.
 */
fun lensFrame(
    spotX: Float,
    spotY: Float,
    zoom: Float,
    viewWidth: Float,
    viewHeight: Float,
    targetX: Float,
    targetY: Float
): LensFrame {
    require(zoom >= 1f) { "la lupa no reduce: zoom=$zoom" }
    val px = spotX * viewWidth
    val py = spotY * viewHeight
    val tx = (targetX - zoom * px).coerceIn(viewWidth - viewWidth * zoom, 0f)
    val ty = (targetY - zoom * py).coerceIn(viewHeight - viewHeight * zoom, 0f)
    return LensFrame(tx, ty, px * zoom + tx, py * zoom + ty)
}
