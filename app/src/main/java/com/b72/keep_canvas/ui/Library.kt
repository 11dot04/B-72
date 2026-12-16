@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.b72.keep_canvas.ui

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.rounded.Share
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.verticalScroll
import com.b72.keep_canvas.data.str
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.asComposePath
import androidx.graphics.shapes.toPath
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.dbl
import com.b72.keep_canvas.data.field
import com.b72.keep_canvas.data.nums
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Loaded
import com.b72.keep_canvas.data.Note
import com.b72.keep_canvas.data.recSub
import com.b72.keep_canvas.data.seedOf

private class Shelf(val name: String, val kind: Kind, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val SHELVES = listOf(
    Shelf("Music", Kind.Track, Icons.Rounded.MusicNote),
    Shelf("Books", Kind.Book, Icons.Rounded.MenuBook),
    Shelf("Films", Kind.Film, Icons.Rounded.Movie),
    Shelf("Recipes", Kind.Recipe, Icons.Rounded.Restaurant),
    Shelf("Links", Kind.Link, Icons.Rounded.Link),
)

private val SQUARE_SHAPES by lazy {
    listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie12Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Gem, MaterialShapes.Bun, MaterialShapes.Flower, MaterialShapes.Cookie6Sided, MaterialShapes.Pentagon)
}

/** Only recipes get the expressive frames, one each in turn; everything else keeps its plain cover. */
@Composable
private fun coverShape(k: Kind, n: Int): Shape = when (k) {
    Kind.Track -> CircleShape
    Kind.Recipe -> SQUARE_SHAPES[n % SQUARE_SHAPES.size].toShape()
    Kind.Link -> RoundedCornerShape(32.dp)
    else -> RoundedCornerShape(28.dp)
}

/** Where to look in a photo so its subject sits in the middle of a square frame (the subject box is read from the cut-out). */
private fun subjectAlign(b: Block): Alignment {
    val box = b.nums("cutBox")?.takeIf { it.size >= 4 } ?: return Alignment.Center
    val ar = b.dbl("cutAspect")?.toFloat()?.takeIf { it > 0f } ?: return Alignment.Center
    val cx = ((box[0] + box[2]) / 2).toFloat(); val cy = ((box[1] + box[3]) / 2).toFloat()
    fun f(c: Float, ratio: Float) = if (ratio == 1f) .5f else ((c * ratio - .5f) / (ratio - 1f)).coerceIn(0f, 1f)
    return if (ar >= 1f) BiasAlignment(2 * f(cx, ar) - 1f, 0f) else BiasAlignment(0f, 2 * f(cy, 1f / ar) - 1f)
}

