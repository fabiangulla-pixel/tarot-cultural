package com.tarotcultural.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test 2 del spec: asignación de segmentos de transcripción a una carta. */
class TranscriptSegmenterTest {

    private val segmenter = TranscriptSegmenter()

    @Test
    fun `segmenta texto plano por parrafos y asigna la carta mencionada`() {
        val transcript = """
            Hoy vamos a hablar de El Colgado y su origen en la pintura infamante.

            Esa pena visual retrataba a los traidores colgados por un pie en los muros.

            Pasemos ahora a La Torre y al motivo de Babel.
        """.trimIndent()

        val segments = segmenter.segment("clase01", transcript)

        assertEquals(3, segments.size)
        assertEquals(listOf("the_hanged_man"), segments[0].assignedCards)
        // Sin mención explícita: hereda la última carta (ventana de arrastre).
        assertEquals(listOf("the_hanged_man"), segments[1].assignedCards)
        assertEquals(listOf("the_tower"), segments[2].assignedCards)
    }

    @Test
    fun `la ventana de arrastre expira`() {
        val segmenter = TranscriptSegmenter(carryOverWindow = 1)
        val transcript = listOf(
            "La Muerte y la danza macabra.",
            "Un tema sin mencion directa.",
            "Otro tema igualmente generico sobre nada concreto."
        ).joinToString("\n\n")

        val segments = segmenter.segment("clase02", transcript)

        assertEquals(listOf("death"), segments[0].assignedCards)
        assertEquals(listOf("death"), segments[1].assignedCards)
        assertTrue(segments[2].assignedCards.isEmpty())
    }

    @Test
    fun `parsea srt con tiempos y agrupa bloques cortos`() {
        val srt = """
            1
            00:00:01,000 --> 00:00:04,000
            La Estrella aparece despues de la Torre.

            2
            00:00:05,000 --> 00:00:08,000
            Breton escribio Arcane 17 sobre esa esperanza.

            3
            00:02:00,000 --> 00:02:05,000
            Cambiamos de tema por completo.
        """.trimIndent()

        val segments = segmenter.segment("clase03.srt", srt)

        // Los dos primeros bloques caen en la misma ventana de 40 s.
        assertEquals(2, segments.size)
        assertEquals(1000L, segments[0].startMillis)
        assertTrue("the_star" in segments[0].assignedCards)
        assertTrue("Arcane 17" in segments[0].entities)
    }

    @Test
    fun `detecta temas del lexico y entidades conocidas`() {
        val segments = segmenter.segment(
            "clase04",
            "La Rueda de la Fortuna viene de Boecio y los Carmina Burana: el ciclo del poder."
        )
        val segment = segments.single()
        assertTrue("ciclo" in segment.themes)
        assertTrue("Boecio" in segment.entities)
        assertTrue("Carmina Burana" in segment.entities)
    }

    @Test
    fun `clasifica el segmento en la seccion correcta de la ficha`() {
        val pictorial = segmenter.segment(
            "c", "El Bosco pinto esta escena en un cuadro famoso, pura iconografia del engano."
        ).single()
        assertEquals(
            TranscriptSegmenter.KnowledgeSection.PICTORIAL,
            segmenter.classifySection(pictorial)
        )

        val literary = segmenter.segment(
            "c", "El poeta Eliot escribio un poema donde falta esta carta, gran momento de la literatura."
        ).single()
        assertEquals(
            TranscriptSegmenter.KnowledgeSection.LITERARY,
            segmenter.classifySection(literary)
        )
    }

    @Test
    fun `ingesta el json del pipeline con cartas preasignadas`() {
        val json = """
            [
              {"text": "Segmento sobre el umbral", "start_ms": 0, "end_ms": 5000, "cards": ["the_fool"]},
              {"text": "Segmento sobre la caida de Babel", "cards": ["the_tower"]}
            ]
        """.trimIndent()

        val segments = segmenter.segment("pipeline.json", json)

        assertEquals(2, segments.size)
        assertEquals(listOf("the_fool"), segments[0].assignedCards)
        assertEquals(listOf("the_tower"), segments[1].assignedCards)
        assertEquals(0L, segments[0].startMillis)
    }
}
