package com.tarotcultural.domain.model

import kotlinx.serialization.Serializable

/**
 * Catálogo canónico: identidad estable de un arcano mayor, independiente del
 * mazo físico. `cardId` es el identificador agnóstico de mazo (the_fool, ...).
 */
@Serializable
data class MajorArcanaCard(
    val cardId: String,
    val canonicalName: String,
    val number: Int,
    val aliases: List<String>,
    val coreSymbols: List<String>,
    val iconographicMarkers: List<String>,
    val culturalThemes: List<String>,
    /**
     * Formas que solo valen para leer el rótulo de una carta con OCR, no para
     * buscar menciones en el habla: «QUEEN CUPS» (el «of» diminuto del mazo
     * Waite-Smith se pierde en el OCR) sí; en una transcripción, «dos copas»
     * suele ser vino, no un arcano.
     */
    val ocrAliases: List<String> = emptyList()
)

/**
 * Ficha de conocimiento cultural de un arcano. Se construye a partir del
 * corpus de clases grabadas (segmentos transcritos y asignados); la app
 * arranca con una semilla curada que el corpus va reemplazando/enriqueciendo.
 *
 * `sourceSegments` guarda los IDs de los segmentos de transcripción de los
 * que proviene el contenido: cada afirmación es rastreable a su fuente.
 */
@Serializable
data class MajorArcanaKnowledge(
    val cardId: String,
    val canonicalName: String,
    val alternativeNames: List<String> = emptyList(),
    val symbolicKeywords: List<String> = emptyList(),
    val visualMotifs: List<String> = emptyList(),
    val literaryContexts: List<String> = emptyList(),
    val pictorialContexts: List<String> = emptyList(),
    val historicalContexts: List<String> = emptyList(),
    val socialContexts: List<String> = emptyList(),
    val longDescription: String = "",
    val academicSummary: String = "",
    val narrativeHooks: List<String> = emptyList(),
    val sourceSegments: List<String> = emptyList(),
    /** Ecos mitológicos (dioses, héroes, relatos) que se han leído en la carta. */
    val mythologicalContexts: List<String> = emptyList(),
    /** Historia de las lecturas esotéricas: cábala, astrología, Golden Dawn. */
    val esotericContexts: List<String> = emptyList(),
    /** Lecturas externas: «cita» o «cita <https://...>» (la UI abre el enlace). */
    val furtherReading: List<String> = emptyList(),
    /** Lo que aportaron las clases del curso, redactado como prosa de ficha. */
    val classNotes: List<String> = emptyList()
)

/** Resultado del motor de reconocimiento para una carta detectada. */
data class RecognizedTarotCard(
    val cardId: String,
    val name: String,
    val confidence: Float,
    val boundingBox: String,
    val orientation: String? = null,
    /** De dónde sale la identificación: el rótulo impreso, la imagen o ambos. */
    val source: RecognitionSource = RecognitionSource.LABEL,
    /** Otras cartas que el modelo de visión considera posibles, en orden. */
    val alternatives: List<String> = emptyList()
) {
    /** Bajo este umbral la UI debe ofrecer corrección manual. */
    val needsManualReview: Boolean get() = confidence < LOW_CONFIDENCE_THRESHOLD

    companion object {
        const val LOW_CONFIDENCE_THRESHOLD = 0.65f
    }
}

/** Origen de una identificación. */
enum class RecognitionSource { LABEL, IMAGE, LABEL_AND_IMAGE, MANUAL }

/** Narración relacional generada para dos o más cartas. */
data class TarotNarrative(
    val title: String,
    val summary: String,
    val fullNarrative: String,
    val connectiveThemes: List<String>
)

/**
 * Segmento de una transcripción de clase: unidad mínima de conocimiento.
 * `assignedCards` son los cardId a los que el segmentador lo vinculó;
 * `themes` los temas del léxico detectados; `entities` autores, obras,
 * épocas o corrientes mencionadas.
 */
@Serializable
data class TranscriptSegment(
    val segmentId: String,
    val sourceName: String,
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val text: String,
    val assignedCards: List<String> = emptyList(),
    val themes: List<String> = emptyList(),
    val entities: List<String> = emptyList()
)

/** Estado de indexación del corpus, para la pantalla de administración. */
data class CorpusStatus(
    val totalSegments: Int,
    val assignedSegments: Int,
    val cardsWithSegments: Int,
    val sources: List<String>
)