/** A picture turned into two tones: its darks become [ink], its lights [paper]. */
private fun duotone(ink: androidx.compose.ui.graphics.Color, paper: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.ColorFilter {
    val lr = .2126f; val lg = .7152f; val lb = .0722f
    fun row(i: Float, p: Float) = floatArrayOf((p - i) * lr, (p - i) * lg, (p - i) * lb, 0f, i * 255f)
    val r = row(ink.red, paper.red); val g = row(ink.green, paper.green); val b = row(ink.blue, paper.blue)
    return androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(r + g + b + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
}

/** A record in the colours of its cover: a flat disc, the cover as a duotone label, a spindle hole. [bold] flips which tone is the disc. */
@Composable
private fun Vinyl(b: Block, bold: Boolean, modifier: Modifier) {
    val art = b.path
    val hue by androidx.compose.runtime.produceState(seedOf(b.id) % 360f, art) { art?.let { p -> hueOfPhoto(p)?.let { value = it } } }
    fun c(s: Float, l: Float) = androidx.compose.ui.graphics.Color.hsl(((hue % 360f) + 360f) % 360f, s, l)
    val disc = if (bold) c(.78f, .56f) else c(.3f, .15f)
    val paper = if (bold) c(.75f, .95f) else c(.8f, .62f)
    val deep = if (bold) c(.85f, .32f) else c(.5f, .1f)
    val line = if (bold) androidx.compose.ui.graphics.Color.Black.copy(alpha = .10f) else androidx.compose.ui.graphics.Color.White.copy(alpha = .10f)
    Box(modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val ct = center; val r = size.minDimension / 2
            val white = androidx.compose.ui.graphics.Color.White
            val hair = androidx.compose.ui.graphics.drawscope.Stroke(.8.dp.toPx())
            drawCircle(disc, r, ct)
            // the pressing: a smooth lead-in at the edge, then rings of fine grooves with a few wider gaps where the tracks end
            val inner = r * .42f * 1.1f; val outer = r * .955f
            for (k in 0..58) {
                val rr = inner + (outer - inner) * k / 58f
                val gap = k % 14 == 0
                drawCircle(if (gap) deep.copy(alpha = .55f) else line.copy(alpha = .35f + (k * 37 % 7) / 14f), rr, ct, style = if (gap) androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()) else hair)
            }
            // light catching the grooves: two opposite wedges, soft at both sides
            drawCircle(
                androidx.compose.ui.graphics.Brush.sweepGradient(
                    0f to androidx.compose.ui.graphics.Color.Transparent, .07f to white.copy(alpha = .2f), .14f to androidx.compose.ui.graphics.Color.Transparent,
                    .5f to androidx.compose.ui.graphics.Color.Transparent, .57f to white.copy(alpha = .2f), .64f to androidx.compose.ui.graphics.Color.Transparent,
                    1f to androidx.compose.ui.graphics.Color.Transparent, center = ct,
                ), r * .97f, ct,
            )
            // the bevelled edge
            drawCircle(white.copy(alpha = .16f), r - .7.dp.toPx(), ct, style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx()))
            drawCircle(androidx.compose.ui.graphics.Color.Black.copy(alpha = .28f), r * .965f, ct, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
        Box(Modifier.fillMaxSize(.42f).clip(CircleShape).background(paper), contentAlignment = Alignment.Center) {
            if (art != null) {
                val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, art) { value = com.b72.keep_canvas.data.Images.load(art, 400) }
                img?.let { androidx.compose.foundation.Image(it, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop, colorFilter = duotone(deep, paper)) }
            }
        }
        // the ring the label sits in, and the spindle hole
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize(.44f)) {
            drawCircle(androidx.compose.ui.graphics.Color.Black.copy(alpha = .3f), size.minDimension / 2, center, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
        Box(Modifier.size(11.dp).clip(CircleShape).background(disc).border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = .3f), CircleShape))
    }
}

/** A shape part-way between two polygons, fitted to whatever frame it is clipped to. */
private class MorphShape(val morph: androidx.graphics.shapes.Morph, val progress: Float) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val path = morph.toPath(progress, android.graphics.Path())
        val b = android.graphics.RectF()
        path.computeBounds(b, true)
        val m = android.graphics.Matrix()
        m.setRectToRect(b, android.graphics.RectF(0f, 0f, size.width, size.height), android.graphics.Matrix.ScaleToFit.FILL)
        path.transform(m)
        return androidx.compose.ui.graphics.Outline.Generic(path.asComposePath())
    }
}

private fun lerpDp(a: androidx.compose.ui.unit.Dp, b: androidx.compose.ui.unit.Dp, t: Float) = a + (b - a) * t

/**
 * A book stands on the shelf as its cover, the way a book faces out in a shop: a hinge shading down the left, the block of pages along the
 * right edge (thicker for a longer book), and a soft shadow on the ledge. The one in the middle comes forward and turns a little towards you;
 * the others sit a little back and dimmer. A book with no cover is set as a plain cloth one, in the colour of its hue, with its title.
 */
