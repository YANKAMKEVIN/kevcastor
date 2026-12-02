package dev.kevin.kevcastor.game

import dev.kevin.kevcastor.FakeProgressRepository
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.campaign.Daily
import dev.kevin.kevcastor.domain.campaign.Feature
import dev.kevin.kevcastor.domain.campaign.Lesson
import dev.kevin.kevcastor.domain.model.DailyProgress
import dev.kevin.kevcastor.domain.model.Fault
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.Progress
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.session.Hint
import dev.kevin.kevcastor.domain.session.SavedRun
import dev.kevin.kevcastor.domain.solver.Solver
import dev.kevin.kevcastor.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcastor.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevcastor.domain.usecase.RecordWinUseCase
import dev.kevin.kevcastor.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevcastor.domain.usecase.SaveRunUseCase
import dev.kevin.kevcastor.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun build(step: Int) = log.add("build$step").let { }

    override fun remove() = log.add("remove").let { }

    override fun complete(step: Int) = log.add("complete$step").let { }

    override fun blocked() = log.add("blocked").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }
}

/** Les gestes qui mènent à la seule solution : chaque liaison touchée autant de fois que de ponts. */
private fun Level.solutionMoves(): List<Int> = Solver.solve(this).first!!.flatMapIndexed { id, n -> List(n) { id } }

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.links(
        c: GameController,
        vararg ids: Int,
    ) {
        ids.forEach { c.onEvent(GameEvent.LinkTapped(it)) }
        settle()
    }

    private fun at(number: Int) = FakeProgressRepository(Progress(level = number, stars = List(number - 1) { 3 }))

    @Test
    fun `le premier niveau montre le geste et se gagne en un glisser`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.DRAG, c.state.value.lesson)
            assertEquals(Pointer(0, 1), c.state.value.pointAt)
            assertEquals(Feature.BIG_POND, c.state.value.upcoming)
            assertEquals(0, c.state.value.done)
            assertEquals(2, c.state.value.total)
            c.onEvent(GameEvent.Bridge(0, 1))
            settle()
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(1, won.bridges)
            assertTrue(won.clean)
            assertEquals(2, c.state.value.done)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("build1", "complete1", "complete2", "win"), feedback.log)
            // Plus rien ne bouge sous la fenêtre.
            c.onEvent(GameEvent.RestartClicked)
            c.onEvent(GameEvent.UndoClicked)
            c.onEvent(GameEvent.HintClicked)
            settle()
            assertEquals(Status.WON, c.state.value.game.status)
        }

    @Test
    fun `un pont qui croise est refuse et montre le pont en cause`() =
        runTest {
            val c = controller(GameMode.Route(4), at(4))
            assertEquals(Lesson.CROSSING, c.state.value.lesson)
            links(c, 0)
            links(c, 3)
            assertEquals(BlockedMove(3, 0, 1), c.state.value.blocked)
            c.onEvent(GameEvent.Bridge(3, 2))
            settle()
            assertEquals(
                2,
                c.state.value.blocked
                    ?.stamp,
            )
            assertEquals(listOf("build1", "complete1", "blocked", "blocked"), feedback.log)
            // Glisser entre deux îles qui ne se voient pas ne fait rien.
            c.onEvent(GameEvent.Bridge(0, 5))
            settle()
            assertEquals(1, c.state.value.game.totalBridges)
            links(c, 2)
            assertNull(c.state.value.blocked)
        }

    @Test
    fun `pendant le tutoriel la main montre aussi le pont a retirer`() =
        runTest {
            val c = controller(GameMode.Route(4), at(4))
            links(c, 3)
            assertEquals(Pointer(2, 3), c.state.value.pointAt)
        }

    @Test
    fun `chaque geste est sauvegarde et la partie reprend`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            links(c, 0)
            assertEquals(SavedRun(listOf(0)), repo.progress.value.run)
            val again = controller(GameMode.Route(3), repo)
            assertEquals(1, again.state.value.game.bridges[0])
            assertTrue(again.state.value.canUndo)
            assertEquals(1f, again.scene.link(0, currentTime).progress)
        }

    @Test
    fun `la partie en cours d'un autre niveau n'est pas reprise`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3), run = SavedRun(listOf(0))))
            val c = controller(GameMode.Route(2), repo)
            assertEquals(0, c.state.value.game.totalBridges)
            assertFalse(c.state.value.canUndo)
        }

    @Test
    fun `une ile surchargee est expliquee sous le plateau puis annulee`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            links(c, 1, 1)
            assertEquals(listOf<Fault>(Fault.TooMany(2)), c.state.value.faults)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(emptyList(), c.state.value.faults)
            assertEquals("undo", feedback.log.last())
            assertEquals(SavedRun(listOf(1), undos = 1), repo.progress.value.run)
            links(c, 0, 0)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertFalse(won.clean)
        }

    @Test
    fun `l'indice explique sans jouer et coute une etoile`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            c.onEvent(GameEvent.HintClicked)
            settle()
            assertIs<Hint.Add>(c.state.value.hint)
            assertEquals(0, c.state.value.game.totalBridges)
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.HintClicked)
            settle()
            links(c, 0)
            assertNull(c.state.value.hint)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.hints,
            )
            links(c, 0, 1)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(2, won.stars)
            assertEquals(2, won.hints)
            assertEquals(listOf(3, 3, 2), repo.progress.value.stars)
        }

    @Test
    fun `recommencer efface les ponts et la partie sauvegardee`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            links(c, 0, 1)
            c.onEvent(GameEvent.RestartClicked)
            settle()
            assertEquals(0, c.state.value.game.totalBridges)
            assertNull(repo.progress.value.run)
            assertFalse(c.state.value.canUndo)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertFalse("undo" in feedback.log)
        }

    @Test
    fun `la pause s'ouvre et se referme sans toucher au plateau`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            links(c, 0)
            assertEquals(0, c.state.value.game.totalBridges)
            c.onEvent(GameEvent.HintClicked)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et annonce la nouveaute`() =
        runTest {
            val repo = at(10)
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.pointAt)
            links(c, *c.level.solutionMoves().toIntArray())
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.BIG_POND, won.unlocks)
            assertEquals(11, repo.progress.value.level)
            assertTrue(won.title in 0 until GameController.VICTORY_TITLES)
        }

    @Test
    fun `apres la riviere il n'y a plus de coffre ni de nouveaute`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 70, stars = List(69) { 1 }))
            val c = controller(GameMode.Route(70), repo)
            assertNull(c.state.value.upcoming)
            links(c, *c.level.solutionMoves().toIntArray())
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
            assertNull(won.unlocks)
        }

    @Test
    fun `l'etang du jour garde sa partie et fait avancer la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(lastWin = day - 1, streak = 2, bestStreak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val moves = Daily.level(day).solutionMoves()
            links(c, moves.first())
            assertEquals(day, repo.progress.value.daily.runDay)
            assertEquals(SavedRun(listOf(moves.first())), repo.progress.value.daily.run)
            val again = controller(GameMode.Daily(day), repo)
            assertTrue(again.state.value.canUndo)
            links(again, *moves.drop(1).toIntArray())
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(3, repo.progress.value.daily.streak)
            assertNull(repo.progress.value.daily.run)
            assertEquals(1, repo.progress.value.level)
            // La partie d'hier n'est pas reprise aujourd'hui.
            val stale = FakeProgressRepository(Progress(daily = DailyProgress(runDay = day - 1, run = SavedRun(listOf(moves.first())))))
            assertFalse(controller(GameMode.Daily(day), stale).state.value.canUndo)
        }

    @Test
    fun `la victoire attend la fin des animations et laisse voir la grille resolue`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.Bridge(1, 0))
            advanceTimeBy(100)
            assertEquals(Status.WON, c.state.value.game.status)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(listOf("build1"), feedback.log)
            assertTrue(c.scene.isAnimating(currentTime))
            advanceTimeBy(c.scene.settleAt - currentTime)
            // Vague finie : la grille résolue reste seule à l'écran un moment.
            assertFalse(c.scene.isAnimating(currentTime))
            advanceTimeBy(Timing().solvedHoldMs - 1)
            assertEquals(Overlay.None, c.state.value.overlay)
            advanceTimeBy(2)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals("win", feedback.log.last())
        }

    @Test
    fun `annuler anime le pont qui disparait`() =
        runTest {
            val c = controller(GameMode.Route(3), at(3), Timing())
            links(c, 0)
            c.onEvent(GameEvent.UndoClicked)
            runCurrent()
            val pose = c.scene.link(0, currentTime + 10)
            assertEquals(1, pose.from)
            assertEquals(0, pose.to)
            assertTrue(pose.progress < 1f)
        }

    @Test
    fun `retirer un pont joue le son du retrait`() =
        runTest {
            val c = controller(GameMode.Route(3), at(3))
            links(c, 1, 1, 1)
            assertEquals(listOf("build1", "complete1", "build2", "remove"), feedback.log)
            assertTrue(Campaign.level(3).links.size == 2)
        }
}
