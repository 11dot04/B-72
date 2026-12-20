@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.ui.draw.drawWithContent
import com.b72.keep_canvas.ui.board.swatchOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.layer.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Loaded
import com.b72.keep_canvas.data.Note
import com.b72.keep_canvas.data.Repo
import com.b72.keep_canvas.ui.board.Card
import com.b72.keep_canvas.ui.board.CardFace
import com.b72.keep_canvas.ui.board.Lay
import com.b72.keep_canvas.ui.board.Scale
import com.b72.keep_canvas.ui.board.Tones
import com.b72.keep_canvas.ui.board.WIDE
import com.b72.keep_canvas.ui.board.arrange
import com.b72.keep_canvas.ui.board.orderNotes
import com.b72.keep_canvas.ui.board.shuffle
import com.b72.keep_canvas.ui.board.bottomOf
import com.b72.keep_canvas.ui.board.cardWidth
import com.b72.keep_canvas.ui.board.cardsFor
import com.b72.keep_canvas.ui.board.lay
import com.b72.keep_canvas.ui.board.placeKey
import com.b72.keep_canvas.ui.board.settle
import com.b72.keep_canvas.ui.board.valid
import com.b72.keep_canvas.ui.board.LAYOUT_VERSION
import com.b72.keep_canvas.ui.board.versionKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal fun hsl(h: Float, s: Float, l: Float) = Color(ColorUtils.HSLToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s, l)))

/** The error red nudged up to 20 degrees toward the canvas hue, so a delete button belongs to the board instead of sitting on it like a sticker. */
private fun harmonised(c: Color, hue: Float): Color {
    val hsl = FloatArray(3); ColorUtils.colorToHSL(c.toArgb(), hsl)
    val d = ((hue - hsl[0] + 540f) % 360f) - 180f
    hsl[0] = (hsl[0] + d.coerceIn(-1f, 1f) * minOf(20f, kotlin.math.abs(d) * .5f) + 360f) % 360f
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun hueGap(a: Float, b: Float): Float { val d = kotlin.math.abs(((a - b) % 360f + 360f) % 360f); return min(d, 360f - d) }

/**
 * The hue most of a canvas's photos agree on (within 35 degrees of each other), averaged around the colour wheel.
 * One hue, so the whole board is one palette instead of one colour per photo.
 */
private fun dominantHue(hues: List<Float>): Float {
    if (hues.size < 2) return hues[0]
    var best = hues[0]; var bestN = 0
    for (h in hues) { val n = hues.count { hueGap(it, h) <= 35f }; if (n > bestN) { bestN = n; best = h } }
    val near = hues.filter { hueGap(it, best) <= 35f }
    val x = near.sumOf { Math.cos(Math.toRadians(it.toDouble())) }
    val y = near.sumOf { Math.sin(Math.toRadians(it.toDouble())) }
    return ((Math.toDegrees(Math.atan2(y, x)) + 360.0) % 360.0).toFloat()
}

/**
 * Card colours for one canvas: the tonal containers of its one palette (primary, secondary, tertiary, and a light surface tone),
 * the way Material 3 builds a whole scheme from a single colour, so the cards belong together and to the ground behind them.
 */
private fun swatchesFor(h: Float, dark: Boolean): List<Pair<Color, Color>> = if (dark) listOf(
    hsl(h, .55f, .36f) to hsl(h, .7f, .93f), hsl(h + 10f, .5f, .32f) to hsl(h + 10f, .6f, .93f),
    hsl(h + 346f, .52f, .33f) to hsl(h + 346f, .6f, .93f), hsl(h, .34f, .27f) to hsl(h, .4f, .92f),
) else listOf(
    hsl(h, .6f, .72f) to hsl(h, .5f, .12f), hsl(h + 10f, .55f, .8f) to hsl(h + 10f, .5f, .12f),
    hsl(h + 346f, .6f, .8f) to hsl(h + 346f, .5f, .12f), hsl(h, .55f, .92f) to hsl(h, .5f, .12f),
)

/** The canvas takes its colour from its photos: a pastel wash in light mode, a deep tint of the same hue in dark mode. Cards stay bright either way. */
private fun tonesFor(hue: Float, dark: Boolean, error: Color, sw: List<Pair<Color, Color>>, blockHue: Map<String, Float>) = if (dark) Tones(
    bg = hsl(hue, .62f, .19f), onBg = hsl(hue, .35f, .94f),
    primary = hsl(hue, .82f, .74f), onPrimary = hsl(hue, .7f, .1f),
    pc = hsl(hue, .55f, .36f), onPc = hsl(hue, .7f, .93f),
    sc = hsl(hue + 10f, .5f, .32f), onSc = hsl(hue + 10f, .6f, .93f),
    tc = hsl(hue + 346f, .52f, .33f), onTc = hsl(hue + 346f, .6f, .93f),
    error = error, swatches = sw, blockHue = blockHue,
) else Tones(
    bg = hsl(hue, .62f, .84f), onBg = hsl(hue, .45f, .1f),
    primary = hsl(hue, .55f, .38f), onPrimary = hsl(hue, .4f, .97f),
    pc = hsl(hue, .6f, .72f), onPc = hsl(hue, .5f, .12f),
    sc = hsl(hue + 10f, .55f, .8f), onSc = hsl(hue + 10f, .5f, .12f),
    tc = hsl(hue + 346f, .6f, .8f), onTc = hsl(hue + 346f, .5f, .12f),
    error = error, swatches = sw, blockHue = blockHue,
)

suspend fun hueOfPhoto(path: String): Float? {
    val bmp = Images.load(path, 160) ?: return null
    val rgbs = withContext(Dispatchers.Default) {
        val pal = Palette.from(bmp.asAndroidBitmap()).generate()
        listOfNotNull(pal.vibrantSwatch, pal.lightVibrantSwatch, pal.dominantSwatch, pal.darkVibrantSwatch).map { it.rgb }
    }
    for (rgb in rgbs) {
        val hh = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hh)
        if (hh[1] > .18f) return hh[0]
    }
    return null
}

