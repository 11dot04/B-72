@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.INK_PAGE
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.InkData
import com.b72.keep_canvas.data.InkStroke
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Repo
import com.b72.keep_canvas.data.dbl
import com.b72.keep_canvas.data.imageDir
import com.b72.keep_canvas.data.newBlock
import com.b72.keep_canvas.data.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Strokes are kept in page units: the page is this many wide, however large the screen it was drawn on. */
private const val PAGE = INK_PAGE
private val WIDTHS = listOf(5f, 9f, 15f, 24f, 38f, 56f)

private val RED = Color(0xFFE53935)
private val YELLOW = Color(0xFFFDD835)
private val GREEN = Color(0xFF43A047)
private val BLUE = Color(0xFF1E88E5)
private val PURPLE = Color(0xFF8E24AA)
private val BROWN = Color(0xFF6D4C41)
private val DARK_INK = Color(0xFF1B1B1F)
private val LIGHT_INK = Color(0xFFE6E1E5)

/** Real pigments, the same on every theme. The first (null) is the automatic ink: dark on light paper, light on dark. */
private val INKS: List<Color?> = listOf(null, RED, YELLOW, GREEN, BLUE, PURPLE, BROWN)

private fun autoInk(paper: Color) = if (paper.luminance() > .5f) DARK_INK else LIGHT_INK

/** The paper colours on offer; null is the theme's own. */
private val PAPERS: List<Pair<String, Color?>> = listOf("Theme" to null, "White" to Color(0xFFFFFFFF), "Cream" to Color(0xFFF5EEDC), "Dark" to Color(0xFF16161A))
private val PATTERNS = listOf("Plain", "Grid", "Dotted", "Ruled")

/** x1, y1, x2, y2 for every line of the pattern inside the area [r]. The pattern goes on in every direction; ruled lines start below the top margin. */
private fun patternLines(p: Int, r: Rect): FloatArray {
    val out = ArrayList<Float>()
    if (p == 1) {
        var x = (floor(r.left / 50f) + 1f) * 50f
        while (x < r.right) { out.add(x); out.add(r.top); out.add(x); out.add(r.bottom); x += 50f }
        var y = (floor(r.top / 50f) + 1f) * 50f
        while (y < r.bottom) { out.add(r.left); out.add(y); out.add(r.right); out.add(y); y += 50f }
    } else if (p == 3) {
        var y = 120f + max(0f, ceil((r.top - 120f) / 56f)) * 56f
        while (y < r.bottom) { out.add(r.left); out.add(y); out.add(r.right); out.add(y); y += 56f }
    }
    return out.toFloatArray()
}

/** x, y for every dot of the dotted pattern inside [r]. */
private fun patternDots(r: Rect): FloatArray {
    val out = ArrayList<Float>()
    var y = (floor(r.top / 50f) + 1f) * 50f
    while (y < r.bottom) { var x = (floor(r.left / 50f) + 1f) * 50f; while (x < r.right) { out.add(x); out.add(y); x += 50f }; y += 50f }
    return out.toFloatArray()
}

private fun DrawScope.drawPattern(p: Int, r: Rect, color: Color) {
    if (p == 0) return
    if (p == 2) {
        val d = patternDots(r)
        drawPoints(List(d.size / 2) { Offset(d[it * 2], d[it * 2 + 1]) }, PointMode.Points, color, 5f, StrokeCap.Round)
    } else {
        val l = patternLines(p, r)
        var i = 0
        while (i < l.size) { drawLine(color, Offset(l[i], l[i + 1]), Offset(l[i + 2], l[i + 3]), 2f); i += 4 }
    }
}

private fun smooth(pts: List<Offset>): Path = Path().apply {
    if (pts.isEmpty()) return@apply
    moveTo(pts[0].x, pts[0].y)
    if (pts.size == 1) { lineTo(pts[0].x + .1f, pts[0].y); return@apply }
    for (i in 1 until pts.size) {
        val a = pts[i - 1]; val b = pts[i]
        quadraticTo(a.x, a.y, (a.x + b.x) / 2f, (a.y + b.y) / 2f)
    }
    lineTo(pts.last().x, pts.last().y)
}

/**
 * One stroke. A highlighter's ink is see-through and a marker's is solid, and both end square (a flat tip); a pen is round. A pen that follows
 * pressure or speed has [k], its width at each point as a share of [width].
 */
class Pen(val pts: List<Offset>, val color: Color, val width: Float, val k: FloatArray? = null, val tip: Int = 0) {
    val path: Path by lazy(LazyThreadSafetyMode.NONE) { smooth(pts) }
    val flat: Boolean get() = color.alpha < .9f || tip == 1
    val varies: Boolean get() = k != null && k.size == pts.size && pts.size >= 3
    val seeThrough: Boolean get() = color.alpha < .9f
    /** A pressure stroke as one filled outline, so its width flows instead of stepping from segment to segment. */
    val ribbon: Path by lazy(LazyThreadSafetyMode.NONE) { ribbonOf(relax(pts), blur(blur(k!!, 4), 3), width) }
    /** A see-through stroke cut where it crosses itself, so each pass lays its own layer of ink. */
    val chunks: List<Path> by lazy(LazyThreadSafetyMode.NONE) { chunksOf(pts, width) }
}

private fun relax(p: List<Offset>): List<Offset> =
    if (p.size < 3) p else List(p.size) { i -> if (i == 0 || i == p.size - 1) p[i] else Offset(p[i - 1].x * .25f + p[i].x * .5f + p[i + 1].x * .25f, p[i - 1].y * .25f + p[i].y * .5f + p[i + 1].y * .25f) }

private fun blur(k: FloatArray, r: Int): FloatArray = FloatArray(k.size) { i ->
    var s = 0f; var n = 0
    for (j in maxOf(0, i - r)..minOf(k.size - 1, i + r)) { s += k[j]; n++ }
    s / n
}

