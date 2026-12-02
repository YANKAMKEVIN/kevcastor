package dev.kevin.kevcastor.scene

import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val buildMs: Long = 220,
    val removeMs: Long = 160,
    val popMs: Long = 380,
    val bumpMs: Long = 320,
    val waveGapMs: Long = 55,
    /** Grille résolue laissée à l'écran, vague finie, avant la fenêtre de victoire. */
    val solvedHoldMs: Long = 900,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0)
    }
}

/** Où en est une liaison à un instant donné : [shown] ponts dessinés (nombre à virgule pendant l'animation). */
data class LinkPose(
    val from: Int,
    val to: Int,
    /** Avancement de la transition de [from] vers [to] (0..1). */
    val progress: Float,
    /** Avancement du refus « ça croise » (0..1), ou -1. */
    val bump: Float,
)

/** Où en est une île : [pop] est l'avancement du rebond « complète » (0..1), ou -1. */
data class IslandPose(
    val pop: Float,
)

enum class CueKind { BUILD, REMOVE, COMPLETE }

/** Un son à jouer à l'instant [at] ; [step] : premier ou second pont, ou nombre d'îles servies. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les gestes en une chronologie (pont qui
 * se construit, île qui rebondit quand elle est complète, vague finale) que l'écran lit à chaque image.
 * Le joueur peut rejouer pendant une animation : les chronologies se chevauchent sans se gêner.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val from = IntArray(level.links.size)
    private val to = IntArray(level.links.size)
    private val changedAt = LongArray(level.links.size) { PAST }
    private val bumpAt = LongArray(level.links.size) { NEVER }
    private val popAt = LongArray(level.islands.size) { NEVER }

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène dans l'état [state], sans animation (reprise, annulation, nouveau niveau). */
    fun reset(state: GameState) {
        for (id in from.indices) {
            from[id] = state.bridges[id]
            to[id] = state.bridges[id]
        }
        changedAt.fill(PAST)
        bumpAt.fill(NEVER)
        popAt.fill(NEVER)
        settleAt = PAST
    }

    /** Programme l'animation d'un geste réussi à partir de l'instant [now] et renvoie les sons à jouer. */
    fun apply(
        move: MoveResult.Moved,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        val end = change(move.linkId, move.before, move.after, now)
        cues += Cue(now, if (move.after > move.before) CueKind.BUILD else CueKind.REMOVE, move.after)
        val served = level.islands.count { move.state.missing(it.id) == 0 }
        for ((rank, islandId) in move.completed.withIndex()) {
            popAt[islandId] = end
            cues += Cue(end, CueKind.COMPLETE, served - move.completed.size + rank + 1)
            settleAt = maxOf(settleAt, end + timing.popMs)
        }
        return cues
    }

    /** Fait passer la liaison [linkId] de [before] à [after] ponts à partir de [now] ; renvoie l'instant de fin. */
    fun change(
        linkId: Int,
        before: Int,
        after: Int,
        now: Long,
    ): Long {
        from[linkId] = before
        to[linkId] = after
        changedAt[linkId] = now
        val end = now + if (after > before) timing.buildMs else timing.removeMs
        settleAt = maxOf(settleAt, end)
        return end
    }

    /** Vague de victoire : chaque île rebondit l'une après l'autre, de gauche à droite. */
    fun celebrate(now: Long) {
        val ordered = level.islands.sortedBy { it.x + it.y }
        for ((rank, island) in ordered.withIndex()) popAt[island.id] = now + rank * timing.waveGapMs
        settleAt = maxOf(settleAt, now + ordered.size * timing.waveGapMs + timing.popMs)
    }

    /** Refus visible sur la liaison [linkId] (un pont la croise). */
    fun bump(
        linkId: Int,
        now: Long,
    ) {
        bumpAt[linkId] = now
        settleAt = maxOf(settleAt, now + timing.bumpMs)
    }

    fun isAnimating(now: Long): Boolean = now < settleAt

    fun link(
        linkId: Int,
        now: Long,
    ): LinkPose {
        val duration = if (to[linkId] > from[linkId]) timing.buildMs else timing.removeMs
        return LinkPose(
            from = from[linkId],
            to = to[linkId],
            progress = progress(changedAt[linkId], duration, now).let { if (it < 0f) 1f else it },
            bump = progress(bumpAt[linkId], timing.bumpMs, now).let { if (it >= 1f) -1f else it },
        )
    }

    fun island(
        islandId: Int,
        now: Long,
    ): IslandPose = IslandPose(progress(popAt[islandId], timing.popMs, now).let { if (it >= 1f) -1f else it })

    /** Avancement (0..1) d'une animation lancée à [start] ; -1 si elle n'a pas commencé. */
    private fun progress(
        start: Long,
        duration: Long,
        now: Long,
    ): Float =
        when {
            start == NEVER || now < start -> -1f
            duration <= 0 || now >= start + duration -> 1f
            else -> (now - start).toFloat() / duration
        }

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 2
    }
}
