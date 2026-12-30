package com.tarotcultural.ui.egipto

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotcultural.data.taller.PieceImages
import com.tarotcultural.domain.egipto.EgiptoLayer
import com.tarotcultural.domain.egipto.God
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.cabala.ActionLink
import com.tarotcultural.ui.cabala.CardStrip
import com.tarotcultural.ui.cabala.Chapter
import com.tarotcultural.ui.cabala.SectionText
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.Ornament
import com.tarotcultural.ui.theme.TopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Capítulo de Egipto; null mientras carga. */
val LocalEgipto = staticCompositionLocalOf<EgiptoLayer?> { null }

/** Lugar del panteón en la lista: tras la barra y la presentación. */
private const val PANTHEON_ITEM = 2

/**
 * «Egipto y el mazo Thoth»: el panteón que se recorre con el dedo, cómo nació el mito
 * egipcio, y la baraja de Crowley y Harris contada carta por carta.
 */
@Composable
fun EgiptoScreen(
    layer: EgiptoLayer?,
    startGod: String?,
    onOpenCard: (String) -> Unit,
    onExplore: (String) -> Unit,
    onBack: () -> Unit
) {
    val assets = LocalContext.current.assets
    val images = remember { PieceImages(assets) }
    // Se guarda el identificador, no el objeto: sobrevive a girar el teléfono.
    var chosen by rememberSaveable { mutableStateOf(startGod?.substringAfter(':') ?: "isis") }
    var open by remember { mutableStateOf(emptySet<String>()) }
    fun toggle(id: String) { open = if (id in open) open - id else open + id }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(layer != null) {
        if (layer != null && startGod != null) list.scrollToItem(PANTHEON_ITEM)
    }
    fun show(id: String) {
        chosen = id
        scope.launch { list.animateScrollToItem(PANTHEON_ITEM) }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        state = list,
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { TopBar(onBack = onBack, title = "Dioses, láminas y cartas") }
        item {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("Egipto y el mazo Thoth", style = MaterialTheme.typography.displaySmall)
                layer?.intro?.forEach {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                Ornament()
            }
        }
        if (layer == null) return@LazyColumn
        item(key = "panteon") {
            Column {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Eyebrow("El panteón")
                    Text(
                        "Toca un dios para saber quién era y en qué cartas lo han visto.",
                        style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                }
                Pantheon(layer.gods, images, chosen) { chosen = it }
            }
        }
        layer.god(chosen)?.let { god ->
            item(key = "dios") { GodCard(god, images, onOpenCard, onExplore) }
        }
        layer.essays.forEach { e ->
            item(key = e.id) {
                Chapter(e.title, e.sections.joinToString(" · ") { it.title }, e.id in open, { toggle(e.id) }) {
                    e.sections.forEach { SectionText(it, onOpenCard) }
                }
            }
        }
        item(key = "thoth") {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Ornament()
                Eyebrow("Londres, 1938-1943")
                Text("El mazo Thoth", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "La baraja en la que los dioses egipcios dejaron de ser una teoría y pasaron al dibujo.",
                    style = MaterialTheme.typography.bodyLarge, color = Arcan.InkSoft, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )
            }
        }
        layer.thoth.forEach { e ->
            item(key = e.id) {
                Chapter(e.title, e.sections.joinToString(" · ") { it.title }, e.id in open, { toggle(e.id) }) {
                    e.sections.forEach { SectionText(it, onOpenCard) }
                }
            }
        }
        item(key = "cartas") {
            Chapter("Las veintidós cartas, una por una", "Qué pintó Harris y qué dioses nombra Crowley", "cartas" in open, { toggle("cartas") }) {
                TarotCatalog.cards.forEach { card ->
                    val thoth = layer.reading(card.cardId)?.thoth ?: return@forEach
                    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Box(Modifier.clickable(role = Role.Button, onClickLabel = "Abrir la ficha") { onOpenCard(card.cardId) }) {
                            CardPlate(card.cardId, width = 64.dp)
                        }
                        Column(Modifier.weight(1f).padding(start = 16.dp)) {
                            Text(card.canonicalName, style = MaterialTheme.typography.titleLarge)
                            Text("En el mazo Thoth: ${thoth.name}", style = MaterialTheme.typography.bodyMedium, color = Arcan.InkMuted)
                            Text(thoth.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
                            GodChips(layer, thoth.gods, ::show)
                        }
                    }
                }
            }
        }
        item(key = "biblio") {
            Chapter("Para seguir leyendo", "Bibliografía comentada", "biblio" in open, { toggle("biblio") }, Modifier.navigationBarsPadding()) {
                layer.bibliography.forEach { (reference, note) ->
                    Spacer(Modifier.height(12.dp))
                    Text(reference, style = MaterialTheme.typography.bodyLarge)
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun Pantheon(gods: List<God>, images: PieceImages, chosen: String, onPick: (String) -> Unit) {
    val drawn = remember(gods) { gods.filter { it.piece != null } }
    val state = rememberLazyListState(drawn.indexOfFirst { it.id == chosen }.coerceAtLeast(0))
    LaunchedEffect(chosen) {
        val i = drawn.indexOfFirst { it.id == chosen }
        // Entero: uno cortado por el borde también se trae.
        val visible = with(state.layoutInfo) {
            visibleItemsInfo.any { it.key == chosen && it.offset >= 0 && it.offset + it.size <= viewportEndOffset }
        }
        if (i >= 0 && !visible) state.animateScrollToItem(i)
    }
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(drawn, key = { it.id }) { god ->
            val on = god.id == chosen
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier.width(112.dp).selectable(on, role = Role.Tab) { onPick(god.id) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.fillMaxWidth().height(168.dp).clip(shape).background(Arcan.PaperHigh)
                        .then(if (on) Modifier.border(2.5.dp, Arcan.Vermilion, shape) else Modifier)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) { PieceImage(images, god, thumb = true) }
                Text(god.name, style = MaterialTheme.typography.titleMedium, color = if (on) Arcan.Vermilion else Arcan.Ink, modifier = Modifier.padding(top = 6.dp))
                Text(god.role, style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PieceImage(images: PieceImages, god: God, thumb: Boolean) {
    val piece = god.piece ?: return
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(piece) {
        image = withContext(Dispatchers.IO) { (if (thumb) images.thumb(piece) else images.full(piece))?.asImageBitmap() }
    }
    // En la tira, el nombre ya está escrito debajo.
    image?.let { Image(it, if (thumb) null else "Lámina de ${god.name}", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
}

@Composable
private fun GodCard(god: God, images: PieceImages, onOpenCard: (String) -> Unit, onExplore: (String) -> Unit) {
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth()
            .background(Arcan.Card, RoundedCornerShape(12.dp)).padding(18.dp)
    ) {
        if (god.piece != null) {
            Box(
                Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(10.dp)).background(Arcan.Paper).padding(14.dp),
                contentAlignment = Alignment.Center
            ) { PieceImage(images, god, thumb = false) }
            Spacer(Modifier.height(14.dp))
        }
        Eyebrow(god.role)
        Text(god.name, style = MaterialTheme.typography.headlineLarge)
        god.also?.let { Text("También: $it", style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft) }
        Text(god.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
        Text(god.recognizeTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
        Text(god.recognize, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
        if (god.cards.isNotEmpty()) {
            Text("En las cartas del tarot", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
            CardStrip(god.cards, onOpenCard)
        } else {
            Text(
                "Ningún autor consultado le dio una carta.",
                style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = Modifier.padding(top = 14.dp)
            )
        }
        Text(god.source, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted, modifier = Modifier.padding(top = 10.dp))
        ActionLink("Ver sus relaciones en la red ›") { onExplore(god.node) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GodChips(layer: EgiptoLayer, gods: List<String>, onOpen: (String) -> Unit) {
    if (gods.isEmpty()) return
    FlowRow(
        Modifier.padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        gods.mapNotNull(layer::god).forEach { god ->
            val shape = RoundedCornerShape(10.dp)
            Column(
                Modifier.clip(shape).border(1.dp, Arcan.Rule, shape)
                    .clickable(role = Role.Button, onClickLabel = "Ver en el panteón") { onOpen(god.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(god.name, style = MaterialTheme.typography.titleMedium)
                Text(god.role, style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted)
            }
        }
    }
}

/** Capítulo «Egipto y el mazo Thoth» de una ficha. */
@Composable
fun EgiptoContent(layer: EgiptoLayer, cardId: String, onOpenGod: (String?) -> Unit) {
    val reading = layer.reading(cardId) ?: return
    Column(Modifier.padding(bottom = 18.dp)) {
        reading.thoth?.let {
            Text("En el mazo Thoth: ${it.name}", style = MaterialTheme.typography.titleLarge)
            Text(it.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
            Text(
                "Pintada por Frieda Harris para Aleister Crowley. Descripción según The Book of Thoth (1944), parte II.",
                style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted, modifier = Modifier.padding(top = 4.dp)
            )
        }
        reading.voices.forEach {
            Spacer(Modifier.height(18.dp))
            Text(it.title, style = MaterialTheme.typography.titleLarge)
            Text(it.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
            Text(it.source.replaceFirstChar(Char::uppercaseChar), style = MaterialTheme.typography.bodySmall, color = Arcan.InkMuted, modifier = Modifier.padding(top = 2.dp))
        }
        if (reading.gods.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            GodChips(layer, reading.gods) { onOpenGod(it) }
        }
        ActionLink("Egipto, el tarot y el mazo Thoth ›") { onOpenGod(null) }
    }
}
