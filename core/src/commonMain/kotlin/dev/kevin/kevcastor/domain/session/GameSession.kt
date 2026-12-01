package dev.kevin.kevcastor.domain.session

import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.solver.Solver

/** Partie en cours, telle qu'on la sauvegarde : les liaisons touchées dans l'ordre et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur un niveau : état courant, historique pour annuler (gratuit et illimité), et
 * décompte de l'aide utilisée pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Int>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val moves: List<Int> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier geste impossible : la partie reste jouable.
        for (id in saved.moves) {
            if (cycle(id) !is MoveResult.Moved) break
        }
    }

    /** Geste sur la liaison [linkId] : un pont de plus, ou retour à zéro. */
    fun cycle(linkId: Int): MoveResult {
        if (played.size >= MAX_MOVES) compact()
        val result = Rules.cycle(state, linkId)
        if (result is MoveResult.Moved) {
            history += state
            played += linkId
            state = result.state
        }
        return result
    }

    /** Geste entre deux îles (glisser de l'une à l'autre). */
    fun cycleBetween(
        first: Int,
        second: Int,
    ): MoveResult {
        val link = level.linkBetween(first, second) ?: return Rules.cycleBetween(state, first, second)
        return cycle(link.id)
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
    }

    fun snapshot(): SavedRun = SavedRun(moves, undos, hints)

    /** Vrai si les ponts posés ne peuvent plus mener à la solution. */
    fun isDeadEnd(budget: Int = Solver.DEFAULT_BUDGET): Boolean = !Solver.canComplete(state, budget)

    /** Compte un indice demandé (il coûte une étoile). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 sans aucune aide, 2 sans indice, 1 sinon. */
    fun stars(): Int =
        when {
            hints == 0 && undos == 0 -> 3
            hints == 0 -> 2
            else -> 1
        }

    /**
     * Une très longue partie est réécrite au plus court : seuls les gestes utiles à la position
     * actuelle sont gardés, pour que la sauvegarde reste petite. L'annulation repart de là.
     */
    private fun compact() {
        val bridges = state.bridges
        history.clear()
        played.clear()
        var rebuilt = Rules.initial(level)
        for ((linkId, count) in bridges.withIndex()) {
            repeat(count) {
                history += rebuilt
                played += linkId
                rebuilt = (Rules.cycle(rebuilt, linkId) as MoveResult.Moved).state
            }
        }
        state = rebuilt
    }

    companion object {
        /** Au-delà, l'historique est compacté. */
        const val MAX_MOVES = 400
    }
}
