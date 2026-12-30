package com.tarotcultural.ui.taller

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.graph.KnowledgeGraph
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.taller.CardDesign
import com.tarotcultural.domain.taller.CardFrame
import com.tarotcultural.domain.taller.Piece
import com.tarotcultural.domain.taller.PieceKind
import com.tarotcultural.ui.cabala.CardStrip
import com.tarotcultural.ui.graph.ToggleChip
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.TopBar
import com.tarotcultural.ui.theme.rememberReducedMotion
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val CARD_RATIO = CardFrame.WIDTH / CardFrame.HEIGHT

/** «Crea tu propia carta»: la galería de cartas propias y el taller donde se componen. */
@Composable
fun TallerScreen(
    viewModel: TallerViewModel,
    state: TallerState,
    graph: KnowledgeGraph?,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    val painter = state.painter
    if (painter == null || state.catalog == null) {
        Column(Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding()) { TopBar(onBack, "Taller") }
        return
    }
    if (state.design == null) {
        Gallery(state, painter, viewModel, onBack)
    } else {
        // Sin cartas guardadas no hay galería a la que volver: se sale directamente.
        val leave = {
            val straightOut = state.saved.isEmpty() && state.design.isBlank
            viewModel.close()
            if (straightOut) onBack()
        }
        BackHandler(onBack = leave)
        Editor(state, state.design, painter, viewModel, graph, onOpenCard, leave)
    }
}

@Composable
private fun Gallery(state: TallerState, painter: CardPainter, vm: TallerViewModel, onBack: () -> Unit) {
    var toDelete by remember { mutableStateOf<CardDesign?>(null) }
    Column(Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding()) {
        TopBar(onBack, "Taller")
        LazyVerticalGrid(
            GridCells.Adaptive(140.dp),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("Crea tu propia carta", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Tus cartas se guardan en el teléfono.",
                        style = MaterialTheme.typography.bodyLarge, color = Arcan.InkSoft
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Nueva carta", style = MaterialTheme.typography.titleMedium, color = Arcan.Card,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(Arcan.Ink)
                            .clickable(role = Role.Button, onClick = vm::newDesign).padding(horizontal = 24.dp, vertical = 14.dp)
                    )
                }
            }
            items(state.saved, key = { it.id }) { design ->
                val name = design.title.ifBlank { "Sin nombre" }
                Column {
                    CardCanvas(
                        design, painter,
                        Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp))
                            .clickable(onClickLabel = "Abrir", role = Role.Button) { vm.open(design) }
                            .semantics { contentDescription = name }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { toDelete = design }) {
                            Icon(Icons.Outlined.DeleteOutline, "Borrar $name", tint = Arcan.InkSoft)
                        }
                    }
                }
            }
        }
    }
    toDelete?.let { design ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = Arcan.Card,
            title = { Text("¿Borrar esta carta?") },
            text = { Text("${design.title.ifBlank { "La carta sin nombre" }} se borrará del teléfono. No se puede recuperar.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(design); toDelete = null }) { Text("Borrar", color = Arcan.Alert) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Conservar", color = Arcan.Ink) } }
        )
    }
}

private enum class Panel(val label: String) { PIECES("Piezas"), LABEL("Rótulo"), CAPTION("Cartela") }

