package dev.kevin.kevcastor.domain

import dev.kevin.kevcastor.CROSS
import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.SQUARE
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.rules.Rules
import dev.kevin.kevcastor.domain.session.Hint
import dev.kevin.kevcastor.domain.session.HintReason
import dev.kevin.kevcastor.domain.session.Hints
import dev.kevin.kevcastor.play
import dev.kevin.kevcastor.pond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HintsTest {
    @Test
    fun `une ile qui n'a qu'une voisine le dit`() {
        assertEquals(Hint.Add(0, 0, HintReason.ONLY_WAY), Hints.hintFor(Rules.initial(LINE)))
    }

    @Test
    fun `une ile qui a besoin de tout le dit`() {
        val full = pond(3, 3, Triple(0, 0, 4), Triple(2, 0, 4), Triple(0, 2, 4), Triple(2, 2, 4))
        assertEquals(Hint.Add(0, 0, HintReason.ALL_NEEDED), Hints.hintFor(Rules.initial(full)))
    }

    @Test
    fun `une ile qui doit au moins un pont de chaque cote le dit`() {
        assertEquals(Hint.Add(0, 0, HintReason.AT_LEAST_ONE), Hints.hintFor(Rules.initial(SQUARE)))
    }

    @Test
    fun `sans deduction simple l'indice suit la solution`() {
        val hint = assertIs<Hint.Add>(Hints.hintFor(Rules.initial(SQUARE).play(0, 1, 2, 3)))
        assertEquals(HintReason.CHAIN, hint.reason)
    }

    @Test
    fun `une ile surchargee est montree en premier`() {
        assertEquals(Hint.Remove(0, 0), Hints.hintFor(Rules.initial(LINE).play(0, 0)))
    }

    @Test
    fun `un pont hors de la solution est montre`() {
        // Niveau 4 : le pont vertical du milieu (liaison 3) barre le chemin de la seule solution.
        val state = Rules.initial(Campaign.level(4)).play(3)
        assertEquals(Hint.Remove(3, null), Hints.hintFor(state))
    }

    @Test
    fun `pas d'indice sur un etang fini ou trop long a chercher`() {
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(LINE).play(0, 1, 1)))
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(SQUARE), budget = 1))
    }

    @Test
    fun `la place restante tient compte des croisements et des voisines`() {
        val state = Rules.initial(CROSS).play(0)
        assertEquals(0, Hints.room(state, 1, 2))
        assertEquals(0, Hints.room(state, 0, 0))
        assertEquals(2, Hints.room(Rules.initial(LINE), 1, 1))
    }
}
