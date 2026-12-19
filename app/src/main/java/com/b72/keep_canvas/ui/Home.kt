@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.b72.keep_canvas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.zIndex
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import com.b72.keep_canvas.data.trip
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import com.b72.keep_canvas.data.Repo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.AutoAwesome
import com.b72.keep_canvas.data.matchesQuery
import com.b72.keep_canvas.data.searchScore
import com.b72.keep_canvas.data.searchText
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.material.icons.rounded.History
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.str
import com.b72.keep_canvas.data.Loaded
import com.b72.keep_canvas.data.Note
import com.b72.keep_canvas.data.Source
import kotlin.math.abs

/** Tile heights snap to a few ratios (height / width) so the two columns stay calm. */
private val Ratios = listOf(1.0, 1.25, 1.5)
private fun snap(r: Double) = Ratios.minBy { abs(it - r) }

/** Films and books are portrait posters, tracks are squares, photos follow their photo; lists and text grow with their content. */
private fun tileRatio(n: Note): Double {
    val c = n.cover
    if (c == null) {
        val list = n.blocks.filter { it.kind == Kind.Checklist }.sumOf { it.checkItems.size }
        val words = n.blocks.filter { it.kind == Kind.Text }.sumOf { it.body.length }
        return when { list > 3 || words > 160 -> 1.25; else -> 1.0 }
    }
    return when (c.kind) {
        Kind.Film, Kind.Book -> 1.5
        Kind.Track -> 1.0
        else -> snap(c.aspect.coerceIn(.8, 1.6))
    }
}

/** The kinds of note the filter row can narrow to. */
private class Filt(val name: String, val icon: ImageVector, val test: (Note) -> Boolean)

private val FILTERS = listOf(
    Filt("All", Icons.Rounded.Apps) { true },
    Filt("Photos", Icons.Rounded.Image) { it.photos.isNotEmpty() },
    Filt("Lists", Icons.Rounded.Checklist) { n -> n.blocks.any { it.kind == Kind.Checklist } },
    Filt("Quotes", Icons.Rounded.FormatQuote) { n -> n.blocks.any { it.kind == Kind.Quote } },
    Filt("Links", Icons.Rounded.Link) { n -> n.blocks.any { it.kind == Kind.Link } },
    Filt("Drawings", Icons.Rounded.Draw) { n -> n.blocks.any { it.kind == Kind.Drawing || (it.kind == Kind.Photo && it.str("lbl") == "drawing") } },
    Filt("Trips", Icons.Rounded.Train) { n -> n.blocks.any { it.trip() != null } },
)

