package com.b72.keep_canvas.data

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** One subject ML Kit found: a confidence mask (0..1) for the rectangle x, y, w, h of the picture. */
class Subj(val mask: FloatArray, val x: Int, val y: Int, val w: Int, val h: Int)

class Upright(val bmp: Bitmap, val pix: IntArray, val subjects: List<Subj>) {
    val w get() = bmp.width
    val h get() = bmp.height
}

/** The result of cutting a subject out of a photo; the same keys the old app stored with the block. */
class Cut(val path: String, val box: List<Double>, val aspect: Double, val frac: Double, val ok: Boolean, val why: String)

/** Version of the cut-out recipe. Bumping it makes every photo be cut again (with the pop-out quality gate). */
const val CUT_VERSION = 4

/**
 * Is this cut-out good enough to break out of a shape? One whole subject, crisp edges, clear of the frame and neither tiny
 * nor huge. Anything else (a pool table that is the whole picture, a dessert in pieces, a blurry mask) stays a plain photo.
 */
private class Quality(val why: String, val main: IntArray?, val l: Int, val t: Int, val r: Int, val b: Int, val area: Int) {
    val ok get() = why.isEmpty()
}

private fun judge(a: FloatArray, w: Int, h: Int): Quality {
    val lab = IntArray(w * h)
    val stack = IntArray(w * h)
    val areas = ArrayList<Int>()
    val bbox = ArrayList<IntArray>()
    areas.add(0); bbox.add(intArrayOf(0, 0, 0, 0))
    for (start in 0 until w * h) {
        if (a[start] <= .5f || lab[start] != 0) continue
        val id = areas.size
        var sp = 0
        stack[sp++] = start; lab[start] = id
        var n = 0; var l = w; var t = h; var r = 0; var bt = 0
        while (sp > 0) {
            val i = stack[--sp]
            n++
            val x = i % w; val y = i / w
            if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bt) bt = y
            if (x > 0 && a[i - 1] > .5f && lab[i - 1] == 0) { lab[i - 1] = id; stack[sp++] = i - 1 }
            if (x < w - 1 && a[i + 1] > .5f && lab[i + 1] == 0) { lab[i + 1] = id; stack[sp++] = i + 1 }
            if (y > 0 && a[i - w] > .5f && lab[i - w] == 0) { lab[i - w] = id; stack[sp++] = i - w }
            if (y < h - 1 && a[i + w] > .5f && lab[i + w] == 0) { lab[i + w] = id; stack[sp++] = i + w }
        }
        areas.add(n); bbox.add(intArrayOf(l, t, r, bt))
    }
    val tiny = (w * h * .004).toInt()
    var best = 0
    for (i in 1 until areas.size) if (areas[i] > areas[best]) best = i
    if (best == 0) return Quality("no subject found", null, 0, 0, 0, 0, 0)
    val total = areas.drop(1).filter { it >= tiny }.sum().coerceAtLeast(1)
    val second = areas.drop(1).filterIndexed { i, _ -> i + 1 != best }.maxOrNull() ?: 0
    val bb = bbox[best]
    val area = areas[best]
    val bw = (bb[2] - bb[0] + 1).toFloat() / w
    val bh = (bb[3] - bb[1] + 1).toFloat() / h
    val edge = .015f
    val touchL = bb[0] < w * edge; val touchR = bb[2] > w * (1 - edge); val touchT = bb[1] < h * edge; val touchB = bb[3] > h * (1 - edge)
    val touches = listOf(touchL, touchR, touchT, touchB).count { it }
    // mean confidence of the pixels inside the subject: a blurry or unsure mask hovers near the .5 threshold
    var conf = 0.0
    for (i in 0 until w * h) if (lab[i] == best) conf += a[i]
    conf /= area
    val solid = area.toFloat() / ((bb[2] - bb[0] + 1).toFloat() * (bb[3] - bb[1] + 1))
    val frac = area.toFloat() / (w * h)
    val why = when {
        area < total * .8f || second >= area * .35f -> "more than one subject"
        frac < .05f -> "subject is too small"
        bw > .88f || bh > .93f || frac > .6f -> "subject fills the photo"
        touchL && touchR -> "subject spans the whole width"
        touches > 2 -> "subject runs off the edges"
        solid < .22f -> "subject is thin or scattered"
        conf < .85 -> "edges are uncertain"
        else -> ""
    }
    return Quality(why, lab.also { for (i in it.indices) it[i] = if (it[i] == best) 1 else 0 }, bb[0], bb[1], bb[2], bb[3], area)
}

