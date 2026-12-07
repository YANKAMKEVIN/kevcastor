package dev.kevin.kevcastor.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcastor.presentation.home.HomeEvent
import dev.kevin.kevcastor.presentation.home.HomeUiState
import dev.kevin.kevcastor.presentation.home.HomeViewModel
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.app_title
import dev.kevin.kevcastor.ui.components.Lapping
import dev.kevin.kevcastor.ui.components.ScreenBackground
import dev.kevin.kevcastor.ui.components.drawDeckInWater
import dev.kevin.kevcastor.ui.components.lappingClock
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil est le chantier de Kossi sur la rivière. En haut, l'enseigne gravée au fer sur ses pieux,
 * Kossi et son barrage de rondins qui monte vers le prochain coffre. En bas, un ponton de planches posé
 * sur l'eau, où sont clouées la planche du verbe (« Bâtir le pont », sous le pouce) et celle de l'étang
 * du jour. À l'ouverture, l'eau clapote sous le ponton et les planches tanguent, puis tout se pose.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val clock = lappingClock()
    val bob = { Lapping.bob(clock.value) }
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val landscape = maxWidth > maxHeight
            val deckTop = if (landscape) maxHeight * DECK_LANDSCAPE else maxHeight * BUTTON_AT - DECK_ABOVE
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val t = clock.value
                    drawDeckInWater(deckTop.toPx(), size.height + Dimens.deckOverhang.toPx(), Lapping.phase(t), Lapping.swell(t))
                },
            )
            if (landscape) {
                Landscape(state, onEvent, deckTop, bob)
            } else {
                Portrait(state, onEvent, deckTop, bob)
            }
        }
    }
}

/** Portrait : le chantier en haut, le ponton sous le pouce ; la planche du verbe à 73 % de la hauteur. */
@Composable
private fun BoxWithConstraintsScope.Portrait(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    deckTop: Dp,
    bob: () -> Float,
) {
    val buttonTop = maxHeight * BUTTON_AT
    val mascot = min(Dimens.mascotHome, maxHeight * MASCOT_SHARE)
    Column(Modifier.fillMaxWidth().height(deckTop), horizontalAlignment = Alignment.CenterHorizontally) {
        HomeHeader(state, onEvent)
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
        ) {
            TitleSign(stringResource(Res.string.app_title))
            DamSite(state, mascot)
        }
    }
    Column(
        Modifier.align(Alignment.TopCenter).offset(y = buttonTop).padding(horizontal = Spacing.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        PlayPlank(state, onEvent, bob)
        DailyPlank(state, onEvent, bob)
    }
}

/** Paysage : l'enseigne et le chantier côte à côte sur l'eau, les deux planches côte à côte sur le ponton. */
@Composable
private fun BoxWithConstraintsScope.Landscape(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    deckTop: Dp,
    bob: () -> Float,
) {
    val mascot = min(Dimens.mascotHome, maxHeight * MASCOT_SHARE_LANDSCAPE)
    Column(Modifier.fillMaxWidth().height(deckTop)) {
        HomeHeader(state, onEvent)
        Row(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TitleSign(stringResource(Res.string.app_title), Modifier.weight(1f), compact = true)
            DamSite(state, mascot, Modifier.weight(1f))
        }
    }
    Row(
        Modifier
            .align(Alignment.TopCenter)
            .offset(y = deckTop + DECK_ABOVE / 2)
            .widthIn(max = Dimens.contentMaxWidth + Dimens.menuMaxWidth)
            .padding(horizontal = Spacing.xl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        PlayPlank(state, onEvent, bob)
        DailyPlank(state, onEvent, bob)
    }
}

private const val BUTTON_AT = 0.73f
private val DECK_ABOVE = Dimens.lapping + Spacing.m
private const val DECK_LANDSCAPE = 0.6f
private const val MASCOT_SHARE = 0.13f
private const val MASCOT_SHARE_LANDSCAPE = 0.24f
