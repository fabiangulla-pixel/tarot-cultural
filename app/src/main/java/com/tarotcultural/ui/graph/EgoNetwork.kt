package com.tarotcultural.ui.graph

import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarotcultural.domain.graph.Assertion
import com.tarotcultural.domain.graph.GraphFilter
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.graph.NodeType
import com.tarotcultural.domain.graph.RelationGroup
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.SourceSerif
import com.tarotcultural.ui.theme.rememberReducedMotion
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Cuántos vecinos caben en el dibujo sin que los rótulos se pisen en un teléfono de 360 dp. */
const val MAX_DRAWN_NEIGHBORS = 8

/** Color por clase de relación: el mismo en el dibujo, la leyenda y la lista. */
fun groupColor(group: RelationGroup): Color = when (group) {
    RelationGroup.CONCEPTS -> Arcan.OchreDim
    RelationGroup.SYMBOLS -> Arcan.Blue
    RelationGroup.CORRESPONDENCES -> Arcan.Vermilion
    RelationGroup.WORKS -> Arcan.Ink
    RelationGroup.CARDS -> Arcan.InkSoft
    RelationGroup.CULTURE -> Arcan.LensGoldenInk
    RelationGroup.PSYCHOLOGY -> Arcan.LensSourceInk
    RelationGroup.DEITIES -> Arcan.Faience
}

/** Un vecino del dibujo: sus afirmaciones con el centro, ya ordenadas. */
private class Neighbor(val id: String, val links: List<Assertion>, val group: RelationGroup, val documented: Boolean)

/**
 * Vecinos que se dibujan: primero los que tienen fuente y por turnos entre
 * clases (una correspondencia, un símbolo, una carta…), para que ninguna clase
 * llene el dibujo ella sola. Luego se agrupan para que queden juntos en el
 * círculo. La lista de debajo tiene todos.
 */
private fun drawnNeighbors(graph: KnowledgeGraph, nodeId: String, relations: List<Assertion>): List<Neighbor> =
    relations.groupBy { it.other(nodeId) }
        .map { (id, links) ->
            Neighbor(id, links, links.minOf { it.type.group.ordinal }.let { RelationGroup.entries[it] }, links.any { graph.isVerifiable(it) })
        }
        .groupBy { it.documented to it.group }
        .flatMap { (_, list) -> list.sortedBy { graph.label(it.id) }.withIndex() }
        .sortedWith(compareBy({ !it.value.documented }, { it.index }, { it.value.group.ordinal }))
        .map { it.value }

