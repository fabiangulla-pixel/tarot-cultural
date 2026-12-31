package com.tarotcultural.domain.normalization

import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.model.MinorArcana
import com.tarotcultural.domain.model.TarotCatalog
import java.text.Normalizer

/**
 * Normaliza cualquier nombre impreso u hablado de un arcano (mayor o menor) a su
 * `cardId` canónico: "Le Mat" → the_fool, "LA PAPESSE" → the_high_priestess,
 * "El Loco" → the_fool. Tolera errores de OCR mediante distancia de edición.
 */
object ArcanaNameNormalizer {

    /** Resultado con score para que el motor de reconocimiento derive confianza. */
    data class Match(val cardId: String, val score: Float) {
        /** Solo se leyó un número romano: los nombres puntúan siempre por encima. */
        val numeralOnly: Boolean get() = score <= NUMERAL_ONLY_SCORE
    }

    private val aliasIndex: Map<String, String> = buildMap {
        for (card in TarotCatalog.cards) {
            put(fold(card.canonicalName), card.cardId)
            for (alias in card.aliases) put(fold(alias), card.cardId)
        }
    }

    /**
     * Alias más formas exclusivas del OCR, en plegado epigráfico ([ocrFold]);
     * solo para [normalizeFuzzy].
     */
    private val ocrIndex: Map<String, String> = buildMap {
        for (card in TarotCatalog.cards) {
            put(ocrFold(card.canonicalName), card.cardId)
            for (alias in card.aliases) putIfAbsent(ocrFold(alias), card.cardId)
        }
        for (card in TarotCatalog.cards) {
            for (alias in card.ocrAliases) putIfAbsent(ocrFold(alias), card.cardId)
        }
    }

    /**
     * Los mismos alias sin espacios: los rótulos de Marsella pegan el artículo
     * («LAMOVREVX», «LEMPEREVR») y el OCR a veces junta o parte palabras.
     */
    private val compactIndex: Map<String, String> = buildMap {
        for ((alias, cardId) in ocrIndex) putIfAbsent(alias.replace(" ", ""), cardId)
    }

    /** Puntaje de un número romano sin nombre: por debajo del umbral de revisión. */
    const val NUMERAL_ONLY_SCORE = 0.5f

    private val romanNumerals = mapOf(
        "0" to 0, "I" to 1, "II" to 2, "III" to 3, "IIII" to 4, "IV" to 4,
        "V" to 5, "VI" to 6, "VII" to 7, "VIII" to 8, "IX" to 9, "VIIII" to 9,
        "X" to 10, "XI" to 11, "XII" to 12, "XIII" to 13, "XIV" to 14, "XIIII" to 14,
        "XV" to 15, "XVI" to 16, "XVII" to 17, "XVIII" to 18, "XIX" to 19, "XVIIII" to 19,
        "XX" to 20, "XXI" to 21, "XXII" to 0
    )

    /** Pliega mayúsculas, acentos, puntuación y espacios redundantes. */
    fun fold(raw: String): String {
        val noAccents = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return noAccents.lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Plegado para rótulos impresos: además de [fold], iguala V/U e I/J, como
     * hacen las grafías antiguas de Marsella («LE BATELEVR», «LA LVNE»,
     * «LE IUGEMENT»), y ß/ss («Die Mäßigkeit»). Se aplica igual al alias y al
     * texto leído, así que no altera ninguna otra coincidencia.
     */
    fun ocrFold(raw: String): String =
        fold(raw.replace("ß", "ss")).replace('v', 'u').replace('j', 'i')

    /** Coincidencia exacta de alias (tras plegado). */
    fun normalize(raw: String): String? = aliasIndex[fold(raw)]

    /**
     * Coincidencia tolerante para texto de OCR: exacta primero; si no,
     * la distancia de Levenshtein relativa más baja bajo el umbral.
     */
    fun normalizeFuzzy(raw: String, maxRelativeDistance: Float = 0.34f): Match? {
        val folded = ocrFold(raw)
        if (folded.isBlank()) return null
        ocrIndex[folded]?.let { return Match(it, 1.0f) }
        // Sin espacios solo si queda una palabra larga: «la» + «lune» sí, «de» no.
        val compact = folded.replace(" ", "")
        if (compact.length >= 6) compactIndex[compact]?.let { return Match(it, 0.95f) }
        // Un número solo nunca basta: la numeración cambia según el mazo
        // (VIII y XI se cruzan entre Marsella y Waite; el X es la Rueda en
        // Marsella y el Carro en la Minchiate). Siempre queda «a revisar».
        romanNumerals[raw.trim().uppercase()]?.let { number ->
            CanonicalArcana.byNumber(number)?.let { return Match(it.cardId, NUMERAL_ONLY_SCORE) }
        }

        var best: Match? = null
        val words = folded.split(' ')
        for ((alias, cardId) in ocrIndex) {
            if (cardId in MinorArcana.ids) {
                // Un menor solo se acepta si el texto tiene sus mismas palabras
                // (rango + palo, con o sin conector): "de copas" no es "as de copas".
                val aliasWords = alias.split(' ')
                if (aliasWords.size != words.size) continue
                // El rango admite como mucho un error de OCR ("KlNG"), y ninguno
                // si es corto (as, re, rey, dos...): "de" no puede volverse "diez".
                val rankTolerance = if (aliasWords[0].length <= 3) 0 else 1
                if (levenshtein(aliasWords[0], words[0]) > rankTolerance) continue
            }
            val distance = levenshtein(folded, alias)
            val relative = distance.toFloat() / maxOf(folded.length, alias.length)
            if (relative <= maxRelativeDistance) {
                val score = 1.0f - relative
                if (best == null || score > best.score) best = Match(cardId, score)
            }
        }
        return best
    }

    /** Busca menciones de arcanos dentro de un texto largo (transcripciones). */
    fun findMentions(text: String): Set<String> {
        val folded = fold(text)
        val padded = " $folded "
        return aliasIndex.entries
            .filter { (alias, _) -> " $alias " in padded }
            .map { it.value }
            .toSet()
    }

    internal fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
            }
            val swap = previous; previous = current; current = swap
        }
        return previous[b.length]
    }
}
