package com.tarotcultural.domain.taller

import com.tarotcultural.data.graph.GraphLoader
import com.tarotcultural.data.taller.DesignStore
import com.tarotcultural.data.taller.PieceLoader
import com.tarotcultural.domain.model.TarotCatalog
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Con las piezas reales de assets/taller. */
class WorkshopTest {
    private val dir = File("src/main/assets/${PieceLoader.DIR}")
    private val catalog = PieceLoader.build(File(dir, "piezas.json").readText()) { throw AssertionError(it) }
    private val workshop = Workshop(catalog)
    private val blank = CardDesign("1")
    private fun card(vararg ids: String) = ids.fold(blank) { d, id -> workshop.add(d, id) }
    private fun CardDesign.ids() = pieces.map { it.pieceId }

    @Test
    fun `cada pieza tiene imagen, carta de origen y motivos que existen en la red`() {
        val graph = GraphLoader.build(File("src/main/assets/${GraphLoader.ASSET}").readText())
        assertTrue(catalog.pieces.size >= 20)
        for (p in catalog.pieces) {
            assertTrue(p.id, File(dir, "${p.id}.webp").length() > 1000)
            assertNotNull(p.id, TarotCatalog.byId(p.cardId))
            p.motifs.forEach { assertNotNull("${p.id}: $it", graph.node(it)) }
        }
        assertTrue(File(dir, "${PieceLoader.PAPER}.webp").exists())
    }

    @Test
    fun `sin importar el orden en que se suman, el paisaje queda al fondo y los objetos delante`() {
        val ids = listOf("perro", "loco", "sol", "laguna")
        repeat(10) { seed ->
            val d = card(*ids.shuffled(Random(seed)).toTypedArray())
            assertEquals(listOf("laguna", "sol", "loco", "perro"), d.ids())
        }
    }

    @Test
    fun `un paisaje nuevo reemplaza al anterior`() {
        assertEquals(listOf("paisaje_luna"), card("laguna", "paisaje_luna").ids())
    }

    @Test
    fun `las piezas colocadas por el taller caben en la carta`() {
        for (seed in 0..60) {
            val random = Random(seed)
            val ids = List(random.nextInt(1, 12)) { catalog.pieces.random(random).id }
            for (p in card(*ids.toTypedArray()).pieces) {
                val piece = catalog[p.pieceId]!!
                val halfHeight = p.width * piece.ratio * CardFrame.WIDTH / CardFrame.HEIGHT / 2
                assertTrue("${piece.id} en $ids", p.cx - p.width / 2 > -0.1f && p.cx + p.width / 2 < 1.1f)
                assertTrue("${piece.id} en $ids", p.cy + halfHeight <= CardFrame.BOTTOM + 0.001f)
                assertTrue("${piece.id} en $ids", p.cy - halfHeight >= 0f)
            }
        }
    }

    @Test
    fun `lo que se movió a mano se respeta y ordenar lo devuelve a su sitio`() {
        val auto = card("sol", "loco")
        val moved = workshop.transform(auto, 1, dx = -0.2f, zoom = 0.5f, turn = 30f)
        val after = workshop.add(moved, "perro")
        assertEquals(moved.pieces[1], after.pieces[1])
        assertEquals(auto, workshop.tidy(moved))
    }

    @Test
    fun `una pieza no se pierde fuera de la carta ni crece sin límite`() {
        val p = workshop.transform(card("sol"), 0, dx = 9f, dy = -9f, zoom = 100f).pieces.single()
        assertEquals(1f, p.cx)
        assertEquals(0f, p.cy)
        assertEquals(Workshop.MAX_WIDTH, p.width)
    }

    @Test
    fun `cambiar de capa, quitar y los índices que no existen`() {
        val d = card("sol", "loco")
        val (up, to) = workshop.shift(d, 0, up = true)
        assertEquals(listOf("loco", "sol") to 1, up.ids() to to)
        assertEquals(d to 1, workshop.shift(d, 1, up = true))
        assertEquals(listOf("sol"), workshop.remove(d, 1).ids())
        assertEquals(d, workshop.remove(d, 7))
        assertEquals(d, workshop.add(d, "no_existe"))
    }

    @Test
    fun `hay un máximo de piezas`() {
        assertEquals(Workshop.MAX_PIECES, card(*Array(30) { "estrella_azul" }).pieces.size)
    }

    @Test
    fun `la cartela reúne los motivos sin repetir piezas`() {
        val motifs = workshop.motifs(card("estrella", "estrella_azul", "estrella_azul", "loco"))
        assertEquals(setOf("symbol:motivo_estrellas"), motifs.keys)
        assertEquals(2, motifs.values.single().size)
    }

    @Test
    fun `guardar y leer da la misma carta`() {
        val folder = File.createTempFile("taller", "").apply { delete() }
        try {
            val store = DesignStore(folder)
            val d = workshop.flip(workshop.transform(card("sol", "loco"), 1, dx = 0.1f, turn = 12f), 0).copy(number = 22, title = "La Vigilia")
            assertTrue(store.save(d))
            assertTrue(store.save(d.copy(title = "El Alba")))
            assertEquals(listOf(d.copy(title = "El Alba")), store.all())
            store.delete(d.id)
            assertTrue(store.all().isEmpty())
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun `los números van a la manera de los grabadores`() {
        assertEquals(listOf("IIII", "VIIII", "XIIII", "XXII", "LXXXXVIIII"), listOf(4, 9, 14, 22, 99).map(::engraverNumeral))
    }
}