private fun ribbonOf(p: List<Offset>, k: FloatArray, width: Float): Path = Path().apply {
    val n = p.size
    val dx = FloatArray(n); val dy = FloatArray(n)
    for (i in 0 until n) {
        val a = p[maxOf(0, i - 1)]; val b = p[minOf(n - 1, i + 1)]
        var x = b.x - a.x; var y = b.y - a.y
        val l = kotlin.math.sqrt(x * x + y * y)
        if (l < 1e-4f) { x = if (i > 0) dx[i - 1] else 1f; y = if (i > 0) dy[i - 1] else 0f } else { x /= l; y /= l }
        dx[i] = x; dy[i] = y
    }
    fun h(i: Int) = width * k[i] / 2f
    moveTo(p[0].x - dy[0] * h(0), p[0].y + dx[0] * h(0))
    for (i in 1 until n) lineTo(p[i].x - dy[i] * h(i), p[i].y + dx[i] * h(i))
    val e = n - 1
    for (t in 1..7) {
        val a = t / 8f * Math.PI.toFloat(); val c = kotlin.math.cos(a); val s = kotlin.math.sin(a)
        lineTo(p[e].x + h(e) * (-dy[e] * c + dx[e] * s), p[e].y + h(e) * (dx[e] * c + dy[e] * s))
    }
    for (i in e downTo 0) lineTo(p[i].x + dy[i] * h(i), p[i].y - dx[i] * h(i))
    for (t in 1..7) {
        val a = t / 8f * Math.PI.toFloat(); val c = kotlin.math.cos(a); val s = kotlin.math.sin(a)
        lineTo(p[0].x + h(0) * (dy[0] * c - dx[0] * s), p[0].y + h(0) * (-dx[0] * c - dy[0] * s))
    }
    close()
}

private fun chunksOf(src: List<Offset>, w: Float): List<Path> {
    if (src.size < 3) return listOf(smooth(src))
    // a flat tip's ends reach half a width past the last point; chunks have butt ends, so the stroke's own two ends are extended
    fun push(a: Offset, b: Offset): Offset {
        val x = a.x - b.x; val y = a.y - b.y; val l = kotlin.math.sqrt(x * x + y * y)
        return if (l < 1e-4f) a else Offset(a.x + x / l * w / 2f, a.y + y / l * w / 2f)
    }
    val p = src.toMutableList()
    p[0] = push(p[0], p[1]); p[p.size - 1] = push(p[p.size - 1], p[p.size - 2])
    val s = FloatArray(p.size)
    for (i in 1 until p.size) s[i] = s[i - 1] + (p[i] - p[i - 1]).getDistance()
    val out = ArrayList<Path>()
    var c0 = 0
    for (i in 1 until p.size) {
        var j = c0
        while (j < i && s[i] - s[j] > w * 1.6f) {
            if ((p[i] - p[j]).getDistance() < w * .9f) {
                if (i - 1 > c0) out += smooth(p.subList(c0, i))
                c0 = i - 1
                break
            }
            j++
        }
    }
    out += smooth(p.subList(c0, p.size))
    return out
}

/** A stroke as it is drawn: one sweep for an even line, a run of rounded segments for one whose width changes. */
private fun DrawScope.drawPen(p: Pen) {
    if (p.varies) drawPath(p.ribbon, p.color)
    else if (p.seeThrough && p.pts.size >= 3) for (c in p.chunks) drawPath(c, p.color, style = Stroke(p.width, cap = StrokeCap.Butt, join = StrokeJoin.Round))
    else drawPath(p.path, p.color, style = Stroke(p.width, cap = if (p.flat) StrokeCap.Square else StrokeCap.Round, join = StrokeJoin.Round))
}

enum class Tool { Pen, Marker, Highlighter, Erase, Lasso }

/** Everything about a drawing in progress, so the small sheet and the full screen are two views of the same one. */
@Stable
class DrawState {
    var lines by mutableStateOf<List<Pen>>(emptyList())
    val undos = mutableStateListOf<List<Pen>>()
    val redos = mutableStateListOf<List<Pen>>()
    /** The stroke being drawn right now. */
    val live = mutableStateListOf<Offset>()
    /** The pen's width at each point of the stroke being drawn (a share of the pen's width). */
    val liveK = mutableStateListOf<Float>()
    /** Whether the pen thins and thickens with pressure (a stylus) or speed (a finger). */
    var pressure by mutableStateOf(true)
    /** Page height / width. */
    var aspect by mutableFloatStateOf(1f)
    var aspectSet = false
    /** Null until set: the theme's paper. */
    var paper by mutableStateOf<Color?>(null)
    var pattern by mutableIntStateOf(0)
    var ink by mutableIntStateOf(0)
    var thick by mutableIntStateOf(2)
    var tool by mutableStateOf(Tool.Pen)
    /** Once a stylus has drawn here, fingers only move the page, so a resting palm leaves no marks. */
    var stylusSeen = false
    /** A photo under the strokes (to draw over it, or to trace it), how solid it shows, and whether it stays in the saved picture. */
    var bgPath by mutableStateOf<String?>(null)
    var bgAlpha by mutableFloatStateOf(1f)
    var bgKeep by mutableStateOf(true)

    fun commit(next: List<Pen>) { undos.add(lines); redos.clear(); lines = next; sel = emptySet() }
    fun undo() { undos.removeLastOrNull()?.let { redos.add(lines); lines = it; sel = emptySet() } }
    fun redo() { redos.removeLastOrNull()?.let { undos.add(lines); lines = it; sel = emptySet() } }

    /** The lasso: the loop being drawn, the strokes it has picked (by place in [lines]), and how far they are being dragged. */
    val lasso = mutableStateListOf<Offset>()
    var sel by mutableStateOf<Set<Int>>(emptySet())
    var shift by mutableStateOf(Offset.Zero)