object Seg {
    private val client by lazy {
        SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder()
                .enableMultipleSubjects(SubjectSegmenterOptions.SubjectResultOptions.Builder().enableConfidenceMask().build())
                .build(),
        )
    }

    /** Null when the model could not run (for example it is still downloading); an empty list when no subject was found. */
    suspend fun run(src: String): Upright? {
        val loaded = Images.load(src, 1024)?.asAndroidBitmap() ?: return null
        val bmp = withContext(Dispatchers.Default) {
            val soft = loaded.copy(Bitmap.Config.ARGB_8888, false)
            if (soft.width > 1100) Bitmap.createScaledBitmap(soft, 1024, (soft.height * 1024f / soft.width).roundToInt().coerceAtLeast(1), true) else soft
        }
        val result = runCatching { client.process(InputImage.fromBitmap(bmp, 0)).await() }.getOrNull() ?: return null
        val subs = result.subjects.mapNotNull { s ->
            val m = s.confidenceMask ?: return@mapNotNull null
            if (m.remaining() < s.width * s.height) return@mapNotNull null
            val arr = FloatArray(s.width * s.height)
            m.duplicate().get(arr)
            Subj(arr, s.startX, s.startY, s.width, s.height)
        }
        val pix = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pix, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return Upright(bmp, pix, subs)
    }
}

private fun save(px: IntArray, w: Int, h: Int, file: File) {
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(px, 0, w, 0, 0, w, h)
    file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
}

/**
 * The subject of a photo on a transparent background, so titles can sit behind it and the note page can let it
 * break out of a shape. Failure (null) means "try again later"; success with null means "no clear subject".
 */
suspend fun makeCut(src: String, dir: File): Result<Cut?> = withContext(Dispatchers.Default) {
    val up = Seg.run(src) ?: return@withContext Result.failure(IllegalStateException("segmentation unavailable"))
    val w = up.w
    val h = up.h
    val a = FloatArray(w * h)
    for (s in up.subjects) for (y in 0 until s.h) {
        val gy = s.y + y
        if (gy < 0 || gy >= h) continue
        for (x in 0 until s.w) {
            val gx = s.x + x
            if (gx < 0 || gx >= w) continue
            val v = s.mask[y * s.w + x]
            val i = gy * w + gx
            if (v > a[i]) a[i] = v
        }
    }
    var n = 0
    var l = w
    var t = h
    var r = 0
    var bt = 0
    for (y in 0 until h) for (x in 0 until w) if (a[y * w + x] > .5f) { n++; l = min(l, x); r = max(r, x); t = min(t, y); bt = max(bt, y) }
    if (n.toDouble() / (w * h) < .03) return@withContext Result.success(null)
    val q = judge(a, w, h)
    if (q.ok && q.main != null) {
        // a good cut keeps only the one subject: stray fragments are wiped before the feathering
        for (i in 0 until w * h) if (a[i] > .5f && q.main[i] == 0) a[i] = 0f
        l = q.l; t = q.t; r = q.r; bt = q.b; n = q.area
    }
    val frac = n.toDouble() / (w * h)

    // pull the mask in by a pixel (drops the background-coloured fringe), then feather it
    val e = FloatArray(w * h)
    for (y in 1 until h - 1) for (x in 1 until w - 1) {
        val i = y * w + x
        e[i] = min(min(a[i], a[i - 1]), min(min(a[i + 1], a[i - w]), a[i + w]))
    }
    val blur = FloatArray(w * h)
    for (y in 0 until h) for (x in 1 until w - 1) { val i = y * w + x; blur[i] = (e[i - 1] + 2 * e[i] + e[i + 1]) / 4f }
    for (y in 1 until h - 1) for (x in 0 until w) { val i = y * w + x; a[i] = (blur[i - w] + 2 * blur[i] + blur[i + w]) / 4f }

    val px = IntArray(w * h)
    for (i in 0 until w * h) {
        val al = (((a[i] - .25f) / .6f).coerceIn(0f, 1f) * 255f).roundToInt()
        px[i] = (al shl 24) or (up.pix[i] and 0xFFFFFF)
    }
    val f = File(dir, "cut_${System.nanoTime()}.png")
    save(px, w, h, f)
    Result.success(Cut(f.absolutePath, listOf(l.toDouble() / w, t.toDouble() / h, (r + 1).toDouble() / w, (bt + 1).toDouble() / h), w.toDouble() / h, frac, q.ok, q.why))
}

