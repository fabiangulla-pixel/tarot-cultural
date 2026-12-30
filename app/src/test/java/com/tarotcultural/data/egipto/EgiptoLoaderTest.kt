package com.tarotcultural.data.egipto

import com.tarotcultural.data.graph.GraphLoader
import com.tarotcultural.domain.egipto.EgiptoLayer
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.domain.graph.Traditions
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EgiptoLoaderTest {
    private val real = EgiptoLoader.build(File("src/main/assets/${EgiptoLoader.FILE}").readText()) { throw AssertionError(it) }
    private val graph = GraphLoader.build(File("src/main/assets/${GraphLoader.ASSET}").readText())

    @Test
    fun `cada mayor tiene su carta Thoth y cada dios nombrado existe`() {
        TarotCatalog.cards.filter { "_of_" !in it.cardId }.forEach { assertNotNull(it.cardId, real.reading(it.cardId)?.thoth) }
        for ((id, r) in real.cards) {
            assertNotNull(id, TarotCatalog.byId(id))
            r.gods.forEach { assertNotNull("$id: $it", real.god(it)) }
        }
    }

    @Test
    fun `los dioses se buscan por su nodo y estan en la red`() {
        assertEquals("Isis", real.god("deity:isis")?.name)
        real.gods.forEach { god ->
            assertEquals(NodeType.DEITY, graph.node(god.node)?.type)
            god.cards.forEach { c -> assertTrue("${god.id}-$c", graph.relationsOf(god.node).any { it.other(god.node) == "card:$c" }) }
        }
    }

    @Test
    fun `cada dios dibujado tiene su imagen`() {
        real.gods.mapNotNull { it.piece }.forEach { assertTrue(it, File("src/main/assets/taller/$it.webp").exists()) }
    }

    @Test
    fun `toda tradicion de la red tiene nombre legible`() {
        val traditions = real.gods.flatMap { graph.relationsOf(it.node) }.mapNotNull { it.tradition }.toSet()
        traditions.forEach { assertFalse(it, Traditions.accordingTo(it)!!.startsWith("Según la tradición")) }
    }

    @Test
    fun `un archivo ilegible o de otro esquema deja la capa vacia`() {
        assertSame(EgiptoLayer.EMPTY, EgiptoLoader.build("{"))
        assertSame(EgiptoLayer.EMPTY, EgiptoLoader.build("""{"schemaVersion": 99}"""))
    }
}
