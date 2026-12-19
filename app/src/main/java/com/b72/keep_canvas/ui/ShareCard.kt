@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Typeface
import androidx.graphics.shapes.toPath
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.b72.keep_canvas.R
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Note
import com.b72.keep_canvas.data.field
import com.b72.keep_canvas.data.recSub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * A Library item as a picture to send: its own artwork behind a pane of reeded or frosted glass, and in front the lines
 * you loved (a song's lyric card, what you wrote about a book or film), with the cover and title beneath.
 * Drawn straight onto a bitmap, so the preview is exactly the file that is shared, on every Android version.
 */

private const val W = 1080
private const val H = 1350
private const val EDGE = 88f

private class CardText(val title: String, val under: String, val quote: String, val coverRatio: Float, val kind: Kind, val at: Long = 0L)

private fun cardText(note: Note, b: Block) = CardText(
    title = b.title.ifBlank { note.title }.ifBlank { "Untitled" },
    under = b.recSub(),
    quote = (if (b.kind == Kind.Track) b.field("lyric") else b.body).trim().take(600),
    // height over width: sleeves are square, posters and jackets upright, food wide
    coverRatio = when (b.kind) { Kind.Book, Kind.Film -> 1.5f; Kind.Recipe -> .75f; else -> 1f },
    kind = b.kind,
    at = note.id.toLongOrNull()?.div(1000) ?: 0L,
)

/** "On Dec 16, I read": the day it was saved, and what the person did with it; null for a kind with no such verb. */
private fun kicker(t: CardText): String? {
    if (t.at <= 0L) return null
    val verb = when (t.kind) { Kind.Book -> "read"; Kind.Film -> "watched"; Kind.Track -> "listened to"; Kind.Recipe -> "cooked"; else -> return null }
    return "On " + java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(t.at)) + ", I " + verb
}

private fun decode(path: String?): Bitmap? {
    if (path == null || !File(path).exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= H) sample *= 2
    return runCatching { BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) }.getOrNull()
}

/** The part of [src] that fills a [w] by [h] frame without stretching. */
private fun cropOf(src: Bitmap, w: Float, h: Float): Rect {
    val s = minOf(src.width / w, src.height / h)
    val cw = (w * s).toInt(); val ch = (h * s).toInt()
    val x = (src.width - cw) / 2; val y = (src.height - ch) / 2
    return Rect(x, y, x + cw, y + ch)
}

