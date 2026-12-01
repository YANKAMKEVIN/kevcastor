package dev.kevin.kevcastor.domain.model

enum class Status { PLAYING, WON }

/**
 * État d'une partie : le nombre de ponts posés sur chaque liaison ([bridges], 0 à 2, dans l'ordre
 * des liaisons du niveau).
 */
data class GameState(
    val level: Level,
    val bridges: List<Int>,
    val status: Status,
) {
    /** Ponts déjà accrochés à l'île [islandId]. */
    fun count(islandId: Int): Int = level.linksOf[islandId].sumOf { bridges[it] }

    /** Ponts qu'il manque à l'île (négatif si elle en a trop). */
    fun missing(islandId: Int): Int = level.islands[islandId].need - count(islandId)

    val totalBridges: Int get() = bridges.sum()
}

/** Pourquoi un pont ne peut pas être posé. */
sealed interface Blocker {
    /** Un pont déjà posé barre le passage. */
    data class Crossing(
        val linkId: Int,
    ) : Blocker

    /** Les deux îles ne sont pas voisines en ligne droite. */
    data object NoLink : Blocker
}

/** Résultat d'un geste sur une liaison. */
sealed interface MoveResult {
    /** Le nombre de ponts a changé : de [before] à [after] sur [linkId]. */
    data class Moved(
        val state: GameState,
        val linkId: Int,
        val before: Int,
        val after: Int,
        /** Îles dont le compte est devenu exact grâce à ce geste. */
        val completed: List<Int>,
    ) : MoveResult

    data class Blocked(
        val by: Blocker,
    ) : MoveResult

    /** Geste sans objet (partie finie). */
    data object Ignored : MoveResult
}

/** Une règle enfreinte sur le plateau, montrée au joueur. */
sealed interface Fault {
    /** L'île a plus de ponts qu'elle n'en réclame. */
    data class TooMany(
        val islandId: Int,
    ) : Fault

    /** Toutes les îles du groupe sont complètes mais coupées du reste de l'étang. */
    data class Isolated(
        val islands: List<Int>,
    ) : Fault
}
