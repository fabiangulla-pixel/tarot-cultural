package com.tarotcultural.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class NoOrphanNumberTest {
    @Test
    fun elNumeroFinalQuedaPegadoALaPalabraAnterior() {
        assertEquals("ARCANO MAYOR\u00A019", noOrphanNumber("ARCANO MAYOR 19"))
        assertEquals("ARCANO MAYOR\u00A0XXI", noOrphanNumber("ARCANO MAYOR XXI"))
    }

    @Test
    fun lasPalabrasLargasNoSeTocan() {
        assertEquals("ARCANO MENOR · BASTOS", noOrphanNumber("ARCANO MENOR · BASTOS"))
    }

    @Test
    fun losNombresConGuionPuedenCortarseTrasElGuion() {
        assertEquals("Rider-\u200BWaite-\u200BSmith", breakAfterHyphens("Rider-Waite-Smith"))
        assertEquals("Sola Busca", breakAfterHyphens("Sola Busca"))
    }
}
