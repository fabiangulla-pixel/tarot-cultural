package com.tarotcultural.ui.graph

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.tarotcultural.domain.graph.GraphFilter
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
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
    onExplore: (String) -> Unit,
    filter: GraphFilter = GraphFilter.DEFAULT,
    showEditorial: Boolean = true
) {
    val count = cardIds.distinct().size
    val total = count * (count - 1) / 2
    var offset by rememberSaveable(cardIds) { mutableIntStateOf(0) }
    val pairs = remember(graph, cardIds, filter, offset) {
        Connections.forReading(graph, cardIds, filter, offset = offset)
    }
    Column(Modifier.fillMaxWidth()) {
        Eyebrow("Lo que la documentación une")
        Spacer(Modifier.height(6.dp))
        Text(
            "Cada paso tiene una fuente. Toca una frase para consultarla. " +
                "Los recorridos son inferencias de ArcanApp.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkMuted
        )
        if (total > Connections.MAX_PAIRS) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = offset > 0, onClick = { offset -= Connections.MAX_PAIRS }) { Text("Atrás") }
                Text("${offset + 1}–${offset + pairs.size} de $total", style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = offset + pairs.size < total, onClick = { offset += Connections.MAX_PAIRS }) { Text("Siguientes") }
            }
        }
        pairs.forEachIndexed { i, pair ->
            Column(Modifier.reveal(i, pair.a + pair.b).padding(top = 18.dp)) {
                Text(
                    "${graph.label(pair.a)} · ${graph.label(pair.b)}",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                if (!pair.hasDocumented) {
                    Text(
                        "No se encontraron vínculos con fuente de hasta cuatro pasos con estos filtros.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Arcan.InkSoft
                    )
                }
                for (a in pair.direct) {
                    StepRow(graph.sentence(a, pair.a), "relación directa") { onShowEvidence(Viewed(a, pair.a)) }
                }
                pair.routes.forEachIndexed { n, routes ->
                    PathBlock(graph, routes, n + 1, onShowEvidence, onExplore)
                }
                if (pair.scenes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Eyebrow("Obras en común")
                    for (scene in pair.scenes) {
                        val work = graph.node(scene.first().to)
                        Text(work?.description ?: graph.label(scene.first().to), style = MaterialTheme.typography.titleMedium)
                        Text(graph.label(scene.first().to), style = MaterialTheme.typography.bodyMedium)
                        for (link in scene) {
                            StepRow("${graph.label(link.from)} · ${link.note.orEmpty()}", "escena") {
                                onShowEvidence(Viewed(link, link.from))
                            }
                        }
                    }
                }
                if (showEditorial && pair.seedThemes.isNotEmpty()) {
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PathBlock(
    graph: KnowledgeGraph,
    routes: List<GraphPath>,
    number: Int,
    onShowEvidence: (Viewed) -> Unit,
    onExplore: (String) -> Unit
) {
    val path = routes.first()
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
                "Este recorrido combina atribuciones de distintas tradiciones.",
                style = MaterialTheme.typography.bodySmall,
                color = Arcan.Alert
            )
        }
        for ((index, step) in path.steps.withIndex()) {
            val variants = routes.map { it.steps[index] }.distinctBy { it.assertion.id }
            for (variant in variants) {
                val label = if (variant == step) step.assertion.type.group.label.lowercase() else "otra atribución"
                StepRow(graph.sentence(variant.assertion, variant.fromNode), label) {
                    onShowEvidence(Viewed(variant.assertion, variant.fromNode))
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (mid in path.intermediate) {
                Text(
                    "Explorar ${graph.label(mid)} ›",
                    color = Arcan.Vermilion,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable(role = Role.Button) { onExplore(mid) }.padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun StepRow(text: String, kind: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Ver evidencia", onClick = onClick)
            .heightIn(min = 48.dp).padding(vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
        Text("$kind · ver fuente", style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
    }
}
