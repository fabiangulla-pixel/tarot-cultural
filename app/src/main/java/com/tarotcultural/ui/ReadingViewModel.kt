package com.tarotcultural.ui

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tarotcultural.di.AppContainer
import com.tarotcultural.domain.model.MajorArcanaKnowledge
import com.tarotcultural.domain.model.RecognitionSource
import com.tarotcultural.domain.model.RecognizedTarotCard
import com.tarotcultural.domain.model.TarotNarrative
import com.tarotcultural.domain.usecase.BuildReadingUseCase
import com.tarotcultural.domain.recognition.CardRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Estado compartido de una lectura: reconocimiento → corrección manual →
 * fichas + narrativa. Vive a nivel de NavHost para que todas las pantallas
 * vean la misma lectura.
 */
class ReadingViewModel(private val container: AppContainer) : ViewModel() {

    sealed interface RecognitionState {
        data object Idle : RecognitionState
        data object Processing : RecognitionState
        data class Done(val cards: List<RecognizedTarotCard>) : RecognitionState
        data class Error(val message: String) : RecognitionState
    }

    private val _recognition = MutableStateFlow<RecognitionState>(RecognitionState.Idle)
    val recognition: StateFlow<RecognitionState> = _recognition.asStateFlow()

    private val _reading = MutableStateFlow<BuildReadingUseCase.Reading?>(null)
    val reading: StateFlow<BuildReadingUseCase.Reading?> = _reading.asStateFlow()

    private val _cardDetail = MutableStateFlow<MajorArcanaKnowledge?>(null)
    val cardDetail: StateFlow<MajorArcanaKnowledge?> = _cardDetail.asStateFlow()

    val narrative: TarotNarrative? get() = _reading.value?.narrative

    /** Abre el modelo de visión en segundo plano para que la primera captura no espere. */
    fun warmUpVision() {
        val model = container.visionClassifier ?: return
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { model.warmUp() }
        }
    }

    fun recognize(image: Bitmap, cardRegion: CardRegion? = null) {
        _recognition.value = RecognitionState.Processing
        viewModelScope.launch {
            try {
                val cards = container.recognizeCards(image, cardRegion)
                _recognition.value = RecognitionState.Done(cards)
            } catch (e: Exception) {
                _recognition.value = RecognitionState.Error(
                    e.message ?: "Error de reconocimiento"
                )
            }
        }
    }

    /** Muestra un error en la pantalla de escaneo (captura o imagen fallida). */
    fun reportError(message: String) {
        _recognition.value = RecognitionState.Error(message)
    }

    /** Corrección manual: reemplaza la identificación de una carta detectada. */
    fun correctCard(index: Int, newCardId: String, newName: String) {
        val current = _recognition.value as? RecognitionState.Done ?: return
        val updated = current.cards.toMutableList()
        if (index !in updated.indices) return
        updated[index] = updated[index].copy(
            cardId = newCardId,
            name = newName,
            confidence = 1.0f, // corregida por el usuario: confianza plena
            source = RecognitionSource.MANUAL,
            alternatives = emptyList()
        )
        _recognition.value = RecognitionState.Done(updated)
    }

    /** Elimina una detección espuria. */
    fun removeCard(index: Int) {
        val current = _recognition.value as? RecognitionState.Done ?: return
        val updated = current.cards.toMutableList()
        if (index in updated.indices) updated.removeAt(index)
        _recognition.value = RecognitionState.Done(updated)
    }

    /** Añade a mano una carta que el motor no vio. */
    fun addCard(cardId: String, name: String) {
        val current = _recognition.value as? RecognitionState.Done
            ?: RecognitionState.Done(emptyList())
        _recognition.value = RecognitionState.Done(
            current.cards + RecognizedTarotCard(
                cardId = cardId, name = name, confidence = 1.0f,
                boundingBox = "", orientation = null, source = RecognitionSource.MANUAL
            )
        )
    }

    /** Confirma la identificación y construye la lectura (fichas + narrativa). */
    fun buildReading(onReady: (cardCount: Int) -> Unit) {
        val cards = (_recognition.value as? RecognitionState.Done)?.cards ?: return
        viewModelScope.launch {
            val reading = container.buildReading(cards.map { it.cardId }.distinct())
            _reading.value = reading
            onReady(reading.cards.size)
        }
    }

    fun loadCardDetail(cardId: String) {
        viewModelScope.launch {
            _cardDetail.value = container.getCardKnowledge(cardId)
        }
    }

    fun resetForNewScan() {
        _recognition.value = RecognitionState.Idle
        _reading.value = null
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ReadingViewModel(container) as T
        }
    }
}
