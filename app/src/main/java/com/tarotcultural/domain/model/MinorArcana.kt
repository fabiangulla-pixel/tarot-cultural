package com.tarotcultural.domain.model

/**
 * Catálogo de los 56 arcanos menores, generado por combinación de rango y palo.
 *
 * Ids agnósticos de mazo (`ace_of_cups`, `knight_of_wands`), iguales a los del
 * pipeline de corpus (`corpus_pipeline/arcanos.py`). Los alias cubren español
 * (palos latinos: copas, espadas, oros, bastos), inglés (Rider-Waite-Smith),
 * francés (Marsella), italiano, alemán, portugués y catalán.
 *
 * `number` ordena los menores después de los 22 mayores: 100 + palo * 14 + rango,
 * para que la narrativa siga un orden estable (mayores primero, luego por palo).
 */
object MinorArcana {

    /**
     * Idiomas que se leen en los rótulos, con su conector rango–palo: «Rey de
     * Copas», «King of Cups», «Roi de Coupe», «Re di Coppe», «König der Kelche»,
     * «Rei de Copas» (pt), «Rei de Copes» (ca). Ampliar = añadir una clave aquí
     * y en los nombres de cada palo y rango.
     */
    private val connectors = mapOf(
        "es" to listOf("de"), "en" to listOf("of"), "fr" to listOf("de", "d'"),
        "it" to listOf("di", "de"), "de" to listOf("der"), "pt" to listOf("de"),
        "ca" to listOf("de", "d'")
    )

    enum class Suit(
        val id: String,
        val spanish: String,
        val names: Map<String, List<String>>,
        val symbols: List<String>,
        val themes: List<String>
    ) {
        CUPS(
            "cups", "Copas",
            names = mapOf(
                "es" to listOf("Copas"), "en" to listOf("Cups", "Chalices"),
                "fr" to listOf("Coupe", "Coupes"), "it" to listOf("Coppe"),
                "de" to listOf("Kelche", "Kelch"), "pt" to listOf("Copas"), "ca" to listOf("Copes")
            ),
            symbols = listOf("copa", "agua", "banquete"),
            themes = listOf("deseo", "union", "plenitud")
        ),
        SWORDS(
            "swords", "Espadas",
            names = mapOf(
                "es" to listOf("Espadas"), "en" to listOf("Swords"),
                "fr" to listOf("Épée", "Épées"), "it" to listOf("Spade"),
                "de" to listOf("Schwerter", "Schwert"), "pt" to listOf("Espadas"),
                "ca" to listOf("Espases")
            ),
            symbols = listOf("espada", "aire", "corte"),
            themes = listOf("juicio", "fractura", "eleccion")
        ),
        PENTACLES(
            "pentacles", "Oros",
            names = mapOf(
                "es" to listOf("Oros", "Pentáculos", "Monedas", "Discos"),
                "en" to listOf("Pentacles", "Coins", "Disks", "Discs"),
                "fr" to listOf("Denier", "Deniers", "Pentacles"), "it" to listOf("Denari", "Pentacoli"),
                "de" to listOf("Münzen", "Scheiben", "Pentakel"),
                "pt" to listOf("Ouros", "Pentáculos", "Moedas"), "ca" to listOf("Oros")
            ),
            symbols = listOf("moneda", "tierra", "oficio"),
            themes = listOf("orden", "fecundidad", "tiempo")
        ),
        WANDS(
            "wands", "Bastos",
            names = mapOf(
                "es" to listOf("Bastos", "Varas"), "en" to listOf("Wands", "Rods", "Staves", "Batons"),
                "fr" to listOf("Bâton", "Bâtons"), "it" to listOf("Bastoni"),
                "de" to listOf("Stäbe", "Stab"), "pt" to listOf("Paus", "Bastões"),
                "ca" to listOf("Bastos")
            ),
            symbols = listOf("bastón", "fuego", "brote"),
            themes = listOf("voluntad", "transito", "renovacion")
        )
    }

    private class Rank(val id: String, val value: Int, val names: Map<String, List<String>>)

    private fun rank(id: String, value: Int, vararg names: Pair<String, List<String>>) =
        Rank(id, value, names.toMap())

