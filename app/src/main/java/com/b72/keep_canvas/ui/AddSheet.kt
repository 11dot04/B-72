@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.b72.keep_canvas.data.Cand
import com.b72.keep_canvas.data.Images
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Repo
import com.b72.keep_canvas.data.newBlock
import com.b72.keep_canvas.data.searchBooks
import com.b72.keep_canvas.data.searchFilms
import com.b72.keep_canvas.data.searchTracks
import kotlinx.coroutines.launch

private class Opt(val id: String, val label: String, val icon: ImageVector)

/** Whether the clipboard holds a picture right now. */
private fun clipHasImage(ctx: android.content.Context): Boolean = runCatching {
    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
    cm.hasPrimaryClip() && cm.primaryClipDescription?.hasMimeType("image/*") == true
}.getOrDefault(false)

/** The pictures on the clipboard, as addresses the app may read. */
private fun clipImages(ctx: android.content.Context): List<android.net.Uri> = runCatching {
    val clip = ctx.getSystemService(android.content.ClipboardManager::class.java).primaryClip ?: return@runCatching emptyList<android.net.Uri>()
    (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
}.getOrDefault(emptyList())

private val OPTS = listOf(
    Opt("photo", "Photos", Icons.Rounded.AddPhotoAlternate), Opt("list", "Checklist", Icons.Rounded.Checklist),
    Opt("link", "Link", Icons.Rounded.Link), Opt("quote", "Quote", Icons.Rounded.FormatQuote),
    Opt("film", "Film & show", Icons.Rounded.Movie), Opt("book", "Book", Icons.Rounded.MenuBook),
    Opt("track", "Track", Icons.Rounded.MusicNote), Opt("recipe", "Recipe", Icons.Rounded.LocalDining),
    Opt("audio", "Audio", Icons.Rounded.Mic), Opt("scan", "Scan", Icons.Rounded.CameraAlt), Opt("draw", "Drawing", Icons.Rounded.Draw),
    Opt("text", "Note", Icons.Rounded.EditNote), Opt("clip", "Clipboard", Icons.Rounded.ContentPaste),
)

/**
 * The plus menu as a card, not a sheet. From the note page the toolbar grows into it (container transform); from the + button on a
 * list it grows out of the corner the button is in, over a scrim, and shrinks back the same way. Tapping outside, or back, closes it.
 */
@Composable
private fun AddCard(card: SharedCtx?, visible: Boolean, onClose: () -> Unit, content: @Composable () -> Unit) {
    androidx.activity.compose.BackHandler(onBack = onClose)
    val cs = MaterialTheme.colorScheme
    val none = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    var shown by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown = true }
    val p by androidx.compose.animation.core.animateFloatAsState(
        if (visible && shown) 1f else 0f,
        androidx.compose.animation.core.tween(if (visible) 380 else 220, easing = androidx.compose.animation.core.CubicBezierEasing(.05f, .7f, .1f, 1f)), label = "addcard",
    )
    Box(Modifier.fillMaxSize().background(cs.scrim.copy(alpha = .32f * (if (card != null) 1f else p))).clickable(interactionSource = none, indication = null, onClick = onClose)) {
        androidx.compose.material3.Surface(
            Modifier.align(Alignment.BottomCenter).padding(12.dp)
                .let { if (card != null) it.container(card, "add", 32.dp, full = false, reveal = true) else it.graphicsLayer {
                    scaleX = .55f + .45f * p; scaleY = .55f + .45f * p; alpha = p
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.9f, 1f)
                } }
                .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { },
            shape = RoundedCornerShape(32.dp), color = cs.surfaceContainerHigh,
        ) { content() }
    }
}

