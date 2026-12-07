package dev.kevin.kevcastor.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.kevin.kevcastor.domain.model.Fault
import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.session.Hint
import dev.kevin.kevcastor.domain.session.HintReason
import dev.kevin.kevcastor.domain.session.Hints
import dev.kevin.kevcastor.game.GameUiState
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.blocked_crossing
import dev.kevin.kevcastor.resources.fault_cut
import dev.kevin.kevcastor.resources.fault_over
import dev.kevin.kevcastor.resources.hint_all_needed
import dev.kevin.kevcastor.resources.hint_at_least
import dev.kevin.kevcastor.resources.hint_chain
import dev.kevin.kevcastor.resources.hint_none
import dev.kevin.kevcastor.resources.hint_only_way
import dev.kevin.kevcastor.resources.hint_over
import dev.kevin.kevcastor.resources.hint_wrong
import dev.kevin.kevcastor.resources.upcoming
import dev.kevin.kevcastor.ui.components.CastorIcons
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.text.label
import dev.kevin.kevcastor.ui.text.text
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Le ton d'une consigne : la marque au fer rouge au bout de l'écriteau, et la couleur de son icône. */
private enum class Tone(
    val mark: Color,
    val icon: Color,
) {
    INFO(Color.Transparent, CastorColors.Burnt),
    ADVICE(CastorColors.RiverDeep, CastorColors.Burnt),
    WARNING(CastorColors.Danger, CastorColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * L'écriteau des consignes, de hauteur fixe : une planchette écorcée clouée, où une seule phrase est
 * gravée à la fois, la plus utile sur le moment (pourquoi c'est refusé, l'indice demandé, la règle
 * enfreinte, la leçon du niveau, la nouveauté qui approche). Un trait de couleur, bleu ou rouge, marque
 * un conseil ou un refus ; l'icône le dit aussi.
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            val tone = message.tone
            Row(
                Modifier
                    .plank(Wood.BARK, seed = message.text.length, nails = 1)
                    .drawBehind {
                        val mark = Dimens.markWidth.toPx()
                        drawRect(tone.mark, Offset(Dimens.markInset.toPx(), size.height * MARK_FROM), Size(mark, size.height * MARK_SPAN))
                    }.padding(
                        start = Spacing.xl + Spacing.xs,
                        end = Spacing.l + Spacing.xs,
                        top = Spacing.xxs,
                        bottom =
                            Spacing.xxs + Dimens.plankThickness,
                    ).testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = tone.icon, modifier = Modifier.size(Dimens.star))
                }
                Text(
                    message.text,
                    style =
                        CastorTheme.type.bodyStrong.copy(
                            color = CastorColors.Burnt,
                            fontSize = MESSAGE_SIZE,
                            lineHeight = MESSAGE_LINE,
                        ),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val hint = state.hint
    val fault = state.faults.firstOrNull()
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        state.blocked != null -> Message(stringResource(Res.string.blocked_crossing), Tone.WARNING, CastorIcons.Lock)
        hint != null -> Message(hintText(hint, state.game), Tone.ADVICE, CastorIcons.Hint)
        fault is Fault.TooMany ->
            Message(
                stringResource(
                    Res.string.fault_over,
                    state.game.level.islands[fault.islandId]
                        .need,
                ),
                Tone.WARNING,
                null,
            )
        fault is Fault.Isolated -> Message(stringResource(Res.string.fault_cut), Tone.WARNING, null)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, CastorIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi ce pont : il cite la déduction, c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    hint: Hint,
    game: GameState,
): String =
    when (hint) {
        is Hint.Add -> {
            val need = game.level.islands[hint.islandId].need
            val neighbours = game.level.linksOf[hint.islandId].count { Hints.room(game, it, hint.islandId) > 0 || game.bridges[it] > 0 }
            when (hint.reason) {
                HintReason.ONLY_WAY -> stringResource(Res.string.hint_only_way, need)
                HintReason.ALL_NEEDED -> pluralStringResource(Res.plurals.hint_all_needed, neighbours, need, neighbours)
                HintReason.AT_LEAST_ONE -> pluralStringResource(Res.plurals.hint_at_least, neighbours, need, neighbours)
                HintReason.CHAIN -> stringResource(Res.string.hint_chain)
            }
        }
        is Hint.Remove ->
            hint.islandId?.let { stringResource(Res.string.hint_over, game.level.islands[it].need) }
                ?: stringResource(Res.string.hint_wrong)
        Hint.None -> stringResource(Res.string.hint_none)
    }

private const val MARK_FROM = 0.16f
private const val MARK_SPAN = 0.6f
private val MESSAGE_SIZE = 15.sp
private val MESSAGE_LINE = 20.sp
