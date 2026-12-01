package dev.kevin.kevcastor.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import dev.kevin.kevcastor.scene.BoardGeometry
import dev.kevin.kevcastor.ui.theme.CastorColors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que montre une île : jamais la couleur seule, chaque état a aussi son symbole. */
enum class IslandLook(
    val fill: Color,
    val rim: Color,
    val digit: Color,
) {
    /** Il lui manque des ponts : sable, sans symbole. */
    OPEN(CastorColors.IslandOpen, CastorColors.SandLine, CastorColors.Ink),

    /** Son compte est bon : vert, avec une coche. */
    DONE(CastorColors.IslandDone, CastorColors.WoodDark, CastorColors.White),

    /** Trop de ponts : rouge, avec un point d'exclamation. */
    OVER(CastorColors.IslandOver, CastorColors.WoodDark, CastorColors.White),
    ;

    companion object {
        fun of(missing: Int): IslandLook =
            when {
                missing > 0 -> OPEN
                missing == 0 -> DONE
                else -> OVER
            }
    }
}

/**
 * Une île : ombre, berge d'herbe, disque coloré selon son état, son chiffre au centre et son symbole
 * en badge. [pop] (0..1, ou négatif) la fait rebondir quand elle se complète.
 */
fun DrawScope.drawIsland(
    g: BoardGeometry,
    center: Offset,
    look: IslandLook,
    digit: TextLayoutResult,
    pop: Float,
) {
    val bounce = if (pop in 0f..1f) 1f + POP_GROW * sin(pop * PI.toFloat()) else 1f
    val r = g.islandRadius * bounce
    drawCircle(CastorColors.Shadow, r * 1.04f, center + Offset(0f, r * 0.14f))
    drawCircle(CastorColors.Reed, r * 1.06f, center)
    drawCircle(look.rim, r * 0.94f, center)
    drawCircle(look.fill, r * 0.86f, center)
    drawCircle(CastorColors.White.copy(alpha = 0.22f), r * 0.5f, center + Offset(-r * 0.22f, -r * 0.26f))
    drawText(
        digit,
        color = look.digit,
        topLeft = Offset(center.x - digit.size.width / 2f, center.y - digit.size.height / 2f),
    )
    when (look) {
        IslandLook.OPEN -> Unit
        IslandLook.DONE -> drawBadge(center, r) { c, s -> drawCheck(c, s) }
        IslandLook.OVER -> drawBadge(center, r) { c, s -> drawBang(c, s) }
    }
}

private fun DrawScope.drawBadge(
    center: Offset,
    r: Float,
    symbol: DrawScope.(Offset, Float) -> Unit,
) {
    val c = center + Offset(r * 0.72f, -r * 0.72f)
    val s = r * 0.38f
    drawCircle(CastorColors.WoodDark, s * 1.12f, c)
    drawCircle(CastorColors.Paper, s, c)
    symbol(c, s)
}

private fun DrawScope.drawCheck(
    c: Offset,
    s: Float,
) {
    val path = Path()
    path.moveTo(c.x - s * 0.5f, c.y)
    path.lineTo(c.x - s * 0.1f, c.y + s * 0.42f)
    path.lineTo(c.x + s * 0.55f, c.y - s * 0.4f)
    drawPath(path, CastorColors.IslandDone, style = Stroke(s * 0.32f, cap = StrokeCap.Round))
}

private fun DrawScope.drawBang(
    c: Offset,
    s: Float,
) {
    drawLine(CastorColors.IslandOver, Offset(c.x, c.y - s * 0.55f), Offset(c.x, c.y + s * 0.12f), s * 0.3f, StrokeCap.Round)
    drawCircle(CastorColors.IslandOver, s * 0.16f, Offset(c.x, c.y + s * 0.5f))
}

/** Anneau autour d'une île : jaune pour l'indice ou le tutoriel, pointillé rouge pour un groupe coupé du reste. */
fun DrawScope.drawRing(
    g: BoardGeometry,
    center: Offset,
    color: Color,
    strength: Float,
    dashed: Boolean = false,
) {
    if (strength <= 0f) return
    drawCircle(
        color,
        g.islandRadius * (1.25f + 0.1f * strength),
        center,
        alpha = 0.4f + 0.6f * strength,
        style =
            Stroke(
                g.cell * 0.08f,
                cap = StrokeCap.Round,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.12f, g.cell * 0.1f)) else null,
            ),
    )
}

private const val POP_GROW = 0.22f
