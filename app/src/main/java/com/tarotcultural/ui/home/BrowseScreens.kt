package com.tarotcultural.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.iconography.DeckInfo
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.iconography.CardImage
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.iconography.LocalIconography
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.TopBar

private val catalogOrder: List<String> = TarotCatalog.cards.map { it.cardId }

/** Las 78 cartas en cuadrícula: mayores y un grupo por palo, cada una con su estampa. */
@Composable
fun AllCardsScreen(onOpenCard: (String) -> Unit, onBack: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = scaledCell(78f)),
        modifier = Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TopBar(onBack = onBack, title = "Gabinete")
                Text("Las 78 cartas", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
        TarotCatalog.groups.forEach { (group, cards) ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Eyebrow(group, modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp))
            }
            items(cards, key = { it.cardId }) { card ->
                Column(
                    Modifier.padding(6.dp).clickable(role = Role.Button) { onOpenCard(card.cardId) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CardPlate(card.cardId, width = 70.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        card.canonicalName,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Los mazos de la línea de tiempo, del más antiguo al más reciente. */
@Composable
fun DecksScreen(onOpenDeck: (String) -> Unit, onBack: () -> Unit) {
    val iconography = LocalIconography.current
    val decks = iconography?.decksByDate.orEmpty()
    LazyColumn(
        Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Column {
                TopBar(onBack = onBack, title = "Línea de tiempo")
                Text("Los mazos", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 24.dp))
                Text(
                    "La historia del tarot en ${decks.size} mazos, de las cortes del Renacimiento al ocultismo del siglo XX.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Arcan.InkSoft,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
        }
        items(decks, key = { it.id }) { deck -> DeckRow(deck, iconography) { onOpenDeck(deck.id) } }
    }
}

@Composable
private fun DeckRow(deck: DeckInfo, iconography: Iconography?, onClick: () -> Unit) {
    // Muestra: el Loco o, si el mazo no lo tiene, su primera carta.
    val sample = iconography?.deckCards(deck.id, catalogOrder)?.let { cards ->
        cards.firstOrNull { it.first == "the_fool" && it.second.image != null } ?: cards.firstOrNull { it.second.image != null } ?: cards.firstOrNull()
    }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sample != null) {
            CardImage(sample.second, deck, Modifier.width(58.dp), cardId = sample.first, cardName = TarotCatalog.byId(sample.first)?.canonicalName.orEmpty())
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(deck.date.uppercase(), style = MaterialTheme.typography.labelSmall, color = Arcan.Vermilion)
            Text(deck.name, style = MaterialTheme.typography.titleLarge)
            Text("${deck.place} · ${deck.tradition}", style = MaterialTheme.typography.bodySmall, color = Arcan.InkSoft)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = Arcan.Vermilion, modifier = Modifier.padding(start = 12.dp))
    }
}

/** Un mazo: su ficha y todas las cartas que se conservan de él. */
@Composable
fun DeckScreen(deckId: String, onOpenCard: (String) -> Unit, onBack: () -> Unit) {
    val iconography = LocalIconography.current
    val deck = iconography?.decks?.get(deckId)
    val cards = iconography?.deckCards(deckId, catalogOrder).orEmpty()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = scaledCell(96f, max = 104f)),
        modifier = Modifier.fillMaxSize().background(Arcan.Paper).statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TopBar(onBack = onBack, title = "Los mazos")
                if (deck != null) {
                    Column(Modifier.padding(horizontal = 8.dp)) {
                        Text(deck.date.uppercase(), style = MaterialTheme.typography.labelMedium, color = Arcan.Vermilion)
                        Text(deck.name, style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(8.dp))
                        Fact("Lugar", deck.place)
                        Fact("Taller", deck.maker)
                        Fact("Tradición", deck.tradition)
                        Fact("Colección", deck.holding)
                        Spacer(Modifier.height(8.dp))
                        Text(deck.note, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        Eyebrow("${cards.size} cartas", modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                    }
                }
            }
        }
        items(cards, key = { it.first }) { (cardId, entry) ->
            val name = TarotCatalog.byId(cardId)?.canonicalName.orEmpty()
            Column(
                Modifier.padding(6.dp).clickable(role = Role.Button) { onOpenCard(cardId) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (deck != null) CardImage(entry, deck, Modifier.fillMaxWidth(), cardId = cardId, cardName = name)
                Spacer(Modifier.height(4.dp))
                Text(name, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                entry.variant?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Arcan.InkMuted, modifier = Modifier.width(scaledCell(96f)).padding(top = 3.dp, end = 8.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Arcan.Ink)
    }
}

/**
 * Ancho mínimo de una celda de la cuadrícula, que crece con la letra del
 * sistema: con letra grande caben menos columnas y los nombres no se cortan.
 */
@Composable
private fun scaledCell(base: Float, max: Float = Float.MAX_VALUE) =
    (base * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).coerceAtMost(max).dp