@Composable
fun HomeScreen(repo: Repo, loaded: Loaded?, grid: LazyStaggeredGridState, shared: SharedCtx, onSwitchProfile: (String) -> Unit = {}, onNewProfile: (String, Int, String) -> Unit = { _, _, _ -> }, onDeleteProfile: (String) -> Unit = {}, onOpen: (String) -> Unit, onAdd: (Kind) -> Unit, onTag: (String) -> Unit = {}, onStickers: () -> Unit = {}, tab: Int = 0, onTab: (Int) -> Unit = {}, onMatch: (title: String, tag: String) -> Unit = { _, _ -> }) {
  Redraws("home")
  val appCtx = androidx.compose.ui.platform.LocalContext.current
  androidx.compose.runtime.LaunchedEffect(Unit) { com.b72.keep_canvas.data.Follow.load(appCtx) }
  val match by produceState<com.b72.keep_canvas.data.Match?>(null, com.b72.keep_canvas.data.Follow.teams.size) { value = com.b72.keep_canvas.data.Follow.recent(appCtx).firstOrNull() }
  var dismissed by remember { mutableStateOf<String?>(null) }
  var menu by remember { mutableStateOf(false) }
  var q by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
  var searching by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
  val topInset = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.foundation.layout.WindowInsets.statusBars.getTop(this).toDp() }
  val texts = remember(loaded?.library) { loaded?.library?.notes.orEmpty().associate { it.id to it.searchText() } }
  var filter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("All") }
  val test: (Note) -> Boolean = if (filter.startsWith("#")) { n -> filter.substring(1) in n.tags } else (FILTERS.firstOrNull { it.name == filter }?.test ?: { _: Note -> true })
  var cols by UiPrefs.cols
  var sort by UiPrefs.sort
  // notes that mean what the search says, found by the on-device model after a short pause in typing
  val meaning by produceState<List<Note>>(emptyList(), q, loaded?.library) {
    value = emptyList()
    if (q.trim().length >= 3) { kotlinx.coroutines.delay(350); value = repo.similar(q) }
  }
  val shown = remember(loaded?.library, q, filter, sort, meaning) {
    // notes that are only a song, book, film, recipe or link live in the Library tab (a search still finds them)
    val l = loaded?.library?.notes.orEmpty().filter { test(it) && (q.isBlank() && !it.isLibrary && !(filter == "All" && it.starred) || q.isNotBlank() && matchesQuery(texts[it.id].orEmpty(), q)) }
    val extra = if (q.isBlank()) emptyList() else meaning.filter { m -> test(m) && l.none { it.id == m.id } }
    // while searching, the best answers come first (a word in the title before one buried in the text); otherwise the chosen order
    if (q.isNotBlank()) l.asReversed().sortedByDescending { searchScore(it, texts[it.id].orEmpty(), q) } + extra else when (sort) {
      1 -> l + extra
      2 -> l.sortedByDescending { it.edited } + extra
      3 -> l.sortedBy { it.title.ifBlank { it.snippet() }.lowercase() } + extra
      // the person's own order; notes that are newer than it was made come first
      4 -> { val at = loaded?.library?.order.orEmpty().withIndex().associate { it.value to it.index }; l.asReversed().sortedBy { at[it.id] ?: -1 } + extra }
      else -> l.asReversed() + extra
    }
  }
  // ---- selection and rearranging: press and hold a tile to pick it, keep holding and move to put it somewhere else
  var picked by remember { mutableStateOf(setOf<String>()) }
  val selecting = picked.isNotEmpty()
  androidx.compose.runtime.LaunchedEffect(loaded?.library) {
    val have = loaded?.library?.notes.orEmpty().map { it.id }.toSet()
    if (picked.any { it !in have }) picked = picked.filter { it in have }.toSet()
  }
  BackHandler(selecting) { picked = emptySet() }
  var colouring by remember { mutableStateOf(false) }
  if (colouring) SwatchSheet(0, { colouring = false }) { c -> repo.colorMany(picked, c); colouring = false; picked = emptySet() }
  val shownNow by androidx.compose.runtime.rememberUpdatedState(shown)
  val ticks = rememberTicks()
  var dragId by remember { mutableStateOf<String?>(null) }
  var dragDelta by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
  var dragStart by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero) }
  var reordered by remember { mutableStateOf(false) }
  var live by remember { mutableStateOf<List<String>?>(null) }
  val display = remember(shown, live) { val ids = live; if (ids == null) shown else { val by = shown.associateBy { it.id }; ids.mapNotNull { by[it] } } }
  fun startDrag(id: String) {
    ticks.lift()
    if (id !in picked) picked = picked + id
    dragId = id; dragDelta = androidx.compose.ui.geometry.Offset.Zero; reordered = false; live = null
    dragStart = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }?.offset ?: androidx.compose.ui.unit.IntOffset.Zero
  }
  fun dragBy(d: androidx.compose.ui.geometry.Offset, slop: Float) {
    val id = dragId ?: return
    dragDelta += d
    if (q.isNotBlank()) return   // a list of search results has no order of its own to change
    if (!reordered) {
      if (dragDelta.getDistance() < slop * 2.5f) return   // a held finger that merely wobbles only selects
      reordered = true
      live = shownNow.map { it.id }
      if (sort != 4) sort = 4   // moving a tile by hand means the order is now the person's own
    }
    val ids = live ?: return
    val infos = grid.layoutInfo.visibleItemsInfo
    val me = infos.firstOrNull { it.key == id } ?: return
    val cx = dragStart.x + me.size.width / 2f + dragDelta.x
    val cy = dragStart.y + me.size.height / 2f + dragDelta.y
    val over = infos.firstOrNull { it.key != id && it.key is String && cx >= it.offset.x && cx < it.offset.x + it.size.width && cy >= it.offset.y && cy < it.offset.y + it.size.height } ?: return
    val from = ids.indexOf(id); val to = ids.indexOf(over.key as String)
    if (from < 0 || to < 0 || from == to) return
    ticks.tick()
    live = ids.toMutableList().also { it.add(to, it.removeAt(from)) }
  }
  var heldUntil by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
  fun endDrag() {
    heldUntil = System.nanoTime() + 400_000_000L
    val ids = live
    if (reordered && ids != null) { val set = ids.toSet(); repo.setOrder(ids + repo.loaded?.library?.order.orEmpty().filter { it !in set }) }
    dragId = null; dragDelta = androidx.compose.ui.geometry.Offset.Zero; live = null; reordered = false
  }
  val starred = remember(loaded?.library) { loaded?.library?.notes.orEmpty().filter { it.starred && !it.isLibrary }.asReversed() }
  val revisit = remember(loaded?.library) { pickRevisit(loaded?.library?.notes.orEmpty()) }
  val trip = remember(loaded?.library) { com.b72.keep_canvas.data.Trips.next(loaded?.library?.notes.orEmpty()) }
  var asking by remember { mutableStateOf<String?>(null) }
  asking?.let { AskSheet(repo, it, onOpen) { asking = null } }
  BackHandler(menu) { menu = false }
  BackHandler(searching) { searching = false }
  // A page lays its big title out with a variable font, which is slow the first time. While the grid is idle the page-sized layouts of the
  // notes on screen are made ahead, one per frame, so opening a note does not stall the container transform on its first frame.
  run {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val dark = isAppDark()
    val screenW = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width.toFloat()
    val ahead = remember(shown) { (loaded?.library?.notes.orEmpty().filter { it.starred } + shown).distinctBy { it.id }.filter { it.title.isNotEmpty() }.take(16) }
    androidx.compose.runtime.LaunchedEffect(ahead, screenW) {
      val wPx = screenW - with(dens) { 32.dp.toPx() }
      for (n in ahead) {
        androidx.compose.runtime.withFrameNanos { }
        runCatching { titleLay(n.title, wPx, n.id, 3, if (dark) -25f else 0f, measurer, dens, n.layout) }
      }
    }
  }
  // a profile that has just been switched to starts from the top and fades in, instead of appearing at the other profile's scroll position
  val switched = remember { ProfileSwap.last != null && ProfileSwap.last != repo.profileId }
  val swap = remember { androidx.compose.animation.core.Animatable(if (switched) 0f else 1f) }
  androidx.compose.runtime.LaunchedEffect(Unit) {
    ProfileSwap.last = repo.profileId
    if (switched) { grid.scrollToItem(0); swap.animateTo(1f, androidx.compose.animation.core.tween(320)) }
  }
  var railOpen by remember { mutableStateOf(false) }
  var page by remember { mutableStateOf<String?>(null) }   // which of the rail's own pages is open: settings, stats, ai, backup, trash
  val settings = page != null
  BackHandler(railOpen && !settings) { railOpen = false }
  BackHandler(settings) { page = null }
  RailLayout(
    open = railOpen, repo = repo, onSwitchProfile = { railOpen = false; onSwitchProfile(it) }, onNewProfile = { n, h, k -> railOpen = false; onNewProfile(n, h, k) }, onDeleteProfile = { railOpen = false; onDeleteProfile(it) }, tab = tab, onTab = { railOpen = false; if (it != tab) onTab(it) }, onSettings = { p -> railOpen = false; page = p }, onDismiss = { railOpen = false },
    settings = settings, onCloseSettings = { page = null },
    settingsPage = { if (page == "stats") StatsPage(loaded?.library?.notes.orEmpty()) else AppDrawer(repo, jump = page.takeIf { it != "settings" }) { page = null } },
  ) {
  Box(Modifier.fillMaxSize()) {
    Scaffold(containerColor = MaterialTheme.colorScheme.surface) { inner ->
        LazyVerticalStaggeredGrid(
            state = grid,
            // a wide window (landscape, a tablet) gets as many columns as fit, instead of the phone's one or two
            columns = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) StaggeredGridCells.Adaptive(190.dp) else StaggeredGridCells.Fixed(cols),
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = swap.value }.bottomBlur(5.dp, .78f),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = inner.calculateTopPadding() + 80.dp,
                bottom = inner.calculateBottomPadding() + 150.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
        ) {
            item(span = StaggeredGridItemSpan.FullLine) {
                val cs = MaterialTheme.colorScheme
                Column(Modifier.padding(bottom = 4.dp)) {
                    TabTitle(if (q.isBlank()) "Notes" else "Found", shown.size, Modifier.padding(bottom = 14.dp))
                    loaded?.error?.let { err -> Text(err, style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(bottom = 8.dp)) }
                    if (repo.prepTotal > 0) Column(Modifier.padding(bottom = 10.dp)) {
                        androidx.compose.material3.LinearWavyProgressIndicator(
                            progress = { (repo.prepDone.toFloat() / repo.prepTotal).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Reading your notes ${repo.prepDone} of ${repo.prepTotal}",
                            style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    // one quiet row: the kinds of note, icon only until chosen
                    val have = remember(loaded?.library) { FILTERS.filter { f -> f.name == "All" || loaded?.library?.notes.orEmpty().any(f.test) } }
                    if (have.size > 1) Row(
                        Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (have.size > 1) for (f in have) {
                            val on = filter == f.name
                            FilterChip(
                                selected = on, onClick = { ticks.tick(); filter = f.name },
                                label = { if (on || f.name == "All") Text(f.name) else Icon(f.icon, f.name, Modifier.size(18.dp)) },
                                leadingIcon = if (on && f.name != "All") ({ Icon(f.icon, null, Modifier.size(18.dp)) }) else null,
                                shape = RoundedCornerShape(50),
                                border = null,
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            )
                        }
                    }
                }
            }
            // with the assistant installed, a search can also be a question
            if (q.trim().length >= 3 && com.b72.keep_canvas.data.Assistant.installed) item(span = StaggeredGridItemSpan.FullLine, key = "ask") {
                val cs = MaterialTheme.colorScheme
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(28.dp)).background(cs.primaryContainer)
                        .clickable(onClickLabel = "Ask your notes") { asking = q.trim() }.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = cs.onPrimaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text("Ask your notes: \u201c${q.trim()}\u201d", style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            // a new user's first look: three lines on what the app can do, once
            if (UiPrefs.tipsSeen.value == 0 && q.isBlank() && filter == "All") item(span = StaggeredGridItemSpan.FullLine, key = "tips") {
                val cs = MaterialTheme.colorScheme
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(28.dp)).background(cs.secondaryContainer).padding(20.dp)) {
                    Text("A FEW THINGS TO TRY", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .8.sp), color = cs.onSecondaryContainer.copy(alpha = .75f))
                    for (line in listOf(
                        "Tap + to keep a note, a film, a book, a song, a recipe or a link.",
                        "In a note, type @read, @watch or @listen and a title to add it from the web.",
                        "Share a photo, a page or a screenshot to B-72 from any app.",
                    )) Text(line, style = MaterialTheme.typography.bodyLarge, color = cs.onSecondaryContainer, modifier = Modifier.padding(top = 10.dp))
                    androidx.compose.material3.TextButton(onClick = { UiPrefs.tipsSeen.set(1) }, Modifier.padding(top = 6.dp)) { Text("Got it") }
                }
            }
            // starred notes first, as a row you can slide through
            if (starred.isNotEmpty() && q.isBlank() && filter == "All") item(span = StaggeredGridItemSpan.FullLine, key = "starred") {
                val cs = MaterialTheme.colorScheme
                Column(Modifier.padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) {
                        Icon(Icons.Rounded.Star, null, Modifier.size(16.dp), tint = cs.tertiary)
                        Spacer(Modifier.width(6.dp))
                        Text("STARRED", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .8.sp), color = cs.onSurfaceVariant)
                    }
                    // a multi-browse carousel: one big card, smaller ones trailing off the edge
                    androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel(
                        state = androidx.compose.material3.carousel.rememberCarouselState { starred.size },
                        preferredItemWidth = 190.dp, itemSpacing = 8.dp,
                        modifier = Modifier.fillMaxWidth().height(148.dp),
                    ) { i ->
                        val n = starred[i]
                        val cover = n.cover?.path
                        val bg = if (i % 2 == 0) cs.tertiaryContainer else cs.secondaryContainer
                        val fg = if (i % 2 == 0) cs.onTertiaryContainer else cs.onSecondaryContainer
                        Box(Modifier.fillMaxSize().opener(n.id, shrink = .1f).maskClip(RoundedCornerShape(28.dp)).then(if (Opening.revisit != n.id) Modifier.noteContainer(n.id, 28.dp) else Modifier).background(bg).clickable(onClickLabel = "Open") { ticks.tick(); Opening.press(n.id); onOpen(n.id) }) {
                            if (cover != null) {
                                PhotoImage(cover, 400, false, cs.primary, Modifier.fillMaxSize())
                                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .62f)))))
                            }
                            Text(
                                n.title.ifBlank { n.snippet(60) }.ifBlank { "Untitled" }, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium, color = if (cover != null) Color.White else fg,
                                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                            )
                        }
                    }
                }
            }
            // the next journey, with the right status page for how close it is
            if (trip != null && q.isBlank()) item(span = StaggeredGridItemSpan.FullLine) {
                val cs = MaterialTheme.colorScheme
                TripCard(trip.second, cs.tertiaryContainer, cs.onTertiaryContainer, cs.tertiary, Modifier.padding(bottom = 4.dp)) { onOpen(trip.first.id) }
            }
            // one older note, different each day: a second mind brings things back
            val mt = match?.takeIf { it.eventId != dismissed }
            if (mt != null && q.isBlank()) item(span = StaggeredGridItemSpan.FullLine) {
                MatchPrompt(mt, onWrite = {
                    com.b72.keep_canvas.data.Follow.markHandled(appCtx, mt.eventId); dismissed = mt.eventId
                    onMatch("${mt.title}  ${mt.score}", mt.team.sport.ifBlank { mt.team.name }.lowercase())
                }, onSkip = { com.b72.keep_canvas.data.Follow.markHandled(appCtx, mt.eventId); dismissed = mt.eventId })
            } else if (revisit != null && q.isBlank()) item(span = StaggeredGridItemSpan.FullLine) { Revisit(revisit.first, revisit.second) { onOpen(revisit.first.id) } }
            if (loaded != null) {
                items(display, key = { it.id }) { n ->
                    val isPicked = n.id in picked
                    val dragging = dragId == n.id
                    Box(
                        Modifier.then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem()).opener(n.id)
                            .graphicsLayer {
                                if (dragging) {
                                    // the lifted tile follows the finger wherever the grid has moved it to
                                    val cur = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == n.id }?.offset ?: dragStart
                                    translationX = dragStart.x + dragDelta.x - cur.x
                                    translationY = dragStart.y + dragDelta.y - cur.y
                                    scaleX = 1.04f; scaleY = 1.04f; shadowElevation = 28f
                                }
                            }
                            .pointerInput(n.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startDrag(n.id) },
                                    onDrag = { change, amount -> change.consume(); dragBy(amount, viewConfiguration.touchSlop) },
                                    onDragEnd = { endDrag() }, onDragCancel = { endDrag() },
                                )
                            },
                    ) {
                        val go: () -> Unit = { if (dragId != null || System.nanoTime() < heldUntil) Unit else if (selecting) { picked = if (isPicked) picked - n.id else picked + n.id } else { Opening.press(n.id); onOpen(n.id) } }
                        if (cols == 1) FeatureTile(n, shared, grow = !searching, onClick = go) else Tile(n, shared, grow = !searching, onClick = go)
                        if (isPicked) {
                            val cs = MaterialTheme.colorScheme
                            Box(Modifier.matchParentSize().clip(RoundedCornerShape(20.dp)).background(cs.primary.copy(alpha = .14f)).border(3.dp, cs.primary, RoundedCornerShape(20.dp)))
                            Box(Modifier.align(Alignment.TopStart).padding(8.dp).size(26.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = cs.onPrimary)
                            }
                        }
                    }
                }
                if (shown.isEmpty() && q.isNotBlank()) item(span = StaggeredGridItemSpan.FullLine) {
                    Text("Nothing matches “$q”", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp))
                }
            }
        }
    }

    // the pill is the container the search page grows out of; while the page is open the pill steps aside
    androidx.compose.animation.AnimatedVisibility(
        // the bar stays above a page that is closing, so it is never covered for a moment as the page settles
        visible = !searching && !selecting, modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 720.dp).then(if (searching) Modifier else Modifier.floating()),
        enter = androidx.compose.animation.EnterTransition.None, exit = androidx.compose.animation.ExitTransition.None,
    ) {
        KeepBar(
            q, { q = it }, cols == 1, { cols = if (cols == 1) 2 else 1 }, sort, { sort = it },
            count = loaded?.library?.notes?.count { !it.isLibrary } ?: 0, loading = loaded == null,
            menu = {
                androidx.compose.material3.IconButton({ railOpen = !railOpen }) {
                    Box { Icon(Icons.Rounded.Menu, "Menu"); if (com.b72.keep_canvas.data.Profiles.all.size > 1) Box(Modifier.align(Alignment.BottomEnd).offset(x = 7.dp, y = 7.dp).size(18.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(3.dp)) { ProfileAvatar(com.b72.keep_canvas.data.Profiles.all.firstOrNull { it.id == repo.profileId } ?: com.b72.keep_canvas.data.Profiles.active, 12.dp, letter = false) } }
                }
            },
            onSearch = { searching = true }, container = Modifier.container(SharedCtx(shared.st, this), "search", 28.dp),
        )
    }
    androidx.compose.animation.AnimatedVisibility(visible = selecting && !searching, modifier = Modifier.align(Alignment.TopCenter)) {
        val sel = remember(picked, loaded?.library) { loaded?.library?.notes.orEmpty().filter { it.id in picked } }
        SelectionBar(
            picked.size, sel.isNotEmpty() && sel.all { it.starred },
            onClose = { picked = emptySet() },
            onStar = { repo.starMany(picked, !(sel.isNotEmpty() && sel.all { it.starred })); picked = emptySet() },
            onColor = { colouring = true },
            onArchive = { val n = picked.size; repo.archiveMany(picked); picked = emptySet(); android.widget.Toast.makeText(appCtx, if (n == 1) "Archived" else "Archived $n notes", android.widget.Toast.LENGTH_SHORT).show() },
            onDelete = { val n = picked.size; repo.deleteMany(picked); picked = emptySet(); android.widget.Toast.makeText(appCtx, if (n == 1) "Moved to trash" else "Moved $n notes to trash", android.widget.Toast.LENGTH_SHORT).show() },
        )
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = searching, enter = androidx.compose.animation.EnterTransition.None, exit = androidx.compose.animation.ExitTransition.None,
    ) {
        SearchPage(
            q, { q = it }, if (q.isBlank() && filter == "All") emptyList() else shown, loaded?.library?.notes?.count { !it.isLibrary }?.let { it } ?: 0,
            FILTERS.map { it.name to it.icon }, filter, { filter = it },
            { searching = false }, { id -> UiPrefs.pushRecent(q); Opening.press(id); onOpen(id) }, Modifier.container(SharedCtx(shared.st, this), "search", 28.dp, reveal = true, revealShift = topInset + 8.dp))
    }
    if (menu) Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .32f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menu = false },
    )
    if (!selecting) FloatingActionButtonMenu(
        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp).floating(),
        expanded = menu,
        button = {
            ToggleFloatingActionButton(checked = menu, onCheckedChange = { menu = it }) {
                val icon by remember { derivedStateOf { if (checkedProgress > .5f) Icons.Rounded.Close else Icons.Rounded.Add } }
                Icon(icon, contentDescription = "Add", modifier = Modifier.animateIcon({ checkedProgress }))
            }
        },
    ) {
        for ((kind, label, icon) in ADD_ITEMS) {
            FloatingActionButtonMenuItem(onClick = { menu = false; onAdd(kind) }, icon = { Icon(icon, null) }, text = { Text(label) })
        }
    }
  }
  }
}