    /** The box around the picked strokes, where they sit now (dragging included). */
    fun selRect(): Rect? {
        var r: Rect? = null
        for (i in sel) {
            val p = lines.getOrNull(i) ?: continue
            val h = p.width / 2f
            for (q in p.pts) {
                val b = Rect(q.x - h + shift.x, q.y - h + shift.y, q.x + h + shift.x, q.y + h + shift.y)
                r = r?.let { Rect(minOf(it.left, b.left), minOf(it.top, b.top), maxOf(it.right, b.right), maxOf(it.bottom, b.bottom)) } ?: b
            }
        }
        return r
    }
    private fun moved(p: Pen, d: Offset) = Pen(p.pts.map { it + d }, p.color, p.width, p.k, p.tip)
    fun dropSel() { val keep = lines.filterIndexed { i, _ -> i !in sel }; commit(keep) }
    fun copySel() {
        val d = Offset(24f, 24f)
        val extra = lines.filterIndexed { i, _ -> i in sel }.map { moved(it, d) }
        val n = lines.size
        commit(lines + extra)
        sel = extra.indices.map { n + it }.toSet()
    }
    fun endLasso(grab: Boolean) {
        if (grab) {
            val d = shift; shift = Offset.Zero
            if (d.getDistance() > 0.5f) { val keep = sel; commit(lines.mapIndexed { i, p -> if (i in keep) moved(p, d) else p }); sel = keep }
        } else if (lasso.size >= 3) {
            val poly = lasso.toList()
            fun inside(o: Offset): Boolean {
                var c = false; var j = poly.size - 1
                for (i in poly.indices) {
                    if ((poly[i].y > o.y) != (poly[j].y > o.y) && o.x < (poly[j].x - poly[i].x) * (o.y - poly[i].y) / (poly[j].y - poly[i].y) + poly[i].x) c = !c
                    j = i
                }
                return c
            }
            sel = lines.indices.filter { i -> lines[i].pts.let { pts -> pts.count { inside(it) } * 2 >= pts.size } }.toSet()
        }
        lasso.clear()
    }

    /** What a stroke is drawn in with the pen as it is set now, on [paper]. */
    fun colorOn(paper: Color): Color {
        val base = INKS.getOrNull(ink) ?: if (tool == Tool.Highlighter) YELLOW else autoInk(paper)
        return if (tool == Tool.Highlighter) base.copy(alpha = .35f) else base
    }

    /** 1 for a marker's flat tip, else 0. */
    fun tipNow(): Int = if (tool == Tool.Marker) 1 else 0

    fun widthNow(): Float = WIDTHS[thick] * when (tool) { Tool.Marker -> 1.8f; Tool.Highlighter -> 3f; else -> 1f }

    /** New paper: strokes in the automatic ink follow it, so dark ink is not left on dark paper. */
    fun changePaper(to: Color?, theme: Color) {
        val from = paper ?: theme
        val now = to ?: theme
        val a = autoInk(from); val b = autoInk(now)
        if (a != b) {
            fun m(l: List<Pen>) = l.map { if (it.color == a) Pen(it.pts, b, it.width, it.k, it.tip) else it }
            lines = m(lines)
            for (i in undos.indices) undos[i] = m(undos[i])
            for (i in redos.indices) redos[i] = m(redos[i])
        }
        paper = to
    }
}

/** A profile made for something starts its drawings on the paper and pattern that use likes. */
fun DrawState.useKit(k: com.b72.keep_canvas.data.Kit?) {
    if (k == null) return
    k.paper?.let { paper = Color(it) }
    pattern = k.pattern.coerceIn(0, PATTERNS.lastIndex)
}

/** A drawing saved earlier, opened again: its strokes, paper, page and photo as they were. */
fun drawStateOf(b: Block): DrawState = DrawState().apply {
    b.str("ink")?.let { s -> lines = InkData.decode(s).map { k -> Pen(List(k.xy.size / 2) { Offset(k.xy[it * 2], k.xy[it * 2 + 1]) }, Color(k.color), k.width, k.pr, k.tip) } }
    b.dbl("inkP")?.let { paper = Color(it.toInt()) }
    b.dbl("inkG")?.let { pattern = it.toInt().coerceIn(0, PATTERNS.lastIndex) }
    b.dbl("inkAsp")?.let { aspect = it.toFloat().coerceIn(.5f, 2f); aspectSet = true }
    b.str("inkBg")?.let { bgPath = it }
    bgAlpha = (b.dbl("inkBgA") ?: 1.0).toFloat().coerceIn(.05f, 1f)
    bgKeep = (b.dbl("inkBgK") ?: 1.0) > .5
}

/** What the full-screen editor was asked to open: [replaceId] a saved drawing to change, [startBg] a photo to draw over, [keepState] the sheet's drawing, carried over. */
class DrawJob(val state: DrawState, val replaceId: String?, val startBg: String?, val keepState: Boolean, val onSaved: () -> Unit = {})

/** Where the page sits on the screen: scale and offset, moved by two fingers. */
@Stable
class DrawView {
    var sc by mutableFloatStateOf(1f)
    var off by mutableStateOf(Offset.Zero)
    private var minSc = .05f
    private var maxSc = .8f
    private var lastSize = IntSize.Zero
    private var lastTop = 0f

    /** Fits the whole page into [size], for the small sheet where nothing moves. */
    fun fit(size: IntSize, aspect: Float) {
        lastSize = size
        val s = min(size.width / PAGE, size.height / (PAGE * aspect)).coerceAtLeast(.01f)
        sc = s; minSc = s * .5f; maxSc = minSc * 16f
        off = Offset((size.width - PAGE * s) / 2f, (size.height - PAGE * aspect * s) / 2f)
    }

    /** The paper runs the full width, its left edge at the screen's, starting [top] pixels down; [b] is what is drawn so far, all of it shown across. */
    fun start(size: IntSize, b: Rect, top: Float) {
        lastSize = size; lastTop = top
        val s = (size.width / b.width).coerceAtLeast(.01f)
        sc = s; minSc = s * .25f; maxSc = s * 8f
        off = Offset(-b.left * s, top - b.top * s)
    }

    /** Back to where the view began. */
    fun home(b: Rect) { if (lastSize.width > 0) start(lastSize, b, lastTop) }

    fun zoom(centre: Offset, by: Float, pan: Offset) {
        val n = (sc * by).coerceIn(minSc, maxSc)
        off = centre - (centre - off) * (n / sc) + pan
        sc = n
    }

    fun toPage(p: Offset) = (p - off) / sc
}

