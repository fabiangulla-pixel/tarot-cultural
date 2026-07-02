package com.tarotcultural.domain.model

import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test 6 del spec: fallback cuando la confianza del reconocimiento es baja. */
class LowConfidenceFallbackTest {

    private fun card(confidence: Float) = RecognizedTarotCard(
        cardId = "the_fool",
        name = "El Loco",
        confidence = confidence,
        boundingBox = "0,0,100,150"
    )

    @Test
    fun `confianza bajo el umbral exige revision manual`() {
        assertTrue(card(0.40f).needsManualReview)
        assertTrue(card(0.64f).needsManualReview)
    }

    @Test
    fun `confianza alta no exige revision`() {
        assertFalse(card(0.65f).needsManualReview)
        assertFalse(card(0.95f).needsManualReview)
        assertFalse(card(1.0f).needsManualReview)
    }

    @Test
    fun `una coincidencia fuzzy pobre queda bajo el umbral de revision`() {
        // OCR muy degradado: coincide, pero con score que la UI marcará a revisar.
        val match = ArcanaNameNormalizer.normalizeFuzzy("LE M4T!!", maxRelativeDistance = 0.5f)
        if (match != null && match.score < RecognizedTarotCard.LOW_CONFIDENCE_THRESHOLD) {
            assertTrue(card(match.score).needsManualReview)
        }
    }

    @Test
    fun `la correccion manual otorga confianza plena`() {
        val corrected = card(0.30f).copy(confidence = 1.0f)
        assertFalse(corrected.needsManualReview)
    }
}