@Composable
private fun BookItem(b: Block, p: Float, h: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val hue by androidx.compose.runtime.produceState(seedOf(b.id) % 360f, b.path) { b.path?.let { pa -> hueOfPhoto(pa)?.let { value = it } } }
    val dark = isAppDark()
    val h360 = ((hue % 360f) + 360f) % 360f
    val cloth = androidx.compose.ui.graphics.Color.hsl(h360, .45f, if (dark) .26f else .34f)
    val clothInk = androidx.compose.ui.graphics.Color.hsl(h360, .6f, .93f)
    val pages = b.field("pages").toIntOrNull() ?: 0
    val block = (if (pages > 0) pages * .012f else 6f).coerceIn(4f, 12f).dp
    val coverH = h - 24.dp
    val coverW = coverH * .66f
    Box(Modifier.width(220.dp).height(h).clickable(onClickLabel = "Open", onClick = onClick), contentAlignment = Alignment.BottomCenter) {
        // the shadow it casts on the ledge
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(26.dp).align(Alignment.BottomCenter)) {
            val w = coverW.toPx() * (.86f + .1f * p)
            drawOval(androidx.compose.ui.graphics.Color.Black.copy(alpha = .16f + .12f * p), androidx.compose.ui.geometry.Offset((size.width - w) / 2f, size.height * .3f), androidx.compose.ui.geometry.Size(w, size.height * .5f))
        }
        Box(
            Modifier.padding(bottom = 13.dp).width(coverW).height(coverH)
                .graphicsLayer {
                    cameraDistance = 14f * density
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f)
                    val k = .86f + .14f * p; scaleX = k; scaleY = k
                    rotationY = -12f * p
                }
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp)).background(cloth),
        ) {
            if (b.path != null) PhotoImage(b.path, 700, false, cloth, Modifier.fillMaxSize())
            else Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(b.title.ifBlank { "Untitled" }, maxLines = 5, overflow = TextOverflow.Ellipsis, color = clothInk, style = TextStyle(fontFamily = Serif, fontSize = 26.sp, lineHeight = 29.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                Text(b.field("author").uppercase(), maxLines = 2, overflow = TextOverflow.Ellipsis, color = clothInk.copy(alpha = .8f), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .6.sp))
            }
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val black = androidx.compose.ui.graphics.Color.Black
                // the hinge: a dark groove with a pale line beside it
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(black.copy(alpha = .34f), androidx.compose.ui.graphics.Color.Transparent), 0f, 14.dp.toPx()), size = androidx.compose.ui.geometry.Size(14.dp.toPx(), size.height))
                drawRect(androidx.compose.ui.graphics.Color.White.copy(alpha = .22f), androidx.compose.ui.geometry.Offset(8.dp.toPx(), 0f), androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height))
                // the pages along the edge
                val e = block.toPx()
                drawRect(androidx.compose.ui.graphics.Color(0xFFEFE7D6), androidx.compose.ui.geometry.Offset(size.width - e, 0f), androidx.compose.ui.geometry.Size(e, size.height))
                var x = size.width - e + 1.5.dp.toPx()
                while (x < size.width) { drawLine(black.copy(alpha = .14f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), .6.dp.toPx()); x += 2.dp.toPx() }
                // further back, dimmer
                drawRect(black.copy(alpha = .24f * (1f - p)))
            }
        }
    }
}

/**
 * A film is its poster, with a ticket stub hanging from it. The poster in the middle comes forward, and the stub (the runtime and the
 * rating, torn along a dashed edge) drops into view beneath it; set aside, the poster is a little smaller and dimmer and the stub is tucked away.
 */
