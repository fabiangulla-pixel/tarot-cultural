package com.tarotcultural.domain.vision

import kotlin.math.exp

/** Una hipótesis del modelo de visión: carta y probabilidad. */
data class VisionCandidate(val cardId: String, val probability: Float)

/**
 * Lo que el modelo cree ver en una carta: las tres mejores hipótesis, en orden,
 * y si la carta estaba girada 180°.
 */
data class VisionGuess(val candidates: List<VisionCandidate>, val upsideDown: Boolean) {
    val best: VisionCandidate get() = candidates.first()
}

/**
 * Interpreta la salida del modelo de Codex (`logits`, 156 valores):
 * - [0, 78): log-probabilidades del modelo base;
 * - [78, 156): las mismas, con la cabeza de menores aplicada (las que se usan).
 *
 * La carta se evalúa dos veces, derecha y girada 180°. Gana la orientación
 * cuyo modelo base está más seguro (el mayor de sus 78 valores), igual que en
 * la evaluación de Codex (fotos_completas.py).
 */
object VisionDecoder {
    const val CLASSES = 78

    fun decode(
        upright: FloatArray,
        rotated: FloatArray,
        classes: List<String>,
        topK: Int = 3
    ): VisionGuess {
        require(classes.size == CLASSES) { "se esperaban 78 clases" }
        require(upright.size == 2 * CLASSES && rotated.size == 2 * CLASSES) { "salida inesperada" }
        val baseUp = (0 until CLASSES).maxOf { upright[it] }
        val baseRot = (0 until CLASSES).maxOf { rotated[it] }
        val upsideDown = baseRot > baseUp
        val chosen = if (upsideDown) rotated else upright
        val refined = FloatArray(CLASSES) { chosen[CLASSES + it] }
        val probs = softmax(refined)
        val order = probs.indices.sortedByDescending { probs[it] }.take(topK)
        return VisionGuess(order.map { VisionCandidate(classes[it], probs[it]) }, upsideDown)
    }

    /** Softmax estable: las salidas son log-probabilidades, se renormalizan por si acaso. */
    internal fun softmax(x: FloatArray): FloatArray {
        val m = x.max()
        val e = DoubleArray(x.size) { exp((x[it] - m).toDouble()) }
        val s = e.sum()
        return FloatArray(x.size) { (e[it] / s).toFloat() }
    }

    /** Gira 180° una imagen ARGB fila por fila: invertir el arreglo completo. */
    fun rotate180(argb: IntArray): IntArray = argb.reversedArray()
}