/** A copy of [src] at [w] by [h] with a box blur run over it a few times, which comes out close to a Gaussian. */
private fun blurred(src: Bitmap, w: Int, h: Int, radius: Int): Bitmap {
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    Canvas(out).drawBitmap(src, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
    var a = IntArray(w * h).also { out.getPixels(it, 0, w, 0, 0, w, h) }
    var b = IntArray(w * h)
    fun pass(from: IntArray, to: IntArray, across: Boolean) {
        val lines = if (across) h else w
        val len = if (across) w else h
        for (line in 0 until lines) {
            fun at(i: Int) = if (across) line * w + i.coerceIn(0, len - 1) else i.coerceIn(0, len - 1) * w + line
            var r = 0; var g = 0; var bl = 0
            for (i in -radius..radius) { val p = from[at(i)]; r += p shr 16 and 255; g += p shr 8 and 255; bl += p and 255 }
            val n = radius * 2 + 1
            for (i in 0 until len) {
                to[at(i)] = (255 shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (bl / n)
                val gone = from[at(i - radius)]; val come = from[at(i + radius + 1)]
                r += (come shr 16 and 255) - (gone shr 16 and 255)
                g += (come shr 8 and 255) - (gone shr 8 and 255)
                bl += (come and 255) - (gone and 255)
            }
        }
    }
    repeat(3) { pass(a, b, true); pass(b, a, false) }
    out.setPixels(a, 0, w, 0, 0, w, h)
    return out
}

private fun ground(c: Canvas, art: Bitmap?, a: Int, b: Int, reeded: Boolean) {
    // the artwork fills the card; a song with none gets the theme's two container colours instead
    val base = Bitmap.createBitmap(W / 2, H / 2, Bitmap.Config.ARGB_8888)
    Canvas(base).apply {
        if (art != null) drawBitmap(art, cropOf(art, W.toFloat(), H.toFloat()), Rect(0, 0, W / 2, H / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        else drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, W / 2f, H / 2f, a, b, Shader.TileMode.CLAMP) })
    }
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    if (reeded) {
        val soft = Bitmap.createScaledBitmap(blurred(base, 216, 270, 3), W, H, true)
        // each flute is a narrow lens: it shows a wider strip of what is behind it, squeezed, then catches light on one side
        val ribs = 18
        val rw = W / ribs.toFloat()
        val light = Paint()
        for (i in 0 until ribs) {
            val x = i * rw
            val mid = x + rw / 2
            val see = rw * 2.4f
            val from = (mid - see / 2).coerceIn(0f, W - see).toInt()
            c.drawBitmap(soft, Rect(from, 0, (from + see).toInt(), H), RectF(x, 0f, x + rw, H.toFloat()), smooth)
            light.shader = LinearGradient(
                x, 0f, x + rw, 0f,
                intArrayOf(0x4D000000, 0x00000000, 0x2EFFFFFF, 0x00FFFFFF, 0x26000000),
                floatArrayOf(0f, .24f, .62f, .8f, 1f), Shader.TileMode.CLAMP,
            )
            c.drawRect(x, 0f, x + rw, H.toFloat(), light)
        }
    } else {
        c.drawBitmap(Bitmap.createScaledBitmap(blurred(base, 108, 135, 6), W, H, true), 0f, 0f, smooth)
        c.drawColor(0x1AFFFFFF)
        // the tooth of ground glass
        val r = java.util.Random(72)
        val grain = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        grain.setPixels(IntArray(256 * 256) { if (r.nextBoolean()) 0x12FFFFFF else 0x12000000 }, 0, 256, 0, 0, 256, 256)
        c.drawPaint(Paint().apply { shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) })
    }
    // darker toward the foot, so white type reads over any artwork
    c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0x4D000000, 0xA6000000.toInt(), Shader.TileMode.CLAMP) })
}

private fun cover(c: Canvas, art: Bitmap, to: RectF, round: Float) {
    c.save()
    c.clipPath(Path().apply { addRoundRect(to, round, round, Path.Direction.CW) })
    c.drawBitmap(art, cropOf(art, to.width(), to.height()), to, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    c.restore()
}

private fun block(text: String, paint: TextPaint, width: Int, lines: Int = Int.MAX_VALUE): StaticLayout =
    StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()

private fun Canvas.put(l: StaticLayout, x: Float, y: Float) { save(); translate(x, y); l.draw(this); restore() }

/** The looks a card can have. Auto picks glass for colourful, soft artwork and a flat design for the rest, since glass over flat or busy art turns to mud. */
private enum class Look(val label: String) {
    Auto("Auto"), Poster("Poster"), Paper("Paper"), Object("Object"), Panel("Panel"), Ticket("Ticket"), Reeded("Reeded glass"), Frosted("Frosted glass"),
}

private class Fonts(val serif: Typeface, val sans: Typeface, val mono: Typeface = Typeface.MONOSPACE)

private fun sans(f: Fonts, size: Float, wght: Int, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = f.sans; fontVariationSettings = "'wght' $wght"; textSize = size; this.color = color
}
private fun serif(f: Fonts, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = f.serif; textSize = size; this.color = color }
private fun mono(f: Fonts, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = f.mono; textSize = size; this.color = color; letterSpacing = .08f }

/** [text] set as large as will fit in [maxH], from [start] down to [min]; past that it is cut with an ellipsis. */
private fun fit(text: String, paint: TextPaint, width: Int, maxH: Int, start: Float, min: Float): StaticLayout {
    var size = start
    paint.textSize = size
    var l = block(text, paint, width)
    while (l.height > maxH && size > min) { size -= 4f; paint.textSize = size; l = block(text, paint, width) }
    if (l.height > maxH) l = block(text, paint, width, (maxH / (l.height / l.lineCount.coerceAtLeast(1))).coerceAtLeast(1))
    return l
}

/** Colours read from the artwork: a deep one for white type, a bright one for accents, a pale one for a light ground. */
private class Tone(val deep: Int, val bright: Int, val pale: Int)

private fun toneOf(art: Bitmap?, fallback: Int): Tone {
    var seed = fallback
    if (art != null) runCatching {
        val sw = Palette.from(art).maximumColorCount(12).generate()
        val dom = sw.dominantSwatch?.rgb
        val hsl = FloatArray(3)
        if (dom != null) ColorUtils.colorToHSL(dom, hsl)
        // a cover on white paper has no colour of its own to give: take its liveliest instead
        seed = if (dom != null && hsl[1] >= .18f) dom else sw.vibrantSwatch?.rgb ?: dom ?: fallback
    }
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed, hsl)
    val s = hsl[1].coerceIn(.28f, .75f)
    return Tone(
        ColorUtils.HSLToColor(floatArrayOf(hsl[0], s, .26f)),
        ColorUtils.HSLToColor(floatArrayOf(hsl[0], s.coerceAtLeast(.5f), .68f)),
        ColorUtils.HSLToColor(floatArrayOf(hsl[0], s * .7f, .9f)),
    )
}

