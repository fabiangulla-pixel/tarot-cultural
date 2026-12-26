package com.tarotcultural.ui.corpus

import com.tarotcultural.domain.model.TarotCatalog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tarotcultural.di.AppContainer
import kotlinx.coroutines.launch

/**
 * Administración del corpus: importar transcripciones (.txt, .srt o .json
 * del pipeline Python), ejecutar la ingesta y ver el estado de indexación.
 *
 * Los videos/audios se transcriben FUERA del dispositivo con
 * `corpus_pipeline/` (Whisper local en el PC); la app ingiere el resultado.
 */
@Composable
fun CorpusScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by container.corpusRepository.observeStatus()
        .collectAsState(initial = null)
    var lastResult by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val name = uri.lastPathSegment ?: "transcripcion"
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.use { it.readText() }
                    .orEmpty()
                val segments = container.ingestTranscript(name, content)
                val assigned = segments.count { it.assignedCards.isNotEmpty() }
                lastResult = "Ingerido \"$name\": ${segments.size} segmentos, " +
                    "$assigned asignados a cartas."
            } catch (e: Exception) {
                lastResult = "Error al ingerir: ${e.message}"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text("← Volver") }
        Text("Corpus de clases", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Transcribe los videos de las clases en el PC con corpus_pipeline/ " +
                "(Whisper local, sin costo) y luego importa aquí el .json, .srt o .txt.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Button(onClick = {
            filePicker.launch(arrayOf("text/plain", "application/json", "application/x-subrip", "*/*"))
        }) {
            Text("Importar transcripción")
        }

        lastResult?.let {
            Text(it, modifier = Modifier.padding(vertical = 8.dp))
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text("Estado de indexación", style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.padding(vertical = 8.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (status == null) {
                    Text("Sin datos todavía.")
                } else {
                    Text("Segmentos totales: ${status!!.totalSegments}")
                    Text("Segmentos asignados a cartas: ${status!!.assignedSegments}")
                    Text("Cartas con material propio: ${status!!.cardsWithSegments} / ${TarotCatalog.cards.size}")
                    if (status!!.sources.isNotEmpty()) {
                        Text("Fuentes: " + status!!.sources.joinToString(", "))
                    }
                }
            }
        }
    }
}
