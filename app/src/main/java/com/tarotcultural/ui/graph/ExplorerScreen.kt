package com.tarotcultural.ui.graph

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import com.tarotcultural.ui.theme.reveal

private val TYPE_GROUPS: List<Pair<String, Set<NodeType>?>> = listOf(
    "Todo" to null,
    "Cartas" to setOf(NodeType.CARD),
    "Ejes" to setOf(NodeType.CONCEPT),
    "Símbolos" to setOf(NodeType.SYMBOL),
    "Correspondencias" to setOf(
        NodeType.LETTER, NodeType.PATH, NodeType.SEFIRA, NodeType.PLANET,
        NodeType.SIGN, NodeType.ELEMENT, NodeType.SUIT, NodeType.DECAN, NodeType.PILLAR
    ),
    "Dioses" to setOf(NodeType.DEITY),
    "Arquetipos" to setOf(NodeType.ARCHETYPE),
    "Obras y mazos" to setOf(NodeType.WORK, NodeType.AUTHOR, NodeType.DECK, NodeType.TRADITION)
)

/** Nodos que tienen un sitio en el Árbol. */
private val ON_TREE = setOf(NodeType.SEFIRA, NodeType.PATH, NodeType.LETTER)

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
    onOpenTree: (String) -> Unit,
    onOpenGod: (String) -> Unit,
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
        TopBar(onBack = goBack, title = if (current == null) "Mapa de relaciones" else "La red")
        if (graph == null) {
            Text("Cargando la red…", color = Arcan.InkSoft, modifier = Modifier.padding(24.dp))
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
                onOpenCard = onOpenCard,
                onOpenTree = onOpenTree,
                onOpenGod = onOpenGod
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NodeList(
    graph: KnowledgeGraph,
    filter: GraphFilter,
    onFilter: (GraphFilter) -> Unit,
    onOpen: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf(0) }
    val results = remember(graph, query, group) { graph.search(query, TYPE_GROUPS[group].second) }
    val degrees = remember(graph, filter) { graph.degrees(filter) }
    var moreFilters by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        item {
            Text("La red", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Cartas, ejes, símbolos, correspondencias y obras, unidos por relaciones con su fuente.",
                style = MaterialTheme.typography.bodyMedium,
                color = Arcan.InkSoft
            )
            Spacer(Modifier.height(16.dp))
        }
        // La búsqueda y los tipos se quedan arriba al bajar por la lista.
        stickyHeader {
            Column(Modifier.fillMaxWidth().background(Arcan.Paper).padding(bottom = 8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Arcan.Vermilion, unfocusedBorderColor = Arcan.RuleStrong,
                        focusedLabelColor = Arcan.Vermilion, cursorColor = Arcan.Vermilion
                    )
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(TYPE_GROUPS) { i, (label, _) -> ToggleChip(label, group == i) { group = i } }
                }
            }
        }
        item {
            val filtered = filter != GraphFilter.DEFAULT
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (results.size == 1) "1 resultado" else "${results.size} resultados",
                    style = MaterialTheme.typography.bodySmall,
                    color = Arcan.InkMuted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    (if (moreFilters) "Ocultar filtros" else if (filtered) "Filtros activos ›" else "Más filtros ›"),
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Vermilion,
                    modifier = Modifier.clickable { moreFilters = !moreFilters }.padding(vertical = 10.dp)
                )
            }
            AnimatedVisibility(moreFilters, enter = ArcanMotion.expand, exit = ArcanMotion.collapse) {
                Column {
                    FilterBar(graph, filter, onFilter)
                    Spacer(Modifier.height(6.dp))
                    Text(DEGREE_NOTE, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        items(results, key = { it.id }) { node ->
            val degree = degrees[node.id] ?: 0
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
                    color = if (degree == 0) Arcan.InkMuted else Arcan.InkSoft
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
    onOpenCard: (String) -> Unit,
    onOpenTree: (String) -> Unit,
    onOpenGod: (String) -> Unit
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
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
            }
            if (node.type == NodeType.CARD) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Abrir la ficha ›",
                    color = Arcan.Vermilion,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { onOpenCard(nodeId.substringAfter(':')) }.padding(vertical = 6.dp)
                )
            }
            if (node.type == NodeType.DEITY) {
                Text(
                    "Ver en el panteón ›",
                    color = Arcan.Vermilion,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { onOpenGod(nodeId) }.padding(vertical = 8.dp)
                )
            }
            if (node.type in ON_TREE) {
                Text(
                    "Ver en el Árbol de la Vida ›",
                    color = Arcan.Vermilion,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clickable { onOpenTree(nodeId) }.padding(vertical = 8.dp)
                )
            }
        }
        Ornament()
        FilterBar(graph, filter, onFilter)
        Spacer(Modifier.height(8.dp))
        NetworkPanel(graph, nodeId, filter, onShowEvidence, onOpenNode, Modifier.reveal(1, nodeId))
        Column(Modifier.reveal(2, nodeId)) {
            if (node.type == NodeType.CARD) KindredCards(graph, nodeId, filter, onOpenNode)
            RelationsList(graph, nodeId, filter, onShowEvidence, onOpenNode)
        }
        Spacer(Modifier.height(16.dp))
        Text(DEGREE_NOTE, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
    }
}
