package dev.kevin.kevcastor.scene

import dev.kevin.kevcastor.CROSS
import dev.kevin.kevcastor.LINE
import dev.kevin.kevcastor.domain.campaign.Campaign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    // LINE : 7 x 1 cases dans un cadre de 700 x 300 → cases de 100, étang centré verticalement.
    private val geo = BoardGeometry(LINE, 700f, 300f)

    @Test
    fun `les iles tombent au centre de leur case`() {
        assertEquals(100f, geo.cell)
        assertEquals(Pt(50f, 150f), geo.center(0))
        assertEquals(Pt(350f, 150f), geo.center(LINE.islands[1]))
        assertEquals(40f, geo.islandRadius)
        assertEquals(70f, geo.touchRadius)
        assertEquals(0f, geo.left)
        assertEquals(100f, geo.top)
        assertEquals(700f, geo.pondWidth)
        assertEquals(100f, geo.pondHeight)
    }

    @Test
    fun `le doigt trouve l'ile la plus proche dans sa zone`() {
        assertEquals(0, geo.islandAt(60f, 160f))
        assertEquals(1, geo.islandAt(400f, 120f))
        assertNull(geo.islandAt(200f, 150f))
        assertNull(geo.islandAt(50f, 280f))
    }

    @Test
    fun `le doigt trouve la liaison dans son couloir`() {
        assertEquals(0, geo.linkAt(200f, 160f))
        assertEquals(1, geo.linkAt(500f, 110f))
        assertNull(geo.linkAt(60f, 150f))
        assertNull(geo.linkAt(200f, 290f))
        val cross = BoardGeometry(CROSS, 300f, 300f)
        // Au centre de la croix, les deux couloirs se recouvrent : la liaison la plus proche gagne.
        assertEquals(0, cross.linkAt(148f, 150f))
        assertEquals(1, cross.linkAt(150f, 140f))
    }

    @Test
    fun `glisser vise la voisine dans la bonne direction`() {
        assertEquals(1, geo.dragTarget(0, 200f, 160f))
        assertEquals(0, geo.dragTarget(1, 200f, 140f))
        assertEquals(2, geo.dragTarget(1, 480f, 150f))
        // Trop près de l'île de départ, ou dans une direction sans voisine.
        assertNull(geo.dragTarget(0, 90f, 150f))
        assertNull(geo.dragTarget(0, 60f, 290f))
        val cross = BoardGeometry(CROSS, 300f, 300f)
        assertEquals(3, cross.dragTarget(2, 150f, 250f))
        assertEquals(2, cross.dragTarget(3, 160f, 40f))
    }

    @Test
    fun `les iles restent faciles a toucher sur un telephone`() {
        // Plateau de 328 x 420 dp (écran de 360 dp moins les marges) : 44 dp de zone tactile au moins.
        for (number in 1..Campaign.LEVELS) {
            val g = BoardGeometry(Campaign.level(number), 328f, 420f)
            assertTrue(g.touchRadius * 2 >= 44f, "niveau $number : ${g.touchRadius * 2}")
        }
    }

    @Test
    fun `les courbes d'animation partent de zero et arrivent a un`() {
        assertEquals(0f, BoardGeometry.easeOut(0f))
        assertEquals(1f, BoardGeometry.easeOut(1f))
        assertEquals(0f, BoardGeometry.overshoot(0f), 1e-4f)
        assertEquals(1f, BoardGeometry.overshoot(1f), 1e-4f)
        assertTrue(BoardGeometry.overshoot(0.8f) > 1f)
    }
}
