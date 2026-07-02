package com.tarotcultural.ui.carddetail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.domain.model.CanonicalArcana
import com.tarotcultural.ui.ReadingViewModel

/**
 * Ficha cultural de una carta: bloques expandibles por dimensión
 * (símbolos, historia, pintura, literatura, contexto social, fuentes).
 */
@Composable
fun CardDetailScreen(
    cardId: String,
    viewModel: ReadingViewModel,
    onBack: () -> Unit
) {
    LaunchedEffect(cardId) { viewModel.loadCardDetail(cardId) }
    val knowledge = viewModel.cardDetail.collectAsStateWithLifecycle().value
    val catalog = CanonicalArcana.byId(cardId)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Volver") }

        if (knowledge == null) {
            Text("Cargando ficha…")
            return@Column
        }

        Text(knowledge.canonicalName, style = MaterialTheme.typography.headlineMedium)
        catalog?.let {
            Text(
                "Arcano ${it.number}" +
                    if (knowledge.alternativeNames.isNotEmpty())
                        " · " + knowledge.alternativeNames.joinToString(" · ")
                    else "",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        Text(knowledge.longDescription, style = MaterialTheme.typography.bodyLarge)

        ExpandableSection("Símbolos principales", initiallyExpanded = true) {
            Text(
                (catalog?.coreSymbols.orEmpty() + knowledge.symbolicKeywords)
                    .distinct().joinToString(" · ")
            )
        }
        ExpandableSection("Historia cultural") {
            BulletList(knowledge.historicalContexts)
        }
        ExpandableSection("Tradición pictórica") {
            BulletList(knowledge.pictorialContexts)
        }
        ExpandableSection("Ecos literarios y filosóficos") {
            BulletList(knowledge.literaryContexts)
        }
        ExpandableSection("Contexto social") {
            BulletList(knowledge.socialContexts)
        }
        ExpandableSection("Resumen interpretativo") {
            Text(knowledge.academicSummary)
        }
        ExpandableSection("Fuentes (segmentos del corpus)") {
            Text(
                knowledge.sourceSegments.joinToString("\n"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExpandableSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                (if (expanded) "▾ " else "▸ ") + title,
                style = MaterialTheme.typography.titleMedium
            )
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) { content() }
            }
        }
    }
}

@Composable
private fun BulletList(items: List<String>) {
    if (items.isEmpty()) {
        Text(
            "Aún sin contenido del corpus para esta sección.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column {
        items.forEach { Text("• $it", modifier = Modifier.padding(bottom = 6.dp)) }
    }
}
