package com.tarotcultural.domain.tiradas

import com.tarotcultural.domain.cabala.CabalaEssay

/**
 * Un lugar de una tirada: qué papel cumple según su fuente y un ejemplo con una
 * historia conocida. [x] e [y] son el centro de la carta, en fracciones del dibujo.
 */
data class SpreadPosition(
    val name: String,
    val text: String,
    val example: String,
    val x: Float,
    val y: Float,
    /** Va atravesada sobre la anterior, como la segunda de la cruz celta. */
    val crossing: Boolean
)

data class Spread(
    val id: String,
    val name: String,
    val short: String,
    val source: String,
    val text: List<String>,
    /** La historia de los ejemplos. */
    val story: String,
    /** Alto del dibujo respecto de su ancho. */
    val height: Float,
    val positions: List<SpreadPosition>
)

/**
 * Las tiradas como formas de ordenar un relato. Es un capítulo de historia: no baraja, no
 * saca cartas y no interpreta nada para quien lee.
 */
class TiradasLayer(
    val intro: List<String>,
    val spreads: List<Spread>,
    val essays: List<CabalaEssay>,
    val bibliography: List<Pair<String, String>>
) {
    fun spread(id: String): Spread? = spreads.firstOrNull { it.id == id }

    companion object {
        val EMPTY = TiradasLayer(emptyList(), emptyList(), emptyList(), emptyList())
    }
}
