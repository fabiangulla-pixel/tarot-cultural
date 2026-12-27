package com.tarotcultural.domain.normalization

import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.model.RecognizedTarotCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test 1 del spec: normalización de nombres canónicos de arcanos. */
class ArcanaNameNormalizerTest {

    @Test
    fun `nombres multilingues del Loco mapean al mismo id canonico`() {
        assertEquals("the_fool", ArcanaNameNormalizer.normalize("The Fool"))
        assertEquals("the_fool", ArcanaNameNormalizer.normalize("Le Mat"))
        assertEquals("the_fool", ArcanaNameNormalizer.normalize("El Loco"))
        assertEquals("the_fool", ArcanaNameNormalizer.normalize("IL MATTO"))
    }

    @Test
    fun `la Papesse y la Sacerdotisa comparten id canonico`() {
        assertEquals("the_high_priestess", ArcanaNameNormalizer.normalize("La Papesse"))
        assertEquals("the_high_priestess", ArcanaNameNormalizer.normalize("The High Priestess"))
        assertEquals("the_high_priestess", ArcanaNameNormalizer.normalize("La Sacerdotisa"))
    }

    @Test
    fun `pliega acentos mayusculas y puntuacion`() {
        assertEquals("the_star", ArcanaNameNormalizer.normalize("  L'ÉTOILE  "))
        assertEquals("the_hermit", ArcanaNameNormalizer.normalize("el ermitaño"))
        assertEquals("the_tower", ArcanaNameNormalizer.normalize("LA MAISON-DIEU"))
    }

    @Test
    fun `fuzzy tolera errores tipicos de OCR`() {
        val match = ArcanaNameNormalizer.normalizeFuzzy("THE F0OL")
        assertNotNull(match)
        assertEquals("the_fool", match!!.cardId)
        assertTrue(match.score in 0.6f..1.0f)
    }

    @Test
    fun `fuzzy rechaza texto sin relacion`() {
        assertNull(ArcanaNameNormalizer.normalizeFuzzy("factura electronica 2026"))
    }

    @Test
    fun `numeros romanos resuelven por numero de arcano`() {
        val match = ArcanaNameNormalizer.normalizeFuzzy("XIII")
        assertNotNull(match)
        assertEquals("death", match!!.cardId)
    }

    @Test
    fun `un numero romano solo siempre queda a revisar`() {
        // VIII es la Justicia en Marsella y la Fuerza en Waite: el número no decide.
        for (numeral in listOf("0", "I", "VIII", "X", "XI", "XIII", "XXI", "XXII")) {
            val match = ArcanaNameNormalizer.normalizeFuzzy(numeral)
            assertNotNull(numeral, match)
            assertTrue(
                "$numeral pasó sin aviso con ${match!!.score}",
                match.score < RecognizedTarotCard.LOW_CONFIDENCE_THRESHOLD
            )
        }
    }

    @Test
    fun `el nombre sigue ganando al numero`() {
        val match = ArcanaNameNormalizer.normalizeFuzzy("LA JUSTICE")
        assertEquals("justice", match!!.cardId)
        assertTrue(match.score >= RecognizedTarotCard.LOW_CONFIDENCE_THRESHOLD)
    }

    @Test
    fun `el catalogo tiene 22 arcanos con ids y numeros unicos`() {
        assertEquals(22, CanonicalArcana.cards.size)
        assertEquals(22, CanonicalArcana.cards.map { it.cardId }.toSet().size)
        assertEquals((0..21).toList(), CanonicalArcana.cards.map { it.number }.sorted())
    }

    @Test
    fun `findMentions detecta cartas dentro de un texto largo`() {
        val text = "En esta clase comparamos El Loco de Marsella con la Torre " +
            "y cerramos con la Estrella de Breton."
        val mentions = ArcanaNameNormalizer.findMentions(text)
        assertTrue("the_fool" in mentions)
        assertTrue("the_tower" in mentions)
        assertTrue("the_star" in mentions)
    }

    @Test
    fun `rotulo de menor sin el of diminuto del mazo Waite-Smith`() {
        // ML Kit lee «QUEEN of CUPS.» como «QUEEN CUPS.»: el «of» es muy pequeño.
        assertEquals("queen_of_cups", ArcanaNameNormalizer.normalizeFuzzy("QUEEN CUPS.")?.cardId)
        assertEquals("ace_of_wands", ArcanaNameNormalizer.normalizeFuzzy("ACE WANDS")?.cardId)
        assertEquals("king_of_swords", ArcanaNameNormalizer.normalizeFuzzy("KING & SWORDS")?.cardId)
    }

    @Test
    fun `las formas sin conector no cuentan como mencion en el habla`() {
        val mentions = ArcanaNameNormalizer.findMentions("Pedimos dos copas de vino y luego tres copas más")
        assertTrue(mentions.isEmpty())
    }
}