/**
 * Red inmediata de un nodo con su leyenda y, al tocar un vecino, la frase que
 * los une con acceso a la fuente. Es un resumen visual: la lista de relaciones
 * dice lo mismo, completo y accesible.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NetworkPanel(
    graph: KnowledgeGraph,
    nodeId: String,
    filter: GraphFilter,
    onShowEvidence: (Viewed) -> Unit,
    onOpenNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val relations = remember(graph, nodeId, filter) { graph.relationsOf(nodeId, filter) }
    val all = remember(relations) { drawnNeighbors(graph, nodeId, relations) }
    var page by rememberSaveable(nodeId, filter) { mutableIntStateOf(0) }
    val neighbors = all.drop(page * MAX_DRAWN_NEIGHBORS).take(MAX_DRAWN_NEIGHBORS)
    var selected by rememberSaveable(nodeId, filter, page) { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxWidth()) {
        if (neighbors.isEmpty()) return@Column
        if (all.size > MAX_DRAWN_NEIGHBORS) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = page > 0, onClick = { page-- }) { Text("Atrás") }
                Text("${page * MAX_DRAWN_NEIGHBORS + 1}–${page * MAX_DRAWN_NEIGHBORS + neighbors.size} de ${all.size}",
                    style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = (page + 1) * MAX_DRAWN_NEIGHBORS < all.size, onClick = { page++ }) { Text("Más") }
            }
        }
        val select: (String) -> Unit = { id -> selected = if (selected == id) null else id }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 300.dp || LocalDensity.current.fontScale > 1.2f) {
                Column {
                    neighbors.forEach { neighbor ->
                        TextButton(onClick = { select(neighbor.id) }) {
                            Text(graph.label(neighbor.id), color = groupColor(neighbor.group),
                                style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            } else {
                EgoNetwork(graph, nodeId, filter, neighbors, selected, select)
            }
        }

        val pick = neighbors.firstOrNull { it.id == selected }
        AnimatedVisibility(pick != null, enter = ArcanMotion.expand, exit = ArcanMotion.collapse) {
            val n = pick ?: return@AnimatedVisibility
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp)
                    .background(Arcan.Card, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                for (a in n.links) {
                    Text(graph.sentence(a, nodeId), style = MaterialTheme.typography.bodyMedium)
                    a.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft) }
                    Text(
                        if (graph.isVerifiable(a)) "Ver la fuente ›" else "Sin fuente: asociación del catálogo ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (graph.isVerifiable(a)) Arcan.Vermilion else Arcan.Alert,
                        modifier = Modifier.clickable(role = Role.Button) { onShowEvidence(Viewed(a, nodeId)) }
                            .heightIn(min = 40.dp).padding(vertical = 10.dp)
                    )
                }
                Text(
                    "Explorar ${graph.label(n.id)} ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Vermilion,
                    modifier = Modifier.clickable(role = Role.Button) { onOpenNode(n.id) }
                        .heightIn(min = 40.dp).padding(vertical = 10.dp)
                )
            }
        }

        val groups = neighbors.map { it.group }.distinct()
        val dashed = neighbors.any { !it.documented }
        // Una sola clase y sin trazos discontinuos: la leyenda repetiría el título de la lista.
        if (groups.size > 1 || dashed) FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (g in groups) LegendDot(groupColor(g), g.label)
            if (dashed) LegendDash()
        }
        Text(
            "Toca un nombre para conocer la relación.",
            style = MaterialTheme.typography.bodySmall,
            color = Arcan.InkMuted,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft)
    }
}

@Composable
private fun LegendDash() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(18.dp).height(9.dp)) {
            drawLine(
                Arcan.InkMuted, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
                strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
            )
        }
        Spacer(Modifier.width(6.dp))
        Text("sin fuente", style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft)
    }
}

@Composable
private fun EgoNetwork(
    graph: KnowledgeGraph,
    nodeId: String,
    filter: GraphFilter,
    neighbors: List<Neighbor>,
    selected: String?,
    onSelect: (String) -> Unit
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = Arcan.Ink, fontSize = 12.sp, lineHeight = 15.sp, fontFamily = SourceSerif, textAlign = TextAlign.Center)
    val centerStyle = TextStyle(
        color = Arcan.Card, fontSize = 16.sp, lineHeight = 18.sp, fontFamily = Cormorant,
        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
    )
    val reduced = rememberReducedMotion()
    val grow = remember(nodeId, filter) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(nodeId, filter) { if (!reduced) grow.animateTo(1f, ArcanMotion.enter(520)) }
    val summary = "Red de ${graph.label(nodeId)}: " + neighbors.joinToString(", ") { graph.label(it.id) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        // Con letra grande los rótulos ocupan más: el dibujo crece con ellos.
        val fs = density.fontScale.coerceIn(1f, 1.5f)
        val heightDp = (fs * when (neighbors.size) { 1, 2 -> 190f; 3, 4 -> 290f; else -> 340f }).dp
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { heightDp.toPx() }
        // Elipse: aprovecha el alto del teléfono y deja sitio a los rótulos de los lados.
        val positions = remember(neighbors, w, h, fs) {
            val rx = w / 2 - with(density) { (52f * fs).dp.toPx() }
            val ry = h / 2 - with(density) { (50f * fs).dp.toPx() }
            neighbors.mapIndexed { i, n ->
                // Con dos vecinos, a los lados: arriba y abajo dejarían el dibujo vacío.
                val start = if (neighbors.size == 2) Math.PI else -Math.PI / 2
                val angle = start + 2 * Math.PI * i / neighbors.size
                n.id to Offset(w / 2 + rx * cos(angle).toFloat(), h / 2 + ry * sin(angle).toFloat())
            }
        }
        Canvas(
            Modifier.fillMaxWidth().height(heightDp)
                .semantics {
                    contentDescription = summary
                    customActions = neighbors.map { neighbor ->
                        CustomAccessibilityAction("Ver ${graph.label(neighbor.id)}") {
                            onSelect(neighbor.id)
                            true
                        }
                    }
                }
                .pointerInput(positions) {
                    detectTapGestures { tap ->
                        positions.minByOrNull { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) }
                            ?.takeIf { (_, p) -> hypot(p.x - tap.x, p.y - tap.y) < 40.dp.toPx() }
                            ?.let { onSelect(it.first) }
                    }
                }
        ) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = 10.dp.toPx()
            val t = grow.value
            val at = positions.associate { (id, p) -> id to Offset(c.x + (p.x - c.x) * t, c.y + (p.y - c.y) * t) }

            // 1. Aristas, debajo de todo.
            for (n in neighbors) {
                val p = at.getValue(n.id)
                val focus = selected == null || selected == n.id
                val color = groupColor(n.group).copy(alpha = if (focus) (if (selected == n.id) 1f else 0.55f) else 0.15f)
                drawLine(
                    color, c, p,
                    strokeWidth = (if (selected == n.id) 2.5.dp else 1.5.dp).toPx(),
                    pathEffect = if (n.documented) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }
            // 2. Nodos rellenos de papel: las aristas acaban en su borde.
            for (n in neighbors) {
                val p = at.getValue(n.id)
                val shape = shapeOf(NodeType.ofNode(n.id) ?: NodeType.CONCEPT)
                val dim = selected != null && selected != n.id
                val color = groupColor(n.group).copy(alpha = if (dim) 0.35f else 1f)
                val rr = if (selected == n.id) r * 1.25f else r
                drawNodeShape(shape, p, rr, Arcan.Paper, filled = true)
                drawNodeShape(shape, p, rr, color, filled = selected == n.id)
            }
            // 3. Rótulos de hasta dos líneas sobre papel, hacia fuera del centro.
            if (t > 0.6f) {
                val labelWidth = minOf((112f * fs).dp.toPx(), size.width * 0.34f).toInt()
                val pad = 3.dp.toPx()
                for (n in neighbors) {
                    val p = at.getValue(n.id)
                    val dim = selected != null && selected != n.id
                    val layout = measurer.measure(
                        graph.label(n.id),
                        labelStyle.copy(color = if (dim) Arcan.InkMuted else Arcan.Ink),
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        constraints = Constraints(maxWidth = labelWidth)
                    )
                    val lw = layout.size.width.toFloat()
                    val lh = layout.size.height.toFloat()
                    val above = p.y < c.y - r
                    val x = (p.x - lw / 2).coerceIn(pad, size.width - lw - pad)
                    val y = if (above) p.y - r - 6.dp.toPx() - lh else p.y + r + 6.dp.toPx()
                    drawRoundRect(
                        Arcan.Paper.copy(alpha = 0.92f), Offset(x - pad, y - pad / 2), Size(lw + 2 * pad, lh + pad),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawText(layout, topLeft = Offset(x, y), alpha = (t - 0.6f) / 0.4f)
                }
            }
            // 4. El centro: una píldora con el nombre entero, encima de las aristas.
            val centerLayout = measurer.measure(
                graph.label(nodeId), centerStyle, overflow = TextOverflow.Ellipsis, maxLines = 2,
                constraints = Constraints(maxWidth = (size.width * 0.42f).toInt())
            )
            val padX = 14.dp.toPx()
            val padY = 8.dp.toPx()
            val pw = centerLayout.size.width + 2 * padX
            val ph = centerLayout.size.height + 2 * padY
            val topLeft = Offset(c.x - pw / 2, c.y - ph / 2)
            drawRoundRect(Arcan.Ink, topLeft, Size(pw, ph), cornerRadius = CornerRadius(ph / 2))
            drawRoundRect(Arcan.Paper, topLeft, Size(pw, ph), cornerRadius = CornerRadius(ph / 2), style = Stroke(2.dp.toPx()))
            drawText(centerLayout, topLeft = Offset(c.x - centerLayout.size.width / 2, c.y - centerLayout.size.height / 2))
        }
    }
}
