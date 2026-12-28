package com.tarotcultural.domain.vision

import org.junit.Assert.assertEquals
import org.junit.Test

/** PilBicubic debe dar los mismos bytes que Pillow (referencia_bicubico.py). */
class PilBicubicTest {

    private fun synthetic(width: Int, height: Int): IntArray = IntArray(width * height) { i ->
        val x = i % width
        val y = i / width
        val r = (x * 7 + y * 3) % 256
        val g = ((x / 9 + y / 13) % 2) * 255
        val b = (x * y) % 256
        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private val expected = javaClass.getResource("/vision/bicubico_ref.txt")!!
        .readText().lines().filter { it.isNotBlank() }

    private fun check(case: Int, w: Int, h: Int, ow: Int, oh: Int) {
        val got = PilBicubic.resize(synthetic(w, h), w, h, ow, oh)
        val hex = StringBuilder()
        for (p in got) {
            hex.append("%02x%02x%02x".format((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF))
        }
        val want = expected[case]
        assertEquals(want.length, hex.length)
        var mismatches = 0
        for (i in want.indices step 2) if (want.substring(i, i + 2) != hex.substring(i, i + 2)) mismatches++
        assertEquals("bytes distintos de Pillow", 0, mismatches)
    }

    @Test
    fun `reduccion igual a pillow byte por byte`() = check(0, 413, 701, 97, 161)

    @Test
    fun `ampliacion igual a pillow byte por byte`() = check(1, 61, 89, 97, 161)

    @Test
    fun `los coeficientes de cada salida suman la unidad entera`() {
        for ((_, k) in PilBicubic.coefficients(1500, 360)) {
            assertEquals((1 shl 22).toDouble(), k.sum().toDouble(), 3.0)
        }
    }
}
