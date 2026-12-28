package com.tarotcultural.data.recognition

import android.graphics.Bitmap
import android.util.Log
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.recognition.CardRegion
import com.tarotcultural.domain.recognition.RecognitionMerger
import com.tarotcultural.domain.recognition.TarotRecognitionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Rótulo (OCR) e imagen (modelo de visión) a la vez; [RecognitionMerger]
 * decide. Si el modelo falla, queda el rótulo: un fallo de visión nunca deja
 * al usuario sin lectura.
 */
class HybridRecognitionEngine(
    private val label: TarotRecognitionEngine,
    private val vision: OnnxCardClassifier?
) : TarotRecognitionEngine {

    override suspend fun recognize(image: Bitmap, cardRegion: CardRegion?): List<RecognizedTarotCard> =
        coroutineScope {
            val guess = vision?.let { model ->
                async(Dispatchers.Default) {
                    try {
                        model.classify(image, cardRegion)
                    } catch (e: Exception) {
                        Log.w("ArcanApp", "Falló el modelo de visión", e)
                        null
                    }
                }
            }
            val read = withContext(Dispatchers.Default) { label.recognize(image, cardRegion) }
            RecognitionMerger.merge(read, guess?.await())
        }
}
