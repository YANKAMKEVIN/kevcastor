package dev.kevin.kevcastor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : planches de bois sur la rivière, lettres gravées au fer ; Material 3 pour les composants système. */
@Composable
fun CastorTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = CastorColors.Bark,
            onPrimary = CastorColors.Burnt,
            secondary = CastorColors.Sun,
            onSecondary = CastorColors.Ink,
            background = CastorColors.River,
            onBackground = CastorColors.Bark,
            surface = CastorColors.Log,
            onSurface = CastorColors.Bark,
            surfaceVariant = CastorColors.LogDeep,
            onSurfaceVariant = CastorColors.Bark,
            outline = CastorColors.LogDeep,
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
