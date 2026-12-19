@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.Loaded
import com.b72.keep_canvas.data.Repo
import com.b72.keep_canvas.data.imageDir
import com.b72.keep_canvas.data.StampCrop
import com.b72.keep_canvas.data.makeStickers
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import com.b72.keep_canvas.data.Vision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File


private val names = HashMap<String, String>()

/** Bumped each time the assistant finishes naming an artifact, so names on screen are read again. */
private val aiTick = androidx.compose.runtime.mutableIntStateOf(0)

/** Bumped when a stamp's file is written over (cut again), so the picture on screen is read again. */
private val stampTick = androidx.compose.runtime.mutableIntStateOf(0)

/** Stamps are the artifacts a photo with no single subject becomes; everything else is a cut-out sticker. */
private fun isStamp(path: String) = com.b72.keep_canvas.data.isStampFile(path.substringAfterLast('/'))

/** What the thing is, from the on-device labeller (nothing leaves the phone): its best label, or a plain word for what it is. */
private suspend fun nameOf(ctx: android.content.Context, path: String): String {
    com.b72.keep_canvas.data.ArtifactAi.get(ctx, path)?.let { return it.name }
    names[path]?.let { return it }
    val fallback = if (isStamp(path)) "Stamp" else "Sticker"
    val label = if (isStamp(path)) null else Vision.labels(ctx, path)?.split(',')?.firstOrNull()?.substringBeforeLast(':')?.trim()?.takeIf { it.isNotEmpty() }
    return (label?.replaceFirstChar { it.uppercase() } ?: fallback).also { names[path] = it }
}

private fun ago(ms: Long): String {
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "just now"; m < 60 -> "$m min ago"; m < 60 * 24 -> "${m / 60} h ago"; m < 60 * 24 * 14 -> "${m / (60 * 24)} d ago"
        else -> java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH))
    }
}

