package com.tarotcultural.ui.graph

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import com.tarotcultural.ui.theme.reveal
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val TYPE_GROUPS: List<Pair<String, Set<NodeType>?>> = listOf(
    "Todo" to null,
    "Cartas" to setOf(NodeType.CARD),
    "Ejes" to setOf(NodeType.CONCEPT),
    "Símbolos" to setOf(NodeType.SYMBOL),
    "Correspondencias" to setOf(
        NodeType.LETTER, NodeType.PATH, NodeType.SEFIRA, NodeType.PLANET,
        NodeType.SIGN, NodeType.ELEMENT, NodeType.SUIT, NodeType.DECAN
    ),
    "Obras y mazos" to setOf(NodeType.WORK, NodeType.AUTHOR, NodeType.DECK, NodeType.TRADITION)
)

/**
 * «La red»: buscar y recorrer el grafo. Sin nodo abierto muestra la lista
 * (búsqueda, tipos, grado); con nodo, su red inmediata dibujada y la lista
 * equivalente de relaciones, cada una con su evidencia.
 */
@Composable
fun ExplorerScreen(
    graph: KnowledgeGraph?,
    startNode: String?,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    val history = remember { mutableStateListOf<String>().apply { startNode?.let { add(it) } } }
    var filter by remember { mutableStateOf(GraphFilter.DEFAULT) }
    var evidence by remember { mutableStateOf<Viewed?>(null) }
    val current = history.lastOrNull()

    // Con nodo inicial, volver desde él sale de la pantalla; si no, vuelve a la lista.
    val canPopInside = history.isNotEmpty() && !(history.size == 1 && startNode != null)
    val goBack: () -> Unit = {
        if (canPopInside) history.removeAt(history.lastIndex) else onBack()
    }
    BackHandler(enabled = canPopInside) { goBack() }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(onBack = goBack, title = "La red")
        if (graph == null) {
            Text("Cargando la red…", color = Arcan.Muted, modifier = Modifier.padding(24.dp))
            return@Column
        }
        if (current == null) {
            NodeList(graph, filter, onFilter = { filter = it }, onOpen = { history.add(it) })
        } else {
            NodePage(
                graph, current, filter,
                onFilter = { filter = it },
                onOpenNode = { history.add(it) },
                onShowEvidence = { evidence = it },
                onOpenCard = onOpenCard
            )
        }
    }
    evidence?.let { v ->
        EvidenceSheet(graph ?: return@let, v, onDismiss = { evidence = null }) { id ->
            evidence = null
            history.add(id)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NodeList(
    graph: KnowledgeGraph,
    filter: GraphFilter,
    onFilter: (GraphFilter) -> Unit,
    onOpen: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf(0) }
    val results = graph.search(query, TYPE_GROUPS[group].second)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        item {
            Text("La red", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Cartas, ejes, símbolos, correspondencias y obras, unidos por relaciones con su fuente.",
                style = MaterialTheme.typography.bodyMedium,
                color = Arcan.Muted
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Arcan.Gold, unfocusedBorderColor = Arcan.Line,
                    focusedLabelColor = Arcan.Gold, cursorColor = Arcan.Gold
                )
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TYPE_GROUPS.forEachIndexed { i, (label, _) -> ToggleChip(label, group == i) { group = i } }
            }
            FilterBar(graph, filter, onFilter)
            Spacer(Modifier.height(8.dp))
            Text("${results.size} resultados. $DEGREE_NOTE", style = MaterialTheme.typography.bodySmall, color = Arcan.Faint)
            Spacer(Modifier.height(8.dp))
        }
        items(results, key = { it.id }) { node ->
            val degree = graph.degree(node.id, filter)
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(node.id) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    TypeBadge(node.type)
                    Text(node.label, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    if (degree == 1) "1 relación" else "$degree relaciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (degree == 0) Arcan.Faint else Arcan.Muted
                )
            }
        }
    }
}

