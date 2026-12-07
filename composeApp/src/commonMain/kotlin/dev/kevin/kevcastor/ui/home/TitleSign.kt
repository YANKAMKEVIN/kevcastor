package dev.kevin.kevcastor.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import dev.kevin.kevcastor.ui.components.BurntText
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing

/**
 * L'enseigne du chantier : une large planche écorcée clouée sur deux pieux plantés dans la rivière, le
 * nom du jeu gravé au fer. Il s'écrit en français partout : toujours en Rubik Dirt. [compact] la réduit
 * pour le paysage.
 */
@Composable
fun TitleSign(
    title: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val style = CastorTheme.type.sign
    val size = if (compact) COMPACT_SIZE else style.fontSize
    Box(
        modifier
            .widthIn(max = Dimens.signWidth)
            .fillMaxWidth()
            .drawBehind { drawPosts() }
            .padding(bottom = if (compact) Spacing.xl else Spacing.xxl),
        contentAlignment = Alignment.TopCenter,
    ) {
        BurntText(
            title,
            style.copy(fontSize = size, lineHeight = size * LINE),
            Modifier
                .fillMaxWidth()
                .plank(Wood.BARK, seed = SIGN_SEED)
                .padding(horizontal = Spacing.xl, vertical = Spacing.m)
                .padding(bottom = Dimens.plankThickness)
                .testTag("enseigne")
                .semantics { heading() },
            maxLines = 2,
            autoSize = TextAutoSize.StepBased(minFontSize = MIN_SIZE, maxFontSize = size),
        )
    }
}

/** Les deux pieux qui portent l'enseigne, de son dos jusque dans l'eau, avec leur rond d'écume. */
private fun DrawScope.drawPosts() {
    val w = Dimens.signPost.toPx()
    listOf(POST_AT, 1f - POST_AT).forEach { at ->
        val x = size.width * at - w / 2
        drawRoundRect(CastorColors.LogDeep, Offset(x, size.height * POST_FROM), Size(w, size.height * (1 - POST_FROM)), CornerRadius(w / 3))
        drawRect(CastorColors.Log, Offset(x + w * EDGE, size.height * POST_FROM), Size(w * (1 - 2 * EDGE), size.height * (1 - POST_FROM)))
        val foam = Size(w * FOAM_W, w * FOAM_H)
        drawOval(CastorColors.Foam.copy(alpha = FOAM_ALPHA), Offset(x + w / 2 - foam.width / 2, size.height - foam.height), foam)
    }
}

private val COMPACT_SIZE = 30.sp
private val MIN_SIZE = 20.sp
private const val LINE = 1.05f
private const val SIGN_SEED = 11
private const val POST_AT = 0.2f
private const val POST_FROM = 0.3f
private const val EDGE = 0.18f
private const val FOAM_W = 2.2f
private const val FOAM_H = 0.5f
private const val FOAM_ALPHA = 0.7f