private fun segDist(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val l2 = ab.x * ab.x + ab.y * ab.y
    if (l2 < 1e-6f) return (p - a).getDistance()
    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / l2).coerceIn(0f, 1f)
    return (p - (a + ab * t)).getDistance()
}

private fun hits(p: Pen, at: Offset, r: Float): Boolean {
    val reach = r + p.width / 2f
    if (p.pts.size == 1) return (p.pts[0] - at).getDistance() <= reach
    for (i in 1 until p.pts.size) if (segDist(at, p.pts[i - 1], p.pts[i]) <= reach) return true
    return false
}

private fun DrawScope.drawCover(img: ImageBitmap, w: Float, h: Float, alpha: Float) {
    val ia = img.height.toFloat() / img.width
    val a = h / w
    val sw: Int; val sh: Int
    if (ia > a) { sw = img.width; sh = (img.width * a).toInt() } else { sh = img.height; sw = (img.height / a).toInt() }
    drawImage(img, IntOffset((img.width - sw) / 2, (img.height - sh) / 2), IntSize(sw.coerceAtLeast(1), sh.coerceAtLeast(1)), IntOffset.Zero, IntSize(w.toInt(), h.toInt()), alpha)
}

/**
 * The page and what is drawn on it. One finger draws (or erases); two fingers move and zoom the page. [fixed] keeps the page fitted to the
 * box, for the small sheet, where nothing moves. Otherwise the paper is endless: it runs the full width, goes on as the view is moved, and the saved
 * picture takes in whatever has been drawn. [top] and [bottom] are the space of the bars floating over it, which a new page starts below.
 */
