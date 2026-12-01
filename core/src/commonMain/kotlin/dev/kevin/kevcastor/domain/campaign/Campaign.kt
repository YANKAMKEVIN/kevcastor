package dev.kevin.kevcastor.domain.campaign

import dev.kevin.kevcastor.domain.generator.GenParams
import dev.kevin.kevcastor.domain.generator.LevelGenerator
import dev.kevin.kevcastor.domain.model.Island
import dev.kevin.kevcastor.domain.model.Level

/** Une nouveauté de la rivière, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    /** Étangs plus grands. */
    BIG_POND(11),

    /** Îles gourmandes : des 5, des 6 et plus. */
    HUNGRY_ISLANDS(21),

    /** Étangs où une déduction en chaîne est nécessaire. */
    DEEP_WATER(41),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson {
    /** Glisser d'une île à sa voisine pose un pont. */
    DRAG,

    /** Refaire le geste double le pont. */
    DOUBLE,

    /** Chaque île veut exactement son nombre ; toutes doivent se rejoindre. */
    COUNT,

    /** Deux ponts ne se croisent pas. */
    CROSSING,
}

/**
 * La rivière : 60 niveaux en 6 étangs de 10. Les quatre premiers sont faits main (ils apprennent les
 * règles), les autres sortent du générateur avec une graine fixe par niveau. Tous ont une solution et
 * une seule. Après le niveau 60, la rivière continue sans fin : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        HANDMADE.getOrNull(number - 1)?.let { return it }
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Étang (0..5) du niveau ; au-delà de la rivière, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque étang. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = SEED_BASE + number * SEED_STEP

    /** Paramètres du générateur : l'étang grandit d'étape en étape, avec un répit après chaque niveau corsé. */
    fun params(number: Int): GenParams {
        val stage = stage(number)
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val hard = isHard(number) || number > LEVELS
        val base = STAGE_PARAMS[stage]
        return base.copy(
            islands = base.islands + step / GROWTH + if (hard) 2 else 0,
            maxGuesses = base.maxGuesses + if (hard && stage >= DEEP_STAGE) 1 else 0,
            target = target(number),
        )
    }

    /**
     * Difficulté visée : elle monte d'un cran par niveau, bondit sur les niveaux corsés et redescend
     * juste après (le répit), pour une courbe en dents de scie qui grimpe.
     */
    fun target(number: Int): Int {
        val n = number.coerceAtMost(LEVELS)
        val bonus =
            when {
                isHard(number) || number > LEVELS -> HARD_BONUS
                isHard(number - 1) -> -BREATHER
                else -> 0
            }
        return TARGET_START + n * TARGET_SLOPE / TARGET_DIV + bonus
    }

    private const val GROWTH = 3
    private const val TARGET_START = 14
    private const val TARGET_SLOPE = 11
    private const val TARGET_DIV = 10
    private const val HARD_BONUS = 12
    private const val BREATHER = 6
    private const val DEEP_STAGE = 4
    private const val SEED_BASE = 9_000L
    private const val SEED_STEP = 101L

    private val STAGE_PARAMS =
        listOf(
            GenParams(5, 5, islands = 5, doubles = 0.2, loops = 0.15),
            GenParams(6, 7, islands = 8, doubles = 0.3, loops = 0.3),
            GenParams(7, 8, islands = 11, doubles = 0.4, loops = 0.4),
            GenParams(7, 9, islands = 14, doubles = 0.4, loops = 0.45),
            GenParams(8, 10, islands = 18, doubles = 0.45, loops = 0.5, maxGuesses = 1),
            GenParams(9, 11, islands = 23, doubles = 0.5, loops = 0.55, maxGuesses = 2),
        )

    private fun pond(
        width: Int,
        height: Int,
        vararg islands: Triple<Int, Int, Int>,
    ) = Level(width, height, islands.mapIndexed { id, (x, y, need) -> Island(id, x, y, need) })

    /** Niveaux faits main : un pont, un pont double, le compte de chaque île, puis le croisement interdit. */
    private val HANDMADE: List<Level> =
        listOf(
            pond(5, 5, Triple(1, 2, 1), Triple(3, 2, 1)),
            pond(5, 5, Triple(1, 2, 2), Triple(3, 2, 2)),
            pond(5, 5, Triple(1, 1, 2), Triple(3, 1, 3), Triple(3, 3, 1)),
            pond(5, 5, Triple(0, 2, 1), Triple(4, 2, 3), Triple(2, 0, 2), Triple(2, 4, 1), Triple(4, 0, 3), Triple(4, 4, 2)),
        )
}
