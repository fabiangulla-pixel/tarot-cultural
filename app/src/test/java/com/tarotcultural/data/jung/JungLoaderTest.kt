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
        }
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
        assertTrue(real.references.size >= 2)
    }

    @Test
    fun `arquetipo desconocido se salta con aviso y archivo roto da capa vacia`() {
        val warnings = mutableListOf<String>()
        val demo = """{"schemaVersion":1,"intro":[],"references":[],
            "archetypes":{"sombra":{"name":"La sombra","definition":"d","source":"C. G. Jung, Aion"}},
            "cards":{"the_devil":{"archetypes":["sombra","dragon"],"text":"t"}},"suits":{}}"""
        val layer = JungLoader.build(demo) { warnings += it }
        assertEquals(1, layer.reading("the_devil")!!.archetypes.size)
        assertEquals(1, warnings.size)
        assertEquals(0, JungLoader.build("{roto") { warnings += it }.cardCount)
    }
}
