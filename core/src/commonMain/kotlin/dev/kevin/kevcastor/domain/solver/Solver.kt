package dev.kevin.kevcastor.domain.solver

import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.rules.Rules

/**
 * Résultat d'une recherche : les solutions trouvées (deux au plus, pour prouver l'unicité), le nombre
 * de paris qu'il a fallu ([guesses], 0 si la déduction pure suffit) et si la recherche a été coupée.
 */
data class Solution(
    val solutions: List<List<Int>>,
    val guesses: Int,
    val exhausted: Boolean,
) {
    val isUnique: Boolean get() = !exhausted && solutions.size == 1

    val first: List<Int>? get() = solutions.firstOrNull()
}

/**
 * Solveur : déduction (voir [Bounds]) puis paris avec retour arrière. Sert à vérifier que chaque
 * niveau a une solution et une seule, à mesurer sa difficulté et à nourrir les indices.
 */
object Solver {
    const val DEFAULT_BUDGET = 20_000
    private const val UNIQUENESS = 2

    /** Cherche jusqu'à [limit] solutions du niveau, en partant éventuellement des ponts [fixed] (-1 : libre). */
    fun solve(
        level: Level,
        limit: Int = UNIQUENESS,
        budget: Int = DEFAULT_BUDGET,
        atLeast: List<Int>? = null,
    ): Solution {
        val bounds = Bounds(level)
        atLeast?.forEachIndexed { id, count -> bounds.lo[id] = count }
        val search = Search(level, limit, budget)
        search.run(bounds)
        return Solution(search.found, search.guesses, search.nodes > budget)
    }

    /** Vrai si les ponts déjà posés peuvent encore mener à une solution. */
    fun canComplete(
        state: GameState,
        budget: Int = DEFAULT_BUDGET,
    ): Boolean = solve(state.level, limit = 1, budget = budget, atLeast = state.bridges).solutions.isNotEmpty()

    private class Search(
        private val level: Level,
        private val limit: Int,
        private val budget: Int,
    ) {
        val found = ArrayList<List<Int>>()
        var guesses = 0
        var nodes = 0

        fun run(bounds: Bounds) {
            if (found.size >= limit || ++nodes > budget) return
            if (!bounds.propagate() || bounds.isCut()) return
            if (bounds.isFixed) {
                val bridges = bounds.lo.toList()
                if (Rules.components(GameState(level, bridges, Status.PLAYING)).size == 1) found += bridges
                return
            }
            val pick =
                bounds.lo.indices
                    .filter { bounds.lo[it] < bounds.hi[it] }
                    .minBy { bounds.hi[it] - bounds.lo[it] }
            guesses++
            for (value in bounds.hi[pick] downTo bounds.lo[pick]) {
                val branch = bounds.copy()
                branch.lo[pick] = value
                branch.hi[pick] = value
                run(branch)
            }
        }
    }
}
