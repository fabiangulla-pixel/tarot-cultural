package com.tarotcultural.ui.iconography

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarotcultural.data.iconography.IconographyLoader
import com.tarotcultural.domain.iconography.DeckInfo
import com.tarotcultural.domain.iconography.IconographyEntry
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.sheetMaxHeight
import com.tarotcultural.ui.theme.Cormorant
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.reveal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

typealias TimelineItem = Pair<DeckInfo, IconographyEntry>

/**
 * «La carta a través del tiempo»: cómo la dibujó cada mazo histórico, del más
 * antiguo al más reciente. Al tocar una versión se abre su ficha.
 */
@Composable
fun TimelineSection(
    cardName: String,
    items: List<TimelineItem>,
    onOpen: (TimelineItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(modifier) {
        Eyebrow("La carta a través del tiempo")
        Spacer(Modifier.height(4.dp))
        val first = items.first().first
        val last = items.last().first
        Text(
            "$cardName en ${items.size} mazos, de ${first.date} a ${last.date}.",
            style = MaterialTheme.typography.bodyMedium,
            color = Arcan.InkSoft
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(items, key = { _, it -> it.first.id }) { i, item ->
                TimelineCard(item, Modifier.reveal(i, item.first.id + cardName)) { onOpen(item) }
            }
        }
    }
}

@Composable
private fun TimelineCard(item: TimelineItem, modifier: Modifier, onClick: () -> Unit) {
    val (deck, entry) = item
    Column(
        modifier.width(104.dp).clickable(onClick = onClick)
            .semantics { contentDescription = "${deck.name}, ${deck.date}. Ver detalles." },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CardImage(entry, deck, Modifier.width(104.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            deck.date,
            style = MaterialTheme.typography.labelMedium,
            color = Arcan.Vermilion,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            deck.name,
            style = MaterialTheme.typography.labelSmall,
            color = Arcan.InkSoft,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Miniatura de la carta o, si no se puede mostrar, un marco con el motivo. */
@Composable
fun CardImage(entry: IconographyEntry, deck: DeckInfo, modifier: Modifier, cardId: String? = null, cardName: String = "") {
    // Sin imagen por derechos: si el mazo tiene lámina esquemática, va ella.
    val scheme = if (entry.image == null && cardId != null) LocalIconography.current?.scheme(deck.id, cardId) else null
    if (scheme != null && cardId != null) {
        SchematicPlate(cardId, cardName, scheme, modifier)
        return
    }
    val context = LocalContext.current
    var bitmap by remember(entry.image) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(entry.image) {
        val p = entry.image ?: return@LaunchedEffect
        bitmap = loadBitmap(context, p)
    }
    val shape = RoundedCornerShape(6.dp)
    val b = bitmap
    // Con imagen, el marco toma la proporción real de la carta escaneada.
    val ratio = if (b != null) b.width.toFloat() / b.height else 0.58f
    Box(
        modifier.aspectRatio(ratio).clip(shape).border(1.dp, Arcan.Rule, shape)
            .background(Arcan.PaperHigh),
        contentAlignment = Alignment.Center
    ) {
        if (b != null) {
            Image(b, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                if (entry.image == null) "Imagen no incluida" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Arcan.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

internal suspend fun loadBitmap(context: Context, path: String): ImageBitmap? =
    withContext(Dispatchers.IO) { IconographyLoader.image(context, path)?.asImageBitmap() }

/** Ficha de una versión: imagen grande, mazo, fecha, lugar, taller, variante y fuente. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineSheet(
    cardName: String,
    item: TimelineItem,
    onDismiss: () -> Unit,
    cardId: String? = null,
    onOpenLens: (() -> Unit)? = null
) {
    val (deck, entry) = item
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
            Eyebrow("$cardName · ${deck.tradition}")
            Spacer(Modifier.height(6.dp))
            Text(deck.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${deck.place}, ${deck.date}",
                fontFamily = Cormorant,
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.titleMedium,
                color = Arcan.InkSoft
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Top) {
                CardImage(entry, deck, Modifier.width(150.dp), cardId, cardName)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    entry.variant?.let {
                        Text("En este mazo", style = MaterialTheme.typography.labelMedium, color = Arcan.Vermilion)
                        Text(it.replaceFirstChar { c -> c.uppercase() }, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(deck.note, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
                }
            }
            onOpenLens?.let { open ->
                Spacer(Modifier.height(12.dp))
                LensButton(onClick = open)
            }
            Spacer(Modifier.height(16.dp))
            Fact("Taller", deck.maker)
            Fact("Colección", deck.holding)
            Fact("Licencia de la imagen", if (entry.image == null) "No se muestra" else licenseLabel(entry.license))
            entry.sourceUrl?.let { url ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "Ver la fuente ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = Arcan.Vermilion,
                    modifier = Modifier.clickable(role = Role.Button) { runCatching { uri.openUri(url) } }
                        .heightIn(min = 48.dp).padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Las licencias vienen de los catálogos en inglés; la interfaz es en español. */
internal fun licenseLabel(license: String): String = when (license.trim().lowercase()) {
    "public domain" -> "Dominio público"
    else -> license
}