/** Approximate distance from every pixel to the nearest foreground pixel (two-pass chamfer). */
private fun distance(fg: ByteArray, w: Int, h: Int): FloatArray {
    val d = FloatArray(w * h) { if (fg[it].toInt() == 1) 0f else 1e9f }
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        var v = d[i]
        if (x > 0) v = min(v, d[i - 1] + 1)
        if (y > 0) {
            v = min(v, d[i - w] + 1)
            if (x > 0) v = min(v, d[i - w - 1] + 1.414f)
            if (x < w - 1) v = min(v, d[i - w + 1] + 1.414f)
        }
        d[i] = v
    }
    for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) {
        val i = y * w + x
        var v = d[i]
        if (x < w - 1) v = min(v, d[i + 1] + 1)
        if (y < h - 1) {
            v = min(v, d[i + w] + 1)
            if (x < w - 1) v = min(v, d[i + w + 1] + 1.414f)
            if (x > 0) v = min(v, d[i + w - 1] + 1.414f)
        }
        d[i] = v
    }
    return d
}

/**
 * A subject is a sticker only if it is one clear thing standing in the photo. A mask that is most of the picture, runs off most of its edges,
 * is scattered or unsure is a scene, not a subject, and the photo becomes a stamp instead.
 */
private fun worthASticker(up: Upright, s: Subj): Boolean {
    val full = FloatArray(up.w * up.h)
    var n = 0
    for (y in 0 until s.h) {
        val gy = s.y + y
        if (gy < 0 || gy >= up.h) continue
        for (x in 0 until s.w) {
            val gx = s.x + x
            if (gx < 0 || gx >= up.w) continue
            val v = s.mask[y * s.w + x]
            full[gy * up.w + gx] = v
            if (v > .5f) n++
        }
    }
    val frac = n.toDouble() / (up.w * up.h)
    if (frac < .02 || frac > .6) return false
    if (s.w > up.w * .88f && s.h > up.h * .93f) return false
    val q = judge(full, up.w, up.h)
    return q.why !in setOf("subject fills the photo", "subject spans the whole width", "subject runs off the edges", "subject is thin or scattered", "edges are uncertain")
}

