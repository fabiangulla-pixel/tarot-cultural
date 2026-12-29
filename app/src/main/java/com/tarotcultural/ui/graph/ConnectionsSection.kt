package com.tarotcultural.ui.graph

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.graph.Connections
import com.tarotcultural.domain.graph.GraphPath
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.Traditions
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.reveal

/**
 * «Lo que la documentación une»: para cada par de cartas de la lectura,
 * relaciones directas y caminos cortos SOLO con afirmaciones con fuente, paso a
 * paso; aparte, los ejes que comparten según el catálogo (sin fuente). Si no hay
 * nada documentado, se dice, y la lectura de arriba queda como estaba.
 */
@Composable
fun ConnectionsSection(
    graph: KnowledgeGraph,
    cardIds: List<String>,
    onShowEvidence: (Viewed) -> Unit,
    onExplore: (String) -> Unit
) {
    val pairs = remember(graph, cardIds) { Connections.forReading(graph, cardIds) }
    Column(Modifier.fillMaxWidth()) {
        Eyebrow("Lo que la documentación une")
        Spacer(Modifier.height(6.dp))
        Text(
            "Caminos en la red de relaciones con fuente. Muestran por dónde se tocan las cartas " +
                "según las obras citadas; no son una interpretación.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkMuted
        )
        pairs.forEachIndexed { i, pair ->
            Column(Modifier.reveal(i, pair.a + pair.b).padding(top = 18.dp)) {
                Text(
                    "${graph.label(pair.a)} · ${graph.label(pair.b)}",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                if (!pair.hasDocumented) {
                    Text(
                        "La red cargada no documenta ningún vínculo entre estas dos cartas " +
                            "(hasta 4 pasos). La lectura de arriba se apoya solo en los ejes del catálogo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Arcan.InkSoft
                    )
                }
                for (a in pair.direct) {
                    StepRow(graph.sentence(a, pair.a), "relación directa") { onShowEvidence(Viewed(a, pair.a)) }
                }
                pair.paths.forEachIndexed { n, path ->
                    PathBlock(graph, path, n + 1, onShowEvidence, onExplore)
                }
                if (pair.seedThemes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Según el catálogo de ArcanApp (sin fuente), comparten: " +
                            pair.seedThemes.joinToString(", ") { it.lowercase() } + ".",
                        style = MaterialTheme.typography.bodySmall,
                        color = Arcan.InkSoft
                    )
                }
            }
        }
        if (cardIds.distinct().size > 1 && pairs.size < cardIds.distinct().size * (cardIds.distinct().size - 1) / 2) {
            Text(
                "Se muestran los primeros ${Connections.MAX_PAIRS} pares.",
                style = MaterialTheme.typography.bodySmall,
                color = Arcan.InkMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PathBlock(
    graph: KnowledgeGraph,
    path: GraphPath,
    number: Int,
    onShowEvidence: (Viewed) -> Unit,
    onExplore: (String) -> Unit
) {
    Column(Modifier.padding(top = 10.dp)) {
        // FlowRow: con dos tradiciones, la segunda etiqueta baja de línea en vez de
        // aplastarse a una letra por renglón.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Camino $number · ${path.length} pasos, inferido",
                style = MaterialTheme.typography.labelLarge,
                color = Arcan.Vermilion,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            path.traditions.forEach { Box(Modifier.align(Alignment.CenterVertically)) { Pill(Traditions.label(it) ?: it) } }
        }
        if (path.mixesTraditions) {
            Text(
                "Atención: mezcla tradiciones distintas; cada sistema por separado no une estas cartas así.",
                style = MaterialTheme.typography.bodySmall,
                color = Arcan.Alert
            )
        }
        for (step in path.steps) {
            StepRow(graph.sentence(step.assertion, step.fromNode), step.assertion.type.group.label.lowercase()) {
                onShowEvidence(Viewed(step.assertion, step.fromNode))
            }
        }
        path.intermediate.firstOrNull()?.let { mid ->
            Text(
                "Explorar ${graph.label(mid)} ›",
                color = Arcan.Vermilion,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(role = Role.Button) { onExplore(mid) }.padding(vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun StepRow(text: String, kind: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Ver evidencia", onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
        Text("$kind · ver fuente", style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
    }
}