private fun autoLook(art: Bitmap?): Look {
    if (art == null) return Look.Poster
    val s = Bitmap.createScaledBitmap(art, 24, 30, true)
    val px = IntArray(24 * 30)
    s.getPixels(px, 0, 24, 0, 0, 24, 30)
    val hsl = FloatArray(3)
    var sat = 0.0; var lum = 0.0; var lum2 = 0.0
    for (p in px) { ColorUtils.colorToHSL(p, hsl); sat += hsl[1]; lum += hsl[2]; lum2 += hsl[2] * hsl[2] }
    val n = px.size
    val mean = lum / n
    val spread = kotlin.math.sqrt(kotlin.math.max(0.0, lum2 / n - mean * mean))
    return if (sat / n > .3 && spread > .12 && mean in .15..0.8) Look.Reeded else if (spread > .16) Look.Panel else Look.Poster
}

private fun kindLabel(k: Kind) = when (k) {
    Kind.Film -> "ADMIT ONE"; Kind.Book -> "LIBRARY CARD"; Kind.Track -> "NOW PLAYING"; Kind.Recipe -> "FROM THE KITCHEN"; else -> "SAVED"
}

private fun Canvas.plate(art: Bitmap?, r: RectF, round: Float, fill: Int, shadow: Float = 34f) {
    drawRoundRect(r, round, round, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill; setShadowLayer(shadow, 0f, shadow * .4f, 0x59000000) })
    if (art != null) cover(this, art, r, round)
}

/** Flat colour from the artwork, big type, a rule, and the cover set small: a Swiss poster. Works with any artwork. */
private fun posterLook(c: Canvas, t: CardText, art: Bitmap?, tone: Tone, f: Fonts) {
    c.drawColor(tone.deep)
    val full = W - 2 * EDGE.toInt()
    val white = -1
    c.put(block(kindLabel(t.kind), mono(f, 28f, tone.bright), full, 1), EDGE, EDGE)
    val title = fit(t.title, sans(f, 150f, 820, white), full, 430, 150f, 70f)
    c.put(title, EDGE, EDGE + 64f)
    val rule = EDGE + 64f + title.height + 34f
    c.drawRect(EDGE, rule, W - EDGE, rule + 5f, Paint().apply { color = white })
    val top = rule + 44f
    val bottom = H - EDGE
    val cw = if (t.quote.isEmpty()) 500f else 290f
    val ch = (cw * t.coverRatio).coerceAtMost(bottom - top)
    val cwFit = ch / t.coverRatio
    if (art != null) cover(c, art, RectF(W - EDGE - cwFit, bottom - ch, W - EDGE, bottom), 20f)
    val left = if (art != null) (full - cwFit - 48f).toInt() else full
    var y = top
    if (t.quote.isNotEmpty()) {
        val words = fit(t.quote, serif(f, 64f, white), left, (bottom - top - 90f).toInt(), 64f, 34f)
        c.put(words, EDGE, y); y += words.height + 28f
    }
    if (t.under.isNotEmpty()) c.put(block(t.under.uppercase(), mono(f, 28f, 0xCCFFFFFF.toInt()), left, 3), EDGE, if (t.quote.isEmpty()) bottom - 120f else y)
}