/** One die-cut sticker (the subject plus a white outline) per subject found in the photo; null if the model could not run. */
suspend fun makeStickers(src: String, dir: File): List<String>? = withContext(Dispatchers.Default) {
    val up = Seg.run(src) ?: return@withContext null
    val out = mutableListOf<String>()
    for (s in up.subjects) {
        if (s.w < 24 || s.h < 24) continue
        if (!worthASticker(up, s)) continue
        val r = max(5, (min(s.w, s.h) * .045f).roundToInt())
        val pad = r + 2
        val sw = s.w + 2 * pad
        val sh = s.h + 2 * pad
        val fg = ByteArray(sw * sh)
        for (y in 0 until s.h) for (x in 0 until s.w) if (s.mask[y * s.w + x] > .5f) fg[(y + pad) * sw + x + pad] = 1
        val dist = distance(fg, sw, sh)
        val px = IntArray(sw * sh)
        for (y in 0 until sh) for (x in 0 until sw) {
            val i = y * sw + x
            val d = dist[i]
            if (d > r + .5f) continue
            if (fg[i].toInt() == 1) {
                val sx = x - pad
                val sy = y - pad
                val gx = s.x + sx
                val gy = s.y + sy
                if (gx < 0 || gy < 0 || gx >= up.w || gy >= up.h) continue
                val mv = ((s.mask[sy * s.w + sx] - .3f) / .4f).coerceIn(0f, 1f)
                val c = up.pix[gy * up.w + gx]
                fun ch(shift: Int) = (255 + (((c shr shift) and 0xFF) - 255) * mv).roundToInt().coerceIn(0, 255)
                px[i] = (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
            } else {
                val al = ((r + .5f - d).coerceIn(0f, 1f) * 255f).roundToInt()
                px[i] = (al shl 24) or 0xFFFFFF
            }
        }
        val f = File(dir, "s_${System.nanoTime()}_${out.size}.png")
        save(px, sw, sh, f)
        out.add(f.absolutePath)
    }
    out
}

/** The proportion of a stamp: a fifth taller than wide when upright, a fifth wider than tall when lying. */
const val STAMP_RATIO = 1.25f

/** Where on a photo a stamp was cut from, as fractions of the photo. */
class StampCrop(val l: Float, val t: Float, val r: Float, val b: Float) {
    fun text() = "$l,$t,$r,$b"
    companion object {
        fun parse(s: String?): StampCrop? {
            val p = s?.split(',')?.mapNotNull { it.trim().toFloatOrNull() } ?: return null
            return if (p.size == 4 && p[2] > p[0] && p[3] > p[1]) StampCrop(p[0], p[1], p[2], p[3]) else null
        }
    }
}

/** A stamp that was made: its file, the kept copy of its photo (also a path in the image folder) and where on that photo it was cut. */
class StampMade(val path: String, val src: String, val crop: StampCrop)

/**
 * The outline of a stamp: a rectangle with a bite out of every edge between its corners, like the perforation of a postage stamp.
 * The same shape is the hole a stamp leaves in its photo, so it is made in one place.
 */
fun stampOutline(w: Float, h: Float): android.graphics.Path {
    val path = android.graphics.Path().apply { addRect(0f, 0f, w, h, android.graphics.Path.Direction.CW) }
    val pitch = min(w, h) / 8f
    val nx = max(3, (w / pitch).roundToInt())
    val ny = max(3, (h / pitch).roundToInt())
    val r = pitch * .3f
    val bites = android.graphics.Path()
    for (i in 0 until nx) { val x = (i + .5f) * w / nx; bites.addCircle(x, 0f, r, android.graphics.Path.Direction.CW); bites.addCircle(x, h, r, android.graphics.Path.Direction.CW) }
    for (j in 0 until ny) { val y = (j + .5f) * h / ny; bites.addCircle(0f, y, r, android.graphics.Path.Direction.CW); bites.addCircle(w, y, r, android.graphics.Path.Direction.CW) }
    path.op(bites, android.graphics.Path.Op.DIFFERENCE)
    return path
}

/** A photo as it is meant to be seen (turned by its EXIF flag), at most [maxSide] on its longer side. */
private fun decodeUpright(path: String, maxSide: Int): Bitmap? = runCatching {
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, o)
    var ss = 1
    while (max(o.outWidth, o.outHeight) / (ss * 2) >= maxSide) ss *= 2
    var bm = android.graphics.BitmapFactory.decodeFile(path, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss }) ?: return@runCatching null
    val deg = when (runCatching { android.media.ExifInterface(path).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
    if (deg != 0f) bm = Bitmap.createBitmap(bm, 0, 0, bm.width, bm.height, android.graphics.Matrix().apply { postRotate(deg) }, true)
    bm
}.getOrNull()

/**
 * The part of a photo worth a stamp: a window of the stamp's proportion, upright or lying and at three sizes, that has the most going on in
 * it (light against dark, colour), a little drawn toward the thirds, away from blown-out sky and black. It is never more than three fifths
 * of the photo either way, so there is always plenty of photo left around the hole.
 */
fun pickStampCrop(bm: Bitmap): StampCrop {
    val k = 120f / max(bm.width, bm.height)
    val gw = max(24, (bm.width * k).roundToInt())
    val gh = max(24, (bm.height * k).roundToInt())
    val g = Bitmap.createScaledBitmap(bm, gw, gh, true)
    val px = IntArray(gw * gh)
    g.getPixels(px, 0, gw, 0, 0, gw, gh)
    val iw = gw + 1
    val s1 = DoubleArray(iw * (gh + 1))
    val s2 = DoubleArray(iw * (gh + 1))
    val ss = DoubleArray(iw * (gh + 1))
    val hsv = FloatArray(3)
    for (y in 0 until gh) {
        var r1 = 0.0; var r2 = 0.0; var rs = 0.0
        for (x in 0 until gw) {
            val c = px[y * gw + x]
            val l = (.2126 * android.graphics.Color.red(c) + .7152 * android.graphics.Color.green(c) + .0722 * android.graphics.Color.blue(c)) / 255.0
            android.graphics.Color.colorToHSV(c, hsv)
            r1 += l; r2 += l * l; rs += hsv[1].toDouble()
            val i = (y + 1) * iw + x + 1
            s1[i] = s1[i - iw] + r1; s2[i] = s2[i - iw] + r2; ss[i] = ss[i - iw] + rs
        }
    }
    fun box(a: DoubleArray, x0: Int, y0: Int, x1: Int, y1: Int) = a[y1 * iw + x1] - a[y0 * iw + x1] - a[y1 * iw + x0] + a[y0 * iw + x0]
    var best = -1.0
    var bx = 0; var by = 0; var bw = 0; var bh = 0
    val m = min(gw, gh)
    val step = max(1, m / 36)
    for (upright in booleanArrayOf(true, false)) for (f in floatArrayOf(.28f, .36f, .44f)) {
        val short = f * m
        val long = short * STAMP_RATIO
        val cw = (if (upright) short else long).roundToInt()
        val ch = (if (upright) long else short).roundToInt()
        if (cw < 6 || ch < 6 || cw > gw * .6f || ch > gh * .6f) continue
        var y = 0
        while (y + ch <= gh) {
            var x = 0
            while (x + cw <= gw) {
                val n = (cw * ch).toDouble()
                val mean = box(s1, x, y, x + cw, y + ch) / n
                val v = (box(s2, x, y, x + cw, y + ch) / n - mean * mean).coerceAtLeast(0.0)
                val sat = box(ss, x, y, x + cw, y + ch) / n
                var score = kotlin.math.sqrt(v) + .6 * sat
                if (mean > .93 || mean < .05) score *= .3
                val cx = (x + cw / 2f) / gw
                val cy = (y + ch / 2f) / gh
                val d = kotlin.math.hypot(min(kotlin.math.abs(cx - 1f / 3), kotlin.math.abs(cx - 2f / 3)), min(kotlin.math.abs(cy - 1f / 3), kotlin.math.abs(cy - 2f / 3)))
                score += .05 * (1 - min(1f, d / .4f))
                if (x == 0 || y == 0 || x + cw + step > gw || y + ch + step > gh) score -= .02
                if (score > best) { best = score; bx = x; by = y; bw = cw; bh = ch }
                x += step
            }
            y += step
        }
    }
    if (best < 0) {
        var cw = gw * .4f
        var ch = cw * STAMP_RATIO
        if (ch > gh * .8f) { ch = gh * .8f; cw = ch / STAMP_RATIO }
        return StampCrop((gw - cw) / 2 / gw, (gh - ch) / 2 / gh, (gw + cw) / 2 / gw, (gh + ch) / 2 / gh)
    }
    return StampCrop(bx.toFloat() / gw, by.toFloat() / gh, (bx + bw).toFloat() / gw, (by + bh).toFloat() / gh)
}

/** The stamp itself: the part of the photo inside [c], at the stamp's proportion, with the perforated outline and nothing else (the bites are see-through). */
fun renderStamp(photo: Bitmap, c: StampCrop, long: Int = 800): Bitmap {
    val sl = (c.l * photo.width).roundToInt().coerceIn(0, photo.width - 2)
    val st = (c.t * photo.height).roundToInt().coerceIn(0, photo.height - 2)
    val sr = (c.r * photo.width).roundToInt().coerceIn(sl + 1, photo.width)
    val sb = (c.b * photo.height).roundToInt().coerceIn(st + 1, photo.height)
    val upright = (sb - st) >= (sr - sl)
    val short = (long / STAMP_RATIO).roundToInt()
    val w = if (upright) short else long
    val h = if (upright) long else short
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(out)
    cv.drawPath(stampOutline(w.toFloat(), h.toFloat()), android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK })
    cv.drawBitmap(
        photo, android.graphics.Rect(sl, st, sr, sb), android.graphics.RectF(0f, 0f, w.toFloat(), h.toFloat()),
        android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN) },
    )
    return out
}

