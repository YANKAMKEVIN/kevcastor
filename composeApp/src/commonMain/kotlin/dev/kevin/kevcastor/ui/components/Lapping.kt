package dev.kevin.kevcastor.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Le mouvement du jeu : à l'ouverture, l'eau clapote sous le ponton. Les vagues courent le long du bord,
 * les planches clouées tanguent un peu, puis tout se pose en [LAP_MS] : l'eau reste ridée mais immobile,
 * et l'écran ne se redessine plus. Fonctions pures du temps écoulé, vérifiées par les tests.
 */
object Lapping {
    /** Durée du clapotis. */
    const val LAP_MS = 2_600

    /** Plus grand tangage des planches, en dp. */
    const val BOB_DP = 3f

    /** Hauteur des vagues au repos, rapportée à leur hauteur au plus fort du clapotis. */
    const val REST_SWELL = 0.4f

    /** Chemin parcouru par les vagues pendant le clapotis, en longueurs d'onde. */
    const val DRIFT = 1.5f

    private const val PERIOD_MS = 950f
    private const val DAMPING_MS = 900f
    private const val TAIL = 0.3f

    private fun progress(elapsedMs: Float): Float = (elapsedMs / LAP_MS).coerceIn(0f, 1f)

    /** Le dernier tiers s'efface tout à fait, pour finir exactement au repos. */
    private fun tail(elapsedMs: Float): Float = ((LAP_MS - elapsedMs) / (LAP_MS * TAIL)).coerceIn(0f, 1f)

    /** Tangage des planches (en dp) [elapsedMs] après l'ouverture ; zéro avant et après le clapotis. */
    fun bob(elapsedMs: Float): Float {
        if (elapsedMs <= 0f || elapsedMs >= LAP_MS) return 0f
        val wave = sin(2 * PI * elapsedMs / PERIOD_MS).toFloat()
        return BOB_DP * wave * exp(-elapsedMs / DAMPING_MS) * tail(elapsedMs)
    }

    /** Hauteur des vagues (1 au plus fort) : elle retombe à [REST_SWELL] et y reste. */
    fun swell(elapsedMs: Float): Float {
        if (elapsedMs >= LAP_MS) return REST_SWELL
        val fade = exp(-elapsedMs.coerceAtLeast(0f) / DAMPING_MS) * tail(elapsedMs)
        return REST_SWELL + (1f - REST_SWELL) * fade
    }

    /** Décalage des vagues, en longueurs d'onde : elles courent vite, ralentissent et s'arrêtent à [DRIFT]. */
    fun phase(elapsedMs: Float): Float {
        val t = progress(elapsedMs)
        return DRIFT * (1f - (1f - t) * (1f - t))
    }
}

/**
 * Le temps écoulé du clapotis, en millisecondes ; toujours à la fin quand [animated] est faux
 * (parcours automatisés, animations coupées) : l'eau est alors au repos dès la première image.
 */
@Composable
fun lappingClock(animated: Boolean = LocalAnimated.current): Animatable<Float, AnimationVector1D> {
    val clock = remember { Animatable(if (animated) 0f else Lapping.LAP_MS.toFloat()) }
    LaunchedEffect(animated) {
        if (animated) {
            clock.animateTo(Lapping.LAP_MS.toFloat(), tween(Lapping.LAP_MS, easing = LinearEasing))
        } else {
            clock.snapTo(Lapping.LAP_MS.toFloat())
        }
    }
    return clock
}
