package com.b72.keep_canvas.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import kotlin.math.min

/** Strokes are kept in page units: the page is this many wide, however large the screen it was drawn on. */
private const val PAGE = INK_PAGE
private val WIDTHS = listOf(8f, 20f, 44f)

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

class Pen(val pts: List<Offset>, val color: Color, val width: Float) {
    val path: Path by lazy(LazyThreadSafetyMode.NONE) { smooth(pts) }
}

enum class Tool { Pen, Erase }

/** Everything about a drawing in progress, so the small sheet and the full screen are two views of the same one. */
@Stable
class DrawState {
    var lines by mutableStateOf<List<Pen>>(emptyList())
    val undos = mutableStateListOf<List<Pen>>()
    val redos = mutableStateListOf<List<Pen>>()
    /** The stroke being drawn right now. */
    val live = mutableStateListOf<Offset>()
    /** Page height / width. */
    var aspect by mutableFloatStateOf(1f)
    var aspectSet = false
    /** Null until set: the theme's paper. */
    var paper by mutableStateOf<Color?>(null)
    var ink by mutableIntStateOf(0)
    var thick by mutableIntStateOf(1)
    var tool by mutableStateOf(Tool.Pen)
    /** A photo under the strokes (to draw over it, or to trace it), how solid it shows, and whether it stays in the saved picture. */
    var bgPath by mutableStateOf<String?>(null)
    var bgAlpha by mutableFloatStateOf(1f)
    var bgKeep by mutableStateOf(true)

    fun commit(next: List<Pen>) { undos.add(lines); redos.clear(); lines = next }
    fun undo() { undos.removeLastOrNull()?.let { redos.add(lines); lines = it } }
    fun redo() { redos.removeLastOrNull()?.let { undos.add(lines); lines = it } }
}

/** A drawing saved earlier, opened again: its strokes, paper, page and photo as they were. */
fun drawStateOf(b: Block): DrawState = DrawState().apply {
    b.str("ink")?.let { s -> lines = InkData.decode(s).map { k -> Pen(List(k.xy.size / 2) { Offset(k.xy[it * 2], k.xy[it * 2 + 1]) }, Color(k.color), k.width) } }
    b.dbl("inkP")?.let { paper = Color(it.toInt()) }
    b.dbl("inkAsp")?.let { aspect = it.toFloat().coerceIn(.5f, 2f); aspectSet = true }
    b.str("inkBg")?.let { bgPath = it }
    bgAlpha = (b.dbl("inkBgA") ?: 1.0).toFloat().coerceIn(.05f, 1f)
    bgKeep = (b.dbl("inkBgK") ?: 1.0) > .5
}

/** Where the page sits on the screen: scale and offset, moved by two fingers. */
@Stable
class DrawView {
    var sc by mutableFloatStateOf(1f)
    var off by mutableStateOf(Offset.Zero)
    private var minSc = .05f
    private var lastSize = IntSize.Zero
    private var lastMargin = 0f
    /** Puts the page back in the middle, whole. */
    fun refit(aspect: Float) { if (lastSize.width > 0) fit(lastSize, aspect, lastMargin) }
    fun fit(size: IntSize, aspect: Float, margin: Float) {
        lastSize = size; lastMargin = margin
        val s = min((size.width - 2 * margin) / PAGE, (size.height - 2 * margin) / (PAGE * aspect)).coerceAtLeast(.01f)
        sc = s; minSc = s * .5f
        off = Offset((size.width - PAGE * s) / 2f, (size.height - PAGE * aspect * s) / 2f)
    }
    fun zoom(centre: Offset, by: Float, pan: Offset) {
        val n = (sc * by).coerceIn(minSc, minSc * 16f)
        off = centre - (centre - off) * (n / sc) + pan
        sc = n
    }
    fun toPage(p: Offset) = (p - off) / sc
}

private fun inkColors(cs: androidx.compose.material3.ColorScheme) = listOf(cs.onSurface, cs.primary, cs.error, cs.tertiary, cs.secondary, Color.Black, Color.White)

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
 * box, for the small sheet, where nothing moves.
 */