/**
 * A stamp is the artifact for a photo with no single subject: a piece of the photo, always in the same proportion and with the perforated edge of a
 * postage stamp. The photo is kept beside it (at most 2400 px on its long side) with the place the piece came from, so the stamp's page can show the
 * hole it left and the piece can be cut from somewhere else.
 */
suspend fun makeStamp(src: String, dir: File): StampMade? = withContext(Dispatchers.Default) {
    runCatching {
        val full = decodeUpright(src, 3000) ?: return@runCatching null
        val crop = pickStampCrop(full)
        val id = System.nanoTime()
        val keep = File(dir, "sp_$id.jpg")
        val k = 2400f / max(full.width, full.height)
        val kept = if (k < 1f) Bitmap.createScaledBitmap(full, (full.width * k).roundToInt(), (full.height * k).roundToInt(), true) else full
        keep.outputStream().use { kept.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val f = File(dir, "st_$id.png")
        f.outputStream().use { renderStamp(full, crop).compress(Bitmap.CompressFormat.PNG, 100, it) }
        StampMade(f.absolutePath, keep.absolutePath, crop)
    }.getOrNull()
}

/** Cuts a stamp again from somewhere else on its photo, writing over its file. */
suspend fun recutStamp(stampPath: String, src: File, crop: StampCrop): Boolean = withContext(Dispatchers.Default) {
    runCatching {
        val bm = decodeUpright(src.path, 2400) ?: return@runCatching false
        val tmp = File("$stampPath.tmp")
        tmp.outputStream().use { renderStamp(bm, crop).compress(Bitmap.CompressFormat.PNG, 100, it) }
        tmp.renameTo(File(stampPath))
    }.getOrDefault(false)
}

/**
 * A stamp made before stamps had their own look (a whole photo in a scalloped, rounded or ticket outline) is cut again, in place, from the middle of its
 * old picture, clear of the border and the corners the old outline took away. There is no source photo to keep, so it has no hole to show.
 */
suspend fun recutOldStamp(path: String): Boolean = withContext(Dispatchers.Default) {
    runCatching {
        val bm = android.graphics.BitmapFactory.decodeFile(path) ?: return@runCatching false
        val w = bm.width.toFloat(); val h = bm.height.toFloat()
        var cw = w * .46f
        var ch = cw * STAMP_RATIO
        if (ch > h * .8f) { ch = h * .8f; cw = ch / STAMP_RATIO }
        val crop = StampCrop((w - cw) / 2 / w, (h - ch) / 2 / h, (w + cw) / 2 / w, (h + ch) / 2 / h)
        val tmp = File("$path.tmp")
        tmp.outputStream().use { renderStamp(bm, crop, 640).compress(Bitmap.CompressFormat.PNG, 100, it) }
        tmp.renameTo(File(path))
    }.getOrDefault(false)
}
