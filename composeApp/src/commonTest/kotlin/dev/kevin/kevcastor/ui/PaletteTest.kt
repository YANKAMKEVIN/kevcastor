package dev.kevin.kevcastor.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.kevin.kevcastor.palette.ColorMath
import dev.kevin.kevcastor.palette.Palette
import dev.kevin.kevcastor.ui.theme.CastorColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrastes et daltonismes du plateau sont vérifiés dans le moteur (`core`, PaletteTest) ; ici, on
 * vérifie que l'écran utilise bien ces couleurs-là, sans retouche, et que l'habillage « rondins et
 * pyrogravure » se lit : textes à 4,5:1 au moins sur leur bois, icônes et repères à 3:1.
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

    private fun argb(color: Color): Long = color.toArgb().toLong() and 0xFFFFFFFFL

    private fun contrast(
        a: Color,
        b: Color,
    ): Double = ColorMath.contrast(argb(a), argb(b))

    @Test
    fun `les lettres gravees se lisent sur leur bois`() {
        val texts =
            mapOf(
                "brûlé sur bois écorcé" to (CastorColors.Burnt to CastorColors.Bark),
                "brûlé sur le fil du bois écorcé" to (CastorColors.Burnt to CastorColors.BarkGrain),
                "écorce sur les planches" to (CastorColors.Bark to CastorColors.Log),
                "écorce sur le fil des planches" to (CastorColors.Bark to CastorColors.LogGrain),
                "écorce sur le bois foncé" to (CastorColors.Bark to CastorColors.LogDeep),
                "écorce sur le voile" to (CastorColors.Bark to Color(Palette.SCRIM_SOLID)),
            )
        texts.forEach { (name, pair) ->
            val ratio = contrast(pair.first, pair.second)
            assertTrue(ratio >= TEXT_RATIO, "$name : contraste $ratio")
        }
    }

    @Test
    fun `icones et reperes gardent 3 pour 1`() {
        val marks =
            mapOf(
                "icône gravée sur le galet" to (CastorColors.Burnt to CastorColors.Pebble),
                "repère de refus sur l'écriteau" to (CastorColors.Danger to CastorColors.Bark),
                "repère de conseil sur l'écriteau" to (CastorColors.RiverDeep to CastorColors.Bark),
                "planche claire sur le ponton" to (CastorColors.Bark to CastorColors.Log),
                "planche claire sur l'eau" to (CastorColors.Bark to CastorColors.RiverDeep),
                "écume sur l'eau profonde" to (CastorColors.Foam to CastorColors.RiverDeep),
            )
        marks.forEach { (name, pair) ->
            val ratio = contrast(pair.first, pair.second)
            assertTrue(ratio >= MARK_RATIO, "$name : contraste $ratio")
        }
    }

    @Test
    fun `l'habillage tient la palette de la planche`() {
        assertEquals(Color(0xFF7A4A21), CastorColors.Log)
        assertEquals(Color(0xFFE9D3A8), CastorColors.Bark)
        assertEquals(Color(0xFF3F8FA8), CastorColors.River)
        assertEquals(Color(0xFF2C2A22), CastorColors.Burnt)
    }

    private companion object {
        const val TEXT_RATIO = 4.5
        const val MARK_RATIO = 3.0
    }
}
