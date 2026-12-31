package com.tarotcultural.data.recognition

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.normalization.ArcanaNameNormalizer
import com.tarotcultural.domain.recognition.CardRegion
import com.tarotcultural.domain.recognition.LabelReading
import com.tarotcultural.domain.recognition.LabelReadings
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

        val found = mutableListOf<Pair<LabelReading, Rect?>>()
        for (line in text.textBlocks.flatMap { it.lines }) {
            // Varias cartas alineadas pueden caer en UNA línea de OCR:
            // se prueba la línea completa y sus n-gramas de palabras.
            for (candidateText in wordNgrams(line.text)) {
                val match = ArcanaNameNormalizer.normalizeFuzzy(candidateText) ?: continue
                val box = boxOf(candidateText, line)
                found += LabelReading(
                    cardId = match.cardId,
                    score = match.score,
                    numeralOnly = match.numeralOnly,
                    centerX = box?.exactCenterX() ?: 0f,
                    width = box?.width()?.toFloat() ?: 0f
                ) to line.boundingBox
            }
        }

        val kept = LabelReadings.withoutRedundantNumerals(found.map { it.first }).toSet()
        return found.filter { it.first in kept }
            .groupBy { it.first.cardId }
            .mapNotNull { (cardId, readings) ->
                val (best, box) = readings.maxBy { it.first.score }
                val card = TarotCatalog.byId(cardId) ?: return@mapNotNull null
                RecognizedTarotCard(
                    cardId = cardId,
                    name = card.canonicalName,
                    confidence = best.score,
                    boundingBox = box?.let { "${it.left},${it.top},${it.right},${it.bottom}" } ?: "",
                    orientation = null
                )
            }
            .sortedByDescending { it.confidence }
    }

    /** Caja de esas palabras dentro de la línea, que puede abarcar varias cartas. */
    private fun boxOf(words: String, line: Text.Line): Rect? {
        val wanted = words.split(Regex("\\s+"))
        val at = line.elements.windowed(wanted.size).firstOrNull { w -> w.map { it.text } == wanted }
        val boxes = at?.mapNotNull { it.boundingBox }.orEmpty()
        if (boxes.isEmpty()) return line.boundingBox
        return Rect(boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom })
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