/** The bar that takes the search pill's place while notes are picked. */
@Composable
private fun SelectionBar(count: Int, allStarred: Boolean, onClose: () -> Unit, onStar: () -> Unit, onColor: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).height(56.dp).clip(RoundedCornerShape(50)).background(cs.secondaryContainer).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.IconButton(onClose) { Icon(Icons.Rounded.Close, "Clear selection", tint = cs.onSecondaryContainer) }
        Text("$count selected", style = MaterialTheme.typography.titleMedium, color = cs.onSecondaryContainer, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1)
        androidx.compose.material3.IconButton(onStar) { Icon(if (allStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline, if (allStarred) "Remove stars" else "Star", tint = cs.onSecondaryContainer) }
        androidx.compose.material3.IconButton(onColor) { Icon(Icons.Rounded.Palette, "Colour", tint = cs.onSecondaryContainer) }
        androidx.compose.material3.IconButton(onArchive) { Icon(Icons.Rounded.Archive, "Archive", tint = cs.onSecondaryContainer) }
        androidx.compose.material3.IconButton(onDelete) { Icon(Icons.Rounded.DeleteOutline, "Move to trash", tint = cs.onSecondaryContainer) }
    }
}

private val ADD_ITEMS = listOf(
    Triple(Kind.Text, "Note", Icons.Rounded.Edit),
    Triple(Kind.Photo, "Photos", Icons.Rounded.AddPhotoAlternate),
    Triple(Kind.Checklist, "Checklist", Icons.Rounded.Checklist),
    Triple(Kind.Quote, "Quote", Icons.Rounded.FormatQuote),
    Triple(Kind.Drawing, "Drawing", Icons.Rounded.Draw),
)

