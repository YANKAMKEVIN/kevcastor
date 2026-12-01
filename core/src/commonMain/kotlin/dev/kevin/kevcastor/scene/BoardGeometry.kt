package dev.kevin.kevcastor.scene

import dev.kevin.kevcastor.domain.model.Island
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.Link
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau : où tombe chaque île dans un cadre de [width] x [height] (dans l'unité de
 * l'écran), et quelle île ou quelle liaison se trouve sous le doigt. Kotlin pur, testé sans écran.
 */
class BoardGeometry(
    private val level: Level,
    val width: Float,
    val height: Float,
) {
    /** Côté d'une case. L'étang est centré dans le cadre. */
    val cell: Float = min(width / level.width, height / level.height)

    /** Coin haut gauche de l'étang dans le cadre. */
    val left = (width - cell * level.width) / 2
    val top = (height - cell * level.height) / 2

    /** Taille de l'étang dans le cadre. */
    val pondWidth: Float get() = cell * level.width
    val pondHeight: Float get() = cell * level.height

    /** Rayon dessiné d'une île. */
    val islandRadius: Float = cell * ISLAND_RATIO

    /** Rayon de la zone tactile d'une île : plus large que l'île, les îles ne sont jamais collées. */
    val touchRadius: Float = cell * TOUCH_RATIO

    fun center(island: Island): Pt = Pt(left + (island.x + HALF) * cell, top + (island.y + HALF) * cell)

    fun center(islandId: Int): Pt = center(level.islands[islandId])

    /** L'île sous le point, s'il tombe dans sa zone tactile. */
    fun islandAt(
        x: Float,
        y: Float,
    ): Int? =
        level.islands
            .minByOrNull { distance(center(it), x, y) }
            ?.takeIf { distance(center(it), x, y) <= touchRadius }
            ?.id

    /** La liaison la plus proche du point, s'il tombe dans son couloir (entre ses deux îles). */
    fun linkAt(
        x: Float,
        y: Float,
    ): Int? =
        level.links
            .mapNotNull { link -> corridorDistance(link, x, y)?.let { link.id to it } }
            .minByOrNull { it.second }
            ?.first

    /**
     * La voisine visée quand on glisse depuis [from] jusqu'au point : il faut avoir quitté l'île et
     * suivre nettement une direction où une voisine existe.
     */
    fun dragTarget(
        from: Int,
        x: Float,
        y: Float,
    ): Int? {
        val origin = center(from)
        val dx = x - origin.x
        val dy = y - origin.y
        if (hypot(dx, dy) < touchRadius) return null
        val horizontal = abs(dx) >= abs(dy)
        val forward = if (horizontal) dx > 0 else dy > 0
        return level.linksOf[from]
            .map { level.links[it] }
            .firstOrNull { it.horizontal == horizontal && (it.a == from) == forward }
            ?.let { if (it.a == from) it.b else it.a }
    }

    private fun corridorDistance(
        link: Link,
        x: Float,
        y: Float,
    ): Float? {
        val a = center(link.a)
        val b = center(link.b)
        val half = cell * HALF
        return if (link.horizontal) {
            abs(y - a.y).takeIf { it <= half && x > a.x + touchRadius && x < b.x - touchRadius }
        } else {
            abs(x - a.x).takeIf { it <= half && y > a.y + touchRadius && y < b.y - touchRadius }
        }
    }

    private fun distance(
        p: Pt,
        x: Float,
        y: Float,
    ): Float = hypot(p.x - x, p.y - y)

    companion object {
        const val ISLAND_RATIO = 0.4f
        const val TOUCH_RATIO = 0.7f
        private const val HALF = 0.5f

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** Rebond : dépasse légèrement puis revient (apparition d'un pont, île complétée). */
        fun overshoot(t: Float): Float {
            val u = t - 1f
            return 1f + u * u * ((BOUNCE + 1f) * u + BOUNCE)
        }

        private const val BOUNCE = 1.70158f
    }
}