/** The main colours of an artifact: its outline and the empty background are left out, so what is left is the thing itself. */
private suspend fun swatches(path: String): List<Int> {
    val bmp = Images.load(path, 200) ?: return emptyList()
    return withContext(Dispatchers.Default) {
        val src = bmp.asAndroidBitmap()
        val flat = android.graphics.Bitmap.createBitmap(src.width, src.height, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(flat); c.drawColor(android.graphics.Color.WHITE); c.drawBitmap(src, 0f, 0f, null)
        androidx.palette.graphics.Palette.from(flat).maximumColorCount(10).addFilter { _, hsl -> hsl[2] < .93f && hsl[2] > .05f }.generate()
            .swatches.sortedByDescending { it.population }.take(5).map { it.rgb }
    }
}

private class Facts(val w: Int, val h: Int, val bytes: Long, val made: Long)

/** The artifacts: a list in the manner of a scan history (the cut-out, its name, a few facts, an arrow), and a page for each one. */
@Composable
fun StickersScreen(repo: Repo, loaded: Loaded?, onBack: () -> Unit, onCanvas: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<String?>(null) }
    var tab by UiPrefs.artifactTab
    val paths = remember(loaded?.library?.stickers) {
        loaded?.library?.stickers.orEmpty().mapNotNull { ((it as? JsonObject)?.get("p") as? JsonPrimitive)?.content }
    }
    // which canvases each artifact has been put on
    val onCanvases = remember(loaded?.library?.placed) {
        val m = HashMap<String, MutableList<String>>()
        for ((tag, list) in loaded?.library?.placed.orEmpty()) for (st in list) if (st.k.startsWith("s:")) m.getOrPut(st.k.removePrefix("s:")) { ArrayList() }.let { if (tag !in it) it.add(tag) }
        m
    }
    val stickers = remember(paths) { paths.filter { !isStamp(it) } }
    val stamps = remember(paths) { paths.filter { isStamp(it) } }
    // a stamp made from a photo remembers the kept photo and where it was cut; one made before that has neither and is cut again, once
    val stampSrc = remember(loaded?.library?.stickers) {
        val m = HashMap<String, Pair<String, StampCrop>>()
        for (e in loaded?.library?.stickers.orEmpty()) {
            val o = e as? JsonObject ?: continue
            val p = (o["p"] as? JsonPrimitive)?.content ?: continue
            val s = (o["src"] as? JsonPrimitive)?.content?.takeIf { File(it).exists() } ?: continue
            val c = StampCrop.parse((o["crop"] as? JsonPrimitive)?.content) ?: continue
            m[p] = s to c
        }
        m
    }
    val oldStamps = remember(loaded?.library?.stickers) {
        loaded?.library?.stickers.orEmpty().mapNotNull { e ->
            val o = e as? JsonObject
            val p = (o?.get("p") as? JsonPrimitive)?.content
            if (o != null && p != null && isStamp(p) && o["v"] == null) p else null
        }
    }
    LaunchedEffect(oldStamps) {
        var any = false
        for (p in oldStamps) if (com.b72.keep_canvas.data.recutOldStamp(p)) { Images.evict(p); repo.markStamp(p); any = true }
        if (any) stampTick.intValue++
    }
    fun recut(p: String, c: StampCrop) {
        val name = stampSrc[p]?.first ?: return
        scope.launch {
            if (com.b72.keep_canvas.data.recutStamp(p, File(name), c)) { Images.evict(p); repo.setStampCrop(p, c); stampTick.intValue++ }
        }
    }
    val placed = remember(paths, onCanvases) { paths.filter { onCanvases[it].orEmpty().isNotEmpty() } }
    val shown = when (tab) { 1 -> stamps; 2 -> placed; else -> stickers }
    fun make(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            busy = true
            var made = 0
            var unavailable = false
            var stampsMade = 0
            for (u in uris) {
                val tmp = repo.importPhoto(u, "stk${System.nanoTime()}") ?: continue
                val r = makeStickers(tmp.path!!, imageDir(ctx))
                if (r == null) unavailable = true
                else if (r.isEmpty()) com.b72.keep_canvas.data.makeStamp(tmp.path!!, imageDir(ctx))?.let { repo.addStamp(it); stampsMade++ }
                else { repo.addStickers(r); made += r.size }
                runCatching { File(tmp.path).delete() }
            }
            busy = false
            snack.showSnackbar(
                when {
                    made > 0 || stampsMade > 0 -> listOfNotNull(if (made > 0) "$made sticker${if (made == 1) "" else "s"}" else null, if (stampsMade > 0) "$stampsMade stamp${if (stampsMade == 1) "" else "s"}" else null).joinToString(" and ").let { "Made $it" }
                    unavailable -> "The cut-out model is not ready yet. If this is the first run it may still be downloading: try again in a minute."
                    else -> "No clear subject found."
                },
            )
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris -> make(uris) }
    var shot by remember { mutableStateOf<File?>(null) }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = shot
        if (ok && f != null && f.length() > 0) {
            if (UiPrefs.saveShots.value == 1) scope.launch { keepInGallery(ctx, f) }
            make(listOf(androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)))
        }
    }
    fun takePhoto() {
        val f = File(File(ctx.cacheDir, "scans").apply { mkdirs() }, "a${System.nanoTime()}.jpg")
        shot = f
        cam.launch(androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f))
    }
    // the page follows the back gesture exactly as the note pages do: it shrinks to 90% and fades as the finger moves, and closes on release
    var backP by remember { mutableFloatStateOf(0f) }
    androidx.activity.compose.PredictiveBackHandler(view != null) { events ->
        try {
            events.collect { backP = it.progress }
            view = null
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            backP = 0f
            throw e
        }
    }
    LaunchedEffect(view) { if (view == null) backP = 0f }
    // the assistant, when it is installed, names the artifacts the labeller only has a coarse word for; each name is kept once made
    LaunchedEffect(stickers.size, com.b72.keep_canvas.data.Assistant.installed) {
        if (com.b72.keep_canvas.data.Assistant.installed) com.b72.keep_canvas.data.ArtifactAi.run(ctx.applicationContext, stickers) { aiTick.intValue++ }
    }

    androidx.compose.runtime.DisposableEffect(view != null) { Opening.sub = view != null; onDispose { Opening.sub = false } }
    Box(Modifier.fillMaxSize()) {
        // the grid is the container an artifact's page grows out of; it steps aside while a page is open
        androidx.compose.animation.AnimatedVisibility(visible = view == null, enter = androidx.compose.animation.EnterTransition.None, exit = androidx.compose.animation.ExitTransition.None) {
        val av = this
        val grow = LocalShared.current?.let { SharedCtx(it.st, av) }
        val bar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Column(Modifier.fillMaxSize().nestedScroll(bar.nestedScrollConnection)) {
            SubTopBar(
                "Artifacts",
                if (paths.isEmpty()) "The collection is empty" else "${paths.size} object${if (paths.size == 1) "" else "s"} \u00b7 ${placed.size} on display",
                bar, Modifier.floating(view == null),
            )
            GroupTabs(listOf("Stickers", "Stamps", "On display"), listOf(stickers.size, stamps.size, placed.size), tab, { tab = it }, Modifier.floating(view == null).padding(horizontal = 16.dp).padding(bottom = 12.dp))
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            if (paths.isEmpty() && !busy) Box(Modifier.padding(top = 20.dp).size(132.dp).clip(RoundedCornerShape(28.dp)).background(cs.surfaceContainerHigh).dotGrid(cs.onSurface.copy(alpha = .10f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PhotoCamera, null, Modifier.size(44.dp), tint = cs.onSurfaceVariant)
            }
            if (shown.isEmpty() && !busy) {
                Text(
                    if (paths.isEmpty()) "Photograph something small: a cup, a ticket, a plant, a thing from your desk. It is cut out, named, catalogued and kept here, in a case of its own."
                    else if (tab == 2) "Nothing is on display. Put an artifact on a canvas and it is shown here." else "Nothing here yet.",
                    style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Opening.clipTop = 0f } }   // the list is gone: nothing to tuck under
            LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.fillMaxHeight().onGloballyPositioned { Opening.clipTop = it.positionInRoot().y }, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(bottom = 200.dp + androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            ) {
                items(shown.size, key = { shown[it] }) { i -> Vitrine(shown[i], onCanvases[shown[i]].orEmpty(), grow) { view = shown[i] } }
            }
        }
        }
        }
        // the camera and the maker side by side, one height and one shape, so they read as a pair
        Row(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = 104.dp).floating(view == null), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FloatingActionButton(onClick = { if (!busy) takePhoto() }, containerColor = cs.secondaryContainer, contentColor = cs.onSecondaryContainer) { Icon(Icons.Rounded.PhotoCamera, "Take a photo") }
            ExtendedFloatingActionButton(
                onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                icon = { if (busy) LoadingIndicator(Modifier.size(24.dp)) else Icon(Icons.Rounded.AutoAwesome, null) },
                text = { Text(if (busy) "Making artifacts…" else "Make artifacts") },
            )
        }
        val shownPage = view
        androidx.compose.animation.AnimatedVisibility(visible = shownPage != null, enter = androidx.compose.animation.EnterTransition.None, exit = androidx.compose.animation.ExitTransition.None) {
          val p = shownPage ?: return@AnimatedVisibility
          val pageCtx = LocalShared.current?.let { SharedCtx(it.st, this) }
          Box(Modifier.graphicsLayer { val k = 1f - .1f * backP; scaleX = k; scaleY = k; alpha = 1f - backP }.let { if (pageCtx != null) it.container(pageCtx, "art-$p", 28.dp) else it }.background(cs.surfaceContainerLow)) {
            ArtifactPage(p, onCanvases[p].orEmpty(), stamp = stampSrc[p], onRecut = { c -> recut(p, c) }, onBack = { view = null }, onCanvas = { view = null; onCanvas(it) }, onDelete = {
                val undo = repo.removeStickerUndo(p); view = null
                scope.launch { if (snack.showSnackbar("Artifact deleted", actionLabel = "Undo", withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Long) == androidx.compose.material3.SnackbarResult.ActionPerformed) undo() }
            }, onSaveCopy = { scope.launch { keepInGallery(ctx, File(p)); snack.showSnackbar(if (android.os.Build.VERSION.SDK_INT >= 29) "Saved to Pictures/B-72" else "Saving to the gallery needs Android 10 or newer") } })
          }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 170.dp, start = 16.dp, end = 16.dp))
    }
}