    private val ranks = listOf(
        rank("ace", 1, "es" to listOf("As"), "en" to listOf("Ace"), "fr" to listOf("As"),
            "it" to listOf("Asso"), "de" to listOf("Ass", "As"), "pt" to listOf("Ás"), "ca" to listOf("As")),
        rank("two", 2, "es" to listOf("Dos"), "en" to listOf("Two"), "fr" to listOf("Deux"),
            "it" to listOf("Due"), "de" to listOf("Zwei"), "pt" to listOf("Dois"), "ca" to listOf("Dos")),
        rank("three", 3, "es" to listOf("Tres"), "en" to listOf("Three"), "fr" to listOf("Trois"),
            "it" to listOf("Tre"), "de" to listOf("Drei"), "pt" to listOf("Três"), "ca" to listOf("Tres")),
        rank("four", 4, "es" to listOf("Cuatro"), "en" to listOf("Four"), "fr" to listOf("Quatre"),
            "it" to listOf("Quattro"), "de" to listOf("Vier"), "pt" to listOf("Quatro"), "ca" to listOf("Quatre")),
        rank("five", 5, "es" to listOf("Cinco"), "en" to listOf("Five"), "fr" to listOf("Cinq"),
            "it" to listOf("Cinque"), "de" to listOf("Fünf"), "pt" to listOf("Cinco"), "ca" to listOf("Cinc")),
        rank("six", 6, "es" to listOf("Seis"), "en" to listOf("Six"), "fr" to listOf("Six"),
            "it" to listOf("Sei"), "de" to listOf("Sechs"), "pt" to listOf("Seis"), "ca" to listOf("Sis")),
        rank("seven", 7, "es" to listOf("Siete"), "en" to listOf("Seven"), "fr" to listOf("Sept"),
            "it" to listOf("Sette"), "de" to listOf("Sieben"), "pt" to listOf("Sete"), "ca" to listOf("Set")),
        rank("eight", 8, "es" to listOf("Ocho"), "en" to listOf("Eight"), "fr" to listOf("Huit"),
            "it" to listOf("Otto"), "de" to listOf("Acht"), "pt" to listOf("Oito"), "ca" to listOf("Vuit")),
        rank("nine", 9, "es" to listOf("Nueve"), "en" to listOf("Nine"), "fr" to listOf("Neuf"),
            "it" to listOf("Nove"), "de" to listOf("Neun"), "pt" to listOf("Nove"), "ca" to listOf("Nou")),
        rank("ten", 10, "es" to listOf("Diez"), "en" to listOf("Ten"), "fr" to listOf("Dix"),
            "it" to listOf("Dieci"), "de" to listOf("Zehn"), "pt" to listOf("Dez"), "ca" to listOf("Deu")),
        rank("page", 11, "es" to listOf("Sota", "Paje", "Princesa"), "en" to listOf("Page", "Princess", "Knave"),
            "fr" to listOf("Valet", "Page"), "it" to listOf("Fante", "Paggio"),
            "de" to listOf("Bube", "Page", "Prinzessin"), "pt" to listOf("Valete", "Pajem"),
            "ca" to listOf("Sota", "Patge")),
        rank("knight", 12, "es" to listOf("Caballo", "Caballero"), "en" to listOf("Knight"),
            "fr" to listOf("Cavalier"), "it" to listOf("Cavallo", "Cavaliere"), "de" to listOf("Ritter"),
            "pt" to listOf("Cavaleiro", "Cavalo"), "ca" to listOf("Cavall", "Cavaller")),
        rank("queen", 13, "es" to listOf("Reina"), "en" to listOf("Queen"), "fr" to listOf("Reine"),
            "it" to listOf("Regina"), "de" to listOf("Königin"), "pt" to listOf("Rainha"), "ca" to listOf("Reina")),
        rank("king", 14, "es" to listOf("Rey"), "en" to listOf("King"), "fr" to listOf("Roi"),
            "it" to listOf("Re"), "de" to listOf("König"), "pt" to listOf("Rei"), "ca" to listOf("Rei"))
    )

    private fun aliasesFor(rank: Rank, suit: Suit): List<String> = buildList {
        for ((lang, links) in connectors) {
            for (r in rank.names[lang].orEmpty()) for (s in suit.names[lang].orEmpty()) {
                for (link in links) add(if (link.endsWith("'")) "$r $link$s" else "$r $link $s")
            }
        }
    }.distinct()

    /** Rango y palo sin conector: así lee el OCR los rótulos «QUEEN of CUPS». */
    private fun ocrAliasesFor(rank: Rank, suit: Suit): List<String> = buildList {
        for (lang in connectors.keys) {
            for (r in rank.names[lang].orEmpty()) for (s in suit.names[lang].orEmpty()) add("$r $s")
        }
    }.distinct()

    val cards: List<MajorArcanaCard> = Suit.entries.flatMapIndexed { suitIndex, suit ->
        ranks.map { rank ->
            MajorArcanaCard(
                cardId = "${rank.id}_of_${suit.id}",
                canonicalName = "${rank.names.getValue("es").first()} de ${suit.spanish}",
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
