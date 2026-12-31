package com.tarotcultural.ui.graph

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.graph.Assertion
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.domain.graph.Traditions
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.sheetMaxHeight
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.Eyebrow

/** Una relación vista desde un nodo: la afirmación y el extremo desde el que se lee. */
data class Viewed(val assertion: Assertion, val readFrom: String)

/** Forma por tipo de nodo: la red se lee sin depender del color. */
enum class NodeShape { CIRCLE, SQUARE, DIAMOND, TRIANGLE, HEXAGON, RING }

fun shapeOf(type: NodeType): NodeShape = when (type) {
    NodeType.CARD -> NodeShape.SQUARE
    NodeType.CONCEPT, NodeType.SYMBOL -> NodeShape.CIRCLE
    NodeType.WORK, NodeType.AUTHOR, NodeType.FRAGMENT -> NodeShape.TRIANGLE
    NodeType.DECK, NodeType.TRADITION -> NodeShape.HEXAGON
    NodeType.SUIT, NodeType.ELEMENT -> NodeShape.RING
    else -> NodeShape.DIAMOND
}

fun DrawScope.drawNodeShape(shape: NodeShape, center: Offset, r: Float, color: Color, filled: Boolean) {
    val style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else Stroke(r * 0.22f)
    when (shape) {
        NodeShape.CIRCLE -> drawCircle(color, r, center, style = style)
        NodeShape.RING -> {
            drawCircle(color, r, center, style = Stroke(r * 0.22f))
            drawCircle(color, r * 0.45f, center, style = style)
        }
        NodeShape.SQUARE -> drawRect(
            color, Offset(center.x - r * 0.72f, center.y - r), androidx.compose.ui.geometry.Size(r * 1.44f, r * 2f),
            style = style
        )
        else -> {
            val sides = when (shape) { NodeShape.TRIANGLE -> 3; NodeShape.HEXAGON -> 6; else -> 4 }
            val path = Path()
            for (i in 0 until sides) {
                val angle = Math.toRadians(-90.0 + 360.0 * i / sides)
                val p = Offset(center.x + r * Math.cos(angle).toFloat(), center.y + r * Math.sin(angle).toFloat())
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, color, style = style)
        }
    }
}

/** Distintivo de tipo: forma + nombre del tipo. */
@Composable
fun TypeBadge(type: NodeType, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(12.dp)) {
            drawNodeShape(shapeOf(type), center, size.minDimension / 2.2f, Arcan.Vermilion, filled = false)
        }
        Spacer(Modifier.width(6.dp))
        Text(type.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted)
    }
}

@Composable
fun Pill(text: String, color: Color = Arcan.InkSoft, outline: Color = Arcan.Rule) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.border(1.dp, outline, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
fun ToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Arcan.Paper,
            labelColor = Arcan.Ink,
            selectedContainerColor = Arcan.Ink,
            selectedLabelColor = Arcan.Card
        )
    )
}

/**
 * Filtros comunes: tradición (todas o una) y si se
 * incluyen las asociaciones del catálogo que no citan fuente.
 */