/** "Flower Sticker" and "Flower sticker" read as one style: the first word keeps its capital, the others are lower case unless they are acronyms or already in capitals. */
internal fun sentenceCase(t: String): String =
    t.trim().split(" ").mapIndexed { i, w ->
        if (i == 0 || w.length < 2 || w.all { !it.isLowerCase() } || w.drop(1).any { it.isUpperCase() }) w else w.replaceFirstChar { it.lowercase() }
    }.joinToString(" ")

/** The accession number: the year it entered the collection, then four digits that belong to it alone. */
private fun accession(path: String, made: Long?): String {
    val y = made?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).year } ?: java.time.Year.now().value
    return "$y.%04d".format((path.hashCode().toLong() and 0x7fffffff) % 10000)
}

private val Mono10 = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .7.sp)

/** The tile an object sits on: a flat tonal container in the app's own colours, like every other card. */
@Composable
private fun Case(modifier: Modifier, @Suppress("UNUSED_PARAMETER") accent: Color, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh), content = content)
}

/** One object in its case, with its label underneath, as on a museum wall. */
@Composable
private fun Vitrine(path: String, tags: List<String>, grow: SharedCtx?, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val img by produceState<ImageBitmap?>(Images.peek(path, 500), path, stampTick.intValue) { value = Images.load(path, 500) }
    val name by produceState<String?>(names[path], path, aiTick.intValue) { value = nameOf(ctx, path) }
    val facts by produceState<Facts?>(null, path) { value = factsOf(path) }
    val kind = remember(path, aiTick.intValue) { com.b72.keep_canvas.data.ArtifactAi.get(ctx, path)?.kind?.takeIf { it.isNotBlank() } ?: if (isStamp(path)) "Stamp" else "Sticker" }
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open", indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onClick)) {
        Case(Modifier.fillMaxWidth().aspectRatio(1f).let { if (grow != null) it.container(grow, "art-$path", 28.dp) else it }, cs.primary) {
            // cut paper on dotted paper: the object with a hard shadow under it
            Box(Modifier.fillMaxSize().dotGrid(cs.onSurface.copy(alpha = .10f)))
            img?.let { b ->
                val r = ((path.hashCode() % 7) - 3) * 1.4f
                Image(b, null, Modifier.fillMaxSize().padding(16.dp).offset(3.dp, 4.dp).rotate(r), contentScale = ContentScale.Fit, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = .22f)))
                Image(b, null, Modifier.fillMaxSize().padding(16.dp).rotate(r), contentScale = ContentScale.Fit)
            }
            if (tags.isNotEmpty()) Row(
                Modifier.align(Alignment.TopStart).padding(10.dp).clip(CircleShape).background(cs.surface.copy(alpha = .9f)).padding(start = 7.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Dashboard, null, Modifier.size(13.dp), tint = cs.primary)
                Text(if (tags.size > 1) "ON ${tags.size} CANVASES" else "ON DISPLAY", style = Mono10, color = cs.onSurface, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 5.dp))
            }
        }
        Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp)) {
            Text(name?.let { sentenceCase(it) } ?: " ", style = flexStyle(18.sp, wght = 520, lh = 1.08f), color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${kind.uppercase()}  \u00b7  ${accession(path, facts?.made)}", style = Mono10, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private suspend fun factsOf(path: String): Facts? = withContext(Dispatchers.IO) {
    val f = File(path)
    if (!f.exists()) return@withContext null
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, o)
    Facts(o.outWidth, o.outHeight, f.length(), f.lastModified())
}

