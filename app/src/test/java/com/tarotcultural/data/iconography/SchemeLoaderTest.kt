package com.tarotcultural.data.iconography

import com.tarotcultural.domain.iconography.Glyph
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.domain.iconography.Zone
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchemeLoaderTest {

    private val demo = """
        {"schemaVersion": 1, "deckId": "rider-waite", "cards": {
          "the_moon": {"note": "n", "elements": [
            {"glyph": "MOON", "label": "luna", "zone": "N"},
            {"glyph": "DRAGON", "label": "inventado", "zone": "C"},
            {"glyph": "BEAST", "label": "perro", "zone": "ZZ"}
          ]}
        }}
    """.trimIndent()

    @Test
    fun `pictograma o zona desconocidos se saltan con aviso y el resto queda`() {
        val warnings = mutableListOf<String>()
        val (deck, byCard) = IconographyLoader.buildSchemes(demo) { warnings += it }!!
        assertEquals("rider-waite", deck)
        val moon = byCard.getValue("the_moon")
        assertEquals(listOf(Glyph.MOON), moon.elements.map { it.glyph })
        assertEquals(2, warnings.size)
    }

    @Test
    fun `texto roto o version desconocida no dan laminas`() {
        val warnings = mutableListOf<String>()
        assertNull(IconographyLoader.buildSchemes("{roto") { warnings += it })
        assertNull(IconographyLoader.buildSchemes(demo.replace("\"schemaVersion\": 1", "\"schemaVersion\": 7")) { warnings += it })
        assertEquals(2, warnings.size)
    }

    @Test
    fun `las laminas se consultan por mazo y carta`() {
        val (deck, byCard) = IconographyLoader.buildSchemes(demo)!!
        val icon = Iconography.EMPTY.withSchemes(deck, byCard)
        assertNotNull(icon.scheme("rider-waite", "the_moon"))
        assertNull(icon.scheme("marseille", "the_moon"))
        assertNull(icon.scheme("rider-waite", "the_sun"))
    }

    @Test
    fun `el archivo real cubre las 78 cartas y cabe en la lamina`() {
        val f = File("src/main/assets/iconografia/${IconographyLoader.SCHEMES}")
        val warnings = mutableListOf<String>()
        val (deck, byCard) = IconographyLoader.buildSchemes(f.readText()) { warnings += it }!!
        assertEquals("rider-waite", deck)
        assertEquals(emptyList<String>(), warnings)
        assertEquals(78, byCard.size)
        for (card in TarotCatalog.cards) {
            val s = byCard[card.cardId]
            assertNotNull("falta ${card.cardId}", s)
            s!!
            assertTrue(card.cardId, s.note.isNotBlank())
            assertTrue("${card.cardId}: muy pocos elementos", s.elements.size >= 3)
            // Una casilla por elemento: la lámina es una cuadrícula de 3 × 3.
            val zones = s.elements.map { it.zone }
            assertEquals("${card.cardId}: zonas repetidas", zones.size, zones.toSet().size)
            assertTrue(zones.all { it in Zone.entries })
            for (e in s.elements) {
                assertTrue("${card.cardId}: etiqueta larga «${e.label}»", e.label.length <= 24)
            }
        }
        // Solo cartas reales del catálogo.
        assertTrue(byCard.keys.all { id -> TarotCatalog.cards.any { it.cardId == id } })
    }
}
