package com.tarotcultural.domain.cabala

/** «La cábala y el tarot»: el Árbol, las veintidós letras, la lectura por carta y los ensayos. */
data class CabalaLayer(
    val intro: List<String>,
    val sefirot: List<Sefira>,
    val letters: List<HebrewLetter>,
    val paths: List<TreePath>,
    val cards: Map<String, CabalaReading>,
    val essays: List<CabalaEssay>,
    val bibliography: List<Pair<String, String>>
) {
    private val sefirotById = sefirot.associateBy { it.id }
    private val lettersById = letters.associateBy { it.id }

    fun reading(cardId: String): CabalaReading? = cards[cardId]
    fun sefira(id: String): Sefira? = sefirotById[id]
    fun letter(id: String): HebrewLetter? = lettersById[id]
    fun path(number: Int): TreePath? = paths.firstOrNull { it.number == number }

    /**
     * Qué elemento del Árbol señala un nodo del grafo: `sefira:hod`, `path:p27` o
     * `letter:pe` (que se resuelve en su sendero). null si no está en el Árbol.
     */
    fun focus(nodeId: String?): TreeFocus? {
        val key = nodeId?.substringAfter(':') ?: return null
        return when (nodeId.substringBefore(':')) {
            "sefira" -> sefira(key)?.let { TreeFocus.OnSefira(it) }
            "path" -> key.removePrefix("p").toIntOrNull()?.let(::path)?.let { TreeFocus.OnPath(it) }
            "letter" -> letter(key)?.let { path(it.path) }?.let { TreeFocus.OnPath(it) }
            else -> null
        }
    }

    companion object {
        val EMPTY = CabalaLayer(emptyList(), emptyList(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyList())
    }
}

sealed interface TreeFocus {
    data class OnSefira(val sefira: Sefira) : TreeFocus
    data class OnPath(val path: TreePath) : TreeFocus
}

/** [column]: -1 rigor (izquierda), 0 equilibrio, 1 misericordia (derecha del observador). */
data class Sefira(
    val id: String,
    val number: Int,
    val name: String,
    val hebrew: String,
    val meaning: String,
    val pillar: String,
    val column: Int,
    val planet: String?,
    val sections: List<CabalaSection>,
    val cards: List<String>
) {
    /** Posición en el dibujo, en fracciones del ancho y del alto del Árbol. */
    val x: Float get() = 0.5f + column * 0.36f
    val y: Float get() = ROWS.getValue(number)

    private companion object {
        val ROWS = mapOf(
            1 to 0.05f, 2 to 0.17f, 3 to 0.17f, 4 to 0.39f, 5 to 0.39f,
            6 to 0.51f, 7 to 0.65f, 8 to 0.65f, 9 to 0.78f, 10 to 0.95f
        )
    }
}

data class TreePath(
    val number: Int,
    val from: String,
    val to: String,
    val letter: String,
    val card: String,
    val intelligence: String?
)

data class HebrewLetter(
    val id: String,
    val name: String,
    val hebrew: String,
    val value: Int,
    val meaning: String,
    val kind: String,
    val yetzira: String,
    val text: String,
    val leviGloss: String,
    val leviPage: Int,
    val leviCard: String,
    val goldenDawnCard: String,
    val goldenDawnAstro: String,
    val path: Int
)

data class CabalaSection(val title: String, val text: String, val cards: List<String> = emptyList())
data class CabalaFact(val label: String, val value: String, val node: String)
data class CabalaReading(val focus: String, val facts: List<CabalaFact>, val sections: List<CabalaSection>)
data class CabalaEssay(val id: String, val title: String, val sections: List<CabalaSection>)