/** A note that is at least a week old, picked by the day so it changes daily; returns it with its age in days. */
private fun pickRevisit(notes: List<Note>): Pair<Note, Int>? {
    val now = System.currentTimeMillis()
    val old = notes.mapNotNull { n ->
        val born = n.id.toLongOrNull()?.div(1000) ?: return@mapNotNull null
        val days = ((now - born) / 86_400_000L).toInt()
        if (days >= 7 && (n.title.isNotBlank() || n.snippet().isNotBlank())) n to days else null
    }
    if (old.isEmpty()) return null
    val day = now / 86_400_000L
    return old[((day * 31 + old.size) % old.size).toInt()]
}

@Composable
private fun Revisit(n: Note, days: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val path = n.cover?.path
    val img by produceState<ImageBitmap?>(path?.let { Images.peek(it, 600) }, n.id) { value = path?.let { Images.load(it, 600) } }
    val ago = when { days >= 365 -> "${days / 365} year${if (days >= 730) "s" else ""} ago"; days >= 60 -> "${days / 30} months ago"; else -> "$days days ago" }
    val ticks = rememberTicks()
    androidx.compose.runtime.DisposableEffect(n.id) { Opening.revisit = n.id; onDispose { if (Opening.revisit == n.id) Opening.revisit = null } }
    Row(
        // the card is a container like any tile: the note grows out of it, and shrinks back into it
        Modifier.fillMaxWidth().padding(bottom = 4.dp).noteContainer(n.id, 28.dp).clip(RoundedCornerShape(28.dp)).background(cs.tertiaryContainer)
            .clickable(onClickLabel = "Open this older note", onClick = { ticks.tick(); Opening.press(n.id); onClick() }).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        img?.let { Image(it, null, Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Crop); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text("FROM $ago".uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.onTertiaryContainer.copy(alpha = .7f))
            Text(n.title.ifBlank { n.snippet(60) }, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, style = if (n.title.isBlank()) TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 22.sp, fontStyle = FontStyle.Italic) else flexStyle(22.sp, wght = 680, rond = 40f), color = cs.onTertiaryContainer)
        }
        Icon(Icons.Rounded.History, null, tint = cs.onTertiaryContainer)
    }
}

