package com.gattacricket.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class CharacterPalette(
    val jersey: Color,
    val trim: Color,
    val hair: Color,
    val skin: Color
)

private val characterNames = listOf("Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish")
private val palettes = listOf(
    CharacterPalette(Color(0xFF1479B8), Color(0xFFFFD45E), Color(0xFF20252D), Color(0xFFE7B58D)),
    CharacterPalette(Color(0xFFDA633D), Color(0xFFFFE2A0), Color(0xFF29201B), Color(0xFFB97955)),
    CharacterPalette(Color(0xFF27845F), Color(0xFFD5F36B), Color(0xFF34251E), Color(0xFFE9C19B)),
    CharacterPalette(Color(0xFF7955B8), Color(0xFFFFC66B), Color(0xFF17191F), Color(0xFFC98D69)),
    CharacterPalette(Color(0xFFB83E70), Color(0xFFFFD4E3), Color(0xFF3A2B24), Color(0xFFE2A77D)),
    CharacterPalette(Color(0xFFB58A2B), Color(0xFFFFF0A8), Color(0xFF292929), Color(0xFFAA704F))
)

fun characterIndex(name: String): Int = characterNames.indexOfFirst { it.equals(name.trim(), ignoreCase = true) }.let { if (it < 0) 0 else it }
fun characterPalette(index: Int): CharacterPalette = palettes[index.coerceIn(0, palettes.lastIndex)]
fun hasSixDistinctJerseys(): Boolean = palettes.map { it.jersey }.distinct().size == 6

@androidx.compose.runtime.Composable
fun CharacterAvatar(index: Int, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val palette = characterPalette(index)
    Canvas(modifier.size(size).clip(CircleShape).background(Color(0xFF1B303A))) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(Color(0xFF263F49), radius = w * .49f, center = Offset(w / 2f, h / 2f))
        // shoulders and jersey
        drawRoundRect(palette.jersey, Offset(w * .18f, h * .53f), Size(w * .64f, h * .48f), androidx.compose.ui.geometry.CornerRadius(w * .20f))
        drawRoundRect(palette.trim, Offset(w * .45f, h * .57f), Size(w * .10f, h * .35f), androidx.compose.ui.geometry.CornerRadius(w * .04f))
        // neck and face
        drawRect(palette.skin, Offset(w * .43f, h * .43f), Size(w * .14f, h * .15f))
        drawOval(palette.skin, Offset(w * .29f, h * .12f), Size(w * .42f, h * .43f))
        // hair silhouette and fringe
        drawArc(palette.hair, 180f, 180f, false, Offset(w * .28f, h * .08f), Size(w * .44f, h * .35f), style = Stroke(width = w * .10f))
        drawOval(palette.hair, Offset(w * .31f, h * .09f), Size(w * .38f, h * .13f))
        // eyes and smile
        drawCircle(Color(0xFF252525), w * .018f, Offset(w * .42f, h * .32f))
        drawCircle(Color(0xFF252525), w * .018f, Offset(w * .58f, h * .32f))
        drawLine(Color(0xFF713F32), Offset(w * .44f, h * .43f), Offset(w * .56f, h * .43f), w * .018f)
    }
}
