package com.tarotcultural.domain.jung

/**
 * La lectura junguiana y posjunguiana del tarot: una relectura del siglo XX,
 * presentada como capítulo de la historia cultural, no como clave de las cartas.
 * Los conceptos llevan su obra de Jung; la asignación carta → arquetipo es de
 * autores posteriores (Nichols, Pollack) o síntesis de ArcanApp, y así se dice.
 */
data class Archetype(val id: String, val name: String, val definition: String, val source: String)

/** Un apartado con título; en el viaje del Loco, con las cartas de la etapa. */
data class JungSection(val title: String, val text: String, val cards: List<String> = emptyList())

data class JungReading(
    val archetypes: List<Archetype>,
    /** El párrafo que abre el capítulo. */
    val text: String,
    /** Los apartados del ensayo (mayores): la imagen, el arquetipo, Jung, el viaje, la discusión. */
    val sections: List<JungSection> = emptyList(),
    /** Tipo psicológico de las figuras de la corte: «Sentimiento introvertido». */
    val type: String? = null
)

data class SuitFunction(val function: String, val text: String, val note: String)

data class JungEssay(val id: String, val title: String, val lead: List<String>, val sections: List<JungSection>)

data class Reference(val reference: String, val note: String)

class JungLayer(
    val intro: List<String>,
    val bibliography: List<Reference>,
    private val archetypes: Map<String, Archetype>,
    private val cards: Map<String, JungReading>,
    private val suits: Map<String, SuitFunction>,
    val essays: List<JungEssay> = emptyList()
) {
    fun reading(cardId: String): JungReading? = cards[cardId]

    /** Para un menor, la función psicológica de su palo («three_of_swords» → espadas). */
    fun suitFunction(cardId: String): SuitFunction? =
        cardId.substringAfter("_of_", "").takeIf { it.isNotEmpty() }?.let { suits[it] }

    fun archetype(id: String): Archetype? = archetypes[id]

    /** El glosario completo, en orden alfabético. */
    val glossary: List<Archetype> get() = archetypes.values.sortedBy { it.name.removePrefix("El ").removePrefix("La ").removePrefix("Lo ") }

    fun essay(id: String): JungEssay? = essays.firstOrNull { it.id == id }

    val archetypeCount: Int get() = archetypes.size
    val cardCount: Int get() = cards.size

    companion object {
        val EMPTY = JungLayer(emptyList(), emptyList(), emptyMap(), emptyMap(), emptyMap())
    }
}
