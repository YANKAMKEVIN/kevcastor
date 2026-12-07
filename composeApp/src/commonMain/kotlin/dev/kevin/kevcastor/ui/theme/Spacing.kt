package dev.kevin.kevcastor.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 60.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val buttonLip = 5.dp
    val iconButton = 48.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val stamp = 64.dp
    val hand = 54.dp
    val messageStrip = 76.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp

    // Rondins et pyrogravure.

    /** Planche du verbe : le verbe gravé et la mention du niveau dessous. */
    val plankMain = 76.dp

    /** Épaisseur visible d'une planche (son chant, sous la face). */
    val plankThickness = 5.dp

    /** Rayon d'une tête de clou. */
    val nail = 2.5.dp

    /** Écart des clous au bout de la planche. */
    val nailInset = 11.dp

    /** Hauteur d'une planche du ponton et des panneaux. */
    val deckPlank = 30.dp

    /** Ce qui dépasse sous un ponton : il continue sous la barre du système. */
    val deckOverhang = 160.dp

    /** Enseigne du nom du jeu. */
    val signWidth = 320.dp
    val signPost = 14.dp

    /** Barrage de rondins vers le prochain coffre. */
    val damHeight = 66.dp
    val damWidth = 196.dp
    val damSmall = 30.dp

    /** Kossi, plus petit qu'avant : il travaille au barrage. */
    val mascotHome = 104.dp

    /** Objets du castor qui servent d'outils (branche, galet, rondin). */
    val toolObjectWidth = 72.dp
    val toolObjectHeight = 54.dp

    /** Trait au fer rouge qui marque le ton d'une consigne. */
    val markWidth = 4.dp
    val markInset = 16.dp

    /** Hauteur de la ride de l'eau qui clapote au bord du ponton. */
    val lapping = 14.dp
}
