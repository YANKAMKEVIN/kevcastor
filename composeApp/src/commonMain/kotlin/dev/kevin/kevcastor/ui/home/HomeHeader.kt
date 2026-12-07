package dev.kevin.kevcastor.ui.home

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import dev.kevin.kevcastor.presentation.home.HomeEvent
import dev.kevin.kevcastor.presentation.home.HomeUiState
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.album_title
import dev.kevin.kevcastor.resources.settings_title
import dev.kevin.kevcastor.resources.stars
import dev.kevin.kevcastor.ui.components.CastorIcons
import dev.kevin.kevcastor.ui.components.RoundIconButton
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** En haut : les étoiles gravées sur une planchette clouée ; le carnet et les réglages en rondins coupés. */
@Composable
fun HomeHeader(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        StarsTag(state.stars)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            RoundIconButton(
                CastorIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            RoundIconButton(
                CastorIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Les étoiles gagnées, gravées au fer sur une planchette : l'étoile brûlée, puis le compte. */
@Composable
private fun StarsTag(stars: Int) {
    val label = pluralStringResource(Res.plurals.stars, stars, stars)
    Row(
        Modifier
            .plank(Wood.BARK, seed = stars, nails = 1)
            .padding(
                start = Spacing.l + Spacing.xs,
                end = Spacing.l + Spacing.xs,
                top = Spacing.xs,
                bottom =
                    Spacing.xs + Dimens.plankThickness,
            ).testTag("etoiles-accueil")
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(CastorIcons.Star, contentDescription = null, tint = CastorColors.Burnt, modifier = Modifier.size(Dimens.star))
        Text("$stars", style = CastorTheme.type.number.copy(color = CastorColors.Burnt))
    }
}
