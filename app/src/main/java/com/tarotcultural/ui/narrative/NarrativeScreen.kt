package com.tarotcultural.ui.narrative

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.ui.graph.ConnectionsSection
import com.tarotcultural.ui.graph.EvidenceSheet
import com.tarotcultural.ui.graph.Viewed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.ui.ReadingViewModel
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.cardFlipIn
import com.tarotcultural.ui.theme.reveal
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar

/**
 * Narrativa de una lectura de varias cartas: las cartas en fila, el título,
 * los temas que las unen y la narración; cada carta abre su ficha.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NarrativeScreen(
    viewModel: ReadingViewModel,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit,
    graph: KnowledgeGraph? = null,
    onExplore: (String) -> Unit = {}
) {
    val reading = viewModel.reading.collectAsStateWithLifecycle().value
    var evidence by remember { mutableStateOf<Viewed?>(null) }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            if (reading == null || reading.narrative == null) {
                Text(
                    "La lectura aún no está construida.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Arcan.InkSoft,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                return@Column
            }
            val narrative = reading.narrative

            // Las cartas de la lectura, tocables
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
            ) {
                reading.cards.forEachIndexed { i, card ->
                    Column(
                        modifier = Modifier.width(86.dp).cardFlipIn(card.cardId, i)
                            .clickable { onOpenCard(card.cardId) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CardPlate(card.cardId, width = 64.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            card.canonicalName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Arcan.InkSoft,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Spacer(Modifier.height(16.dp))
                Eyebrow("Lectura cultural")
                Spacer(Modifier.height(8.dp))
                Text(
                    narrative.title,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.reveal(1, narrative.title)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    narrative.summary,
                    fontFamily = Cormorant,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.titleMedium,
                    color = Arcan.InkSoft
                )

                if (narrative.connectiveThemes.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        narrative.connectiveThemes.take(4).forEach { theme ->
                            Text(
                                theme,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Arcan.Ink,
                                modifier = Modifier
                                    .border(1.dp, Arcan.RuleStrong, RoundedCornerShape(50))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Ornament()

                narrative.fullNarrative.split("\n\n").forEachIndexed { i, paragraph ->
                    Text(
                        paragraph,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.reveal(3 + i, narrative.title).padding(bottom = 14.dp)
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Toca una carta para abrir su ficha.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Arcan.InkMuted,
                    modifier = Modifier.fillMaxWidth()
                        .background(Arcan.Card, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    textAlign = TextAlign.Center
                )

                if (graph != null) {
                    Ornament()
                    ConnectionsSection(
                        graph = graph,
                        cardIds = reading.cards.map { it.cardId },
                        onShowEvidence = { evidence = it },
                        onExplore = onExplore
                    )
                }
            }
        }
    }
    if (graph != null) {
        evidence?.let { v ->
            EvidenceSheet(graph, v, onDismiss = { evidence = null }) { id ->
                evidence = null
                onExplore(id)
            }
        }
    }
}
