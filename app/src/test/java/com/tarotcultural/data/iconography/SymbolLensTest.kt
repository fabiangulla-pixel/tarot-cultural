package com.tarotcultural.data.iconography

import com.tarotcultural.domain.iconography.lensFrame
import com.tarotcultural.ui.iconography.lensImagePath
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolLensTest {

    private val demo = """
        {"schemaVersion": 1, "deckId": "rider-waite", "cards": {
          "the_magician": {"overall": {"text": "t", "quote": "q", "source": "s"},
            "spots": [
              {"x": 0.4, "y": 0.2, "title": "El ocho", "text": "glosa", "quote": "cita", "source": "Waite"},
              {"x": 1.4, "y": 0.2, "title": "Fuera", "text": "glosa", "quote": "", "source": "Waite"}
            ]},
          "the_fool": {"overall": null, "spots": []}
        }}
    """.trimIndent()

    @Test
    fun `un simbolo fuera de la carta se salta con aviso`() {
        val avisos = mutableListOf<String>()
        val (deck, cartas) = IconographyLoader.buildLenses(demo) { avisos += it }!!
        assertEquals("rider-waite", deck)
        assertEquals(listOf("El ocho"), cartas.getValue("the_magician").spots.map { it.title })
        assertTrue(avisos.single().contains("Fuera"))
    }

    @Test
    fun `una carta sin simbolos no tiene lupa`() {
        val (_, cartas) = IconographyLoader.buildLenses(demo)!!
        assertNull(cartas["the_fool"])
    }

    @Test
    fun `un esquema desconocido se ignora`() {
        assertNull(IconographyLoader.buildLenses(demo.replace("\"schemaVersion\": 1", "\"schemaVersion\": 9")))
    }

    @Test
    fun `el simbolo del centro queda donde se pide`() {
        val f = lensFrame(0.5f, 0.5f, 2f, 100f, 200f, 50f, 60f)
        assertEquals(50f, f.focusX, 0.01f)
        assertEquals(60f, f.focusY, 0.01f)
    }

    @Test
    fun `cerca del borde la imagen se detiene y no deja ver fuera de la carta`() {
        // Esquina superior izquierda: no puede desplazarse a la derecha ni abajo.
        val arriba = lensFrame(0.05f, 0.05f, 2.6f, 360f, 617f, 180f, 185f)
        assertEquals(0f, arriba.translateX, 0.01f)
        assertEquals(0f, arriba.translateY, 0.01f)
        // Esquina inferior derecha: el borde de la imagen ampliada coincide con el del visor.
        val abajo = lensFrame(0.95f, 0.95f, 2.6f, 360f, 617f, 180f, 432f)
        assertEquals(360f - 360f * 2.6f, abajo.translateX, 0.01f)
        assertEquals(617f - 617f * 2.6f, abajo.translateY, 0.01f)
        // Y el foco informado es donde de verdad quedó el símbolo.
        assertEquals(0.95f * 360f * 2.6f + abajo.translateX, abajo.focusX, 0.01f)
    }

    @Test
    fun `la lupa del Rider-Waite cubre las 78 cartas`() {
        val f = File("src/main/assets/iconografia/lupa_rws.json")
        if (!f.exists()) return
        val avisos = mutableListOf<String>()
        val (deck, cartas) = IconographyLoader.buildLenses(f.readText()) { avisos += it }!!
        assertEquals("rider-waite", deck)
        assertTrue("avisos: $avisos", avisos.isEmpty())
        val ids = TarotCatalog.cards.map { it.cardId }.toSet()
        assertEquals(ids, cartas.keys)
        cartas.forEach { (id, lens) ->
            assertTrue("$id sin símbolos", lens.spots.isNotEmpty())
            lens.spots.forEach { s ->
                assertTrue("$id «${s.title}» sin fuente", s.source.isNotBlank())
                assertTrue("$id «${s.title}» sin glosa", s.text.isNotBlank())
            }
        }
        assertNotNull(cartas.getValue("the_magician").overall)
    }

    @Test
    fun `la imagen de la lupa vive junto a la miniatura`() {
        assertEquals("img/rider-waite/lupa/the_sun.webp", lensImagePath("img/rider-waite/the_sun.webp"))
        assertEquals("lupa/x.webp", lensImagePath("x.webp"))
    }
}