/**
 * The one-column tile: a big rounded card. With a photo, the picture runs full bleed and melts into progressive blur toward the
 * bottom, where the title sits large; without one, a colour card with the title big and a few lines beneath.
 */
@Composable
private fun FeatureTile(n: Note, shared: SharedCtx, grow: Boolean = true, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    // one surface for every plain note tile
    val chosen = swatchPalette(n.color, isAppDark())
    val (bg, fg) = chosen?.let { it.bg to it.fg } ?: (cs.surfaceContainerHigh to cs.onSurface)
    val ticks = rememberTicks()
    val path = n.cover?.path
    val img by produceState<ImageBitmap?>(path?.let { Images.peek(it, 900) }, n.id) { value = path?.let { Images.load(it, 900) } }
    val shape = RoundedCornerShape(36.dp)
    val t = n.title
    Box(Modifier.fillMaxWidth().then(if (grow && Opening.revisit != n.id) Modifier.container(shared, "card-${n.id}", 36.dp) else Modifier).clip(shape).background(bg).clickable(onClickLabel = "Open note", onClick = { ticks.tick(); onClick() })) {
        if (img != null) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.45f)) {
                Image(
                    img!!, null,
                    Modifier.fillMaxSize().shared(shared, "img-${n.id}").blur(
                        blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops = listOf(BlurStop(0f, 0.dp), BlurStop(.5f, 0.dp), BlurStop(1f, 22.dp))),
                        edgeTreatment = BlurredEdgeTreatment.Rectangle,
                    ),
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color(0x99000000))))
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Meta(n, Color.White.copy(alpha = .85f))
                    Icon(Icons.Rounded.ArrowOutward, null, Modifier.size(20.dp), tint = Color.White)
                }
                if (t.isNotEmpty()) Box(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    FitTitle(t, Color.White, n.id, Modifier, maxLines = 3, style = n.layout)
                }
            }
        } else {
            // as tall as its words need (the date above, the words below), no longer held open to a fixed height
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Meta(n, fg.copy(alpha = .65f))
                    Icon(Icons.Rounded.ArrowOutward, null, Modifier.size(20.dp), tint = fg)
                }
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (t.isNotEmpty()) FitTitle(t, fg, n.id, Modifier, maxLines = 3, style = n.layout)
                    Preview(n, fg)
                }
            }
        }
    }
}

private val TileShape = RoundedCornerShape(18.dp)

@Composable
private fun Tile(n: Note, shared: SharedCtx, grow: Boolean = true, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val chosen = swatchPalette(n.color, isAppDark())
    val (bg, fg) = chosen?.let { it.bg to it.fg } ?: (cs.surfaceContainerHigh to cs.onSurface)
    val src = remember { MutableInteractionSource() }
    val ticks = rememberTicks()
    val pressed by src.collectIsPressedAsState()
    // spatial spring: the tile changes size, so it may overshoot a little
    val press by animateFloatAsState(if (pressed) .96f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "press")
    val ratio = tileRatio(n)
    val coverPath = n.cover?.path
    val img by produceState<ImageBitmap?>(coverPath?.let { Images.peek(it, 600) }, n.id) { value = coverPath?.let { Images.load(it, 600) } }
    val hasList = n.blocks.any { it.kind == Kind.Checklist }
    val hasTrip = n.blocks.any { it.trip() != null }
    val starred = n.starred
    Box(
        Modifier
            .fillMaxWidth()
            .scale(press)
            .graphicsLayer { rotationZ = if (n.starred) (seedMod(n.id, 5) - 2) * 1.1f + 1.4f else 0f }
            .then(
                if (n.cover != null) Modifier.aspectRatio((1 / ratio).toFloat())
                // a note with no picture fits its words: never shorter than about half its width, never taller than its usual tile
                else Modifier.layout { m, c ->
                    val p = m.measure(c.copy(minHeight = (c.maxWidth * .55f).toInt(), maxHeight = (c.maxWidth * ratio).toInt()))
                    layout(p.width, p.height) { p.place(0, 0) }
                },
            )
            .then(if (grow && Opening.revisit != n.id) Modifier.container(shared, "card-${n.id}", 18.dp) else Modifier)
            .clip(TileShape)
            .background(bg)
            .clickable(interactionSource = src, indication = null, onClickLabel = "Open note", onClick = { ticks.tick(); onClick() }),
    ) {
        img?.let { Image(it, n.title.ifBlank { null }, Modifier.fillMaxSize().shared(shared, "img-${n.id}"), contentScale = ContentScale.Crop) }
        if (starred) Icon(Icons.Rounded.Star, "Starred", Modifier.align(Alignment.TopEnd).padding(10.dp).size(20.dp), tint = if (img != null) Color(0xFFFFC928) else fg)
        val t = n.title
        if (img != null) {
            // a photo note's tile is its picture and nothing else (the one-column tile keeps the title, where it is large enough to read)
            if (hasList || hasTrip) Box(
                Modifier.align(Alignment.TopEnd).padding(10.dp).size(32.dp).clip(MaterialShapes.Cookie6Sided.toShape()).background(cs.surface.copy(alpha = .88f)),
                contentAlignment = Alignment.Center,
            ) { Icon(if (hasTrip) Icons.Rounded.Train else Icons.Rounded.Checklist, null, Modifier.size(16.dp), tint = cs.onSurface) }
        } else {
            // centred in the tile, so a short note has the same space above its words as below; the gap between the title and the preview exists only when both do
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (t.isNotEmpty()) FitTitle(t, fg, n.id, Modifier, maxLines = 3, style = n.layout)
                Preview(n, fg)
            }
        }
    }
}

/** Progress through a list as Material 3 Expressive draws it: a wavy ring that fills, with the number done in the middle. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChecklistRing(done: Int, total: Int, color: Color, size: androidx.compose.ui.unit.Dp) {
    val target = if (total == 0) 0f else done.toFloat() / total
    val p by androidx.compose.animation.core.animateFloatAsState(target, androidx.compose.animation.core.spring(.8f, 200f), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularWavyProgressIndicator(progress = { p }, modifier = Modifier.fillMaxSize(), color = color, trackColor = color.copy(alpha = .2f))
        Text("$done", style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** What a note with no picture shows in its tile: the first items of its list with a progress bar, else a few lines of its words. */
@Composable
private fun Preview(n: Note, fg: Color) {
    val list = n.blocks.firstOrNull { it.kind == Kind.Checklist }
    if (list != null) {
        val items = list.checkItems
        val done = items.count { it.startsWith("x ") }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (it in items.take(4)) {
                val d = it.startsWith("x ")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (d) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(16.dp), tint = fg.copy(alpha = if (d) .9f else .6f))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (d) it.substring(2) else it, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = if (d) TextDecoration.LineThrough else null),
                        color = fg.copy(alpha = if (d) .55f else .9f),
                    )
                }
            }
            if (items.size > 4) Text("+ ${items.size - 4} more", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = .65f))
            if (items.isNotEmpty()) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                ChecklistRing(done, items.size, fg, 44.dp)
                Spacer(Modifier.width(10.dp))
                Text("of ${items.size}", style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = .75f))
            }
        }
        return
    }
    val sum = remember(n) { notePreview(n) }
    if (sum.isNotEmpty()) Text(
        sum, maxLines = 6, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp), color = fg.copy(alpha = .85f),
    )
}

