package dev.kevin.kevcastor.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevcastor.ui.components.LocalUiFeedback
import dev.kevin.kevcastor.ui.components.drawLogSlice
import dev.kevin.kevcastor.ui.components.pulse
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing

/** Les objets du castor qui servent d'outils. */
enum class ToolKind {
    /** Une branche écorcée : on revient en arrière d'un pont. */
    BRANCH,

    /** Un galet de rivière : l'indice, la pierre qu'on retourne pour voir dessous. */
    PEBBLE,

    /** Un rondin coupé : on recommence le chantier. */
    LOG,
}

/**
 * Un outil posé sur le ponton : l'objet du castor dessiné, l'icône gravée au fer dessus, son nom en
 * dessous. [urgent] le fait battre sur un halo de soleil (une règle est enfreinte : annuler aide).
 * Cible de 58 dp au moins.
 */
@Composable
fun ToolObject(
    kind: ToolKind,
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f)
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Box(
            Modifier
                .size(Dimens.toolObjectWidth, Dimens.toolObjectHeight)
                .graphicsLayer {
                    val grow = 1f + beat * URGENT_GROW - press * PRESSED_SHRINK
                    scaleX = grow
                    scaleY = grow
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .drawBehind {
                    if (urgent) drawCircle(CastorColors.Sun.copy(alpha = HALO_ALPHA), size.minDimension * HALO)
                    when (kind) {
                        ToolKind.BRANCH -> drawBranch()
                        ToolKind.PEBBLE -> drawPebble()
                        ToolKind.LOG -> drawLogSlice(center, size.minDimension * SLICE, seed = 5)
                    }
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = CastorColors.Burnt, modifier = Modifier.size(Dimens.icon))
        }
        Text(label, style = CastorTheme.type.label, modifier = Modifier.clearAndSetSemantics {})
    }
}

/** Une branche écorcée en travers, son bout coupé net, un rameau et sa feuille. */
private fun DrawScope.drawBranch() {
    val h = size.height * BRANCH_THICK
    val w = size.width * BRANCH_LONG
    val left = Offset(center.x - w / 2, center.y - h / 2)
    rotate(BRANCH_TILT) {
        // Le rameau, derrière la branche, et sa feuille au bout.
        val tip = Offset(center.x + w * TWIG_TO, center.y - h * TWIG_RISE)
        val twig =
            Path().apply {
                moveTo(center.x + w * TWIG_FROM, center.y)
                quadraticTo(center.x + w * TWIG_BEND, center.y - h * TWIG_RISE, tip.x, tip.y)
            }
        drawPath(twig, CastorColors.BarkEdge, style = Stroke(h * TWIG_WIDTH, cap = StrokeCap.Round))
        val leaf = Size(h * LEAF_W, h * LEAF_H)
        drawOval(CastorColors.Reed, Offset(tip.x, tip.y - leaf.height / 2), leaf)
        drawRoundRect(CastorColors.Log, left + Offset(0f, h * DROP), Size(w, h), CornerRadius(h / 2))
        drawRoundRect(CastorColors.Bark, left, Size(w, h), CornerRadius(h / 2))
        // Les lambeaux d'écorce restés aux deux bouts, et le fil du bois pelé.
        drawRoundRect(CastorColors.Log, left, Size(h * BARK_END, h), CornerRadius(h / 2))
        drawRoundRect(CastorColors.Log, left + Offset(w - h * BARK_END, 0f), Size(h * BARK_END, h), CornerRadius(h / 2))
        listOf(0.32f, 0.68f).forEach { at ->
            drawLine(
                CastorColors.BarkGrain,
                left + Offset(h * BARK_END, h * at),
                left + Offset(w - h * BARK_END, h * at),
                strokeWidth = h * GRAIN,
                cap = StrokeCap.Round,
            )
        }
        drawOval(CastorColors.BarkEdge, left + Offset(w - h * 0.42f, h * 0.12f), Size(h * 0.36f, h * 0.76f))
    }
}

/** Un galet plat de rivière, lisse, avec son reflet. */
private fun DrawScope.drawPebble() {
    val w = size.width * PEBBLE_W
    val h = size.height * PEBBLE_H
    val topLeft = Offset(center.x - w / 2, center.y - h / 2)
    drawOval(CastorColors.RiverDeep.copy(alpha = SHADOW_ALPHA), topLeft + Offset(0f, h * DROP), Size(w, h))
    drawOval(CastorColors.Pebble, topLeft, Size(w, h))
    drawOval(CastorColors.PebbleLight, topLeft + Offset(w * 0.14f, h * 0.1f), Size(w * 0.46f, h * 0.3f))
}

private const val URGENT_GROW = 0.12f
private const val PRESSED_SHRINK = 0.08f
private const val DISABLED_ALPHA = 0.45f
private const val HALO = 0.62f
private const val HALO_ALPHA = 0.75f
private const val SLICE = 0.5f
private const val BRANCH_THICK = 0.56f
private const val BRANCH_LONG = 0.96f
private const val BRANCH_TILT = -8f
private const val DROP = 0.1f
private const val TWIG_FROM = 0.1f
private const val TWIG_BEND = 0.2f
private const val TWIG_TO = 0.3f
private const val TWIG_RISE = 0.8f
private const val TWIG_WIDTH = 0.16f
private const val LEAF_W = 0.5f
private const val LEAF_H = 0.3f
private const val BARK_END = 0.55f
private const val GRAIN = 0.07f
private const val PEBBLE_W = 0.92f
private const val PEBBLE_H = 0.86f
private const val SHADOW_ALPHA = 0.5f
