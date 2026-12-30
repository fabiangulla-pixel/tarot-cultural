package com.tarotcultural.domain.egipto

import com.tarotcultural.domain.cabala.CabalaEssay

/** «Egipto y el mazo Thoth»: el panteón, lo que se dijo de cada carta y los ensayos. */
data class EgiptoLayer(
    val intro: List<String>,
    val gods: List<God>,
    val cards: Map<String, EgyptReading>,
    val essays: List<CabalaEssay>,
    val thoth: List<CabalaEssay>,
    val bibliography: List<Pair<String, String>>
) {
    private val byId = gods.associateBy { it.id }

    /** Admite el identificador suelto (`isis`) o el del nodo de la red (`deity:isis`). */
    fun god(id: String?): God? = byId[id?.substringAfter(':')]
    fun reading(cardId: String): EgyptReading? = cards[cardId]

    companion object {
        val EMPTY = EgiptoLayer(emptyList(), emptyList(), emptyMap(), emptyList(), emptyList(), emptyList())
    }
}

data class God(
    val id: String,
    val name: String,
    val also: String?,
    val role: String,
    /** Pieza del taller que lo muestra; Hermanubis no tiene lámina. */
    val piece: String?,
    val text: String,
    val recognizeTitle: String,
    val recognize: String,
    val source: String,
    val cards: List<String>
) {
    val node: String get() = "deity:$id"
}

/** Lo que un autor dijo de una carta. [source] es la página o el capítulo. */
data class Voice(val title: String, val text: String, val source: String, val gods: List<String>)

/** La misma carta en el mazo de Crowley y Harris. */
data class ThothCard(val name: String, val text: String, val gods: List<String>)

data class EgyptReading(val thoth: ThothCard?, val voices: List<Voice>) {
    val gods: List<String> get() = (thoth?.gods.orEmpty() + voices.flatMap { it.gods }).distinct()
}