/** The one hue a set of photos agrees on, or null when none of them has colour to speak of. */
suspend fun canvasHue(paths: List<String>): Float? {
    val hs = paths.mapNotNull { hueOfPhoto(it) }
    return if (hs.isEmpty()) null else dominantHue(hs)
}

/** The palette of a canvas of that hue: the very one its board is drawn in, so a page that borrows it matches the board it leads to. */
fun canvasTones(hue: Float, dark: Boolean, error: Color): Tones = tonesFor(hue, dark, harmonised(error, hue), swatchesFor(hue, dark), emptyMap())

/** The canvas takes one palette from the photos on it, and every card is a tone of it. */
@Composable
private fun rememberTones(paths: List<String>, blockPhoto: Map<String, String>): Tones {
    val err = MaterialTheme.colorScheme.error
    val fallback = remember { FloatArray(3) }.also { ColorUtils.colorToHSL(MaterialTheme.colorScheme.primary.toArgb(), it) }[0]
    val hues by produceState(listOf(fallback), paths) {
        val found = ArrayList<Float>()
        for (p in paths.take(4)) {
            hueOfPhoto(p)?.let { found.add(it); value = found.toList() }
        }
    }
    val dark = isAppDark()
    // one hue for the whole board: each card takes a tone of it, never a colour of its own photo
    return remember(hues, err, dark) { val h = dominantHue(hues); tonesFor(h, dark, harmonised(err, h), swatchesFor(h, dark), emptyMap()) }
}

/** Dark system-bar icons while a bright pastel screen is up, put back when it leaves. */
@Composable
fun LightStatusBar(light: Boolean = true) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        val w = (view.context as? android.app.Activity)?.window
        val c = w?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val was = c?.isAppearanceLightStatusBars
        c?.isAppearanceLightStatusBars = light
        onDispose { if (was != null) c.isAppearanceLightStatusBars = was }
    }
}

