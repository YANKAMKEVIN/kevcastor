package dev.kevin.kevcastor.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.presentation.album.AlbumUiState
import dev.kevin.kevcastor.presentation.album.AlbumViewModel
import dev.kevin.kevcastor.presentation.album.StageCard
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.album_best_streak
import dev.kevin.kevcastor.resources.album_beyond
import dev.kevin.kevcastor.resources.album_locked
import dev.kevin.kevcastor.resources.album_progress
import dev.kevin.kevcastor.resources.album_stamp_done
import dev.kevin.kevcastor.resources.album_stamp_todo
import dev.kevin.kevcastor.resources.album_title
import dev.kevin.kevcastor.resources.back
import dev.kevin.kevcastor.resources.stars
import dev.kevin.kevcastor.ui.components.CastorIcons
import dev.kevin.kevcastor.ui.components.Dam
import dev.kevin.kevcastor.ui.components.MenuScaffold
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.drawLogSlice
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.text.stageName
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet du castor : une page par étang, tamponnée quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Notice(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Notice(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond))
            }
        }
    }
}

/** Une ligne gravée sur une planchette écorcée, posée sur l'eau entre les pages du carnet. */
@Composable
private fun Notice(text: String) {
    Text(
        text,
        style = CastorTheme.type.bodyStrong.copy(color = CastorColors.Burnt),
        modifier =
            Modifier
                .fillMaxWidth()
                .plank(Wood.BARK, seed = text.length, nails = 1)
                .padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.s, bottom = Spacing.s + Dimens.plankThickness),
    )
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    Row(
        Modifier
            .fillMaxWidth()
            .plank(if (reached) Wood.LOG else Wood.DEEP, seed = card.index)
            .then(if (card.current) Modifier.drawBehind { drawCurrentMark() } else Modifier)
            .padding(
                start = Spacing.l + Spacing.xs,
                end = Spacing.l + Spacing.xs,
                top = Spacing.m,
                bottom =
                    Spacing.m + Dimens.plankThickness,
            ).testTag("etang-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = CastorTheme.type.heading)
            if (reached) {
                Dam(
                    card.won.coerceAtMost(Campaign.STAGE),
                    Campaign.STAGE,
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE),
                    Modifier.fillMaxWidth().height(Dimens.damSmall),
                )
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = CastorTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = CastorTheme.type.label)
            }
        }
    }
}

/**
 * Le tampon de l'étang, frappé sur une tranche de rondin : un pont sur l'eau à l'encre de sa couleur une
 * fois gagné, un cadenas gravé sinon.
 */
@Composable
private fun Stamp(card: StageCard) {
    val ink = CastorColors.Stages[card.index % CastorColors.Stages.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(
        Modifier
            .size(Dimens.stamp)
            .drawBehind { drawLogSlice(center, size.minDimension / 2, seed = card.index) }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(ink, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(ink, r * INNER, c, style = Stroke(r * THIN))
                // Un pont en arche au-dessus de deux vagues, et un chiffre d'étang.
                drawArc(ink, 200f, 140f, false, Offset(c.x - r * 0.5f, c.y - r * 0.35f), Size(r, r * 0.7f), style = Stroke(r * RING))
                drawLine(ink, Offset(c.x - r * 0.5f, c.y + r * 0.02f), Offset(c.x + r * 0.5f, c.y + r * 0.02f), r * THIN * 2)
                for (i in -1..1) {
                    drawArc(
                        ink,
                        0f,
                        180f,
                        false,
                        Offset(c.x + i * r * 0.3f - r * 0.15f, c.y + r * 0.2f),
                        Size(r * 0.3f, r * 0.16f),
                        style = Stroke(r * THIN * 1.5f),
                    )
                }
            }
        } else {
            Icon(CastorIcons.Lock, contentDescription = null, tint = CastorColors.Burnt, modifier = Modifier.size(Dimens.icon))
        }
    }
}

/** L'étang en cours : un trait de soleil gravé le long du bord gauche de sa planche. */
private fun DrawScope.drawCurrentMark() {
    val w = Dimens.markWidth.toPx()
    drawRect(CastorColors.Sun, Offset(Dimens.markWidth.toPx(), size.height * MARK_FROM), Size(w, size.height * MARK_SPAN))
}

private const val MARK_FROM = 0.15f
private const val MARK_SPAN = 0.6f
private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
