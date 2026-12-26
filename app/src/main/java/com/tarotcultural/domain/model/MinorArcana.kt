package com.tarotcultural.domain.model

/**
 * Catálogo de los 56 arcanos menores, generado por combinación de rango y palo.
 *
 * Ids agnósticos de mazo (`ace_of_cups`, `knight_of_wands`), iguales a los del
 * pipeline de corpus (`corpus_pipeline/arcanos.py`). Los alias cubren español
 * (palos latinos: copas, espadas, oros, bastos), inglés (Rider-Waite-Smith),
 * francés (Marsella) e italiano.
 *
 * `number` ordena los menores después de los 22 mayores: 100 + palo * 14 + rango,
 * para que la narrativa siga un orden estable (mayores primero, luego por palo).
 */
object MinorArcana {

    enum class Suit(
        val id: String,
        val spanish: String,
        val es: List<String>,
        val en: List<String>,
        val fr: List<String>,
        val it: List<String>,
        val symbols: List<String>,
        val themes: List<String>
    ) {
        CUPS(
            "cups", "Copas",
            es = listOf("Copas"),
            en = listOf("Cups", "Chalices"),
            fr = listOf("Coupe", "Coupes"),
            it = listOf("Coppe"),
            symbols = listOf("copa", "agua", "banquete"),
            themes = listOf("deseo", "union", "plenitud")
        ),
        SWORDS(
            "swords", "Espadas",
            es = listOf("Espadas"),
            en = listOf("Swords"),
            fr = listOf("Épée", "Épées"),
            it = listOf("Spade"),
            symbols = listOf("espada", "aire", "corte"),
            themes = listOf("juicio", "fractura", "eleccion")
        ),
        PENTACLES(
            "pentacles", "Oros",
            es = listOf("Oros", "Pentáculos", "Monedas", "Discos"),
            en = listOf("Pentacles", "Coins", "Disks", "Discs"),
            fr = listOf("Denier", "Deniers"),
            it = listOf("Denari"),
            symbols = listOf("moneda", "tierra", "oficio"),
            themes = listOf("orden", "fecundidad", "tiempo")
        ),
        WANDS(
            "wands", "Bastos",
            es = listOf("Bastos", "Varas"),
            en = listOf("Wands", "Rods", "Staves", "Batons"),
            fr = listOf("Bâton", "Bâtons"),
            it = listOf("Bastoni"),
            symbols = listOf("bastón", "fuego", "brote"),
            themes = listOf("voluntad", "transito", "renovacion")
        )
    }

    private class Rank(
        val id: String,
        val value: Int,
        val es: List<String>,
        val en: List<String>,
        val fr: List<String>,
        val it: List<String>
    )

    private val ranks = listOf(
        Rank("ace", 1, listOf("As"), listOf("Ace"), listOf("As"), listOf("Asso")),
        Rank("two", 2, listOf("Dos"), listOf("Two"), listOf("Deux"), listOf("Due")),
        Rank("three", 3, listOf("Tres"), listOf("Three"), listOf("Trois"), listOf("Tre")),
        Rank("four", 4, listOf("Cuatro"), listOf("Four"), listOf("Quatre"), listOf("Quattro")),
        Rank("five", 5, listOf("Cinco"), listOf("Five"), listOf("Cinq"), listOf("Cinque")),
        Rank("six", 6, listOf("Seis"), listOf("Six"), listOf("Six"), listOf("Sei")),
        Rank("seven", 7, listOf("Siete"), listOf("Seven"), listOf("Sept"), listOf("Sette")),
        Rank("eight", 8, listOf("Ocho"), listOf("Eight"), listOf("Huit"), listOf("Otto")),
        Rank("nine", 9, listOf("Nueve"), listOf("Nine"), listOf("Neuf"), listOf("Nove")),
        Rank("ten", 10, listOf("Diez"), listOf("Ten"), listOf("Dix"), listOf("Dieci")),
        Rank(
            "page", 11, listOf("Sota", "Paje", "Princesa"),
            listOf("Page", "Princess", "Knave"), listOf("Valet"), listOf("Fante")
        ),
        Rank(
            "knight", 12, listOf("Caballo", "Caballero"),
            listOf("Knight"), listOf("Cavalier"), listOf("Cavallo", "Cavaliere")
        ),
        Rank("queen", 13, listOf("Reina"), listOf("Queen"), listOf("Reine"), listOf("Regina")),
        Rank("king", 14, listOf("Rey"), listOf("King"), listOf("Roi"), listOf("Re"))
    )

