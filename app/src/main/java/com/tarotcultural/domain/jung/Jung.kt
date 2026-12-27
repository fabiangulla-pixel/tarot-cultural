package com.tarotcultural.domain.jung

/**
 * La lectura junguiana y posjunguiana del tarot: una relectura del siglo XX,
 * presentada como capítulo de la historia cultural, no como clave de las cartas.
 * Los conceptos llevan su obra de Jung; la asignación carta → arquetipo es de
 * autores posteriores (Nichols, Pollack) y así se dice.
 */
data class Archetype(val id: String, val name: String, val definition: String, val source: String)

data class JungReading(val archetypes: List<Archetype>, val text: String)

data class SuitFunction(val function: String, val text: String, val note: String)

class JungLayer(
    val intro: List<String>,
    val references: List<String>,
    private val archetypes: Map<String, Archetype>,
    private val cards: Map<String, JungReading>,
    private val suits: Map<String, SuitFunction>
) {
    fun reading(cardId: String): JungReading? = cards[cardId]

    /** Para un menor, la función psicológica de su palo («three_of_swords» → espadas). */
    fun suitFunction(cardId: String): SuitFunction? =
        cardId.substringAfter("_of_", "").takeIf { it.isNotEmpty() }?.let { suits[it] }

    fun archetype(id: String): Archetype? = archetypes[id]

    val archetypeCount: Int get() = archetypes.size
    val cardCount: Int get() = cards.size

    companion object {
        val EMPTY = JungLayer(emptyList(), emptyList(), emptyMap(), emptyMap(), emptyMap())
    }
}