/** The words a tile shows under its title: a quote, fact or link's own summary, else the first paragraph. */
internal fun notePreview(n: Note): String =
    (n.blocks.firstOrNull { it.kind in setOf(Kind.Quote, Kind.Stat, Kind.Info, Kind.Poster, Kind.Link) }
        ?.let { com.b72.keep_canvas.data.tplSummary(it.kind, it.title, it.body) }
        ?: n.blocks.firstOrNull { it.kind == Kind.Text && it.body.isNotBlank() }?.body
        ?: "").replace(Regex("\\[\\[(.+?)\\]\\]"), "$1")   // a [[link]] reads as the title it points to


/** A line of small monospaced capitals over a tile's title: its first tag and the day it was made. */
@Composable
private fun Meta(n: Note, color: Color, modifier: Modifier = Modifier) {
    val day = n.id.toLongOrNull()?.div(1000)?.takeIf { it > 1_000_000_000_000L }?.let {
        java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.ENGLISH)).uppercase()
    }
    val line = listOfNotNull(n.tags.firstOrNull()?.uppercase()?.take(14), day).joinToString(" \u00b7 ")
    if (line.isNotEmpty()) Text(line, maxLines = 1, modifier = modifier, style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 10.sp, letterSpacing = .6.sp, color = color))
}

private fun seedMod(id: String, n: Int) = com.b72.keep_canvas.data.seedOf(id) % n