@Composable
private fun FilmItem(b: Block, p: Float, h: androidx.compose.ui.unit.Dp, no: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val posterH = h - 40.dp
    val posterW = posterH * .66f
    val minutes = b.field("runtime").takeIf { it.isNotEmpty() && it != "0" }?.let { "$it min" }
    val stars = b.dbl("rating")?.takeIf { it > 0 }?.let { "%.1f★".format(it) }
    Box(Modifier.width(220.dp).height(h).clickable(onClickLabel = "Open", onClick = onClick), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.graphicsLayer { val k = .86f + .14f * p; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 0f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.width(posterW).height(posterH).clip(RoundedCornerShape(22.dp)).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                if (b.path != null) PhotoImage(b.path, 700, false, cs.primary, Modifier.fillMaxSize()) else Icon(Icons.Rounded.Movie, null, Modifier.size(48.dp), tint = cs.onPrimaryContainer)
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = .26f * (1f - p) }.background(androidx.compose.ui.graphics.Color.Black))
            }
            Box(
                Modifier.width(posterW * .8f).height(34.dp).graphicsLayer { alpha = p; translationY = -(1f - p) * 30.dp.toPx() }
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 14.dp, bottomEnd = 14.dp)).background(cs.tertiaryContainer),
            ) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                    drawLine(cs.surface, androidx.compose.ui.geometry.Offset(0f, 1.dp.toPx()), androidx.compose.ui.geometry.Offset(size.width, 1.dp.toPx()), 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
                }
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp).padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("N° %02d".format(no), color = cs.onTertiaryContainer.copy(alpha = .7f), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp))
                    Spacer(Modifier.weight(1f))
                    Text(listOfNotNull(minutes, stars).joinToString(" · ").ifEmpty { "ADMIT ONE" }, maxLines = 1, color = cs.onTertiaryContainer, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp))
                }
            }
        }
    }
}

/** A record keeps spinning while it is the one in the middle, and settles to a stop when it is set aside. */
@Composable
private fun TrackItem(b: Block, look: Int, focused: Boolean, p: Float, h: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val angle = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(focused) {
        if (focused) {
            while (true) { angle.animateTo(angle.value + 360f, androidx.compose.animation.core.tween(7000, easing = androidx.compose.animation.core.LinearEasing)) }
        } else {
            val rest = kotlin.math.ceil(angle.value / 360f) * 360f + 360f
            angle.animateTo(rest, androidx.compose.animation.core.spring(1f, 40f))
            angle.snapTo(0f)
        }
    }
    val m = Modifier.width(220.dp).height(h).graphicsLayer { val k = .8f + .2f * p; scaleX = k; scaleY = k; rotationZ = angle.value }
    if (look == 0) Box(m.clip(CircleShape).background(cs.primaryContainer).clickable(onClickLabel = "Open", onClick = onClick), contentAlignment = Alignment.Center) {
        if (b.path != null) PhotoImage(b.path, 600, false, cs.primary, Modifier.fillMaxSize()) else Icon(Icons.Rounded.MusicNote, null, Modifier.size(56.dp), tint = cs.onPrimaryContainer)
        Box(Modifier.size(34.dp).clip(CircleShape).background(cs.surface))
    } else Vinyl(b, look == 1, m.clickable(onClickLabel = "Open", onClick = onClick))
}

