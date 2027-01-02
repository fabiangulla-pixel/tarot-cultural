package com.tarotcultural.di

import android.content.Context
import com.tarotcultural.data.graph.GraphLoader
import com.tarotcultural.data.local.TarotDatabase
import com.tarotcultural.data.parser.TranscriptSegmenter
import com.tarotcultural.data.recognition.HybridRecognitionEngine
import com.tarotcultural.data.recognition.OcrTarotRecognitionEngine
import com.tarotcultural.data.recognition.OnnxCardClassifier
import com.tarotcultural.data.repository.KnowledgeMerger
import com.tarotcultural.data.repository.RoomCardKnowledgeRepository
import com.tarotcultural.data.repository.RoomCorpusRepository
import com.tarotcultural.data.repository.SeedKnowledgeLoader
import com.tarotcultural.domain.storytelling.RuleBasedNarrativeEngine
import com.tarotcultural.domain.usecase.BuildReadingUseCase
import com.tarotcultural.domain.usecase.GetCardKnowledgeUseCase
import com.tarotcultural.domain.usecase.IngestTranscriptUseCase
import com.tarotcultural.domain.usecase.RecognizeCardsUseCase
import com.tarotcultural.data.cabala.CabalaLoader
import com.tarotcultural.data.egipto.EgiptoLoader
import com.tarotcultural.data.iconography.IconographyLoader
import com.tarotcultural.data.jung.JungLoader
import com.tarotcultural.data.literatura.LiteraturaLoader
import com.tarotcultural.data.store.createStore
import com.tarotcultural.data.taller.DesignStore
import com.tarotcultural.data.taller.PieceLoader
import com.tarotcultural.data.tiradas.TiradasLoader

/**
 * Inyección de dependencias manual (el proyecto es pequeño; Hilt sería
 * sobrecarga). Un único grafo por proceso.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val db = TarotDatabase.get(appContext)
    private val segmenter = TranscriptSegmenter()

    private val merger = KnowledgeMerger(db, segmenter)

    val knowledgeRepository = RoomCardKnowledgeRepository(db, merger) {
        SeedKnowledgeLoader.load(appContext)
    }
    val corpusRepository = RoomCorpusRepository(db, segmenter, knowledgeRepository, merger)

    /** Modelo de visión local; null si el APK no lo trae (entonces solo se lee el rótulo). */
    val visionClassifier = OnnxCardClassifier.create(appContext)
    val recognitionEngine = HybridRecognitionEngine(OcrTarotRecognitionEngine(), visionClassifier)
    val narrativeEngine = RuleBasedNarrativeEngine()

    val recognizeCards = RecognizeCardsUseCase(recognitionEngine)
    val getCardKnowledge = GetCardKnowledgeUseCase(knowledgeRepository)
    val buildReading = BuildReadingUseCase(knowledgeRepository, narrativeEngine)
    val ingestTranscript = IngestTranscriptUseCase(corpusRepository)

    /** Grafo de conocimiento: se arma una vez, fuera del hilo principal (ver GraphViewModel). */
    val knowledgeGraph by lazy { GraphLoader.load(appContext) }

    /** Línea de tiempo iconográfica: índice pequeño; las miniaturas se leen al mostrarse. */
    val iconography by lazy { IconographyLoader.load(appContext) }

    /** Lectura junguiana y posjunguiana: un JSON pequeño con texto propio. */
    val jung by lazy { JungLoader.load(appContext) }

    /** La cábala y el tarot: el Árbol, las letras y la lectura por carta. */
    val cabala by lazy { CabalaLoader.load(appContext) }

    /** Egipto y el mazo Thoth: el panteón, las cartas y los ensayos. */
    val egipto by lazy { EgiptoLoader.load(appContext) }

    /** Las tiradas: cuatro esquemas históricos y cómo ordenan un relato. */
    val tiradas by lazy { TiradasLoader.load(appContext) }

    /** «Crea tu propia carta»: piezas recortadas de grabados y las cartas guardadas. */
    val pieces by lazy { PieceLoader.load(appContext) }
    val designs by lazy { DesignStore(java.io.File(appContext.filesDir, "taller")) }

    /** Las compras. Apagadas salvo que se compile con -Pventas=si (ver docs/COBROS.md). */
    val store = createStore(appContext)

    /** Las cartas en la literatura, la filosofía y la cultura popular: escena y papel. */
    val literatura by lazy { LiteraturaLoader.load(appContext) }
}
