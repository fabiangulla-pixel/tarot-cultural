package com.tarotcultural.domain.storytelling

import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.TarotNarrative
import com.tarotcultural.domain.normalization.ArcanaNameNormalizer

/**
 * Generador por plantillas y reglas (sin LLM en el MVP).
 *
 * Regla de anclaje: la narración solo usa material presente en la base de
 * conocimiento — temas del catálogo/léxico, `narrativeHooks` y palabras clave
 * de cada ficha. Las plantillas aportan conectores estilísticos, nunca
 * afirmaciones históricas nuevas.
 *
 * Estrategia:
 *  1. Extraer temas de cada carta (catálogo + detección léxica en la ficha).
 *  2. Detectar convergencias (temas compartidos) y contrastes (oposiciones).
 *  3. Ordenar por número de arcano (progresión del "viaje" de los triunfos).
 *  4. Componer 1–3 párrafos en tono cultural-literario.
 */
class RuleBasedNarrativeEngine : TarotNarrativeEngine {

    override fun buildNarrative(cards: List<MajorArcanaKnowledge>): TarotNarrative {
        require(cards.size >= 2) { "La narrativa relacional requiere al menos 2 cartas" }

        val ordered = cards.sortedBy { TarotCatalog.byId(it.cardId)?.number ?: Int.MAX_VALUE }
        val themesByCard = ordered.associate { it.cardId to themesFor(it) }

        val shared = sharedThemes(themesByCard)
        val contrasts = contrastingThemes(themesByCard)
        val connective = (shared + contrasts.flatMap { listOf(it.first, it.second) })
            .distinct()

        val title = buildTitle(ordered, shared, contrasts)
        val paragraphs = buildParagraphs(ordered, shared, contrasts)
        val summary = buildSummary(ordered, shared, contrasts)

        return TarotNarrative(
            title = title,
            summary = summary,
            fullNarrative = paragraphs.joinToString("\n\n"),
            connectiveThemes = connective.map { ThemeLexicon.readable(it) }
        )
    }

    /** Temas de una carta: los del catálogo canónico más los detectados en su ficha. */
    internal fun themesFor(card: MajorArcanaKnowledge): Set<String> {
        val catalogThemes = TarotCatalog.byId(card.cardId)?.culturalThemes.orEmpty()
        val fichaText = (card.symbolicKeywords + card.narrativeHooks + card.visualMotifs)
            .joinToString(" ")
        return (catalogThemes + detectThemes(fichaText)).toSet()
    }

    /** Detección léxica de temas sobre texto libre, con el vocabulario controlado. */
    internal fun detectThemes(text: String): Set<String> {
        val folded = ArcanaNameNormalizer.fold(text)
        return ThemeLexicon.triggers
            .filter { (_, words) -> words.any { it in folded } }
            .keys
    }

    /** Temas presentes en al menos dos cartas del grupo. */
    internal fun sharedThemes(themesByCard: Map<String, Set<String>>): List<String> {
        val counts = mutableMapOf<String, Int>()
        for (themes in themesByCard.values) {
            for (t in themes) counts[t] = (counts[t] ?: 0) + 1
        }
        return counts.filterValues { it >= 2 }.keys.sortedByDescending { counts[it] }
    }

    /**
     * Pares de temas opuestos repartidos entre cartas distintas, ordenados
     * por peso: cuanto más cartas del grupo tocan ambos temas, más central
     * es esa tensión para la lectura (evita elegir un eje anecdótico).
     */
    internal fun contrastingThemes(themesByCard: Map<String, Set<String>>): List<Pair<String, String>> {
        val counts = mutableMapOf<String, Int>()
        for (themes in themesByCard.values) {
            for (t in themes) counts[t] = (counts[t] ?: 0) + 1
        }
        val result = mutableListOf<Pair<String, String>>()
        val entries = themesByCard.entries.toList()
        for (i in entries.indices) {
            for (j in i + 1 until entries.size) {
                for (a in entries[i].value) {
                    for (b in entries[j].value) {
                        if (ThemeLexicon.areOpposed(a, b) &&
                            result.none { it == (a to b) || it == (b to a) }
                        ) {
                            result += a to b
                        }
                    }
                }
            }
        }
        return result.sortedByDescending { (a, b) -> (counts[a] ?: 0) + (counts[b] ?: 0) }
    }

    private fun buildTitle(
        cards: List<MajorArcanaKnowledge>,
        shared: List<String>,
        contrasts: List<Pair<String, String>>
    ): String {
        val axis = when {
            contrasts.isNotEmpty() -> {
                val (a, b) = contrasts.first()
                "entre ${ThemeLexicon.readable(a)} y ${ThemeLexicon.readable(b)}"
            }
            shared.isNotEmpty() -> "bajo el signo de ${ThemeLexicon.readable(shared.first())}".replace("de el ", "del ")
            else -> "en diálogo"
        }
        return joinNames(cards) + ": " + axis
    }