@Composable
fun FilterBar(graph: KnowledgeGraph, filter: GraphFilter, onChange: (GraphFilter) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val current = filter.traditions?.singleOrNull()
    Column {
        ToggleChip("Incluir sin fuente", filter.includeSeed) {
            onChange(filter.copy(includeSeed = !filter.includeSeed))
        }
        TextButton(onClick = { choosing = true }) {
            Text((Traditions.label(current) ?: "Todas las tradiciones") + " ›", color = Arcan.Vermilion)
        }
        if (current != null) Text("También se incluyen los vínculos sin tradición asignada.",
            style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
    }
    if (choosing) TraditionPicker(graph, current, onDismiss = { choosing = false }) {
        onChange(filter.copy(traditions = it?.let { id -> setOf(id) }))
        choosing = false
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TraditionPicker(graph: KnowledgeGraph, current: String?, onDismiss: () -> Unit, select: (String?) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Arcan.Card) {
        Column(Modifier.fillMaxWidth().sheetMaxHeight().verticalScroll(rememberScrollState())
            .padding(24.dp).navigationBarsPadding()) {
            Text("Tradiciones", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleChip("Todas", current == null) { select(null) }
                graph.traditions.forEach { id ->
                    ToggleChip(Traditions.label(id) ?: id, current == id) { select(id) }
                }
            }
        }
    }
}

/**
 * Relaciones de un nodo agrupadas por clase, con el color de su clase en el
 * dibujo. Tocar una fila abre su evidencia; la flecha lleva al otro nodo.
 */
@Composable
fun RelationsList(
    graph: KnowledgeGraph,
    nodeId: String,
    filter: GraphFilter,
    onShowEvidence: (Viewed) -> Unit,
    onOpenNode: (String) -> Unit
) {
    val relations = remember(graph, nodeId, filter) { graph.relationsOf(nodeId, filter) }
    if (relations.isEmpty()) {
        Text(
            if (filter.includeSeed) "No hay relaciones con estos filtros."
            else "No hay relaciones con fuente en esta selección. Prueba con todas las tradiciones o incluye los vínculos sin fuente.",
            style = MaterialTheme.typography.bodyMedium,
            color = Arcan.InkMuted,
            modifier = Modifier.padding(top = 12.dp)
        )
        return
    }
    for ((group, items) in relations.groupBy { it.type.group }.toSortedMap(compareBy { it.ordinal })) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(8.dp).background(groupColor(group), CircleShape))
            Spacer(Modifier.width(8.dp))
            Eyebrow("${group.label} · ${items.size}")
        }
        Spacer(Modifier.height(4.dp))
        for (a in items.sortedWith(compareBy({ it.type.ordinal }, { graph.label(it.other(nodeId)) }))) {
            RelationRow(graph, Viewed(a, nodeId), onShowEvidence, onOpenNode)
        }
    }
}

@Composable
fun RelationRow(
    graph: KnowledgeGraph,
    viewed: Viewed,
    onShowEvidence: (Viewed) -> Unit,
    onOpenNode: (String) -> Unit
) {
    val a = viewed.assertion
    val other = a.other(viewed.readFrom)
    val verb = if (viewed.readFrom == a.from || !a.directed) a.type.forward else a.type.backward
    val verifiable = graph.isVerifiable(a)
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Ver la fuente") { onShowEvidence(viewed) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(verb, style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft)
            Text(graph.label(other), style = MaterialTheme.typography.bodyLarge)
            // El porqué, sin tener que abrir la hoja: una relación sin razón no enseña nada.
            a.note?.let {
                Text(
                    it, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft,
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 2.dp)
                )
            }
            val tradition = Traditions.label(a.tradition)
            Text(
                listOfNotNull(tradition, if (verifiable) "ver la fuente" else "sin fuente").joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (verifiable) Arcan.InkMuted else Arcan.Alert
            )
        }
        Box(
            Modifier.size(48.dp).clickable(role = Role.Button) { onOpenNode(other) }
                .semantics { contentDescription = "Explorar ${graph.label(other)}" },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Arcan.Vermilion)
        }
    }
}

/**
 * Cartas afines: hasta seis, con lo que las une. Es una inferencia de la red y se
 * dice; lo que comparten sí tiene fuente en la lista de relaciones.
 */