    private fun aliasesFor(rank: Rank, suit: Suit): List<String> = buildList {
        for (r in rank.es) for (s in suit.es) add("$r de $s")
        for (r in rank.en) for (s in suit.en) add("$r of $s")
        for (r in rank.fr) for (s in suit.fr) { add("$r de $s"); add("$r d'$s") }
        for (r in rank.it) for (s in suit.it) add("$r di $s")
    }.distinct()

    /** Rango y palo sin conector: así lee el OCR los rótulos «QUEEN of CUPS». */
    private fun ocrAliasesFor(rank: Rank, suit: Suit): List<String> = buildList {
        for ((rs, ss) in listOf(rank.es to suit.es, rank.en to suit.en, rank.fr to suit.fr, rank.it to suit.it)) {
            for (r in rs) for (s in ss) add("$r $s")
        }
    }.distinct()

    val cards: List<MajorArcanaCard> = Suit.entries.flatMapIndexed { suitIndex, suit ->
        ranks.map { rank ->
            MajorArcanaCard(
                cardId = "${rank.id}_of_${suit.id}",
                canonicalName = "${rank.es.first()} de ${suit.spanish}",
                number = 100 + suitIndex * 14 + rank.value,
                aliases = aliasesFor(rank, suit),
                coreSymbols = suit.symbols,
                iconographicMarkers = emptyList(),
                culturalThemes = suit.themes + rankThemes(rank.id),
                ocrAliases = ocrAliasesFor(rank, suit)
            )
        }
    }

    private fun rankThemes(rankId: String): List<String> = when (rankId) {
        "ace" -> listOf("umbral")
        "ten" -> listOf("culminacion")
        "page", "knight" -> listOf("transito")
        "queen", "king" -> listOf("soberania")
        else -> emptyList()
    }

    val ids: Set<String> = cards.map { it.cardId }.toSet()

    /** Palo de un menor, o null si el id no es un menor (ojo: wheel_of_fortune es mayor). */
    fun suitOf(cardId: String): Suit? {
        if (cardId !in ids) return null
        val suitId = cardId.substringAfterLast("_of_")
        return Suit.entries.firstOrNull { it.id == suitId }
    }
}

/** Catálogo completo (22 mayores + 56 menores) para reconocimiento, fichas y UI. */
object TarotCatalog {
    val cards: List<MajorArcanaCard> = CanonicalArcana.cards + MinorArcana.cards

    private val byId: Map<String, MajorArcanaCard> = cards.associateBy { it.cardId }

    fun byId(cardId: String): MajorArcanaCard? = byId[cardId]

    fun isMajor(cardId: String): Boolean = CanonicalArcana.byId(cardId) != null

    /** Rótulo corto para la UI: "Arcano mayor 16" o "Arcano menor · Copas". */
    fun subtitle(cardId: String): String? {
        CanonicalArcana.byId(cardId)?.let { return "Arcano mayor ${it.number}" }
        return MinorArcana.suitOf(cardId)?.let { "Arcano menor · ${it.spanish}" }
    }

    /** Grupos para selectores: mayores y luego un grupo por palo. */
    val groups: List<Pair<String, List<MajorArcanaCard>>> =
        listOf("Arcanos mayores" to CanonicalArcana.cards) +
            MinorArcana.Suit.entries.map { suit ->
                suit.spanish to MinorArcana.cards.filter { it.cardId.endsWith("_of_${suit.id}") }
            }
}
