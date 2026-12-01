package dev.kevin.kevcastor.outils

import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.generator.LevelGenerator
import dev.kevin.kevcastor.domain.solver.Solver
import kotlin.test.Test

class ChoisirGraines {
    @Test
    fun `explore`() {
        if (System.getenv("KEV_GRAINES") == null) return
        for (number in 5..62) {
            val t = System.nanoTime()
            val level = LevelGenerator.generate(Campaign.params(number), Campaign.seed(number))
            val ms = (System.nanoTime() - t) / 1_000_000
            val s = Solver.solve(level)
            println("niveau $number ${level.width}x${level.height} îles ${level.islands.size} liens ${level.links.size} paris ${s.guesses} unique ${s.isUnique} ${ms}ms max ${level.islands.maxOf { it.need }}")
        }
    }
}