/** A dish sits as a plain round plate and, in the middle, morphs into its own expressive shape. */
@Composable
private fun RecipeItem(b: Block, slot: Int, p: Float, h: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val morph = androidx.compose.runtime.remember(slot) { androidx.graphics.shapes.Morph(MaterialShapes.Circle, SQUARE_SHAPES[slot % SQUARE_SHAPES.size]) }
    Box(
        Modifier.width(220.dp).height(h).graphicsLayer { val k = .78f + .22f * p; scaleX = k; scaleY = k }
            .clip(MorphShape(morph, p.coerceIn(0f, 1f))).background(cs.primaryContainer).clickable(onClickLabel = "Open", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (b.path != null) PhotoImage(b.path, 600, false, cs.primary, Modifier.fillMaxSize(), subjectAlign(b)) else Icon(Icons.Rounded.Restaurant, null, Modifier.size(56.dp), tint = cs.onPrimaryContainer)
    }
}

/** Everything that holds structured data (songs, books, films, recipes, links) lives here, one shelf per kind. */
@Composable
fun LibraryScreen(loaded: Loaded?, onOpen: (String) -> Unit, onAdd: (Kind) -> Unit = {}) {
    val cs = MaterialTheme.colorScheme
    val notes = loaded?.library?.notes.orEmpty()
    var shelf by UiPrefs.shelf
    val counts = remember(notes) { SHELVES.map { s -> notes.count { n -> n.blocks.any { it.kind == s.kind } } } }
    var stage by LibraryPos.stage
    val ticks = rememberTicks()
    val all = remember(notes, shelf) {
        // a note can hold several links, and each is a bookmark of its own; every other shelf shows a note's first
        if (SHELVES[shelf].kind == Kind.Link) notes.asReversed().flatMap { n -> n.blocks.filter { it.kind == Kind.Link }.map { n to it } }
        else notes.asReversed().mapNotNull { n -> n.blocks.firstOrNull { it.kind == SHELVES[shelf].kind }?.let { n to it } }
    }
    val items = remember(all, stage) { if (stage < 0) all else all.filter { it.second.str("status") == STATUS_KEYS[stage] } }
    val stats = remember(all) {
        val done = all.count { it.second.str("status") == "done" }
        val rated = all.mapNotNull { it.second.dbl("rating") }.filter { it > 0 }
        listOfNotNull("${all.size} in all", if (done > 0) "$done ${statusLabels(SHELVES[shelf].kind).getOrNull(2)?.lowercase() ?: "done"}" else null, if (rated.isNotEmpty()) "avg %.1f★".format(rated.average()) else null).joinToString("  ·  ")
    }
    val ls = rememberLazyListState(initialFirstVisibleItemIndex = LibraryPos.row[shelf] ?: 0)
    val page = rememberScrollState()
    val focus by remember {
        derivedStateOf {
            val info = ls.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset - info.beforeContentPadding) }?.index ?: 0
        }
    }
    androidx.compose.runtime.LaunchedEffect(focus, shelf) { LibraryPos.row[shelf] = focus }
    // the page is washed with the colour of the poster, cover or sleeve in front, and moves to the next one's as you go through the shelf
    val inFront = items.getOrNull(focus.coerceIn(0, (items.size - 1).coerceAtLeast(0)))?.second
    val coverHue by androidx.compose.runtime.produceState<Float?>(null, inFront?.path) { value = inFront?.path?.let { hueOfPhoto(it) } }
    val darkPage = isAppDark()
    val washTo by animateColorAsState(coverHue?.let { hsl(it, .5f, if (darkPage) .2f else .87f) } ?: cs.surface, androidx.compose.animation.core.tween(600), label = "wash")
    Box(Modifier.fillMaxSize().drawBehind { drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to washTo, 1f to cs.surface, endY = size.height * .85f)) }) {
    val bar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var sharing by remember { mutableStateOf<Pair<Note, Block>?>(null) }
    sharing?.let { (n, b) -> ShareCardSheet(n, b) { sharing = null } }
    Column(Modifier.fillMaxSize().nestedScroll(bar.nestedScrollConnection)) {
    SubTopBar("Library", "${counts.sum()} saved, each with a shape of its own", bar)
    GroupTabs(SHELVES.map { it.name }, counts, shelf, { shelf = it; stage = -1 }, Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), icons = SHELVES.map { it.icon })
    Column(Modifier.weight(1f).fillMaxWidth().bottomBlur(4.dp, .8f).verticalScroll(page).padding(top = 8.dp)) {
        if (all.isNotEmpty()) {
            Text(stats.uppercase(), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .6.sp), color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
            val labels = statusLabels(SHELVES[shelf].kind)
            if (labels.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilterChip(stage < 0, { stage = -1 }, label = { Text("All") })
                labels.forEachIndexed { i, l -> androidx.compose.material3.FilterChip(stage == i, { stage = if (stage == i) -1 else i }, label = { Text(l) }) }
            }
        }
        if (items.isEmpty()) {
            Text(
                if (all.isNotEmpty()) "Nothing here yet. Mark things from their own page." else "Nothing on the ${SHELVES[shelf].name.lowercase()} shelf yet. Tap Add to put the first one here.",
                style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(24.dp),
            )
        } else {
            if (SHELVES[shelf].kind == Kind.Link) {
                LinkShelf(items, onOpen)
                Spacer(Modifier.height(150.dp))
                return@Column
            }
            val cur = items.getOrNull(focus.coerceIn(0, items.lastIndex))!!
            Text(
                cur.second.title.ifBlank { cur.first.title }.ifBlank { SHELVES[shelf].name },
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = flexStyle(40.sp, wght = 560, wdth = 96f, lh = 1f), color = cs.onSurface, modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(cur.second.recSub(), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                val side = (maxWidth - 220.dp) / 2
                LazyRow(
                    state = ls, flingBehavior = rememberSnapFlingBehavior(ls),
                    contentPadding = PaddingValues(horizontal = side), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(items, key = { _, p -> p.second.id }) { i, p ->
                        val b = p.second
                        val focused = i == focus
                        // 0 when it is set aside, 1 when it is the one in the middle; every shelf plays its own animation off this
                        val pr by animateFloatAsState(if (focused) 1f else 0f, androidx.compose.animation.core.spring(.7f, 200f), label = "shelf")
                        val h = when (b.kind) { Kind.Film, Kind.Book -> 320.dp; else -> 220.dp }
                        val slot = items.size - 1 - i // stable as newer items are added in front, and neighbours always differ
                        val go = { ticks.tick(); onOpen(p.first.id) }
                        when (b.kind) {
                            Kind.Book -> BookItem(b, pr, h, go)
                            Kind.Film -> FilmItem(b, pr, h, items.size - i, go)
                            Kind.Track -> TrackItem(b, slot % 3, focused, pr, h, go)
                            Kind.Recipe -> RecipeItem(b, slot, pr, h, go)
                            else -> Box(
                                Modifier.width(220.dp).height(h).graphicsLayer { val k = .84f + .16f * pr; scaleX = k; scaleY = k; rotationZ = (1f - pr) * (if (i % 2 == 0) -5f else 5f) }
                                    .clip(RoundedCornerShape(32.dp)).background(cs.primaryContainer).clickable(onClickLabel = "Open", onClick = go),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (b.path != null) PhotoImage(b.path, 600, false, cs.primary, Modifier.fillMaxSize())
                                else Icon(SHELVES[shelf].icon, null, Modifier.size(56.dp), tint = cs.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
            // the featured panel: what you wrote about it
            val note: Note = cur.first
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth().keyContainer("card-" + rememberCarrierId(note.id), 32.dp).clip(RoundedCornerShape(32.dp)).background(cs.surfaceContainerHigh)
                    .clickable(onClickLabel = "Open the note") { ticks.tick(); onOpen(note.id) }.padding(20.dp),
            ) {
                // what it is, then what it is about (and, under that, what you made of it), as the concept's panel has it
                val blk = cur.second
                val about = blk.field("overview").ifBlank { blk.field("desc") }
                val label = when (blk.kind) {
                    Kind.Film -> listOf(blk.field("genre"), blk.field("runtime").takeIf { it.isNotEmpty() }?.let { "$it min" } ?: "").filter { it.isNotEmpty() }.joinToString(" · ")
                    Kind.Book -> listOf(blk.field("publisher"), blk.field("pages").takeIf { it.isNotEmpty() && it != "0" }?.let { "$it pages" } ?: "").filter { it.isNotEmpty() }.joinToString(" · ")
                    else -> blk.field("genre")
                }.ifBlank { (note.tags.firstOrNull() ?: "saved") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label.uppercase(), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .6.sp), color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ArrowOutward, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                }
                if (about.isNotBlank()) Text(
                    about, maxLines = 5, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 23.sp), color = cs.onSurface,
                    modifier = Modifier.padding(top = 10.dp),
                )
                val said = blk.body.ifBlank { note.snippet(140) }
                if (said.isNotBlank()) Text(
                    said, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 23.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), color = if (about.isBlank()) cs.onSurface else cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (about.isBlank()) 10.dp else 12.dp),
                ) else if (about.isBlank()) Text("Open it to add your thoughts.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                androidx.compose.material3.FilledTonalButton({ sharing = note to blk }, Modifier.padding(top = 14.dp)) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Text("Share as image", Modifier.padding(start = 8.dp))
                }
            }
        }
        // room below the last thing, so it can be scrolled clear of the floating bar
        Spacer(Modifier.height(150.dp))
    }
    }
    // at rest the button is a compact icon at the corner, clear of the words on the featured panel; it opens into its label once the page has been scrolled to the end, where there is room
    val atEnd by remember { androidx.compose.runtime.derivedStateOf { page.maxValue > 0 && page.value >= page.maxValue - 24 } }
    androidx.compose.material3.ExtendedFloatingActionButton(
        expanded = atEnd,
        text = { Text("Add " + listOf("song", "book", "film or show", "recipe", "link")[shelf]) },
        icon = { Icon(Icons.Rounded.Add, "Add " + listOf("song", "book", "film or show", "recipe", "link")[shelf]) },
        onClick = { onAdd(SHELVES[shelf].kind) },
        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 104.dp).floating(),
    )
    }
}


