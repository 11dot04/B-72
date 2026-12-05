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

private class CardText(val title: String, val under: String, val quote: String, val coverRatio: Float)

private fun cardText(note: Note, b: Block) = CardText(
    title = b.title.ifBlank { note.title }.ifBlank { "Untitled" },
    under = b.recSub(),
    quote = (if (b.kind == Kind.Track) b.field("lyric") else b.body).trim().take(600),
    // height over width: sleeves are square, posters and jackets upright, food wide
    coverRatio = when (b.kind) { Kind.Book, Kind.Film -> 1.5f; Kind.Recipe -> .75f; else -> 1f },
)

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

private fun renderCard(ctx: Context, t: CardText, art: Bitmap?, a: Int, b: Int, reeded: Boolean): Bitmap {
    val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    ground(c, art, a, b, reeded)

    val serif = ctx.resources.getFont(R.font.instrumentserif_italic)
    val sans = ctx.resources.getFont(R.font.googlesansflex)
    fun face(size: Float, wght: Int, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = sans; fontVariationSettings = "'wght' $wght"; textSize = size; this.color = color
    }
    val quoted = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = serif; color = -1 }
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
    return out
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
    var reeded by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    val a = cs.primaryContainer.toArgb()
    val z = cs.tertiaryContainer.toArgb()
    val card by produceState<Bitmap?>(null, b.id, reeded) {
        value = withContext(Dispatchers.Default) { runCatching { renderCard(ctx, cardText(note, b), decode(b.path), a, z, reeded) }.getOrNull() }
    }
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(440.dp).aspectRatio(W.toFloat() / H), contentAlignment = Alignment.Center) {
                val shown = card
                if (shown == null) LoadingIndicator()
                else Image(shown.asImageBitmap(), "Preview of the card", Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(reeded, { reeded = true }, { Text("Reeded glass") })
                FilterChip(!reeded, { reeded = false }, { Text("Frosted glass") })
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
