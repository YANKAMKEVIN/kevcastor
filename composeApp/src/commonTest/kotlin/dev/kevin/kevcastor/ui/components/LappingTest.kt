package dev.kevin.kevcastor.ui.components

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Le clapotis de l'ouverture : il bouge, reste borné, ne saute jamais et finit exactement au repos. */
class LappingTest {
    private val frames = (0..Lapping.LAP_MS step FRAME_MS).map { it.toFloat() }

    @Test
    fun `les planches sont immobiles avant et apres le clapotis`() {
        assertEquals(0f, Lapping.bob(0f))
        assertEquals(0f, Lapping.bob(Lapping.LAP_MS.toFloat()))
        assertEquals(0f, Lapping.bob(Lapping.LAP_MS * 3f))
    }

    @Test
    fun `les planches tanguent pendant le clapotis sans depasser leur amplitude`() {
        val bobs = frames.map { Lapping.bob(it) }
        assertTrue(bobs.maxOf { abs(it) } > Lapping.BOB_DP / 2, "les planches ne tanguent pas")
        assertTrue(bobs.all { abs(it) <= Lapping.BOB_DP }, "tangage trop fort")
    }

    @Test
    fun `le tangage s'amortit`() {
        val third = Lapping.LAP_MS / 3
        val early = frames.filter { it < third }.maxOf { abs(Lapping.bob(it)) }
        val late = frames.filter { it > 2 * third }.maxOf { abs(Lapping.bob(it)) }
        assertTrue(late < early / 2, "le dernier tiers bouge encore autant : $late contre $early")
    }

    @Test
    fun `l'eau se pose ridee et immobile`() {
        val end = Lapping.LAP_MS.toFloat()
        assertEquals(1f, Lapping.swell(0f), TOLERANCE)
        assertEquals(Lapping.REST_SWELL, Lapping.swell(end))
        assertEquals(Lapping.REST_SWELL, Lapping.swell(end * 2))
        assertEquals(Lapping.DRIFT, Lapping.phase(end))
        assertEquals(Lapping.DRIFT, Lapping.phase(end * 2))
        assertEquals(0f, Lapping.phase(0f))
    }

    @Test
    fun `aucun saut d'une image a l'autre`() {
        frames.zipWithNext().forEach { (a, b) ->
            assertTrue(abs(Lapping.bob(b) - Lapping.bob(a)) < MAX_BOB_STEP, "tangage : saut à $b ms")
            assertTrue(abs(Lapping.swell(b) - Lapping.swell(a)) < MAX_SWELL_STEP, "houle : saut à $b ms")
            assertTrue(Lapping.phase(b) >= Lapping.phase(a), "les vagues reculent à $b ms")
            assertTrue(Lapping.phase(b) - Lapping.phase(a) < MAX_PHASE_STEP, "vagues : saut à $b ms")
        }
    }

    private companion object {
        const val FRAME_MS = 16
        const val MAX_BOB_STEP = 0.4f
        const val MAX_SWELL_STEP = 0.05f
        const val MAX_PHASE_STEP = 0.05f
        const val TOLERANCE = 1e-4f
    }
}
