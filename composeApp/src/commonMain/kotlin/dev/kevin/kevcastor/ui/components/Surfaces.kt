package dev.kevin.kevcastor.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing

/** Fond de tous les écrans : l'eau de la rivière, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawRiver() }
            .safeDrawingPadding(),
        content = content,
    )
}

/** Une planche de bois [wood] dessinée derrière l'élément, clouée à ses deux bouts. */
fun Modifier.plank(
    wood: Wood,
    seed: Int = 0,
    nails: Int = 2,
): Modifier = drawBehind { drawPlank(Offset.Zero, size, wood, seed, nails) }

/**
 * Panneau de planches clouées : le support des textes hors du plateau (pause, victoire, réglages,
 * carnet). Planches de bois couchées, jointes, clouées aux deux bouts ; texte clair dessus.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .drawBehind { drawBoard(Wood.LOG) }
            .padding(horizontal = Spacing.l + Spacing.xs, vertical = Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** Un panneau : chant foncé, planches couchées de [Dimens.deckPlank], quatre clous aux coins. */
private fun DrawScope.drawBoard(wood: Wood) {
    val thickness = Dimens.plankThickness.toPx()
    val face = Size(size.width, size.height - thickness)
    drawPlank(Offset.Zero, Size(size.width, size.height), wood, seed = (size.height / 3).toInt(), nails = 0)
    val plank = Dimens.deckPlank.toPx() * BOARD_PLANK
    var y = plank
    while (y < face.height - plank / 2) {
        drawLine(wood.edge, Offset(0f, y), Offset(size.width, y), strokeWidth = SEAM)
        y += plank
    }
    val inset = Dimens.nailInset.toPx()
    listOf(inset, face.height - inset).forEach { ny ->
        drawNail(Offset(inset, ny))
        drawNail(Offset(size.width - inset, ny))
    }
}

/**
 * Écran secondaire (réglages, carnet) : une poutre en travers du haut, avec le rondin du retour et le
 * titre gravé ; dessous, le contenu centré, de largeur bornée, sur l'eau.
 */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Dimens.topBar + Spacing.s)
                    .drawBehind { drawBeam() }
                    .padding(horizontal = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(CastorIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                BurntText(
                    title,
                    CastorTheme.type.title,
                    Modifier.padding(start = Spacing.m).semantics { heading() },
                    scorch = CastorColors.Burnt,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                )
            }
            Column(
                Modifier
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.m)
                    .widthIn(max = Dimens.contentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/**
 * Une poutre en travers de l'écran (barre du haut) : une planche couchée qui monte jusque sous la barre
 * du système, pour que l'eau n'y passe pas.
 */
fun DrawScope.drawBeam() {
    val above = Dimens.deckOverhang.toPx()
    drawRect(CastorColors.LogDeep, Offset(0f, -above), Size(size.width, above))
    drawPlank(Offset(-Dimens.nailInset.toPx(), 0f), Size(size.width + 2 * Dimens.nailInset.toPx(), size.height), Wood.LOG, seed = 3)
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                CastorIcons.Star,
                contentDescription = null,
                tint = if (i < count) CastorColors.Sun else CastorColors.LogDeep,
                modifier = Modifier.size(size),
            )
        }
    }
}

const val MAX_STARS = 3
private const val BOARD_PLANK = 1.4f
private const val SEAM = 2f
