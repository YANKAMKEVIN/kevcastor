package dev.kevin.kevcastor.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevcastor.palette.Palette
import dev.kevin.kevcastor.ui.theme.CastorColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrastes et daltonismes sont vérifiés dans le moteur (`core`, PaletteTest) ; ici, on vérifie que
 * l'écran utilise bien ces couleurs-là, sans retouche.
 */
class PaletteTest {
    @Test
    fun `l'ecran reprend la palette verifiee du moteur`() {
        val pairs =
            listOf(
                CastorColors.Sand to Palette.SAND,
                CastorColors.Ink to Palette.INK,
                CastorColors.Action to Palette.ACTION,
                CastorColors.ActionDeep to Palette.ACTION_DEEP,
                CastorColors.IslandOpen to Palette.ISLAND_OPEN,
                CastorColors.IslandDone to Palette.ISLAND_DONE,
                CastorColors.IslandOver to Palette.ISLAND_OVER,
                CastorColors.Water to Palette.WATER,
                CastorColors.Wood to Palette.WOOD,
            )
        pairs.forEach { (color, argb) -> assertEquals(Color(argb), color) }
    }

    @Test
    fun `chaque etang a sa propre encre de tampon`() {
        assertEquals(6, CastorColors.Stages.size)
        assertTrue(CastorColors.Stages.toSet().size == CastorColors.Stages.size)
    }
}