/**
 * The Links shelf, as a visual board in the manner of MyMind: two columns of cards led by their pictures, no folders. Find things by
 * typing anything about them (a word from the title or summary, the site, the kind of thing, a tag), or narrow by kind.
 */
@Composable
private fun LinkShelf(items: List<Pair<Note, Block>>, onOpen: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    var q by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("") }
    var limit by rememberSaveable { mutableIntStateOf(20) }
    val kinds = remember(items) { items.groupingBy { linkType(it.second) }.eachCount().entries.sortedByDescending { it.value } }
    val words = q.trim().lowercase().split(' ').filter { it.isNotBlank() }
    val shown = remember(items, q, kind) {
        items.filter { (n, b) ->
            (kind.isEmpty() || linkType(b) == kind) && (words.isEmpty() || run {
                val hay = (b.title + " " + b.field("desc") + " " + b.field("site") + " " + linkHost(b) + " " + linkType(b) + " " + b.field("author") + " " + b.field("note") + " " + n.title + " " + n.tags.joinToString(" ")).lowercase()
                words.all { it in hay }
            })
        }
    }
    androidx.compose.material3.OutlinedTextField(
        q, { q = it }, singleLine = true, placeholder = { Text("Search your links") },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = { if (q.isNotEmpty()) androidx.compose.material3.IconButton({ q = "" }) { Icon(Icons.Rounded.Close, "Clear") } },
        shape = CircleShape, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
    )
    if (kinds.size > 1) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        androidx.compose.material3.FilterChip(kind.isEmpty(), { kind = "" }, label = { Text("Everything") })
        for ((k, n) in kinds) androidx.compose.material3.FilterChip(kind == k, { kind = if (kind == k) "" else k }, label = { Text("$k  $n") })
    }
    if (shown.isEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(24.dp))
    val part = shown.take(limit)
    // a note's links share one container key, so only one tile may carry it: the one last tapped, else its first
    val lead = part.groupBy { it.first.id }.mapValues { (id, own) -> (own.firstOrNull { it.second.id == Opening.from[id] } ?: own.first()).second.id }
    val handOff = rememberHandOff()
    val ticks = rememberTicks()
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (col in 0..1) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            part.forEachIndexed { i, (n, b) -> if (i % 2 == col) LinkTile(n, b, { ticks.tick(); handOff({ Opening.from[n.id] = b.id }, { onOpen(n.id) }) }, hero = lead[n.id] == b.id) }
        }
    }
    if (shown.size > limit) Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        androidx.compose.material3.TextButton({ limit += 20 }) { Text("Show more (${shown.size - limit})") }
    }
}
