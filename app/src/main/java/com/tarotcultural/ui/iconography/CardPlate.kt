package com.tarotcultural.ui.iconography

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarotcultural.data.iconography.IconographyLoader
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.ui.theme.Arcan
import com.tarotcultural.ui.theme.CardEmblem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Índice iconográfico para las miniaturas; null mientras carga o si no hay. */
val LocalIconography = staticCompositionLocalOf<Iconography?> { null }

/**
 * Miniatura de carta como estampa: la misma versión con la que abre la ficha
 * (ver [Iconography.preferredIndex]). Si la carta no tiene imagen empaquetada
 * —o el índice aún no cargó— queda el emblema propio, sin hueco.
 */
@Composable
fun CardPlate(cardId: String, width: Dp, modifier: Modifier = Modifier) {
    val iconography = LocalIconography.current
    val path = remember(iconography, cardId) {
        val timeline = iconography?.timeline(cardId).orEmpty()
        timeline.getOrNull(Iconography.preferredIndex(timeline))?.second?.image
    }
    val context = LocalContext.current
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        val p = path ?: return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) { IconographyLoader.image(context, p)?.asImageBitmap() }
    }
    val b = bitmap
    if (b == null) {
        CardEmblem(cardId, modifier, width = width)
        return
    }
    val shape = RoundedCornerShape(width * 0.08f)
    Box(
        modifier.width(width).aspectRatio(0.58f).clip(shape)
            .background(Arcan.PaperHigh).border(1.dp, Arcan.RuleStrong, shape)
    ) {
        Image(b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}
