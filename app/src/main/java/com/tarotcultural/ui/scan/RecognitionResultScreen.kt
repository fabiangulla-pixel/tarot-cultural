package com.tarotcultural.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.domain.model.MajorArcanaCard
import com.tarotcultural.domain.model.RecognitionSource
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.ui.ReadingViewModel
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.CardEmblem
import com.tarotcultural.ui.iconography.CardPlate
import com.tarotcultural.ui.theme.reveal
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.TopBar

/** Qué hará el selector al elegir: corregir una carta concreta o añadir otra. */
private sealed interface PickerMode {
    data class Correct(val index: Int) : PickerMode
    data object Add : PickerMode
}

/**
 * Resultados del reconocimiento: cartas detectadas con confianza, corrección
 * manual (cambiar, quitar, añadir) y confirmación hacia ficha o narrativa.
 */
@Composable
fun RecognitionResultScreen(
    viewModel: ReadingViewModel,
    onConfirmSingle: (String) -> Unit,
    onConfirmMultiple: () -> Unit,
    onBack: () -> Unit
) {
    val state = viewModel.recognition.collectAsStateWithLifecycle()
    val cards = (state.value as? ReadingViewModel.RecognitionState.Done)?.cards.orEmpty()
    val uniqueCount = cards.distinctBy { it.cardId }.size
    var noKnowledge by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf<PickerMode?>(null) }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(onBack = onBack, title = "Volver a escanear")

        Column(modifier = Modifier.padding(horizontal = 24.dp).padding(top = 8.dp)) {
            Eyebrow("Cartas reconocidas")
            Spacer(Modifier.height(6.dp))
            Text(
                when (cards.size) {
                    0 -> "Ninguna carta"
                    1 -> "Una carta"
                    else -> "${cards.size} cartas"
                },
                style = MaterialTheme.typography.headlineLarge
            )
            if (cards.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "No se reconoció ninguna carta. Añádela a mano o vuelve a " +
                        "intentarlo con buena luz y la carta dentro del marco.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Arcan.InkSoft
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(cards, key = { i, c -> "$i:${c.cardId}" }) { index, card ->
                RecognizedRow(
                    modifier = Modifier.reveal(index, card.cardId).animateItem(),
                    cardId = card.cardId,
                    name = card.name,
                    confidence = card.confidence,
                    needsReview = card.needsManualReview,
                    source = card.source,
                    alternatives = card.alternatives,
                    onEdit = { picker = PickerMode.Correct(index) },
                    onPickAlternative = { id ->
                        TarotCatalog.byId(id)?.let { viewModel.correctCard(index, id, it.canonicalName) }
                    }
                )
            }
            item {
                OutlinedButton(
                    onClick = { picker = PickerMode.Add },
                    border = BorderStroke(1.dp, Arcan.Rule),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(52.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Arcan.Vermilion)
                    Spacer(Modifier.width(8.dp))
                    Text("Añadir una carta", color = Arcan.Ink)
                }
            }
        }

        if (uniqueCount < cards.size) {
            Text(
                "Hay cartas repetidas. La lectura usa cada carta una vez.",
                style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )
        }
        if (noKnowledge) {
            Text(
                "Todavía no hay ficha para esta carta.",
                color = Arcan.Alert,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )
        }

        Button(
            enabled = cards.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(24.dp).height(54.dp),
            onClick = {
                viewModel.buildReading { count ->
                    when {
                        count == 0 -> noKnowledge = true
                        count == 1 -> onConfirmSingle(cards.first().cardId)
                        else -> onConfirmMultiple()
                    }
                }
            }
        ) {
            Text(
                if (uniqueCount >= 2) "Leer la narrativa" else "Ver la ficha",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    picker?.let { mode ->
        CardPickerSheet(
            title = if (mode is PickerMode.Correct) "¿Qué carta es?" else "Añadir una carta",
            onDismiss = { picker = null },
            onPick = { arcana ->
                when (mode) {
                    is PickerMode.Correct ->
                        viewModel.correctCard(mode.index, arcana.cardId, arcana.canonicalName)
                    PickerMode.Add -> viewModel.addCard(arcana.cardId, arcana.canonicalName)
                }
                picker = null
            },
            onRemove = (mode as? PickerMode.Correct)?.let { m ->
                { viewModel.removeCard(m.index); picker = null }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecognizedRow(
    cardId: String,
    name: String,
    confidence: Float,
    needsReview: Boolean,
    source: RecognitionSource,
    alternatives: List<String>,
    onEdit: () -> Unit,
    onPickAlternative: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp)
            .background(Arcan.Card, shape)
            .border(1.dp, if (needsReview) Arcan.Alert.copy(alpha = 0.5f) else Arcan.Rule, shape)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardPlate(cardId, width = 46.dp)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    TarotCatalog.subtitle(cardId).orEmpty().uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Arcan.InkMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        source == RecognitionSource.MANUAL -> sourceLabel(source)
                        needsReview -> sourceLabel(source) + " · revisar"
                        source == RecognitionSource.IMAGE -> "Propuesta por imagen · ${(confidence * 100).toInt()}\u00A0% de puntuación"
                        else -> sourceLabel(source)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (needsReview) Arcan.Alert else Arcan.InkSoft
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Corregir $name", tint = Arcan.Vermilion)
            }
        }
        // Las otras hipótesis del modelo: corregir de un toque sin abrir las 78.
        val options = alternatives.mapNotNull { id -> TarotCatalog.byId(id)?.let { id to it.canonicalName } }
        if (options.isNotEmpty()) {
            // Salta de línea en vez de deslizarse: las alternativas se ven enteras.
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "¿O es…?",
                    style = MaterialTheme.typography.labelMedium,
                    color = Arcan.InkMuted,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                for ((id, label) in options) {
                    AssistChip(onClick = { onPickAlternative(id) }, label = { Text(label) })
                }
            }
        }
    }
}

private fun sourceLabel(source: RecognitionSource): String = when (source) {
    RecognitionSource.LABEL -> "Leída en el rótulo"
    RecognitionSource.IMAGE -> "Reconocida por la imagen"
    RecognitionSource.LABEL_AND_IMAGE -> "Rótulo e imagen coinciden"
    RecognitionSource.MANUAL -> "Elegida a mano"
}

/**
 * Selector de las 78 cartas: pestañas por grupo (mayores y los cuatro palos)
 * y una cuadrícula de emblemas. Una lista de 78 sería inmanejable en un teléfono.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardPickerSheet(
    title: String,
    onDismiss: () -> Unit,
    onPick: (MajorArcanaCard) -> Unit,
    onRemove: (() -> Unit)?,
    excludedId: String? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var groupIndex by remember { mutableIntStateOf(0) }
    val groups = TarotCatalog.groups

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Arcan.Card,
        contentColor = Arcan.Ink
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (onRemove != null) {
                TextButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = Arcan.Alert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quitar", color = Arcan.Alert)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            groups.forEachIndexed { i, (name, _) ->
                FilterChip(
                    selected = i == groupIndex,
                    onClick = { groupIndex = i },
                    label = { Text(name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Arcan.Vermilion,
                        selectedLabelColor = Arcan.Paper,
                        labelColor = Arcan.Ink
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = i == groupIndex,
                        borderColor = Arcan.Rule
                    )
                )
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 84.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(groups[groupIndex].second.filterNot { it.cardId == excludedId }, key = { it.cardId }) { arcana ->
                Column(
                    modifier = Modifier.clickable { onPick(arcana) }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CardEmblem(arcana.cardId, width = 52.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        arcana.canonicalName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Arcan.Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
