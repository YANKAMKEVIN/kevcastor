package dev.kevin.kevcastor.domain.session

import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.solver.Solver

/** Le raisonnement derrière un indice, du plus simple au plus long. */
enum class HintReason {
    /** L'île n'a plus qu'une seule voisine possible. */
    ONLY_WAY,

    /** L'île a besoin de tous les ponts que ses voisines peuvent encore accepter. */
    ALL_NEEDED,

    /** Même en chargeant ses autres voisines au maximum, l'île doit envoyer un pont par ici. */
    AT_LEAST_ONE,

    /** Déduction plus longue : le pont fait partie de la seule solution. */
    CHAIN,
}

/** Un indice qui s'explique : il montre une île et une liaison, sans poser le pont à la place du joueur. */
sealed interface Hint {
    /** Ajouter un pont sur [linkId] ; [islandId] est l'île dont part le raisonnement. */
    data class Add(
        val linkId: Int,
        val islandId: Int,
        val reason: HintReason,
    ) : Hint

    /** Il y a un pont de trop sur [linkId] : [islandId] est surchargée, ou le pont mène à une impasse. */
    data class Remove(
        val linkId: Int,
        val islandId: Int?,
    ) : Hint

    /** Recherche trop longue : pas d'indice sûr. */
    data object None : Hint
}

/** Calcul des indices : pur, utilisable hors du fil principal. */
object Hints {
    fun hintFor(
        state: GameState,
        budget: Int = Solver.DEFAULT_BUDGET,
    ): Hint {
        overloaded(state)?.let { return it }
        val solution = Solver.solve(state.level, limit = 1, budget = budget).first ?: return Hint.None
        return wrong(state, solution) ?: local(state) ?: chain(state, solution) ?: Hint.None
    }

    /** Un pont posé au-delà de la solution : à retirer. */
    private fun wrong(
        state: GameState,
        solution: List<Int>,
    ): Hint? =
        state.level.links
            .firstOrNull { state.bridges[it.id] > solution[it.id] }
            ?.let { Hint.Remove(it.id, null) }

    /** Le prochain pont de la solution, quand aucune déduction d'un coup d'œil ne suffit. */
    private fun chain(
        state: GameState,
        solution: List<Int>,
    ): Hint? {
        val level = state.level
        val next = level.links.firstOrNull { state.bridges[it.id] < solution[it.id] } ?: return null
        val from = listOf(next.a, next.b).maxBy { level.islands[it].need }
        return Hint.Add(next.id, from, HintReason.CHAIN)
    }

    private fun overloaded(state: GameState): Hint? {
        val island = state.level.islands.firstOrNull { state.missing(it.id) < 0 } ?: return null
        val link = state.level.linksOf[island.id].maxBy { state.bridges[it] }
        return Hint.Remove(link, island.id)
    }

    /** Ponts qu'on peut encore ajouter sur [linkId] vu de l'île [islandId]. */
    fun room(
        state: GameState,
        linkId: Int,
        islandId: Int,
    ): Int {
        val current = state.bridges[linkId]
        if (current == 0 && Rules.crossing(state, linkId) != null) return 0
        val other = state.level.other(linkId, islandId)
        return minOf(Level.MAX_BRIDGES - current, state.missing(other)).coerceAtLeast(0)
    }

    /** Déduction à partir d'une seule île : celle qu'un joueur fait d'un coup d'œil. */
    private fun local(state: GameState): Hint? {
        val level = state.level
        var best: Hint.Add? = null
        for (island in level.islands) {
            val missing = state.missing(island.id)
            if (missing <= 0) continue
            val links = level.linksOf[island.id]
            val rooms = links.map { room(state, it, island.id) }
            val total = rooms.sum()
            val open = rooms.count { it > 0 }
            for ((i, linkId) in links.withIndex()) {
                val forced = missing - (total - rooms[i])
                if (forced <= 0) continue
                val reason =
                    when {
                        open == 1 -> HintReason.ONLY_WAY
                        total == missing -> HintReason.ALL_NEEDED
                        else -> HintReason.AT_LEAST_ONE
                    }
                val hint = Hint.Add(linkId, island.id, reason)
                if (best == null || reason.ordinal < best.reason.ordinal) best = hint
            }
        }
        return best
    }
}
