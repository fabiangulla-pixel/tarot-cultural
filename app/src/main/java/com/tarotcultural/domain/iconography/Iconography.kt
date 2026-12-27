package com.tarotcultural.domain.iconography

/** Un mazo histórico, con lo que sus fuentes dicen de él. */
data class DeckInfo(
    val id: String,
    val name: String,
    /** Fecha tal como la dan las fuentes: «c. 1650», «1701-1715». */
    val date: String,
    /** Año aproximado para ordenar; no se muestra. */
    val sortYear: Int,
    val place: String,
    val maker: String,
    val holding: String,
    val tradition: String,
    val note: String
)

/** Cómo dibujó un mazo una carta: imagen (si su licencia lo permite), variante y fuente. */
data class IconographyEntry(
    val deckId: String,
    /** Ruta dentro de assets/iconografia; null si no se puede mostrar la imagen. */
    val image: String?,
    val variant: String?,
    val license: String,
    val sourceUrl: String?
)

/** La línea de tiempo iconográfica de las 78 cartas. */
class Iconography(
    val decks: Map<String, DeckInfo>,
    private val cards: Map<String, List<IconographyEntry>>,
    private val schemes: Map<String, Map<String, CardScheme>> = emptyMap()
) {
    /** La lámina esquemática de una carta en un mazo sin imagen, si la hay. */
    fun scheme(deckId: String, cardId: String): CardScheme? = schemes[deckId]?.get(cardId)

    /** Copia con las láminas esquemáticas de un mazo. */
    fun withSchemes(deckId: String, byCard: Map<String, CardScheme>): Iconography =
        Iconography(decks, cards, schemes + (deckId to byCard))

    /** Las versiones de una carta, de la más antigua a la más reciente. */
    fun timeline(cardId: String): List<Pair<DeckInfo, IconographyEntry>> =
        cards[cardId].orEmpty()
            .mapNotNull { e -> decks[e.deckId]?.let { it to e } }
            .sortedBy { it.first.sortYear }

    val cardCount: Int get() = cards.size

    companion object {
        val EMPTY = Iconography(emptyMap(), emptyMap())

        /**
         * Mazos que abren la ficha, en orden de preferencia: los Marsella
         * clásicos, que fijaron la iconografía que la mayoría reconoce.
         */
        val PREFERRED_DECKS = listOf("dodal", "conver-1760", "marseille", "vieville", "visconti-sforza")

        /**
         * Qué versión mostrar primero: la del mazo preferido con imagen; si
         * ninguno, la primera con imagen; si no hay imágenes, la primera.
         */
        fun preferredIndex(timeline: List<Pair<DeckInfo, IconographyEntry>>): Int {
            if (timeline.isEmpty()) return -1
            for (deck in PREFERRED_DECKS) {
                val i = timeline.indexOfFirst { it.first.id == deck && it.second.image != null }
                if (i >= 0) return i
            }
            val conImagen = timeline.indexOfFirst { it.second.image != null }
            return if (conImagen >= 0) conImagen else 0
        }
    }
}
