@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.scaleOut
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Repo
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
fun App(share: com.b72.keep_canvas.data.Share? = null, onShareHandled: () -> Unit = {}, start: com.b72.keep_canvas.data.Launch? = null, onLaunchHandled: () -> Unit = {}) {
    val ctx = LocalContext.current
    UiPrefs.init(ctx); Rf.init(ctx); CodeFace.init(ctx); TitleFaces.init(ctx)
    val scope = rememberCoroutineScope()
    val repo = remember { Repo.get(ctx) }
    LaunchedEffect(Unit) { com.b72.keep_canvas.data.Assistant.refresh(ctx.applicationContext); repo.init() }
    AutoUpdateCheck()
    val loaded = repo.loaded
    // photos that have not been read yet are read once, in the background, so search can find their text
    val unread = loaded?.library?.notes?.sumOf { n -> n.blocks.count { com.b72.keep_canvas.data.needsWork(it) } } ?: 0
    LaunchedEffect(unread) { if (unread > 0) repo.prepare() }
    // what to offer straight away on a new note (a photo picker, a quote box…)
    var addFirst by remember { mutableStateOf<String?>(null) }
    // where we are, as Navigation 3 keeps it: the tabs, perhaps a canvas, then the note pages one on another
    val stack = rememberSaveable(saver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<Screen>, String>(
        save = { list -> list.map { it.encode() } },
        restore = { saved -> androidx.compose.runtime.mutableStateListOf<Screen>().apply { addAll(saved.map(::screenOf)) } },
    )) { androidx.compose.runtime.mutableStateListOf<Screen>(Screen.Root) }
    // 0 notes, 1 canvas, 2 library, 3 artifacts: the top-level places in the floating bar
    var tab by UiPrefs.tab
    androidx.compose.runtime.LaunchedEffect(tab) { if (tab != 2) LibraryPos.reset() }
    // a note just started from the + menu opens on its page with the cursor in it
    var draft by remember { mutableStateOf<String?>(null) }
    // whatever leaves the stack, by whichever route: a note left blank is discarded
    fun tidy(gone: List<Screen>) {
        gone.filterIsInstance<Screen.Page>().forEach { page ->
            // in the same frame as the page leaves, so none of its related cards can fly off to a tile on the list underneath
            Opening.related.remove(page.id)
            repo.discardIfEmpty(page.id)
            if (com.b72.keep_canvas.data.Cloud.readMode(ctx) == 1) repo.readNow(page.id)
            if (draft == page.id) draft = null
        }
    }
    fun back() = tidy(stack.pop())
    fun closeAll() = tidy(stack.toRoot())
    fun show(id: String) = tidy(stack.openNote(id))
    fun canvas(tag: String) = tidy(stack.openCanvas(tag))
    // a note started from a + button is not opened: it is a card holding only what was asked for, and when it is kept it lands in the list as a tile
    var cardFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun begin(kind: Kind, tag: String?) {
        if (kind == Kind.Checklist) { val id = repo.newDraft(kind, tag, starter = true); draft = id; show(id) }
        else { val id = repo.newDraft(Kind.Text, tag, starter = kind == Kind.Text); draft = id; show(id); addFirst = when (kind) { Kind.Photo -> "photo"; Kind.Quote -> "quote"; Kind.Link -> "link"; Kind.Film -> "film"; Kind.Book -> "book"; Kind.Track -> "track"; Kind.Recipe -> "recipe"; Kind.Audio -> "audio"; Kind.Drawing -> "draw"; else -> null } }
    }
    // something shared from another app opens a new note, ready to save
    LaunchedEffect(share, loaded != null) {
        if (share != null && loaded != null) { scope.launch { val id = repo.addShare(share); tidy(stack.openOnly(id)) }; onShareHandled() }
    }
    // a launcher shortcut starts a new note of one kind; a reminder notification opens its note
    LaunchedEffect(start) {
        if (start != null) {
            // a reminder for a note in another profile brings that profile up first
            start.openId?.let { id -> repo.awaitLoaded(); repo.profileOf(id)?.takeIf { it != repo.profileId }?.let { repo.switchProfile(it) }; tidy(stack.openOnly(id)) }
            start.newKind?.let { begin(it, null) }
            start.tab?.let { tab = it; closeAll() }
            onLaunchHandled()
        }
    }
    // another profile: whatever was open belongs to the one being left
    fun switchTo(id: String) { scope.launch { closeAll(); tab = 0; repo.switchProfile(id) } }
    val grid = rememberLazyStaggeredGridState()
    val snack = remember { androidx.compose.material3.SnackbarHostState() }
    val fx = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    // anything but the tabs is showing
    val away = stack.size > 1
    androidx.compose.runtime.LaunchedEffect(away) { if (!away) Opening.clear() }
    // said once, after the notes have been moved (or could not be)
    LaunchedEffect(loaded != null) {
        if (loaded != null) com.b72.keep_canvas.data.Store.takeNotice(ctx)?.let { android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_LONG).show() }
    }

    val notesNow by androidx.compose.runtime.rememberUpdatedState(loaded?.library?.notes.orEmpty())
    WarmText(notesNow)
    Redraws("app")
    InsightsOverlay()
    androidx.compose.runtime.LaunchedEffect(Unit) { Opening.warm = { wid -> notesNow.firstOrNull { it.id == wid }?.let { Warm.note(it) } } }
    androidx.compose.runtime.SideEffect { Opening.paging = away }
    Surface(color = MaterialTheme.colorScheme.surface) {
      Box(Modifier.fillMaxSize()) {
        SharedTransitionLayout {
            val st = this
            NavDisplay(
                backStack = stack,
                modifier = Modifier.fillMaxSize(),
                onBack = { back() },
                // a note grows out of the card that opened it (container transform): the screen it leaves is held in place underneath, and the new one fades in over it
                transitionSpec = { fadeIn(fx) togetherWith ExitTransition.KeepUntilTransitionsFinished },
                // going back, what is underneath is already there; the page's frame fades off it while its card flies home
                popTransitionSpec = { EnterTransition.None togetherWith fadeOut(tween(150, delayMillis = 30)) },
                // while the back gesture is held, the same, driven by the finger
                predictivePopTransitionSpec = { _ -> EnterTransition.None togetherWith (fadeOut() + scaleOut(targetScale = .9f)) },
                entryProvider = { screen ->
                    NavEntry(screen) {
                        val av = LocalNavAnimatedContentScope.current
                        val shared = SharedCtx(st, av)
                        // read here, not outside: an entry is kept while it is on the stack
                        val loaded = repo.loaded
                        // a screen on its way out is still drawn (its card flies home) but must take no touches: its layout reports no size, so a tap
                        // lands on what is underneath at once, and not on a page that is already leaving
                        // (Never the tabs: they leave while a page opens, and must stay full size under it. At zero size the list was dropped at once
                        // and the page grew out of a black screen.)
                        // A zero size alone is not enough: Compose still hit-tests the children of a node that has no pointer handling of its own, however small it is,
                        // so the leaving page kept catching taps until its card had finished flying home. A clipping layer on that zero-size node is what makes
                        // the hit test stop there (a point outside a clip is never tested against what is inside it); what is drawn in the overlay still flies.
                        val gone = screen !is Screen.Root && av.transition.targetState == androidx.compose.animation.EnterExitState.PostExit
                        Box(Modifier.then(if (gone) Modifier.clip(androidx.compose.ui.graphics.RectangleShape) else Modifier).layout { m, c -> val p = m.measure(c); layout(if (gone) 0 else p.width, if (gone) 0 else p.height) { p.place(0, 0) } }) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalShared provides shared) {
                            when (screen) {
                                is Screen.Page -> {
                                    val note = loaded?.library?.notes?.firstOrNull { it.id == screen.id }
                                    val leaving = av.transition.targetState == androidx.compose.animation.EnterExitState.PostExit
                                    // the related card this page was left by stays a container until back has landed in it, then stops being one.
                                    // (Keyed on having landed, so the tap that claims a card on a page already at rest does not undo itself.)
                                    val landed = stack.lastOrNull() == screen && !av.transition.isRunning && av.transition.currentState == androidx.compose.animation.EnterExitState.Visible
                                    LaunchedEffect(landed) {
                                        if (landed && screen.id in Opening.related) { kotlinx.coroutines.delay(500); Opening.related.remove(screen.id) }
                                    }
                                    // a note that is no longer there (restored state, another profile) does not leave a blank page behind
                                    LaunchedEffect(loaded != null && note == null) {
                                        if (loaded != null && note == null) { kotlinx.coroutines.delay(600); stack.remove(screen) }
                                    }
                                    val relatedOf by androidx.compose.runtime.produceState(emptyList<com.b72.keep_canvas.data.Note>(), note?.id, loaded?.library?.notes?.size) {
                                        value = note?.let { repo.related(it.id) }.orEmpty()
                                    }
                                    // a page on its way out has inert photos: a tap landing on one while it shrinks back goes through to the note's card underneath
                                    if (note != null) androidx.compose.runtime.CompositionLocalProvider(LocalPhotosLive provides !leaving) { NotePage(note, shared, onBack = { back() }, autoFocus = draft == note.id,
                                        onStar = { repo.toggleStar(note.id) }, onTitle = { repo.setTitle(note.id, it) },
                                        onRich = { b, t, sp, ind -> repo.setRich(note.id, b, t, sp, ind) }, onItems = { b, l -> repo.setItems(note.id, b, l) }, onEdit = {},
                                        repo = repo, addFirst = if (addFirst != null && draft == note.id) addFirst else null, onAddFirstDone = { addFirst = null },
                                        onLayout = { l -> repo.upsert(note.copy(layout = l)) }, onTag = { canvas(it) },
                                        onDelete = {
                                            repo.delete(note.id)
                                            stack.remove(screen)
                                            scope.launch {
                                                val r = snack.showSnackbar("Note deleted", actionLabel = "Undo", withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Long)
                                                if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) repo.restore(note.id)
                                            }
                                        },
                                        onToggle = { b, i -> repo.toggleItem(note.id, b, i) },
                                        onSetData = { b, k, v -> repo.setData(note.id, b, k, kotlinx.serialization.json.JsonPrimitive(v)) },
                                        related = relatedOf,
                                        allNotes = loaded?.library?.notes.orEmpty(),
                                        onSmart = { on ->
                                            repo.setSmart(note.id, on)
                                            if (on && !com.b72.keep_canvas.data.Assistant.installed) android.widget.Toast.makeText(ctx, "Smart layout is on. Install the assistant for deeper extraction.", android.widget.Toast.LENGTH_LONG).show()
                                        },
                                        onAppend = { repo.appendText(note.id, it) },
                                        onInsert = { label, lines -> repo.appendSection(note.id, label, lines) },
                                        onAddTag = { t -> repo.upsert(note.copy(tags = (note.tags + t).distinct())) },
                                        onRemoveTag = { t -> repo.upsert(note.copy(tags = note.tags - t)) },
                                        onOpenNote = { show(it) },
                                        // going from one note to another: the page being left drops its bar at once, so two bars are never on screen over each other
                                        hideBar = leaving && stack.lastOrNull().let { it is Screen.Page && it != screen },
                                        onColor = { c -> repo.upsert(note.copy(color = c)) },
                                        onRemind = { at ->
                                            repo.upsert(note.copy(remind = at))
                                            if (at > 0) { com.b72.keep_canvas.data.Reminders.schedule(ctx.applicationContext, note.id, note.title, at); com.b72.keep_canvas.data.Reminders.askExactOnce(ctx) }
                                            else com.b72.keep_canvas.data.Reminders.cancel(ctx.applicationContext, note.id)
                                        },
                                    ) }
                                }
                                is Screen.Canvas -> BoardScreen(
                                    repo, loaded, screen.tag,
                                    onBack = { back() }, onOpen = { show(it) },
                                    onAdd = { begin(Kind.Text, screen.tag) },
                                    onStickers = { closeAll(); tab = 3 },
                                )
                                Screen.Root -> {
                                    BackHandler(tab != 0 && stack.size == 1) { tab = 0 }
                                    AnimatedContent(
                                        targetState = tab,
                                        // Material's fade through: what leaves is gone first, then what arrives fades in and settles up from a touch smaller, so two tabs are never on screen together
                                        transitionSpec = {
                                            (fadeIn(tween(210, delayMillis = 90, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) +
                                                androidx.compose.animation.scaleIn(tween(300, delayMillis = 90, easing = androidx.compose.animation.core.LinearOutSlowInEasing), initialScale = .94f)) togetherWith
                                                fadeOut(tween(90, easing = androidx.compose.animation.core.FastOutLinearInEasing))
                                        },
                                        label = "tabs",
                                    ) { t -> when (t) {
                                        1 -> CanvasHub(loaded, onRename = { a, b -> repo.renameTag(a, b) }) { canvas(it) }
                                        2 -> LibraryScreen(loaded, { show(it) }, onAdd = { begin(it, null) })
                                        4 -> ShotsScreen()
                                        3 -> StickersScreen(repo, loaded, onBack = { tab = 0 }, onCanvas = { canvas(it) })
                                        else -> androidx.compose.runtime.key(repo.profileId) { HomeScreen(repo, loaded, grid, shared,
                                            onSwitchProfile = { switchTo(it) }, onNewProfile = { n, h, k -> scope.launch { closeAll(); tab = 0; repo.addProfile(n, h, k) } }, onDeleteProfile = { scope.launch { closeAll(); repo.removeProfile(it) } }, onOpen = { show(it) }, onAdd = { begin(it, null) }, onTag = { canvas(it) }, tab = tab, onTab = { tab = it },
                                            onMatch = { title, tag -> val id = repo.newDraft(Kind.Text, tag); repo.setTitle(id, title); draft = id; show(id) }) }
                                    } }
                                }
                            }
                        }
                        }
                    }
                },
            )
        }
        cardFor?.let { (cid, ckind) -> AddSheet(repo, cid, hasList = false, initial = ckind) { cardFor = null; repo.discardIfEmpty(cid) } }
        // the nav floats over a soft darkening so it reads against anything scrolling under it
        AnimatedVisibility(
            visible = !away && !Opening.sub,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(fx), exit = fadeOut(fx),
        ) {
            Box(
                Modifier.fillMaxWidth().height(150.dp).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, MaterialTheme.colorScheme.scrim.copy(alpha = .34f))),
                ),
            )
        }
        // a soft surface-coloured veil under the status bar, so the clock and battery stay readable over whatever scrolls beneath
        AnimatedVisibility(
            visible = !away,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(fx), exit = fadeOut(fx),
        ) {
            Box(
                Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 14.dp).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(0f to MaterialTheme.colorScheme.surface.copy(alpha = .88f), .6f to MaterialTheme.colorScheme.surface.copy(alpha = .5f), 1f to androidx.compose.ui.graphics.Color.Transparent),
                ),
            )
        }
        // the floating bar belongs to the three top-level places only
        AnimatedVisibility(
            visible = !away && !Opening.sub,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(fx),
            exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeOut(fx),
        ) { FloatingNav(tab, { tab = it }, Modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) }
        androidx.compose.material3.SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp))
      }
    }
}
