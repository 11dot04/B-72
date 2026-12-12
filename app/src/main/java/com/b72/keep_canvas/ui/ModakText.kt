package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/** Text stickers keep their look in the text itself, after a marker no one types: "\u0001" and a digit, 1 to 6. No marker is the plain serif text. */
const val LOOK_MARK = '\u0001'
val LOOK_NAMES = listOf("Serif", "Filled", "Outline", "Both", "Shadow", "Hairline", "Die-cut")

fun stickerLookOf(raw: String): Pair<Int, String> =
    if (raw.length >= 2 && raw[0] == LOOK_MARK && raw[1] in '1'..'6') (raw[1] - '0') to raw.substring(2) else 0 to raw
fun withLook(look: Int, text: String) = if (look in 1..6) "$LOOK_MARK$look$text" else text

/** A text colour kept readable on the page it sits on: when it is too near the page in lightness it is pushed away from it. [onPage] is the page's own text colour, light on a dark page. */
fun readableOn(onPage: Color, c: Color): Color {
    val darkPage = onPage.luminance() > .5f
    val l = c.luminance()
    return when {
        darkPage && l < .38f -> androidx.compose.ui.graphics.lerp(c, Color.White, .6f)
        !darkPage && l > .45f -> androidx.compose.ui.graphics.lerp(c, Color.Black, .55f)
        else -> c
    }
}

/** Modak, a fat, inflated face, set six ways: filled, outlined, both, with a hard shadow, with a hairline edge, and as a die-cut sticker with a white border. */
@Composable
fun ModakText(text: String, look: Int, color: Color, wPx: Float, family: FontFamily) {
    val fs = with(LocalDensity.current) { (wPx / 7.5f).toSp() }
    val contrast = if (color.luminance() > .5f) Color(0xFF1B1B1F) else Color.White
    fun st(c: Color, ds: DrawStyle? = null) = TextStyle(fontFamily = family, fontSize = fs, lineHeight = fs * 1.05f, color = c, drawStyle = ds)
    fun stroke(w: Float) = Stroke(w, join = StrokeJoin.Round)
    @Composable fun t(c: Color, ds: DrawStyle? = null, m: Modifier = Modifier) = BasicText(text, m, style = st(c, ds), overflow = TextOverflow.Visible)
    Box {
        when (look) {
            1 -> t(color)
            2 -> t(color, stroke(wPx / 70f))
            3 -> { t(contrast, stroke(wPx / 38f)); t(color) }
            4 -> { val o = (wPx / 55f).roundToInt(); t(contrast.copy(alpha = .55f), null, Modifier.offset { IntOffset(o, o) }); t(color) }
            5 -> { t(color); t(contrast, stroke(wPx / 170f)) }
            // a die-cut sticker is a solid colour in a white edge, so a pale colour is deepened first or it would vanish into the edge
            else -> { t(Color.White, stroke(wPx / 16f)); t(if (color.luminance() > .45f) androidx.compose.ui.graphics.lerp(color, Color.Black, .5f) else color) }
        }
    }
}