/** Cream paper, the words in serif italic, and the cover as a small plate, like a pulled quote on a page of a book. */
private fun paperLook(c: Canvas, t: CardText, art: Bitmap?, tone: Tone, f: Fonts) {
    val ink = 0xFF1D1912.toInt()
    c.drawColor(0xFFF3ECDA.toInt())
    val r = java.util.Random(7)
    val grain = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
    grain.setPixels(IntArray(256 * 256) { if (r.nextInt(3) == 0) 0x0D000000 else 0 }, 0, 256, 0, 0, 256, 256)
    c.drawPaint(Paint().apply { shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) })
    val full = W - 2 * EDGE.toInt()
    val accent = ColorUtils.blendARGB(tone.deep, 0xFFB8532F.toInt(), .35f)
    val cw = if (t.quote.isEmpty()) 460f else if (t.coverRatio > 1f) 200f else 260f
    val ch = cw * t.coverRatio
    if (t.quote.isNotEmpty()) {
        c.put(block("“", serif(f, 280f, accent), 200, 1), EDGE - 8f, 40f)
        val foot = H - EDGE - ch
        val words = fit(t.quote, serif(f, 84f, ink), full, (foot - 300f - 60f).toInt(), 84f, 38f)
        c.put(words, EDGE, 250f + ((foot - 300f - 60f) - words.height).coerceAtLeast(0f) / 2f)
        c.drawRect(EDGE, foot - 36f, W - EDGE, foot - 34f, Paint().apply { color = 0x401D1912 })
        var x = EDGE
        if (art != null) { c.plate(art, RectF(x, foot, x + cw, foot + ch), 10f, 0xFFFFFFFF.toInt(), 22f); x += cw + 40f }
        val room = (W - EDGE - x).toInt()
        val kick = kicker(t)?.let { block(it.uppercase(), mono(f, 22f, accent), room, 2) }
        val title = block(t.title, sans(f, 46f, 740, ink), room, 3)
        val under = if (t.under.isEmpty()) null else block(t.under.uppercase(), mono(f, 24f, 0x991D1912.toInt()), room, 2)
        val head = kick?.let { it.height + 12 } ?: 0
        val tall = head + title.height + (under?.let { it.height + 12 } ?: 0)
        val y = foot + (ch - tall) / 2f
        kick?.let { c.put(it, x, y) }
        c.put(title, x, y + head)
        under?.let { c.put(it, x, y + head + title.height + 12) }
    } else {
        val kick = kicker(t)?.let { block(it, serif(f, 52f, accent), full, 1) }
        val title = block(t.title, serif(f, 78f, ink), full, 3)
        val under = if (t.under.isEmpty()) null else block(t.under.uppercase(), mono(f, 28f, 0x991D1912.toInt()), full, 2)
        val all = (if (art != null) ch + 70f else 0f) + (kick?.let { it.height + 18 } ?: 0) + title.height + (under?.let { it.height + 14 } ?: 0)
        var y = ((H - all) / 2f).coerceAtLeast(EDGE)
        if (art != null) { c.plate(art, RectF((W - cw) / 2, y, (W + cw) / 2, y + ch), 12f, 0xFFFFFFFF.toInt(), 30f); y += ch + 70f }
        kick?.let { c.put(it, EDGE, y); y += it.height + 18 }
        c.put(title, EDGE, y)
        under?.let { c.put(it, EDGE, y + title.height + 14) }
    }
}

