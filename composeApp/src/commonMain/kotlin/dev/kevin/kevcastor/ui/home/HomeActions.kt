package dev.kevin.kevcastor.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevcastor.presentation.home.HomeEvent
import dev.kevin.kevcastor.presentation.home.HomeUiState
import dev.kevin.kevcastor.presentation.home.HomeViewModel
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.game_daily
import dev.kevin.kevcastor.resources.game_level
import dev.kevin.kevcastor.resources.home_daily_done
import dev.kevin.kevcastor.resources.home_daily_locked
import dev.kevin.kevcastor.resources.home_daily_pitch
import dev.kevin.kevcastor.resources.home_play
import dev.kevin.kevcastor.resources.home_resume
import dev.kevin.kevcastor.resources.streak
import dev.kevin.kevcastor.ui.components.AppButton
import dev.kevin.kevcastor.ui.components.ButtonStyle
import dev.kevin.kevcastor.ui.components.CastorIcons
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * La planche du verbe, clouée sur le ponton : « Bâtir le pont » gravé au fer, et dessous le niveau qui
 * attend (ou la partie à reprendre). Elle tangue avec l'eau à l'ouverture : [bob] donne son écart en dp.
 */
@Composable
fun PlayPlank(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    bob: () -> Float,
    modifier: Modifier = Modifier,
) {
    AppButton(
        stringResource(Res.string.home_play),
        { onEvent(HomeEvent.PlayClicked) },
        modifier
            .widthIn(min = Dimens.buttonMinWidth + Spacing.xl)
            .graphicsLayer { translationY = bob().dp.toPx() }
            .testTag("jouer"),
        ButtonStyle.PRIMARY,
        mention = stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_level, state.level),
    )
}

/**
 * L'étang du jour : un casse-tête par jour, qui fait grandir une série. Planche de bois foncé ; tant
 * que les règles s'apprennent, un cadenas gravé dit quand il s'ouvrira.
 */
@Composable
fun DailyPlank(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    bob: () -> Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.graphicsLayer { translationY = bob().dp.toPx() * DAILY_BOB },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (!state.dailyOpen) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Icon(CastorIcons.Lock, contentDescription = null, tint = CastorColors.Bark, modifier = Modifier.size(Dimens.star))
                Text(
                    stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM + 1),
                    style = CastorTheme.type.label,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            AppButton(
                stringResource(if (state.dailyDone) Res.string.home_daily_done else Res.string.game_daily),
                { onEvent(HomeEvent.DailyClicked) },
                Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("jour"),
                enabled = !state.dailyDone,
                small = true,
            )
            Text(
                if (state.streak > 0) {
                    pluralStringResource(Res.plurals.streak, state.streak, state.streak)
                } else {
                    stringResource(Res.string.home_daily_pitch)
                },
                style = CastorTheme.type.label,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** La planche de l'étang du jour, plus légère, tangue un peu moins que celle du verbe. */
private const val DAILY_BOB = 0.6f
