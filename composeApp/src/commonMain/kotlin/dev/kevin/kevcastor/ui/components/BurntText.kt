package dev.kevin.kevcastor.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevcastor.ui.theme.CastorColors

/**
 * Texte gravé au fer dans le bois : la lettre brûlée, et autour d'elle un halo roussi, comme le bois
 * qui a chauffé sous la pointe. Le halo est une ombre floue sans décalage, dessinée une seule fois.
 */
@Composable
fun BurntText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = style.color,
    scorch: Color = CastorColors.Scorch,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
    autoSize: TextAutoSize? = null,
) {
    val blur = with(LocalDensity.current) { style.fontSize.toPx() * SCORCH }
    BasicText(
        text,
        style = style.copy(color = color, shadow = Shadow(scorch, Offset.Zero, blur), textAlign = textAlign),
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        autoSize = autoSize,
        modifier = modifier,
    )
}

private const val SCORCH = 0.16f
