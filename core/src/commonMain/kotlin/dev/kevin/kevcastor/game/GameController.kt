package dev.kevin.kevcastor.game

import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.campaign.Daily
import dev.kevin.kevcastor.domain.campaign.Feature
import dev.kevin.kevcastor.domain.campaign.Lesson
import dev.kevin.kevcastor.domain.model.Blocker
import dev.kevin.kevcastor.domain.model.Level
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.session.GameSession
import dev.kevin.kevcastor.domain.session.Hint
import dev.kevin.kevcastor.domain.session.Hints
import dev.kevin.kevcastor.domain.session.SavedRun
import dev.kevin.kevcastor.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcastor.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevcastor.domain.usecase.RecordWinUseCase
import dev.kevin.kevcastor.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevcastor.domain.usecase.SaveRunUseCase
import dev.kevin.kevcastor.scene.BoardScene
import dev.kevin.kevcastor.scene.Cue
import dev.kevin.kevcastor.scene.CueKind
import dev.kevin.kevcastor.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul du solveur (indices, geste du tutoriel). */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes aux règles, programme la scène
 * animée et les sons, sauvegarde à chaque coup, montre les règles enfreintes et présente la victoire
 * une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var blockedStamp = 0
    private var outcome: Job? = null
    private var analysis: Job? = null

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state) }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state)))
        state = mutable.asStateFlow()
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Bridge -> level.linkBetween(event.from, event.to)?.let { play(it.id) }
            is GameEvent.LinkTapped -> play(event.linkId)
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun play(linkId: Int) {
        if (state.value.overlay != Overlay.None) return
        when (val result = session.cycle(linkId)) {
            is MoveResult.Moved -> {
                sound(scene.apply(result, deps.clock()))
                save()
                mutable.update { snapshot(it).copy(hint = null, blocked = null) }
                if (result.state.status == Status.WON) won() else analyse()
            }
            is MoveResult.Blocked -> {
                val crossing = (result.by as? Blocker.Crossing)?.linkId ?: return
                scene.bump(linkId, deps.clock())
                scene.bump(crossing, deps.clock())
                deps.feedback.blocked()
                mutable.update { it.copy(blocked = BlockedMove(linkId, crossing, ++blockedStamp), hint = null) }
            }
            MoveResult.Ignored -> Unit
        }
    }

    private fun undo() {
        if (state.value.overlay != Overlay.None) return
        val before = session.state
        val linkId = session.undo() ?: return
        scene.change(linkId, before.bridges[linkId], session.state.bridges[linkId], deps.clock())
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(hint = null, blocked = null) }
        analyse()
    }

    private fun restart() {
        if (session.state.status == Status.WON) return
        outcome?.cancel()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, blocked = null) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hints.hintFor(current) }
            if (session.state !== current) return@launch
            mutable.update { it.copy(hint = hint, blocked = null) }
        }
    }

    /** Pendant le tutoriel, cherche en arrière-plan le prochain geste à montrer du doigt. */
    private fun analyse() {
        analysis?.cancel()
        if (session.state.status != Status.PLAYING || lesson() == null) return
        val current = session.state
        analysis =
            scope.launch {
                val hint = withContext(deps.solver) { Hints.hintFor(current) }
                if (session.state !== current) return@launch
                mutable.update { it.copy(pointAt = pointer(hint)) }
            }
    }

    private fun pointer(hint: Hint): Pointer? =
        when (hint) {
            is Hint.Add -> Pointer(hint.islandId, level.other(hint.linkId, hint.islandId))
            is Hint.Remove -> level.links[hint.linkId].let { Pointer(it.a, it.b) }
            Hint.None -> null
        }

    private fun won() {
        val stars = session.stars()
        val seed = (mode as? GameMode.Route)?.number ?: ((mode as GameMode.Daily).day % VICTORY_TITLES).toInt()
        val base =
            Overlay.Won(
                stars = stars,
                title = (seed * TITLE_STEP + stars) % VICTORY_TITLES,
                bridges = session.state.totalBridges,
                hints = session.hints,
                clean = session.isClean(),
                toChest = 0,
                chest = -1,
                unlocks = null,
                streak = 0,
            )
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    base.copy(
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    base.copy(
                        streak =
                            deps
                                .observeProgress()
                                .value.daily.streak,
                    )
                }
            }
        scene.celebrate(scene.settleAt.coerceAtLeast(deps.clock()))
        outcome?.cancel()
        outcome =
            scope.launch {
                // On savoure la grille résolue un instant avant que la fenêtre ne la recouvre.
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0) + deps.timing.solvedHoldMs)
                deps.feedback.win()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun sound(cues: List<Cue>) {
        scope.launch {
            for (cue in cues) {
                delay((cue.at - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_CUE_DELAY))
                when (cue.kind) {
                    CueKind.BUILD -> deps.feedback.build(cue.step)
                    CueKind.REMOVE -> deps.feedback.remove()
                    CueKind.COMPLETE -> deps.feedback.complete(cue.step)
                }
            }
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            faults = Rules.faults(session.state),
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_CUE_DELAY = 5_000L
    }
}
