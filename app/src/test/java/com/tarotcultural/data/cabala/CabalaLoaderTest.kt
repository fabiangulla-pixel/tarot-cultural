package com.tarotcultural.data.cabala

import com.tarotcultural.data.graph.GraphLoader
import com.tarotcultural.domain.cabala.CabalaLayer
import com.tarotcultural.domain.cabala.TreeFocus
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.cabala.hitTest
import com.tarotcultural.ui.cabala.pathMark
import java.io.File
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CabalaLoaderTest {
    private val text = File("src/main/assets/${CabalaLoader.FILE}").readText()
    private val real = CabalaLoader.build(text) { throw AssertionError(it) }

    @Test
    fun `el Arbol completo y las 78 lecturas`() {
        assertEquals(10, real.sefirot.size)
        assertEquals(22, real.paths.size)
        assertEquals(22, real.letters.size)
        TarotCatalog.cards.forEach { assertNotNull(it.cardId, real.reading(it.cardId)) }
    }

    @Test
    fun `todo foco y todo dato de una carta existe en el Arbol y en la red`() {
        val graph = GraphLoader.build(File("src/main/assets/${GraphLoader.ASSET}").readText())
        for ((id, reading) in real.cards) {
            assertNotNull(id, real.focus(reading.focus))
            reading.facts.forEach { assertNotNull("$id: ${it.node}", graph.node(it.node)) }
        }
    }

    @Test
    fun `una letra se busca por su sendero`() {
        val focus = real.focus("letter:pe") as TreeFocus.OnPath
        assertEquals(27, focus.path.number)
        assertEquals("the_tower", focus.path.card)
        assertNull(real.focus("letter:no_existe"))
        assertNull(real.focus("card:the_tower"))
        assertNull(real.focus(null))
    }

    @Test
    fun `en el dibujo cada punto se puede tocar y ninguna marca tapa a otra`() {
        val w = 1000f
        val h = w / 0.66f
        for (s in real.sefirot) assertEquals(TreeFocus.OnSefira(s), hitTest(real, s.x * w, s.y * h, w, h))
        val marks = real.paths.associateWith { p -> pathMark(real, p).let { (x, y) -> x * w to y * h } }
        for ((p, m) in marks) {
            assertEquals("sendero ${p.number}", TreeFocus.OnPath(p), hitTest(real, m.first, m.second, w, h))
            for ((q, n) in marks) if (p != q) {
                assertTrue("${p.number} y ${q.number} se pisan", hypot(m.first - n.first, m.second - n.second) > 68f)
            }
            for (s in real.sefirot) {
                assertTrue("${p.number} pisa a ${s.id}", hypot(m.first - s.x * w, m.second - s.y * h) > 116f)
            }
        }
    }

    @Test
    fun `archivo roto o de otro esquema da capa vacia con aviso`() {
        val warnings = mutableListOf<String>()
        assertEquals(CabalaLayer.EMPTY, CabalaLoader.build("{roto") { warnings += it })
        assertEquals(CabalaLayer.EMPTY, CabalaLoader.build(text.replaceFirst("\"schemaVersion\": 1", "\"schemaVersion\": 9")) { warnings += it })
        assertEquals(2, warnings.size)
    }
}