/**
 * The head of a stamp's page: its photo with the hole it left, and the stamp itself on the paper below, straight under the hole. The stamp drops from
 * the hole when the page opens. Dragging on the photo moves the hole and cuts the stamp again from there.
 */
@Composable
private fun StampSpecimen(path: String, src: File, crop0: StampCrop, tick: Int, onRecut: (StampCrop) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val photo by produceState<ImageBitmap?>(null, src.path) { value = Images.load(src.path, 1200) }
    val stamp by produceState<ImageBitmap?>(Images.peek(path, 900), path, tick) { value = Images.load(path, 900) }
    var crop by remember(crop0) { mutableStateOf(crop0) }
    val fall = remember(path) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(path) { fall.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 90f)) }
    val pb = photo
    // two containers joined like the halves of a split button: tight corners where they meet, round ones outside
    val joint = 4.dp
    val upper = RoundedCornerShape(28.dp, 28.dp, 6.dp, 6.dp)
    val lower = RoundedCornerShape(6.dp, 6.dp, 28.dp, 28.dp)
    Box(Modifier.fillMaxWidth()) {
        if (pb == null) Box(Modifier.fillMaxWidth().height(320.dp).clip(upper).background(cs.surfaceContainerHigh)) else BoxWithConstraints(Modifier.fillMaxWidth()) {
            val dens = LocalDensity.current
            val pw = pb.width.toFloat()
            val ph = pb.height.toFloat()
            val wPx = with(dens) { maxWidth.toPx() }
            // never taller than it is wide, so a portrait photo does not turn the page into one long picture to scroll past (it is cut to fit around the hole)
            val hPx = wPx / (pw / ph).coerceIn(1f, 3f)
            val s = maxOf(wPx / pw, hPx / ph)
            val sNow by rememberUpdatedState(s)
            // the photo fills its frame; when it is cropped to fit, the frame is centred on the hole so the hole is always in view
            val dx = (wPx / 2f - (crop.l + crop.r) / 2f * pw * s).coerceIn(minOf(wPx - pw * s, 0f), 0f)
            val dy = (hPx / 2f - (crop.t + crop.b) / 2f * ph * s).coerceIn(minOf(hPx - ph * s, 0f), 0f)
            val hl = dx + crop.l * pw * s
            val ht = dy + crop.t * ph * s
            val hw = (crop.r - crop.l) * pw * s
            val hh = (crop.b - crop.t) * ph * s
            val outline = remember(hw.roundToInt(), hh.roundToInt()) { com.b72.keep_canvas.data.stampOutline(hw, hh).asComposePath() }
            val restTop = hPx + with(dens) { (joint + 28.dp).toPx() }
            // only the hole can be dragged (a little around it too): a finger anywhere else on the photo scrolls the page
            val hole by rememberUpdatedState(androidx.compose.ui.geometry.Rect(hl, ht, hl + hw, ht + hh))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(joint)) {
                Canvas(
                    Modifier.fillMaxWidth().height(with(dens) { hPx.toDp() }).clip(upper).pointerInput(pw, ph, wPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val slop = 24.dp.toPx()
                            if (!hole.inflate(slop).contains(down.position)) return@awaitEachGesture
                            drag(down.id) { change ->
                                change.consume()
                                val d = change.positionChange()
                                val w = crop.r - crop.l
                                val h = crop.b - crop.t
                                val nl = (crop.l + d.x / (pw * sNow)).coerceIn(0f, 1f - w)
                                val nt = (crop.t + d.y / (ph * sNow)).coerceIn(0f, 1f - h)
                                crop = StampCrop(nl, nt, nl + w, nt + h)
                            }
                            onRecut(crop)
                        }
                    },
                ) {
                    drawImage(pb, dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()), dstSize = IntSize((pw * s).roundToInt(), (ph * s).roundToInt()))
                    translate(hl, ht) { drawPath(outline, cs.surfaceContainerHigh) }
                }
                Box(Modifier.fillMaxWidth().height(with(dens) { (hh + 72.dp.toPx()).toDp() }).clip(lower).background(cs.surfaceContainerHigh).dotGrid(cs.onSurface.copy(alpha = .10f)), contentAlignment = Alignment.BottomCenter) {
                    Text("DRAG THE HOLE TO CUT IT AGAIN", style = Mono10, color = cs.onSurfaceVariant.copy(alpha = .6f), modifier = Modifier.padding(bottom = 12.dp))
                }
            }
            stamp?.let { b ->
                val t = fall.value
                val top = restTop + (ht - restTop) * t
                val settled = (1f - t.coerceIn(0f, 1f))
                val tilt = ((path.hashCode() % 7) - 3) * 1.1f * settled
                Box(Modifier.offset { IntOffset(hl.roundToInt(), top.roundToInt()) }.size(with(dens) { hw.toDp() }, with(dens) { hh.toDp() }).graphicsLayer { rotationZ = tilt }) {
                    Image(b, null, Modifier.fillMaxSize().offset(4.dp, 6.dp), contentScale = ContentScale.FillBounds, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = .22f * settled)))
                    Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                }
            }
        }
    }
}

