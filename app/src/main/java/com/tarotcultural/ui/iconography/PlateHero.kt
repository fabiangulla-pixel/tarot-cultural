package com.tarotcultural.ui.iconography

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.store.TimelineSample
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.rememberReducedMotion

/**
 * Cabecera de la ficha en el gabinete de estampas: la carta real en grande, su
 * cartela de museo y «El paso de los siglos», una regla con un punto por mazo.
 * Al tocar un punto, o al deslizar la imagen, la misma carta cambia de época.
 */
@Composable
fun PlateHero(
    cardId: String,
    cardName: String,
    items: List<TimelineItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpenLens: (() -> Unit)? = null,
    lensDeckName: String? = null,
    isOpen: (Int) -> Boolean = { true }
) {
    if (items.isEmpty()) return
    val current = items[selected.coerceIn(items.indices)]
    val reduced = rememberReducedMotion()

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.padding(top = 8.dp).pointerInput(items.size, selected, isOpen) {
                var arrastre = 0f
                detectHorizontalDragGestures(
                    onDragStart = { arrastre = 0f },
                    onDragEnd = {
                        // Al deslizar se saltan las épocas cerradas: un gesto no debe abrir la tienda.
                        val step = if (arrastre < -60f) 1 else if (arrastre > 60f) -1 else 0
                        if (step != 0) TimelineSample.next(selected, step, items.size, isOpen)?.let(onSelect)
                    }
                ) { _, delta -> arrastre += delta }
            }
        ) {
            Crossfade(current, animationSpec = tween(if (reduced) 0 else 420), label = "época") { (deck, entry) ->
                CardImage(
                    entry, deck,
                    Modifier.width(220.dp)
                        .shadow(14.dp, RoundedCornerShape(6.dp), ambientColor = Arcan.Ink, spotColor = Arcan.Ink)
                        .semantics { contentDescription = "$cardName en el tarot ${deck.name}, ${deck.date}" },
                    cardId, cardName
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        val (deck, entry) = current
        Text(
            "${deck.name} · ${deck.place} · ${deck.date}".uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Arcan.InkSoft,
            textAlign = TextAlign.Center
        )
        val scheme = if (entry.image == null) LocalIconography.current?.scheme(deck.id, cardId) else null
        Text(
            when {
                entry.image != null -> deck.holding
                scheme != null -> "Lámina esquemática de ArcanApp · el dibujo original no se reproduce"
                else -> "Imagen no incluida por derechos de autor"
            }.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Arcan.InkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp)
        )
        onOpenLens?.let { open ->
            Spacer(Modifier.height(12.dp))
            LensButton(onClick = open, deckName = lensDeckName.takeIf { it != deck.name })
        }
        scheme?.let {
            Text(
                it.note,
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = Arcan.InkSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp)
            )
        }
    }
}

