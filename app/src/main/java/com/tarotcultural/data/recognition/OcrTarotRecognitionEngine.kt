package com.tarotcultural.data.recognition

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import com.tarotcultural.domain.recognition.TarotRecognitionEngine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Motor de reconocimiento MVP: OCR local (ML Kit, on-device, sin red) sobre
 * el nombre impreso de cada carta, normalizado al arcano canónico.
 *
 * Ventajas de la ruta elegida:
 *  - multicarta gratis: cada línea de texto detectada trae su bounding box,
 *    así que varias cartas en una captura producen varias coincidencias;
 *  - agnóstico de mazo e idioma dentro de lo que cubra el catálogo de alias
 *    (Rider-Waite en inglés, Marsella en francés, mazos en español);
 *  - cero entrenamiento y cero dependencia externa.
 *
 * Límite conocido: mazos sin rótulo impreso (Visconti u otros históricos)
 * necesitarán el clasificador visual; la interfaz [TarotRecognitionEngine]
 * ya deja ese reemplazo preparado.
 */
class OcrTarotRecognitionEngine : TarotRecognitionEngine {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun recognize(image: Bitmap): List<RecognizedTarotCard> {
        val input = InputImage.fromBitmap(image, 0)
        val text = suspendCancellableCoroutine { cont ->
            recognizer.process(input)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        val bestByCard = mutableMapOf<String, RecognizedTarotCard>()
        for (block in text.textBlocks) {
            for (line in block.lines) {
                val match = ArcanaNameNormalizer.normalizeFuzzy(line.text) ?: continue
                val card = CanonicalArcana.byId(match.cardId) ?: continue
                val box = line.boundingBox
                val candidate = RecognizedTarotCard(
                    cardId = match.cardId,
                    name = card.canonicalName,
                    confidence = match.score,
                    boundingBox = box?.let { "${it.left},${it.top},${it.right},${it.bottom}" } ?: "",
                    orientation = null
                )
                val existing = bestByCard[match.cardId]
                if (existing == null || candidate.confidence > existing.confidence) {
                    bestByCard[match.cardId] = candidate
                }
            }
        }
        return bestByCard.values.sortedByDescending { it.confidence }
    }
}
