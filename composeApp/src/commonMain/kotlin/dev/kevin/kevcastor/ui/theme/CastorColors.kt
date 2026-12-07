package dev.kevin.kevcastor.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevcastor.palette.Palette

/**
 * Couleurs de l'écran. Le plateau lit la palette du moteur (où contrastes et daltonismes sont testés) ;
 * l'habillage « rondins et pyrogravure » a ses propres teintes, dont les contrastes sont vérifiés dans
 * `PaletteTest` : le bois des planches, le bois clair écorcé où l'on grave au fer, l'eau de la rivière
 * et le brûlé des lettres.
 */
object CastorColors {
    val Sand = Color(Palette.SAND)
    val SandDeep = Color(Palette.SAND_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.ISLAND_OVER)
    val Water = Color(Palette.WATER)
    val WaterDeep = Color(Palette.WATER_DEEP)
    val WaterLine = Color(Palette.WATER_LINE)
    val Reed = Color(Palette.REED)
    val Wood = Color(Palette.WOOD)
    val WoodDark = Color(Palette.WOOD_DARK)
    val WoodLight = Color(Palette.WOOD_LIGHT)
    val Fur = Color(Palette.FUR)
    val FurLight = Color(Palette.FUR_LIGHT)
    val IslandOpen = Color(Palette.ISLAND_OPEN)
    val IslandDone = Color(Palette.ISLAND_DONE)
    val IslandOver = Color(Palette.ISLAND_OVER)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    // Rondins et pyrogravure.

    /** Bois des planches du ponton, des panneaux et des boutons secondaires. */
    val Log = Color(LOG)

    /** Chant et joints des planches, boutons secondaires : bois foncé. */
    val LogDeep = Color(LOG_DEEP)

    /** Fil du bois sur les planches foncées. */
    val LogGrain = Color(0xFF633A15)

    /** Bois clair écorcé : planche du verbe, écriteaux, enseigne, tranches de rondin. */
    val Bark = Color(BARK)

    /** Fil du bois clair et cernes des rondins. */
    val BarkGrain = Color(0xFFCDAE78)

    /** Bouts roussis des planches claires. */
    val BarkEdge = Color(0xFFA9773F)

    /** L'eau de la rivière, sous le ponton. */
    val River = Color(RIVER)
    val RiverDeep = Color(0xFF2A6B80)

    /** Écume et rides de l'eau. */
    val Foam = Color(0xFFCBE8EF)

    /** Le brûlé du fer à graver : lettres, icônes gravées. */
    val Burnt = Color(BURNT)

    /** Halo roussi autour des lettres gravées. */
    val Scorch = Color(0x8C7A4A21)

    /** Têtes de clou. */
    val Nail = Color(0xFF3A3833)
    val NailShine = Color(0xFFA19D92)

    /** Galet de rivière (l'indice). */
    val Pebble = Color(PEBBLE)
    val PebbleLight = Color(0xFFC9C6BC)

    /** Couleurs des six étangs de la rivière (tampons du carnet, confettis). */
    val Stages =
        listOf(
            Color(0xFF2E7A50),
            Color(0xFF1E78C2),
            Color(0xFFB5387A),
            Color(0xFF8C3209),
            Color(0xFF5B3CA8),
            Color(0xFF63361A),
        )
}

// Valeurs ARGB des teintes de l'habillage, partagées avec les tests de contraste.
const val LOG = 0xFF7A4A21
const val LOG_DEEP = 0xFF4A2A10
const val BARK = 0xFFE9D3A8
const val RIVER = 0xFF3F8FA8
const val BURNT = 0xFF2C2A22
const val PEBBLE = 0xFF9C998E
