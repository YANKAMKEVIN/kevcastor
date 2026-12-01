package dev.kevin.kevcastor.domain.rules

import dev.kevin.kevcastor.domain.model.Blocker
import dev.kevin.kevcastor.domain.model.Fault
import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Status

/**
 * Règles des ponts.
 *  - Un pont relie deux îles voisines en ligne droite ; deux ponts au plus entre deux îles.
 *  - Deux ponts ne se croisent jamais.
 *  - Gagné quand chaque île a exactement son nombre de ponts et que toutes les îles se rejoignent.
 * Un geste sur une liaison fait tourner son compte : 0, 1, 2, puis 0.
 */
object Rules {
    fun initial(level: Level): GameState = evaluate(GameState(level, List(level.links.size) { 0 }, Status.PLAYING))

    /** Le pont déjà posé qui croiserait la liaison [linkId], s'il y en a un. */
    fun crossing(
        state: GameState,
        linkId: Int,
    ): Int? = state.level.crossings[linkId].firstOrNull { state.bridges[it] > 0 }

    /** Geste sur la liaison [linkId] : un pont de plus, ou retour à zéro après deux. */
    fun cycle(
        state: GameState,
        linkId: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING || linkId !in state.bridges.indices) return MoveResult.Ignored
        val before = state.bridges[linkId]
        val after = (before + 1) % (Level.MAX_BRIDGES + 1)
        return set(state, linkId, after)
    }

    /** Pose exactement [count] ponts sur la liaison [linkId]. */
    fun set(
        state: GameState,
        linkId: Int,
        count: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING || linkId !in state.bridges.indices) return MoveResult.Ignored
        val before = state.bridges[linkId]
        if (count == before || count !in 0..Level.MAX_BRIDGES) return MoveResult.Ignored
        if (before == 0) crossing(state, linkId)?.let { return MoveResult.Blocked(Blocker.Crossing(it)) }
        val bridges = state.bridges.toMutableList().also { it[linkId] = count }
        val next = evaluate(state.copy(bridges = bridges))
        val link = state.level.links[linkId]
        val completed = listOf(link.a, link.b).filter { next.missing(it) == 0 }
        return MoveResult.Moved(next, linkId, before, count, completed)
    }

    /** Geste entre deux îles : même effet que sur leur liaison, ou refus si elles ne sont pas voisines. */
    fun cycleBetween(
        state: GameState,
        first: Int,
        second: Int,
    ): MoveResult {
        if (state.status != Status.PLAYING) return MoveResult.Ignored
        val link = state.level.linkBetween(first, second) ?: return MoveResult.Blocked(Blocker.NoLink)
        return cycle(state, link.id)
    }

    fun isSolved(state: GameState): Boolean =
        state.level.islands.all { state.missing(it.id) == 0 } && components(state).size == 1

    /** Groupes d'îles reliées entre elles par les ponts posés. */
    fun components(state: GameState): List<List<Int>> {
        val level = state.level
        val seen = BooleanArray(level.islands.size)
        val groups = ArrayList<List<Int>>()
        for (start in level.islands.indices) {
            if (seen[start]) continue
            val group = ArrayList<Int>()
            val stack = ArrayDeque(listOf(start))
            seen[start] = true
            while (stack.isNotEmpty()) {
                val island = stack.removeLast()
                group += island
                for (linkId in level.linksOf[island]) {
                    val next = level.other(linkId, island)
                    if (state.bridges[linkId] > 0 && !seen[next]) {
                        seen[next] = true
                        stack += next
                    }
                }
            }
            groups += group.sorted()
        }
        return groups
    }

    /** Règles enfreintes dans la position : îles surchargées, groupes complets mais coupés du reste. */
    fun faults(state: GameState): List<Fault> {
        val over =
            state.level.islands
                .filter { state.missing(it.id) < 0 }
                .map { Fault.TooMany(it.id) }
        val groups = components(state)
        val cut =
            if (groups.size <= 1) {
                emptyList()
            } else {
                groups.filter { group -> group.all { state.missing(it) == 0 } }.map { Fault.Isolated(it) }
            }
        return over + cut
    }

    private fun evaluate(state: GameState): GameState =
        state.copy(status = if (isSolved(state)) Status.WON else Status.PLAYING)
}
