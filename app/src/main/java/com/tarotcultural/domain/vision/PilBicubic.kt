package com.tarotcultural.domain.vision

/**
 * Redimensionado bicúbico idéntico al de Pillow (`Image.resize(..., BICUBIC)`),
 * con la misma aritmética entera de 8 bits (Resample.c).
 *
 * El modelo de visión se evaluó recortando la carta, llevándola a 360 × 620
 * con PIL bicúbico y aplicando después [VisualPreprocessor]. Omitir este paso
 * costaba 2,6 puntos en las 78 cartas (67,1 % frente a 69,7 % en las fotos de
 * prueba). Por eso se replica cuenta por cuenta, y una prueba lo compara con
 * Pillow byte por byte (corpus_pipeline/vision/referencia_bicubico.py).
 *
 * Orden de Pillow: primero la pasada horizontal y luego la vertical, cada una
 * redondeada a 8 bits.
 */
object PilBicubic {
    private const val PRECISION_BITS = 32 - 8 - 2
    private const val A = -0.5
    private const val SUPPORT = 2.0

    private fun bicubic(v: Double): Double {
        val x = kotlin.math.abs(v)
        return when {
            x < 1.0 -> ((A + 2.0) * x - (A + 3.0)) * x * x + 1
            x < 2.0 -> (((x - 5) * x + 8) * x - 4) * A
            else -> 0.0
        }
    }

    /** Coeficientes enteros por salida: (primer índice de origen, pesos). */
    internal fun coefficients(inSize: Int, outSize: Int): Array<Pair<Int, IntArray>> {
        val scale = inSize.toDouble() / outSize
        val filterScale = maxOf(scale, 1.0)
        val support = SUPPORT * filterScale
        val ss = 1.0 / filterScale
        return Array(outSize) { xx ->
            val center = (xx + 0.5) * scale
            var xmin = (center - support + 0.5).toInt()
            if (xmin < 0) xmin = 0
            var xmax = (center + support + 0.5).toInt()
            if (xmax > inSize) xmax = inSize
            xmax -= xmin
            val k = DoubleArray(xmax) { x -> bicubic((x + xmin - center + 0.5) * ss) }
            val ww = k.sum()
            val ints = IntArray(xmax) { x ->
                val w = if (ww != 0.0) k[x] / ww else k[x]
                val f = w * (1 shl PRECISION_BITS)
                (if (f < 0) f - 0.5 else f + 0.5).toInt()
            }
            xmin to ints
        }
    }

    private fun clip8(acc: Long): Int {
        val v = (acc shr PRECISION_BITS).toInt()
        return v.coerceIn(0, 255)
    }

    /**
     * [argb]: píxeles fila por fila (Bitmap.getPixels). Devuelve los píxeles
     * redimensionados en el mismo formato, con alfa opaco.
     */
    fun resize(argb: IntArray, width: Int, height: Int, outWidth: Int, outHeight: Int): IntArray {
        require(argb.size == width * height) { "faltan píxeles" }
        val initial = 1L shl (PRECISION_BITS - 1)
        // Pasada horizontal: height x outWidth.
        val horizontal = if (outWidth == width) {
            argb
        } else {
            val cx = coefficients(width, outWidth)
            IntArray(height * outWidth) { i ->
                val y = i / outWidth
                val (first, k) = cx[i % outWidth]
                var r = initial
                var g = initial
                var b = initial
                val base = y * width + first
                for (j in k.indices) {
                    val p = argb[base + j]
                    r += ((p shr 16) and 0xFF).toLong() * k[j]
                    g += ((p shr 8) and 0xFF).toLong() * k[j]
                    b += (p and 0xFF).toLong() * k[j]
                }
                pack(clip8(r), clip8(g), clip8(b))
            }
        }
        if (outHeight == height) return horizontal
        // Pasada vertical: outHeight x outWidth.
        val cy = coefficients(height, outHeight)
        return IntArray(outHeight * outWidth) { i ->
            val x = i % outWidth
            val (first, k) = cy[i / outWidth]
            var r = initial
            var g = initial
            var b = initial
            for (j in k.indices) {
                val p = horizontal[(first + j) * outWidth + x]
                r += ((p shr 16) and 0xFF).toLong() * k[j]
                g += ((p shr 8) and 0xFF).toLong() * k[j]
                b += (p and 0xFF).toLong() * k[j]
            }
            pack(clip8(r), clip8(g), clip8(b))
        }
    }

    private fun pack(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
