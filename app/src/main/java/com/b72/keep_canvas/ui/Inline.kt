@file:OptIn(ExperimentalFoundationApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.drawText
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Saves [value] [ms] after the last keystroke, and straight away when the field leaves the screen. */
@Composable
private fun SaveSoon(value: String, saved: String, ms: Long = 700, onSave: (String) -> Unit) {
    val latest by rememberUpdatedState(value)
    val savedNow by rememberUpdatedState(saved)
    val cb by rememberUpdatedState(onSave)
    LaunchedEffect(value) { if (value != saved) { delay(ms); cb(value) } }
    DisposableEffect(Unit) { onDispose { if (latest != savedNow) cb(latest) } }
}

/** The title as a field: big, in the page's colours. Leaves edit mode when it loses focus with something in it. */
@Composable
fun InlineTitle(initial: String, placeholder: String, pal: NotePalette, focus: Boolean, onDone: () -> Unit, onChange: (String) -> Unit) {
    var tv by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    val fr = remember { FocusRequester() }
    var had by remember { mutableStateOf(false) }
    SaveSoon(tv.text, initial, onSave = onChange)
    LaunchedEffect(Unit) { if (focus) runCatching { fr.requestFocus() } }
    val style = flexStyle(40.sp, wght = 700, rond = 40f, lh = 1.05f).copy(color = pal.fg)
    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        if (tv.text.isEmpty()) Text(placeholder, style = style, color = pal.fg.copy(alpha = .35f), maxLines = 2)
        BasicTextField(
            tv, { tv = it }, Modifier.fillMaxWidth().focusRequester(fr).onFocusChanged { if (it.isFocused) had = true else if (had && tv.text.isNotEmpty()) onDone() },
            textStyle = style, cursorBrush = SolidColor(pal.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
    }
}

/** Where a picture goes when something other than the picker sends one into a field (a keyboard, a drag). The note page sets it to "add it to this note". */
val LocalImageReceiver = androidx.compose.runtime.compositionLocalOf<(List<android.net.Uri>) -> Unit> { { } }

/** A block of words edited in place, with formatting. With links in it, it reads as live text until you tap it. */
@Composable
fun InlineBody(
    body: String, spans: String, indent: Boolean, placeholder: String, pal: NotePalette, linked: AnnotatedString, focus: Boolean,
    onRich: (RichState?) -> Unit, serif: Boolean = false, numbered: Boolean = false, compact: Boolean = false, onCaret: (androidx.compose.ui.geometry.Rect) -> Unit = {}, helper: AtHelper? = null, finds: List<com.b72.keep_canvas.data.EntHit> = emptyList(), onChange: (text: String, spans: String, indent: Boolean) -> Unit,
) {
    val st = remember { RichState(body, parseSpans(spans), indent) }
    Redraws("text")
    st.onLine = helper?.let { h -> { line: String -> h.submit(st, line) } }
    st.onTyping = helper?.let { h -> { line: String -> h.typing(st, line) } }
    var fieldAt by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    var focused by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    val links = remember(linked) { linked.getLinkAnnotations(0, linked.length).isNotEmpty() }
    var editing by remember { mutableStateOf(!links) }
    var hadFocus by remember { mutableStateOf(false) }
    // finds arrive a moment after the note opens: if nobody is typing here, show them as live text straight away
    var wasLinked by remember { mutableStateOf(links) }
    LaunchedEffect(links) { if (links && !wasLinked && !focused && body.isNotEmpty()) editing = false; if (!links) editing = true; wasLinked = links }
    val sig = st.tv.text + "\u0001" + spansToString(st.spans) + "\u0001" + st.indentOn
    val saved = body + "\u0001" + spans + "\u0001" + indent
    val latest by rememberUpdatedState(st)
    val cb by rememberUpdatedState(onChange)
    // what this field last handed to the note: a change that is not that came from outside (undo, redo, an idea appended) and is taken in
    // even while the cursor is here; without this the field kept its own text and wrote it back over the undo
    val pushedText = remember { arrayOf(body) }
    val pushedSpans = remember { arrayOf(spans) }
    fun push() {
        pushedText[0] = latest.tv.text; pushedSpans[0] = spansToString(latest.spans)
        cb(latest.tv.text, spansToString(latest.spans), latest.indentOn)
    }
    LaunchedEffect(sig) { if (sig != saved) { delay(700); push() } }
    DisposableEffect(Unit) { onDispose { if (latest.tv.text + "\u0001" + spansToString(latest.spans) + "\u0001" + latest.indentOn != saved) push() } }
    LaunchedEffect(body, spans, indent) {
        val outside = body != pushedText[0] || spans != pushedSpans[0]
        val differs = st.tv.text != body || spansToString(st.spans) != spans
        if (differs && (outside || !focused)) {
            val at = if (focused) st.tv.selection.start.coerceAtMost(body.length) else body.length
            st.tv = TextFieldValue(body, TextRange(at)); st.spans = parseSpans(spans); st.indentOn = indent
            pushedText[0] = body; pushedSpans[0] = spans
        }
    }
    LaunchedEffect(Unit) { if (focus) runCatching { fr.requestFocus() } }
    LaunchedEffect(editing) { if (editing && links && !focused) runCatching { fr.requestFocus() } }
    val ctxHand = androidx.compose.ui.platform.LocalContext.current
    remember { journalFamily(ctxHand) }
    val base = (if (compact) androidx.compose.ui.text.TextStyle(fontFamily = if (serif) Serif else LocalJournalFont.current ?: MaterialTheme.typography.bodyLarge.fontFamily, fontSize = 15.sp, lineHeight = 22.sp) else if (serif) androidx.compose.ui.text.TextStyle(fontFamily = Serif, fontSize = 19.sp, lineHeight = 29.sp) else MaterialTheme.typography.bodyLarge.copy(fontFamily = LocalJournalFont.current ?: MaterialTheme.typography.bodyLarge.fontFamily, fontSize = 18.sp, lineHeight = 26.sp)).copy(color = pal.fg)
    val tm = androidx.compose.ui.text.rememberTextMeasurer()
    var lay by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val style = if (st.indentOn) base.copy(textIndent = androidx.compose.ui.text.style.TextIndent(firstLine = 28.sp)) else base
    val findsNow by rememberUpdatedState(finds)
    val markNow by rememberUpdatedState(findMark(pal.primary))
    val vt = remember(st) {
        val rich = richOutput(st, 18f)
        androidx.compose.foundation.text.input.OutputTransformation {
            with(rich) { transformOutput() }
            for ((r, _) in findRanges(asCharSequence().toString(), findsNow)) addStyle(markNow, r.first, r.last + 1)
        }
    }
    val receiveImages = LocalImageReceiver.current
    // where the caret is on screen after each layout, so the page can keep it clear of the keyboard strip (the page does the scrolling, once, itself)
    val caretCb by rememberUpdatedState(onCaret)
    LaunchedEffect(lay) {
        val l = lay ?: return@LaunchedEffect
        val c = fieldAt ?: return@LaunchedEffect
        if (!focused || !c.isAttached || !st.tv.selection.collapsed) return@LaunchedEffect
        runCatching {
            val r = l.getCursorRect(st.tv.selection.start.coerceIn(0, l.layoutInput.text.length))
            caretCb(androidx.compose.ui.geometry.Rect(c.localToRoot(r.topLeft), r.size))
        }
    }
    val pill = MaterialTheme.colorScheme.tertiary.copy(alpha = .26f)
    val redactF = remember { if (USE_REDACTED) resFamily(ctxHand, "redactedscript") ?: resFamily(ctxHand, "redactedscriptbold") else null }
    val strikeInk = MaterialTheme.colorScheme.tertiary
    Box(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 12.dp).then(
            if (!numbered) Modifier else Modifier.drawBehind {
                val l = lay ?: return@drawBehind
                for (i in 4 until l.lineCount step 5) drawText(tm, "${i + 1}", Offset(0f, l.getLineTop(i)), style = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = pal.fg.copy(alpha = .45f), fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace))
            }.padding(start = 32.dp),
        ).drawBehind {
            // a code block, or a note, is one rounded panel behind its lines, a little wider than the text, not a stripe behind each line
            val l = lay ?: return@drawBehind
            val len = l.layoutInput.text.length
            if (len == 0) return@drawBehind
            fun runsOf(code: String): List<IntArray> {
                var from = -1; var to = -1
                val runs = ArrayList<IntArray>()
                for (sp in st.spans.filter { it.c == code }.sortedBy { it.s }) {
                    val fl = l.getLineForOffset(sp.s.coerceIn(0, len)); val ll = l.getLineForOffset((sp.e - 1).coerceIn(sp.s.coerceIn(0, len), len))
                    if (from >= 0 && fl <= to + 1) to = maxOf(to, ll) else { if (from >= 0) runs += intArrayOf(from, to); from = fl; to = ll }
                }
                if (from >= 0) runs += intArrayOf(from, to)
                return runs
            }
            val padX = 10.dp.toPx(); val padY = 5.dp.toPx()
            for ((code, tint) in listOf("pk" to pal.fg.copy(alpha = .09f), "pn" to Color(0x2EFFB300))) for (r in runsOf(code)) {
                val top = l.getLineTop(r[0]) - padY; val bottom = l.getLineBottom(r[1]) + padY
                drawRoundRect(tint, Offset(-padX, top), androidx.compose.ui.geometry.Size(size.width + padX * 2, bottom - top), androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()))
            }
            // a quote has a rule down its left side
            for (r in runsOf("pq")) {
                val top = l.getLineTop(r[0]) + 3.dp.toPx(); val bottom = l.getLineBottom(r[1]) - 3.dp.toPx()
                drawRoundRect(pal.fg.copy(alpha = .3f), Offset(2.dp.toPx(), top), androidx.compose.ui.geometry.Size(3.dp.toPx(), (bottom - top).coerceAtLeast(0f)), androidx.compose.ui.geometry.CornerRadius(1.5f.dp.toPx()))
            }
            // inline code: a round pill in the tertiary colour behind each stretch, per line it wraps onto, as tall as the letters and not as tall as the line
            for (sp in st.spans.filter { it.c == "cd" }) {
                val a0 = sp.s.coerceIn(0, len); val b0 = sp.e.coerceIn(a0, len)
                if (b0 <= a0) continue
                var i = a0
                while (i < b0) {
                    val line = l.getLineForOffset(i)
                    val lineEnd = minOf(b0, l.getLineEnd(line, visibleEnd = true).coerceAtLeast(i + 1))
                    val left = l.getBoundingBox(i).left; val right = l.getBoundingBox(lineEnd - 1).right
                    val lt = l.getLineTop(line); val lb = l.getLineBottom(line); val gap = (lb - lt) * .1f
                    if (right > left) drawRoundRect(pill, Offset(left - 5.dp.toPx(), lt + gap), androidx.compose.ui.geometry.Size(right - left + 10.dp.toPx(), lb - lt - gap * 2), androidx.compose.ui.geometry.CornerRadius((lb - lt - gap * 2) / 2f))
                    i = lineEnd
                }
            }
            // a label line (small caps) gets a hairline from the end of its words to the right edge
            for (sp in st.spans.filter { it.c == "pl" }) {
                val line = l.getLineForOffset(sp.s.coerceIn(0, len))
                val y = (l.getLineTop(line) + l.getLineBottom(line)) / 2f
                val x = l.getLineRight(line) + 12.dp.toPx()
                if (x < size.width) drawLine(pal.fg.copy(alpha = .22f), Offset(x, y), Offset(size.width, y), 1.dp.toPx())
            }
        }.drawWithContent {
            drawContent()
            // struck-through words: Redacted Script scribbled over them, in full strength
            val l = lay
            if (l != null && redactF != null && st.spans.any { it.c == "s" }) redactRuns(l, st.spans, tm, style, redactF, strikeInk)
        },
    ) {
        if (!editing && links && st.tv.text.isNotEmpty()) {
            val shown = remember(linked, st.spans) {
                if (linked.text != st.tv.text) linked else androidx.compose.ui.text.buildAnnotatedString {
                    append(linked)
                    applyFormats(this, linked.text, st.spans, 18f)
                }
            }
            Text(shown, style = style, onTextLayout = { lay = it }, modifier = Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { editing = true })
        } else {
            if (st.tv.text.isEmpty()) Text(placeholder, style = style, color = pal.fg.copy(alpha = .4f))
            BasicTextField(
                st.fieldState,
                Modifier.fillMaxWidth().contentReceiver(object : ReceiveContentListener {
                    // a picture sent in by the keyboard (its clipboard, stickers, GIFs) or dropped on the field becomes a photo in the note
                    override fun onReceive(transferableContent: TransferableContent): TransferableContent? {
                        if (!transferableContent.hasMediaType(MediaType.Image)) return transferableContent
                        val got = ArrayList<android.net.Uri>()
                        val rest = transferableContent.consume { item -> val u = item.uri; if (u != null) { got += u; true } else false }
                        if (got.isNotEmpty()) receiveImages(got)
                        return rest
                    }
                }).focusRequester(fr).onGloballyPositioned { fieldAt = it }.onPreviewKeyEvent { e ->
                    // a hardware keyboard: Ctrl+B, I, U, Shift+X for strike, E for code, Tab / Shift+Tab to indent
                    if (e.type != KeyEventType.KeyDown) false
                    else if (e.isCtrlPressed) when (e.key) {
                        Key.B -> { st.toggle("b"); true }
                        Key.I -> { st.toggle("i"); true }
                        Key.U -> { st.toggle("u"); true }
                        Key.E -> { st.toggle("cd"); true }
                        Key.X -> if (e.isShiftPressed) { st.toggle("s"); true } else false
                        Key.H -> { st.toggle("hl"); true }
                        else -> false
                    } else if (e.key == Key.Tab) { st.indentBy(if (e.isShiftPressed) -1 else 1); true } else false
                }.onFocusChanged {
                    focused = it.isFocused
                    // the first report is "not focused yet", before the field has asked for focus: only a focus that is lost afterwards ends editing
                    if (it.isFocused) { hadFocus = true; onRich(st) } else { onRich(null); if (links && hadFocus) { editing = false; hadFocus = false } }
                },
                inputTransformation = st.input, outputTransformation = vt,
                textStyle = style, cursorBrush = SolidColor(pal.primary), onTextLayout = { get -> lay = get() },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
    }
}

/** A checklist edited in place: tick a row, type in it, Enter adds the next, Backspace on an empty row removes it. */
@Composable
fun InlineChecklist(items0: List<String>, pal: NotePalette, focus: Boolean, seed: Int = 0, onItems: (List<String>) -> Unit) {
    val items = remember { mutableStateListOf<String>().also { it.addAll(items0.ifEmpty { listOf("") }) } }
    val saved = remember(items0) { items0.joinToString("\n") }
    val now = items.filter { it.isNotBlank() }.joinToString("\n")
    val pushed = remember { arrayOf(items0.joinToString("\n")) }
    SaveSoon(now, saved, ms = 500) { pushed[0] = items.filter { it.isNotBlank() }.joinToString("\n"); onItems(items.toList()) }
    // undo and redo hand the list back from outside
    LaunchedEffect(items0) {
        val j = items0.joinToString("\n")
        if (j != pushed[0] && j != now) { items.clear(); items.addAll(items0.ifEmpty { listOf("") }); pushed[0] = j }
    }
    val focusers = remember { mutableMapOf<Int, FocusRequester>() }
    var want by remember { mutableStateOf<Int?>(if (focus) 0 else null) }
    LaunchedEffect(want) {
        val w = want ?: return@LaunchedEffect
        delay(30)
        focusers[w]?.let { runCatching { it.requestFocus() } }
        want = null
    }
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, color = pal.fg)
    Column(Modifier.fillMaxWidth()) {
        val total = items.count { it.isNotBlank() }
        if (total > 0) Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ChecklistRing(items.count { it.startsWith("x ") }, total, pal.primary, 48.dp)
            Text("of $total done", style = MaterialTheme.typography.labelLarge, color = pal.fg.copy(alpha = .75f), modifier = Modifier.padding(start = 10.dp).weight(1f))
            if (items.any { it.startsWith("x ") }) androidx.compose.material3.TextButton(
                onClick = { items.removeAll { it.startsWith("x ") }; if (items.isEmpty()) items.add("") },
            ) { Text("Clear ticked", color = pal.primary) }
        }
        // a subtask is a row that starts with a tab (after the "x " of a ticked one), so the older readers of the list still see ticked rows as ticked
        fun isDone(x: String) = x.startsWith("x ")
        fun bodyOf(x: String) = if (isDone(x)) x.substring(2) else x
        fun isSub(x: String) = bodyOf(x).startsWith("\t")
        fun textOf(x: String) = com.b72.keep_canvas.data.unescItem(bodyOf(x).removePrefix("\t"))
        fun mk(d: Boolean, sb: Boolean, t: String) = (if (d) "x " else "") + (if (sb) "\t" + t else if (d) t else com.b72.keep_canvas.data.escItem(t))
        // a task and the subtasks under it move together: this is where its group ends (a lone subtask is a group of one)
        fun groupEnd(i: Int): Int { var j = i + 1; if (isSub(items[i])) return j; while (j < items.size && isSub(items[j])) j++; return j }
        fun groupStartOf(i: Int): Int { var p = i; while (p > 0 && isSub(items[p])) p--; return p }
        // ticked tasks settle below the open ones, and the empty "List item" row stays last among the open ones
        fun sink() {
            if (UiPrefs.tickedSink.value != 1) return
            val groups = ArrayList<List<String>>(); var i = 0
            while (i < items.size) { val e = groupEnd(i); groups.add(items.subList(i, e).toList()); i = e }
            val open = groups.filter { !isDone(it[0]) }
            val blank = open.filter { it.size == 1 && textOf(it[0]).isBlank() }
            val next = (open - blank.toSet() + blank + groups.filter { isDone(it[0]) }).flatten()
            if (next != items.toList()) { items.clear(); items.addAll(next) }
        }
        // ticking a task ticks its subtasks; ticking the last open subtask ticks its task, and unticking one reopens it
        val ticks = rememberTicks()
        fun tick(i: Int) {
            val x = items[i]
            if (textOf(x).isBlank()) return
            val nd = !isDone(x)
            ticks.toggle(nd)
            items[i] = mk(nd, isSub(x), textOf(x))
            if (!isSub(x)) {
                var j = i + 1
                while (j < items.size && isSub(items[j])) { if (textOf(items[j]).isNotBlank()) items[j] = mk(nd, true, textOf(items[j])); j++ }
            } else {
                var p = i - 1
                while (p >= 0 && isSub(items[p])) p--
                if (p >= 0 && textOf(items[p]).isNotBlank()) {
                    var j = p + 1; var all = true
                    while (j < items.size && isSub(items[j])) { if (textOf(items[j]).isNotBlank() && !isDone(items[j])) all = false; j++ }
                    items[p] = mk(all, false, textOf(items[p]))
                }
            }
            sink()
        }
        // dragging a row by its handle: where each row is, which one is held, and how far it has been moved
        val tops = remember { androidx.compose.runtime.mutableStateMapOf<Int, Float>() }
        val heights = remember { androidx.compose.runtime.mutableStateMapOf<Int, Float>() }
        var dragIdx by remember { mutableStateOf(-1) }
        var dragDy by remember { mutableStateOf(0f) }
        var dragTop by remember { mutableStateOf(0f) }
        var dragLen by remember { mutableStateOf(1) }
        var lastSwap by remember { mutableStateOf(0L) }
        val buzz = rememberTicks()
        fun dragStep() {
            val d = dragIdx
            if (d < 0 || d >= items.size || System.nanoTime() - lastSwap < 90_000_000L) return   // let the rows settle after a move
            val center = dragTop + dragDy + (heights[d] ?: return) / 2f
            val k = (0 until items.size).firstOrNull { it != d && center >= (tops[it] ?: Float.MAX_VALUE) && center < (tops[it] ?: 0f) + (heights[it] ?: 0f) } ?: return
            if (k in d until d + dragLen) return
            val unit = items.subList(d, d + dragLen).toList()
            val free = dragLen == 1 && isSub(unit[0])   // a lone subtask can land between any two rows; a task lands between groups
            val at = if (k < d) (if (free) k else groupStartOf(k)) else (if (free) k + 1 else groupEnd(groupStartOf(k)))
            repeat(dragLen) { items.removeAt(d) }
            val ins = if (at > d) at - dragLen else at
            items.addAll(ins, unit)
            dragIdx = ins; lastSwap = System.nanoTime()
            buzz.tick()
        }
        var focusedAt by remember { mutableStateOf(-1) }
        items.forEachIndexed { i, s ->
            val done = isDone(s)
            val sub = isSub(s)
            val txt = textOf(s)
            val fr = focusers.getOrPut(i) { FocusRequester() }
            Row(
                Modifier.fillMaxWidth().padding(start = if (sub) 34.dp else 0.dp).heightIn(min = 48.dp)
                    .onGloballyPositioned { tops[i] = it.positionInParent().y; heights[i] = it.size.height.toFloat() }
                    .zIndex(if (dragIdx == i) 1f else 0f)
                    .graphicsLayer { if (dragIdx == i) { translationY = dragTop + dragDy - (tops[i] ?: dragTop); shadowElevation = 18f } },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (items.size > 1) Box(
                    // the handle stays in place for the whole drag, so the gesture is not lost when the row it began on changes places
                    Modifier.width(22.dp).height(40.dp).pointerInput(i) {
                        detectDragGestures(
                            onDragStart = {
                                val x = items.getOrNull(i)
                                if (x != null && !isDone(x) && textOf(x).isNotBlank()) {
                                    dragIdx = i; dragDy = 0f; dragTop = tops[i] ?: 0f; dragLen = if (isSub(x)) 1 else groupEnd(i) - i
                                    buzz.lift()
                                }
                            },
                            onDrag = { change, d -> if (dragIdx >= 0) { change.consume(); dragDy += d.y; dragStep() } },
                            onDragEnd = { dragIdx = -1; dragDy = 0f; sink() }, onDragCancel = { dragIdx = -1; dragDy = 0f },
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) { if (!done && txt.isNotBlank()) Icon(Icons.Rounded.DragIndicator, "Reorder", Modifier.size(18.dp), tint = pal.fg.copy(alpha = .35f)) }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Checkbox, onClickLabel = if (done) "Untick" else "Tick") { tick(i) },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, null, Modifier.size(if (sub) 22.dp else 24.dp), tint = if (done) pal.primary else pal.fg) }
                Spacer(Modifier.width(6.dp))
                if (done) ScribbleText(txt, true, pal.fg, MaterialTheme.colorScheme.tertiary, style, Modifier.weight(1f), seed = seed)
                else Box(Modifier.weight(1f)) {
                    if (txt.isEmpty() && i == items.lastIndex) Text(if (sub) "Subtask" else "List item", style = style, color = pal.fg.copy(alpha = .4f))
                    BasicTextField(
                        txt, { v ->
                            if (v.contains('\n')) {
                                val parts = v.split('\n')
                                items[i] = mk(false, sub, parts.first())
                                items.add(i + 1, mk(false, sub, parts.drop(1).joinToString(" ")))
                                want = i + 1
                            } else items[i] = mk(false, sub, v)
                        },
                        Modifier.fillMaxWidth().focusRequester(fr).onFocusChanged { if (it.isFocused) focusedAt = i }.onPreviewKeyEvent { e ->
                            when {
                                e.type == KeyEventType.KeyDown && e.key == Key.Backspace && txt.isEmpty() && sub -> { items[i] = mk(false, false, ""); true }
                                e.type == KeyEventType.KeyDown && e.key == Key.Backspace && txt.isEmpty() && items.size > 1 -> { items.removeAt(i); want = (i - 1).coerceAtLeast(0); true }
                                e.type == KeyEventType.KeyDown && e.key == Key.Tab && i > 0 -> { items[i] = mk(false, !sub, txt); true }
                                else -> false
                            }
                        },
                        textStyle = if (sub) style.copy(fontSize = style.fontSize * .94f) else style, cursorBrush = SolidColor(pal.primary),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { items.add(i + 1, mk(false, sub, "")); want = i + 1 }),
                    )
                }
                if (focusedAt == i && !done && i > 0) Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = if (sub) "Make a task" else "Make a subtask") { items[i] = mk(false, !sub, txt) },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (sub) Icons.Rounded.FormatIndentDecrease else Icons.Rounded.FormatIndentIncrease, null, Modifier.size(20.dp), tint = pal.fg.copy(alpha = .7f)) }
                if (s.isNotEmpty() && items.size > 1) Box(
                    Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Remove item") { items.removeAt(i) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Close, "Remove item", Modifier.size(18.dp), tint = pal.fg.copy(alpha = .5f)) }
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { items.add(""); want = items.lastIndex }.padding(start = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Add, null, Modifier.size(22.dp), tint = pal.fg.copy(alpha = .6f))
            Spacer(Modifier.width(14.dp))
            Text("Add item", style = style, color = pal.fg.copy(alpha = .6f))
        }
    }
}
