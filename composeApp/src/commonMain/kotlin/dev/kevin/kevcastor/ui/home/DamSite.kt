package dev.kevin.kevcastor.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.presentation.home.HomeUiState
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.chest_in
import dev.kevin.kevcastor.resources.game_beyond
import dev.kevin.kevcastor.ui.components.BurntText
import dev.kevin.kevcastor.ui.components.Dam
import dev.kevin.kevcastor.ui.components.Mascot
import dev.kevin.kevcastor.ui.components.Mood
import dev.kevin.kevcastor.ui.components.Wood
import dev.kevin.kevcastor.ui.components.damBuilt
import dev.kevin.kevcastor.ui.components.plank
import dev.kevin.kevcastor.ui.text.stageName
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kevcastor.ui.theme.Dimens
import dev.kevin.kevcastor.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le chantier de Kossi : lui, plus petit qu'avant, à côté du barrage qui monte d'un pieu par niveau
 * gagné ; dessous, un écriteau dit l'étang en cours et combien de pieux manquent avant le coffre.
 */
@Composable
fun DamSite(
    state: HomeUiState,
    mascot: Dp,
    modifier: Modifier = Modifier,
) {
    val beyond = state.level > Campaign.LEVELS
    val chest = pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Mascot(Mood.HAPPY, Modifier.size(mascot))
            Dam(
                built = if (beyond) Campaign.STAGE else damBuilt(state.toChest, Campaign.STAGE),
                of = Campaign.STAGE,
                label = if (beyond) stringResource(Res.string.game_beyond) else chest,
                modifier = Modifier.size(Dimens.damWidth, Dimens.damHeight).padding(bottom = Spacing.xs).testTag("barrage"),
            )
        }
        Column(
            Modifier
                .widthIn(max = Dimens.menuMaxWidth)
                .plank(Wood.BARK, seed = state.stage)
                .padding(horizontal = Spacing.xl, vertical = Spacing.xs)
                .padding(bottom = Dimens.plankThickness),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BurntText(
                stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
                CastorTheme.type.heading,
                color = CastorColors.Burnt,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_HEADING, maxFontSize = CastorTheme.type.heading.fontSize),
            )
            if (!beyond) {
                Text(
                    chest,
                    style = CastorTheme.type.label.copy(color = CastorColors.Burnt),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private val MIN_HEADING = 13.sp