/** La banda oscura «El paso de los siglos», para ir bajo el nombre de la carta. */
@Composable
fun CenturiesBand(
    items: List<TimelineItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onOpenDetails: (TimelineItem) -> Unit,
    modifier: Modifier = Modifier,
    isOpen: (Int) -> Boolean = { true },
    onUnlock: () -> Unit = {}
) {
    if (items.size < 2) return
    val current = items[selected.coerceIn(items.indices)]
    Column(
        modifier.fillMaxWidth().background(Arcan.Darkroom, RoundedCornerShape(4.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "El paso de los siglos",
                style = MaterialTheme.typography.titleLarge,
                color = Arcan.OnDark,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${selected + 1} de ${items.size}",
                style = MaterialTheme.typography.labelSmall,
                color = Arcan.Ochre
            )
        }
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Si las paradas no caben con su año legible, la regla se desliza y
        // mantiene a la vista la seleccionada.
        val fits = STOP_WIDTH * items.size <= maxWidth
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val viewport = with(density) { maxWidth.toPx() }
        val stopPx = with(density) { STOP_WIDTH.toPx() }
        LaunchedEffect(selected, fits) {
            if (!fits) scroll.animateScrollTo((selected * stopPx - (viewport - stopPx) / 2).toInt().coerceAtLeast(0))
        }
        Row(
            Modifier.fillMaxWidth().drawBehind {
                // La regla: una línea que pasa por el centro de los puntos.
                val y = 22.dp.toPx()
                drawLine(Arcan.OnDarkFaint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }.then(if (fits) Modifier else Modifier.horizontalScroll(scroll)).selectableGroup(),
            horizontalArrangement = if (fits) Arrangement.SpaceBetween else Arrangement.Start
        ) {
            items.forEachIndexed { i, (deck, _) ->
                val active = i == selected
                val locked = !isOpen(i)
                val dot by animateDpAsState(if (active) 18.dp else 11.dp, label = "punto")
                Column(
                    (if (fits) Modifier.weight(1f) else Modifier.width(STOP_WIDTH)).selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { if (locked) onUnlock() else onSelect(i) }
                    ).semantics {
                        contentDescription = "${deck.name}, ${deck.date}"
                        stateDescription = if (active) "Seleccionado" else if (locked) "En ArcanApp completa" else ""
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Box(
                            // Cerrada: el punto queda hueco, solo con el contorno.
                            if (locked) Modifier.size(dot).background(Arcan.Darkroom, CircleShape).border(1.5.dp, Arcan.Ochre, CircleShape)
                            else Modifier.size(dot).background(if (active) Arcan.AlertOnDark else Arcan.Ochre, CircleShape)
                        )
                    }
                    Text(
                        shortYear(deck.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Arcan.OnDark else Arcan.OnDarkFaint,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
        }
        Spacer(Modifier.height(14.dp))
        val (deck, entry) = current
        Text(deck.name, style = MaterialTheme.typography.titleMedium, color = Arcan.OnDark)
        Spacer(Modifier.height(4.dp))
        Text(
            entry.variant?.replaceFirstChar { it.uppercase() } ?: deck.note,
            style = MaterialTheme.typography.bodyMedium,
            color = Arcan.OnDarkMuted
        )
        Text(
            "Detalles de esta versión ›",
            style = MaterialTheme.typography.labelLarge,
            color = Arcan.Ochre,
            modifier = Modifier.padding(top = 6.dp).clickable { onOpenDetails(current) }.padding(vertical = 8.dp)
        )
        if (items.indices.any { !isOpen(it) }) {
            Text(
                "Ver los ${items.size} mazos · ArcanApp completa ›",
                style = MaterialTheme.typography.labelLarge,
                color = Arcan.Ochre,
                modifier = Modifier.clickable(role = Role.Button, onClick = onUnlock).heightIn(min = 48.dp).padding(vertical = 12.dp)
            )
        }
    }
}

/** Ancho de una parada de la regla: el punto (44 dp de toque) y su año. */
private val STOP_WIDTH = 56.dp

/**
 * «c. 1450-1470» → «1450»; «1701-1715» → «1701»; «mediados del siglo XV» →
 * «s. XV»: lo que cabe bajo un punto.
 */
internal fun shortYear(date: String): String =
    Regex("""\d{3,4}""").find(date)?.value
        ?: Regex("""siglo ([IVXL]+)""").find(date)?.let { "s. ${it.groupValues[1]}" }
        ?: date

/**
 * Botón que abre la lupa de símbolos. Si la lupa es de otro mazo que el que se
 * ve (hoy, solo el Rider-Waite tiene símbolos marcados), lo dice.
 */
@Composable
fun LensButton(onClick: () -> Unit, deckName: String? = null) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        border = androidx.compose.foundation.BorderStroke(1.dp, Arcan.Vermilion),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Outlined.Search,
            contentDescription = null,
            tint = Arcan.Vermilion,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (deckName == null) "Ver los símbolos con lupa" else "Símbolos con lupa · $deckName",
            style = MaterialTheme.typography.labelLarge,
            color = Arcan.Vermilion
        )
    }
}