@Composable
fun DrawSurface(
    st: DrawState, view: DrawView, fixed: Boolean, backdrop: Color, modifier: Modifier = Modifier,
    top: Dp = 0.dp, bottom: Dp = 0.dp,
) {
    val cs = MaterialTheme.colorScheme
    val dens = LocalDensity.current
    val theme = cs.surfaceContainerLowest
    val paper = st.paper ?: theme
    val paperNow by rememberUpdatedState(paper)
    val stNow by rememberUpdatedState(st)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val img by produceState<ImageBitmap?>(null, st.bgPath) { value = st.bgPath?.let { Images.load(it, 1600) } }
    val t = with(dens) { top.toPx() }; val b = with(dens) { bottom.toPx() }
    LaunchedEffect(size, st.aspect) {
        if (size.width > 0) {
            if (fixed) view.fit(size, st.aspect)
            else {
                if (!st.aspectSet) {
                    st.aspect = ((size.height - t - b) / size.width.toFloat()).coerceIn(.6f, 1.6f)
                    st.aspectSet = true
                }
                view.start(size, drawBounds(st), t)
            }
        }
    }
    val eraseReach = with(dens) { 20.dp.toPx() }
    Canvas(
        modifier.background(backdrop).clipToBounds().onSizeChanged { size = it }
            .pointerInput(fixed) {
                awaitEachGesture {
                    val s = stNow
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.type == PointerType.Stylus) s.stylusSeen = true
                    // once a pen has been used, a finger only moves the page
                    val fingerMoves = !fixed && s.stylusSeen && down.type == PointerType.Touch
                    val erasing = s.tool == Tool.Erase
                    val lassoing = s.tool == Tool.Lasso
                    var grab = false
                    var grabFrom = Offset.Zero
                    val before = s.lines
                    var multi = fingerMoves
                    val reach = eraseReach / view.sc
                    fun wipe(at: Offset) { val keep = s.lines.filterNot { hits(it, at, reach) }; if (keep.size != s.lines.size) s.lines = keep }
                    // on the small sheet a stroke stays on the page
                    fun at(o: Offset): Offset {
                        val p = view.toPage(o)
                        return if (fixed) Offset(p.x.coerceIn(0f, PAGE), p.y.coerceIn(0f, PAGE * s.aspect)) else p
                    }
                    // width follows pressure on a stylus and speed on a finger (faster is finer), eased so it never jumps
                    val varying = s.tool == Tool.Pen && s.pressure
                    var lastPos = down.position
                    var lastT = down.uptimeMillis
                    var ease = if (down.type == PointerType.Stylus) .35f + .9f * down.pressure.coerceIn(0f, 1f) else .8f
                    fun kOf(ch: androidx.compose.ui.input.pointer.PointerInputChange): Float {
                        val dt = (ch.uptimeMillis - lastT).coerceAtLeast(1L)
                        val v = (ch.position - lastPos).getDistance() / dt
                        lastPos = ch.position; lastT = ch.uptimeMillis
                        val stylus = ch.type == PointerType.Stylus
                        val target = if (stylus) .35f + .9f * ch.pressure.coerceIn(0f, 1f) else 1.15f - .55f * ((v - .3f) / 2.2f).coerceIn(0f, 1f)
                        ease += (target - ease) * (if (stylus) .35f else .12f)
                        return ease
                    }
                    if (!fingerMoves) {
                        val first = at(down.position)
                        if (erasing) wipe(first)
                        else if (lassoing) {
                            val box = s.selRect()
                            grab = box != null && Rect(box.left - 24f / view.sc, box.top - 24f / view.sc, box.right + 24f / view.sc, box.bottom + 24f / view.sc).contains(first)
                            grabFrom = first
                            if (!grab) { s.sel = emptySet(); s.lasso.clear(); s.lasso.add(first) }
                        } else { s.live.clear(); s.liveK.clear(); s.live.add(first); s.liveK.add(ease) }
                    }
                    down.consume()
                    // a stroke held still at its end turns into a clean line, polygon or ellipse
                    var snapped = false
                    var movedAt = System.currentTimeMillis()
                    while (true) {
                        val canSnap = !erasing && !multi && !snapped && s.live.size >= 8
                        val ev = if (canSnap) kotlinx.coroutines.withTimeoutOrNull(120) { awaitPointerEvent() } else awaitPointerEvent()
                        if (canSnap && System.currentTimeMillis() - movedAt > 550) {
                            Shapes.snap(s.live.toList())?.let { s.live.clear(); s.live.addAll(it); s.liveK.clear() }
                            snapped = true
                        }
                        if (ev == null) continue
                        val pressed = ev.changes.count { it.pressed }
                        // a hand resting beside a pen is not a second finger
                        val twoFingers = pressed >= 2 && down.type != PointerType.Stylus
                        if ((twoFingers || fingerMoves) && !fixed) {
                            // a second finger turns what was begun into moving the page: the stroke is dropped, an erase put back
                            if (!multi) { multi = true; s.live.clear(); s.lasso.clear(); s.shift = Offset.Zero; s.lines = before }
                            view.zoom(ev.calculateCentroid(), ev.calculateZoom(), ev.calculatePan())
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!multi) {
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch != null && ch.pressed) {
                                val p = at(ch.position)
                                if (erasing) wipe(p)
                                else if (lassoing) { if (grab) s.shift = p - grabFrom else s.lasso.add(p) }
                                else if (!snapped && (p - s.live.last()).getDistance() * view.sc > 1.5f) {
                                    if ((p - s.live.last()).getDistance() * view.sc > 3f) movedAt = System.currentTimeMillis()
                                    s.live.add(p); s.liveK.add(kOf(ch))
                                }
                                ch.consume()
                            }
                        }
                        if (!ev.changes.any { it.pressed }) break
                    }
                    if (!multi) {
                        if (erasing) { if (s.lines !== before) { s.undos.add(before); s.redos.clear() } }
                        else if (lassoing) s.endLasso(grab)
                        else if (s.live.isNotEmpty()) {
                            // the line begins and ends a little finer, as a pen's does
                            val ks = if (varying && s.live.size >= 3 && s.liveK.size == s.live.size) s.liveK.toFloatArray().also { a ->
                                val head = floatArrayOf(.6f, .8f, .93f); val tail = floatArrayOf(.9f, .72f, .5f)
                                for (i in head.indices) if (i < a.size) a[i] *= head[i]
                                for (i in tail.indices) { val j = a.size - 1 - (tail.size - 1 - i); if (j >= 0 && j < a.size) a[j] *= tail[i] }
                            } else null
                            s.commit(s.lines + Pen(s.live.toList(), s.colorOn(paperNow), s.widthNow(), ks, s.tipNow()))
                        }
                    }
                    s.live.clear(); s.liveK.clear()
                }
            },
    ) {
        if (!fixed) drawRect(paper)
        withTransform({ translate(view.off.x, view.off.y); scale(view.sc, view.sc, Offset.Zero) }) {
            val ph = PAGE * st.aspect
            if (fixed) drawRect(paper, Offset.Zero, Size(PAGE, ph))
            img?.let { drawCover(it, PAGE, ph, st.bgAlpha) }
            // the sheet keeps to its page; the full screen's paper has no edge, so the pattern and strokes go wherever the view is
            val seen = if (fixed) Rect(0f, 0f, PAGE, ph)
            else Rect(-view.off.x / view.sc, -view.off.y / view.sc, (size.width - view.off.x) / view.sc, (size.height - view.off.y) / view.sc)
            clipRect(seen.left, seen.top, seen.right, seen.bottom) {
                drawPattern(st.pattern, seen, autoInk(paper).copy(alpha = .16f))
                for ((i, p) in st.lines.withIndex()) {
                    if (i in st.sel && st.shift != Offset.Zero) translate(st.shift.x, st.shift.y) { drawPen(p) } else drawPen(p)
                }
                st.selRect()?.let { r ->
                    val e = 4f / view.sc
                    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f / view.sc, 7f / view.sc))
                    drawRoundRect(cs.primary.copy(alpha = .12f), Offset(r.left - e, r.top - e), Size(r.width + 2 * e, r.height + 2 * e), androidx.compose.ui.geometry.CornerRadius(10f / view.sc))
                    drawRoundRect(cs.primary, Offset(r.left - e, r.top - e), Size(r.width + 2 * e, r.height + 2 * e), androidx.compose.ui.geometry.CornerRadius(10f / view.sc), style = Stroke(2f / view.sc, pathEffect = dash))
                }
                if (st.lasso.size > 1) {
                    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f / view.sc, 7f / view.sc))
                    val path = androidx.compose.ui.graphics.Path().apply { moveTo(st.lasso[0].x, st.lasso[0].y); for (i in 1 until st.lasso.size) lineTo(st.lasso[i].x, st.lasso[i].y); close() }
                    drawPath(path, cs.primary.copy(alpha = .1f))
                    drawPath(path, cs.primary, style = Stroke(2f / view.sc, pathEffect = dash, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                if (st.live.isNotEmpty() && st.tool != Tool.Erase && st.tool != Tool.Lasso) {
                    val c = st.colorOn(paper)
                    val k = if (st.tool == Tool.Pen && st.pressure && st.liveK.size == st.live.size && st.live.size >= 3) st.liveK.toFloatArray() else null
                    drawPen(Pen(st.live.toList(), c, st.widthNow(), k, st.tipNow()))
                }
            }
        }
    }
}

/** What the saved picture takes in: the page as first set, and anything drawn beyond it. */
fun drawBounds(st: DrawState): Rect {
    var l = 0f; var t = 0f; var r = PAGE; var b = PAGE * st.aspect
    for (p in st.lines) {
        val h = p.width / 2f + 8f
        for (q in p.pts) {
            if (q.x - h < l) l = q.x - h
            if (q.y - h < t) t = q.y - h
            if (q.x + h > r) r = q.x + h
            if (q.y + h > b) b = q.y + h
        }
    }
    return Rect(l, t, r, b)
}

