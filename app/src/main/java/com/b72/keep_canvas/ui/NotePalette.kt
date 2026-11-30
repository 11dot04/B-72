package com.b72.keep_canvas.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Every note page is tinted by its own cover photo: the page, its text and the accent shape. */
class NotePalette(val bg: Color, val fg: Color, val primary: Color)

private fun tone(argb: Int, l: Float, sMax: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[1] = minOf(hsl[1], sMax)
    hsl[2] = l
    return Color(ColorUtils.HSLToColor(hsl))
}

/** The colours a person can give a note. Each is toned exactly the way a photo's colour is, so chosen and photo-drawn pages feel like one family. Index 0 in the picker is "automatic". */
val NOTE_SWATCHES: List<Int> = listOf(0xFFE8604C, 0xFFF29B38, 0xFFE3BE2B, 0xFF7DB84A, 0xFF2FA394, 0xFF3F8FD6, 0xFF6F6BE0, 0xFFA45BD3, 0xFFD9578F, 0xFF8C7A6B).map { it.toInt() }

fun paletteFrom(s: Int, dark: Boolean) =
    if (dark) NotePalette(tone(s, .16f, .5f), tone(s, .90f, .3f), tone(s, .72f, .7f))
    else NotePalette(tone(s, .86f, .6f), tone(s, .12f, .4f), tone(s, .36f, .7f))

/** The palette of a chosen swatch, or null for automatic. */
fun swatchPalette(index: Int, dark: Boolean): NotePalette? = NOTE_SWATCHES.getOrNull(index - 1)?.let { paletteFrom(it, dark) }

@Composable
fun rememberNotePalette(note: Note): NotePalette {
    val cs = MaterialTheme.colorScheme
    val dark = isAppDark()
    swatchPalette(note.color, dark)?.let { return it }   // a colour the person chose wins over the photo's
    val seed by produceState<Int?>(null, note.cover?.path) {
        val p = note.cover?.path ?: return@produceState
        val bmp = Images.load(p, 160) ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val pal = Palette.from(bmp.asAndroidBitmap()).generate()
            (pal.vibrantSwatch ?: pal.dominantSwatch)?.rgb
        }
    }
    val s = seed ?: return NotePalette(cs.primaryContainer, cs.onPrimaryContainer, cs.primary)
    return paletteFrom(s, dark)
}
