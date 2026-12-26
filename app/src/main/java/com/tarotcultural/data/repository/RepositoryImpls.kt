package com.tarotcultural.data.repository

import android.content.Context
import com.tarotcultural.data.local.KnowledgeEntity
import com.tarotcultural.data.local.SegmentEntity
import com.tarotcultural.data.local.TarotDatabase
import com.tarotcultural.data.parser.TranscriptSegmenter
import com.tarotcultural.domain.model.CorpusStatus
import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.TranscriptSegment
import com.tarotcultural.domain.repository.CardKnowledgeRepository
import com.tarotcultural.domain.repository.CorpusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Carga la semilla curada de conocimiento desde assets (mayores + menores). */
object SeedKnowledgeLoader {
    private val json = Json { ignoreUnknownKeys = true }

    /** Fichas de los 22 mayores (obligatoria) y de los 56 menores (si existe). */
    private val assets = listOf("seed_knowledge.json" to true, "seed_minors.json" to false)

    fun load(context: Context): List<MajorArcanaKnowledge> = assets.flatMap { (name, required) ->
        try {
            context.assets.open(name).bufferedReader().use { reader ->
                json.decodeFromString<List<MajorArcanaKnowledge>>(reader.readText())
            }
        } catch (e: java.io.FileNotFoundException) {
            if (required) throw e else emptyList()
        }
    }
}

private fun KnowledgeEntity.toDomain() = MajorArcanaKnowledge(
    cardId, canonicalName, alternativeNames, symbolicKeywords, visualMotifs,
    literaryContexts, pictorialContexts, historicalContexts, socialContexts,
    longDescription, academicSummary, narrativeHooks, sourceSegments
)

private fun MajorArcanaKnowledge.toEntity() = KnowledgeEntity(
    cardId, canonicalName, alternativeNames, symbolicKeywords, visualMotifs,
    literaryContexts, pictorialContexts, historicalContexts, socialContexts,
    longDescription, academicSummary, narrativeHooks, sourceSegments
)

private fun SegmentEntity.toDomain() = TranscriptSegment(
    segmentId, sourceName, startMillis, endMillis, text, assignedCards, themes, entities
)

private fun TranscriptSegment.toEntity() = SegmentEntity(
    segmentId, sourceName, startMillis, endMillis, text, assignedCards, themes, entities
)

/**
 * Repositorio de fichas: Room como fuente de verdad; en el primer arranque
 * siembra la base con `assets/seed_knowledge.json`.
 */
class RoomCardKnowledgeRepository(
    private val db: TarotDatabase,
    private val seedProvider: () -> List<MajorArcanaKnowledge>
) : CardKnowledgeRepository {

    @Volatile private var seeded = false

    /**
     * Siembra las fichas de la semilla que falten en la base. No pisa las que
     * ya existen (pueden estar enriquecidas con el corpus); así una versión
     * nueva que trae más cartas (p. ej. los menores) las agrega sin borrar nada.
     */
    suspend fun seedIfEmpty() {
        if (seeded) return
        val seed = seedProvider()
        val existing = db.knowledgeDao().byIds(seed.map { it.cardId }).map { it.cardId }.toSet()
        val missing = seed.filter { it.cardId !in existing }
        if (missing.isNotEmpty()) db.knowledgeDao().upsertAll(missing.map { it.toEntity() })
        seeded = true
    }

    override suspend fun knowledgeFor(cardId: String): MajorArcanaKnowledge? {
        seedIfEmpty()
        return db.knowledgeDao().byId(cardId)?.toDomain()
    }

    override suspend fun knowledgeFor(cardIds: List<String>): List<MajorArcanaKnowledge> {
        seedIfEmpty()
        val byId = db.knowledgeDao().byIds(cardIds).associateBy { it.cardId }
        // Conserva el orden pedido (el orden de detección importa en la lectura).
        return cardIds.mapNotNull { byId[it]?.toDomain() }
    }

    override fun observeAll(): Flow<List<MajorArcanaKnowledge>> =
        db.knowledgeDao().observeAll().map { list -> list.map { it.toDomain() } }
}

/**
 * Repositorio del corpus: segmenta la transcripción, persiste los segmentos
 * y FUSIONA su contenido en las fichas de las cartas asignadas, clasificando
 * cada segmento en la sección (literaria/pictórica/histórica/social) que le
 * corresponde. Cada aporte queda trazado en `sourceSegments`.
 */
class RoomCorpusRepository(
    private val db: TarotDatabase,
    private val segmenter: TranscriptSegmenter,
    private val knowledgeRepository: RoomCardKnowledgeRepository
) : CorpusRepository {

    override suspend fun ingestTranscript(
        sourceName: String,
        rawContent: String
    ): List<TranscriptSegment> {
        knowledgeRepository.seedIfEmpty()
        val segments = segmenter.segment(sourceName, rawContent)
        if (segments.isEmpty()) return emptyList()
        db.segmentDao().upsertAll(segments.map { it.toEntity() })
        mergeIntoKnowledge(segments)
        return segments
    }

    private suspend fun mergeIntoKnowledge(segments: List<TranscriptSegment>) {
        val byCard = mutableMapOf<String, MutableList<TranscriptSegment>>()
        for (segment in segments) {
            for (cardId in segment.assignedCards) {
                byCard.getOrPut(cardId) { mutableListOf() }.add(segment)
            }
        }
        val updated = mutableListOf<KnowledgeEntity>()
        for ((cardId, cardSegments) in byCard) {
            val current = db.knowledgeDao().byId(cardId)?.toDomain() ?: continue
            var merged = current
            for (segment in cardSegments) {
                if (segment.segmentId in merged.sourceSegments) continue
                val excerpt = segment.text.take(600).trim()
                merged = when (segmenter.classifySection(segment)) {
                    TranscriptSegmenter.KnowledgeSection.LITERARY ->
                        merged.copy(literaryContexts = merged.literaryContexts + excerpt)
                    TranscriptSegmenter.KnowledgeSection.PICTORIAL ->
                        merged.copy(pictorialContexts = merged.pictorialContexts + excerpt)
                    TranscriptSegmenter.KnowledgeSection.SOCIAL ->
                        merged.copy(socialContexts = merged.socialContexts + excerpt)
                    TranscriptSegmenter.KnowledgeSection.HISTORICAL ->
                        merged.copy(historicalContexts = merged.historicalContexts + excerpt)
                }
                merged = merged.copy(
                    symbolicKeywords = (merged.symbolicKeywords + segment.themes).distinct(),
                    sourceSegments = merged.sourceSegments + segment.segmentId
                )
            }
            updated += merged.toEntity()
        }
        if (updated.isNotEmpty()) db.knowledgeDao().upsertAll(updated)
    }

    override suspend fun segmentsFor(cardId: String): List<TranscriptSegment> =
        db.segmentDao().all()
            .map { it.toDomain() }
            .filter { cardId in it.assignedCards }

    override fun observeStatus(): Flow<CorpusStatus> =
        db.segmentDao().observeAll().map { segments ->
            CorpusStatus(
                totalSegments = segments.size,
                assignedSegments = segments.count { it.assignedCards.isNotEmpty() },
                cardsWithSegments = segments.flatMap { it.assignedCards }.distinct().size,
                sources = segments.map { it.sourceName }.distinct()
            )
        }
}
