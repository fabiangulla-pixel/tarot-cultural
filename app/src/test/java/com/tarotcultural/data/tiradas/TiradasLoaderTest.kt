package com.tarotcultural.data.tiradas

import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.tiradas.CARD_RATIO
import com.tarotcultural.ui.tiradas.CARD_WIDTH
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TiradasLoaderTest {
    private val layer = TiradasLoader.build(File("src/main/assets/${TiradasLoader.FILE}").readText())

    @Test
    fun `cada tirada tiene tantas cartas como dice y todos sus textos`() {
        assertEquals(mapOf("tres" to 3, "juicio" to 5, "papus" to 7, "celta" to 10), layer.spreads.associate { it.id to it.positions.size })
        layer.spreads.forEach { s ->
            assertTrue(s.id, s.source.isNotBlank() && s.story.isNotBlank() && s.text.isNotEmpty())
            s.positions.forEach { assertTrue("${s.id}: ${it.name}", it.name.isNotBlank() && it.text.isNotBlank() && it.example.isNotBlank()) }
        }
    }

    @Test
    fun `las cartas caben en el dibujo y solo se cruzan las que deben`() {
        layer.spreads.forEach { s ->
            val half = CARD_WIDTH / 2
            val tall = CARD_WIDTH * CARD_RATIO / 2 / s.height
            s.positions.forEach { assertTrue("${s.id}: ${it.name}", it.x in half..(1 - half) && it.y in tall..(1 - tall)) }
            for ((i, a) in s.positions.withIndex()) for (b in s.positions.drop(i + 1)) {
                val w = if (a.crossing || b.crossing) half + half * CARD_RATIO else 2 * half
                val overlap = abs(a.x - b.x) < w && abs(a.y - b.y) < 2 * tall
                assertEquals("${s.id}: ${a.name} y ${b.name}", b.crossing && s.positions.indexOf(b) == i + 1, overlap)
            }
        }
    }

    @Test
    fun `la cruz celta sigue el diagrama de Waite`() {
        val p = layer.spread("celta")!!.positions
        // 3 arriba, 4 abajo, 5 detrás (derecha), 6 delante (izquierda); la columna sube de 7 a 10.
        assertTrue(p[2].y < p[0].y && p[3].y > p[0].y && p[4].x > p[0].x && p[5].x < p[0].x)
        assertTrue(p.subList(6, 10).zipWithNext().all { (a, b) -> a.y > b.y && a.x == b.x } && p[6].x > p[4].x)
    }

    @Test
    fun `las cartas citadas existen`() {
        layer.essays.flatMap { it.sections }.flatMap { it.cards }.forEach { assertNotNull(it, TarotCatalog.byId(it)) }
    }

    @Test
    fun `un archivo ilegible o de otro esquema deja el capitulo vacio`() {
        assertTrue(TiradasLoader.build("{").spreads.isEmpty())
        assertTrue(TiradasLoader.build("""{"schemaVersion": 9}""").spreads.isEmpty())
    }
}
