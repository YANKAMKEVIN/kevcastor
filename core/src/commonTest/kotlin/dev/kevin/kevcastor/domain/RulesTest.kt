package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.CROSS
import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.PAIR
import dev.kevin.kevcastor.SQUARE
import dev.kevin.kevcastor.domain.model.Blocker
import dev.kevin.kevcastor.domain.model.Fault
import dev.kevin.kevcastor.domain.model.Island
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.play
import dev.kevin.kevcastor.pond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    @Test
    fun `les liaisons relient les voisines en ligne droite et se croisent quand il le faut`() {
        assertEquals(1, PAIR.links.size)
        assertEquals(2, CROSS.links.size)
        assertEquals(listOf(listOf(1), listOf(0)), CROSS.crossings)
        assertTrue(CROSS.links[0].horizontal)
        assertEquals(4, SQUARE.links.size)
        assertEquals(listOf(emptyList<Int>(), emptyList(), emptyList(), emptyList()), SQUARE.crossings)
        // Une île au milieu coupe la ligne : 0 ne voit pas 2.
        assertEquals(2, LINE.links.size)
        assertNull(LINE.linkBetween(0, 2))
        assertEquals(1, LINE.linkBetween(2, 1)?.id)
        assertEquals(0, LINE.other(0, 1))
        assertEquals(2, LINE.other(1, 1))
        assertEquals(1, LINE.islandAt(3, 0)?.id)
        assertNull(LINE.islandAt(2, 0))
    }

    @Test
    fun `un niveau mal forme est refuse`() {
        assertFailsWith<IllegalArgumentException> { Level(3, 3, listOf(Island(1, 0, 0, 1))) }
        assertFailsWith<IllegalArgumentException> { Level(3, 3, listOf(Island(0, 3, 0, 1))) }
        assertFailsWith<IllegalArgumentException> { Level(3, 3, listOf(Island(0, 1, 1, 1), Island(1, 1, 1, 2))) }
    }

    @Test
    fun `les niveaux se comparent par leur contenu`() {
        val copy = Level(PAIR.width, PAIR.height, PAIR.islands)
        assertEquals(PAIR, copy)
        assertEquals(PAIR.hashCode(), copy.hashCode())
        assertNotEquals(PAIR, LINE)
        assertNotEquals<Any>(PAIR, "étang")
        assertTrue(PAIR.toString().contains("5 x 5"))
    }

    @Test
    fun `un geste fait tourner la liaison de zero a deux puis zero`() {
        val start = Rules.initial(LINE)
        val one = assertIs<MoveResult.Moved>(Rules.cycle(start, 0))
        assertEquals(0, one.before)
        assertEquals(1, one.after)
        assertEquals(listOf(0), one.completed)
        val two = assertIs<MoveResult.Moved>(Rules.cycle(one.state, 0))
        assertEquals(2, two.after)
        assertEquals(-1, two.state.missing(0))
        val zero = assertIs<MoveResult.Moved>(Rules.cycle(two.state, 0))
        assertEquals(0, zero.after)
        assertEquals(0, zero.state.totalBridges)
    }

    @Test
    fun `la partie est gagnee quand chaque ile a son compte et que tout est relie`() {
        val won = Rules.initial(LINE).play(0, 1, 1)
        assertEquals(Status.WON, won.status)
        assertEquals(6, won.count(1) + won.count(0) + won.count(2))
        assertEquals(MoveResult.Ignored, Rules.cycle(won, 0))
        assertEquals(MoveResult.Ignored, Rules.cycleBetween(won, 0, 1))
        assertEquals(MoveResult.Ignored, Rules.set(won, 0, 0))
    }

    @Test
    fun `un pont qui en croise un autre est refuse`() {
        val state = Rules.initial(CROSS).play(0)
        val blocked = assertIs<MoveResult.Blocked>(Rules.cycle(state, 1))
        assertEquals(Blocker.Crossing(0), blocked.by)
        assertEquals(0, Rules.crossing(state, 1))
        assertNull(Rules.crossing(state, 0))
    }

    @Test
    fun `glisser entre deux iles non voisines ne pose rien`() {
        val state = Rules.initial(LINE)
        assertEquals(MoveResult.Blocked(Blocker.NoLink), Rules.cycleBetween(state, 0, 2))
        assertIs<MoveResult.Moved>(Rules.cycleBetween(state, 1, 0))
    }

    @Test
    fun `les gestes hors du plateau sont ignores`() {
        val state = Rules.initial(PAIR)
        assertEquals(MoveResult.Ignored, Rules.cycle(state, 5))
        assertEquals(MoveResult.Ignored, Rules.set(state, -1, 1))
        assertEquals(MoveResult.Ignored, Rules.set(state, 0, 0))
        assertEquals(MoveResult.Ignored, Rules.set(state, 0, 3))
        assertIs<MoveResult.Moved>(Rules.set(state, 0, 2))
    }

    @Test
    fun `les regles enfreintes sont nommees`() {
        val over = Rules.initial(LINE).play(0, 0)
        assertEquals(listOf<Fault>(Fault.TooMany(0)), Rules.faults(over))
        // Deux paires complètes mais séparées.
        val pairs = pond(3, 3, Triple(0, 0, 1), Triple(2, 0, 1), Triple(0, 2, 1), Triple(2, 2, 1))
        val cut = Rules.initial(pairs).play(0, 3)
        val faults = Rules.faults(cut)
        assertEquals(2, faults.size)
        assertTrue(faults.all { it is Fault.Isolated })
        assertEquals(emptyList(), Rules.faults(Rules.initial(LINE)))
        assertEquals(emptyList(), Rules.faults(Rules.initial(LINE).play(0, 1, 1)))
    }

    @Test
    fun `les groupes suivent les ponts poses`() {
        val state = Rules.initial(LINE).play(1)
        assertEquals(listOf(listOf(0), listOf(1, 2)), Rules.components(state))
    }
}