/** A tag's canvas: every block of every note with the tag, laid out like a collage. Long-press a card to move it. */
@Composable
fun BoardScreen(repo: Repo, loaded: Loaded?, tag: String, onBack: () -> Unit, onOpen: (String) -> Unit, onAdd: () -> Unit, onStickers: () -> Unit = {}) {
    val notes = loaded?.library?.notes.orEmpty()
    val photos = remember(notes, tag) {
        notes.filter { tag in it.tags }.flatMap { n -> n.blocks.mapNotNull { b -> b.path?.takeIf { b.kind == Kind.Photo || b.kind in com.b72.keep_canvas.data.RECORD_KINDS } } }.take(4)
    }
    val blockPhoto = remember(notes, tag) {
        buildMap {
            for (n in notes) {
                if (tag !in n.tags) continue
                val p = n.photos.firstOrNull()?.path ?: n.cover?.path ?: continue
                for (b in n.blocks) put(b.id, p)
            }
        }
    }
    val t = rememberTones(photos, blockPhoto)
    // marks take their colours from this canvas: its own accent, a harmonised red, two of its photo hues, the ink that reads on the ground, and a fifth hue
    val markColors = remember(t) {
        listOf(t.primary, t.error, t.swatches.getOrNull(1)?.first ?: t.pc, t.onBg, t.swatches.getOrNull(2)?.first ?: t.tc)
    }
    val density = LocalDensity.current
    LightStatusBar(!isAppDark())
    val tm = rememberTextMeasurer()
    var retidy by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf<List<Card>>(emptyList()) }
    var dragId by remember { mutableStateOf<String?>(null) }
    var liftTick by remember { mutableIntStateOf(0) }
    val force = remember { booleanArrayOf(false) } // set by the re-tidy button, consumed by the next layout
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val pan = remember { Pan(scope) }
    var gridPref by UiPrefs.boardGrid
    val grid = gridPref == 1
    var textEdit by remember { mutableStateOf<Pair<String?, String>?>(null) }
    val isDark = isAppDark()
    var finger by remember { mutableStateOf<Offset?>(null) }
    val placed = remember(tag) { PlacedState(repo, tag) }
    LaunchedEffect(loaded != null) { placed.seed() }
    var trayMode by remember { androidx.compose.runtime.mutableIntStateOf(0) } // 0 shut, 1 artifacts, 2 marks and stamps

    androidx.compose.runtime.CompositionLocalProvider(LocalMarkColors provides markColors) {
    // while a picture of the canvas is taken the buttons and the blur are put away, so the copy of the window shows only the canvas
    var exporting by remember { mutableStateOf(false) }
    var boardBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().keyContainer("board-$tag", 28.dp, reveal = true).background(t.bg).onGloballyPositioned { boardBounds = it.boundsInWindow() }) {
        val swPx = with(density) { maxWidth.toPx() }
        val shPx = with(density) { maxHeight.toPx() }
        // The canvas is sized from the window's shorter side, held to a phone-sized reference. A phone on its side then shows the same cards at the same
        // size over a wider stretch of canvas (rather than cards that grow with the width), and a tablet shows more cards instead of enormous ones.
        // In portrait on a phone this is the width itself, so every saved layout comes out exactly as before.
        val cw = minOf(swPx, shPx, with(density) { 520.dp.toPx() }) * WIDE
        val s = remember(cw, density, tm) { Scale(cw, density, tm) }
        val topInset = with(density) { WindowInsets.statusBars.getTop(density).toFloat() } + with(density) { 72.dp.toPx() }

        LaunchedEffect(notes, tag, s, retidy) {
            val raw = cardsFor(notes, tag) { b, big -> val w = cardWidth(b, big); w to lay(b, w, s).h / s.cw }
            val all = force[0]
            force[0] = false
            // notes are laid out in an order that keeps related ones together; every press of the wand starts from somewhere new
            val vec = if (raw.size > 2 && (all || raw.any { !it.placed })) repo.vectors(raw.map { it.noteId }.toSet()) else emptyMap()
            val order = orderNotes(raw.map { it.noteId }.distinct(), vec, if (all) shuffle else 0)
            val fresh = raw.sortedBy { order.indexOf(it.noteId) }
            val changed = withContext(Dispatchers.Default) { arrange(fresh, all) }
            cards = fresh
            if (changed.isNotEmpty()) persist(repo, tag, changed)
            if (all) pan.home()
        }

        // while a card is held near an edge the canvas slides that way, and the card goes with it, so it can be carried a long way in one hold
        LaunchedEffect(dragId) {
            if (dragId == null) return@LaunchedEffect
            var last = androidx.compose.runtime.withFrameNanos { it }
            val edge = with(density) { 90.dp.toPx() }
            val speed = with(density) { 900.dp.toPx() }
            val bottomStart = shPx - with(density) { 210.dp.toPx() }
            while (true) {
                val now = androidx.compose.runtime.withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceAtMost(.05f); last = now
                val f = finger; val c = cards.firstOrNull { it.id == dragId }
                if (f != null && c != null) {
                    val dx = (if (f.x < edge) -(edge - f.x) / edge else if (f.x > swPx - edge) (f.x - (swPx - edge)) / edge else 0f).coerceIn(-1f, 1f)
                    val dy = (if (f.y < topInset + edge * .5f) -((topInset + edge * .5f) - f.y) / (edge * .5f) else if (f.y > bottomStart) (f.y - bottomStart) / (edge * 1.1f) else 0f).coerceIn(-1f, 1f)
                    if (dx != 0f || dy != 0f) {
                        val v = speed * dt
                        pan.stop(); pan.x -= dx * v; pan.y -= dy * v
                        c.x += dx * v / s.cw; c.y += dy * v / s.cw; c.moved()
                    }
                }
            }
        }

        // the ground is one flat tone, so a card's ring (the same tone) always reads as a clean gap
        val groundAt: (Offset) -> Color = { t.bg }
        val lumCache = remember { HashMap<String, Float>() }
        val ordered = liftTick.let { cards }.sortedWith(compareBy<Card> { com.b72.keep_canvas.ui.board.zKey(it) })
        val origin = { Offset(pan.x, pan.y) }
        // one card per note carries the container: the one last tapped, else the note's first
        val heroes = cards.groupBy { it.noteId }.map { (note, own) -> (own.firstOrNull { it.id == Opening.from[note] } ?: own.first()).id }.toSet()
        val handOff = rememberHandOff()
        val ticks = rememberTicks()
        val appCtx = androidx.compose.ui.platform.LocalContext.current
        var more by remember { mutableStateOf(false) }
        val rankOf = ordered.mapIndexed { i, c -> c.id to (i + 1f) / (ordered.size + 1f) }.toMap()   // 0..1, in the order the cards are drawn: below the floating bars at 10
        Box(
            Modifier.fillMaxSize().then(if (exporting) Modifier else Modifier.topBlur(6.dp, .14f))
                // and a wash of the ground colour from the top edge, so the title keeps its contrast over a bright photo
                .drawWithContent { drawContent(); if (!exporting) drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to t.bg.copy(alpha = .8f), 1f to Color.Transparent, endY = size.height * .13f)) }
                .panning(pan).pointerInput(Unit) { detectTapGestures(onDoubleTap = { pan.home() }) },
        ) {
            if (grid) Canvas(Modifier.fillMaxSize()) {
                // a dot grid that travels with the canvas
                val step = 26.dp.toPx()
                val ox = ((pan.x % step) + step) % step
                val oy = (((pan.y + topInset) % step) + step) % step
                val dots = ArrayList<Offset>()
                var x = ox
                while (x < size.width) { var y = oy; while (y < size.height) { dots.add(Offset(x, y)); y += step }; x += step }
                drawPoints(dots, androidx.compose.ui.graphics.PointMode.Points, t.onBg.copy(alpha = .16f), 2.2.dp.toPx(), StrokeCap.Round)
            }
            for (c in ordered) key(c.id) {
                BoardCard(
                    c, s, t, topInset, origin, groundAt,
                    dragging = dragId == c.id,
                    all = cards,
                    hero = heroes.contains(c.id),
                    rank = rankOf[c.id] ?: 0f,
                    onDragStart = {
                        dragId = c.id
                        c.lift = (cards.maxOfOrNull { it.lift } ?: 0) + 1
                        liftTick++
                        ticks.lift()
                    },
                    onMove = { dx, dy -> c.x += dx / s.cw; c.y += dy / s.cw; c.moved() },
                    onFinger = { finger = it },
                    onDrop = {
                        settle(c, cards)
                        c.moved()
                        dragId = null; finger = null
                        persist(repo, tag, listOf(c))
                    },
                    onOpen = { ticks.tick(); handOff({ Opening.from[c.noteId] = c.id }, { onOpen(c.noteId) }) },
                    onNudge = { dx, dy ->
                        c.x += dx; c.y += dy
                        settle(c, cards); c.moved(); persist(repo, tag, listOf(c))
                    },
                )
            }
            // arrows are annotations above the cards; they sit out while a card is being dragged
            Canvas(Modifier.fillMaxSize()) {
                cards.forEach { it.rev }
                if (dragId == null) translate(pan.x, pan.y) { arrows(com.b72.keep_canvas.ui.board.arrowsFor(cards), s.cw, topInset, t.primary) }
            }
            // marks, text and stickers the person put here themselves, above everything
            PlacedLayer(placed, s.cw, topInset, t.primary, t.onBg, origin, backdrop = { x, y, w, h -> lightnessAcross(ordered, lumCache, x, y, w, h, Math.sqrt(t.bg.luminance().toDouble()).toFloat()) }) { id -> textEdit = id to (placed.items.firstOrNull { it.id == id }?.k?.removePrefix("t:") ?: "") }
        }
        if (cards.isEmpty() && loaded != null) Text(
            "Nothing on this canvas yet", style = flexStyle(22.sp, wght = 600, rond = 40f), color = t.onBg.copy(alpha = .6f),
            modifier = Modifier.align(Alignment.Center),
        )

        if (!exporting) Row(Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val btn = IconButtonDefaults.iconButtonColors(containerColor = t.pc, contentColor = t.onPc)
            IconButton(onClick = onBack, colors = btn) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Text(
                tag.replaceFirstChar { it.uppercase() }, style = flexStyle(26.sp, wght = 720, wdth = 108f, rond = 40f), color = t.onBg, maxLines = 1,
                // the name shrinks to fit the room the buttons leave, rather than being cut off
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 26.sp),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            // undo and redo only exist once there is something to undo or redo
            androidx.compose.animation.AnimatedVisibility(placed.canUndo) { IconButton(onClick = { placed.undo() }, colors = btn) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") } }
            androidx.compose.animation.AnimatedVisibility(placed.canRedo) { IconButton(onClick = { placed.redo() }, colors = btn) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") } }
            // arrange mode: out of it a pan never moves a stamp or a text, in it all of them can be dragged
            IconButton(onClick = { placed.editing = !placed.editing; placed.selected = null }, colors = btn) {
                Icon(if (placed.editing) Icons.Rounded.Check else Icons.Rounded.OpenWith, if (placed.editing) "Done arranging" else "Arrange stamps and text")
            }
            Box {
                IconButton(onClick = { more = true }, colors = btn) { Icon(Icons.Rounded.MoreVert, "More") }
                androidx.compose.material3.DropdownMenu(more, { more = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(if (grid) "Hide the dot grid" else "Show the dot grid") },
                        leadingIcon = { Icon(Icons.Rounded.GridOn, null) },
                        onClick = { more = false; gridPref = 1 - gridPref },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Share as image") },
                        leadingIcon = { Icon(Icons.Rounded.Share, null) },
                        onClick = {
                            more = false
                            scope.launch {
                                val bmp = try {
                                    exporting = true
                                    repeat(3) { androidx.compose.runtime.withFrameNanos { } }   // let the buttons and the blur leave the screen
                                    runCatching { captureBoard(appCtx, boardBounds) }.getOrNull()
                                } finally { exporting = false }
                                if (bmp != null) shareBoardImage(appCtx, bmp, tag)
                            }
                        },
                    )
                }
            }
        }
        if (placed.drawing) {
            DrawLayer(placed, (-pan.x).roundToInt(), (-pan.y).roundToInt(), s.cw, topInset, Modifier.fillMaxSize())
            if (!exporting) DrawBar(placed, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 112.dp))
        }
        if (!exporting) PlacedBar(placed, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 112.dp)) { id -> textEdit = id to (placed.items.firstOrNull { it.id == id }?.k?.removePrefix("t:") ?: "") }
        if (trayMode != 0 && !exporting) PlacedTray(
            marks = trayMode == 2,
            stickers = loaded?.library?.stickers.orEmpty().mapNotNull { ((it as? kotlinx.serialization.json.JsonObject)?.get("p") as? kotlinx.serialization.json.JsonPrimitive)?.content },
            onStamp = { key, _ ->
                trayMode = 0
                val c = placed.nextColour()
                val isT = key.startsWith("t:")
                val w = if (isT) .42f else .22f
                placed.add(com.b72.keep_canvas.data.Stuck("p${System.nanoTime()}", key, centreX((-pan.x).roundToInt(), swPx, s.cw, w), centreY((-pan.y).roundToInt(), shPx, s.cw, topInset, w), w, ((placed.items.size % 5) - 2) * 4f, c, if (isT) 0f else w))
            },
            onSticker = { p ->
                trayMode = 0
                val w = .17f
                placed.add(com.b72.keep_canvas.data.Stuck("p${System.nanoTime()}", "s:$p", centreX((-pan.x).roundToInt(), swPx, s.cw, w), centreY((-pan.y).roundToInt(), shPx, s.cw, topInset, w), w, ((placed.items.size % 5) - 2) * 4f))
            },
            onClose = { trayMode = 0 },
        )
        textEdit?.let { (id, initial) ->
            val (look0, body0) = stickerLookOf(initial)
            var txt by remember(id) { mutableStateOf(body0) }
            // the font comes first: Instrument Serif (the plain text) or Modak, whose six looks are offered only once Modak is chosen
            var modakOn by remember(id) { mutableStateOf(look0 > 0) }
            var look by remember(id) { mutableStateOf(if (look0 > 0) look0 else 1) }
            val modakFam = resFamily(androidx.compose.ui.platform.LocalContext.current, "modak")
            val hasModak = modakFam != null
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { textEdit = null },
                title = { Text(if (id == null) "Add text" else "Edit text") },
                text = {
                    androidx.compose.foundation.layout.Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                        // what it will look like, in the chosen face
                        androidx.compose.material3.Surface(
                            Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(Modifier.fillMaxWidth().heightIn(min = 84.dp).padding(16.dp), contentAlignment = Alignment.CenterStart) {
                                val shown = txt.ifBlank { "Your words" }
                                if (modakOn && modakFam != null) ModakText(shown, look, MaterialTheme.colorScheme.primary, with(density) { 240.dp.toPx() }, modakFam)
                                else androidx.compose.foundation.text.BasicText(shown, style = androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontSize = 30.sp, lineHeight = 34.sp, color = MaterialTheme.colorScheme.onSurface))
                            }
                        }
                        androidx.compose.material3.OutlinedTextField(txt, { txt = it }, minLines = 2, label = { Text("Your words") }, modifier = Modifier.fillMaxWidth())
                        if (hasModak) {
                            Text("FONT", style = androidx.compose.ui.text.TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .6.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                            GroupTabs(listOf("Instrument Serif", "Modak"), emptyList(), if (modakOn) 1 else 0, { modakOn = it == 1 })
                            if (modakOn) {
                                Text("Modak is a fat, inflated display face. Choose how it is set:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                                androidx.compose.foundation.layout.Row(
                                    Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                                ) { for (i in 1 until LOOK_NAMES.size) androidx.compose.material3.FilterChip(look == i, { look = i }, label = { Text(LOOK_NAMES[i]) }) }
                            }
                        }
                    }
                },
                confirmButton = {
                    androidx.compose.material3.TextButton({
                        val v = txt.trim()
                        if (v.isNotEmpty()) {
                            if (id == null) placed.add(com.b72.keep_canvas.data.Stuck("p${System.nanoTime()}", "t:" + withLook(if (modakOn) look else 0, v), centreX((-pan.x).roundToInt(), swPx, s.cw, .3f), centreY((-pan.y).roundToInt(), shPx, s.cw, topInset, .1f), .3f, 0f, 3))
                            else placed.update(id) { it.copy(k = "t:" + withLook(if (modakOn) look else 0, v)) }
                        }
                        textEdit = null
                    }) { Text("Done") }
                },
                dismissButton = { androidx.compose.material3.TextButton({ textEdit = null }) { Text("Cancel") } },
            )
        }
        // the five tools stand in a floating bar along the bottom, all in view; the new-note button beside it
        if (!exporting) Row(Modifier.align(Alignment.BottomCenter).widthIn(max = 640.dp).navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(30.dp)).background(t.tc).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            val on = IconButtonDefaults.iconButtonColors(contentColor = t.onTc, disabledContentColor = t.onTc.copy(alpha = .35f))
            IconButton(onClick = { trayMode = 1 }, colors = on) { Icon(Icons.Rounded.AddReaction, "Stickers and artifacts") }
            IconButton(onClick = { textEdit = null to "" }, colors = on) { Icon(Icons.Rounded.TextFields, "Add text") }
            IconButton(onClick = { trayMode = 2 }, colors = on) { Icon(Icons.Rounded.Draw, "Stamps") }
            IconButton(onClick = { placed.drawing = !placed.drawing; placed.selected = null }, colors = IconButtonDefaults.iconButtonColors(containerColor = if (placed.drawing) t.primary else Color.Transparent, contentColor = if (placed.drawing) t.onPrimary else t.onTc)) { Icon(Icons.Rounded.Gesture, "Draw, arrows and scribbles") }
            IconButton(onClick = { force[0] = true; shuffle++; retidy++ }, colors = on) { Icon(Icons.Rounded.AutoFixHigh, "Arrange the canvas again") }
        }
        Spacer(Modifier.width(10.dp))
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.size(64.dp),
            shape = RoundedCornerShape(22.dp),
            containerColor = t.primary,
            contentColor = t.onPrimary,
        ) { Icon(Icons.Rounded.Edit, "New note", Modifier.size(26.dp)) }
        }
    }
}
}

