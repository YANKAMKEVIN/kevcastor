package dev.kevin.kevcastor

import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.Island
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Progress
import dev.kevin.kevcastor.domain.repository.ProgressRepository
import dev.kevin.kevcastor.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Un étang décrit par des triplets (x, y, ponts voulus), numérotés dans l'ordre. */
fun pond(
    width: Int,
    height: Int,
    vararg islands: Triple<Int, Int, Int>,
): Level = Level(width, height, islands.mapIndexed { id, (x, y, need) -> Island(id, x, y, need) })

/** Deux îles qui veulent un pont : la liaison 0. */
val PAIR = pond(5, 5, Triple(1, 2, 1), Triple(3, 2, 1))

/**
 * Une croix : la liaison 0 (horizontale, îles 0-1) croise la liaison 1 (verticale, îles 2-3).
 *   . 2 .
 *   0 . 1
 *   . 3 .
 */
val CROSS = pond(3, 3, Triple(0, 1, 1), Triple(2, 1, 1), Triple(1, 0, 1), Triple(1, 2, 1))

/**
 * Un carré de quatre îles qui veulent 3 ponts : deux solutions (ponts 2,1,2,1 ou 1,2,1,2).
 *   0 . 1
 *   . . .
 *   2 . 3
 */
val SQUARE = pond(3, 3, Triple(0, 0, 3), Triple(2, 0, 3), Triple(0, 2, 3), Triple(2, 2, 3))

/**
 * Une ligne de trois îles : 0 (1 pont) - 1 (3 ponts) - 2 (2 ponts). Solution : 1 puis 2.
 */
val LINE = pond(7, 1, Triple(0, 0, 1), Triple(3, 0, 3), Triple(6, 0, 2))

fun GameState.play(vararg links: Int): GameState = links.fold(this) { s, id -> (Rules.cycle(s, id) as MoveResult.Moved).state }
