package com.tarotcultural.ui.corpus

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotcultural.di.AppContainer
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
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
                lastResult = "Importado \"$name\": ${segments.size} segmentos, " +
                    "$assigned asignados a cartas."
            } catch (e: Exception) {
                lastResult = "No se pudo importar el archivo. Comprueba el formato e inténtalo de nuevo."
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 32.dp)
        ) {
            Eyebrow("Material de estudio")
            Spacer(Modifier.height(6.dp))
            Text("Notas de clase", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(10.dp))
            Text(
                "Importa un texto (.txt), subtítulos (.srt) o una transcripción del proyecto (.json). " +
                    "Los fragmentos se añaden a las fichas de las cartas mencionadas. " +
                    "Las notas de la academia se consultan en cada ficha y se cuentan aparte.",
                style = MaterialTheme.typography.bodyMedium,
                color = Arcan.InkSoft
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    filePicker.launch(
                        arrayOf("text/plain", "application/json", "application/x-subrip", "*/*")
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Outlined.FileUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Importar transcripción", style = MaterialTheme.typography.labelLarge)
            }
            lastResult?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Arcan.Ink)
            }

            Ornament()

            Eyebrow("Estado")
            Spacer(Modifier.height(12.dp))
            val s = status
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("${s?.totalSegments ?: 0}", "fragmentos", Modifier.weight(1f))
                Stat("${s?.assignedSegments ?: 0}", "con carta", Modifier.weight(1f))
                Stat(
                    "${s?.cardsWithSegments ?: 0}/${TarotCatalog.cards.size}",
                    "cartas",
                    Modifier.weight(1f)
                )
            }
            if (s != null && s.sources.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Fuentes: " + s.sources.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Arcan.InkMuted
                )
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier.background(Arcan.Card, RoundedCornerShape(14.dp))
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Arcan.Ink)
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Arcan.InkSoft,
            textAlign = TextAlign.Center
        )
    }
}
