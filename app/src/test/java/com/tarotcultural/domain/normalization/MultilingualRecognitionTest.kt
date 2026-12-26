package com.tarotcultural.domain.normalization

import com.tarotcultural.domain.model.TarotCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rótulos reales de mazos en otras lenguas, tal como los devuelve el OCR. */
class MultilingualRecognitionTest {

    private fun read(text: String) = ArcanaNameNormalizer.normalizeFuzzy(text)?.cardId

    @Test
    fun `grafias antiguas de Marsella con V por U e I por J`() {
        assertEquals("the_magician", read("LE BATELEVR"))
        assertEquals("the_moon", read("LA LVNE"))
        assertEquals("judgement", read("LE IUGEMENT"))
        assertEquals("justice", read("IUSTICE"))
        assertEquals("wheel_of_fortune", read("LA ROVE DE FORTVNE"))
        assertEquals("the_tower", read("LA MAISON DIEV"))
    }

    @Test
    fun `rotulos de Marsella con el articulo pegado`() {
        assertEquals("the_lovers", read("LAMOVREVX"))
        assertEquals("the_emperor", read("LEMPEREVR"))
        assertEquals("the_empress", read("LIMPERATRICE"))
        assertEquals("the_hermit", read("LHERMITE"))
    }

    @Test
    fun `mayores en aleman portugues catalan e italiano`() {
        assertEquals("the_fool", read("DER NARR"))
        assertEquals("death", read("DER TOD"))
        assertEquals("temperance", read("DIE MÄSSIGKEIT"))
        assertEquals("temperance", read("Die Mäßigkeit"))
        assertEquals("the_world", read("DIE WELT"))
        assertEquals("the_hanged_man", read("O ENFORCADO"))
        assertEquals("the_moon", read("A LUA"))
        assertEquals("the_star", read("L'ESTEL"))
        assertEquals("the_fool", read("EL BOIG"))
        assertEquals("the_magician", read("IL BAGATTO"))
        assertEquals("the_tower", read("LA TORRE"))
    }

    @Test
    fun `nombres del Thoth en ingles`() {
        assertEquals("justice", read("ADJUSTMENT"))
        assertEquals("judgement", read("THE AEON"))
        assertEquals("the_world", read("THE UNIVERSE"))
        assertEquals("the_magician", read("THE MAGUS"))
    }

    @Test
    fun `menores en siete lenguas`() {
        assertEquals("king_of_cups", read("ROI DE COUPE"))
        assertEquals("king_of_cups", read("RE DI COPPE"))
        assertEquals("king_of_cups", read("KÖNIG DER KELCHE"))
        assertEquals("queen_of_swords", read("KÖNIGIN DER SCHWERTER"))
        assertEquals("ace_of_pentacles", read("ASS DER MÜNZEN"))
        assertEquals("knight_of_wands", read("RITTER DER STÄBE"))
        assertEquals("seven_of_pentacles", read("SETE DE OUROS"))
        assertEquals("page_of_wands", read("VALETE DE PAUS"))
        assertEquals("eight_of_swords", read("VUIT D'ESPASES"))
        assertEquals("two_of_swords", read("DEUX D'ÉPÉES"))
        assertEquals("nine_of_cups", read("NINE OF CUPS"))
    }

    @Test
    fun `palabras sueltas no se vuelven cartas`() {
        for (noise in listOf("DE", "DER", "LA", "THE", "DIE", "OF", "O", "A", "EL", "IL", "LE")) {
            assertNull("«$noise» no debe reconocerse", read(noise))
        }
    }

    @Test
    fun `ningun alias apunta a dos cartas distintas`() {
        val owner = mutableMapOf<String, String>()
        val clashes = mutableListOf<String>()
        for (card in TarotCatalog.cards) {
            for (alias in card.aliases + card.canonicalName) {
                val key = ArcanaNameNormalizer.ocrFold(alias)
                val prev = owner.putIfAbsent(key, card.cardId)
                if (prev != null && prev != card.cardId) clashes += "$alias: $prev / ${card.cardId}"
            }
        }
        assertTrue(clashes.joinToString("\n"), clashes.isEmpty())
    }
}
