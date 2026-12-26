package com.tarotcultural.ui.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.domain.model.MajorArcanaCard
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.ReadingViewModel

/**
 * Resultados del reconocimiento: cartas detectadas con confianza, corrección
 * manual (cambiar, quitar, añadir) y confirmación hacia ficha o narrativa.
 */
@Composable
fun RecognitionResultScreen(
    viewModel: ReadingViewModel,
    onConfirmSingle: (String) -> Unit,
    onConfirmMultiple: () -> Unit,
    onBack: () -> Unit
) {
    val state = viewModel.recognition.collectAsStateWithLifecycle()
    val cards = (state.value as? ReadingViewModel.RecognitionState.Done)?.cards.orEmpty()
    var noKnowledge by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Cartas detectadas", style = MaterialTheme.typography.headlineSmall)
        if (cards.isEmpty()) {
            Text(
                "No se reconoció ninguna carta. Puedes añadirla manualmente " +
                    "o volver a capturar con mejor luz y el rótulo visible.",
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(cards) { index, card ->
                var menuOpen by remember { mutableStateOf(false) }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Confianza: ${(card.confidence * 100).toInt()} %" +
                                    if (card.needsManualReview) " — revisar" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (card.needsManualReview)
                                    MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { menuOpen = true }) { Text("Corregir") }
                        CardPickerMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            onPick = { arcana ->
                                viewModel.correctCard(index, arcana.cardId, arcana.canonicalName)
                            },
                            extraAction = "Quitar esta carta" to { viewModel.removeCard(index) }
                        )
                    }
                }
            }
        }

        if (noKnowledge) {
            Text(
                "Todavía no hay ficha para esta carta.",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        AddCardRow(onAdd = { id, name -> viewModel.addCard(id, name) })

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("Volver a escanear") }
            Button(
                enabled = cards.isNotEmpty(),
                onClick = {
                    viewModel.buildReading { count ->
                        when {
                            count == 0 -> noKnowledge = true
                            count == 1 -> onConfirmSingle(cards.first().cardId)
                            else -> onConfirmMultiple()
                        }
                    }
                }
            ) {
                Text(if (cards.size >= 2) "Leer narrativa" else "Ver ficha")
            }
        }
    }
}

@Composable
private fun AddCardRow(onAdd: (String, String) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { menuOpen = true }) { Text("+ Añadir carta manualmente") }
        CardPickerMenu(
            expanded = menuOpen,
            onDismiss = { menuOpen = false },
            onPick = { arcana -> onAdd(arcana.cardId, arcana.canonicalName) }
        )
    }
}

/**
 * Selector de las 78 cartas en dos niveles: primero el grupo (mayores o un
 * palo), luego la carta. Una sola lista de 78 sería inmanejable en un teléfono.
 */
@Composable
private fun CardPickerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onPick: (MajorArcanaCard) -> Unit,
    extraAction: Pair<String, () -> Unit>? = null
) {
    var group by remember { mutableStateOf<String?>(null) }
    val close = { group = null; onDismiss() }
    DropdownMenu(expanded = expanded, onDismissRequest = close) {
        val selected = TarotCatalog.groups.firstOrNull { it.first == group }
        if (selected == null) {
            TarotCatalog.groups.forEach { (name, _) ->
                DropdownMenuItem(text = { Text("$name  ›") }, onClick = { group = name })
            }
            extraAction?.let { (label, action) ->
                DropdownMenuItem(text = { Text(label) }, onClick = { action(); close() })
            }
        } else {
            DropdownMenuItem(text = { Text("‹  ${selected.first}") }, onClick = { group = null })
            selected.second.forEach { arcana ->
                DropdownMenuItem(
                    text = { Text(arcana.canonicalName) },
                    onClick = { onPick(arcana); close() }
                )
            }
        }
    }
}