@Composable
fun DrawSurface(st: DrawState, view: DrawView, fixed: Boolean, backdrop: Color, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val dens = LocalDensity.current
    val inksNow by rememberUpdatedState(inkColors(cs))
    val paper = st.paper ?: cs.surfaceContainerLowest
    val stNow by rememberUpdatedState(st)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val img by produceState<ImageBitmap?>(null, st.bgPath) { value = st.bgPath?.let { Images.load(it, 1600) } }
    val margin = if (fixed) 0f else with(dens) { 16.dp.toPx() }
    LaunchedEffect(size, st.aspect) { if (size.width > 0) view.fit(size, st.aspect, margin) }
    val eraseReach = with(dens) { 20.dp.toPx() }
    Canvas(
        modifier.background(backdrop).clipToBounds().onSizeChanged { size = it }
            .pointerInput(fixed) {
                awaitEachGesture {
                    val s = stNow
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val erasing = s.tool == Tool.Erase
                    val before = s.lines
                    var multi = false
                    val reach = eraseReach / view.sc
                    fun wipe(at: Offset) { val keep = s.lines.filterNot { hits(it, at, reach) }; if (keep.size != s.lines.size) s.lines = keep }
                    val first = view.toPage(down.position)
                    if (erasing) wipe(first) else { s.live.clear(); s.live.add(first) }
                    down.consume()
                    do {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.count { it.pressed }
                        if (pressed >= 2 && !fixed) {
                            // a second finger turns what was begun into moving the page: the stroke is dropped, an erase put back
                            if (!multi) { multi = true; s.live.clear(); s.lines = before }
                            view.zoom(ev.calculateCentroid(), ev.calculateZoom(), ev.calculatePan())
                            ev.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!multi) {
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch != null && ch.pressed) {
                                val p = view.toPage(ch.position)
                                if (erasing) wipe(p) else if ((p - s.live.last()).getDistance() * view.sc > 1.5f) s.live.add(p)
                                ch.consume()
                            }
                        }
                    } while (ev.changes.any { it.pressed })
                    if (!multi) {
                        if (erasing) { if (s.lines !== before) { s.undos.add(before); s.redos.clear() } }
                        else if (s.live.isNotEmpty()) s.commit(s.lines + Pen(s.live.toList(), inksNow[s.ink], WIDTHS[s.thick]))
                    }
                    s.live.clear()
                }
            },
    ) {
        withTransform({ translate(view.off.x, view.off.y); scale(view.sc, view.sc, Offset.Zero) }) {
            val ph = PAGE * st.aspect
            drawRect(paper, Offset.Zero, Size(PAGE, ph))
            img?.let { drawCover(it, PAGE, ph, st.bgAlpha) }
            clipRect(0f, 0f, PAGE, ph) {
                for (l in st.lines) drawPath(l.path, l.color, style = Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (st.live.isNotEmpty() && st.tool == Tool.Pen) drawPath(smooth(st.live.toList()), inksNow[st.ink], style = Stroke(WIDTHS[st.thick], cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * Renders the drawing to a picture and returns the block that holds it. The strokes, paper, page and photo go with it ([drawStateOf] reads them
 * back), so the drawing can be opened and changed later. Handwriting is read by ML Kit and kept as the picture's text, so search finds it.
 */
suspend fun keepDrawing(ctx: Context, st: DrawState, paper: Color, id: String): Block? = withContext(Dispatchers.IO) {
    val lines = st.lines
    val said = com.b72.keep_canvas.data.InkText.read(lines.map { l -> l.pts.map { it.x to it.y } })?.takeIf { t -> t.count { it.isLetterOrDigit() } >= 3 }.orEmpty()
    runCatching {
        val w = 1400
        val h = (w * st.aspect).toInt().coerceAtLeast(1)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val cv = android.graphics.Canvas(bmp)
        cv.drawColor(paper.toArgb())
        cv.scale(w / PAGE, w / PAGE)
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
        for (l in lines) {
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE; strokeWidth = l.width; color = l.color.toArgb()
                strokeCap = android.graphics.Paint.Cap.ROUND; strokeJoin = android.graphics.Paint.Join.ROUND
            }
            cv.drawPath(l.path.asAndroidPath(), p)
        }
        val f = java.io.File(imageDir(ctx), "${System.currentTimeMillis()}_draw.png")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        val strokes = lines.map { l -> InkStroke(l.color.toArgb(), l.width, FloatArray(l.pts.size * 2) { i -> if (i % 2 == 0) l.pts[i / 2].x else l.pts[i / 2].y }) }
        val extra = buildMap<String, kotlinx.serialization.json.JsonElement> {
            put("ink", JsonPrimitive(InkData.encode(strokes)))
            put("inkP", JsonPrimitive(paper.toArgb()))
            put("inkAsp", JsonPrimitive(st.aspect.toDouble()))
            if (bg != null) { put("inkBg", JsonPrimitive(bg)); put("inkBgA", JsonPrimitive(st.bgAlpha.toDouble())); put("inkBgK", JsonPrimitive(if (st.bgKeep) 1 else 0)) }
        }
        newBlock(Kind.Photo, id, path = f.path, aspect = st.aspect.toDouble().coerceIn(.6, 1.4))
            .let { b -> b.copy(data = b.data + mapOf("ocr" to JsonPrimitive(said), "ocrV" to JsonPrimitive(com.b72.keep_canvas.data.OCR_V), "lbl" to JsonPrimitive("drawing"), "cutV" to JsonPrimitive(99.0)) + extra) }
    }.getOrNull()
}

/**
 * A small sheet to draw on with a finger. Keeping it saves the drawing as a picture and adds it to the note like any photo, so it sits in the
 * same carousel, can be opened full screen and goes into a backup with the rest. The corner button opens the same drawing on a full screen.
 */
@Composable
fun DrawPane(repo: Repo, noteId: String, st: DrawState, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val inks = inkColors(cs).take(5)
    val view = remember { DrawView() }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { com.b72.keep_canvas.data.InkText.warm() }
    // the first look of the page fills the sheet; after that its shape is the drawing's own
    LaunchedEffect(box) { if (!st.aspectSet && box.width > 0) { st.aspect = box.height.toFloat() / box.width; st.aspectSet = true } }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(24.dp)).border(1.dp, cs.outlineVariant, RoundedCornerShape(24.dp)).onSizeChanged { box = it }) {
            DrawSurface(st, view, fixed = true, backdrop = cs.surfaceContainerLowest, modifier = Modifier.fillMaxSize())
            if (st.lines.isEmpty() && st.live.isEmpty()) Text("Draw here", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            inks.forEachIndexed { i, c ->
                Box(Modifier.size(30.dp).clip(CircleShape).background(c).border(if (i == st.ink) 3.dp else 0.dp, cs.secondaryContainer, CircleShape).clickable(onClickLabel = "Ink") { st.ink = i; st.tool = Tool.Pen })
            }
            Spacer(Modifier.weight(1f))
            IconButton({ st.undo() }, enabled = st.undos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            IconButton({ st.redo() }, enabled = st.redos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SizeDots(st)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (st.lines.isEmpty() || saving) return@Button
                    saving = true
                    scope.launch {
                        val block = keepDrawing(ctx, st, st.paper ?: cs.surfaceContainerLowest, "d${System.nanoTime()}")
                        block?.let { repo.appendBlock(noteId, it) }
                        onClose()
                    }
                },
                enabled = st.lines.isNotEmpty() && !saving,
            ) { Text("Keep") }
        }
    }
}

@Composable
private fun SizeDots(st: DrawState) {
    val cs = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        WIDTHS.forEachIndexed { i, w ->
            val dp = (w / 2.5f).coerceIn(3f, 16f)
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (i == st.thick) cs.secondaryContainer else Color.Transparent).clickable(onClickLabel = "Pen size") { st.thick = i },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size((dp + 4f).dp).clip(CircleShape).background(cs.onSurface)) }
        }
    }
}

