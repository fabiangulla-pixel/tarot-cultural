package com.tarotcultural.data.repository

import com.tarotcultural.domain.model.MajorArcanaKnowledge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassNotesOverlayTest {
    private fun card(id: String) = MajorArcanaKnowledge(
        cardId = id, canonicalName = id, alternativeNames = emptyList(),
        symbolicKeywords = emptyList(), visualMotifs = emptyList(),
        literaryContexts = emptyList(), pictorialContexts = emptyList(),
        historicalContexts = emptyList(), socialContexts = emptyList(),
        longDescription = "", academicSummary = "", narrativeHooks = emptyList(),
        sourceSegments = emptyList()
    )

    @Test
    fun superponeSoloLasCartasConNota() {
        val seed = listOf(card("the_moon"), card("the_sun"))
        val out = SeedKnowledgeLoader.applyClassNotes(seed, mapOf("the_moon" to listOf("p1", "p2")))
        assertEquals(listOf("p1", "p2"), out[0].classNotes)
        assertTrue(out[1].classNotes.isEmpty())
    }

    @Test
    fun sinArchivoDeAcademiaLaSemillaQuedaIgual() {
        val seed = listOf(card("the_moon"))
        assertEquals(seed, SeedKnowledgeLoader.applyClassNotes(seed, emptyMap()))
    }

    @Test
    fun parseaElFormatoYDescartaNotasVacias() {
        val text = """[{"cardId":"the_moon","classNotes":["a"]},{"cardId":"the_sun","classNotes":[]}]"""
        assertEquals(mapOf("the_moon" to listOf("a")), SeedKnowledgeLoader.parseClassNotes(text))
    }

    @Test
    fun lasNotasCambianLaHuellaYDisparanElResembrado() {
        val seed = listOf(card("the_moon"))
        val conNotas = SeedKnowledgeLoader.applyClassNotes(seed, mapOf("the_moon" to listOf("a")))
        assertTrue(seedFingerprint(seed) != seedFingerprint(conNotas))
    }
}
