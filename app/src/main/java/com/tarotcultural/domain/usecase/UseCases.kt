package com.tarotcultural.domain.usecase

import android.graphics.Bitmap
import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.TarotNarrative
import com.tarotcultural.domain.model.TranscriptSegment
import com.tarotcultural.domain.recognition.CardRegion
import com.tarotcultural.domain.recognition.TarotRecognitionEngine
import com.tarotcultural.domain.repository.CardKnowledgeRepository
import com.tarotcultural.domain.repository.CorpusRepository
import com.tarotcultural.domain.storytelling.TarotNarrativeEngine

/** Reconoce las cartas presentes en una captura. */
class RecognizeCardsUseCase(private val engine: TarotRecognitionEngine) {
    suspend operator fun invoke(image: Bitmap, cardRegion: CardRegion? = null): List<RecognizedTarotCard> =
        engine.recognize(image, cardRegion)
}

/** Recupera la ficha cultural de una o varias cartas. */
class GetCardKnowledgeUseCase(private val repository: CardKnowledgeRepository) {
    suspend operator fun invoke(cardId: String): MajorArcanaKnowledge? =
        repository.knowledgeFor(cardId)

    suspend operator fun invoke(cardIds: List<String>): List<MajorArcanaKnowledge> =
        repository.knowledgeFor(cardIds)
}

/**
 * Construye la lectura completa de una captura: fichas individuales siempre;
 * narración relacional solo si hay 2+ cartas.
 */
class BuildReadingUseCase(
    private val knowledgeRepository: CardKnowledgeRepository,
    private val narrativeEngine: TarotNarrativeEngine
) {
    data class Reading(
        val cards: List<MajorArcanaKnowledge>,
        val narrative: TarotNarrative?
    )

    suspend operator fun invoke(cardIds: List<String>): Reading {
        val cards = knowledgeRepository.knowledgeFor(cardIds)
        val narrative = if (cards.size >= 2) narrativeEngine.buildNarrative(cards) else null
        return Reading(cards, narrative)
    }
}

/** Ingiere una transcripción de clase al corpus local. */
class IngestTranscriptUseCase(private val corpusRepository: CorpusRepository) {
    suspend operator fun invoke(sourceName: String, rawContent: String): List<TranscriptSegment> =
        corpusRepository.ingestTranscript(sourceName, rawContent)
}
