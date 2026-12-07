package dev.kevin.kevcastor.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevcastor.resources.Res
import dev.kevin.kevcastor.resources.nunito_bold
import dev.kevin.kevcastor.resources.nunito_extrabold
import dev.kevin.kevcastor.resources.nunito_regular
import dev.kevin.kevcastor.resources.rubik_dirt
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie : Rubik Dirt, une lettre grasse au grain charbonneux, pour tout ce qui est gravé au fer
 * dans le bois (nom du jeu, titres, verbes des planches) ; Nunito pour le texte et les chiffres du plateau.
 * Les écritures non latines passent à la police du système ([scriptAware]).
 */
@Immutable
data class CastorTypography(
    /** Le nom du jeu sur son enseigne : toujours en français, donc toujours gravé en Rubik Dirt. */
    val sign: TextStyle,
    /** Titres d'émotion (victoire). */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

@Composable
fun castorTypography(): CastorTypography {
    val dirt = FontFamily(Font(Res.font.rubik_dirt, FontWeight.Normal))
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val burnt = scriptAware(dirt)
    val sans = scriptAware(sansLatin)
    // La police du système n'a pas le grain du fer : elle prend du gras pour rester « gravée ».
    val burntWeight = if (burnt == dirt) FontWeight.Normal else FontWeight.Bold
    return CastorTypography(
        sign = TextStyle(fontFamily = dirt, fontSize = 42.sp, lineHeight = 44.sp, color = CastorColors.Burnt),
        display = engraved(burnt, burntWeight, 36, 40, CastorColors.Burnt),
        title = engraved(burnt, burntWeight, 28, 32, CastorColors.Bark),
        heading = engraved(burnt, burntWeight, 20, 24, CastorColors.Bark),
        button = TextStyle(fontFamily = burnt, fontWeight = burntWeight, fontSize = 22.sp, lineHeight = 26.sp, color = CastorColors.Burnt),
        number = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = CastorColors.Ink),
        body =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = CastorColors.Bark,
            ),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = CastorColors.Bark,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = CastorColors.Bark,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = CastorColors.Bark,
            ),
    )
}

/** Un style gravé au fer : taille et interligne en sp. */
private fun engraved(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    line: Int,
    color: Color,
) = TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, color = color)

val LocalCastorTypography = staticCompositionLocalOf<CastorTypography> { error("CastorTheme absent") }
