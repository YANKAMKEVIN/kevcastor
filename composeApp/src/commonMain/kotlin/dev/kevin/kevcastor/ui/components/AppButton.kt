package dev.kevin.kevcastor.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing

/**
 * Les trois rangs de bouton : l'action (planche claire où le verbe est gravé, une seule par écran),
 * le secondaire (planche de bois foncé), le discret (le mot seul, gravé sur l'eau sombre du voile).
 */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Bouton en planche clouée : une planche sciée, son fil, ses bouts roussis, deux clous à chaque bout ;
 * le libellé y est gravé au fer. [mention] s'écrit en petit sous le verbe (« Niveau 14 »). La planche
 * s'enfonce sous le doigt, joue le son d'interface et un effleurement haptique.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    mention: String? = null,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    val wood =
        when (style) {
            ButtonStyle.PRIMARY -> Wood.BARK
            ButtonStyle.SECONDARY -> Wood.DEEP
            ButtonStyle.GHOST -> null
        }
    val seed = remember(text) { text.hashCode() }
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    // La planche s'enfonce : elle descend de son épaisseur et se tasse un peu.
                    translationY = press * Dimens.plankThickness.toPx() / 2
                    scaleX = 1f - press * PRESSED_SHRINK
                    scaleY = 1f - press * PRESSED_SHRINK
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.then(if (wood != null) Modifier.plank(wood, seed) else Modifier)
                .defaultMinSize(minHeight = buttonHeight(small, mention != null))
                .padding(
                    start = Spacing.xxl,
                    end = Spacing.xxl,
                    top = Spacing.xs,
                    bottom = Spacing.xs + if (wood != null) Dimens.plankThickness else Spacing.xxs,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, mention, style, small)
    }
}

@Composable
private fun Label(
    text: String,
    mention: String?,
    style: ButtonStyle,
    small: Boolean,
) {
    val type = CastorTheme.type
    val ink = if (style == ButtonStyle.PRIMARY) CastorColors.Burnt else CastorColors.Bark
    val scorch = if (style == ButtonStyle.PRIMARY) CastorColors.Scorch else CastorColors.Burnt
    val label = type.button.copy(fontSize = if (small) SMALL_LABEL else type.button.fontSize)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BurntText(
            text,
            label,
            color = ink,
            scorch = scorch,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MIN_LABEL, maxFontSize = label.fontSize),
        )
        if (mention != null) {
            BurntText(
                mention,
                type.bodyStrong,
                color = ink,
                scorch = scorch.copy(alpha = 0f),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_LABEL, maxFontSize = type.bodyStrong.fontSize),
            )
        }
    }
}

private fun buttonHeight(
    small: Boolean,
    withMention: Boolean,
): Dp =
    when {
        withMention -> Dimens.plankMain
        small -> Dimens.buttonHeightSmall + Dimens.plankThickness
        else -> Dimens.buttonHeight + Dimens.plankThickness
    }

private const val PRESSED_SHRINK = 0.03f
private const val DISABLED_ALPHA = 0.45f
private val SMALL_LABEL = 19.sp
private val MIN_LABEL = 12.sp