@Composable
private fun Editor(
    state: TallerState,
    design: CardDesign,
    painter: CardPainter,
    vm: TallerViewModel,
    graph: KnowledgeGraph?,
    onOpenCard: (String) -> Unit,
    onBack: () -> Unit
) {
    var panel by rememberSaveable { mutableStateOf(Panel.PIECES) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog = state.catalog ?: return

    Column(Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TopBar(onBack, "Taller") }
            Tool(Icons.AutoMirrored.Outlined.Undo, "Deshacer", state.canUndo, vm::undo)
            Tool(Icons.Outlined.AutoFixHigh, "Ordenar la carta", design.pieces.any { it.placedByHand }, vm::tidy)
            Tool(Icons.Outlined.Share, "Compartir la carta", design.pieces.isNotEmpty()) {
                scope.launch {
                    val uri = vm.exportImage(context) ?: return@launch
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, "Hecha en ArcanApp con piezas del tarot de Jean Dodal (Lyon, 1701-1715).")
                        clipData = android.content.ClipData.newRawUri(null, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Compartir la carta"))
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            EditableCard(state, design, painter, vm)
        }
        val selected = state.selected?.let { design.pieces.getOrNull(it) }
        SelectionBar(selected?.let { catalog[it.pieceId]?.name }, design, state, vm)
        state.message?.let {
            Text(
                it, style = MaterialTheme.typography.bodyMedium, color = Arcan.Alert,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
            LaunchedEffect(it) { kotlinx.coroutines.delay(4000); vm.messageShown() }
        }
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Panel.entries.forEach { p -> ToggleChip(p.label, panel == p) { panel = p } }
        }
        when (panel) {
            Panel.PIECES -> PieceTray(catalog.pieces, painter, vm::add)
            Panel.LABEL -> LabelPanel(design, vm)
            Panel.CAPTION -> CaptionPanel(design, state, vm, graph, onOpenCard)
        }
    }
}

@Composable
private fun EditableCard(state: TallerState, design: CardDesign, painter: CardPainter, vm: TallerViewModel) {
    val reduced = rememberReducedMotion()
    val grow = remember { Animatable(1f) }
    LaunchedEffect(state.added) {
        if (state.added == 0 || reduced) return@LaunchedEffect
        grow.snapTo(0.6f)
        grow.animateTo(1f, ArcanMotion.enter(420))
    }
    val current by rememberUpdatedState(design)
    val selected by rememberUpdatedState(state.selected)
    val catalog = state.catalog
    val description = "Tu carta: " + design.pieces.mapNotNull { catalog?.get(it.pieceId)?.name }
        .ifEmpty { listOf("en blanco") }.joinToString(", ")
    Box(contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.aspectRatio(CARD_RATIO).shadow(6.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp))
                .semantics { contentDescription = description }
                .pointerInput(painter) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val hit = painter.hit(current, down.position.x / size.width, down.position.y / size.height)
                        // Si el dedo no cae en ninguna pieza, mueve la que ya estaba elegida.
                        if (hit != null) vm.select(hit)
                        var travelled = 0f
                        var moving = false
                        do {
                            val event = awaitPointerEvent()
                            val pan = event.calculatePan()
                            val zoom = event.calculateZoom()
                            val turn = event.calculateRotation()
                            travelled += pan.getDistance() + abs(zoom - 1f) * size.width + abs(turn) * 4f
                            if (!moving && travelled > viewConfiguration.touchSlop && (hit != null || selected != null)) {
                                moving = true
                                vm.beginGesture()
                            }
                            if (moving) {
                                vm.transform(pan.x / size.width, pan.y / size.height, zoom, turn)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (!moving && hit == null) vm.select(null)
                    }
                }
        ) {
            val growing = grow.value
            drawIntoCanvas { c ->
                painter.draw(c.nativeCanvas, size.width, design) { if (it == state.selected) growing else 1f }
            }
            val corners = state.selected?.let { design.pieces.getOrNull(it) }?.let(painter::corners) ?: return@Canvas
            val pts = List(4) { Offset(corners[it * 2] * size.width, corners[it * 2 + 1] * size.height) }
            for (i in 0..3) {
                drawLine(Color.White, pts[i], pts[(i + 1) % 4], 3.dp.toPx())
                drawLine(
                    Arcan.Vermilion, pts[i], pts[(i + 1) % 4], 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                )
            }
        }
        if (design.pieces.isEmpty()) {
            Text(
                "Elige una pieza\ny empieza tu carta", style = MaterialTheme.typography.headlineSmall,
                color = Arcan.InkMuted, textAlign = TextAlign.Center
            )
        }
    }
}

/** Qué pieza está elegida y qué se puede hacer con ella; todo gesto tiene aquí su botón. */
@Composable
private fun SelectionBar(name: String?, design: CardDesign, state: TallerState, vm: TallerViewModel) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(
            name ?: if (design.pieces.isEmpty()) "Cada pieza que sumes busca su sitio sola." else "Toca una pieza de la carta para moverla.",
            style = MaterialTheme.typography.bodyMedium, color = if (name == null) Arcan.InkMuted else Arcan.Ink
        )
        val on = name != null
        val i = state.selected ?: 0
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.SpaceBetween) {
            Tool(Icons.Outlined.Remove, "Reducir", on) { vm.nudge(zoom = 0.88f) }
            Tool(Icons.Outlined.Add, "Agrandar", on) { vm.nudge(zoom = 1.14f) }
            Tool(Icons.AutoMirrored.Outlined.RotateRight, "Girar", on) { vm.nudge(turn = 15f) }
            Tool(Icons.Outlined.Flip, "Reflejar como en un espejo", on, vm::flip)
            Tool(Icons.Outlined.FlipToBack, "Pasar atrás", on && i > 0) { vm.shift(up = false) }
            Tool(Icons.Outlined.FlipToFront, "Traer adelante", on && i < design.pieces.lastIndex) { vm.shift(up = true) }
            Tool(Icons.Outlined.DeleteOutline, "Quitar", on, vm::remove)
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, label, tint = if (enabled) Arcan.Ink else Arcan.RuleStrong)
    }
}

