package dev.kevin.kevcastor.game

import dev.kevin.kevcastor.domain.campaign.Feature
import dev.kevin.kevcastor.domain.campaign.Lesson
import dev.kevin.kevcastor.domain.model.Fault
import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.session.Hint

/** Ce qu'on joue : un niveau de la rivière, ou l'étang du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Ponts de l'étang terminé, et ce que le joueur a utilisé : la phrase de victoire les nomme. */
        val bridges: Int,
        val hints: Int,
        /** Vrai si aucun pont n'a été retiré ni annulé. */
        val clean: Boolean,
        /** Niveaux restants avant le prochain coffre (rivière seulement). */
        val toChest: Int,
        /** Étang dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après cet étang du jour, ou 0 sur la rivière. */
        val streak: Int,
    ) : Overlay
}

/** Un pont refusé parce qu'il en croiserait un autre : l'écran montre lequel. */
data class BlockedMove(
    val linkId: Int,
    /** Le pont déjà posé qui barre le passage. */
    val crossing: Int,
    /** Change à chaque refus, pour rejouer l'effet. */
    val stamp: Int,
)

/** Le geste que montre la main du tutoriel : glisser de l'île [from] à l'île [to]. */
data class Pointer(
    val from: Int,
    val to: Int,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    val canUndo: Boolean = false,
    /** Règles enfreintes en ce moment (île surchargée, groupe coupé du reste), expliquées sous le plateau. */
    val faults: List<Fault> = emptyList(),
    val hint: Hint? = null,
    val blocked: BlockedMove? = null,
    val lesson: Lesson? = null,
    /** Geste montré par la main du tutoriel. */
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la rivière, annoncée sous le plateau. */
    val upcoming: Feature? = null,
) {
    /** Îles servies sur le total : le compteur en haut de l'écran. */
    val done: Int get() = game.level.islands.count { game.missing(it.id) == 0 }

    val total: Int get() = game.level.islands.size
}

sealed interface GameEvent {
    /** Glisser de l'île [from] à sa voisine [to]. */
    data class Bridge(
        val from: Int,
        val to: Int,
    ) : GameEvent

    /** Toucher directement une liaison (entre deux îles). */
    data class LinkTapped(
        val linkId: Int,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Un pont se pose ; [step] vaut 1 pour le premier, 2 pour le second. */
    fun build(step: Int)

    fun remove()

    /** Une île a son compte ; [step] est le nombre d'îles servies, pour faire monter la note. */
    fun complete(step: Int)

    fun blocked()

    fun undo()

    fun hint()

    fun win()

    object Silent : BoardFeedback {
        override fun build(step: Int) = Unit

        override fun remove() = Unit

        override fun complete(step: Int) = Unit

        override fun blocked() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit
    }
}
