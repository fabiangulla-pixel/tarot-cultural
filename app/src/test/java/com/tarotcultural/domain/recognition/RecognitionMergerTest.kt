package com.tarotcultural.domain.recognition

import com.tarotcultural.domain.model.RecognitionSource
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.vision.VisionCandidate
import com.tarotcultural.domain.vision.VisionGuess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionMergerTest {

    private fun label(id: String, confidence: Float = 0.9f) =
        RecognizedTarotCard(cardId = id, name = id, confidence = confidence, boundingBox = "")

    private fun guess(vararg ids: String) = VisionGuess(
        ids.mapIndexed { i, id -> VisionCandidate(id, listOf(0.7f, 0.2f, 0.05f)[i]) },
        upsideDown = false
    )

    @Test
    fun `sin modelo queda la lectura del rotulo tal cual`() {
        val read = listOf(label("the_fool"))
        assertEquals(read, RecognitionMerger.merge(read, null))
    }

    @Test
    fun `sin rotulo la imagen da la carta y sus alternativas`() {
        val out = RecognitionMerger.merge(emptyList(), guess("the_sun", "the_star", "the_moon"))
        assertEquals(1, out.size)
        assertEquals("the_sun", out[0].cardId)
        assertEquals("El Sol", out[0].name)
        assertEquals(RecognitionSource.IMAGE, out[0].source)
        assertEquals(listOf("the_star", "the_moon"), out[0].alternatives)
        assertEquals(0.7f, out[0].confidence, 1e-6f)
    }

    @Test
    fun `si coinciden la lectura queda confirmada por ambos`() {
        val out = RecognitionMerger.merge(listOf(label("the_sun", 0.6f)), guess("the_sun", "the_star", "the_moon"))
        assertEquals(RecognitionSource.LABEL_AND_IMAGE, out[0].source)
        assertEquals(0.7f, out[0].confidence, 1e-6f)
    }

    @Test
    fun `si discrepan manda el rotulo y se ofrecen las hipotesis de la imagen`() {
        val out = RecognitionMerger.merge(listOf(label("the_fool")), guess("the_sun", "the_fool", "the_moon"))
        assertEquals("the_fool", out[0].cardId)
        assertEquals(RecognitionSource.LABEL, out[0].source)
        assertEquals(listOf("the_sun", "the_moon"), out[0].alternatives)
    }

    @Test
    fun `con varias cartas leidas la imagen no altera las que no coinciden`() {
        val read = listOf(label("the_fool"), label("the_sun"))
        val out = RecognitionMerger.merge(read, guess("the_sun", "the_star", "the_moon"))
        assertEquals(read[0], out[0])
        assertEquals(RecognitionSource.LABEL_AND_IMAGE, out[1].source)
    }

    @Test
    fun `el marco cubre la carta con holgura y cae dentro de la foto`() {
        // Pantalla 1080 x 2340 y foto 3000 x 4000 (4:3 vertical), vista previa FILL_CENTER.
        val r = CardFrame.regionInImage(1080f, 2340f, 3000, 4000)
        assertTrue(r.left > 0f && r.right < 1f && r.top > 0f && r.bottom < 1f)
        // El recorte conserva la proporción de carta (más la holgura).
        val aspect = (r.right - r.left) * 3000 / ((r.bottom - r.top) * 4000)
        assertEquals(CardFrame.CARD_ASPECT, aspect, 0.02f)
        // Centrado en horizontal.
        assertEquals(0.5f, (r.left + r.right) / 2, 1e-3f)
    }
}
