package dev.kevin.kevcastor.domain.model

/** Une île de l'étang : sa case et le nombre de ponts qu'elle réclame ([need], de 1 à 8). */
data class Island(
    val id: Int,
    val x: Int,
    val y: Int,
    val need: Int,
)

/**
 * Une liaison possible entre deux îles voisines en ligne droite (aucune île entre elles).
 * [a] est toujours l'île la plus en haut ou la plus à gauche.
 */
data class Link(
    val id: Int,
    val a: Int,
    val b: Int,
    val horizontal: Boolean,
)

/**
 * Un niveau : l'étang ([width] x [height]) et ses îles. Les liaisons possibles et celles qui se
 * croisent sont calculées une fois pour toutes.
 */
class Level(
    val width: Int,
    val height: Int,
    val islands: List<Island>,
) {
    val links: List<Link>

    /** Pour chaque île, les liaisons qui la touchent. */
    val linksOf: List<List<Int>>

    /** Pour chaque liaison, celles qu'elle croiserait. */
    val crossings: List<List<Int>>

    init {
        require(islands.withIndex().all { (i, island) -> island.id == i }) { "Les îles sont numérotées dans l'ordre" }
        require(islands.all { it.x in 0 until width && it.y in 0 until height }) { "Île hors de l'étang" }
        require(islands.map { it.x to it.y }.toSet().size == islands.size) { "Deux îles sur la même case" }
        links = buildLinks()
        linksOf = islands.map { island -> links.filter { it.a == island.id || it.b == island.id }.map { it.id } }
        crossings = links.map { link -> links.filter { crosses(link, it) }.map { it.id } }
    }

    fun islandAt(
        x: Int,
        y: Int,
    ): Island? = islands.firstOrNull { it.x == x && it.y == y }

    /** L'île à l'autre bout de la liaison [linkId] vue depuis [islandId]. */
    fun other(
        linkId: Int,
        islandId: Int,
    ): Int = links[linkId].let { if (it.a == islandId) it.b else it.a }

    /** La liaison entre deux îles, si elles sont voisines. */
    fun linkBetween(
        first: Int,
        second: Int,
    ): Link? = links.firstOrNull { (it.a == first && it.b == second) || (it.a == second && it.b == first) }

    private fun buildLinks(): List<Link> {
        val found = ArrayList<Link>()
        for (island in islands) {
            neighbour(island, 1, 0)?.let { found += Link(found.size, island.id, it.id, horizontal = true) }
            neighbour(island, 0, 1)?.let { found += Link(found.size, island.id, it.id, horizontal = false) }
        }
        return found
    }

    private fun neighbour(
        from: Island,
        dx: Int,
        dy: Int,
    ): Island? {
        var x = from.x + dx
        var y = from.y + dy
        while (x < width && y < height) {
            islandAt(x, y)?.let { return it }
            x += dx
            y += dy
        }
        return null
    }

    private fun crosses(
        first: Link,
        second: Link,
    ): Boolean {
        if (first.horizontal == second.horizontal) return false
        val h = if (first.horizontal) first else second
        val v = if (first.horizontal) second else first
        val y = islands[h.a].y
        val x = islands[v.a].x
        return x > islands[h.a].x && x < islands[h.b].x && y > islands[v.a].y && y < islands[v.b].y
    }

    override fun equals(other: Any?): Boolean =
        other is Level && width == other.width && height == other.height && islands == other.islands

    override fun hashCode(): Int = (width * PRIME + height) * PRIME + islands.hashCode()

    override fun toString(): String = "Level($width x $height, $islands)"

    companion object {
        const val MAX_BRIDGES = 2
        private const val PRIME = 31
    }
}
