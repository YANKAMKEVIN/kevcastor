package dev.kevin.kevcastor.domain.generator

import dev.kevin.kevcastor.domain.model.Island
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.math.abs

/**
 * Paramètres d'un niveau généré : taille de l'étang, nombre d'îles visé, part de ponts doubles et
 * nombre de paris tolérés pour le résoudre (0 : la déduction pure suffit).
 */
data class GenParams(
    val width: Int,
    val height: Int,
    val islands: Int,
    val doubles: Double = 0.3,
    /** Chance de fermer une boucle entre deux îles déjà alignées (plus de choix, moins d'évidence). */
    val loops: Double = 0.0,
    val maxGuesses: Int = 0,
    val minGuesses: Int = 0,
    /** Difficulté visée (voir [Difficulty]) : parmi les candidats valables, le plus proche l'emporte. 0 : le premier. */
    val target: Int = 0,
)

/**
 * Générateur : fait pousser un réseau de ponts île après île (sans croisement), en déduit le nombre
 * de chaque île, puis ne garde le niveau que si le solveur prouve qu'il a une solution unique.
 * Même graine, même niveau.
 */
object LevelGenerator {
    private const val ATTEMPTS = 400
    private const val CANDIDATES = 24
    private const val GROW_TRIES = 60
    private const val MIN_GAP = 2

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        val rng = Mulberry32(seed)
        val pick = Pick(params)
        var attempts = 0
        while (attempts++ < ATTEMPTS && !pick.done) grow(params, rng)?.let(pick::offer)
        return checkNotNull(pick.result) { "Aucun niveau à solution unique pour $params (graine $seed)" }
    }

    /** Tri des candidats : solution unique exigée, puis le nombre de paris, puis la difficulté visée. */
    private class Pick(
        private val params: GenParams,
    ) {
        private var fallback: Level? = null
        private var best: Level? = null
        private var bestGap = Int.MAX_VALUE
        private var found = 0

        val done: Boolean get() = found >= CANDIDATES || bestGap == 0

        val result: Level? get() = best ?: fallback

        fun offer(level: Level) {
            if (level.islands.size < params.islands - 1) return
            val solution = Solver.solve(level)
            if (!solution.isUnique) return
            if (solution.guesses !in params.minGuesses..params.maxGuesses) {
                if (fallback == null) fallback = level
                return
            }
            found++
            val gap = if (params.target == 0) 0 else abs(Difficulty.score(level) - params.target)
            if (gap < bestGap) {
                best = level
                bestGap = gap
            }
        }
    }

    private class Sketch(
        val width: Int,
        val height: Int,
    ) {
        /** -1 : eau libre ; -2 : pont ; sinon numéro d'île. */
        val cells = IntArray(width * height) { WATER }
        val xs = ArrayList<Int>()
        val ys = ArrayList<Int>()
        val needs = ArrayList<Int>()

        fun at(
            x: Int,
            y: Int,
        ) = cells[y * width + x]

        fun add(
            x: Int,
            y: Int,
        ): Int {
            cells[y * width + x] = xs.size
            xs += x
            ys += y
            needs += 0
            return xs.size - 1
        }

        fun islands(): List<Island> = xs.indices.map { Island(it, xs[it], ys[it], needs[it]) }
    }

    private fun grow(
        params: GenParams,
        rng: Mulberry32,
    ): Level? {
        val sketch = Sketch(params.width, params.height)
        sketch.add(rng.nextInt(params.width), rng.nextInt(params.height))
        var tries = 0
        while (sketch.xs.size < params.islands && tries < GROW_TRIES * params.islands) {
            tries++
            extend(sketch, rng, params.doubles)
        }
        if (sketch.xs.size < 2) return null
        val draft = Level(params.width, params.height, sketch.islands())
        if (params.loops > 0) close(sketch, draft, rng, params)
        return Level(params.width, params.height, sketch.islands())
    }

    /** Ferme des boucles : un pont de plus entre deux îles alignées dont le chemin est encore libre. */
    private fun close(
        sketch: Sketch,
        draft: Level,
        rng: Mulberry32,
        params: GenParams,
    ) {
        for (link in draft.links) {
            val a = draft.islands[link.a]
            val b = draft.islands[link.b]
            val path = if (link.horizontal) (a.x + 1 until b.x).map { it to a.y } else (a.y + 1 until b.y).map { a.x to it }
            if (path.isEmpty() || path.any { (x, y) -> sketch.at(x, y) != WATER }) continue
            if (rng.next() >= params.loops) continue
            for ((x, y) in path) sketch.cells[y * sketch.width + x] = BRIDGE
            val count = if (rng.next() < params.doubles) 2 else 1
            sketch.needs[link.a] += count
            sketch.needs[link.b] += count
        }
    }

    /** Tente de tirer un pont depuis une île au hasard vers une case d'eau libre, et y pose une île. */
    private fun extend(
        sketch: Sketch,
        rng: Mulberry32,
        doubles: Double,
    ) {
        val from = rng.nextInt(sketch.xs.size)
        val (dx, dy) = DIRS[rng.nextInt(DIRS.size)]
        var reach = 0
        var x = sketch.xs[from] + dx
        var y = sketch.ys[from] + dy
        while (x in 0 until sketch.width && y in 0 until sketch.height && sketch.at(x, y) == WATER) {
            reach++
            x += dx
            y += dy
        }
        if (reach < MIN_GAP) return
        val length = MIN_GAP + rng.nextInt(reach - MIN_GAP + 1)
        val tx = sketch.xs[from] + dx * length
        val ty = sketch.ys[from] + dy * length
        if (touchesIsland(sketch, tx, ty, from)) return
        for (step in 1 until length) sketch.cells[(sketch.ys[from] + dy * step) * sketch.width + sketch.xs[from] + dx * step] = BRIDGE
        val to = sketch.add(tx, ty)
        val count = if (rng.next() < doubles) 2 else 1
        sketch.needs[from] += count
        sketch.needs[to] += count
    }

    /** Une île collée à une autre ne laisserait pas la place d'un pont : on l'évite. */
    private fun touchesIsland(
        sketch: Sketch,
        x: Int,
        y: Int,
        except: Int,
    ): Boolean =
        DIRS.any { (dx, dy) ->
            val nx = x + dx
            val ny = y + dy
            nx in 0 until sketch.width && ny in 0 until sketch.height && sketch.at(nx, ny).let { it >= 0 && it != except }
        }

    private const val WATER = -1
    private const val BRIDGE = -2
    private val DIRS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
}
