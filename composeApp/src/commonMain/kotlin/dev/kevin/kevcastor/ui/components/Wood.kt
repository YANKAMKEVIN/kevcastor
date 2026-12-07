package dev.kevin.kevcastor.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevcastor.ui.theme.CastorColors
import dev.kevin.kevcastor.ui.theme.Dimens

/** Les bois de l'habillage : la face d'une planche, son fil, son chant dessous. */
enum class Wood(
    val face: Color,
    val grain: Color,
    val edge: Color,
    val ends: Color,
) {
    /** Bois clair écorcé : on y grave au fer (planche du verbe, écriteaux, enseigne). */
    BARK(CastorColors.Bark, CastorColors.BarkGrain, CastorColors.Log, CastorColors.BarkEdge),

    /** Bois des planches du ponton et des panneaux. */
    LOG(CastorColors.Log, CastorColors.LogGrain, CastorColors.LogDeep, CastorColors.LogDeep),

    /** Bois foncé des boutons secondaires, posés sur le ponton. */
    DEEP(CastorColors.LogDeep, CastorColors.Log, CastorColors.Burnt, CastorColors.Burnt),
}

/** Hasard figé : la même planche garde le même fil d'une image à l'autre. */
internal fun grainNoise(
    seed: Int,
    i: Int,
): Float {
    var h = seed * HASH_A + i * HASH_B
    h = h xor (h ushr HASH_SHIFT)
    h *= HASH_C
    h = h xor (h ushr HASH_SHIFT)
    return (h and HASH_MASK) / HASH_MASK.toFloat()
}

/**
 * Une planche vue de face, dans le rectangle [topLeft]/[size] : son chant (l'épaisseur) dépasse dessous,
 * le fil du bois court d'un bout à l'autre, les bouts sont roussis, et [nails] clous la tiennent à
 * chaque bout. Tout est déterminé par [seed] : rien ne bouge d'une image à l'autre.
 */
fun DrawScope.drawPlank(
    topLeft: Offset,
    size: Size,
    wood: Wood,
    seed: Int,
    nails: Int = 2,
    thickness: Float = Dimens.plankThickness.toPx(),
) {
    val corner = CornerRadius((size.height * CORNER).coerceAtMost(CORNER_MAX.dp.toPx()))
    val face = Size(size.width, (size.height - thickness).coerceAtLeast(1f))
    drawRoundRect(wood.edge, topLeft + Offset(0f, thickness), face, corner)
    drawRoundRect(wood.face, topLeft, face, corner)
    drawGrain(topLeft, face, wood, seed)
    // Bouts roussis : le bois a été scié puis passé au feu.
    drawRoundRect(
        Brush.horizontalGradient(
            0f to wood.ends.copy(alpha = END_ALPHA),
            END_SPAN to Color.Transparent,
            1f - END_SPAN to Color.Transparent,
            1f to wood.ends.copy(alpha = END_ALPHA),
            startX = topLeft.x,
            endX = topLeft.x + face.width,
        ),
        topLeft,
        face,
        corner,
    )
    // Un liseré clair en haut de la face : la lumière tombe sur l'arête.
    drawLine(
        Color.White.copy(alpha = SHINE_ALPHA),
        topLeft + Offset(corner.x, 1f),
        topLeft + Offset(face.width - corner.x, 1f),
        strokeWidth = 1.5f,
    )
    if (nails > 0) {
        val inset = Dimens.nailInset.toPx().coerceAtMost(face.width / 4)
        for (n in 0 until nails) {
            val y = topLeft.y + face.height * (n + 1) / (nails + 1)
            drawNail(Offset(topLeft.x + inset, y))
            drawNail(Offset(topLeft.x + face.width - inset, y))
        }
    }
}

/** Le fil du bois : trois veines ondulées et un nœud, d'un bout à l'autre de la face. */
private fun DrawScope.drawGrain(
    topLeft: Offset,
    face: Size,
    wood: Wood,
    seed: Int,
) {
    val stroke = Stroke(width = GRAIN_WIDTH.coerceAtMost(face.height / GRAIN_MIN), cap = StrokeCap.Round)
    for (vein in 0 until VEINS) {
        val y0 = topLeft.y + face.height * (vein + 1) / (VEINS + 1) + (grainNoise(seed, vein) - 0.5f) * face.height * JITTER
        val path = Path().apply { moveTo(topLeft.x + face.width * EDGE, y0) }
        val steps = SEGMENTS
        for (s in 1..steps) {
            val x = topLeft.x + face.width * (EDGE + (1 - 2 * EDGE) * s / steps)
            val bend = (grainNoise(seed + vein * VEIN_SEED, s) - 0.5f) * face.height * WAVE
            path.quadraticTo(x - face.width * (1 - 2 * EDGE) / steps / 2, y0 + bend, x, y0)
        }
        drawPath(path, wood.grain, style = stroke)
    }
    val knotX = topLeft.x + face.width * (KNOT_FROM + grainNoise(seed, KNOT_SEED) * KNOT_SPAN)
    val knotY = topLeft.y + face.height * (0.3f + grainNoise(seed, KNOT_SEED + 1) * 0.4f)
    val knot = Size(face.height * KNOT_W, face.height * KNOT_H)
    drawOval(wood.grain, Offset(knotX - knot.width / 2, knotY - knot.height / 2), knot, style = stroke)
}

