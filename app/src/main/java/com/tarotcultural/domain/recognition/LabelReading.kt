package com.tarotcultural.domain.recognition

import kotlin.math.abs

/**
 * Algo leído en la foto que apunta a una carta: su nombre o solo su número.
 * [centerX] y [width] son los del texto, en píxeles de la foto.
 */
data class LabelReading(
    val cardId: String,
    val score: Float,
    val numeralOnly: Boolean,
    val centerX: Float,
    val width: Float
)

object LabelReadings {
    /**
     * Quita los números de las cartas cuyo nombre ya se leyó. El nombre manda: la
     * numeración cambia según el mazo (VIII es la Justicia en Marsella y la Fuerza en
     * Waite) y el OCR puede perder un trazo («VIIII» leído «VIII»). Sin esto, el número
     * sumaba una carta que no estaba en la foto.
     *
     * Nombre y número van centrados en la misma carta, uno sobre el otro: son de la
     * misma si sus centros distan menos que el ancho del nombre. El número de otra
     * carta, al lado, se conserva.
     */
    fun withoutRedundantNumerals(readings: List<LabelReading>): List<LabelReading> {
        val names = readings.filter { !it.numeralOnly }
        return readings.filter { r ->
            !r.numeralOnly || names.none { abs(it.centerX - r.centerX) < it.width }
        }
    }
}
