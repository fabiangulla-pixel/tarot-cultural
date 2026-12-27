package com.tarotcultural.domain.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El preprocesado de Kotlin debe dar lo mismo que el de Python
 * (corpus_pipeline/vision/preprocesado.py): si no, los vectores de la app no
 * se parecen a los de la base aunque el modelo sea idéntico.
 */
class VisualPreprocessorTest {

    private val width = 97
    private val height = 161
    private val size = 24
    private val mean = floatArrayOf(0.48145466f, 0.4578275f, 0.40821073f)
    private val std = floatArrayOf(0.26862954f, 0.26130258f, 0.27577711f)

    /** La misma imagen sintética que referencia_preprocesado.py. */
    private fun synthetic(): IntArray = IntArray(width * height) { i ->
        val x = i % width
        val y = i / width
        val r = (x * 7 + y * 3) % 256
        val g = (x * x + 2 * y) % 256
        val b = (x * y) % 256
        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    @Test
    fun `coincide con python valor por valor`() {
        val expected = javaClass.getResource("/vision/preprocesado_ref.txt")!!
            .readText().lines().filter { it.isNotBlank() }.map { it.toFloat() }
        val got = VisualPreprocessor.prepare(synthetic(), width, height, size, mean, std)
        assertEquals(expected.size, got.size)
        var worst = 0f
        for (i in got.indices) worst = maxOf(worst, kotlin.math.abs(got[i] - expected[i]))
        assertTrue("diferencia máxima $worst", worst < 1e-5f)
    }

    @Test
    fun `la caja recorta el rotulo con el redondeo de python`() {
        val box = VisualPreprocessor.cropBox(360, 620)
        assertEquals(listOf(21, 68, 338, 551), box.toList())
    }

    @Test
    fun `los pesos de area suman uno y cubren todo el origen`() {
        val w = VisualPreprocessor.areaWeights(317, 224)
        for ((_, ws) in w) assertEquals(1.0, ws.sum(), 1e-9)
        assertEquals(0, w.first().first)
        assertEquals(316, w.last().first + w.last().second.size - 1)
    }
}
