package com.tarotcultural.data.literatura

import com.tarotcultural.domain.literatura.LiteraturaLayer
import com.tarotcultural.domain.literatura.Scope
import com.tarotcultural.domain.model.CanonicalArcana
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteraturaLoaderTest {

    private val real by lazy {
        val warnings = mutableListOf<String>()
        val layer = LiteraturaLoader.build(File("src/main/assets/${LiteraturaLoader.FILE}").readText()) { warnings += it }
        assertEquals(emptyList<String>(), warnings)
        layer
    }

    @Test
    fun `las 22 mayores salen en JoJo y en cultura popular`() {
        for (card in CanonicalArcana.cards) {
            val pop = real.popular(card.cardId)
            assertTrue(card.cardId, pop.any { it.work.id == "jojo_stardust" })
            assertTrue(card.cardId, pop.all { it.work.scope == Scope.POPULAR })
        }
    }

    @Test
    fun `el Colgado de Eliot trae escena y papel`() {
        val eliot = real.letters("the_hanged_man").single { it.work.id == "eliot_tierra_baldia" }
        assertTrue(eliot.work.scene.contains("Sosostris"))
        assertTrue(eliot.role.contains("Frazer"))
        assertEquals(Scope.LITERATURE, eliot.work.scope)
    }

    @Test
    fun `una carta sin obras devuelve listas vacias`() {
        assertTrue(real.appearances("no_existe").isEmpty())
    }

    @Test
    fun `json roto o de otro esquema da capa vacia y avisa`() {
        val warnings = mutableListOf<String>()
        assertSame(LiteraturaLayer.EMPTY, LiteraturaLoader.build("{no es json") { warnings += it })
        assertSame(
            LiteraturaLayer.EMPTY,
            LiteraturaLoader.build("""{"schemaVersion":9,"works":{},"cards":{}}""") { warnings += it }
        )
        assertEquals(2, warnings.size)
    }

    @Test
    fun `obra desconocida se descarta con aviso`() {
        val warnings = mutableListOf<String>()
        val layer = LiteraturaLoader.build(
            """{"schemaVersion":1,"works":{},"cards":{"death":[{"work":"fantasma","role":"x"}]}}"""
        ) { warnings += it }
        assertTrue(layer.appearances("death").isEmpty())
        assertTrue(warnings.single().contains("fantasma"))
    }
}
