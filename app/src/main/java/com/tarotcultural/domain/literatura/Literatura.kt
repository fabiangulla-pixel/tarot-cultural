package com.tarotcultural.domain.literatura

/**
 * Las cartas en la literatura, la filosofía y la cultura popular: una ficha por obra
 * (la escena, resumida) y, por carta, qué hace el autor con ella. Solo hechos
 * comprobados en el texto o en la fuente que se cita.
 */
enum class Scope { LITERATURE, PHILOSOPHY, POPULAR }

data class Work(
    val id: String,
    val title: String,
    val author: String,
    val year: String,
    val kind: String,
    val scope: Scope,
    val source: String,
    val scene: String
)

/** Una carta dentro de una obra: la obra y el papel que cumple en ella. */
data class Appearance(val work: Work, val role: String)

class LiteraturaLayer(private val byCard: Map<String, List<Appearance>>) {
    fun appearances(cardId: String): List<Appearance> = byCard[cardId].orEmpty()

    /** Literatura y filosofía: el capítulo «Ecos literarios y filosóficos». */
    fun letters(cardId: String) = appearances(cardId).filter { it.work.scope != Scope.POPULAR }

    /** Cine, música, juegos, arte: el capítulo «Cultura popular». */
    fun popular(cardId: String) = appearances(cardId).filter { it.work.scope == Scope.POPULAR }

    companion object {
        val EMPTY = LiteraturaLayer(emptyMap())
    }
}
