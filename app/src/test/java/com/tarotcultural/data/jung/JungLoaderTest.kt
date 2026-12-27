package com.tarotcultural.data.jung

import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JungLoaderTest {

    private val real by lazy {
        val warnings = mutableListOf<String>()
        val layer = JungLoader.build(File("src/main/assets/${JungLoader.FILE}").readText()) { warnings += it }
        assertEquals(emptyList<String>(), warnings)
        layer
    }

    @Test
    fun `los 22 mayores tienen lectura con arquetipos y fuente`() {
        for (card in CanonicalArcana.cards) {
            val r = real.reading(card.cardId)
            assertNotNull("falta ${card.cardId}", r)
            r!!
            assertTrue(card.cardId, r.text.length > 80)
            assertTrue(card.cardId, r.archetypes.isNotEmpty())
            // Cada concepto remite a una obra de Jung: no se inventan fuentes.
            r.archetypes.forEach { assertTrue(it.id, it.source.startsWith("C. G. Jung,")) }
            // El ensayo: cinco apartados, el último sobre lo que discuten los historiadores.
            assertEquals(card.cardId, 5, r.sections.size)
            assertEquals("Lo que se discute", r.sections.last().title)
        }
    }

    @Test
    fun `los menores tienen lectura propia y la corte su tipo`() {
        val minors = TarotCatalog.cards.filter { CanonicalArcana.byId(it.cardId) == null }
        for (m in minors) {
            val r = real.reading(m.cardId)
            assertNotNull(m.cardId, r)
            val corte = m.cardId.substringBefore("_of_") in setOf("page", "knight", "queen", "king")
            assertEquals(m.cardId, corte, r!!.type != null)
        }
        assertEquals("Sentimiento introvertido", real.reading("queen_of_cups")!!.type)
    }

    @Test
    fun `el viaje del Loco recorre los 22 mayores`() {
        val viaje = real.essay("viaje")
        assertNotNull(viaje)
        val cartas = viaje!!.sections.flatMap { it.cards }
        assertEquals(CanonicalArcana.cards.map { it.cardId }.sorted(), cartas.sorted())
        assertNotNull(real.essay("critica"))
        assertTrue(real.glossary.size >= 20)
    }

    @Test
    fun `los 56 menores reciben la funcion de su palo`() {
        val minors = TarotCatalog.cards.filter { CanonicalArcana.byId(it.cardId) == null }
        assertEquals(56, minors.size)
        minors.forEach { assertNotNull(it.cardId, real.suitFunction(it.cardId)) }
        assertNull(real.suitFunction("the_fool"))
    }

    @Test
    fun `la introduccion aclara que es una relectura posterior`() {
        assertTrue(real.intro.joinToString(" ").contains("posterior a Jung"))
        assertTrue(real.bibliography.size >= 8)
    }

    @Test
    fun `arquetipo desconocido se salta con aviso y archivo roto da capa vacia`() {
        val warnings = mutableListOf<String>()
        val demo = """{"schemaVersion":2,"intro":[],
            "archetypes":{"sombra":{"name":"La sombra","definition":"d","source":"C. G. Jung, Aion"}},
            "cards":{"the_devil":{"archetypes":["sombra","dragon"],"text":"t"}},"suits":{}}"""
        val layer = JungLoader.build(demo) { warnings += it }
        assertEquals(1, layer.reading("the_devil")!!.archetypes.size)
        assertEquals(1, warnings.size)
        assertEquals(0, JungLoader.build("{roto") { warnings += it }.cardCount)
        // Un archivo del esquema anterior no se mezcla: capa vacía.
        assertEquals(0, JungLoader.build(demo.replace("\"schemaVersion\":2", "\"schemaVersion\":1")).cardCount)
    }
}
