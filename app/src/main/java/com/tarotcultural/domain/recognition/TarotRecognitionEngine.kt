package com.tarotcultural.domain.recognition

import android.graphics.Bitmap
import com.tarotcultural.domain.model.RecognizedTarotCard

/**
 * Motor de reconocimiento desacoplado. El MVP lo implementa con OCR local
 * (ML Kit) sobre el nombre impreso; la interfaz permite sustituirlo por un
 * clasificador TFLite/ONNX de 22 clases u otro servicio sin tocar dominio ni UI.
 */
interface TarotRecognitionEngine {
    /**
     * [cardRegion]: dónde está la carta dentro de [image], en fracciones
     * (el marco de la cámara). Sin región, se toma la imagen completa.
     */
    suspend fun recognize(image: Bitmap, cardRegion: CardRegion? = null): List<RecognizedTarotCard>
}

/** Rectángulo en fracciones de la imagen (0 a 1). */
data class CardRegion(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    init {
        require(left in 0f..1f && right in 0f..1f && top in 0f..1f && bottom in 0f..1f) { "fuera de la imagen" }
        require(right > left && bottom > top) { "región vacía" }
    }
}
