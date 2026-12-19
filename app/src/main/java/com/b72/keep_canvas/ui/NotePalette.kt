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
class NotePalette(val bg: Color, val fg: Color, val primary: Color, val seed: Int? = null)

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
    if (dark) NotePalette(tone(s, .16f, .5f), tone(s, .90f, .3f), tone(s, .72f, .7f), s)
    else NotePalette(tone(s, .86f, .6f), tone(s, .12f, .4f), tone(s, .36f, .7f), s)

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

// ---------------------------------------------------------------- the whole page in the photo's colours

/** A colour of the seed's hue (turned by [dh] degrees) at a given lightness and saturation. */
private fun toneH(argb: Int, dh: Float, l: Float, sat: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[0] = (hsl[0] + dh + 360f) % 360f
    hsl[1] = sat.coerceIn(0f, 1f)
    hsl[2] = l.coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}

/**
 * A full colour scheme for a note page, grown from the same seed as its background: primary and tertiary (a third of the way round the
 * wheel) with their containers, a muted secondary, and surface containers stepped from the page colour. Anything on the page that reads
 * the theme (the pills, the toolbar, menus, tag chips, the related panel) then belongs to the photo. No seed, no change.
 */
fun noteScheme(base: androidx.compose.material3.ColorScheme, pal: NotePalette, dark: Boolean): androidx.compose.material3.ColorScheme {
    val s = pal.seed ?: return base.copy(
        secondaryContainer = base.surfaceContainerHigh, onSecondaryContainer = base.onSurface,
        tertiaryContainer = base.surfaceContainerHigh, onTertiaryContainer = base.onSurface,
    )
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(s, hsl)
    val a = hsl[1].coerceIn(.28f, .60f)
    return if (dark) base.copy(
        primary = toneH(s, 0f, .78f, a), onPrimary = toneH(s, 0f, .15f, a),
        primaryContainer = toneH(s, 0f, .30f, a * .7f), onPrimaryContainer = toneH(s, 0f, .90f, a * .6f),
        secondary = toneH(s, 0f, .76f, a * .35f), onSecondary = toneH(s, 0f, .16f, a * .35f),
        // one colour for every container on the page (the related panel, the idea cards, the prose card): a step above the page, below the floating group
        secondaryContainer = toneH(s, 0f, .25f, .18f), onSecondaryContainer = toneH(s, 0f, .92f, .12f),
        tertiary = toneH(s, 40f, .78f, a * .9f), onTertiary = toneH(s, 40f, .15f, a * .9f),
        tertiaryContainer = toneH(s, 0f, .25f, .18f), onTertiaryContainer = toneH(s, 0f, .92f, .12f),
        background = pal.bg, onBackground = pal.fg, surface = pal.bg, onSurface = pal.fg,
        surfaceVariant = toneH(s, 0f, .26f, .28f), onSurfaceVariant = toneH(s, 0f, .80f, .22f),
        surfaceContainerLowest = toneH(s, 0f, .11f, .3f), surfaceContainerLow = toneH(s, 0f, .19f, .3f), surfaceContainer = toneH(s, 0f, .22f, .3f),
        surfaceContainerHigh = toneH(s, 0f, .26f, .3f), surfaceContainerHighest = toneH(s, 0f, .30f, .3f),
        outline = toneH(s, 0f, .60f, .15f), outlineVariant = toneH(s, 0f, .32f, .2f),
    ) else base.copy(
        primary = toneH(s, 0f, .34f, a), onPrimary = toneH(s, 0f, .97f, a),
        primaryContainer = toneH(s, 0f, .78f, a * .7f), onPrimaryContainer = toneH(s, 0f, .14f, a),
        secondary = toneH(s, 0f, .38f, a * .4f), onSecondary = toneH(s, 0f, .97f, a * .4f),
        secondaryContainer = toneH(s, 0f, .95f, .35f), onSecondaryContainer = toneH(s, 0f, .14f, .2f),
        tertiary = toneH(s, 40f, .36f, a * .9f), onTertiary = toneH(s, 40f, .97f, a * .9f),
        tertiaryContainer = toneH(s, 0f, .95f, .35f), onTertiaryContainer = toneH(s, 0f, .14f, .2f),
        background = pal.bg, onBackground = pal.fg, surface = pal.bg, onSurface = pal.fg,
        surfaceVariant = toneH(s, 0f, .80f, .35f), onSurfaceVariant = toneH(s, 0f, .26f, .25f),
        surfaceContainerLowest = toneH(s, 0f, .96f, .4f), surfaceContainerLow = toneH(s, 0f, .92f, .4f), surfaceContainer = toneH(s, 0f, .89f, .4f),
        surfaceContainerHigh = toneH(s, 0f, .82f, .4f), surfaceContainerHighest = toneH(s, 0f, .78f, .4f),
        outline = toneH(s, 0f, .42f, .15f), outlineVariant = toneH(s, 0f, .68f, .25f),
    )
}

/** The app's own surface, read outside a note's theme (inside it the surface is the page colour). */
val LocalAppSurface = androidx.compose.runtime.compositionLocalOf { Color.Unspecified }

/** The floating toolbar's colour: the note's hue at a lightness the page and its panels never take, so the bar is neither. */
fun notePill(pal: NotePalette, dark: Boolean, fallback: Color): Color {
    val s = pal.seed ?: return fallback
    return toneH(s, 0f, if (dark) .38f else .70f, if (dark) .16f else .22f)
}

/** The floating group's colour (the bar, the back and undo buttons) and the ink on it. */
class NoteFloat(val container: Color, val ink: Color)
val LocalFloat = androidx.compose.runtime.compositionLocalOf { NoteFloat(Color.Unspecified, Color.Unspecified) }

/** Puts [content] in the colours of one note's photo (or chosen colour); a note with neither keeps the app's theme. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@androidx.compose.runtime.Composable
fun NoteTheme(note: Note, content: @androidx.compose.runtime.Composable () -> Unit) {
    val pal = rememberNotePalette(note)
    val dark = isAppDark()
    val base = MaterialTheme.colorScheme
    val scheme = androidx.compose.runtime.remember(pal.seed, dark, base) { noteScheme(base, pal, dark) }
    androidx.compose.material3.MaterialExpressiveTheme(
        colorScheme = scheme, motionScheme = MaterialTheme.motionScheme, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography,
        content = {
            val fl = androidx.compose.runtime.remember(pal.seed, dark, base) {
                if (pal.seed == null) NoteFloat(base.tertiaryContainer, base.onTertiaryContainer) else NoteFloat(notePill(pal, dark, base.tertiaryContainer), scheme.onSurface)
            }
            androidx.compose.runtime.CompositionLocalProvider(LocalAppSurface provides base.surface, LocalFloat provides fl, content = content)
        },
    )
}
