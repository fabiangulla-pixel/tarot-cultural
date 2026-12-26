package com.tarotcultural.domain.model

import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import com.tarotcultural.domain.storytelling.RuleBasedNarrativeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Catálogo de 78 cartas: menores generados, normalización y lectura mixta. */
class MinorArcanaTest {

    @Test
    fun catalogoCompletoDe78ConIdsUnicos() {
        assertEquals(56, MinorArcana.cards.size)
        assertEquals(78, TarotCatalog.cards.size)
        assertEquals(78, TarotCatalog.cards.map { it.cardId }.toSet().size)
        // los mayores no cambian
        assertEquals(22, CanonicalArcana.cards.size)
    }

    @Test
    fun nombresCanonicosEnEspanolTradicional() {
        assertEquals("As de Copas", TarotCatalog.byId("ace_of_cups")?.canonicalName)
        assertEquals("Sota de Oros", TarotCatalog.byId("page_of_pentacles")?.canonicalName)
        assertEquals("Caballo de Bastos", TarotCatalog.byId("knight_of_wands")?.canonicalName)
        assertEquals("Rey de Espadas", TarotCatalog.byId("king_of_swords")?.canonicalName)
    }

    @Test
    fun normalizaRotulosDeMenoresEnVariosIdiomas() {
        assertEquals("king_of_cups", ArcanaNameNormalizer.normalize("KING of CUPS"))
        assertEquals("queen_of_cups", ArcanaNameNormalizer.normalize("Reina de Copas"))
        assertEquals("two_of_swords", ArcanaNameNormalizer.normalize("Deux d'Épée"))
        assertEquals("page_of_pentacles", ArcanaNameNormalizer.normalize("Valet de Denier"))
        assertEquals("ace_of_wands", ArcanaNameNormalizer.normalize("Asso di Bastoni"))
        assertEquals("seven_of_pentacles", ArcanaNameNormalizer.normalize("Seven of Coins"))
    }

    @Test
    fun ocrConErroresReconoceElMenorCorrecto() {
        val match = ArcanaNameNormalizer.normalizeFuzzy("KlNG OF CUPS")
        assertEquals("king_of_cups", match?.cardId)
    }

    @Test
    fun palabrasSueltasDePaloNoSonUnMenor() {
        // "de copas" (2 palabras) no debe convertirse en "As de Copas"
        val match = ArcanaNameNormalizer.normalizeFuzzy("de copas")
        assertTrue(match == null || match.cardId !in MinorArcana.ids)
    }

    @Test
    fun numerosRomanosSiguenSiendoMayores() {
        assertEquals("the_tower", ArcanaNameNormalizer.normalizeFuzzy("XVI")?.cardId)
    }

    @Test
    fun paloYSubtitulo() {
        assertEquals(MinorArcana.Suit.CUPS, MinorArcana.suitOf("ten_of_cups"))
        assertNull(MinorArcana.suitOf("wheel_of_fortune")) // contiene "_of_" pero es mayor
        assertEquals("Arcano menor · Oros", TarotCatalog.subtitle("ace_of_pentacles"))
        assertEquals("Arcano mayor 16", TarotCatalog.subtitle("the_tower"))
    }

    @Test
    fun losMenoresVanDespuesDeLosMayores() {
        val maxMayor = CanonicalArcana.cards.maxOf { it.number }
        assertTrue(MinorArcana.cards.all { it.number > maxMayor })
    }

    @Test
    fun narrativaMixtaMayorYMenor() {
        val engine = RuleBasedNarrativeEngine()
        val torre = MajorArcanaKnowledge(
            cardId = "the_tower", canonicalName = "La Torre",
            symbolicKeywords = listOf("caida", "fractura"),
            narrativeHooks = listOf("El rayo no pregunta cuánto costó la torre")
        )
        val diezEspadas = MajorArcanaKnowledge(
            cardId = "ten_of_swords", canonicalName = "Diez de Espadas",
            symbolicKeywords = listOf("fractura", "culminacion"),
            narrativeHooks = listOf("Diez espadas clavadas cierran un ciclo")
        )
        val narrativa = engine.buildNarrative(listOf(diezEspadas, torre))
        assertTrue(narrativa.fullNarrative.isNotBlank())
        // orden estable: el mayor va primero
        assertNotEquals(-1, narrativa.fullNarrative.indexOf("Torre"))
        assertTrue(
            narrativa.fullNarrative.indexOf("Torre") < narrativa.fullNarrative.indexOf("Diez de Espadas")
        )
    }
}
