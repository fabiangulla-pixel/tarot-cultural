package com.tarotcultural.domain.store

/** La muestra gratuita de la línea de tiempo. */
object TimelineSample {
    /** La carta cuya línea de tiempo está entera también en la versión gratuita. */
    const val OPEN_CARD = "the_moon"

    /**
     * Qué épocas se ven sin comprar: todas en [OPEN_CARD]; en las demás, la más
     * antigua, la que abre la ficha y la más reciente.
     */
    fun openStops(cardId: String, size: Int, preferred: Int): Set<Int> = when {
        size <= 0 -> emptySet()
        cardId == OPEN_CARD -> (0 until size).toSet()
        else -> setOf(0, preferred.coerceIn(0, size - 1), size - 1)
    }

    /** La siguiente época abierta en una dirección (1 o -1), o null si no hay más. */
    fun next(from: Int, step: Int, size: Int, open: (Int) -> Boolean): Int? =
        generateSequence(from + step) { it + step }.takeWhile { it in 0 until size }.firstOrNull(open)
}
