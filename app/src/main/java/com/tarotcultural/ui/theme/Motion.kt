package com.tarotcultural.ui.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import kotlinx.coroutines.delay

/**
 * Movimiento de ArcanApp: lento y sereno, como pasar las páginas de un
 * catálogo. Todo respeta el ajuste del sistema «Quitar animaciones»
 * (escala de animación 0): entonces el contenido aparece sin moverse.
 */
object ArcanMotion {
    /** Curva «enfatizada»: arranca decidida y se posa suave. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Exit = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val NAV_MS = 420
    const val REVEAL_MS = 520
    const val STAGGER_MS = 70

    fun <T> enter(ms: Int = NAV_MS): FiniteAnimationSpec<T> = tween(ms, easing = Emphasized)
    fun <T> exit(ms: Int = 200): FiniteAnimationSpec<T> = tween(ms, easing = Exit)

    // Transiciones de navegación: la pantalla nueva sube un poco mientras
    // aparece; la anterior se desvanece. Al volver, el movimiento se invierte.
    val navEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(enter()) + slideInVertically(enter()) { it / 14 } + scaleIn(enter(), initialScale = 0.985f)
    }
    val navExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        fadeOut(exit())
    }
    val navPopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(enter(320))
    }
    val navPopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        fadeOut(exit(220)) + slideOutVertically(exit(260)) { it / 14 }
    }

    /** Despliegue de secciones plegables. */
    val expand = fadeIn(enter(360)) + expandVertically(enter(360))
    val collapse = fadeOut(exit(180)) + shrinkVertically(exit(240))
}

/** true si el usuario pidió quitar las animaciones en Ajustes del sistema. */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Aparición escalonada: el elemento `index` llega con un pequeño retraso
 * respecto del anterior, subiendo unos dp mientras gana opacidad.
 */
fun Modifier.reveal(index: Int = 0, key: Any? = Unit): Modifier = composed {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    val rise = with(LocalDensity.current) { 18.dp.toPx() }
    LaunchedEffect(key) {
        if (!reduced) {
            delay((index.coerceIn(0, 12) * ArcanMotion.STAGGER_MS).toLong())
            progress.animateTo(1f, ArcanMotion.enter(ArcanMotion.REVEAL_MS))
        }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise
    }
}

/**
 * La carta se voltea al entrar: gira sobre su eje vertical desde el canto
 * hasta mostrarse de frente, como cuando se descubre en la mesa. Con
 * `index`, varias cartas se reparten una tras otra.
 */
fun Modifier.cardFlipIn(key: Any? = Unit, index: Int = 0): Modifier = composed {
    val reduced = rememberReducedMotion()
    val progress = remember(key) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(key) {
        if (!reduced) {
            delay((index.coerceIn(0, 12) * 140).toLong())
            progress.animateTo(1f, ArcanMotion.enter(700))
        }
    }
    graphicsLayer {
        rotationY = (1f - progress.value) * 90f
        cameraDistance = 12f * density
        alpha = (progress.value * 2f).coerceAtMost(1f)
        val s = 0.92f + 0.08f * progress.value
        scaleX = s
        scaleY = s
    }
}
