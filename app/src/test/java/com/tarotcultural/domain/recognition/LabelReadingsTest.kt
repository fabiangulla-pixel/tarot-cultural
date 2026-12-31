package com.tarotcultural.domain.recognition

import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class LabelReadingsTest {
    /** Lee un texto como lo hace el motor: por el normalizador real. */
    private fun read(text: String, centerX: Float, width: Float = 200f): LabelReading {
        val m = ArcanaNameNormalizer.normalizeFuzzy(text)!!
        return LabelReading(m.cardId, m.score, m.numeralOnly, centerX, width)
    }

    private fun cards(vararg readings: LabelReading) =
        LabelReadings.withoutRedundantNumerals(readings.toList()).map { it.cardId }

    @Test
    fun `el Ermitano con el numero mal leido no suma la Justicia`() {
        assertEquals(listOf("the_hermit"), cards(read("VIII", 400f, 90f), read("L'HERMITE", 410f)))
    }

    @Test
    fun `la Fuerza de Waite no suma la Justicia, ni la Justicia la Fuerza`() {
        assertEquals(listOf("strength"), cards(read("VIII", 400f, 90f), read("STRENGTH", 395f)))
        assertEquals(listOf("justice"), cards(read("XI", 400f, 60f), read("JUSTICE", 405f)))
    }

    @Test
    fun `el numero de otra carta sin nombre leido se conserva`() {
        assertEquals(listOf("the_hermit", "the_tower"), cards(read("L'HERMITE", 300f), read("XVI", 900f, 80f)))
    }

    @Test
    fun `un numero solo sigue contando, a revisar`() {
        assertEquals(listOf("the_hermit"), cards(read("VIIII", 400f, 90f)))
    }
}
