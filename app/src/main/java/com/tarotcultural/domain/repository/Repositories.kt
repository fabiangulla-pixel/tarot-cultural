package com.tarotcultural.domain.repository

import com.tarotcultural.domain.model.CorpusStatus
import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.TranscriptSegment
import kotlinx.coroutines.flow.Flow

/** Acceso a las fichas culturales de los arcanos. */
interface CardKnowledgeRepository {
    suspend fun knowledgeFor(cardId: String): MajorArcanaKnowledge?
    suspend fun knowledgeFor(cardIds: List<String>): List<MajorArcanaKnowledge>
    fun observeAll(): Flow<List<MajorArcanaKnowledge>>
}

/** Gestión del corpus de clases: ingesta, segmentos y estado de indexación. */
interface CorpusRepository {
    /**
     * Ingiere una transcripción cruda (texto plano, .srt o JSON del pipeline),
     * la segmenta, asigna cartas y temas, la persiste y refresca las fichas.
     * Devuelve los segmentos creados.
     */
    suspend fun ingestTranscript(sourceName: String, rawContent: String): List<TranscriptSegment>

    suspend fun segmentsFor(cardId: String): List<TranscriptSegment>
    fun observeStatus(): Flow<CorpusStatus>
}