/** The cover as a thing on a table: a book with its pages and hinge, a print with a white border and tape, a sleeve with its record. */
private fun objectLook(c: Canvas, t: CardText, art: Bitmap?, tone: Tone, f: Fonts) {
    val ink = ColorUtils.blendARGB(tone.deep, 0xFF000000.toInt(), .35f)
    c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, H.toFloat(), tone.pale, ColorUtils.blendARGB(tone.pale, tone.bright, .35f), Shader.TileMode.CLAMP) })
    val full = W - 2 * EDGE.toInt()
    val hasWords = t.quote.isNotEmpty()
    var top = 110f
    if (hasWords) {
        val words = fit(t.quote, serif(f, 66f, ink), full, 380, 66f, 36f)
        c.put(words, EDGE, top); top += words.height + 40f
    }
    val caption = block(t.title, sans(f, 52f, 760, ink), full, 2)
    val under = if (t.under.isEmpty()) null else block(t.under.uppercase(), mono(f, 26f, ColorUtils.setAlphaComponent(ink, 170)), full, 2)
    val capH = caption.height + (under?.let { it.height + 10 } ?: 0)
    val roomH = H - EDGE - capH - 40f - top
    val ratio = t.coverRatio
    val ch = minOf(roomH * .86f, if (ratio >= 1f) 640f else 520f)
    val cw = ch / ratio
    val cx = W / 2f; val cy = top + roomH / 2f
    c.save()
    c.rotate(if (t.kind == Kind.Film || t.kind == Kind.Recipe) 4f else -5f, cx, cy)
    val r = RectF(cx - cw / 2, cy - ch / 2, cx + cw / 2, cy + ch / 2)
    when (t.kind) {
        Kind.Book -> {
            c.drawRoundRect(RectF(r.left + 10, r.top + 8, r.right + 18, r.bottom + 10), 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFE7D6.toInt() })
            c.plate(art, r, 12f, tone.deep)
            c.drawRect(r.left, r.top, r.left + 26f, r.bottom, Paint().apply { shader = LinearGradient(r.left, 0f, r.left + 26f, 0f, 0x59000000, 0, Shader.TileMode.CLAMP) })
            c.drawRect(r.left + 16f, r.top, r.left + 18f, r.bottom, Paint().apply { color = 0x38FFFFFF })
        }
        Kind.Track -> {
            val d = cw * .96f
            val dc = PointF(r.right - d * .38f, cy)
            c.drawCircle(dc.x, dc.y, d / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF121214.toInt(); setShadowLayer(24f, 0f, 10f, 0x59000000) })
            val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f; color = 0x22FFFFFF }
            var g = d * .22f
            while (g < d / 2 - 8f) { c.drawCircle(dc.x, dc.y, g, groove); g += 9f }
            c.drawCircle(dc.x, dc.y, d * .17f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tone.bright })
            c.drawCircle(dc.x, dc.y, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF121214.toInt() })
            c.plate(art, r, 8f, tone.deep)
        }
        else -> {
            // a print: white border, a little tape
            val b = 18f
            c.plate(null, RectF(r.left - b, r.top - b, r.right + b, r.bottom + b), 6f, 0xFFFFFFFF.toInt())
            if (art != null) cover(c, art, r, 2f)
            for (dx in listOf(-1f, 1f)) {
                c.save(); c.rotate(dx * 38f, cx + dx * (cw / 2 - 20f), r.top - b + 6f)
                c.drawRect(cx + dx * (cw / 2 - 20f) - 70f, r.top - b - 18f, cx + dx * (cw / 2 - 20f) + 70f, r.top - b + 30f, Paint().apply { color = ColorUtils.setAlphaComponent(tone.bright, 170) })
                c.restore()
            }
        }
    }
    c.restore()
    val y0 = H - EDGE - capH
    c.put(caption, EDGE, y0)
    under?.let { c.put(it, EDGE, y0 + caption.height + 10) }
}

/** Google Sans Flex with its rounded axis turned up: the card's own voice. */
private fun flexRound(f: Fonts, size: Float, wght: Int, color: Int, wdth: Int = 100) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = f.sans; fontVariationSettings = "'wght' $wght, 'wdth' $wdth, 'ROND' 100"; textSize = size; this.color = color
}

/**
 * Panel: a Material card. The coloured ground carries one big rounded surface; on it the artwork sits in a real Material shape chosen by its
 * proportions (never by chance), the title is set large in rounded Google Sans Flex, the maker sits in a tonal pill and the words in a
 * rounded tonal container of their own.
 */
