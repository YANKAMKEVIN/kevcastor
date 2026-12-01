package dev.kevin.kevcastor.palette

/**
 * Palette du jeu, en ARGB, en Kotlin pur pour être vérifiée par les tests du moteur (contraste,
 * daltonismes). L'écran la lit telle quelle. Fond crème, texte brun, eau de la rivière, bois du castor ;
 * une seule couleur d'action (l'orange latérite des boutons) que rien d'autre n'utilise.
 */
object Palette {
    // Fonds : crème et sable.
    const val SAND = 0xFFF6ECD6
    const val SAND_DEEP = 0xFFEAD9B6
    const val SAND_LINE = 0xFFD6BD8E
    const val PAPER = 0xFFFFFAF0

    // Textes : brun.
    const val INK = 0xFF4A2B1A
    const val INK_SOFT = 0xFF6B4E3A
    const val INK_FAINT = 0x666B4E3A

    // Action (boutons seulement).
    const val ACTION = 0xFFC8501A
    const val ACTION_LIGHT = 0xFFF08A4B
    const val ACTION_DEEP = 0xFF8C3209

    // Récompenses et indices.
    const val SUN = 0xFFFFC53D
    const val SUN_DEEP = 0xFFD98A0B

    // L'étang.
    const val WATER = 0xFF9ED6DC
    const val WATER_DEEP = 0xFF6FBCC8
    const val WATER_LINE = 0xFFCDEDEF
    const val REED = 0xFF6E9B4A

    // Le bois des ponts et du castor.
    const val WOOD = 0xFF9A5B2E
    const val WOOD_DARK = 0xFF63361A
    const val WOOD_LIGHT = 0xFFCB8D55
    const val FUR = 0xFF8A5A36
    const val FUR_LIGHT = 0xFFD9AE80

    // États des îles : ils portent une règle, chacun a aussi son symbole (rien, coche, point d'exclamation).
    const val ISLAND_OPEN = 0xFFF4E2B8
    const val ISLAND_DONE = 0xFF2E7A50
    const val ISLAND_OVER = 0xFFB93228

    const val WHITE = 0xFFFFFFFF
    const val SHADOW = 0x33301808
    const val SCRIM = 0xB82A1608
    const val SCRIM_SOLID = 0xFF2A1608

    /** Couleurs qui portent une règle et doivent rester distinctes pour tous les regards. */
    val RULE_COLORS: Map<String, Long> =
        mapOf("île à compléter" to ISLAND_OPEN, "île complète" to ISLAND_DONE, "île surchargée" to ISLAND_OVER, "eau" to WATER)

    /** Paires texte / fond utilisées à l'écran : contraste de 4,5:1 au moins. */
    val TEXT_PAIRS: Map<String, Pair<Long, Long>> =
        mapOf(
            "encre sur papier" to (INK to PAPER),
            "encre sur sable" to (INK to SAND),
            "encre sur sable foncé" to (INK to SAND_DEEP),
            "encre sur jaune" to (INK to SUN),
            "encre douce sur papier" to (INK_SOFT to PAPER),
            "encre douce sur sable" to (INK_SOFT to SAND),
            "encre douce sur sable foncé" to (INK_SOFT to SAND_DEEP),
            "blanc sur le bouton" to (WHITE to ACTION_DEEP),
            "blanc sur le voile" to (WHITE to SCRIM_SOLID),
            "chiffre d'une île à compléter" to (INK to ISLAND_OPEN),
            "chiffre d'une île complète" to (WHITE to ISLAND_DONE),
            "chiffre d'une île surchargée" to (WHITE to ISLAND_OVER),
        )
}
