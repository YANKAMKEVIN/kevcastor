package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.campaign.Daily
import dev.kevin.kevcastor.domain.campaign.Feature
import dev.kevin.kevcastor.domain.campaign.Lesson
import dev.kevin.kevcastor.domain.generator.Difficulty
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class CampaignTest {
    private val levels: List<Level> by lazy { (1..Campaign.LEVELS).map(Campaign::level) }

    @Test
    fun `les soixante niveaux ont une solution et une seule`() {
        for ((index, level) in levels.withIndex()) {
            val number = index + 1
            assertTrue(Solver.solve(level).isUnique, "niveau $number")
            assertTrue(level.width in 5..9 && level.height in 5..11, "niveau $number : ${level.width}x${level.height}")
            assertTrue(level.islands.all { it.need in 1..8 }, "niveau $number")
        }
    }

    @Test
    fun `la riviere est figee`() {
        // Empreinte des 60 niveaux : si le générateur change, ce test oblige à le voir et à rejouer la rivière.
        var print = 17L
        for (level in levels) {
            for (island in level.islands) print = (print * 31 + island.x * 100 + island.y * 10 + island.need) % 1_000_000_007L
            print = (print * 31 + level.width * 100 + level.height) % 1_000_000_007L
        }
        assertEquals(FINGERPRINT, print)
    }

    @Test
    fun `la riviere se genere vite`() {
        val start = TimeSource.Monotonic.markNow()
        for (number in 1..Campaign.LEVELS) Campaign.level(number)
        Daily.level(20_800)
        // Moins d'une demi-seconde par niveau en moyenne, même sur une machine de test chargée.
        assertTrue(start.elapsedNow().inWholeMilliseconds < 30_000)
    }

    @Test
    fun `le premier niveau se gagne en un geste`() {
        val level = Campaign.level(1)
        assertEquals(2, level.islands.size)
        assertEquals(Lesson.DRAG, Campaign.lesson(1))
        assertEquals(listOf(1), Solver.solve(level).first)
    }

    @Test
    fun `chaque lecon arrive une fois dans l'ordre`() {
        assertEquals(listOf(Lesson.DRAG, Lesson.DOUBLE, Lesson.COUNT, Lesson.CROSSING, null), (1..5).map(Campaign::lesson))
        assertEquals(listOf(2), Solver.solve(Campaign.level(2)).first)
        // Le niveau du croisement a bien deux liaisons qui se croisent.
        assertTrue(Campaign.level(4).crossings.any { it.isNotEmpty() })
    }

    @Test
    fun `la difficulte monte d'etang en etang`() {
        val byStage =
            (0 until Campaign.STAGES).map { stage ->
                levels.subList(stage * Campaign.STAGE, (stage + 1) * Campaign.STAGE).map(Difficulty::score).average()
            }
        for (i in 1 until byStage.size) assertTrue(byStage[i] > byStage[i - 1], "étangs ${i - 1} et $i : $byStage")
        assertTrue(levels.last().islands.size > 3 * levels[4].islands.size)
    }

    @Test
    fun `les niveaux corses sont plus durs que leur voisin`() {
        val hard = (1..Campaign.LEVELS).filter(Campaign::isHard)
        assertEquals(11, hard.size)
        for (number in hard) {
            val score = Difficulty.score(levels[number - 1])
            assertTrue(score > Difficulty.score(levels[number - 2]), "niveau $number")
            if (number < Campaign.LEVELS) assertTrue(score > Difficulty.score(levels[number]), "niveau $number")
        }
        assertTrue(Campaign.target(15) > Campaign.target(14))
        assertTrue(Campaign.target(16) < Campaign.target(14))
    }

    @Test
    fun `les nouveautes apparaissent au niveau annonce`() {
        assertTrue(levels.take(Feature.BIG_POND.level - 1).all { it.width * it.height <= 25 })
        assertTrue(levels[Feature.BIG_POND.level - 1].width * levels[Feature.BIG_POND.level - 1].height > 25)
        assertTrue(levels.drop(Feature.HUNGRY_ISLANDS.level - 1).take(Campaign.STAGE).any { l -> l.islands.any { it.need >= 6 } })
        assertTrue(levels.drop(Feature.DEEP_WATER.level - 1).any { Solver.solve(it).guesses > 0 })
        assertEquals(Feature.HUNGRY_ISLANDS, Campaign.unlockedAt(21))
        assertNull(Campaign.unlockedAt(22))
    }

    @Test
    fun `etangs coffres et niveaux corses`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(0, Campaign.stage(10))
        assertEquals(1, Campaign.stage(11))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(75))
        assertFalse(Campaign.isHard(5))
        assertTrue(Campaign.isHard(10))
        assertTrue(Campaign.isHard(15))
        assertFalse(Campaign.isHard(16))
        assertEquals(9, Campaign.toNextChest(1))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(1, Campaign.chests(10))
        assertEquals(6, Campaign.chests(200))
        assertEquals(Campaign.seed(7), Campaign.seed(7))
    }

    @Test
    fun `la riviere continue apres le dernier niveau`() {
        for (number in listOf(61, 62, 100)) {
            val level = Campaign.level(number)
            assertTrue(Solver.solve(level).isUnique, "niveau $number")
            assertTrue(level.width <= 9 && level.height <= 11)
        }
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `l'etang du jour est le meme pour tous et unique chaque jour`() {
        assertEquals(Daily.level(20_800), Daily.level(20_800))
        val month = (20_800L until 20_830L).map(Daily::level)
        for ((i, level) in month.withIndex()) {
            assertTrue(Solver.solve(level).isUnique, "jour ${20_800 + i}")
            assertEquals(Rules.initial(level).totalBridges, 0)
        }
        assertTrue(month.toSet().size == month.size)
    }

    @Test
    fun `la serie avance d'un jour sur l'autre et tombe apres un jour saute`() {
        assertEquals(1, Daily.nextStreak(100, -1, 0))
        assertEquals(4, Daily.nextStreak(100, 99, 3))
        assertEquals(3, Daily.nextStreak(100, 100, 3))
        assertEquals(1, Daily.nextStreak(100, 97, 3))
        assertEquals(3, Daily.liveStreak(100, 99, 3))
        assertEquals(3, Daily.liveStreak(100, 100, 3))
        assertEquals(0, Daily.liveStreak(101, 99, 3))
    }

    private companion object {
        const val FINGERPRINT = 959_188_406L
    }
}