private fun panelLook(c: Canvas, t: CardText, art: Bitmap?, tone: Tone, f: Fonts) {
    val ms = androidx.compose.material3.MaterialShapes
    val ground = tone.deep
    val surface = ColorUtils.blendARGB(tone.pale, 0xFFFFFFFF.toInt(), .4f)
    val ink = ColorUtils.blendARGB(tone.deep, 0xFF000000.toInt(), .55f)
    val tonal = ColorUtils.setAlphaComponent(tone.bright, 70)
    c.drawColor(ground)
    val m = 44f
    val pad = 60f
    val card = RectF(m, m, W - m, H - m)
    c.drawRoundRect(card, 104f, 104f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface })
    val full = (card.width() - 2 * pad).toInt()
    val x0 = card.left + pad

    fun pill(text: String, y: Float, size: Float, wght: Int): Float {
        val l = block(text.uppercase(), flexRound(f, size, wght, ink, 105).apply { letterSpacing = .06f }, full - 56, 1)
        val w = l.getLineWidth(0) + 56f
        val h = l.height + 28f
        c.drawRoundRect(RectF(x0, y, x0 + w, y + h), h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tonal })
        c.put(l, x0 + 28f, y + 14f)
        return h
    }

    val kindText = kindLabel(t.kind)
    val title = fit(t.title, flexRound(f, 104f, 820, ink, 112), full, 330, 104f, 52f)
    val words = if (t.quote.isEmpty()) null else fit(t.quote, flexRound(f, 40f, 480, ink), full - 72, 250, 40f, 28f)
    val kindH = 26f * 1.4f + 28f
    val underH = if (t.under.isEmpty()) 0f else 26f * 1.4f + 28f + 18f
    val wordsH = words?.let { it.height + 72f + 28f } ?: 0f
    val used = kindH + 30f + title.height + 20f + underH + wordsH
    val room = card.height() - 2 * pad - used - 36f
    var y = card.top + pad
    pill(kindText, y, 26f, 650)
    y += kindH + 30f
    if (art != null) {
        val cover = t.kind == Kind.Film || t.kind == Kind.Book || t.kind == Kind.Track
        val ratio = art.height.toFloat() / art.width
        val pick = java.util.Random(t.title.hashCode().toLong()).nextInt(3)
        // arches for tall photographs, pills for wide ones, near-round cookies for covers and sleeves (they keep every corner that matters),
        // and for a square-ish photograph one of a few regular shapes, the same one every time for the same title
        val poly = when {
            cover -> if (pick == 0) ms.Cookie12Sided else if (pick == 1) ms.Cookie9Sided else ms.Cookie12Sided
            ratio >= 1.15f -> ms.Arch
            ratio <= .75f -> ms.Pill
            ratio <= .9f -> ms.Oval
            else -> listOf(ms.Cookie9Sided, ms.Clover4Leaf, ms.Flower)[pick]
        }
        val maxH = room.coerceIn(H * .24f, H * .5f)
        var sw = full.toFloat()
        var sh: Float
        if (cover || (ratio > .9f && ratio < 1.15f)) { // a cover or poster is cropped to the regular shape (a little of its edge is lost), never stretched to fit it
            sh = minOf(maxH, sw); sw = sh }
        else if (poly === ms.Arch) { sh = minOf(maxH, sw * 1.2f); sw = minOf(sw, sh / 1.1f) }
        else { sh = minOf(maxH, sw * .62f) }
        val rect = RectF(card.centerX() - sw / 2f, y, card.centerX() + sw / 2f, y + sh)
        val path = Path()
        poly.toPath(path)
        val bb = RectF()
        path.computeBounds(bb, true)
        val mx = android.graphics.Matrix()
        mx.setRectToRect(bb, rect, android.graphics.Matrix.ScaleToFit.FILL)
        path.transform(mx)
        c.save()
        c.clipPath(path)
        c.drawBitmap(art, cropOf(art, rect.width(), rect.height()), rect, Paint(Paint.FILTER_BITMAP_FLAG))
        c.restore()
        y += sh + 36f
    }
    c.put(title, x0, y); y += title.height + 20f
    if (t.under.isNotEmpty()) { y += pill(t.under, y, 26f, 560) + 18f }
    words?.let {
        val box = RectF(x0, y, x0 + full, y + it.height + 72f)
        c.drawRoundRect(box, 56f, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tonal })
        c.put(it, x0 + 36f, y + 36f)
    }
}

