package dev.kevin.kevcastor.domain.generator

import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.solver.Bounds
import dev.kevin.kevcastor.domain.solver.Solver

/**
 * Mesure de difficulté d'un étang, pour régler la courbe de la rivière : taille, liaisons en trop
 * (les fausses pistes), longueur de la chaîne de déductions, ce qui reste ouvert après la déduction
 * simple, et paris nécessaires au solveur.
 */
object Difficulty {
    private const val DECOY = 2
    private const val PASS = 3
    private const val OPEN = 2
    private const val GUESS = 12

    fun score(level: Level): Int {
        val bounds = Bounds(level)
        bounds.propagate()
        val decoys = level.links.size - (level.islands.size - 1)
        val guesses = Solver.solve(level).guesses
        return level.islands.size + DECOY * decoys + PASS * bounds.passes + OPEN * bounds.open + GUESS * guesses
    }
}
