package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.CROSS
import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.SQUARE
import dev.kevin.kevcastor.domain.model.Blocker
import dev.kevin.kevcastor.domain.model.MoveResult
import dev.kevin.kevcastor.domain.model.Status
import dev.kevin.kevcastor.domain.session.GameSession
import dev.kevin.kevcastor.domain.session.SavedRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `jouer puis annuler revient en arriere gratuitement`() {
        val session = GameSession(LINE)
        assertFalse(session.canUndo)
        assertNull(session.undo())
        assertIs<MoveResult.Moved>(session.cycle(1))
        assertIs<MoveResult.Moved>(session.cycleBetween(2, 1))
        assertEquals(listOf(1, 1), session.moves)
        assertEquals(1, session.undo())
        assertEquals(1, session.state.bridges[1])
        assertEquals(1, session.undos)
        assertEquals(SavedRun(listOf(1), undos = 1, hints = 0), session.snapshot())
    }

    @Test
    fun `glisser entre deux iles lointaines ne pose rien`() {
        val session = GameSession(LINE)
        assertEquals(MoveResult.Blocked(Blocker.NoLink), session.cycleBetween(0, 2))
        assertTrue(session.moves.isEmpty())
    }

    @Test
    fun `une partie sauvegardee reprend la ou elle en etait`() {
        val session = GameSession(LINE, SavedRun(listOf(0, 1), undos = 2, hints = 1))
        assertEquals(listOf(1, 1), session.state.bridges)
        assertEquals(2, session.undos)
        assertEquals(1, session.hints)
        assertTrue(session.canUndo)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier geste impossible`() {
        val session = GameSession(CROSS, SavedRun(listOf(0, 1, 0)))
        assertEquals(listOf(1, 0), session.state.bridges)
        assertEquals(listOf(0), session.moves)
    }

    @Test
    fun `une partie gagnee ne s'annule plus`() {
        val session = GameSession(LINE)
        listOf(0, 1, 1).forEach { session.cycle(it) }
        assertEquals(Status.WON, session.state.status)
        assertFalse(session.canUndo)
        assertEquals(MoveResult.Ignored, session.cycle(0))
        assertTrue(session.isClean())
    }

    @Test
    fun `recommencer efface tout`() {
        val session = GameSession(LINE, SavedRun(listOf(0), undos = 1, hints = 2))
        session.restart()
        assertEquals(0, session.state.totalBridges)
        assertEquals(SavedRun(), session.snapshot())
        assertFalse(session.canUndo)
    }

    @Test
    fun `les etoiles dependent des indices et la proprete des retraits`() {
        val session = GameSession(LINE)
        assertEquals(3, session.stars())
        session.useHint()
        assertEquals(2, session.stars())
        session.useHint()
        assertEquals(2, session.stars())
        session.useHint()
        assertEquals(1, session.stars())
        val messy = GameSession(LINE)
        listOf(0, 0, 0).forEach { messy.cycle(it) }
        assertFalse(messy.isClean())
        assertEquals(0, messy.undos)
    }

    @Test
    fun `une tres longue partie est compactee`() {
        val session = GameSession(SQUARE)
        repeat(GameSession.MAX_MOVES + 1) { session.cycle(0) }
        // 401 gestes sur la même liaison : 401 modulo 3 = 2 ponts.
        assertEquals(2, session.state.bridges[0])
        assertEquals(listOf(0, 0), session.moves)
        assertTrue(session.undos >= 1)
        assertFalse(session.isClean())
        assertEquals(0, session.undo())
        assertEquals(1, session.state.bridges[0])
    }
}