/** The plus menu of the note page: everything that can be added to a note, without leaving it. */
@Composable
fun AddSheet(repo: Repo, noteId: String, hasList: Boolean, initial: String? = null, card: SharedCtx? = null, onExpandDraw: ((DrawState) -> Unit)? = null, onDone: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    // the card plays its exit before it is really gone (when it is not a container that shrinks back into its toolbar)
    var closing by remember { mutableStateOf(false) }
    val onClose: () -> Unit = { if (card != null) onDone() else closing = true }
    androidx.compose.runtime.LaunchedEffect(closing) { if (closing) { kotlinx.coroutines.delay(240); onDone() } }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    // started from the + button it opens straight on what was asked for, so the first frame is that, not the list of everything
    var mode by remember { mutableStateOf<String?>(initial?.takeIf { it !in setOf("photo", "scan", "list") }) }
    val direct = initial == "photo" || initial == "scan"
    androidx.compose.runtime.LaunchedEffect(mode) { if (mode != null && mode != "audio") { kotlinx.coroutines.delay(160); runCatching { focus.requestFocus() } } }
    var text by remember { mutableStateOf("") }
    var text2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val kitHere = com.b72.keep_canvas.data.Kits.forProfile(repo.profileId)
    val drawing = remember { DrawState().also { it.useKit(kitHere) } }
    var text3 by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Cand>>(emptyList()) }
    var err by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) repo.addPhotos(noteId, uris)
        onClose()
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var shot by remember { mutableStateOf<android.net.Uri?>(null) }
    val cam = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) shot?.let { repo.addPhotos(noteId, listOf(it)) }
        onClose()
    }
    // an image copied from anywhere (a photo, a web page, a keyboard's clipboard) can be pasted in from here: the editor's own field cannot take images from a keyboard
    val hasClipImage = remember { clipHasImage(ctx) }
    fun go(id: String) {
        when (id) {
            "scan" -> {
                val dir = java.io.File(ctx.cacheDir, "scans").apply { mkdirs() }
                val u = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", java.io.File(dir, "s${System.nanoTime()}.jpg"))
                shot = u
                cam.launch(u)
            }
            "photo" -> pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            "clip" -> { repo.addPhotos(noteId, clipImages(ctx)); onClose() }
            "list" -> {
                if (!hasList) repo.appendBlock(noteId, newBlock(Kind.Checklist, "in_c${System.nanoTime()}", title = "List", items = listOf("")))
                onClose()
            }
            else -> { mode = id; text = ""; text2 = ""; results = emptyList(); err = "" }
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { initial?.let { go(it) } }
    if (!direct) AddCard(card, !closing, onClose) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(top = 26.dp, bottom = 20.dp)) {
            if (mode == null) {
                Text("Add to this note", style = flexStyle(androidx.compose.ui.unit.TextUnit(26f, androidx.compose.ui.unit.TextUnitType.Sp), wght = 720, rond = 40f))
                LazyVerticalGrid(GridCells.Fixed(4), Modifier.padding(top = 16.dp).height(300.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // a profile made for something puts what that use reaches for first; the rest keep their usual order
                    val kit = com.b72.keep_canvas.data.Kits.forProfile(repo.profileId)
                    items(OPTS.filter { if (it.id == "clip") initial == null && hasClipImage else initial != null || it.id in setOf("photo", "scan", "list", "quote", "audio", "draw") }
                        .sortedBy { o -> kit?.add?.indexOf(o.id)?.takeIf { it >= 0 } ?: 99 }) { o ->
                        Column(
                            Modifier.clip(RoundedCornerShape(22.dp)).background(cs.secondaryContainer).clickable(onClickLabel = o.label) { go(o.id) }.padding(vertical = 16.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(o.icon, null, tint = cs.onSecondaryContainer)
                            Text(o.label, style = MaterialTheme.typography.labelMedium, color = cs.onSecondaryContainer, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            } else {
                val m = mode!!
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (initial != null) onClose() else mode = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    Text(OPTS.first { it.id == m }.label, style = MaterialTheme.typography.titleLarge)
                    // the drawing opens on a full screen, with pan and zoom, and what is drawn so far goes with it
                    if (m == "draw" && onExpandDraw != null) {
                        Spacer(Modifier.weight(1f))
                        IconButton({ onExpandDraw(drawing) }) { Icon(Icons.Rounded.OpenInFull, "Open full screen") }
                    }
                }
                when (m) {
                    "audio" -> VoicePane(repo, noteId, onClose)
                    "draw" -> DrawPane(repo, noteId, drawing, onClose)
                    "text" -> {
                        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus), label = { Text("Title") }, singleLine = true)
                        OutlinedTextField(text2, { text2 = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Note") }, minLines = 4, maxLines = 10)
                        Button({
                            if (text.isNotBlank()) repo.setTitle(noteId, text.trim())
                            if (text2.isNotBlank()) repo.appendText(noteId, text2.trim())
                            onClose()
                        }, Modifier.padding(top = 12.dp)) { Text("Keep") }
                    }
                    "quote" -> {
                        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus), label = { Text("The quote") }, minLines = 2)
                        OutlinedTextField(text2, { text2 = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Who said it") }, singleLine = true)
                        // a notebook of quotes keeps where each one came from: a book and page, or a link
                        val sourced = kitHere?.id == "commonplace" || kitHere?.id == "reading"
                        if (sourced) OutlinedTextField(text3, { text3 = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Source: book and page, or a link") }, singleLine = true)
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({
                                if (text.isNotBlank()) {
                                    val src = text3.trim()
                                    val isLink = src.startsWith("http")
                                    val from = listOf(text2.trim(), if (isLink) "" else src).filter { it.isNotEmpty() }.joinToString(" · ")
                                    repo.appendBlock(noteId, newBlock(Kind.Quote, "q${System.nanoTime()}", title = from, body = text.trim()))
                                    if (isLink) repo.appendLink(noteId, src)
                                    if (sourced) repo.addTag(noteId, "quote")
                                    onClose()
                                }
                            }) { Text("Add quote") }
                            if (sourced) androidx.compose.material3.TextButton({
                                val clip = ctx.getSystemService(android.content.ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
                                if (clip.isNotBlank()) text = clip.trim()
                            }) { Text("Paste") }
                        }
                    }
                    "link", "recipe" -> {
                        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus), label = { Text(if (m == "link") "Web address" else "Address of a recipe page") }, singleLine = true)
                        if (err.isNotEmpty()) Text(err, color = cs.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                        Button({
                            val u = text.trim().let { if (it.startsWith("http")) it else "https://$it" }
                            if (text.isBlank()) return@Button
                            if (m == "link") { repo.appendLink(noteId, u); onClose() }
                            else scope.launch { busy = true; val ok = repo.appendRecipe(noteId, u); busy = false; if (ok) onClose() else err = "No recipe found on that page. Add it as a link instead." }
                        }, Modifier.padding(top = 12.dp), enabled = !busy) { Text(if (busy) "Reading…" else "Add") }
                        if (m == "link") {
                            // links already saved in any note are the Library's links too, so one can be added here without typing it again
                            val here = repo.loaded?.library?.notes?.firstOrNull { it.id == noteId }?.blocks?.filter { it.kind == Kind.Link }?.map { it.body.trim() }.orEmpty().toSet()
                            val saved = remember { repo.loaded?.library?.notes.orEmpty().asReversed().flatMap { n -> n.blocks.filter { it.kind == Kind.Link && it.body.isNotBlank() } }.distinctBy { it.body.trim() }.take(40) }
                                .filter { it.body.trim() !in here }
                            if (saved.isNotEmpty()) {
                                Text("From your Library", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                                Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                                    for (b in saved) Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { repo.appendBlock(noteId, b.copy(id = "l${System.nanoTime()}")); onClose() }.padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SiteBadge(b, cs.secondaryContainer, cs.onSecondaryContainer, 32.dp)
                                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                            Text(b.title.ifBlank { linkHost(b) }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                            Text(linkHost(b), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        OutlinedTextField(
                            text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus), singleLine = true,
                            label = { Text(if (m == "film") "Search films and shows" else "Search ${OPTS.first { it.id == m }.label.lowercase()}s") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = {
                                scope.launch { busy = true; results = when (m) { "film" -> com.b72.keep_canvas.data.searchFilmsAndShows(text); "book" -> searchBooks(text); else -> searchTracks(text) }; busy = false; if (results.isEmpty()) err = "Nothing found" else err = "" }
                            }),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        )
                        if (busy) LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).padding(12.dp).size(40.dp))
                        if (err.isNotEmpty()) Text(err, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        LazyColumn(Modifier.height(320.dp)) {
                            items(results, key = { it.title + it.sub }) { c ->
                                val img by produceState<ImageBitmap?>(null, c.image) { value = c.image?.let { Images.load(it, 200) } }
                                Row(
                                    Modifier.fillMaxWidth().clickable(onClickLabel = "Add") {
                                        val kind = when (m) { "film" -> Kind.Film; "book" -> Kind.Book; else -> Kind.Track }
                                        repo.addCand(noteId, kind, c); onClose()
                                    }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh)) {
                                        img?.let { Image(it, null, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Crop) }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                        Text(c.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