/** A ticket torn along a dashed line: the cover and title above, the words and a barcode on the stub. */
private fun ticketLook(c: Canvas, t: CardText, art: Bitmap?, tone: Tone, f: Fonts) {
    c.drawColor(tone.deep)
    val ink = 0xFF1D1912.toInt()
    val paper = 0xFFF4ECD9.toInt()
    val tk = RectF(64f, 130f, W - 64f, H - 130f)
    val tear = tk.top + (tk.height()) * .62f
    c.drawRoundRect(tk, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper; setShadowLayer(36f, 0f, 14f, 0x66000000) })
    // the notches where the stub tears off
    val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tone.deep }
    c.drawCircle(tk.left, tear, 36f, hole); c.drawCircle(tk.right, tear, 36f, hole)
    c.drawLine(tk.left + 60f, tear, tk.right - 60f, tear, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x661D1912; strokeWidth = 3f; style = Paint.Style.STROKE; pathEffect = android.graphics.DashPathEffect(floatArrayOf(16f, 12f), 0f)
    })
    val x0 = tk.left + 56f
    val inner = (tk.width() - 112f).toInt()
    c.put(block(kindLabel(t.kind), mono(f, 26f, 0x991D1912.toInt()), inner, 1), x0, tk.top + 50f)
    val ch = 330f.coerceAtMost(tear - tk.top - 170f)
    val cw = if (art != null) ch / t.coverRatio else 0f
    val top = tk.top + 120f
    if (art != null) cover(c, art, RectF(x0, top, x0 + cw, top + ch), 14f)
    val tx = x0 + if (art != null) cw + 40f else 0f
    val room = (tk.right - 56f - tx).toInt()
    val title = fit(t.title, sans(f, 76f, 800, ink), room, (ch - 60f).toInt(), 76f, 38f)
    c.put(title, tx, top)
    if (t.under.isNotEmpty()) c.put(block(t.under.uppercase(), mono(f, 24f, 0x991D1912.toInt()), room, 3), tx, top + title.height + 16f)
    // the stub
    val sy = tear + 52f
    val sh = tk.bottom - 56f - sy
    val bars = 150f
    val wordsW = (inner - bars - 40f).toInt()
    if (t.quote.isNotEmpty()) c.put(fit(t.quote, serif(f, 48f, ink), wordsW, sh.toInt(), 48f, 30f), x0, sy)
    else c.put(block(kindLabel(t.kind), sans(f, 64f, 800, ink), wordsW, 2), x0, sy)
    val seed = java.util.Random(t.title.hashCode().toLong())
    val bp = Paint().apply { color = ink }
    var bx = tk.right - 56f - bars
    while (bx < tk.right - 56f - 2f) { val w = (2 + seed.nextInt(4)).toFloat(); c.drawRect(bx, sy, bx + w, sy + sh.coerceAtMost(150f), bp); bx += w + 2f + seed.nextInt(4) }
}

private fun renderCard(ctx: Context, t: CardText, art: Bitmap?, a: Int, b: Int, look: Look): Bitmap {
    val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    val f = Fonts(ctx.resources.getFont(R.font.instrumentserif_italic), ctx.resources.getFont(R.font.googlesansflex))
    val tone = toneOf(art, a)
    when (if (look == Look.Auto) autoLook(art) else look) {
        Look.Poster -> posterLook(c, t, art, tone, f)
        Look.Paper -> paperLook(c, t, art, tone, f)
        Look.Object -> objectLook(c, t, art, tone, f)
        Look.Panel -> panelLook(c, t, art, tone, f)
        Look.Ticket -> ticketLook(c, t, art, tone, f)
        Look.Frosted -> glassLook(c, t, art, a, b, false, f)
        else -> glassLook(c, t, art, a, b, true, f)
    }
    return out
}

