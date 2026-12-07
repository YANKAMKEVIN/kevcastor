package dev.kevin.kevcastor.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevcastor.App
import dev.kevin.kevcastor.di.appModules
import dev.kevin.kevcastor.domain.campaign.Campaign
import dev.kevin.kevcastor.domain.model.Progress
import dev.kevin.kevcastor.domain.repository.ProgressRepository
import dev.kevin.kevcastor.domain.solver.Solver
import dev.kevin.kevcastor.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Captures d'écran de l'appli entière (densité 2, comme un téléphone) : l'accueil dans plusieurs langues,
 * largeurs et en paysage, la partie et son HUD, l'indice, la pause, la victoire, le carnet et les réglages.
 * Les PNG vont dans `build/reports/captures` (la CI les joint à ses rapports) pour qu'on les regarde ; le
 * test vérifie seulement qu'ils ne sont pas vides (une image d'une seule couleur trahit un écran qui ne
 * s'est pas dessiné).
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    @AfterTest
    fun stop() = stopKoin()

    @Test
    fun `accueil - langues - largeurs et paysage`() {
        capture("accueil", progress = middle())
        capture("accueil-debut")
        capture("accueil-paysage", width = HEIGHT, height = WIDTH, progress = middle())
        capture("accueil-320", width = NARROW, progress = middle())
        capture("accueil-en", language = AppLanguage.ENGLISH, progress = middle())
        capture("accueil-ar", language = AppLanguage.ARABIC, progress = middle())
        capture("accueil-ru", language = AppLanguage.RUSSIAN, progress = middle())
        capture("accueil-zh", language = AppLanguage.MANDARIN, progress = middle())
        capture("accueil-hi", language = AppLanguage.HINDI, progress = middle())
    }

    @Test
    fun `partie - indice - pause - paysage`() {
        capture("partie", progress = middle()) {
            tap("jouer")
            firstBridges(PLAYED_LEVEL, BRIDGES)
        }
        capture("partie-indice", progress = middle()) {
            tap("jouer")
            waitTag("ile-0")
            tap("indice")
        }
        capture("partie-paysage", width = HEIGHT, height = WIDTH, progress = middle()) {
            tap("jouer")
            firstBridges(PLAYED_LEVEL, BRIDGES)
        }
        capture("pause", progress = middle()) {
            tap("jouer")
            waitTag("ecran-partie")
            tap("pause")
            waitTag("pause-fenetre")
        }
    }

    @Test
    fun `victoire - carnet - reglages`() {
        capture("victoire") {
            tap("jouer")
            bridge(0, 1)
            waitTag("victoire")
        }
        capture("carnet", progress = middle()) {
            tap("carnet")
            waitTag("ecran-carnet")
        }
        capture("reglages") {
            tap("reglages")
            waitTag("ecran-reglages")
        }
    }

    /** Une partie bien entamée : treize niveaux gagnés, l'étang du jour ouvert. */
    private fun middle() = Progress(level = PLAYED_LEVEL, stars = List(PLAYED_LEVEL - 1) { if (it % 3 == 0) 2 else 3 })

    private fun capture(
        name: String,
        width: Int = WIDTH,
        height: Int = HEIGHT,
        language: AppLanguage = AppLanguage.FRENCH,
        progress: Progress? = null,
        steps: ComposeUiTest.() -> Unit = {},
    ) {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(language) }
        startKoin {
            modules(
                appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "1.0")),
            )
        }
        if (progress != null) GlobalContext.get().get<ProgressRepository>().update { progress }
        runDesktopComposeUiTest(width * SCALE, height * SCALE) {
            setContent { Phone(width, height) { App() } }
            waitTag("ecran-accueil")
            steps()
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val pixels =
                (0 until image.width step STRIDE).flatMap { x ->
                    (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) }
                }
            assertTrue(pixels.toSet().size > MIN_COLORS, "$name : capture vide")
            ImageIO.write(image, "png", File("build/reports/captures/$name.png").apply { parentFile.mkdirs() })
            if (System.getenv("CI") != null) printToLog(name, image)
        }
        stopKoin()
    }

    /** Copie JPEG dans le journal de la CI (base64 par tranches), lisible là où les artefacts ne le sont pas. */
    private fun printToLog(
        name: String,
        image: BufferedImage,
    ) {
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply { drawImage(image, 0, 0, null) }.dispose()
        val bytes = ByteArrayOutputStream().also { ImageIO.write(rgb, "jpg", it) }.toByteArray()
        val chunks = Base64.getEncoder().encodeToString(bytes).chunked(CHUNK)
        chunks.forEachIndexed { i, chunk -> println("CAPTURE $name ${i + 1}/${chunks.size} $chunk") }
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Les [count] premiers ponts de la seule solution du niveau [number], posés au doigt. */
    private fun ComposeUiTest.firstBridges(
        number: Int,
        count: Int,
    ) {
        val level = Campaign.level(number)
        Solver
            .solve(level)
            .first!!
            .flatMapIndexed { id, n -> List(n) { level.links[id].a to level.links[id].b } }
            .take(count)
            .forEach { (a, b) -> bridge(a, b) }
    }

    /** Glisse le doigt de l'île [from] à l'île [to], comme un joueur. */
    private fun ComposeUiTest.bridge(
        from: Int,
        to: Int,
    ) {
        waitTag("ile-$from")
        val board = onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val start = onNodeWithTag("ile-$from").fetchSemanticsNode().boundsInRoot.center - board.topLeft
        val end = onNodeWithTag("ile-$to").fetchSemanticsNode().boundsInRoot.center - board.topLeft
        onNodeWithTag("plateau").performTouchInput { swipe(start, end, SWIPE_MS) }
        waitForIdle()
    }

    private companion object {
        const val WIDTH = 360
        const val NARROW = 320
        const val HEIGHT = 800
        const val SCALE = 2
        const val TIMEOUT = 20_000L
        const val SWIPE_MS = 250L
        const val PLAYED_LEVEL = 14
        const val BRIDGES = 6
        const val STRIDE = 16
        const val MIN_COLORS = 8
        const val CHUNK = 3_000
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** Un téléphone de [width] x [height] dp, à la densité 2. */
@Composable
internal fun Phone(
    width: Int,
    height: Int,
    content: @Composable () -> Unit,
) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalDensity provides Density(2f)) {
        Box(Modifier.size(width.dp, height.dp)) { content() }
    }
}
