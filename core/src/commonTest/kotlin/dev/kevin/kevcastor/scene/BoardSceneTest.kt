package dev.kevin.kevcastor.scene

import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.domain.model.GameState
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    private fun move(
        state: GameState,
        link: Int,
    ) = Rules.cycle(state, link) as MoveResult.Moved

    @Test
    fun `au repos la scene montre l'etat sans animation`() {
        val scene = BoardScene(LINE, timing)
        scene.reset(Rules.initial(LINE))
        assertFalse(scene.isAnimating(0))
        assertEquals(LinkPose(0, 0, 1f, -1f), scene.link(0, 0))
        assertEquals(IslandPose(-1f), scene.island(0, 0))
    }

    @Test
    fun `un pont se construit puis l'ile complete rebondit`() {
        val scene = BoardScene(LINE, timing)
        scene.reset(Rules.initial(LINE))
        val cues = scene.apply(move(Rules.initial(LINE), 0), 1_000)
        assertEquals(listOf(Cue(1_000, CueKind.BUILD, 1), Cue(1_220, CueKind.COMPLETE, 1)), cues)
        assertEquals(LinkPose(0, 1, 0.5f, -1f), scene.link(0, 1_110))
        assertEquals(-1f, scene.island(0, 1_100).pop)
        assertEquals(0.5f, scene.island(0, 1_410).pop)
        assertTrue(scene.isAnimating(1_500))
        assertEquals(1_600, scene.settleAt)
        assertFalse(scene.isAnimating(1_600))
        assertEquals(1f, scene.link(0, 5_000).progress)
    }

    @Test
    fun `retirer un pont joue son propre son`() {
        val scene = BoardScene(LINE, timing)
        val two = move(move(Rules.initial(LINE), 1).state, 1)
        scene.reset(two.state)
        val cues = scene.apply(move(two.state, 1), 0)
        assertEquals(listOf(Cue(0, CueKind.REMOVE, 0)), cues)
        assertEquals(LinkPose(2, 0, 0.5f, -1f), scene.link(1, 80))
    }

    @Test
    fun `un refus fait trembler la liaison`() {
        val scene = BoardScene(LINE, timing)
        scene.reset(Rules.initial(LINE))
        scene.bump(1, 100)
        assertEquals(0.5f, scene.link(1, 260).bump)
        assertEquals(-1f, scene.link(1, 420).bump)
        assertEquals(420, scene.settleAt)
    }

    @Test
    fun `la victoire fait une vague d'ile en ile`() {
        val scene = BoardScene(LINE, timing)
        scene.reset(Rules.initial(LINE))
        scene.celebrate(0)
        assertEquals(0f, scene.island(0, 0).pop)
        assertEquals(-1f, scene.island(2, 0).pop)
        assertTrue(scene.island(2, 2 * timing.waveGapMs).pop >= 0f)
        assertEquals(3 * timing.waveGapMs + timing.popMs, scene.settleAt)
    }

    @Test
    fun `en mode instantane tout est fini tout de suite`() {
        val scene = BoardScene(LINE, Timing.INSTANT)
        scene.reset(Rules.initial(LINE))
        scene.apply(move(Rules.initial(LINE), 0), 10)
        assertEquals(1f, scene.link(0, 10).progress)
        assertFalse(scene.isAnimating(10))
    }
}