@Composable
fun KindredCards(graph: KnowledgeGraph, cardNode: String, filter: GraphFilter, onOpenNode: (String) -> Unit) {
    val kindred = remember(graph, cardNode, filter) { graph.kindred(cardNode, filter) }
    if (kindred.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(20.dp))
        Eyebrow("Cartas afines")
        Text(
            "Afinidades calculadas por ArcanApp. Toca una carta para explorar su red.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
        )
        for (k in kindred) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenNode(k.cardId) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardPlate(k.cardId.substringAfter(':'), width = 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(graph.label(k.cardId), style = MaterialTheme.typography.titleMedium)
                    k.direct.firstOrNull()?.let {
                        Text(graph.sentence(it, cardNode), style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
                    }
                    if (k.shared.isNotEmpty()) {
                        Text(
                            "Comparten: " + k.shared.joinToString(" · ") {
                                val label = graph.label(it)
                                if (graph.degree(it) == 0) "$label (sin fuente)" else label
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Arcan.InkSoft
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Arcan.Vermilion)
            }
        }
    }
}

/** Hoja con la evidencia completa de una afirmación. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvidenceSheet(
    graph: KnowledgeGraph,
    viewed: Viewed,
    onDismiss: () -> Unit,
    onOpenNode: (String) -> Unit
) {
    val a = viewed.assertion
    val uri = LocalUriHandler.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Arcan.Card
    ) {
        Column(
            Modifier.fillMaxWidth().sheetMaxHeight().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding()
        ) {
            Eyebrow("Evidencia de la relación")
            Spacer(Modifier.height(8.dp))
            Text(graph.sentence(a, viewed.readFrom), style = MaterialTheme.typography.titleLarge)
            a.note?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, fontFamily = Cormorant, fontStyle = FontStyle.Italic, color = Arcan.InkSoft)
            }
            Spacer(Modifier.height(16.dp))
            Fact("Tipo", "${a.type.group.label}: ${a.type.forward}")
            Fact("Tradición", Traditions.label(a.tradition) ?: "No depende de una tradición")
            Fact("Origen", "${a.origin.label}. ${a.origin.explain(a.evidence.isNotEmpty())}")
            Fact("Registro", "Versión ${a.version}")
            Spacer(Modifier.height(16.dp))
            Eyebrow("Fuentes")
            Spacer(Modifier.height(8.dp))
            if (a.evidence.isEmpty()) {
                Text(
                    "Asociación editorial del catálogo de ArcanApp sin fuente citada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Arcan.Alert
                )
            }
            for (ev in a.evidence) {
                val work = graph.node(ev.workId)
                val url = work?.url
                Column(
                    Modifier.fillMaxWidth()
                        .then(if (url != null) Modifier.clickable { runCatching { uri.openUri(url) } } else Modifier)
                        .padding(vertical = 8.dp)
                ) {
                    Text(work?.citation ?: work?.label ?: ev.workId, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        ev.locator?.let { "Localizador: $it" } ?: "Sin localizador (página o capítulo no registrados)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Arcan.InkMuted
                    )
                    work?.rights?.let {
                        Text(rightsLabel(it), style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
                    }
                    if (url != null) {
                        Text(
                            url.substringAfter("://").substringBefore("/") + "  ↗",
                            style = MaterialTheme.typography.labelLarge,
                            color = Arcan.Vermilion
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Column {
                for (id in listOf(a.from, a.to).distinct()) {
                    Text(
                        "Abrir ${graph.label(id)} ›",
                        color = Arcan.Vermilion,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clickable(role = Role.Button) { onOpenNode(id) }.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

fun rightsLabel(rights: String): String = when (rights) {
    "dominio_publico" -> "Dominio público"
    "derechos_vigentes" -> "Libro con derechos vigentes: consultar en biblioteca"
    "enciclopedia" -> "Enciclopedia de consulta general"
    "privado" -> "Material privado"
    "imagen" -> "Se ve en la lámina"
    "obra_de_creacion" -> "Obra de creación: consultar la edición citada"
    else -> rights
}

@Composable
private fun Fact(label: String, value: String) {
    Row(Modifier.padding(bottom = 6.dp)) {
        val labelWidth = (92f * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).dp
        Text(label, style = MaterialTheme.typography.labelLarge, color = Arcan.InkMuted, modifier = Modifier.width(labelWidth).padding(end = 8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Nota obligatoria cuando se muestra un grado. */
const val DEGREE_NOTE =
    "El número de relaciones depende de los datos cargados y de los filtros; no mide la importancia de nada."

@Composable
fun SectionBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().background(Arcan.Card, RoundedCornerShape(14.dp)).padding(16.dp)) { content() }
}