/** Where to drop a new item so it lands in the middle of what is on screen (fractions of the canvas width). */
private fun centreX(scroll: Int, sw: Float, cw: Float, w: Float) = (scroll + sw / 2) / cw - w / 2
private fun centreY(scroll: Int, sh: Float, cw: Float, topInset: Float, h: Float) = (scroll + sh / 2 - topInset) / cw - h / 2

private fun persist(repo: Repo, tag: String, changed: List<Card>) {
    val latest = repo.loaded?.library?.notes ?: return
    val out = mutableListOf<Note>()
    for ((id, cs) in changed.groupBy { it.noteId }) {
        val n = latest.firstOrNull { it.id == id } ?: continue
        out.add(n.copy(places = n.places + (versionKey(tag) to listOf(LAYOUT_VERSION, 0.0)) + cs.associate { placeKey(tag, it.b) to listOf(it.x.toDouble(), it.y.toDouble()) }))
    }
    if (out.isNotEmpty()) repo.upsertAll(out)
}

@Composable
private fun BoardCard(
    c: Card, s: Scale, t: Tones, topInset: Float, origin: () -> Offset, groundAt: (Offset) -> Color,
    dragging: Boolean, all: List<Card>, hero: Boolean, rank: Float,
    onDragStart: () -> Unit, onMove: (Float, Float) -> Unit, onFinger: (Offset) -> Unit, onDrop: () -> Unit, onOpen: () -> Unit, onNudge: (Float, Float) -> Unit,
) {
    val u = s.u
    val l: Lay = remember(c.b, c.w, s) { lay(c.b, c.w, s) }
    val ring = u * .012f
    val bare = c.bare
    val rev = c.rev // the card's position is a plain field; this read makes the card follow it
    val bad = rev >= 0 && dragging && !valid(c, all)
    val start by androidx.compose.runtime.rememberUpdatedState(onDragStart)
    val move by androidx.compose.runtime.rememberUpdatedState(onMove)
    val drop by androidx.compose.runtime.rememberUpdatedState(onDrop)
    val fingerCb by androidx.compose.runtime.rememberUpdatedState(onFinger)
    val radius = if (bare) 0f else u * .07f
    val bareRing = if (bad) t.error.copy(alpha = .28f) else Color.Transparent
    val pos = animateOffsetAsState(
        Offset(c.x * s.cw, c.y * s.cw + topInset),
        if (dragging) snap<Offset>() else MaterialTheme.motionScheme.defaultSpatialSpec<Offset>(),
        label = "pos",
    )
    val lift by animateFloatAsState(if (dragging) 1.04f else 1f, MaterialTheme.motionScheme.fastSpatialSpec<Float>(), label = "lift")
    Box(
        Modifier
            .offset { IntOffset((pos.value.x + origin().x).roundToInt(), (pos.value.y + origin().y).roundToInt()) }
            .size(s.dp(c.w * s.cw), s.dp(c.h * s.cw))
            .scale(lift)
            // the tapped card grows into the note page and shrinks back into it (one card per note: a shared element needs a unique key).
            // It sits above the tilt, so the tilt travels with it, and is not clipped in flight, which would shave a tilted card's corners.
            // The other cards stay where they are, in the canvas's own layer
            .then(if (hero) Modifier.noteContainer(c.noteId, s.dp(radius).coerceAtLeast(12.dp), z = rank, loose = true) else Modifier)
            .rotate(Math.toDegrees(c.angle.toDouble()).toFloat())
            .drawBehind {
                // the ring is the colour of the ground beneath the card, so it reads as a gap whatever the ground is doing there
                val col = if (bare) bareRing else if (bad) t.error else groundAt(Offset(pos.value.x + origin().x + size.width / 2f, pos.value.y + origin().y + size.height / 2f))
                drawRoundRect(col, cornerRadius = androidx.compose.ui.geometry.CornerRadius(s.dp(radius + ring).toPx()))
            }
            .padding(s.dp(ring))
            .clip(RoundedCornerShape(s.dp(radius)))
            .semantics {
                contentDescription = c.label
                // dragging is not possible with a screen reader, so moving is offered as actions
                customActions = listOf(
                    CustomAccessibilityAction("Move up") { onNudge(0f, -.06f); true },
                    CustomAccessibilityAction("Move down") { onNudge(0f, .06f); true },
                    CustomAccessibilityAction("Move left") { onNudge(-.06f, 0f); true },
                    CustomAccessibilityAction("Move right") { onNudge(.06f, 0f); true },
                )
            }
            .clickable(onClickLabel = "Open note", onClick = onOpen)
            .pointerInput(c.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { start() },
                    onDrag = { ch, amt -> ch.consume(); move(amt.x, amt.y); fingerCb(Offset(pos.value.x + origin().x + ch.position.x, pos.value.y + origin().y + ch.position.y)) },
                    onDragEnd = { drop() },
                    onDragCancel = { drop() },
                )
            },
    ) { CardFace(c.b, l, s, t) }
}

