package com.tarotcultural.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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
 * Identidad visual de ArcanApp: un gabinete de museo de noche. Tinta oscura,
 * oro viejo y pergamino; títulos en Cormorant Garamond (SIL OFL, licencia en
 * docs/licencias) y cuerpo en la serif del sistema, pensada para leer.
 */
object Arcan {
    val Ink = Color(0xFF14101E)
    val InkRaised = Color(0xFF1D1729)
    val InkHigh = Color(0xFF272035)
    val Line = Color(0xFF3A3049)
    val Gold = Color(0xFFD9B35B)
    val GoldBright = Color(0xFFE8C26A)
    val GoldDim = Color(0xFF8C7440)
    val Parchment = Color(0xFFEFE6D2)
    val Muted = Color(0xFFB0A5BF)
    val Faint = Color(0xFF7D728C)
    val Alert = Color(0xFFE58B72)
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

private val Body = FontFamily.Serif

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
    // Etiquetas en versalitas espaciadas: «ARCANO MAYOR · XVI».
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, letterSpacing = 0.06.em),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.14.em),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.14.em)
)

private val ArcanColors = darkColorScheme(
    primary = Arcan.Gold,
    onPrimary = Arcan.Ink,
    primaryContainer = Arcan.InkHigh,
    onPrimaryContainer = Arcan.GoldBright,
    secondary = Arcan.Muted,
    onSecondary = Arcan.Ink,
    background = Arcan.Ink,
    onBackground = Arcan.Parchment,
    surface = Arcan.Ink,
    onSurface = Arcan.Parchment,
    surfaceVariant = Arcan.InkRaised,
    onSurfaceVariant = Arcan.Muted,
    surfaceContainerLow = Arcan.InkRaised,
    surfaceContainer = Arcan.InkRaised,
    surfaceContainerHigh = Arcan.InkHigh,
    surfaceContainerHighest = Arcan.InkHigh,
    outline = Arcan.Line,
    outlineVariant = Arcan.Line,
    error = Arcan.Alert,
    onError = Arcan.Ink
)

@Composable
fun ArcanTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ArcanColors, typography = ArcanTypography, content = content)
}