/** The picture of the page, written to [f] as a PNG. */
private suspend fun renderTo(f: java.io.File, st: DrawState, paper: Color) {
    val lines = st.lines
    val bd = drawBounds(st)
    // 1400 pixels across for an ordinary page, less for a very large one
    val s = min(1400f / PAGE, min(4096f / max(bd.width, bd.height), sqrt(16_000_000f / (bd.width * bd.height))))
    val w = (bd.width * s).toInt().coerceAtLeast(1)
    val h = (bd.height * s).toInt().coerceAtLeast(1)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    cv.drawColor(paper.toArgb())
    cv.scale(s, s)
    cv.translate(-bd.left, -bd.top)
    val bg = st.bgPath
    if (bg != null && st.bgKeep) Images.load(bg, 1600)?.asAndroidBitmap()?.let { b ->
        val ia = b.height.toFloat() / b.width
        val a = st.aspect
        val sw: Int; val sh: Int
        if (ia > a) { sw = b.width; sh = (b.width * a).toInt() } else { sh = b.height; sw = (b.height / a).toInt() }
        val x = (b.width - sw) / 2; val y = (b.height - sh) / 2
        val p = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { alpha = (st.bgAlpha * 255).toInt().coerceIn(0, 255) }
        cv.drawBitmap(b, android.graphics.Rect(x, y, x + sw, y + sh), android.graphics.RectF(0f, 0f, PAGE, PAGE * a), p)
    }
    val ink = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = autoInk(paper).copy(alpha = .16f).toArgb(); strokeWidth = 2f; style = android.graphics.Paint.Style.STROKE
    }
    if (st.pattern == 2) {
        ink.strokeWidth = 5f; ink.strokeCap = android.graphics.Paint.Cap.ROUND
        cv.drawPoints(patternDots(bd), ink)
    } else if (st.pattern != 0) cv.drawLines(patternLines(st.pattern, bd), ink)
    for (l in lines) {
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE; strokeWidth = l.width; color = l.color.toArgb()
            strokeCap = if (l.flat) android.graphics.Paint.Cap.SQUARE else android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND
        }
        if (l.varies) { p.style = android.graphics.Paint.Style.FILL; cv.drawPath(l.ribbon.asAndroidPath(), p) }
        else if (l.seeThrough && l.pts.size >= 3) { p.strokeCap = android.graphics.Paint.Cap.BUTT; for (c in l.chunks) cv.drawPath(c.asAndroidPath(), p) }
        else cv.drawPath(l.path.asAndroidPath(), p)
    }
    f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
}

private fun inkText(st: DrawState) = st.lines.map { l -> l.pts.map { it.x to it.y } }

/**
 * Renders the drawing to a picture and returns the block that holds it. The strokes, paper, page and photo go with it ([drawStateOf] reads them
 * back), so the drawing can be opened and changed later. Handwriting is read by ML Kit and kept as the picture's text, so search finds it.
 */
suspend fun keepDrawing(ctx: Context, st: DrawState, paper: Color, id: String): Block? = withContext(Dispatchers.IO) {
    val lines = st.lines
    val said = com.b72.keep_canvas.data.InkText.read(inkText(st))?.takeIf { t -> t.count { it.isLetterOrDigit() } >= 3 }.orEmpty()
    runCatching {
        val f = java.io.File(imageDir(ctx), "${System.currentTimeMillis()}_draw.png")
        renderTo(f, st, paper)
        val bg = st.bgPath
        val strokes = lines.map { l -> InkStroke(l.color.toArgb(), l.width, FloatArray(l.pts.size * 2) { i -> if (i % 2 == 0) l.pts[i / 2].x else l.pts[i / 2].y }, l.k.takeIf { l.varies }, l.tip) }
        val extra = buildMap<String, kotlinx.serialization.json.JsonElement> {
            put("ink", JsonPrimitive(InkData.encode(strokes)))
            put("inkP", JsonPrimitive(paper.toArgb()))
            put("inkG", JsonPrimitive(st.pattern))
            put("inkAsp", JsonPrimitive(st.aspect.toDouble()))
            if (bg != null) { put("inkBg", JsonPrimitive(bg)); put("inkBgA", JsonPrimitive(st.bgAlpha.toDouble())); put("inkBgK", JsonPrimitive(if (st.bgKeep) 1 else 0)) }
        }
        val bd = drawBounds(st)
        newBlock(Kind.Photo, id, path = f.path, aspect = (bd.height / bd.width).toDouble().coerceIn(.6, 1.6))
            .let { b -> b.copy(data = b.data + mapOf("ocr" to JsonPrimitive(said), "ocrV" to JsonPrimitive(com.b72.keep_canvas.data.OCR_V), "lbl" to JsonPrimitive("drawing"), "cutV" to JsonPrimitive(99.0)) + extra) }
    }.getOrNull()
}

/** An eraser, since the icon set has none that reads as one. */
private val EraserIcon: ImageVector by lazy {
    ImageVector.Builder("Eraser", 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes("M16.24,3.56L21.19,8.5C21.97,9.29 21.97,10.55 21.19,11.34L12,20.53C10.44,22.09 7.91,22.09 6.34,20.53L2.81,17C2.03,16.21 2.03,14.95 2.81,14.16L13.41,3.56C14.2,2.78 15.46,2.78 16.24,3.56M4.22,15.58L7.76,19.11C8.54,19.9 9.8,19.9 10.59,19.11L14.12,15.58L9.17,10.63L4.22,15.58Z"),
        fill = SolidColor(Color.Black),
    ).build()
}

/** A highlighter pen with its stroke beneath it (the icon set's "highlight" is a torch). */
val HighlighterIcon: ImageVector by lazy {
    ImageVector.Builder("Highlighter", 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes("M16.2,2.9L20.6,7.3L13.1,14.8L8.7,10.4Z M8.1,11L12.5,15.4L10.9,17L6.3,17L5.6,13.5Z M2.5,19.2L21.5,19.2A1.25,1.25 0 0 1 21.5,21.7L2.5,21.7A1.25,1.25 0 0 1 2.5,19.2Z"),
        fill = SolidColor(Color.Black),
    ).build()
}

/** A loop with a tail: pick strokes by circling them. */
val LassoIcon: ImageVector by lazy {
    ImageVector.Builder("Lasso", 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes("M12,4C7,4 3,6.4 3,9.6C3,12.8 7,15.2 12,15.2C17,15.2 21,12.8 21,9.6C21,6.4 17,4 12,4Z M9.5,15C9.5,17.6 8.6,19 6.5,20.2"),
        stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
    ).build()
}