/** Une tête de clou, avec son reflet. */
fun DrawScope.drawNail(center: Offset) {
    val r = Dimens.nail.toPx()
    drawCircle(CastorColors.Nail, r, center)
    drawCircle(CastorColors.NailShine, r * NAIL_SHINE, center - Offset(r * NAIL_SHINE, r * NAIL_SHINE))
}

/**
 * La tranche d'un rondin scié : l'écorce autour, les cernes du bois, une fente. Sert de bouton à icône
 * (le carnet, les réglages, la pause) et d'outil « rejouer ».
 */
fun DrawScope.drawLogSlice(
    center: Offset,
    radius: Float,
    seed: Int = 0,
) {
    drawCircle(CastorColors.LogDeep, radius, center + Offset(0f, radius * SLICE_DROP))
    drawCircle(CastorColors.Log, radius, center)
    val wood = radius * SLICE_WOOD
    drawCircle(CastorColors.Bark, wood, center)
    val ring = Stroke(width = radius * RING_WIDTH)
    for (i in 1..RINGS) {
        val r = wood * i / (RINGS + 1) + (grainNoise(seed, i) - 0.5f) * radius * RING_JITTER
        drawCircle(CastorColors.BarkGrain, r, center + Offset(radius * RING_SHIFT * i, 0f), style = ring)
    }
    // La fente du séchage, du cœur vers l'écorce.
    val angle = grainNoise(seed, CRACK_SEED) * 2f * kotlin.math.PI.toFloat()
    val dir = Offset(kotlin.math.cos(angle), kotlin.math.sin(angle))
    drawLine(CastorColors.BarkEdge, center + dir * (wood * CRACK_FROM), center + dir * (wood * CRACK_TO), radius * RING_WIDTH * 1.5f)
}

/**
 * Un panneau de planches couchées de [Dimens.deckPlank] et demi, jointes et clouées aux quatre coins,
 * sur toute la surface : le support des textes (pause, victoire, réglages, carnet).
 */
fun DrawScope.drawBoard(
    wood: Wood,
    seed: Int = 0,
) {
    val thickness = Dimens.plankThickness.toPx()
    val face = Size(size.width, (size.height - thickness).coerceAtLeast(1f))
    val corner = CornerRadius(CORNER_MAX.dp.toPx())
    drawRoundRect(wood.edge, Offset(0f, thickness), face, corner)
    drawRoundRect(wood.face, Offset.Zero, face, corner)
    val plank = Dimens.deckPlank.toPx() * BOARD_PLANK
    val rows = (face.height / plank).toInt().coerceAtLeast(1)
    val row = face.height / rows
    for (i in 0 until rows) {
        val y = i * row
        drawGrain(Offset(0f, y), Size(face.width, row), wood, seed + i)
        if (i > 0) drawLine(wood.edge, Offset(0f, y), Offset(face.width, y), strokeWidth = SEAM)
    }
    val inset = Dimens.nailInset.toPx()
    listOf(inset, face.height - inset).forEach { y ->
        drawNail(Offset(inset, y))
        drawNail(Offset(face.width - inset, y))
    }
}

/**
 * Un ponton de planches de bois [wood] couchées, de [top] à [bottom] sur toute la largeur, jointes
 * de bois foncé et clouées sur deux traverses.
 */
fun DrawScope.drawDeck(
    top: Float,
    bottom: Float,
    wood: Wood = Wood.LOG,
    seed: Int = 0,
) {
    val plank = Dimens.deckPlank.toPx()
    drawRect(wood.edge, Offset(0f, top), Size(size.width, bottom - top))
    var y = top
    var i = 0
    while (y < bottom) {
        val h = minOf(plank, bottom - y)
        drawRect(wood.face, Offset(0f, y), Size(size.width, h - SEAM))
        if (h > plank / 2) drawGrain(Offset(-size.width * EDGE, y), Size(size.width * (1 + 2 * EDGE), h - SEAM), wood, seed + i)
        listOf(BATTEN, 1f - BATTEN).forEach { x -> if (h > plank / 2) drawNail(Offset(size.width * x, y + h / 2)) }
        y += plank
        i++
    }
}

private const val CORNER = 0.12f
private const val CORNER_MAX = 6
private const val BOARD_PLANK = 1.5f
private const val END_ALPHA = 0.55f
private const val END_SPAN = 0.07f
private const val SHINE_ALPHA = 0.22f
private const val GRAIN_WIDTH = 1.6f
private const val GRAIN_MIN = 14f
private const val VEINS = 3
private const val SEGMENTS = 5
private const val EDGE = 0.04f
private const val JITTER = 0.18f
private const val WAVE = 0.12f
private const val VEIN_SEED = 31
private const val KNOT_SEED = 97
private const val KNOT_FROM = 0.2f
private const val KNOT_SPAN = 0.6f
private const val KNOT_W = 0.34f
private const val KNOT_H = 0.16f
private const val NAIL_SHINE = 0.35f
private const val SLICE_DROP = 0.08f
private const val SLICE_WOOD = 0.84f
private const val RINGS = 3
private const val RING_WIDTH = 0.035f
private const val RING_JITTER = 0.04f
private const val RING_SHIFT = 0.015f
private const val CRACK_SEED = 7
private const val CRACK_FROM = 0.55f
private const val CRACK_TO = 0.98f
private const val SEAM = 2f
private const val BATTEN = 0.06f
private const val HASH_A = 0x27D4EB2D
private const val HASH_B = 0x165667B1
private const val HASH_C = 0x2C1B3C6D
private const val HASH_SHIFT = 15
private const val HASH_MASK = 0xFFFF
