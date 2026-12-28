package com.tarotcultural.domain.vision

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisionDecoderTest {

    private val classes = List(78) { "c$it" }

    /** Salida falsa: base con su máximo en [baseBest], refinada con el suyo en [refinedBest]. */
    private fun output(baseBest: Int, baseValue: Float, refinedBest: Int): FloatArray {
        val out = FloatArray(156) { -10f }
        out[baseBest] = baseValue
        out[78 + refinedBest] = -0.1f
        out[78 + (refinedBest + 1) % 78] = -2f
        out[78 + (refinedBest + 2) % 78] = -3f
        return out
    }

    @Test
    fun `usa la parte refinada de la orientacion mas segura`() {
        val up = output(baseBest = 5, baseValue = -0.5f, refinedBest = 7)
        val rot = output(baseBest = 9, baseValue = -0.2f, refinedBest = 40)
        val guess = VisionDecoder.decode(up, rot, classes)
        assertTrue(guess.upsideDown)
        assertEquals("c40", guess.best.cardId)
        assertEquals(listOf("c40", "c41", "c42"), guess.candidates.map { it.cardId })
    }

    @Test
    fun `derecha si el modelo base esta mas seguro asi`() {
        val up = output(baseBest = 5, baseValue = -0.1f, refinedBest = 7)
        val rot = output(baseBest = 9, baseValue = -0.9f, refinedBest = 40)
        val guess = VisionDecoder.decode(up, rot, classes)
        assertFalse(guess.upsideDown)
        assertEquals("c7", guess.best.cardId)
    }

    @Test
    fun `las probabilidades salen ordenadas y suman como mucho uno`() {
        val guess = VisionDecoder.decode(output(1, 0f, 3), output(1, -1f, 3), classes)
        val p = guess.candidates.map { it.probability }
        assertEquals(p.sortedDescending(), p)
        assertTrue(p.sum() <= 1.0001f)
        assertTrue(p.first() > 0.5f)
    }

    @Test
    fun `girar 180 grados invierte filas y columnas`() {
        // 3 x 2: [a b c / d e f] -> [f e d / c b a]
        val img = intArrayOf(1, 2, 3, 4, 5, 6)
        assertArrayEquals(intArrayOf(6, 5, 4, 3, 2, 1), VisionDecoder.rotate180(img))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rechaza una salida de tamano inesperado`() {
        VisionDecoder.decode(FloatArray(78), FloatArray(78), classes)
    }
}
