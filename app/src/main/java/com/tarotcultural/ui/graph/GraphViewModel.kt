package com.tarotcultural.ui.graph

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tarotcultural.di.AppContainer
import com.tarotcultural.domain.graph.KnowledgeGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Carga el grafo una vez, fuera del hilo principal, y lo comparte entre pantallas. */
class GraphViewModel(private val container: AppContainer) : ViewModel() {
    private val _graph = MutableStateFlow<KnowledgeGraph?>(null)
    val graph: StateFlow<KnowledgeGraph?> = _graph.asStateFlow()

    init {
        viewModelScope.launch {
            _graph.value = withContext(Dispatchers.Default) { container.knowledgeGraph }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                GraphViewModel(container) as T
        }
    }
}
