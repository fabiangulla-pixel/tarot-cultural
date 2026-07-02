package com.tarotcultural.domain.usecase

import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.repository.CardKnowledgeRepository
import com.tarotcultural.domain.storytelling.RuleBasedNarrativeEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Test 3 del spec: recuperación de ficha cultural por carta. */
class KnowledgeAndReadingTest {

    private val fool = MajorArcanaKnowledge(
        cardId = "the_fool",
        canonicalName = "El Loco",
        symbolicKeywords = listOf("umbral", "camino", "margen"),
        narrativeHooks = listOf("El que camina sin número abre el camino de lo incierto"),
        longDescription = "Ficha del Loco."
    )
    private val tower = MajorArcanaKnowledge(
        cardId = "the_tower",
        canonicalName = "La Torre",
        symbolicKeywords = listOf("caida", "fractura", "rayo"),
        narrativeHooks = listOf("El rayo no pregunta cuánto costó la torre"),
        longDescription = "Ficha de la Torre."
    )
    private val star = MajorArcanaKnowledge(
        cardId = "the_star",
        canonicalName = "La Estrella",
        symbolicKeywords = listOf("esperanza", "renovacion", "agua"),
        narrativeHooks = listOf("Después de la caída, alguien vuelve a verter agua"),
        longDescription = "Ficha de la Estrella."
    )

    private val repository = object : CardKnowledgeRepository {
        private val data = listOf(fool, tower, star).associateBy { it.cardId }
        override suspend fun knowledgeFor(cardId: String) = data[cardId]
        override suspend fun knowledgeFor(cardIds: List<String>) =
            cardIds.mapNotNull { data[it] }
        override fun observeAll(): Flow<List<MajorArcanaKnowledge>> =
            flowOf(data.values.toList())
    }

    @Test
    fun `recupera la ficha completa de una carta`() = runTest {
        val useCase = GetCardKnowledgeUseCase(repository)
        val ficha = useCase("the_fool")
        assertNotNull(ficha)
        assertEquals("El Loco", ficha!!.canonicalName)
        assertEquals("Ficha del Loco.", ficha.longDescription)
    }

    @Test
    fun `devuelve null para una carta inexistente`() = runTest {
        assertNull(GetCardKnowledgeUseCase(repository)("carta_fantasma"))
    }

    @Test
    fun `una sola carta produce lectura sin narrativa`() = runTest {
        val useCase = BuildReadingUseCase(repository, RuleBasedNarrativeEngine())
        val reading = useCase(listOf("the_fool"))
        assertEquals(1, reading.cards.size)
        assertNull(reading.narrative)
    }

    @Test
    fun `varias cartas producen lectura con narrativa y conservan el orden`() = runTest {
        val useCase = BuildReadingUseCase(repository, RuleBasedNarrativeEngine())
        val reading = useCase(listOf("the_star", "the_fool", "the_tower"))
        assertEquals(listOf("the_star", "the_fool", "the_tower"), reading.cards.map { it.cardId })
        assertNotNull(reading.narrative)
    }
}
