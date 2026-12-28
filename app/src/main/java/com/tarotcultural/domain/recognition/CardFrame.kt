package com.tarotcultural.domain.recognition

/**
 * Geometría del marco de la cámara: la misma para dibujarlo y para recortar
 * la foto. Si cambia una, cambia la otra.
 */
object CardFrame {
    /** Ancho del marco respecto del ancho de la vista. */
    const val WIDTH_FRACTION = 0.64f

    /** Proporción ancho / alto de una carta de tarot. */
    const val CARD_ASPECT = 0.58f

    /** El marco sube un poco respecto del centro (fracción del alto de la vista). */
    const val LIFT_FRACTION = 0.03f

    /** Holgura del recorte a cada lado: nadie encuadra al milímetro. */
    const val SLACK = 0.04f

    /** Marco en píxeles de la vista: izq, arriba, ancho, alto. */
    fun inView(viewWidth: Float, viewHeight: Float): FloatArray {
        val w = viewWidth * WIDTH_FRACTION
        val h = w / CARD_ASPECT
        val left = (viewWidth - w) / 2
        val top = (viewHeight - h) / 2 - viewHeight * LIFT_FRACTION
        return floatArrayOf(left, top, w, h)
    }

    /**
     * Región de la foto que se ve dentro del marco. La vista previa llena la
     * pantalla recortando (FILL_CENTER): la foto se escala por el mayor de los
     * dos cocientes y se centra.
     */
    fun regionInImage(viewWidth: Float, viewHeight: Float, imageWidth: Int, imageHeight: Int): CardRegion {
        val (left, top, w, h) = inView(viewWidth, viewHeight).let { listOf(it[0], it[1], it[2], it[3]) }
        val scale = maxOf(viewWidth / imageWidth, viewHeight / imageHeight)
        val offX = (viewWidth - imageWidth * scale) / 2
        val offY = (viewHeight - imageHeight * scale) / 2
        val padX = w * SLACK
        val padY = h * SLACK
        fun fx(v: Float) = ((v - offX) / scale / imageWidth).coerceIn(0f, 1f)
        fun fy(v: Float) = ((v - offY) / scale / imageHeight).coerceIn(0f, 1f)
        return CardRegion(fx(left - padX), fy(top - padY), fx(left + w + padX), fy(top + h + padY))
    }
}
