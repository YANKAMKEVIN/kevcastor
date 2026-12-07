package dev.kevin.kevcastor.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevcastor.ui.theme.CastorColors

/**
 * Le barrage de rondins qui monte vers le prochain coffre : un pieu par niveau de l'étang, planté
 * dans l'eau. [built] pieux sont dressés de toute leur hauteur, leur tranche sciée en haut ; les autres
 * attendent, à peine sortis de l'eau. Il remplace la jauge : la couleur n'est pas seule à parler, la
 * hauteur dit déjà tout. [label] le nomme pour les lecteurs d'écran.
 */
@Composable
fun Dam(
    built: Int,
    of: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    // Le barrage se bâtit dans le sens de la lecture : de droite à gauche en arabe et en ourdou.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.clearAndSetSemantics { contentDescription = label }) {
        scale(if (rtl) -1f else 1f, 1f) { drawDam(built.coerceIn(0, of), of) }
    }
}

/** Pieux dressés quand il reste [toChest] niveaux avant le coffre, sur un étang de [stage] niveaux. */
fun damBuilt(
    toChest: Int,
    stage: Int,
): Int = (stage - toChest).coerceIn(0, stage)

private fun DrawScope.drawDam(
    built: Int,
    of: Int,
) {
    if (of <= 0) return
    val slot = size.width / of
    val w = slot * LOG_SHARE
    val waterline = size.height * WATERLINE
    val top = w * CAP
    for (i in 0 until of) {
        val standing = i < built
        val x = i * slot + (slot - w) / 2
        // Pieux dressés : hauteurs un peu inégales, comme des rondins taillés à la main.
        val y = if (standing) top + size.height * STAGGER * grainNoise(of, i) else waterline - size.height * STUB
        val h = size.height - y
        val corner = CornerRadius(w * ROUND)
        drawRoundRect(CastorColors.LogDeep, Offset(x, y), Size(w, h), corner)
        drawRoundRect(
            if (standing) CastorColors.Log else CastorColors.LogDeep,
            Offset(x + w * BARK, y),
            Size(w * (1 - 2 * BARK), h),
            corner,
        )
        if (standing) {
            // L'écorce, en deux traits ; la tranche sciée en haut, claire, avec son cœur.
            drawLine(CastorColors.LogGrain, Offset(x + w * VEIN, y + w), Offset(x + w * VEIN, y + h), w * THIN)
            drawLine(CastorColors.LogGrain, Offset(x + w * (1 - VEIN), y + w * 2), Offset(x + w * (1 - VEIN), y + h), w * THIN)
            val end = Size(w, w * CAP * 2)
            drawOval(CastorColors.Bark, Offset(x, y - end.height / 2), end)
            drawOval(
                CastorColors.BarkGrain,
                Offset(x + w * RING, y - end.height * RING),
                Size(w * (1 - 2 * RING), end.height * 2 * RING),
                style =
                    Stroke(w * THIN),
            )
        }
    }
    // L'eau devant le pied du barrage, et sa ligne d'écume.
    drawRect(CastorColors.RiverDeep.copy(alpha = WATER_ALPHA), Offset(0f, waterline), Size(size.width, size.height - waterline))
    drawLine(CastorColors.Foam, Offset(0f, waterline), Offset(size.width, waterline), strokeWidth = size.height * FOAM)
}

private const val LOG_SHARE = 0.86f
private const val WATERLINE = 0.74f
private const val CAP = 0.22f
private const val STAGGER = 0.08f
private const val STUB = 0.1f
private const val ROUND = 0.3f
private const val BARK = 0.12f
private const val VEIN = 0.3f
private const val THIN = 0.08f
private const val RING = 0.3f
private const val WATER_ALPHA = 0.72f
private const val FOAM = 0.03f
