package com.tarotcultural.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tarotcultural.R

/**
 * Identidad visual de ArcanApp: un gabinete de estampas. Papel, tinta y los
 * colores del estarcido con que se pintaban a mano los naipes de Marsella
 * (bermellón, azul, ocre, carne). La cámara conserva un cuarto oscuro propio
 * (Darkroom*), porque allí manda la imagen.
 *
 * Títulos en Cormorant Garamond, lectura en Source Serif 4 y cartelas en
 * IBM Plex Mono, las tres con licencia SIL OFL (docs/licencias).
 * Contrastes de texto verificados (WCAG 4.5:1 o más sobre Paper, Card y PaperHigh).
 */
object Arcan {
    // Papel y tinta
    val Paper = Color(0xFFF3EDE1)
    val Card = Color(0xFFFFFDF8)
    val PaperHigh = Color(0xFFE9E0CF)
    val Ink = Color(0xFF1B1714)
    val InkSoft = Color(0xFF4A4038)
    val InkMuted = Color(0xFF665A4D)
    val Rule = Color(0xFFD8CDBB)
    val RuleStrong = Color(0xFFA8977F)

    // Estarcido
    val Vermilion = Color(0xFFA9301F)
    val Blue = Color(0xFF2B4C8C)
    val Ochre = Color(0xFFD9A435)
    val Flesh = Color(0xFFE7C3A1)
    val Alert = Color(0xFFA12A1E)

    // Cuarto oscuro (cámara)
    val Darkroom = Color(0xFF1B1714)
    val DarkroomRaised = Color(0xFF2A2420)
    val OnDark = Color(0xFFF3EDE1)
    val OnDarkMuted = Color(0xFFCFC4B3)
    val OnDarkFaint = Color(0xFFA89C8C)
    val OchreDim = Color(0xFF8C7440)
    val AlertOnDark = Color(0xFFE58B72)

    // Lupa: de dónde sale cada símbolo. Claros sobre el cuarto oscuro (marcas)
    // y oscuros sobre la nube de papel (etiquetas), ambos con 4.5:1 o más.
    val LensSourceInk = Color(0xFF7A5C14)
    val LensCompare = Color(0xFF8FB3E8)
    val LensCompareInk = Blue
    val LensGolden = Color(0xFFC2A8F0)
    val LensGoldenInk = Color(0xFF5E3F96)

    /** Fayenza: el azul verdoso de los dioses de Egipto en la red. */
    val Faience = Color(0xFF17695F)
}

@OptIn(ExperimentalTextApi::class)
private fun cormorant(weight: Int, italic: Boolean = false) = Font(
    resId = if (italic) R.font.cormorant_garamond_italic else R.font.cormorant_garamond,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val Cormorant = FontFamily(
    cormorant(400),
    cormorant(500),
    cormorant(600),
    cormorant(700),
    cormorant(400, italic = true),
    cormorant(500, italic = true)
)

@OptIn(ExperimentalTextApi::class)
private fun sourceSerif(weight: Int, italic: Boolean = false) = Font(
    resId = if (italic) R.font.source_serif_4_italic else R.font.source_serif_4,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val SourceSerif = FontFamily(
    sourceSerif(400),
    sourceSerif(600),
    sourceSerif(400, italic = true)
)

/** Cartelas y metadatos, como en una ficha de inventario de museo. */
val PlexMono = FontFamily(
    Font(R.font.ibm_plex_mono, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium)
)

private val Body = SourceSerif

/** Cifras alineadas: las de estilo antiguo de Cormorant hacen que el 0 parezca una «o». */
private const val LINING = "lnum"

private val ArcanTypography = Typography(
    displaySmall = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = Cormorant, fontFeatureSettings = LINING, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Body, fontSize = 12.sp, lineHeight = 17.sp),
    // Etiquetas y cartelas en monoespaciada: «ARCANO MAYOR · XVI».
    // Botones, filtros y enlaces: serif de lectura en seminegrita (la mono pesa demasiado a este tamaño).
    labelLarge = TextStyle(fontFamily = SourceSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    labelMedium = TextStyle(fontFamily = PlexMono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.1.em),
    labelSmall = TextStyle(fontFamily = PlexMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.1.em)
)

private val ArcanColors = lightColorScheme(
    primary = Arcan.Vermilion,
    onPrimary = Arcan.Card,
    primaryContainer = Arcan.PaperHigh,
    onPrimaryContainer = Arcan.Ink,
    secondary = Arcan.Blue,
    onSecondary = Arcan.Card,
    background = Arcan.Paper,
    onBackground = Arcan.Ink,
    surface = Arcan.Paper,
    onSurface = Arcan.Ink,
    surfaceVariant = Arcan.Card,
    onSurfaceVariant = Arcan.InkSoft,
    surfaceContainerLowest = Arcan.Card,
    surfaceContainerLow = Arcan.Card,
    surfaceContainer = Arcan.Card,
    surfaceContainerHigh = Arcan.PaperHigh,
    surfaceContainerHighest = Arcan.PaperHigh,
    outline = Arcan.RuleStrong,
    outlineVariant = Arcan.Rule,
    error = Arcan.Alert,
    onError = Arcan.Card
)

@Composable
fun ArcanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ArcanColors, typography = ArcanTypography, content = content)
}