    private fun buildSummary(
        cards: List<MajorArcanaKnowledge>,
        shared: List<String>,
        contrasts: List<Pair<String, String>>
    ): String {
        val names = joinNames(cards, limit = 3)
        return when {
            contrasts.isNotEmpty() -> {
                val (a, b) = contrasts.first()
                "$names componen una secuencia tensada entre ${ThemeLexicon.readable(a)} " +
                    "y ${ThemeLexicon.readable(b)}."
            }
            shared.isNotEmpty() ->
                "$names convergen en torno a ${ThemeLexicon.readable(shared.first())}."
            else ->
                "$names se leen aquí como estaciones de un mismo recorrido cultural."
        }
    }

    private fun buildParagraphs(
        cards: List<MajorArcanaKnowledge>,
        shared: List<String>,
        contrasts: List<Pair<String, String>>
    ): List<String> {
        val paragraphs = mutableListOf<String>()

        // Párrafo 1: apertura con la primera carta y su gancho documentado.
        val first = cards.first()
        val opening = buildString {
            append(joinNames(cards))
            append(
                if (cards.size == 2) " se encuentran en esta lectura como dos figuras de un mismo relato cultural. "
                else " componen una secuencia que la tradición de los triunfos permite leer como un recorrido. "
            )
            append("${withArticle(first.canonicalName)} abre la escena")
            firstHook(first)?.let { append(": ").append(lowercaseFirst(it)) } ?: append(".")
        }
        paragraphs += opening

        // Párrafo 2: desarrollo con las cartas intermedias/última y las tensiones.
        val development = buildString {
            for (card in cards.drop(1)) {
                append("${withArticle(card.canonicalName)} responde")
                firstHook(card)?.let { append(": ").append(lowercaseFirst(it)) } ?: append(".")
                append(" ")
            }
            if (contrasts.isNotEmpty()) {
                val (a, b) = contrasts.first()
                append(
                    "Entre ambas orillas se abre la tensión entre ${ThemeLexicon.readable(a)} " +
                        "y ${ThemeLexicon.readable(b)}, uno de los ejes que la tradición iconográfica " +
                        "del tarot ha vuelto a poner en escena una y otra vez."
                )
            }
        }.trim()
        if (development.isNotEmpty()) paragraphs += development

        // Párrafo 3: cierre con la convergencia documentada.
        if (shared.isNotEmpty()) {
            val sharedReadable = joinList(shared.take(3).map { ThemeLexicon.readable(it) })
            val clues = cards.mapNotNull { card ->
                val words = card.symbolicKeywords + card.visualMotifs + card.narrativeHooks
                val clue = words.firstOrNull { shared.first() in detectThemes(it) } ?: return@mapNotNull null
                "${withArticle(card.canonicalName)} («$clue»)"
            }
            if (clues.size >= 2) {
                paragraphs += "En las fichas, ${ThemeLexicon.readable(shared.first())} aparece en " +
                    joinList(clues.take(3)) + "."
            } else {
                paragraphs += "Los ejes de esta lectura son $sharedReadable."
            }
        }

        return paragraphs.take(3)
    }

    /**
     * Nombre con artículo para usar en una frase. Los mayores ya lo traen
     * («La Torre»); los menores no («Reina de Copas» → «La Reina de Copas»).
     */
    internal fun withArticle(name: String): String = when {
        ARTICLES.any { name.startsWith("$it ") } -> name
        FEMININE_RANKS.any { name.startsWith("$it ") } -> "La $name"
        else -> "El $name"
    }

    /** «La Torre», «La Torre y la Reina de Copas», «A, b y c y otras 2 cartas». */
    internal fun joinNames(cards: List<MajorArcanaKnowledge>, limit: Int = Int.MAX_VALUE): String {
        val names = cards.take(limit).mapIndexed { i, card ->
            val n = withArticle(card.canonicalName)
            if (i == 0) n else n.replaceFirstChar { it.lowercaseChar() }
        }
        val rest = cards.size - names.size
        return when {
            rest == 1 -> names.joinToString(", ") + " y otra carta"
            rest > 1 -> names.joinToString(", ") + " y otras $rest cartas"
            else -> joinList(names)
        }
    }

    /** Enumeración en español: «a», «a y b», «a, b y c». */
    internal fun joinList(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        else -> items.dropLast(1).joinToString(", ") + " y " + items.last()
    }

    private val ARTICLES = listOf("El", "La", "Los", "Las")
    private val FEMININE_RANKS = listOf("Sota", "Reina")

    private fun firstHook(card: MajorArcanaKnowledge): String? =
        card.narrativeHooks.firstOrNull()?.trim()?.trimEnd('.')?.plus(".")

    private fun lowercaseFirst(s: String): String =
        if (s.isEmpty()) s else s[0].lowercaseChar() + s.substring(1)
}
