package com.tarotcultural.domain.storytelling

import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.TarotNarrative

/**
 * Motor narrativo relacional. Recibe las fichas de 2+ cartas y produce una
 * narración breve (1–3 párrafos) que las conecta por sus temas compartidos
 * y sus oposiciones culturales.
 */
interface TarotNarrativeEngine {
    /**
     * @throws IllegalArgumentException si hay menos de 2 cartas.
     */
    fun buildNarrative(cards: List<MajorArcanaKnowledge>): TarotNarrative
}
