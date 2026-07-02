package com.tarotcultural.ui.narrative

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.ui.ReadingViewModel

/**
 * Narrativa múltiple: cartas de la lectura, temas conectivos y la narración
 * generada; cada carta enlaza a su ficha individual.
 */
@Composable
fun NarrativeScreen(
    viewModel: ReadingViewModel,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    val reading = viewModel.reading.collectAsStateWithLifecycle().value

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Volver") }

        if (reading == null || reading.narrative == null) {
            Text("La lectura aún no está construida.")
            return@Column
        }
        val narrative = reading.narrative

        Text(narrative.title, style = MaterialTheme.typography.headlineSmall)
        Text(
            narrative.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            narrative.connectiveThemes.take(4).forEach { theme ->
                AssistChip(onClick = {}, label = { Text(theme) })
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Text(narrative.fullNarrative, style = MaterialTheme.typography.bodyLarge)
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        Text("Fichas individuales", style = MaterialTheme.typography.titleMedium)
        reading.cards.forEach { card ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(card.canonicalName)
                    TextButton(onClick = { onOpenCard(card.cardId) }) { Text("Abrir ficha") }
                }
            }
        }
    }
}