@Composable
private fun PieceTray(pieces: List<Piece>, painter: CardPainter, onAdd: (String) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(PieceKind.SKY) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            PieceKind.entries.forEach { k ->
                Text(
                    k.label, style = MaterialTheme.typography.titleMedium,
                    color = if (k == kind) Arcan.Vermilion else Arcan.InkSoft,
                    modifier = Modifier.clickable(role = Role.Tab) { kind = k }.padding(vertical = 10.dp)
                )
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            pieces.filter { it.kind == kind }.forEach { piece ->
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier.size(84.dp).clip(shape).background(Arcan.Card).border(1.dp, Arcan.Rule, shape)
                        .clickable(role = Role.Button, onClickLabel = "Sumar a la carta") { onAdd(piece.id) }
                        .semantics { contentDescription = piece.name }.padding(7.dp)
                ) { PieceThumb(piece, painter) }
            }
        }
    }
}

@Composable
private fun PieceThumb(piece: Piece, painter: CardPainter) {
    Canvas(Modifier.fillMaxSize()) {
        drawIntoCanvas { painter.drawPiece(it.nativeCanvas, piece.id, size.width, size.height) }
    }
}

@Composable
private fun LabelPanel(design: CardDesign, vm: TallerViewModel) {
    // El texto vive aquí mientras se escribe: así el cursor no salta.
    var title by remember(design.id) { mutableStateOf(design.title) }
    var number by remember(design.id) { mutableStateOf(design.number?.toString().orEmpty()) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            number, { number = it.filter(Char::isDigit).take(2); vm.setNumber(number) },
            label = { Text("N.º") }, singleLine = true, modifier = Modifier.width(88.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            title, { title = it.take(TallerViewModel.MAX_TITLE); vm.setTitle(title) },
            label = { Text("Nombre de la carta") }, singleLine = true, modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )
    }
}

/** Como la cartela de un museo: de dónde sale cada pieza y qué cartas comparten sus motivos. */
@Composable
private fun CaptionPanel(design: CardDesign, state: TallerState, vm: TallerViewModel, graph: KnowledgeGraph?, onOpenCard: (String) -> Unit) {
    val catalog = state.catalog ?: return
    val pieces = design.pieces.mapNotNull { catalog[it.pieceId] }.distinct()
    Column(Modifier.fillMaxWidth().height(230.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp)) {
        if (pieces.isEmpty()) {
            Text("Cuando sumes piezas, aquí verás de qué carta sale cada una y con cuáles comparte símbolos.", style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Eyebrow("De dónde sale cada pieza")
        pieces.forEach { p ->
            Text(
                "${p.name}, de «${TarotCatalog.byId(p.cardId)?.canonicalName}» ›", style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenCard(p.cardId) }.padding(vertical = 6.dp)
            )
        }
        Text(catalog.source, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted, modifier = Modifier.padding(top = 4.dp))
        if (graph != null) {
            vm.motifs(design).forEach { (motif, _) ->
                val cards = graph.relationsOf(motif).map { it.other(motif) }
                    .filter { it.startsWith("card:") }.map { it.removePrefix("card:") }.distinct()
                if (cards.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text(graph.label(motif), style = MaterialTheme.typography.titleLarge)
                    Text(
                        "En el mazo de Waite y Smith aparece en estas cartas:",
                        style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft
                    )
                    CardStrip(cards, onOpenCard)
                }
            }
        }
    }
}

@Composable
private fun CardCanvas(design: CardDesign, painter: CardPainter, modifier: Modifier) {
    Canvas(modifier.aspectRatio(CARD_RATIO)) {
        drawIntoCanvas { painter.draw(it.nativeCanvas, size.width, design) }
    }
}