/**
 * The drawing on a full screen. Opened from the sheet's corner button it carries that drawing over ([keepState]: leaving just goes back to it);
 * opened on a saved drawing ([replaceId]) keeping replaces that picture; opened on a photo ([startBg]) it starts with the photo under the
 * strokes and keeping adds a new picture, the photo itself untouched.
 */
@Composable
fun DrawEditor(repo: Repo, noteId: String, st: DrawState, replaceId: String?, startBg: String?, keepState: Boolean, onBack: () -> Unit, onSaved: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val view = remember { DrawView() }
    val inks = inkColors(cs)
    var saving by remember { mutableStateOf(false) }
    var leave by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf(false) }
    val mine = repo.note(noteId)?.photos.orEmpty().mapNotNull { it.path }

    fun useBg(path: String?) {
        scope.launch {
            if (path != null) Images.load(path, 600)?.let { st.aspect = (it.height.toFloat() / it.width).coerceIn(.5f, 2f); st.aspectSet = true }
            st.bgPath = path
        }
    }
    LaunchedEffect(Unit) { com.b72.keep_canvas.data.InkText.warm(); if (startBg != null && st.bgPath == null) useBg(startBg) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { repo.importPhoto(uri, "t${System.nanoTime()}")?.path?.let { useBg(it) } }
    }
    val ask: () -> Unit = { if (keepState || st.undos.isEmpty()) { onBack() } else { leave = true } }

    Dialog(onDismissRequest = ask, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = cs.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(ask) { Icon(Icons.Rounded.Close, "Close") }
                    Text(if (replaceId != null) "Edit drawing" else "Drawing", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton({ st.undo() }, enabled = st.undos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
                    IconButton({ st.redo() }, enabled = st.redos.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = {
                            if (saving || (st.lines.isEmpty() && replaceId == null)) return@Button
                            saving = true
                            scope.launch {
                                val b = keepDrawing(ctx, st, st.paper ?: cs.surfaceContainerLowest, replaceId ?: "d${System.nanoTime()}")
                                if (b == null) { saving = false; return@launch }
                                if (replaceId != null) repo.replaceBlock(noteId, replaceId, b) else repo.appendBlock(noteId, b)
                                onSaved()
                            }
                        },
                        enabled = !saving && (st.lines.isNotEmpty() || replaceId != null),
                    ) { Text("Keep") }
                }
                DrawSurface(st, view, fixed = false, backdrop = cs.surfaceContainer, modifier = Modifier.weight(1f).fillMaxWidth())
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(cs.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(st.tool == Tool.Pen, { st.tool = Tool.Pen }, { Text("Pen") })
                        FilterChip(st.tool == Tool.Erase, { st.tool = Tool.Erase }, { Text("Erase") })
                        inks.forEachIndexed { i, c ->
                            Box(Modifier.size(30.dp).clip(CircleShape).background(c).border(if (i == st.ink && st.tool == Tool.Pen) 3.dp else 1.dp, if (i == st.ink && st.tool == Tool.Pen) cs.primary else cs.outlineVariant, CircleShape).clickable(onClickLabel = "Ink") { st.ink = i; st.tool = Tool.Pen })
                        }
                        SizeDots(st)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Square" to 1f, "Portrait" to 1.4f, "Landscape" to .7f).forEach { (name, a) ->
                            FilterChip(kotlin.math.abs(st.aspect - a) < .01f, { st.aspect = a; st.aspectSet = true }, { Text(name) })
                        }
                        FilterChip(photos || st.bgPath != null, { photos = !photos }, { Text("Photo") }, leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp)) })
                        androidx.compose.material3.AssistChip({ view.refit(st.aspect) }, { Text("Fit") })
                    }
                    if (photos || st.bgPath != null) {
                        LazyRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { TextButton({ gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.height(64.dp)) { Text("Gallery") } }
                            if (st.bgPath != null) item { TextButton({ useBg(null) }, Modifier.height(64.dp)) { Text("None") } }
                            items(mine) { p ->
                                PhotoImage(p, 300, false, cs.primary, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).border(if (p == st.bgPath) 3.dp else 0.dp, cs.primary, RoundedCornerShape(14.dp)).clickable(onClickLabel = "Use this photo") { useBg(p) })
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
        }
    }
    if (leave) AlertDialog(
        onDismissRequest = { leave = false },
        title = { Text("Leave without keeping?") },
        text = { Text("The changes to this drawing will be lost.") },
        confirmButton = { TextButton({ leave = false; onBack() }) { Text("Leave", color = cs.error) } },
        dismissButton = { TextButton({ leave = false }) { Text("Keep drawing") } },
    )
}