private val TOOLS = listOf(
    Triple(Tool.Pen, Icons.Rounded.Draw, "Pen"), Triple(Tool.Marker, Icons.Rounded.Gesture, "Marker"),
    Triple(Tool.Highlighter, HighlighterIcon, "Highlighter"), Triple(Tool.Erase, EraserIcon, "Eraser"), Triple(Tool.Lasso, LassoIcon, "Select"),
)

/** The ink swatches: the chosen one is drawn larger, as in a paint box. */
@Composable
private fun InkRow(st: DrawState, paper: Color, count: Int = INKS.size) {
    val cs = MaterialTheme.colorScheme
    val ticks = rememberTicks()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        INKS.take(count).forEachIndexed { i, c ->
            val on = i == st.ink && st.tool != Tool.Erase
            val shown = c ?: autoInk(paper)
            Box(
                Modifier.size(if (on) 40.dp else 30.dp).clip(CircleShape).background(shown)
                    .border(if (on) 3.dp else 1.dp, if (on) cs.primary else cs.outlineVariant, CircleShape)
                    .clickable(onClickLabel = "Ink") { ticks.tick(); st.ink = i; if (st.tool == Tool.Erase) st.tool = Tool.Pen },
            )
        }
    }
}

/** The pen sizes, each drawn as big as the line it makes. */
@Composable
private fun SizeRow(st: DrawState, which: List<Int> = WIDTHS.indices.toList()) {
    val cs = MaterialTheme.colorScheme
    val ticks = rememberTicks()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        which.forEach { i ->
            val dot = (WIDTHS[i] / 2.8f).coerceIn(3f, 22f)
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (i == st.thick) cs.secondaryContainer else Color.Transparent)
                    .clickable(onClickLabel = "Pen size") { ticks.tick(); st.thick = i },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(dot.dp).clip(CircleShape).background(if (i == st.thick) cs.onSecondaryContainer else cs.onSurfaceVariant)) }
        }
    }
}

/**
 * A small sheet to draw on with a finger. Keeping it saves the drawing as a picture and adds it to the note like any photo, so it sits in the
 * same carousel, can be opened full screen and goes into a backup with the rest. [onExpand] opens the same drawing on the full screen.
 */
@Composable
fun DrawPane(repo: Repo, noteId: String, st: DrawState, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = remember { DrawView() }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var saving by remember { mutableStateOf(false) }
    val paper = st.paper ?: cs.surfaceContainerLowest
    LaunchedEffect(Unit) { com.b72.keep_canvas.data.InkText.warm() }
    // the first look of the page fills the sheet; after that its shape is the drawing's own
    LaunchedEffect(box) { if (!st.aspectSet && box.width > 0) { st.aspect = box.height.toFloat() / box.width; st.aspectSet = true } }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(24.dp)).border(1.dp, cs.outlineVariant, RoundedCornerShape(24.dp)).onSizeChanged { box = it }) {
            DrawSurface(st, view, fixed = true, backdrop = cs.surfaceContainerLowest, modifier = Modifier.fillMaxSize())
            if (st.lines.isEmpty() && st.live.isEmpty()) Text("Draw here", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InkRow(st, paper, count = 6)
            Spacer(Modifier.weight(1f))
            IconButton({ st.undo() }, enabled = st.undos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            IconButton({ st.redo() }, enabled = st.redos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SizeRow(st, listOf(1, 2, 3, 4))
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (st.lines.isEmpty() || saving) return@Button
                    saving = true
                    scope.launch {
                        val block = keepDrawing(ctx, st, paper, "d${System.nanoTime()}")
                        block?.let { repo.appendBlock(noteId, it) }
                        onClose()
                    }
                },
                enabled = st.lines.isNotEmpty() && !saving,
            ) { Text("Keep", maxLines = 1, softWrap = false) }
        }
    }
}

/** The full-screen drawing, filling the note page's own card, growing out of it and shrinking back. */
@Composable
fun DrawOverlay(job: DrawJob?, repo: Repo, noteId: String, pal: NotePalette, onClose: () -> Unit) {
    val last = remember { mutableStateOf<DrawJob?>(null) }
    if (job != null) last.value = job
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(
        visible = job != null,
        enter = fadeIn(fx) + scaleIn(spatial, initialScale = .92f),
        exit = fadeOut(fx) + scaleOut(spatial, targetScale = .96f),
    ) {
        last.value?.let { j ->
            // the overlay sits inside the page's own card, so it takes that card's edges and corners as they are
            Box(Modifier.fillMaxSize().background(pal.bg)) { DrawEditor(repo, noteId, j, pal, onClose) }
        }
    }
}