/** The side menu: the on-device assistant, connected apps, security, and everything about getting data in and out. */
@Composable
private fun AppDrawer(repo: Repo, jump: String? = null, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var assistant by remember { mutableStateOf(false) }
    var services by remember { mutableStateOf(false) }
    var drive by remember { mutableStateOf(false) }
    var updating by remember { mutableStateOf(false) }
    var trash by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(jump) { when (jump) { "ai" -> assistant = true; "backup" -> drive = true; "trash" -> trash = true } }
    if (trash) TrashSheet(repo) { trash = false }
    if (assistant) AssistantDialog { assistant = false }
    if (services) ServicesSheet(repo) { services = false }
    fun say(t: String) = android.widget.Toast.makeText(ctx, t, android.widget.Toast.LENGTH_LONG).show()
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val lib = repo.loaded?.library
        if (uri != null && lib != null) scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { com.b72.keep_canvas.data.Backup.export(lib, it) } }.isSuccess }
            say(if (ok) "Backup saved" else "Could not save the backup")
        }
    }
    val load = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val lib = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)!!.use { com.b72.keep_canvas.data.Backup.read(ctx, it) } }.getOrNull() }
            say(if (lib == null) "That is not a B-72 backup" else "Restored ${repo.merge(lib)} new notes")
        }
    }
    val keep = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            say("Reading your Keep export…")
            val lib = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(uri)!!.use { com.b72.keep_canvas.data.KeepImport.read(ctx, it) } }.getOrNull() }
            say(if (lib == null) "No Keep notes found in that file" else "Imported ${repo.merge(lib)} notes from Keep")
        }
    }
    val md = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            var n = 0
            var skipped = 0
            for (u in uris) {
                val name = ctx.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Imported note"
                // the picker is open to every file (many phones label .md files with a type no filter matches), so the name decides what is read
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext.isNotEmpty() && ext !in setOf("md", "markdown", "mdown", "mkd", "txt", "text")) { skipped++; continue }
                val text = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull() }
                if (text != null && text.none { it == '\u0000' }) { runCatching { repo.addMarkdown(name, text) }.onSuccess { n++ } } else skipped++
            }
            say(when {
                n == 0 && skipped > 0 -> "Pick .md or .txt files"
                n == 0 -> "Could not read those files"
                else -> "Added $n note${if (n == 1) "" else "s"} from markdown" + if (skipped > 0) " ($skipped skipped)" else ""
            })
        }
    }
    var digestOn by remember { mutableStateOf(com.b72.keep_canvas.data.Digest.enabled(ctx)) }
    // notifications are off by default on Android 13 and up until the app asks; the digest is one the app never asked for
    val digestPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    var lockOn by remember { mutableStateOf(com.b72.keep_canvas.data.AppLock.enabled(ctx)) }
    val cs = MaterialTheme.colorScheme
    // one entry: what it is, its icon, and (for a setting that is on or off) its state, shown as a switch
    class Entry(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val on: Boolean? = null, val keepOpen: Boolean = false, val go: () -> Unit)
    // a group is a run of entries in one container: rounded hard at its two ends, only slightly between neighbours, as Material 3 Expressive lists are
    @Composable
    fun Group(title: String, entries: List<Entry>) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = cs.primary, modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp))
        Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.forEachIndexed { i, e ->
                val big = 24.dp; val small = 6.dp
                val shape = RoundedCornerShape(topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small, bottomStart = if (i == entries.lastIndex) big else small, bottomEnd = if (i == entries.lastIndex) big else small)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainerHigh).clickable(onClickLabel = e.label) { if (!e.keepOpen) onClose(); e.go() }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(if (e.on == true) cs.primaryContainer else cs.secondaryContainer), contentAlignment = Alignment.Center) {
                        Icon(e.icon, null, Modifier.size(22.dp), tint = if (e.on == true) cs.onPrimaryContainer else cs.onSecondaryContainer)
                    }
                    Text(e.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.weight(1f).padding(horizontal = 14.dp))
                    if (e.on != null) androidx.compose.material3.Switch(e.on, null)
                }
            }
        }
    }
    // one setting, laid out as pills with their icons: the chosen one is wider and takes the colour
    @Composable
    fun Choice(title: String, options: List<Pair<String, androidx.compose.ui.graphics.vector.ImageVector>>, selected: Int, onSelect: (Int) -> Unit) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = cs.primary, modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp))
        Row(Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.surfaceContainerHigh).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { i, (label, icon) ->
                val on = i == selected
                val w by androidx.compose.animation.core.animateFloatAsState(if (on) 1.7f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "choice")
                val bg by androidx.compose.animation.animateColorAsState(if (on) cs.primary else cs.secondaryContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "choicebg")
                Row(
                    Modifier.weight(w).clip(CircleShape).background(bg).clickable(onClickLabel = label) { onSelect(i) }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, Modifier.size(20.dp), tint = if (on) cs.onPrimary else cs.onSecondaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSecondaryContainer, maxLines = 1)
                }
            }
        }
    }
    androidx.compose.material3.Surface(color = cs.surface, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = NavInset)) {
            // the app's own mark in a tile in the theme's colours, its name and version beside it; the back button floats over the top left
            val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty() }
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp).padding(top = 72.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(cs.primary), contentAlignment = Alignment.Center) {
                        Image(
                            androidx.compose.ui.res.painterResource(com.b72.keep_canvas.R.drawable.ic_launcher_monochrome), null,
                            Modifier.size(88.dp).scale(1.18f), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(cs.onPrimary),
                        )
                    }
                    Column(Modifier.padding(start = 18.dp)) {
                        Text("B-72", style = flexStyle(44.sp, wght = 760, rond = 40f, lh = 1f), color = cs.onSurface)
                        if (version.isNotEmpty()) Text("Version $version", style = MaterialTheme.typography.labelLarge, color = cs.primary, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                Text("Settings and your data. All of it stays on this phone unless you back it up.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 18.dp))
            }
            var saveShots by UiPrefs.saveShots
            Group("On this phone", listOf(
                Entry("Assistant", Icons.Rounded.AutoAwesome, keepOpen = true) { assistant = true },
                Entry("Connected apps", Icons.Rounded.Extension, keepOpen = true) { services = true },
                Entry("Weekly digest", Icons.Rounded.Notifications, digestOn, keepOpen = true) {
                    digestOn = !digestOn; com.b72.keep_canvas.data.Digest.setEnabled(ctx, digestOn)
                    if (digestOn && android.os.Build.VERSION.SDK_INT >= 33) digestPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    say(if (digestOn) "Sunday digest on" else "Sunday digest off")
                },
                Entry("Send a digest now", Icons.Rounded.Notifications, keepOpen = true) {
                    if (android.os.Build.VERSION.SDK_INT >= 33) digestPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    val picked = com.b72.keep_canvas.data.Digest.pick(repo.loaded?.library?.notes.orEmpty())
                    if (picked.isEmpty()) say("Nothing older than two weeks to bring back yet") else { com.b72.keep_canvas.data.Digest.notify(ctx, picked); say("Sent. Look in your notifications") }
                },
                Entry("Keep artifact photos in the gallery", Icons.Rounded.PhotoLibrary, saveShots == 1, keepOpen = true) { saveShots = 1 - saveShots },
                Entry("Clear unused photos", Icons.Rounded.CleaningServices) { scope.launch { val b = repo.cleanOrphans(); say(if (b > 0) "Freed ${"%.1f".format(b / 1_048_576.0)} MB" else "Nothing to clear") } },
            ))
            var fSans by UiPrefs.faceSans; var fRf by UiPrefs.faceRf; var fSerif by UiPrefs.faceSerif
            Group("Title typefaces (new layouts)", listOf(
                Entry("Google Sans Flex", Icons.Rounded.Notes, fSans == 1, keepOpen = true) { fSans = 1 - fSans },
                Entry("Roboto Flex", Icons.Rounded.Notes, fRf == 1, keepOpen = true) { fRf = 1 - fRf },
                Entry("Instrument Serif", Icons.Rounded.Notes, fSerif == 1, keepOpen = true) { fSerif = 1 - fSerif },
            ))
            var sinkTicked by UiPrefs.tickedSink
            var tmode by UiPrefs.themeMode; var dyn by UiPrefs.dynamic
            Choice("Appearance", listOf("System" to Icons.Rounded.BrightnessAuto, "Light" to Icons.Rounded.LightMode, "Dark" to Icons.Rounded.DarkMode), tmode) { tmode = it }
            Group("Checklists", listOf(
                Entry("Move ticked items to the bottom", Icons.Rounded.Checklist, sinkTicked == 1, keepOpen = true) { sinkTicked = 1 - sinkTicked },
            ))
            if (android.os.Build.VERSION.SDK_INT >= 31) Group("Colour", listOf(
                Entry("Match my wallpaper", Icons.Rounded.Palette, dyn == 1, keepOpen = true) { dyn = 1 - dyn },
            ))
            var duo by UiPrefs.duotone
            Choice("Photos on a note page", listOf("As taken" to Icons.Rounded.Image, "Duotone" to Icons.Rounded.Contrast), duo) { duo = it }
            var inset by UiPrefs.noteInset
            Choice("Note pages", listOf("Inset card" to Icons.Rounded.Contrast, "Full screen" to Icons.Rounded.OpenInFull), 1 - inset) { inset = 1 - it }
            var jfont by UiPrefs.journalFont
            Choice("Text in a journal", listOf("Usual font" to Icons.Rounded.Notes, "Handwritten" to Icons.Rounded.Draw), jfont) { jfont = it }
            Group("Privacy", listOf(
                *(if (com.b72.keep_canvas.BuildConfig.DEBUG) arrayOf(Entry("Developer insights", Icons.Rounded.Notes, Insights.shown, keepOpen = true) { Insights.shown = !Insights.shown; UiPrefs.setInsights(Insights.shown) }) else emptyArray<Entry>()),
                Entry("Lock the app", Icons.Rounded.Lock, lockOn, keepOpen = true) {
                    val on = !lockOn
                    if (com.b72.keep_canvas.data.AppLock.set(ctx, on)) { lockOn = on; say(if (on) "The app will ask for your PIN, pattern or fingerprint" else "App lock off") } else say("Set a screen lock on the phone first")
                },
                Entry("Archive & trash", Icons.Rounded.Archive, keepOpen = true) { trash = true },
            ))
            Group("Backup and import", listOf(
                Entry(com.b72.keep_canvas.data.Updater.available?.let { "Update available: ${it.tag}" } ?: "Check for updates", Icons.Rounded.SystemUpdate, keepOpen = true) { updating = true },
                Entry("Backup and restore", Icons.Rounded.CloudUpload, keepOpen = true) { drive = true },
                Entry("Import markdown or text files", Icons.Rounded.Notes, keepOpen = true) { md.launch(arrayOf("*/*")) },
                Entry("Import from Google Keep", Icons.Rounded.Notes, keepOpen = true) { keep.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) },
            ))
            if (updating) UpdateSheet { updating = false }
            if (drive) DriveSheet(
                repo,
                onSaveFile = { drive = false; save.launch("b72-backup.zip") },
                onRestoreFile = { drive = false; load.launch(arrayOf("application/zip", "application/octet-stream")) },
                onKeep = { drive = false; keep.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) },
            ) { drive = false }
        }
    }
}

/** The page the search pill opens into: the field at the top, the notes that match under it. */
@Composable
private fun SearchPage(
    q: String, onQ: (String) -> Unit, results: List<Note>, count: Int, kinds: List<Pair<String, ImageVector>>, kind: String, onKind: (String) -> Unit,
    onBack: () -> Unit, onOpen: (String) -> Unit, container: Modifier,
) {
    val ticks = rememberTicks()
    val cs = MaterialTheme.colorScheme
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(container.fillMaxSize().background(cs.surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).height(56.dp).clip(RoundedCornerShape(50)).background(cs.surfaceContainerHigh).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close search") }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Text("Search $count notes", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, maxLines = 1)
                androidx.compose.foundation.text.BasicTextField(
                    q, onQ, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(cs.primary),
                )
            }
            if (q.isNotEmpty()) androidx.compose.material3.IconButton({ onQ("") }) { Icon(Icons.Rounded.Close, "Clear") }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((name, icon) in kinds) FilterChip(
                selected = kind == name, onClick = { onKind(name) }, label = { Text(name) },
                leadingIcon = if (name != "All") ({ Icon(icon, null, Modifier.size(18.dp)) }) else null,
                shape = RoundedCornerShape(50), border = null,
                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(containerColor = cs.surfaceContainerHigh),
            )
        }
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (q.isBlank() && kind == "All" && UiPrefs.recents.isNotEmpty()) {
                item { Text("Recent", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 2.dp)) }
                items(UiPrefs.recents.size) { i ->
                    val r = UiPrefs.recents[i]
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onQ(r) }.padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, null, tint = cs.onSurfaceVariant)
                        Text(r, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.padding(start = 16.dp).weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if ((q.isNotBlank() || kind != "All") && results.isEmpty()) item { Text("Nothing matches “$q”", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(20.dp)) }
            items(results, key = { it.id }) { n ->
                Column(
                    Modifier.fillMaxWidth().noteContainer(n.id, 20.dp).clip(RoundedCornerShape(20.dp)).background(cs.surfaceContainerHigh)
                        .clickable(onClickLabel = "Open note") { ticks.tick(); onOpen(n.id) }.padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Text(n.title.ifBlank { n.snippet(60) }.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (n.title.isNotBlank()) n.snippet(110).takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp)) }
                }
            }
        }
    }
}

