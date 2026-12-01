package dev.kevin.kevcastor.palette

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), couleurs qui portent une règle
 * distinctes pour les trois daltonismes, couleur d'action unique.
 */
class PaletteTest {
    @Test
    fun `le calcul de contraste suit le WCAG`() {
        assertEquals(21.0, ColorMath.contrast(Palette.WHITE, 0xFF000000), 0.01)
        assertEquals(1.0, ColorMath.contrast(Palette.INK, Palette.INK), 0.001)
        assertEquals(0.0, ColorMath.deltaE(Palette.SUN, Palette.SUN, Vision.TRITAN), 1e-9)
        assertTrue(ColorMath.luminance(Palette.WHITE) > ColorMath.luminance(Palette.SAND))
    }

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        Palette.TEXT_PAIRS.forEach { (name, pair) ->
            val ratio = ColorMath.contrast(pair.first, pair.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les couleurs qui portent une regle restent distinctes pour tous les regards`() {
        val colors = Palette.RULE_COLORS.entries.toList()
        for (vision in Vision.entries) {
            for (i in colors.indices) {
                for (j in i + 1 until colors.size) {
                    val d = ColorMath.deltaE(colors[i].value, colors[j].value, vision)
                    assertTrue(d >= MIN_DISTANCE, "$vision : ${colors[i].key} et ${colors[j].key} trop proches ($d)")
                }
            }
        }
    }

    @Test
    fun `rien ne ressemble a la couleur d'action`() {
        val others = Palette.RULE_COLORS.values + listOf(Palette.WOOD, Palette.SUN, Palette.REED, Palette.SAND)
        for (vision in listOf(Vision.NORMAL, Vision.DEUTAN)) {
            others.forEach { c ->
                assertTrue(ColorMath.deltaE(c, Palette.ACTION, vision) >= MIN_DISTANCE, "$vision : ${c.toString(16)}")
            }
        }
    }

    @Test
    fun `les ponts se detachent de l'eau`() {
        assertTrue(ColorMath.contrast(Palette.WOOD, Palette.WATER) >= BRIDGE_CONTRAST)
        assertTrue(ColorMath.contrast(Palette.WOOD_DARK, Palette.WATER) >= TEXT_CONTRAST)
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val BRIDGE_CONTRAST = 3.0
        const val MIN_DISTANCE = 12.0
    }
}
