package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.CROSS
import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.SQUARE
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.generator.Difficulty
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.solver.Bounds
import dev.kevin.kevcastor.domain.solver.Solver
import dev.kevin.kevcastor.play
import dev.kevin.kevcastor.pond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    @Test
    fun `la deduction seule resout la ligne`() {
        val solution = Solver.solve(LINE)
        assertTrue(solution.isUnique)
        assertEquals(listOf(1, 2), solution.first)
        assertEquals(0, solution.guesses)
    }

    @Test
    fun `deux solutions sont reperees`() {
        val solution = Solver.solve(SQUARE)
        assertEquals(2, solution.solutions.size)
        assertFalse(solution.isUnique)
        assertTrue(solution.guesses > 0)
    }

    @Test
    fun `un etang impossible n'a aucune solution`() {
        // La croix : relier les quatre îles demanderait deux ponts qui se croisent.
        val solution = Solver.solve(CROSS)
        assertNull(solution.first)
        assertFalse(solution.isUnique)
        // Trop de ponts réclamés pour une seule voisine.
        assertNull(Solver.solve(pond(5, 1, Triple(0, 0, 3), Triple(4, 0, 3))).first)
    }

    @Test
    fun `une recherche trop longue est coupee`() {
        val solution = Solver.solve(SQUARE, budget = 1)
        assertTrue(solution.exhausted)
        assertFalse(solution.isUnique)
    }

    @Test
    fun `on sait si les ponts poses menent encore a la solution`() {
        val start = Rules.initial(LINE)
        assertTrue(Solver.canComplete(start))
        assertTrue(Solver.canComplete(start.play(1)))
        assertFalse(Solver.canComplete(start.play(0, 0)))
    }

    @Test
    fun `les bornes se resserrent et reperent un etang coupe`() {
        val bounds = Bounds(LINE)
        assertTrue(bounds.propagate())
        assertTrue(bounds.isFixed)
        assertEquals(0, bounds.open)
        assertTrue(bounds.passes >= 1)
        val square = Bounds(SQUARE)
        assertTrue(square.propagate())
        assertFalse(square.isFixed)
        assertEquals(4, square.open)
        assertFalse(square.isCut())
        val split = square.copy()
        split.hi[0] = 0
        split.hi[1] = 0
        assertTrue(split.isCut())
        assertEquals(2, square.hi[0])
    }

    @Test
    fun `des bornes contradictoires sont refusees`() {
        val bounds = Bounds(LINE)
        bounds.lo[0] = 2
        bounds.hi[0] = 1
        assertFalse(bounds.propagate())
        val crossing = Bounds(CROSS)
        crossing.lo[0] = 1
        crossing.lo[1] = 1
        assertFalse(crossing.propagate())
    }

    @Test
    fun `la difficulte grandit avec l'etang`() {
        assertTrue(Difficulty.score(LINE) < Difficulty.score(Campaign.level(4)))
        assertTrue(Difficulty.score(Campaign.level(10)) < Difficulty.score(Campaign.level(60)))
    }
}