/** One artifact on a page of its own: on a flat tile you can drag to tilt, with its details card and the catalogue notes under it. */
@Composable
private fun ArtifactPage(path: String, tags: List<String>, stamp: Pair<String, StampCrop>?, onRecut: (StampCrop) -> Unit, onBack: () -> Unit, onCanvas: (String) -> Unit, onDelete: () -> Unit, onSaveCopy: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val img by produceState<ImageBitmap?>(Images.peek(path, 900), path, stampTick.intValue) { value = Images.load(path, 900) }
    val name by produceState<String?>(names[path], path, aiTick.intValue) { value = nameOf(ctx, path) }
    val facts by produceState<Facts?>(null, path, stampTick.intValue) { value = factsOf(path) }
    val colours by produceState<List<Int>>(emptyList(), path) { value = swatches(path) }
    val info = aiTick.intValue.let { com.b72.keep_canvas.data.ArtifactAi.get(ctx, path) }
    var confirm by remember { mutableStateOf(false) }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, title = { Text("Remove this object from the collection?") },
        text = { Text("It is also taken off every canvas it is on.") },
        confirmButton = { TextButton(onClick = onDelete) { Text("Remove", color = cs.error) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep") } },
    )
    val tiltX = remember { androidx.compose.animation.core.Animatable(0f) }
    val tiltY = remember { androidx.compose.animation.core.Animatable(0f) }
    val kind = info?.kind?.takeIf { it.isNotBlank() } ?: if (isStamp(path)) "Stamp" else "Sticker"
    Column(Modifier.fillMaxSize().background(cs.surfaceContainerLow).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 120.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(onClick = onSaveCopy) { Icon(Icons.Rounded.SaveAlt, "Save a copy to the gallery") }
                FilledTonalIconButton(onClick = { confirm = true }) { Icon(Icons.Rounded.Delete, "Remove") }
            }
        }
        // drag to turn the object and look at it from the side
        if (stamp != null) StampSpecimen(path, File(stamp.first), stamp.second, stampTick.intValue, onRecut) else Case(Modifier.fillMaxWidth().height(400.dp), cs.primary) {
            // dotted paper and the object above it with a hard shadow, tilting as you drag
            Box(Modifier.fillMaxSize().dotGrid(cs.onSurface.copy(alpha = .10f)))
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(vertical = 28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { scope.launch { tiltX.animateTo(0f, androidx.compose.animation.core.spring(.5f, 120f)) }; scope.launch { tiltY.animateTo(0f, androidx.compose.animation.core.spring(.5f, 120f)) } },
                            onDragCancel = { scope.launch { tiltX.animateTo(0f) }; scope.launch { tiltY.animateTo(0f) } },
                        ) { change, drag ->
                            change.consume()
                            scope.launch { tiltY.snapTo((tiltY.value + drag.x * .22f).coerceIn(-32f, 32f)) }
                            scope.launch { tiltX.snapTo((tiltX.value - drag.y * .16f).coerceIn(-18f, 18f)) }
                        }
                    }
                    .graphicsLayer { rotationX = tiltX.value; rotationY = tiltY.value; cameraDistance = 16f * density },
            ) {
                img?.let { b ->
                    val r = ((path.hashCode() % 7) - 3) * 1.2f
                    Image(b, null, Modifier.fillMaxSize().offset(5.dp, 7.dp).rotate(r), contentScale = ContentScale.Fit, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.Black.copy(alpha = .22f)))
                    Image(b, null, Modifier.fillMaxSize().rotate(r), contentScale = ContentScale.Fit)
                }
            }
            Text("DRAG TO TURN", style = Mono10, color = cs.onSurfaceVariant.copy(alpha = .6f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
        }
        // the wall label
        Column(Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(28.dp)).background(cs.surface).padding(22.dp)) {
            Text(kind.uppercase(), style = Mono10, color = cs.primary)
            Text(name ?: " ", style = TextStyle(fontFamily = Serif, fontSize = 44.sp, lineHeight = 44.sp), color = cs.onSurface, modifier = Modifier.padding(top = 6.dp))
            val f = facts
            val shown = listOfNotNull(
                "ACCESSION" to accession(path, f?.made),
                "MEDIUM" to (if (isStamp(path)) (if (stamp != null) "Detail of a photograph, perforated" else "Photograph, perforated") else "Photograph, die-cut with a white border"),
                f?.let { "DIMENSIONS" to "${it.w} \u00d7 ${it.h} px" },
                f?.let { "ACQUIRED" to java.time.Instant.ofEpochMilli(it.made).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH)) },
                "CONDITION" to "Preserved as made",
                "LOCATION" to (if (tags.isEmpty()) "In storage" else "On display: " + tags.joinToString(", ") { it.replaceFirstChar { c -> c.uppercase() } }),
            )
            Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(1.dp).background(cs.outlineVariant))
            for ((k, v) in shown) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text(k, style = Mono10, color = cs.onSurfaceVariant, modifier = Modifier.width(104.dp).padding(top = 3.dp))
                    Text(v, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
                }
            }
            f?.let { Text("${if (it.bytes >= 1_048_576) "%.1f MB".format(it.bytes / 1_048_576.0) else "${it.bytes / 1024} KB"}. Kept in this app's own storage; it leaves the phone only if you back it up.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant.copy(alpha = .75f), modifier = Modifier.padding(top = 16.dp)) }
        }

        val factsShown = info?.facts?.filter { it.first.lowercase() !in com.b72.keep_canvas.data.ArtifactAi.JUNK_LABELS }.orEmpty()
        if (info != null && (factsShown.isNotEmpty() || info.kind.isNotEmpty())) InfoCard("Catalogue notes", info.kind.ifEmpty { "read by the assistant" }, Modifier.padding(top = 12.dp)) {
            if (factsShown.isEmpty()) Text("Not enough to say more than that.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            factsShown.chunked(2).forEachIndexed { r, pair ->
                Row(Modifier.fillMaxWidth().padding(top = if (r > 0) 14.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { (k, v) ->
                        Column(Modifier.weight(1f)) {
                            Text(k.uppercase(), style = Mono10, color = cs.onSurfaceVariant)
                            Text(v, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        info?.nut?.let { NutritionCard(it, Modifier.padding(top = 12.dp)) }
        if (info != null && info.text.isNotEmpty()) InfoCard("Inscriptions", "${info.text.size}", Modifier.padding(top = 12.dp)) {
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (t in info.text) Text(t, style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer, modifier = Modifier.clip(CircleShape).background(cs.secondaryContainer).padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
        InfoCard("Palette", "from the object", Modifier.padding(top = 12.dp)) {
            if (colours.isEmpty()) Text("Reading its colours\u2026", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in colours) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Color(c)).border(1.dp, cs.outlineVariant, CircleShape))
                    Text("#%06X".format(c and 0xFFFFFF), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 9.sp), color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (tags.isNotEmpty()) InfoCard("On display", "${tags.size}", Modifier.padding(top = 12.dp)) {
            tags.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant.copy(alpha = .5f)))
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Open the $t canvas") { onCanvas(t) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dashboard, null, Modifier.size(20.dp), tint = cs.onSurfaceVariant)
                    Text(t.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(start = 12.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

/** Per-100 g figures for a packaged food or drink, laid out as negatives (with a traffic light) and positives. */
@Composable
private fun NutritionCard(n: com.b72.keep_canvas.data.Nutrition, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    var more by remember { mutableStateOf(false) }
    fun level(v: Double?, low: Double, high: Double): Color? = v?.let { if (it <= low) Color(0xFF2E9E5B) else if (it <= high) Color(0xFFE0A100) else Color(0xFFD64545) }
    fun g(v: Double?, unit: String = "g") = v?.let { (if (it >= 10) "%.0f".format(it) else "%.1f".format(it)) + " $unit" }
    @Composable fun row(label: String, value: String?, dot: Color?, first: Boolean) {
        if (value == null) return
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outlineVariant.copy(alpha = .5f)))
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
            Box(Modifier.padding(start = 10.dp).size(10.dp).clip(CircleShape).background(dot ?: Color.Transparent))
        }
    }
    InfoCard("Nutrition", "per 100 g", modifier) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(listOf(n.match, n.qty).filter { it.isNotBlank() }.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
            if (n.grade.isNotEmpty()) Text("Nutri-Score ${n.grade}", style = MaterialTheme.typography.labelLarge, color = cs.onTertiaryContainer, modifier = Modifier.padding(start = 8.dp).clip(CircleShape).background(cs.tertiaryContainer).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Text("NEGATIVES", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .6.sp), color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        row("Energy", n.kcal?.let { "%.0f kcal".format(it) }, null, true)
        row("Fat", g(n.fat), level(n.fat, 3.0, 17.5), false)
        row("Saturates", g(n.sat), level(n.sat, 1.5, 5.0), false)
        row("Sugars", g(n.sugar), level(n.sugar, 5.0, 22.5), false)
        row("Salt", g(n.salt), level(n.salt, .3, 1.5), false)
        if (n.protein != null || n.fibre != null) {
            Text("POSITIVES", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .6.sp), color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
            row("Protein", g(n.protein), null, true)
            row("Fibre", g(n.fibre), null, n.protein == null)
        }
        if (n.ingredients.isNotBlank()) Text(
            "Ingredients: ${n.ingredients}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = if (more) 20 else 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp).clickable(onClickLabel = "Show more or less") { more = !more },
        )
        Text("From Open Food Facts, matched by name. Check the pack.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant.copy(alpha = .7f), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun InfoCard(title: String, note: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.surface).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = flexStyle(24.sp, wght = 480, lh = 1f), color = cs.onSurface)
            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.clip(CircleShape).background(cs.surfaceContainerHigh).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        content()
    }
}


/** A copy of a photo taken for an artifact, in the gallery under Pictures/B-72 (Android 10 and up needs no permission for this). */
private suspend fun keepInGallery(ctx: android.content.Context, f: File) = withContext(Dispatchers.IO) {
    runCatching {
        if (android.os.Build.VERSION.SDK_INT < 29) return@runCatching
        val v = android.content.ContentValues().apply {
            val png = f.extension.equals("png", true)
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "B-72_${System.currentTimeMillis()}." + if (png) "png" else "jpg")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/B-72")
            put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
        }
        val r = ctx.contentResolver
        val u = r.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return@runCatching
        r.openOutputStream(u)?.use { o -> f.inputStream().use { it.copyTo(o) } }
        v.clear(); v.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
        r.update(u, v, null, null)
    }
}