@Composable
private fun DrawEditor(repo: Repo, noteId: String, job: DrawJob, pal: NotePalette, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ticks = rememberTicks()
    val st = job.state
    val view = remember(job) { DrawView() }
    // 0 nothing, 1 colours and sizes, 2 the photo under the strokes
    var panel by remember(job) { mutableIntStateOf(1) }
    var menu by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var leave by remember { mutableStateOf(false) }
    val theme = cs.surfaceContainerLowest
    val paper = st.paper ?: theme
    val mine = repo.note(noteId)?.photos.orEmpty().mapNotNull { it.path }

    fun useBg(path: String?) {
        scope.launch {
            if (path != null) Images.load(path, 600)?.let { st.aspect = (it.height.toFloat() / it.width).coerceIn(.5f, 2f); st.aspectSet = true }
            st.bgPath = path
        }
    }
    LaunchedEffect(job) { com.b72.keep_canvas.data.InkText.warm(); if (job.startBg != null && st.bgPath == null) { useBg(job.startBg); panel = 2 } }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { repo.importPhoto(uri, "t${System.nanoTime()}")?.path?.let { useBg(it) } }
    }
    val ask: () -> Unit = { if (job.keepState || st.undos.isEmpty()) { onClose() } else { leave = true } }
    BackHandler(onBack = ask)
    val save: () -> Unit = {
        if (!saving && (st.lines.isNotEmpty() || job.replaceId != null)) {
            saving = true
            scope.launch {
                val b = keepDrawing(ctx, st, paper, job.replaceId ?: "d${System.nanoTime()}")
                if (b == null) { saving = false }
                else {
                    if (job.replaceId != null) repo.replaceBlock(noteId, job.replaceId, b) else repo.appendBlock(noteId, b)
                    job.onSaved(); onClose()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // endless paper across the full width; a new page starts below the top bar
        DrawSurface(st, view, fixed = false, backdrop = pal.bg, modifier = Modifier.fillMaxSize(), top = 64.dp, bottom = 96.dp)

        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalIconButton(ask) { Icon(Icons.Rounded.Close, "Close") }
            Text(if (job.replaceId != null) "Edit drawing" else "Drawing", style = MaterialTheme.typography.titleMedium, color = pal.fg, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 4.dp))
            if (st.sel.isNotEmpty()) {
                FilledTonalIconButton({ st.copySel() }) { Icon(Icons.Rounded.ContentCopy, "Duplicate selection") }
                FilledTonalIconButton({ st.dropSel() }) { Icon(Icons.Rounded.Delete, "Delete selection") }
            }
            FilledTonalIconButton({ st.undo() }, enabled = st.undos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            FilledTonalIconButton({ st.redo() }, enabled = st.redos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
            Box {
                FilledTonalIconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
                GroupedMenu(menu, { menu = false }, listOf(
                    MenuGroup("Paper", PAPERS.map { (name, c) ->
                        MenuEntry(name, { st.changePaper(c, theme) }, trailing = if (st.paper == c) Icons.Rounded.Check else null)
                    }, collapsible = true, summary = PAPERS.firstOrNull { it.second == st.paper }?.first),
                    MenuGroup("Pattern", PATTERNS.mapIndexed { i, name ->
                        MenuEntry(name, { st.pattern = i }, trailing = if (st.pattern == i) Icons.Rounded.Check else null)
                    }, collapsible = true, summary = PATTERNS.getOrNull(st.pattern)),
                    MenuGroup(null, listOf(
                        MenuEntry(if (st.bgPath == null) "Photo under the strokes" else "Photo settings", { menu = false; panel = 2 }),
                        MenuEntry("Reset view", { menu = false; view.home(drawBounds(st)) }),
                        MenuEntry("Copy text from drawing", {
                            menu = false
                            scope.launch {
                                val t = withContext(Dispatchers.IO) { com.b72.keep_canvas.data.InkText.read(inkText(st)) }.orEmpty().trim()
                                if (t.isEmpty()) android.widget.Toast.makeText(ctx, "No handwriting found", android.widget.Toast.LENGTH_SHORT).show()
                                else {
                                    ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("drawing", t))
                                    android.widget.Toast.makeText(ctx, "Text copied", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }),
                        MenuEntry("Share as image", {
                            menu = false
                            scope.launch {
                                val f = java.io.File(java.io.File(ctx.cacheDir, "scans").apply { mkdirs() }, "drawing_${System.currentTimeMillis()}.png")
                                runCatching {
                                    withContext(Dispatchers.IO) { renderTo(f, st, paper) }
                                    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "image/png"; putExtra(android.content.Intent.EXTRA_STREAM, uri); addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    ctx.startActivity(android.content.Intent.createChooser(send, null))
                                }
                            }
                        }),
                        MenuEntry("Pen follows pressure", { st.pressure = !st.pressure }, trailing = if (st.pressure) Icons.Rounded.Check else null),
                        MenuEntry("Clear the page", { menu = false; if (st.lines.isNotEmpty()) st.commit(emptyList()) }, tint = cs.error),
                    )),
                ))
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(panel == 1, enter = fadeIn() + scaleIn(initialScale = .9f), exit = fadeOut() + scaleOut(targetScale = .9f)) {
                Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh, shadowElevation = 3.dp) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        InkRow(st, paper)
                        SizeRow(st)
                    }
                }
            }
            AnimatedVisibility(panel == 2, enter = fadeIn() + scaleIn(initialScale = .9f), exit = fadeOut() + scaleOut(targetScale = .9f)) {
                Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerHigh, shadowElevation = 3.dp) {
                    Column(Modifier.padding(14.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            item { TextButton({ gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Gallery") } }
                            if (st.bgPath != null) item { TextButton({ useBg(null) }) { Text("None") } }
                            items(mine) { p ->
                                PhotoImage(p, 300, false, cs.primary, Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).border(if (p == st.bgPath) 3.dp else 0.dp, cs.primary, RoundedCornerShape(14.dp)).clickable(onClickLabel = "Use this photo") { useBg(p) })
                            }
                        }
                        if (st.bgPath != null) {
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Photo", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                                Slider(st.bgAlpha, { st.bgAlpha = it }, Modifier.weight(1f).padding(horizontal = 12.dp), valueRange = .05f..1f)
                                Text("${(st.bgAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Keep the photo in the picture", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(st.bgKeep, { st.bgKeep = it })
                            }
                        }
                    }
                }
            }
            // high emphasis, since this is a page in edit mode; Keep is the bar's own button
            HorizontalFloatingToolbar(
                expanded = true,
                floatingActionButton = {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = { ticks.tick(); save() }) { Icon(Icons.Rounded.Check, "Keep drawing") }
                },
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            ) {
                TOOLS.forEach { (tool, icon, label) ->
                    IconToggleButton(
                        checked = st.tool == tool,
                        onCheckedChange = {
                            ticks.tick()
                            // the chosen tool again folds the colours and sizes away
                            if (st.tool == tool) panel = if (panel == 1) 0 else 1 else { st.tool = tool; if (panel == 2) panel = 1 }
                        },
                        colors = IconButtonDefaults.iconToggleButtonColors(checkedContainerColor = cs.primary, checkedContentColor = cs.onPrimary),
                    ) { Icon(icon, label) }
                }
            }
        }
    }
    if (leave) AlertDialog(
        onDismissRequest = { leave = false },
        title = { Text("Leave without keeping?") },
        text = { Text("The changes to this drawing will be lost.") },
        confirmButton = { TextButton({ leave = false; onClose() }) { Text("Leave", color = cs.error) } },
        dismissButton = { TextButton({ leave = false }) { Text("Keep drawing") } },
    )
}
