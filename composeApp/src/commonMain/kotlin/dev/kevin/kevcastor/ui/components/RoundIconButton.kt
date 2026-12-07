package dev.kevin.kevcastor.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.Dimens

/**
 * Bouton à icône en rondin coupé (pause, réglages, carnet, retour) : la tranche d'une bûche, ses cernes,
 * l'icône gravée au fer au milieu. Cible de 48 dp au moins.
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Dimens.iconButton,
    tint: Color = CastorColors.Burnt,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    Box(
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .drawBehind {
                    val area = this.size
                    val r = area.minDimension / 2 * SLICE
                    drawLogSlice(Offset(area.width / 2, area.height / 2 - r * LIFT), r, seed = contentDescription.length)
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(Dimens.icon))
    }
}

private const val PRESSED_SCALE = 0.9f
private const val SLICE = 0.96f
private const val LIFT = 0.04f
private const val DISABLED_ALPHA = 0.4f