/** Artwork behind a pane of glass, the words in white over it. */
private fun glassLook(c: Canvas, t: CardText, art: Bitmap?, a: Int, b: Int, reeded: Boolean, f: Fonts) {
    ground(c, art, a, b, reeded)
    fun face(size: Float, wght: Int, color: Int) = sans(f, size, wght, color)
    val quoted = serif(f, 100f, -1)
    val white = -1
    val dim = 0xC7FFFFFF.toInt()
    val full = W - 2 * EDGE.toInt()

    if (t.quote.isNotEmpty()) {
        // the words first, as large as they can be and still fit
        val room = 800
        var size = 100f
        quoted.textSize = size
        var words = block(t.quote, quoted, full)
        while (words.height > room && size > 40f) { size -= 4f; quoted.textSize = size; words = block(t.quote, quoted, full) }
        if (words.height > room) words = block(t.quote, quoted, full, (room / (words.height / words.lineCount)))
        c.put(words, EDGE, 120f + (room - words.height).coerceAtLeast(0) / 2f)
        // then what they are from, along the foot
        val cw = if (t.coverRatio > 1f) 160f else if (t.coverRatio < 1f) 240f else 200f
        val ch = cw * t.coverRatio
        val foot = H - EDGE
        var x = EDGE
        if (art != null) { cover(c, art, RectF(x, foot - ch, x + cw, foot), 24f); x += cw + 36f }
        val room2 = (W - EDGE - x).toInt()
        val title = block(t.title, face(48f, 700, white), room2, 2)
        val under = if (t.under.isEmpty()) null else block(t.under, face(34f, 450, dim), room2, 2)
        val tall = title.height + (under?.let { it.height + 8 } ?: 0)
        val top = if (art != null) foot - ch / 2 - tall / 2f else foot - tall
        c.put(title, x, top)
        under?.let { c.put(it, x, top + title.height + 8) }
    } else {
        // no words: the cover is the card
        val cw = if (t.coverRatio > 1f) 560f else if (t.coverRatio < 1f) W - 2 * EDGE else 780f
        val ch = cw * t.coverRatio
        val title = block(t.title, face(66f, 750, white), full, 3)
        val under = if (t.under.isEmpty()) null else block(t.under, face(38f, 450, dim), full, 2)
        val words = title.height + (under?.let { it.height + 12 } ?: 0)
        val all = (if (art != null) ch + 64f else 0f) + words
        var y = ((H - all) / 2f).coerceAtLeast(EDGE / 2)
        if (art != null) { cover(c, art, RectF((W - cw) / 2, y, (W + cw) / 2, y + ch), 36f); y += ch + 64f }
        c.put(title, EDGE, y)
        under?.let { c.put(it, EDGE, y + title.height + 12) }
    }
}

private fun send(ctx: Context, file: File, title: String) {
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
    val intent = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intent.clipData = android.content.ClipData.newRawUri(title, uri)
    runCatching { ctx.startActivity(Intent.createChooser(intent, "Share as image").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
}

/** Preview, choose the glass, send. */
@Composable
fun ShareCardSheet(note: Note, b: Block, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var look by remember { mutableStateOf(Look.Auto) }
    var sending by remember { mutableStateOf(false) }
    val a = cs.primaryContainer.toArgb()
    val z = cs.tertiaryContainer.toArgb()
    val card by produceState<Bitmap?>(null, b.id, look) {
        value = withContext(Dispatchers.Default) { runCatching { renderCard(ctx, cardText(note, b), decode(b.path), a, z, look) }.getOrNull() }
    }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(440.dp).aspectRatio(W.toFloat() / H), contentAlignment = Alignment.Center) {
                val shown = card
                if (shown == null) LoadingIndicator()
                else Image(shown.asImageBitmap(), "Preview of the card", Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)))
            }
            Row(Modifier.padding(top = 12.dp).fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (l in Look.values()) FilterChip(look == l, { look = l }, { Text(l.label) })
            }
            Button(
                onClick = {
                    val bmp = card ?: return@Button
                    sending = true
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
                                // earlier cards are not kept around
                                dir.listFiles()?.filter { it.name.startsWith("card-") }?.forEach { it.delete() }
                                File(dir, "card-${System.currentTimeMillis()}.png").also { f -> f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                            }.getOrNull()
                        }
                        sending = false
                        if (file != null) send(ctx, file, b.title.ifBlank { note.title })
                    }
                },
                enabled = card != null && !sending,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Share") }
        }
    }
}
