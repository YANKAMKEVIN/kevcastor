package dev.kevin.kevcastor.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.game.GameEvent
import dev.kevin.kevcastor.game.GameMode
import dev.kevin.kevcastor.game.GameUiState
import dev.kevin.kevcastor.game.Overlay
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.game_beyond
import dev.kevin.kevcastor.resources.game_daily
import dev.kevin.kevcastor.resources.game_done
import dev.kevin.kevcastor.resources.game_done_short
import dev.kevin.kevcastor.resources.game_hard
import dev.kevin.kevcastor.resources.game_level
import dev.kevin.kevcastor.resources.game_pause
import dev.kevin.kevcastor.resources.tool_hint
import dev.kevin.kevcastor.resources.tool_restart
import dev.kevin.kevcastor.resources.tool_undo
import dev.kevin.kevcastor.ui.components.CastorIcons
import dev.kevin.kevcastor.ui.components.LocalAnimated
import dev.kevin.kevcastor.ui.components.RoundIconButton
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.drawBeam
import dev.kevin.kevcastor.ui.components.drawDeck
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.text.stageName
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Barre du haut, une poutre de bois en travers : la pause en rondin coupé à gauche, le niveau gravé au
 * centre, à droite les îles prêtes gravées sur une planchette clouée (le compteur défile et sautille).
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val doneLabel = stringResource(Res.string.game_done, state.done, state.total)
    val animated = LocalAnimated.current
    val shown by animateIntAsState(state.done, if (animated) tween(COUNTER_MS) else snap(), label = "compteur")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(state.done) {
        if (animated && state.done > 0) {
            bump.snapTo(BUMP_FROM)
            bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(Dimens.topBar)
            .drawBehind { drawBeam() }
            .padding(horizontal = Spacing.m),
    ) {
        RoundIconButton(
            CastorIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = CastorTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = CastorTheme.type.label,
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = CastorTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer {
                    scaleX = bump.value
                    scaleY = bump.value
                }.plank(Wood.BARK, seed = state.total, nails = 1)
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.xxs, bottom = Spacing.xxs + Dimens.plankThickness)
                .testTag("compteur")
                .clearAndSetSemantics { contentDescription = doneLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$shown/${state.total}", style = CastorTheme.type.number.copy(color = CastorColors.Burnt))
            Text(stringResource(Res.string.game_done_short), style = CastorTheme.type.caption.copy(color = CastorColors.Burnt))
        }
    }
}

/**
 * Les trois outils, gratuits et sans limite, posés sur le ponton du castor : la branche pour annuler,
 * le galet pour l'indice, le rondin pour rejouer.
 */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier
            .fillMaxWidth()
            .height(Dimens.toolBar)
            .drawBehind { drawDeck(0f, size.height + Dimens.deckOverhang.toPx()) }
            .padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolObject(
            ToolKind.BRANCH,
            CastorIcons.Undo,
            stringResource(Res.string.tool_undo),
            "annuler",
            enabled = state.canUndo,
            urgent = state.faults.isNotEmpty() && state.canUndo,
        ) { onEvent(GameEvent.UndoClicked) }
        ToolObject(ToolKind.PEBBLE, CastorIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) {
            onEvent(GameEvent.HintClicked)
        }
        ToolObject(ToolKind.LOG, CastorIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
            onEvent(GameEvent.RestartClicked)
        }
    }
}

private const val COUNTER_MS = 450
private const val BUMP_FROM = 1.3f
