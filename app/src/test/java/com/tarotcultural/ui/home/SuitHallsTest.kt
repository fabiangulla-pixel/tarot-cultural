package com.tarotcultural.ui.home

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuitHallsTest {
    /** Ancho útil de un teléfono corriente (411 dp) y de uno estrecho (360 dp). */
    private val normal = 363f
    private val narrow = 312f

    @Test
    fun `con letra normal caben todos los recuadros en una fila`() {
        assertEquals(3, hallColumns(3, normal, 1f))
        assertEquals(3, hallColumns(3, narrow, 1f))
    }

    @Test
    fun `si no caben todos, van en lista y no queda uno suelto`() {
        assertEquals(1, hallColumns(3, narrow, 1.3f))
        assertEquals(1, hallColumns(3, normal, 1.5f))
        assertEquals(1, hallColumns(2, normal, 2f))
    }

    @Test
    fun `la letra pequena no aprieta los recuadros`() {
        assertEquals(hallColumns(3, 200f, 1f), hallColumns(3, 200f, 0.85f))
    }

    @Test
    fun `cada sala tiene su textura y su emblema en el paquete`() {
        Hall.entries.forEach {
            assertTrue(it.name, File("src/main/assets/portada/${it.texture}.webp").isFile)
            assertTrue(it.name, File("src/main/assets/taller/${it.emblem}.webp").isFile)
        }
    }
}
