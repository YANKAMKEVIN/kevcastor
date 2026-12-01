package dev.kevin.kevcastor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, orange latérite pour agir ; Material 3 pour les composants système. */
@Composable
fun CastorTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = CastorColors.Action,
            onPrimary = CastorColors.White,
            secondary = CastorColors.Sun,
            onSecondary = CastorColors.Ink,
            background = CastorColors.Sand,
            onBackground = CastorColors.Ink,
            surface = CastorColors.Paper,
            onSurface = CastorColors.Ink,
            surfaceVariant = CastorColors.SandDeep,
            onSurfaceVariant = CastorColors.InkSoft,
            outline = CastorColors.SandLine,
            error = CastorColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalCastorTypography provides castorTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `CastorTheme.type.title`. */
object CastorTheme {
    val type: CastorTypography
        @Composable @ReadOnlyComposable
        get() = LocalCastorTypography.current
}