@Composable
private fun NodePage(
    graph: KnowledgeGraph,
    nodeId: String,
    filter: GraphFilter,
    onFilter: (GraphFilter) -> Unit,
    onOpenNode: (String) -> Unit,
    onShowEvidence: (Viewed) -> Unit,
    onOpenCard: (String) -> Unit
) {
    val node = graph.node(nodeId) ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp).padding(bottom = 32.dp)
    ) {
        Column(Modifier.reveal(0, nodeId)) {
            TypeBadge(node.type)
            Spacer(Modifier.height(4.dp))
            Text(node.label, style = MaterialTheme.typography.displaySmall)
            (node.citation?.takeIf { it != node.label } ?: node.description)?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Arcan.Muted)
            }
            if (node.type == NodeType.CARD) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Abrir la ficha ›",
                    color = Arcan.Gold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { onOpenCard(nodeId.substringAfter(':')) }.padding(vertical = 6.dp)
                )
            }
        }
        Ornament()
        FilterBar(graph, filter, onFilter)
        Spacer(Modifier.height(8.dp))
        EgoNetwork(graph, nodeId, filter, onOpenNode, Modifier.reveal(1, nodeId))
        Spacer(Modifier.height(6.dp))
        val degree = graph.degree(nodeId, filter)
        Text(
            "$degree relaciones con estos filtros. $DEGREE_NOTE",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.Faint
        )
        Text(
            "Trazo continuo: con fuente. Trazo discontinuo: semilla sin cita. La forma indica el tipo de nodo.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.Faint
        )
        Column(Modifier.reveal(2, nodeId)) {
            RelationsList(graph, nodeId, filter, onShowEvidence, onOpenNode)
        }
    }
}

/**
 * Red inmediata de un nodo: el centro y hasta 12 vecinos en círculo. Es un
 * resumen visual; la lista de debajo contiene lo mismo, completo y accesible.
 */
@Composable
fun EgoNetwork(
    graph: KnowledgeGraph,
    nodeId: String,
    filter: GraphFilter,
    onOpenNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val relations = graph.relationsOf(nodeId, filter)
    val neighbors = relations.groupBy { it.other(nodeId) }.entries
        .sortedBy { NodeType.ofNode(it.key)?.ordinal ?: 99 }
        .take(12)
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Arcan.Parchment, fontSize = 11.sp)
    val centerStyle = TextStyle(color = Arcan.GoldBright, fontSize = 13.sp)
    val positions = remember { mutableStateListOf<Pair<String, Offset>>() }
    val summary = "Red de ${graph.label(nodeId)}: " +
        if (neighbors.isEmpty()) "sin vecinos con estos filtros" else neighbors.joinToString(", ") { graph.label(it.key) }

    Canvas(
        modifier.fillMaxWidth().height(300.dp)
            .semantics { contentDescription = summary }
            .pointerInput(neighbors) {
                detectTapGestures { tap ->
                    positions.minByOrNull { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) }
                        ?.takeIf { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) < 48.dp.toPx() }
                        ?.let { onOpenNode(it.first) }
                }
            }
    ) {
        val c = Offset(size.width / 2, size.height / 2)
        val radius = minOf(size.width, size.height) / 2 - 34.dp.toPx()
        val r = 9.dp.toPx()
        positions.clear()
        neighbors.forEachIndexed { i, (id, links) ->
            val angle = -Math.PI / 2 + 2 * Math.PI * i / neighbors.size
            val p = Offset(c.x + radius * cos(angle).toFloat(), c.y + radius * sin(angle).toFloat())
            positions += id to p
            val documented = links.any { graph.isVerifiable(it) }
            drawLine(
                if (documented) Arcan.GoldDim else Arcan.Faint, c, p,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = if (documented) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
            val type = NodeType.ofNode(id) ?: NodeType.CONCEPT
            drawNodeShape(shapeOf(type), p, r, Arcan.Gold, filled = false)
            val text = graph.label(id).let { if (it.length > 16) it.take(15) + "…" else it }
            val layout = measurer.measure(text, labelStyle)
            val below = p.y >= c.y
            drawText(
                layout,
                topLeft = Offset(
                    (p.x - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width),
                    if (below) p.y + r + 4 else p.y - r - 4 - layout.size.height
                )
            )
        }
        val type = NodeType.ofNode(nodeId) ?: NodeType.CONCEPT
        drawNodeShape(shapeOf(type), c, r * 1.6f, Arcan.GoldBright, filled = true)
        val layout = measurer.measure(graph.label(nodeId).let { if (it.length > 22) it.take(21) + "…" else it }, centerStyle)
        drawText(layout, topLeft = Offset(c.x - layout.size.width / 2, c.y + r * 1.6f + 6))
    }
    if (relations.size > neighbors.sumOf { it.value.size }) {
        Text(
            "El dibujo muestra 12 vecinos; la lista de abajo los tiene todos.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.Faint
        )
    }
}
