package com.tarotcultural.data.repository

import android.content.Context
import com.tarotcultural.data.local.KnowledgeEntity
import com.tarotcultural.data.local.MetaEntity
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

    /**
     * Notas «Según la academia», redactadas a partir del material del curso.
     * Es material privado: el archivo no se versiona (está en .gitignore) y
     * solo viaja dentro del APK; sin él la app funciona igual, sin la sección.
     */
    internal const val ACADEMIA_ASSET = "seed_academia.json"

    fun load(context: Context): List<MajorArcanaKnowledge> {
        val seed = assets.flatMap { (name, required) ->
            readAsset(context, name, required)?.let {
                json.decodeFromString<List<MajorArcanaKnowledge>>(it)
            } ?: emptyList()
        }
        val notes = readAsset(context, ACADEMIA_ASSET, required = false)
            ?.let { parseClassNotes(it) } ?: emptyMap()
        return applyClassNotes(seed, notes)
    }

    private fun readAsset(context: Context, name: String, required: Boolean): String? = try {
        context.assets.open(name).bufferedReader().use { it.readText() }
    } catch (e: java.io.FileNotFoundException) {
        if (required) throw e else null
    }

    internal fun parseClassNotes(text: String): Map<String, List<String>> =
        json.decodeFromString<List<ClassNotesEntry>>(text)
            .filter { it.classNotes.isNotEmpty() }
            .associate { it.cardId to it.classNotes }

    /** Superpone las notas de clase por cardId; las cartas sin nota quedan intactas. */
    internal fun applyClassNotes(
        seed: List<MajorArcanaKnowledge>,
        notes: Map<String, List<String>>
    ): List<MajorArcanaKnowledge> = seed.map { card ->
        notes[card.cardId]?.let { card.copy(classNotes = it) } ?: card
    }
}

@kotlinx.serialization.Serializable
internal data class ClassNotesEntry(val cardId: String, val classNotes: List<String> = emptyList())

private fun KnowledgeEntity.toDomain() = MajorArcanaKnowledge(
    cardId, canonicalName, alternativeNames, symbolicKeywords, visualMotifs,
    literaryContexts, pictorialContexts, historicalContexts, socialContexts,
    longDescription, academicSummary, narrativeHooks, sourceSegments,
    mythologicalContexts, esotericContexts, furtherReading, classNotes
)

private fun MajorArcanaKnowledge.toEntity() = KnowledgeEntity(
    cardId, canonicalName, alternativeNames, symbolicKeywords, visualMotifs,
    literaryContexts, pictorialContexts, historicalContexts, socialContexts,
    longDescription, academicSummary, narrativeHooks, sourceSegments,
    mythologicalContexts, esotericContexts, furtherReading, classNotes
)

private fun SegmentEntity.toDomain() = TranscriptSegment(
    segmentId, sourceName, startMillis, endMillis, text, assignedCards, themes, entities
)

private fun TranscriptSegment.toEntity() = SegmentEntity(
    segmentId, sourceName, startMillis, endMillis, text, assignedCards, themes, entities
)

/**
 * Fusiona segmentos del corpus en las fichas de las cartas asignadas,
 * clasificando cada uno en la sección (literaria/pictórica/histórica/social)
 * que le corresponde. Cada aporte queda trazado en `sourceSegments`, así que
 * fusionar dos veces el mismo segmento no duplica nada.
 */
class KnowledgeMerger(
    private val db: TarotDatabase,
    private val segmenter: TranscriptSegmenter
) {
    suspend fun merge(segments: List<TranscriptSegment>) {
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

    /** Vuelve a fusionar todo el corpus guardado (tras reponer la semilla). */
    suspend fun remergeAll() = merge(db.segmentDao().all().map { it.toDomain() })
}

/**
 * Repositorio de fichas: Room como fuente de verdad, sembrada desde assets.
 */
class RoomCardKnowledgeRepository(
    private val db: TarotDatabase,
    private val merger: KnowledgeMerger? = null,
    private val seedProvider: () -> List<MajorArcanaKnowledge>
) : CardKnowledgeRepository {

    @Volatile private var seeded = false

    /**
     * Mantiene las fichas al día con la semilla de la versión instalada.
     *
     * La base guarda una huella de la semilla. Si coincide, solo agrega las
     * fichas que falten. Si cambió (una versión nueva trae fichas más ricas),
     * repone la semilla entera y vuelve a fusionar el corpus importado, de modo
     * que el usuario recibe el contenido nuevo sin perder lo que importó.
     */
    suspend fun seedIfEmpty() {
        if (seeded) return
        val seed = seedProvider()
        val fingerprint = seedFingerprint(seed)
        if (db.metaDao().get(SEED_KEY) == fingerprint) {
            val existing = db.knowledgeDao().byIds(seed.map { it.cardId }).map { it.cardId }.toSet()
            val missing = seed.filter { it.cardId !in existing }
            if (missing.isNotEmpty()) db.knowledgeDao().upsertAll(missing.map { it.toEntity() })
        } else {
            db.knowledgeDao().upsertAll(seed.map { it.toEntity() })
            merger?.remergeAll()
            db.metaDao().put(MetaEntity(SEED_KEY, fingerprint))
        }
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
    private val knowledgeRepository: RoomCardKnowledgeRepository,
    private val merger: KnowledgeMerger
) : CorpusRepository {

    override suspend fun ingestTranscript(
        sourceName: String,
        rawContent: String
    ): List<TranscriptSegment> {
        knowledgeRepository.seedIfEmpty()
        val segments = segmenter.segment(sourceName, rawContent)
        if (segments.isEmpty()) return emptyList()
        db.segmentDao().upsertAll(segments.map { it.toEntity() })
        merger.merge(segments)
        return segments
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

private const val SEED_KEY = "seed_fingerprint"

/**
 * Huella estable de la semilla: cambia si cambia cualquier campo de cualquier
 * ficha. (El hashCode de String y de las listas está definido por contrato,
 * igual en todos los dispositivos.)
 */
internal fun seedFingerprint(seed: List<MajorArcanaKnowledge>): String =
    "${seed.size}:${seed.hashCode()}"
