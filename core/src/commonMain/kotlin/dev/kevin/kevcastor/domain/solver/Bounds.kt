package dev.kevin.kevcastor.domain.solver

import dev.kevin.kevcastor.domain.model.Level

/**
 * Bornes du nombre de ponts de chaque liaison ([lo]..[hi]) et leur resserrement par déduction :
 * une île ne peut ni dépasser son nombre ni rester en manque, et un pont posé interdit ceux qui le
 * croiseraient. C'est le raisonnement d'un joueur, sans jamais deviner.
 */
class Bounds(
    private val level: Level,
    val lo: IntArray,
    val hi: IntArray,
) {
    constructor(level: Level) : this(level, IntArray(level.links.size), IntArray(level.links.size) { Level.MAX_BRIDGES })

    fun copy(): Bounds = Bounds(level, lo.copyOf(), hi.copyOf())

    val isFixed: Boolean get() = lo.indices.all { lo[it] == hi[it] }

    /** Tours de déduction faits par le dernier [propagate] : plus il en faut, plus la chaîne est longue. */
    var passes: Int = 0
        private set

    /** Liaisons dont le nombre de ponts n'est pas encore connu. */
    val open: Int get() = lo.indices.count { lo[it] < hi[it] }

    /** Resserre les bornes jusqu'au point fixe. Renvoie faux si la position est contradictoire. */
    fun propagate(): Boolean {
        var changed = true
        passes = 0
        while (changed) {
            changed = false
            passes++
            for (id in lo.indices) {
                if (lo[id] > hi[id]) return false
                if (lo[id] > 0 && closeCrossings(id)) changed = true
            }
            for (island in level.islands) {
                when (tighten(island.id, island.need)) {
                    Step.CONFLICT -> return false
                    Step.CHANGED -> changed = true
                    Step.SAME -> Unit
                }
            }
        }
        return true
    }

    /**
     * Vrai si l'étang ne peut plus être d'un seul tenant : même en posant tous les ponts encore
     * permis, des îles resteraient coupées des autres.
     */
    fun isCut(): Boolean {
        val seen = BooleanArray(level.islands.size)
        val stack = ArrayDeque<Int>()
        stack += 0
        seen[0] = true
        var reached = 1
        while (stack.isNotEmpty()) {
            val island = stack.removeLast()
            for (id in level.linksOf[island]) {
                val next = level.other(id, island)
                if (hi[id] > 0 && !seen[next]) {
                    seen[next] = true
                    reached++
                    stack += next
                }
            }
        }
        return reached < level.islands.size
    }

    private fun closeCrossings(linkId: Int): Boolean {
        var changed = false
        for (other in level.crossings[linkId]) {
            if (hi[other] > 0) {
                hi[other] = 0
                changed = true
            }
        }
        return changed
    }

    private fun tighten(
        islandId: Int,
        need: Int,
    ): Step {
        val links = level.linksOf[islandId]
        val sumLo = links.sumOf { lo[it] }
        val sumHi = links.sumOf { hi[it] }
        if (sumLo > need || sumHi < need) return Step.CONFLICT
        var step = Step.SAME
        for (id in links) {
            val least = need - (sumHi - hi[id])
            val most = need - (sumLo - lo[id])
            if (least > lo[id]) {
                lo[id] = least
                step = Step.CHANGED
            }
            if (most < hi[id]) {
                hi[id] = most
                step = Step.CHANGED
            }
            if (lo[id] > hi[id]) return Step.CONFLICT
        }
        return step
    }

    private enum class Step { SAME, CHANGED, CONFLICT }
}
