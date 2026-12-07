package dev.kevin.kevcastor.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kevin.kevcastor.App
import dev.kevin.kevcastor.di.appModules
import dev.kevin.kevcastor.domain.model.Progress
import dev.kevin.kevcastor.domain.repository.ProgressRepository
import dev.kevin.kevcastor.presentation.AppConfig
import dev.kevin.kevcastor.presentation.home.HomeUiState
import dev.kevin.kevcastor.ui.components.Lapping
import dev.kevin.kevcastor.ui.components.LocalAnimated
import dev.kevin.kevcastor.ui.home.HomeScreenContent
import dev.kevin.kevcastor.ui.theme.CastorTheme
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import dev.kevin.kit.ui.i18n.LocalizedApp
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.awt.image.BufferedImage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * L'identité « rondins et pyrogravure » : le verbe « Bâtir le pont » gravé sur la planche principale
 * (traduit), les entrées de l'accueil et les objets-outils comme vrais boutons nommés et assez grands,
 * l'enseigne qui reste un titre, et le clapotis de l'ouverture, joué puis posé, coupé quand les
 * animations le sont.
 */
@OptIn(ExperimentalTestApi::class)
class IdentiteTest {
    private val midway = HomeUiState(level = 14, stage = 1, stars = 34, toChest = 7, dailyOpen = true, streak = 2)

    @AfterTest
    fun stop() = stopKoin()

    @Composable
    private fun Home(
        state: HomeUiState,
        language: AppLanguage = AppLanguage.FRENCH,
        animated: Boolean = false,
    ) {
        val preference = remember(language) { LanguagePreference(MemoryStore()).also { it.select(language) } }
        LocalizedApp(preference) {
            CastorTheme {
                CompositionLocalProvider(LocalAnimated provides animated) {
                    Box(Modifier.size(WIDTH.dp, HEIGHT.dp)) { HomeScreenContent(state, {}) }
                }
            }
        }
    }

    private fun ComposeUiTest.texts(tag: String): List<String> =
        onNodeWithTag(tag)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.Text)
            ?.map { it.text }
            .orEmpty()

    @Test
    fun `la planche principale grave Batir le pont et le niveau qui attend`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            var state by mutableStateOf(midway)
            setContent { Home(state) }
            assertEquals(listOf("Bâtir le pont", "Niveau 14"), texts("jouer"))
            state = midway.copy(inProgress = true)
            waitForIdle()
            assertEquals(listOf("Bâtir le pont", "Reprendre le niveau 14"), texts("jouer"))
        }

    @Test
    fun `le verbe est traduit`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { Home(midway, AppLanguage.ENGLISH) }
            assertEquals("Build the bridge", texts("jouer").first())
        }

    @Test
    fun `les entrees de l'accueil sont des boutons nommes d'au moins 48 dp`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            setContent { Home(midway) }
            val entries = listOf("jouer", "jour", "carnet", "reglages")
            assertEquals(entries.size, onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
            entries.forEach { assertNamedButton(it) }
            // L'enseigne reste un titre pour les lecteurs d'écran, les étoiles et le barrage ne sont pas des boutons.
            val headings = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes()
            assertTrue(headings.isNotEmpty(), "le nom du jeu n'est plus un titre")
            assertFalse(onAllNodes(hasTestTag("etoiles-accueil") and hasClickAction()).fetchSemanticsNodes().isNotEmpty())
            assertFalse(onAllNodes(hasTestTag("barrage") and hasClickAction()).fetchSemanticsNodes().isNotEmpty())
            val dam = onNodeWithTag("barrage").fetchSemanticsNode()
            assertEquals(listOf("Coffre dans 7 niveaux"), dam.config.getOrNull(SemanticsProperties.ContentDescription))
        }

    @Test
    fun `l'eau clapote a l'ouverture puis ne bouge plus`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            mainClock.autoAdvance = false
            setContent { Home(midway, animated = true) }
            mainClock.advanceTimeBy(QUARTER_LAP)
            val lapping = shot()
            mainClock.advanceTimeBy(Lapping.LAP_MS.toLong())
            val settled = shot()
            mainClock.advanceTimeBy(Lapping.LAP_MS.toLong())
            val later = shot()
            assertFalse(same(lapping, settled), "l'eau n'a pas clapoté")
            assertTrue(same(settled, later), "l'accueil bouge encore au repos")
        }

    @Test
    fun `animations coupees - l'eau est au repos des la premiere image`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            mainClock.autoAdvance = false
            setContent { Home(midway, animated = false) }
            mainClock.advanceTimeBy(FRAME)
            val first = shot()
            mainClock.advanceTimeBy(Lapping.LAP_MS.toLong())
            assertTrue(same(first, shot()), "l'eau bouge alors que les animations sont coupées")
        }

    @Test
    fun `les objets du castor sont des outils nommes d'au moins 48 dp`() =
        runDesktopComposeUiTest(WIDTH * PHONE_SCALE, HEIGHT * PHONE_SCALE) {
            stopKoin()
            startKoin {
                modules(appModules(PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true)))
            }
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 14, stars = List(13) { 2 }) }
            setContent { Phone(WIDTH, HEIGHT) { App() } }
            waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasTestTag("jouer")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag("jouer").performClick()
            waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasTestTag("indice")).fetchSemanticsNodes().isNotEmpty() }
            listOf("annuler", "indice", "recommencer", "pause").forEach { assertNamedButton(it, PHONE_SCALE) }
        }

    /** [tag] est un bouton nommé d'au moins 48 dp ([scale] pixels par dp). */
    private fun ComposeUiTest.assertNamedButton(
        tag: String,
        scale: Int = 1,
    ) {
        val node: SemanticsNode = onNodeWithTag(tag).assertHasClickAction().fetchSemanticsNode()
        assertEquals(Role.Button, node.config.getOrNull(SemanticsProperties.Role), "$tag : rôle")
        val named =
            node.config
                .getOrNull(SemanticsProperties.ContentDescription)
                .orEmpty()
                .isNotEmpty() ||
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    .orEmpty()
                    .isNotEmpty()
        assertTrue(named, "$tag : sans nom pour les lecteurs d'écran")
        assertTrue(node.size.width >= MIN_TARGET * scale && node.size.height >= MIN_TARGET * scale, "$tag : ${node.size}")
    }

    private fun ComposeUiTest.shot(): BufferedImage = onRoot().captureToImage().toAwtImage()

    private fun same(
        a: BufferedImage,
        b: BufferedImage,
    ): Boolean =
        (0 until a.width step STRIDE).all { x ->
            (0 until a.height step STRIDE).all { y -> a.getRGB(x, y) == b.getRGB(x, y) }
        }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val MIN_TARGET = 48
        const val STRIDE = 4
        const val FRAME = 16L
        const val QUARTER_LAP = 300L
        const val TIMEOUT = 20_000L
        const val PHONE_SCALE = 2
    }
}
