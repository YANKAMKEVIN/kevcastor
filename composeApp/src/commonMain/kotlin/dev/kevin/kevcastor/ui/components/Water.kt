package dev.kevin.kevcastor.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.Dimens
import kotlin.math.PI
import kotlin.math.sin

/** L'eau de la rivière : plus profonde vers le bas, avec quelques rides fixes. */
fun DrawScope.drawRiver() {
    drawRect(Brush.verticalGradient(listOf(CastorColors.River, CastorColors.RiverDeep)))
    val ripple = Stroke(width = RIPPLE_WIDTH * density, cap = StrokeCap.Round)
    val w = RIPPLE_SIZE * density
    for (i in 0 until RIPPLES) {
        val x = size.width * grainNoise(RIPPLE_SEED, i)
        val y = size.height * grainNoise(RIPPLE_SEED + 1, i)
        drawArc(
            CastorColors.Foam.copy(alpha = RIPPLE_ALPHA),
            RIPPLE_FROM,
            RIPPLE_SWEEP,
            false,
            Offset(x - w / 2, y - w * RIPPLE_FLAT / 2),
            Size(w, w * RIPPLE_FLAT),
            style = ripple,
        )
    }
}

/**
 * Le ponton posé sur l'eau, de [y] à [bottom] : son bord est mouillé par une eau qui clapote. Le bois
 * s'arrête à la crête des vagues, une ombre humide le longe, l'écume court dessus. [phase] décale les
 * vagues (en longueurs d'onde), [swell] règle leur hauteur (voir [Lapping]).
 */
fun DrawScope.drawDeckInWater(
    y: Float,
    bottom: Float,
    phase: Float,
    swell: Float,
    wood: Wood = Wood.LOG,
) {
    val amp = Dimens.lapping.toPx() / 2 * swell
    val wavelength = WAVELENGTH * density
    val crest = Path()
    val below = Path()
    val steps = (size.width / STEP_PX).toInt().coerceAtLeast(2)
    for (s in 0..steps) {
        val x = size.width * s / steps
        val wy = y + amp * sin(2 * PI * (x / wavelength - phase)).toFloat()
        if (s == 0) {
            crest.moveTo(x, wy)
            below.moveTo(x, wy)
        } else {
            crest.lineTo(x, wy)
            below.lineTo(x, wy)
        }
    }
    below.lineTo(size.width, bottom)
    below.lineTo(0f, bottom)
    below.close()
    clipPath(below) {
        drawDeck(y - Dimens.lapping.toPx(), bottom, wood)
        drawPath(crest, CastorColors.RiverDeep.copy(alpha = WET_ALPHA), style = Stroke(width = WET_WIDTH * density))
    }
    drawPath(crest, CastorColors.Foam, style = Stroke(width = FOAM_WIDTH * density, cap = StrokeCap.Round))
}

private const val RIPPLES = 14
private const val RIPPLE_SEED = 4242
private const val RIPPLE_WIDTH = 1.6f
private const val RIPPLE_SIZE = 26f
private const val RIPPLE_FLAT = 0.35f
private const val RIPPLE_ALPHA = 0.35f
private const val RIPPLE_FROM = 200f
private const val RIPPLE_SWEEP = 140f
private const val WAVELENGTH = 46f
private const val STEP_PX = 6f
private const val WET_ALPHA = 0.55f
private const val WET_WIDTH = 7f
private const val FOAM_WIDTH = 2.2f
