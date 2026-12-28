package com.tarotcultural.data.recognition

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import com.tarotcultural.domain.recognition.CardRegion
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

    override suspend fun recognize(image: Bitmap, cardRegion: CardRegion?): List<RecognizedTarotCard> {
        val input = InputImage.fromBitmap(image, 0)
        val text = suspendCancellableCoroutine { cont ->
            recognizer.process(input)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }

        val bestByCard = mutableMapOf<String, RecognizedTarotCard>()
        for (block in text.textBlocks) {
            for (line in block.lines) {
                // Varias cartas alineadas pueden caer en UNA línea de OCR:
                // se prueba la línea completa y sus n-gramas de palabras.
                for (candidateText in wordNgrams(line.text)) {
                    val match = ArcanaNameNormalizer.normalizeFuzzy(candidateText) ?: continue
                    val card = TarotCatalog.byId(match.cardId) ?: continue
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
        }
        return bestByCard.values.sortedByDescending { it.confidence }
    }

    /** La línea completa más sus n-gramas de 1 a 4 palabras. */
    internal fun wordNgrams(line: String, maxWords: Int = 4): List<String> {
        val words = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val ngrams = mutableListOf(line)
        for (n in 1..maxWords) {
            for (i in 0..words.size - n) {
                ngrams += words.subList(i, i + n).joinToString(" ")
            }
        }
        return ngrams.distinct()
    }
}
