package com.tarotcultural.data.parser

import com.tarotcultural.domain.model.TranscriptSegment
import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import com.tarotcultural.domain.storytelling.ThemeLexicon

/**
 * Segmentador de transcripciones de clase.
 *
 * Acepta tres formatos:
 *  - texto plano (segmenta por párrafos en blanco),
 *  - subtítulos .srt (bloques con marca de tiempo),
 *  - JSON del pipeline Python (`corpus_pipeline/`), ya segmentado.
 *
 * Para cada segmento detecta: cartas mencionadas (vía alias canónicos),
 * temas del léxico controlado y entidades culturales conocidas. Si un
 * segmento no menciona carta alguna, hereda la última carta mencionada
 * dentro de una ventana de arrastre (una clase suele hablar de la misma
 * carta durante varios minutos sin repetir su nombre).
 */
class TranscriptSegmenter(
    private val carryOverWindow: Int = 3
) {

    /** Entidades culturales frecuentes en el corpus; ampliable desde las clases. */
    private val knownEntities = listOf(
        "Court de Gébelin", "Etteilla", "Éliphas Lévi", "Papus", "Oswald Wirth",
        "Arthur Waite", "Pamela Colman Smith", "Aleister Crowley", "Golden Dawn",
        "Visconti", "Sforza", "Bonifacio Bembo", "Marsella", "Nicolas Conver",
        "Petrarca", "Boecio", "Dante", "Italo Calvino", "T. S. Eliot", "Yeats",
        "André Breton", "Jodorowsky", "Durero", "El Bosco", "Bruegel",
        "Edad Media", "Renacimiento", "Ilustración", "Romanticismo", "Surrealismo",
        "Carmina Burana", "La tierra baldía", "El castillo de los destinos cruzados",
        "Arcane 17", "danza macabra", "ars moriendi", "trionfi", "Ferrara", "Milán"
    )

    fun segment(sourceName: String, rawContent: String): List<TranscriptSegment> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return emptyList()
        val blocks: List<RawBlock> = when {
            trimmed.startsWith("[") || trimmed.startsWith("{") -> parsePipelineJson(trimmed)
            looksLikeSrt(trimmed) -> parseSrt(trimmed)
            else -> parsePlainText(trimmed)
        }
        return enrich(sourceName, blocks)
    }

    // ---------- Formatos de entrada ----------

    internal data class RawBlock(
        val text: String,
        val startMillis: Long? = null,
        val endMillis: Long? = null,
        val presetCards: List<String> = emptyList()
    )

    private fun parsePlainText(content: String): List<RawBlock> =
        content.split(Regex("\\r?\\n\\s*\\r?\\n"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .map { RawBlock(it) }

    internal fun looksLikeSrt(content: String): Boolean =
        Regex("\\d{2}:\\d{2}:\\d{2}[,.]\\d{3}\\s*-->\\s*\\d{2}:\\d{2}:\\d{2}[,.]\\d{3}")
            .containsMatchIn(content)

    private fun parseSrt(content: String): List<RawBlock> {
        val timePattern =
            Regex("(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})")
        val blocks = mutableListOf<RawBlock>()
        for (chunk in content.split(Regex("\\r?\\n\\s*\\r?\\n"))) {
            val match = timePattern.find(chunk) ?: continue
            val (h1, m1, s1, ms1, h2, m2, s2, ms2) = match.destructured
            val start = toMillis(h1, m1, s1, ms1)
            val end = toMillis(h2, m2, s2, ms2)
            val text = chunk.substring(match.range.last + 1)
                .lines().joinToString(" ") { it.trim() }.trim()
            if (text.isNotEmpty()) blocks += RawBlock(text, start, end)
        }
        // Los subtítulos son frases muy cortas: se agrupan en ventanas de ~40 s
        // para que cada segmento tenga densidad temática analizable.
        return mergeShortBlocks(blocks, windowMillis = 40_000)
    }

    private fun mergeShortBlocks(blocks: List<RawBlock>, windowMillis: Long): List<RawBlock> {
        if (blocks.isEmpty()) return blocks
        val merged = mutableListOf<RawBlock>()
        var currentText = StringBuilder(blocks.first().text)
        var currentStart = blocks.first().startMillis
        var currentEnd = blocks.first().endMillis
        for (block in blocks.drop(1)) {
            val start = currentStart
            if (start != null && block.startMillis != null &&
                block.startMillis - start < windowMillis
            ) {
                currentText.append(' ').append(block.text)
                currentEnd = block.endMillis
            } else {
                merged += RawBlock(currentText.toString(), currentStart, currentEnd)
                currentText = StringBuilder(block.text)
                currentStart = block.startMillis
                currentEnd = block.endMillis
            }
        }
        merged += RawBlock(currentText.toString(), currentStart, currentEnd)
        return merged
    }

    /**
     * JSON del pipeline Python: lista de objetos con `text` y opcionalmente
     * `start_ms`, `end_ms`, `cards`. Parser manual mínimo para no acoplar el
     * segmentador a kotlinx-serialization en tests JVM puros.
     */
    private fun parsePipelineJson(content: String): List<RawBlock> {
        val objects = Regex("\\{[^{}]*}").findAll(content).map { it.value }
        val blocks = mutableListOf<RawBlock>()
        for (obj in objects) {
            val text = Regex("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(obj)
                ?.groupValues?.get(1)
                ?.replace("\\\"", "\"")?.replace("\\n", " ")
                ?: continue
            val start = Regex("\"start_ms\"\\s*:\\s*(\\d+)").find(obj)?.groupValues?.get(1)?.toLongOrNull()
            val end = Regex("\"end_ms\"\\s*:\\s*(\\d+)").find(obj)?.groupValues?.get(1)?.toLongOrNull()
            val cards = Regex("\"cards\"\\s*:\\s*\\[([^\\]]*)]").find(obj)
                ?.groupValues?.get(1)
                ?.split(',')
                ?.mapNotNull { it.trim().trim('"').ifEmpty { null } }
                .orEmpty()
            if (text.isNotBlank()) blocks += RawBlock(text.trim(), start, end, cards)
        }
        return blocks
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000 + m.toLong() * 60_000 + s.toLong() * 1_000 + ms.toLong()

    // ---------- Enriquecimiento semántico ----------

    private fun enrich(sourceName: String, blocks: List<RawBlock>): List<TranscriptSegment> {
        val segments = mutableListOf<TranscriptSegment>()
        var lastCards: List<String> = emptyList()
        var sinceLastMention = Int.MAX_VALUE

        blocks.forEachIndexed { index, block ->
            val mentioned = block.presetCards.ifEmpty {
                ArcanaNameNormalizer.findMentions(block.text).toList()
            }
            val assigned: List<String>
            if (mentioned.isNotEmpty()) {
                assigned = mentioned
                lastCards = mentioned
                sinceLastMention = 0
            } else {
                if (sinceLastMention < Int.MAX_VALUE) sinceLastMention++
                assigned = if (sinceLastMention <= carryOverWindow) lastCards else emptyList()
            }

            segments += TranscriptSegment(
                segmentId = "$sourceName#${index + 1}",
                sourceName = sourceName,
                startMillis = block.startMillis,
                endMillis = block.endMillis,
                text = block.text,
                assignedCards = assigned,
                themes = detectThemes(block.text),
                entities = detectEntities(block.text)
            )
        }
        return segments
    }

    internal fun detectThemes(text: String): List<String> {
        val folded = ArcanaNameNormalizer.fold(text)
        return ThemeLexicon.triggers
            .filter { (_, words) -> words.any { it in folded } }
            .keys.toList()
    }

    internal fun detectEntities(text: String): List<String> {
        val foldedText = ArcanaNameNormalizer.fold(text)
        return knownEntities.filter { ArcanaNameNormalizer.fold(it) in foldedText }
    }

    /**
     * Clasifica un segmento en la sección de la ficha a la que aporta,
     * según sus marcas léxicas dominantes.
     */
    fun classifySection(segment: TranscriptSegment): KnowledgeSection {
        val folded = ArcanaNameNormalizer.fold(segment.text)
        val scores = mapOf(
            KnowledgeSection.LITERARY to countHits(folded, literaryMarkers),
            KnowledgeSection.PICTORIAL to countHits(folded, pictorialMarkers),
            KnowledgeSection.SOCIAL to countHits(folded, socialMarkers),
            KnowledgeSection.HISTORICAL to countHits(folded, historicalMarkers)
        )
        val best = scores.maxByOrNull { it.value }
        return if (best == null || best.value == 0) KnowledgeSection.HISTORICAL else best.key
    }

    private fun countHits(folded: String, markers: List<String>): Int =
        markers.count { it in folded }

    private val literaryMarkers = listOf(
        "poema", "poeta", "novela", "cuento", "literatura", "literari", "verso",
        "escritor", "libro", "relato", "ensayo", "ficcion"
    )
    private val pictorialMarkers = listOf(
        "pintura", "pintor", "fresco", "grabado", "retablo", "iconografia",
        "miniatura", "ilustracion", "cuadro", "lienzo", "estampa", "xilografia"
    )
    private val socialMarkers = listOf(
        "sociedad", "social", "gremio", "censura", "inquisicion", "corte",
        "pueblo", "ciudad", "prohibicion", "juego de naipes", "impuesto", "clase"
    )
    private val historicalMarkers = listOf(
        "siglo", "edad media", "renacimiento", "historia", "historic", "epoca",
        "medieval", "ducado", "cronica", "documento", "archivo"
    )

    enum class KnowledgeSection { LITERARY, PICTORIAL, HISTORICAL, SOCIAL }
}
