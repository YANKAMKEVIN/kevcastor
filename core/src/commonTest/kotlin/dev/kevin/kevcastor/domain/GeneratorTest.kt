package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.domain.generator.Difficulty
import dev.kevin.kevcastor.domain.generator.GenParams
import dev.kevin.kevcastor.domain.generator.LevelGenerator
import dev.kevin.kevcastor.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class GeneratorTest {
    private val params = GenParams(7, 8, islands = 12, doubles = 0.4, loops = 0.4)

    @Test
    fun `meme graine meme etang`() {
        assertEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 42))
        assertNotEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 43))
    }

    @Test
    fun `chaque etang genere a une solution unique et respecte ses parametres`() {
        for (seed in 1L..20L) {
            val level = LevelGenerator.generate(params, seed)
            assertEquals(7, level.width)
            assertEquals(8, level.height)
            assertTrue(level.islands.size >= params.islands - 1, "graine $seed")
            assertTrue(level.islands.all { it.need in 1..8 }, "graine $seed")
            assertTrue(Solver.solve(level).isUnique, "graine $seed")
        }
    }

    @Test
    fun `la difficulte visee choisit parmi les candidats`() {
        val easy = LevelGenerator.generate(params.copy(target = 20), 7)
        val hard = LevelGenerator.generate(params.copy(target = 80), 7)
        assertTrue(Difficulty.score(easy) < Difficulty.score(hard))
    }

    @Test
    fun `un niveau qui exige des paris est garde faute de mieux`() {
        val level = LevelGenerator.generate(params.copy(minGuesses = 5, maxGuesses = 9), 3)
        assertTrue(Solver.solve(level).isUnique)
    }

    @Test
    fun `des parametres impossibles sont signales`() {
        assertFailsWith<IllegalStateException> { LevelGenerator.generate(GenParams(3, 3, islands = 9), 1) }
    }
}
