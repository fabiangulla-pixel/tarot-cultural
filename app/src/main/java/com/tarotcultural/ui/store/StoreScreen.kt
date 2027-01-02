package com.tarotcultural.ui.store

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tarotcultural.domain.model.TarotCatalog
import com.tarotcultural.domain.store.PremiumFeature
import com.tarotcultural.domain.store.Store
import com.tarotcultural.domain.store.StoreNotice
import com.tarotcultural.domain.store.StoreState
import com.tarotcultural.domain.store.TimelineSample
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.Eyebrow
import com.tarotcultural.ui.theme.TopBar

/** Qué está abierto, para cualquier pantalla. */
val LocalStoreState = staticCompositionLocalOf { StoreState.OFF }

/**
 * «ArcanApp completa»: qué incluye, cuánto cuesta y cómo se paga. Ocupa el lugar
 * de la función cerrada; al comprar, esa función aparece sin dar más pasos.
 *
 * @param wanted la función que la persona quiso abrir, si llegó desde una.
 * @param freeCards cartas cuya ficha sigue siendo gratis y se ofrece aquí mismo.
 */
@Composable
fun StoreScreen(
    store: Store,
    state: StoreState,
    onBack: () -> Unit,
    wanted: PremiumFeature? = null,
    freeCards: List<String> = emptyList(),
    onOpenCard: (String) -> Unit = {}
) {
    val activity = LocalContext.current.findActivity()
    LaunchedEffect(store) { store.refresh() }
    DisposableEffect(store) { onDispose { store.clearNotice() } }

    Column(Modifier.fillMaxSize().background(Arcan.Paper).safeDrawingPadding()) {
        TopBar(onBack = onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Eyebrow(wanted?.title ?: "Un solo pago")
            Spacer(Modifier.height(6.dp))
            Text("ArcanApp completa", style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(10.dp))
            Text(
                if (state.complete) "Ya es tuya. Gracias por apoyar este trabajo."
                else "Se paga una vez y queda para siempre en tu cuenta de Google. Sin suscripción ni anuncios.",
                style = MaterialTheme.typography.bodyLarge, color = Arcan.InkSoft
            )
            Spacer(Modifier.height(20.dp))
            // Lo que la persona buscaba va primero.
            PremiumFeature.entries.sortedByDescending { it == wanted }.forEach { FeatureRow(it, highlighted = it == wanted) }

            if (!state.complete) {
                Spacer(Modifier.height(20.dp))
                Button(
                    enabled = state.price != null && !state.pending && activity != null,
                    onClick = { activity?.let(store::buy) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                ) {
                    Text(
                        when {
                            state.pending -> "Pago en proceso"
                            state.price != null -> "Comprar · ${state.price}"
                            else -> "Precio no disponible"
                        },
                        style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center
                    )
                }
                if (state.price == null) {
                    Note("Para consultar el precio hacen falta internet y Google Play.")
                    TextAction("Volver a intentar", store::refresh)
                }
            }
            noticeText(state)?.let { Note(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            if (!state.complete) TextAction("Ya la compré: recuperar mi compra", store::restore)

            Spacer(Modifier.height(20.dp))
            if (!state.complete) {
                Eyebrow("Siempre gratis", color = Arcan.InkSoft)
                Spacer(Modifier.height(6.dp))
                val sample = TarotCatalog.byId(TimelineSample.OPEN_CARD)?.canonicalName.orEmpty()
                Text(
                    "Reconocer cualquier carta, leer las 78 fichas, el taller y la línea de tiempo entera de $sample.",
                    style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft
                )
                freeCards.distinct().mapNotNull { TarotCatalog.byId(it) }.forEach { card ->
                    TextAction("Ver la ficha: ${card.canonicalName} ›") { onOpenCard(card.cardId) }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(feature: PremiumFeature, highlighted: Boolean) {
    val shape = RoundedCornerShape(4.dp)
    Column(
        Modifier.padding(vertical = 5.dp).fillMaxWidth().background(Arcan.Card, shape)
            .border(1.dp, if (highlighted) Arcan.Vermilion else Arcan.Rule, shape).padding(16.dp)
    ) {
        Text(feature.title, style = MaterialTheme.typography.titleLarge)
        Text(feature.pitch, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft)
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Arcan.InkSoft, modifier = modifier.padding(top = 12.dp))
}

@Composable
private fun TextAction(label: String, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.CenterStart) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Arcan.Vermilion)
    }
}

internal fun noticeText(state: StoreState): String? = when (state.notice) {
    StoreNotice.THANKS -> "Compra confirmada. Ya está todo abierto."
    StoreNotice.PENDING -> "Google está esperando la confirmación del pago. Se abrirá solo cuando llegue."
    StoreNotice.FAILED -> "No se completó la compra. Inténtalo de nuevo."
    StoreNotice.UNAVAILABLE -> "No hay conexión con Google Play. Revisa internet e inténtalo de nuevo."
    StoreNotice.NOTHING_TO_RESTORE -> "No hay compras de ArcanApp en esta cuenta de Google."
    null -> if (state.pending) "Google está esperando la confirmación del pago. Se abrirá solo cuando llegue." else null
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