/**
 * A bold, hand-drawn arrow: one fat marker pass that swells in the middle and thins at both ends, then a two-stroke head
 * that follows the curve's own direction. Drawn above the cards, so it only exists where it is clear of them.
 */
private fun DrawScope.arrows(list: List<com.b72.keep_canvas.ui.board.Arrow>, cw: Float, topInset: Float, color: androidx.compose.ui.graphics.Color) {
    val u = cw / WIDE
    fun px(o: Offset) = Offset(o.x * cw, o.y * cw + topInset)
    for (a in list) {
        val p0 = px(a.p0); val c1 = px(a.c1); val c2 = px(a.c2); val p3 = px(a.p3)
        fun at(t: Float): Offset {
            val v = 1f - t
            return p0 * (v * v * v) + c1 * (3 * v * v * t) + c2 * (3 * v * t * t) + p3 * (t * t * t)
        }
        val base = u * .014f
        val n = 36
        // the shaft stops a little short of the tip so the head's strokes carry the point
        var prev = at(0f)
        for (i in 1..n) {
            val t = i / n.toFloat() * .96f
            val cur = at(t)
            val w = base * (.45f + .55f * sin(PI.toFloat() * (t / .96f).coerceIn(0f, 1f).let { it * .9f + .05f }))
            drawLine(color, prev, cur, w, StrokeCap.Round)
            prev = cur
        }
        val tip = p3
        val back = at(.9f)
        val h = atan2(tip.y - back.y, tip.x - back.x)
        val hl = u * .05f
        for (da in listOf(.5f, -.5f)) {
            val e = tip - Offset(cos(h + da), sin(h + da)) * hl
            val mid = (tip + e) / 2f + Offset(-sin(h + da), cos(h + da)) * (hl * .08f * if (da > 0) 1f else -1f)
            val path = Path().apply { moveTo(tip.x, tip.y); quadraticTo(mid.x, mid.y, e.x, e.y) }
            drawPath(path, color, style = Stroke(width = base * .9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}


/** Where the canvas is, in pixels: dragged by a finger, flung with momentum, and with no edge in any direction. */
class Pan(private val scope: kotlinx.coroutines.CoroutineScope) {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
    private var job: kotlinx.coroutines.Job? = null

    fun stop() { job?.cancel() }

    /** Back to the top-left corner, where the cards start. */
    fun home() {
        job?.cancel()
        job = scope.launch {
            val a = androidx.compose.animation.core.Animatable(androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset.VectorConverter)
            a.animateTo(androidx.compose.ui.geometry.Offset.Zero, androidx.compose.animation.core.spring(dampingRatio = .85f, stiffness = 140f)) { x = value.x; y = value.y }
        }
    }

    fun fling(vx: Float, vy: Float) {
        job?.cancel()
        job = scope.launch {
            val decay = androidx.compose.animation.core.exponentialDecay<Float>(frictionMultiplier = 1.2f)
            launch { androidx.compose.animation.core.Animatable(x).also { it.animateDecay(vx, decay) { x = value } } }
            launch { androidx.compose.animation.core.Animatable(y).also { it.animateDecay(vy, decay) { y = value } } }
        }
    }
}

/** Drag anywhere that is not a card being moved to slide the canvas about; lift the finger and it keeps going. */
private fun Modifier.panning(pan: Pan): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        pan.stop()
        val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        val slop = awaitTouchSlopOrCancellation(down.id) { change, over -> change.consume(); pan.x += over.x; pan.y += over.y }
            ?: return@awaitEachGesture
        tracker.addPosition(slop.uptimeMillis, slop.position)
        drag(slop.id) { ch ->
            val d = ch.positionChange()
            pan.x += d.x; pan.y += d.y
            tracker.addPosition(ch.uptimeMillis, ch.position)
            ch.consume()
        }
        val v = tracker.calculateVelocity()
        pan.fling(v.x, v.y)
    }
}

/**
 * How light the card under a point is (0 dark, 1 light), for stickers to read against it: a photo's average, else a pastel card's usual lightness;
 * null when no card is there, which leaves the page's own tone. [ordered] runs bottom to top; [cache] keeps each photo's sampled value.
 */
/**
 * What a sticker sits on as a whole, not at one point: the lightness under a grid of points across its box (a photo's average, a pastel
 * card's usual lightness, the page's own tone where nothing is), averaged. One edge of a photo grazing the box no longer flips the colour.
 */
private fun lightnessAcross(ordered: List<com.b72.keep_canvas.ui.board.Card>, cache: HashMap<String, Float>, x: Float, y: Float, w: Float, h: Float, page: Float): Float {
    var sum = 0f; var n = 0
    for (j in 0 until 3) for (i in 0 until 8) {
        sum += lightnessUnder(ordered, cache, x + w * (.04f + .92f * i / 7f), y + h * (.2f + .6f * j / 2f)) ?: page
        n++
    }
    return sum / n
}

private fun lightnessUnder(ordered: List<com.b72.keep_canvas.ui.board.Card>, cache: HashMap<String, Float>, x: Float, y: Float): Float? {
    val top = ordered.lastOrNull { val r = it.rect; x >= r.left && x <= r.right && y >= r.top && y <= r.bottom } ?: return null
    val p = top.b.path ?: return .85f
    return cache.getOrPut(p) {
        runCatching {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(p, o)
            val sample = maxOf(1, maxOf(o.outWidth, o.outHeight) / 96)
            val bmp = android.graphics.BitmapFactory.decodeFile(p, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@runCatching .5f
            val one = android.graphics.Bitmap.createScaledBitmap(bmp, 1, 1, true).getPixel(0, 0)
            androidx.core.graphics.ColorUtils.calculateLuminance(one).toFloat().let { Math.sqrt(it.toDouble()).toFloat() }
        }.getOrDefault(.5f)
    }
}
