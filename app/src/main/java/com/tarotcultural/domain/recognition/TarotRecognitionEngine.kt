package com.tarotcultural.domain.recognition

import android.graphics.Bitmap
import com.tarotcultural.domain.model.RecognizedTarotCard

/**
 * Motor de reconocimiento desacoplado. El MVP lo implementa con OCR local
 * (ML Kit) sobre el nombre impreso; la interfaz permite sustituirlo por un
 * clasificador TFLite/ONNX de 22 clases u otro servicio sin tocar dominio ni UI.
 */
interface TarotRecognitionEngine {
    suspend fun recognize(image: Bitmap): List<RecognizedTarotCard>
}
