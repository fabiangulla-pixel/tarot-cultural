package com.tarotcultural.data.iconography

import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconographyLoaderTest {

    private val demo = """
        {"schemaVersion": 1,
         "decks": [
          {"id": "demo-late", "name": "Tardío", "date": "1900", "sortYear": 1900, "place": "A",
           "maker": "m", "holding": "h", "tradition": "t", "note": "n"},
          {"id": "demo-early", "name": "Temprano", "date": "c. 1450", "sortYear": 1450, "place": "B",
           "maker": "m", "holding": "h", "tradition": "t", "note": "n"}
         ],
         "cards": {
          "the_moon": [
           {"deckId": "demo-late", "image": "img/demo-late/the_moon.webp", "license": "Public domain"},
           {"deckId": "demo-early", "image": null, "variant": "una mujer con la luna", "license": "Public domain"},
           {"deckId": "demo-fantasma", "image": null, "license": "Public domain"}
          ]
         }}
    """.trimIndent()

    @Test
    fun `la linea de tiempo va de lo mas antiguo a lo mas reciente`() {
        val icon = IconographyLoader.build(demo)
        val t = icon.timeline("the_moon")
        assertEquals(listOf("demo-early", "demo-late"), t.map { it.first.id })
        assertEquals("una mujer con la luna", t.first().second.variant)
    }

    @Test
    fun `una entrada de un mazo desconocido se descarta`() {
        val t = IconographyLoader.build(demo).timeline("the_moon")
        assertTrue(t.none { it.second.deckId == "demo-fantasma" })
    }

    @Test
    fun `esquema desconocido o texto roto dan una linea vacia sin romper`() {
        val warnings = mutableListOf<String>()
        val raro = IconographyLoader.build(demo.replace("\"schemaVersion\": 1", "\"schemaVersion\": 9")) {
            warnings += it
        }
        assertEquals(0, raro.cardCount)
        assertEquals(0, IconographyLoader.build("{roto") { warnings += it }.cardCount)
        assertEquals(2, warnings.size)
    }

    @Test
    fun `el indice real es coherente y respeta los derechos`() {
        val f = File("src/main/assets/iconografia/indice.json")
        if (!f.exists()) return // se genera con linea_tiempo.py
        val icon = IconographyLoader.build(f.readText())
        assertTrue("pocas cartas: ${icon.cardCount}", icon.cardCount >= 70)
        // El Rider-Waite va entero con imagen o entero con láminas: nunca mezclado.
        val rws = TarotCatalog.cards.mapNotNull { c -> icon.timeline(c.cardId).firstOrNull { it.first.id == "rider-waite" }?.second }
        assertTrue(rws.all { it.image != null } || rws.all { it.image == null })
        for (card in TarotCatalog.cards) {
            val t = icon.timeline(card.cardId)
            assertEquals(t.map { it.first.sortYear }.sorted(), t.map { it.first.sortYear })
            for ((deck, entry) in t) {
                // Los dibujos de Pamela Colman Smith se usan con permiso: ni el rótulo ni
                // la nota del mazo pueden presentarlos como de dominio público.
                if (deck.id == "rider-waite" && entry.image != null) {
                    assertEquals("Con permiso", entry.license)
                    assertTrue(deck.note, "con permiso" in deck.note)
                    continue
                }
                // Las IA no son patrimonio: el mazo Soimoi no entra.
                assertTrue(deck.id != "soimoi")
                if (entry.image != null) {
                    assertTrue(entry.license, entry.license == "Public domain" || entry.license.startsWith("CC"))
                }
            }
        }
    }
}
