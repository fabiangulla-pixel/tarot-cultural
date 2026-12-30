package com.tarotcultural.domain.iconography

/**
 * Lupa de símbolos: dónde está cada elemento en la imagen de una carta y qué
 * dice de él la fuente (en el Rider-Waite, A. E. Waite, 1910). Las coordenadas
 * son fracciones de la imagen que se muestra (0 = borde izquierdo o superior).
 *
 * [goldenDawn]: el título de la carta en el Libro T (solo las numeradas, 2 a 10).
 * [compare]: con qué mazo anterior compararla y por qué.
 */
data class CardLens(
    val overall: LensNote?,
    val spots: List<LensSpot>,
    val goldenDawn: LensNote? = null,
    val compare: LensCompare? = null
)

/** Lo que una fuente dice de la carta entera. */
data class LensNote(val text: String, val quote: String, val source: String)

/** El mazo con que comparar la carta y la razón. */
data class LensCompare(val deckId: String, val note: String)

/** De dónde sale lo que dice un símbolo: el color de su marca en la lupa. */
enum class LensKind {
    /** Glosa de la fuente, con su cita. */
    SOURCE,

    /** Lo que se ve en la imagen; la fuente no lo comenta. */
    SEEN,

    /** Comparación con otro mazo. */
    COMPARISON;

    companion object {
        fun parse(s: String?): LensKind = when (s) {
            "visto" -> SEEN
            "comparacion" -> COMPARISON
            else -> SOURCE
        }
    }
}

/**
 * Un símbolo: su posición, su nombre, la glosa en español y la cita original.
 * Si la fuente no lo comenta, [quote] va vacío y [kind] es [LensKind.SEEN].
 * [motif]: motivo compartido con otras cartas (el sol, el perro…), si lo hay.
 */
data class LensSpot(
    val x: Float,
    val y: Float,
    val title: String,
    val text: String,
    val quote: String,
    val source: String,
    val kind: LensKind = if (quote.isBlank()) LensKind.SEEN else LensKind.SOURCE,
    val motif: String? = null
)

/** Un símbolo de otra carta con el mismo motivo. */
data class MotifHit(val cardId: String, val spotIndex: Int)

/**
 * Índice de motivos de un mazo: para cada motivo, las cartas donde aparece y en
 * qué símbolo, en el orden de [order] (el del catálogo).
 */
fun motifIndex(lenses: Map<String, CardLens>, order: List<String>): Map<String, List<MotifHit>> {
    val pos = order.withIndex().associate { (i, id) -> id to i }
    val out = mutableMapOf<String, MutableList<MotifHit>>()
    lenses.entries.sortedBy { pos[it.key] ?: Int.MAX_VALUE }.forEach { (cardId, lens) ->
        val vistos = mutableSetOf<String>()
        lens.spots.forEachIndexed { i, s ->
            val m = s.motif ?: return@forEachIndexed
            // Un motivo cuenta una vez por carta: la primera vez que aparece.
            if (vistos.add(m)) out.getOrPut(m) { mutableListOf() } += MotifHit(cardId, i)
        }
    }
    return out
}

/**
 * Cuánto se queda el recorrido guiado en un símbolo: lo que tarda en leerse su
 * glosa (unas 15 letras por segundo), entre 4 y 12 segundos.
 */
fun tourDwellMillis(text: String): Long = (2500L + text.length * 65L).coerceIn(4000L, 12000L)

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
