package dev.kevin.kevcastor.outils

import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.campaign.Daily
import dev.kevin.kevcastor.domain.generator.Difficulty
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.solver.Solver
import kotlin.test.Test

/**
 * Outil de réglage, pas un test : avec `KEV_GRAINES=1`, il génère la rivière et quelques étangs du
 * jour, et imprime pour chacun taille, îles, liaisons, boucles, paris, difficulté et durée. Sert à
 * régler `Campaign.params`, `Campaign.seed` et vérifier
 * l'empreinte `CampaignTest.FINGERPRINT` après tout changement de génération.
 *
 * KEV_GRAINES=1 CI=1 ./gradlew --no-daemon :core:jvmTest --tests '*ChoisirGraines*'
 * puis lire core/build/test-results/jvmTest/TEST-dev.kevin.kevcastor.outils.ChoisirGraines.xml
 */
class ChoisirGraines {
    @Test
    fun explorer() {
        if (System.getenv("KEV_GRAINES") == null) return
        for (number in 1..Campaign.LEVELS + 2) describe("niveau $number", Campaign.seed(number)) { Campaign.level(number) }
        for (day in 20_000L..20_013L) describe("jour $day", day) { Daily.level(day) }
    }

    private fun describe(
        name: String,
        seed: Long,
        make: () -> Level,
    ) {
        val start = System.nanoTime()
        val level = make()
        val ms = (System.nanoTime() - start) / NANOS
        val solution = Solver.solve(level)
        val used = solution.first?.count { it > 0 } ?: 0
        println(
            "$name graine $seed ${level.width}x${level.height} îles ${level.islands.size} liaisons ${level.links.size} " +
                "boucles ${used - level.islands.size + 1} paris ${solution.guesses} unique ${solution.isUnique} " +
                "difficulté ${Difficulty.score(level)} max ${level.islands.maxOf { it.need }} ${ms}ms",
        )
    }

    private companion object {
        const val NANOS = 1_000_000
    }
}
