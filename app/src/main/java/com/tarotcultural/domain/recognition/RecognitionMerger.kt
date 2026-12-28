package com.tarotcultural.domain.recognition

import com.tarotcultural.domain.model.RecognitionSource
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.vision.VisionGuess

/**
 * Combina las dos lecturas de una captura:
 *
 * - El **rótulo** (OCR) es casi exacto cuando se lee y sirve para varias cartas
 *   a la vez; si existe, manda.
 * - La **imagen** (modelo de visión) mira solo la carta del marco. Si el
 *   rótulo no se leyó (mazos sin nombre impreso, otra lengua, mala luz), su
 *   hipótesis pasa a ser la lectura, con sus alternativas para corregir de un
 *   toque. Si coincide con el rótulo, la lectura queda confirmada por ambos.
 *
 * El modelo no cumple todavía los criterios en una prueba independiente: por
 * eso nunca se impone al rótulo y siempre deja sus alternativas a la vista.
 */
object RecognitionMerger {

    fun merge(label: List<RecognizedTarotCard>, image: VisionGuess?): List<RecognizedTarotCard> {
        if (image == null) return label
        val ranked = image.candidates.map { it.cardId }
        if (label.isEmpty()) {
            val best = image.best
            val card = TarotCatalog.byId(best.cardId) ?: return emptyList()
            return listOf(
                RecognizedTarotCard(
                    cardId = best.cardId,
                    name = card.canonicalName,
                    confidence = best.probability,
                    boundingBox = "",
                    orientation = null,
                    source = RecognitionSource.IMAGE,
                    alternatives = ranked.drop(1)
                )
            )
        }
        return label.map { read ->
            if (read.cardId == image.best.cardId) {
                read.copy(
                    confidence = maxOf(read.confidence, image.best.probability),
                    source = RecognitionSource.LABEL_AND_IMAGE,
                    alternatives = ranked.drop(1)
                )
            } else if (label.size == 1) {
                // El rótulo manda, pero si la imagen discrepa se ofrecen sus hipótesis.
                read.copy(alternatives = ranked.filter { it != read.cardId })
            } else {
                read
            }
        }
    }
}
