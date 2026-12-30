package com.tarotcultural.domain.iconography

import com.tarotcultural.domain.model.TarotCatalog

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

/** Una estampa concreta: qué carta, de qué mazo y con qué imagen. */
data class DailyPrint(val cardId: String, val deck: DeckInfo, val entry: IconographyEntry)

/** La línea de tiempo iconográfica de las 78 cartas. */
class Iconography(
    val decks: Map<String, DeckInfo>,
    private val cards: Map<String, List<IconographyEntry>>,
    private val schemes: Map<String, Map<String, CardScheme>> = emptyMap(),
    private val lenses: Map<String, Map<String, CardLens>> = emptyMap(),
    private val motifNames: Map<String, String> = emptyMap()
) {
    /** La lupa de símbolos de una carta en un mazo, si la hay. */
    fun lens(deckId: String, cardId: String): CardLens? = lenses[deckId]?.get(cardId)

    /** Copia con la lupa de símbolos de un mazo y los nombres de sus motivos. */
    fun withLenses(deckId: String, byCard: Map<String, CardLens>, motifs: Map<String, String> = emptyMap()): Iconography =
        Iconography(decks, cards, schemes, lenses + (deckId to byCard), motifNames + motifs)

    private val motifs: Map<String, Map<String, List<MotifHit>>> by lazy {
        val order = TarotCatalog.cards.map { it.cardId }
        lenses.mapValues { (_, byCard) -> motifIndex(byCard, order) }
    }

    /** Nombre para mostrar de un motivo («el sol»); null si no se conoce. */
    fun motifName(motif: String): String? = motifNames[motif]

    /** Las otras cartas del mazo donde aparece el motivo, en el orden del catálogo. */
    fun motifHits(deckId: String, motif: String, exceptCard: String): List<MotifHit> =
        motifs[deckId]?.get(motif).orEmpty().filter { it.cardId != exceptCard }

    /** La imagen de una carta en un mazo, si se puede mostrar. */
    fun entry(deckId: String, cardId: String): IconographyEntry? =
        cards[cardId]?.firstOrNull { it.deckId == deckId && it.image != null }

    /**
     * La versión de una carta que se puede mirar con lupa: la primera con
     * imagen y con símbolos marcados. Sin imagen no hay lupa, porque las
     * coordenadas son de la imagen.
     */
    fun lensVersion(cardId: String): Pair<DeckInfo, IconographyEntry>? =
        timeline(cardId).firstOrNull { (deck, entry) -> entry.image != null && lens(deck.id, cardId) != null }

    /** La lámina esquemática de una carta en un mazo sin imagen, si la hay. */
    fun scheme(deckId: String, cardId: String): CardScheme? = schemes[deckId]?.get(cardId)

    /** Copia con las láminas esquemáticas de un mazo. */
    fun withSchemes(deckId: String, byCard: Map<String, CardScheme>): Iconography =
        Iconography(decks, cards, schemes + (deckId to byCard), lenses, motifNames)

    /** Las versiones de una carta, de la más antigua a la más reciente. */
    fun timeline(cardId: String): List<Pair<DeckInfo, IconographyEntry>> =
        cards[cardId].orEmpty()
            .mapNotNull { e -> decks[e.deckId]?.let { it to e } }
            .sortedBy { it.first.sortYear }

    val cardCount: Int get() = cards.size

    /** Los mazos de la línea de tiempo, del más antiguo al más reciente. */
    val decksByDate: List<DeckInfo> get() = decks.values.sortedBy { it.sortYear }

    /**
     * Las cartas que un mazo tiene en el índice, en el orden que se pase
     * (el del catálogo: mayores y luego los cuatro palos).
     */
    fun deckCards(deckId: String, order: List<String>): List<Pair<String, IconographyEntry>> =
        order.mapNotNull { cardId -> cards[cardId]?.firstOrNull { it.deckId == deckId }?.let { cardId to it } }

    /**
     * La estampa del día: una carta con imagen, la misma durante todo el día y
     * distinta al siguiente. Recorre las estampas en un orden barajado fijo
     * para que días seguidos no caigan en la misma carta ni en el mismo mazo.
     */
    fun dailyPrint(epochDay: Long): DailyPrint? {
        val pool = cards.entries.sortedBy { it.key }.flatMap { (cardId, entries) ->
            entries.filter { it.image != null && decks.containsKey(it.deckId) }.map { cardId to it }
        }
        if (pool.isEmpty()) return null
        val shuffled = pool.shuffled(kotlin.random.Random(SHUFFLE_SEED))
        val (cardId, entry) = shuffled[Math.floorMod(epochDay, shuffled.size.toLong()).toInt()]
        return DailyPrint(cardId, decks.getValue(entry.deckId), entry)
    }

    companion object {
        private const val SHUFFLE_SEED = 1392L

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
