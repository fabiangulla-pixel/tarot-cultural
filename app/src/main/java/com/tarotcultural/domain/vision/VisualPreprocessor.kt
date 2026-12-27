package com.tarotcultural.domain.vision

/**
 * Preprocesado canónico de una carta: el mismo, cuenta por cuenta, que
 * corpus_pipeline/vision/preprocesado.py. Una prueba compara ambos con una
 * imagen sintética de referencia; si cambia uno, hay que cambiar el otro y
 * recalcular todos los vectores.
 *
 * 1. Recorta las franjas del rótulo (6 % a los lados, 11 % arriba y abajo).
 * 2. Reduce a [size] x [size] por promedio de área.
 * 3. Normaliza por canal y devuelve CHW.
 */
object VisualPreprocessor {
    const val MARGIN_X = 0.06
    const val MARGIN_Y = 0.11

    /** Caja de recorte (izq, arriba, der, abajo) con el mismo redondeo que Python (int()). */
    fun cropBox(width: Int, height: Int): IntArray = intArrayOf(
        (width * MARGIN_X).toInt(),
        (height * MARGIN_Y).toInt(),
        (width * (1 - MARGIN_X)).toInt(),
        (height * (1 - MARGIN_Y)).toInt()
    )

    /**
     * Pesos de promedio de área: para cada salida, (primer índice de origen,
     * pesos normalizados de los orígenes que cubre).
     */
    internal fun areaWeights(source: Int, target: Int): Array<Pair<Int, DoubleArray>> {
        val scale = source.toDouble() / target
        return Array(target) { o ->
            val start = o * scale
            val end = (o + 1) * scale
            val first = start.toInt()
            val last = minOf(kotlin.math.ceil(end).toInt(), source)
            val w = DoubleArray(last - first) { k ->
                val s = first + k
                minOf(end, s + 1.0) - maxOf(start, s.toDouble())
            }
            val sum = w.sum()
            for (k in w.indices) w[k] /= sum
            first to w
        }
    }

    /**
     * [argb]: píxeles de la carta completa (Bitmap.getPixels), fila por fila.
     * Devuelve 3 x size x size valores normalizados.
     */
    fun prepare(
        argb: IntArray,
        width: Int,
        height: Int,
        size: Int,
        mean: FloatArray,
        std: FloatArray
    ): FloatArray {
        require(argb.size == width * height) { "faltan píxeles" }
        val (x0, y0, x1, y1) = cropBox(width, height).let { listOf(it[0], it[1], it[2], it[3]) }
        val cw = x1 - x0
        val ch = y1 - y0
        val wy = areaWeights(ch, size)
        val wx = areaWeights(cw, size)
        // Paso 1: reducir columnas (cada fila del recorte a `size` columnas).
        val rows = Array(3) { Array(ch) { DoubleArray(size) } }
        for (y in 0 until ch) {
            val base = (y0 + y) * width + x0
            for (o in 0 until size) {
                val (first, w) = wx[o]
                var r = 0.0
                var g = 0.0
                var b = 0.0
                for (k in w.indices) {
                    val p = argb[base + first + k]
                    r += w[k] * ((p shr 16) and 0xFF)
                    g += w[k] * ((p shr 8) and 0xFF)
                    b += w[k] * (p and 0xFF)
                }
                rows[0][y][o] = r
                rows[1][y][o] = g
                rows[2][y][o] = b
            }
        }
        // Paso 2: reducir filas y normalizar.
        val out = FloatArray(3 * size * size)
        for (c in 0 until 3) {
            for (o in 0 until size) {
                val (first, w) = wy[o]
                for (x in 0 until size) {
                    var v = 0.0
                    for (k in w.indices) v += w[k] * rows[c][first + k][x]
                    out[c * size * size + o * size + x] = ((v / 255.0 - mean[c]) / std[c]).toFloat()
                }
            }
        }
        return out
    }
}