/** The top bar, as Keep has it: a menu, a pill to search in, and the layout and sort controls inside the pill. */
@Composable
private fun KeepBar(
    q: String, onQ: (String) -> Unit, list: Boolean, onLayout: () -> Unit, sort: Int, onSort: (Int) -> Unit,
    count: Int, loading: Boolean, menu: @Composable () -> Unit, onSearch: () -> Unit, container: Modifier, modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var sorting by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            .height(56.dp).then(container).clip(RoundedCornerShape(50)).background(cs.surfaceContainerHigh).padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        menu()
        // tapping the pill opens the search page; the words typed there show here too
        Box(
            Modifier.weight(1f).fillMaxHeight().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Search", onClick = onSearch).padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (q.isEmpty()) Text(if (loading) "Loading…" else "Search $count notes", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, maxLines = 1)
            else Text(q, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (q.isNotEmpty()) androidx.compose.material3.IconButton({ onQ("") }) { Icon(Icons.Rounded.Close, "Clear") }
        else {
            androidx.compose.material3.IconButton(onLayout) { Icon(if (list) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda, if (list) "Grid view" else "List view") }
            Box {
                androidx.compose.material3.IconButton({ sorting = true }) { Icon(Icons.Rounded.SwapVert, "Sort") }
                GroupedMenu(sorting, { sorting = false }, listOf(MenuGroup("Sort by",
                    listOf("Newest first", "Oldest first", "Recently edited", "A to Z", "My order").mapIndexed { i, t ->
                        MenuEntry(t, { sorting = false; onSort(i) }, trailing = if (sort == i) Icons.Rounded.Check else null)
                    },
                )))
            }
        }
    }
}


/** Sits where the "from 7 days ago" tile does: a followed team has played, and this asks, once and quietly, what you made of it. */
@Composable
private fun MatchPrompt(m: com.b72.keep_canvas.data.Match, onWrite: () -> Unit, onSkip: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val whenText = when (m.daysAgo) { 0 -> "today"; 1 -> "yesterday"; else -> "${m.daysAgo} days ago" }
    Column(
        Modifier.fillMaxWidth().padding(bottom = 4.dp).clip(RoundedCornerShape(28.dp)).background(cs.tertiaryContainer).clickable(onClickLabel = "Write about this match", onClick = onWrite).padding(18.dp),
    ) {
        Text("${m.team.name.uppercase()} · ${whenText.uppercase()}", style = MaterialTheme.typography.labelSmall, color = cs.onTertiaryContainer.copy(alpha = .7f))
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(m.score, style = flexStyle(40.sp, wght = 800, rond = 30f, lh = 1f), color = cs.onTertiaryContainer)
            Spacer(Modifier.width(12.dp))
            Text(m.title, style = MaterialTheme.typography.titleSmall, color = cs.onTertiaryContainer, modifier = Modifier.weight(1f).padding(bottom = 4.dp), maxLines = 2)
        }
        Text("What did you make of it?", style = TextStyle(fontFamily = Serif, fontSize = 17.sp, fontStyle = FontStyle.Italic), color = cs.onTertiaryContainer, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.FilledTonalButton(onWrite) { Text("Write it down") }
            androidx.compose.material3.TextButton(onSkip) { Text("Not now", color = cs.onTertiaryContainer) }
        }
    }
}


/**
 * The expanded navigation rail. It slides in over the notes as a rounded panel with a scrim behind it; the page underneath keeps its place.
 * Settings opens as its own page over everything.
 */
@Composable
private fun RailLayout(
    open: Boolean, repo: Repo, onSwitchProfile: (String) -> Unit, onNewProfile: (String, Int, String) -> Unit, onDeleteProfile: (String) -> Unit, tab: Int, onTab: (Int) -> Unit, onSettings: (String) -> Unit,
    settings: Boolean, onCloseSettings: () -> Unit, settingsPage: @Composable () -> Unit, onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val w by androidx.compose.animation.core.animateDpAsState(
        if (open) 272.dp else 0.dp,
        androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.CubicBezierEasing(.05f, .7f, .1f, 1f)), label = "rail",
    )
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
            val full = maxWidth
            Box(Modifier.requiredWidth(full).fillMaxHeight()) { content() }
            // a scrim that fades in with the rail; tapping it closes the rail
            val scrim = (w / 272.dp).coerceIn(0f, 1f)
            if (scrim > 0f) Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = scrim }.background(Color.Black.copy(alpha = .4f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
            // the rail slides in from the left edge, over the page
            val railShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            Box(Modifier.requiredWidth(272.dp).fillMaxHeight().offset(x = w - 272.dp)) {
                Column(Modifier.requiredWidth(272.dp).fillMaxHeight().shadow(if (open) 12.dp else 0.dp, railShape).clip(railShape).background(cs.surfaceContainerLow).statusBarsPadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp).padding(bottom = 84.dp)) {
                    Text("B-72", style = flexStyle(32.sp, wght = 760, rond = 40f, lh = 1f), color = cs.onSurface, modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 16.dp))
                    ProfileSwitcher(repo, onSwitchProfile, onNewProfile, onDeleteProfile)
                    Spacer(Modifier.height(12.dp))
                    // what the old side menu held, one tap away: each opens straight onto its own sheet
                    for ((key, name, icon) in listOf(
                        Triple("stats", "Statistics", Icons.Rounded.Insights),
                        Triple("ai", "Assistant", Icons.Rounded.AutoAwesome),
                        Triple("backup", "Backup and import", Icons.Rounded.CloudUpload),
                        Triple("trash", "Archive and trash", Icons.Rounded.Archive),
                    )) Row(
                        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).clickable { onSettings(key) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, null, tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, maxLines = 1)
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).clickable { onSettings("settings") }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Settings, null, tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text("Settings", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
        AnimatedVisibility(settings, enter = fadeIn(tween(220)) + slideInHorizontally(tween(380, easing = androidx.compose.animation.core.CubicBezierEasing(.05f, .7f, .1f, 1f))) { it / 6 }, exit = fadeOut(tween(160))) {
            Box(Modifier.fillMaxSize()) {
                settingsPage()
                androidx.compose.material3.FilledTonalIconButton(onClick = onCloseSettings, modifier = Modifier.statusBarsPadding().padding(8.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            }
        }
    }
}
