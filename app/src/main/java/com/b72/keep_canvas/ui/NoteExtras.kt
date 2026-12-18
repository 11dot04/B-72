@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.b72.keep_canvas.ui

import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.foundation.verticalScroll
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import com.b72.keep_canvas.data.Assistant
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.CUT_KEYS
import com.b72.keep_canvas.data.tripText
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Note
import com.b72.keep_canvas.data.Phase
import com.b72.keep_canvas.data.Trip
import com.b72.keep_canvas.data.TripLink
import com.b72.keep_canvas.data.links
import com.b72.keep_canvas.data.phase
import com.b72.keep_canvas.data.route
import com.b72.keep_canvas.data.suggestedTags
import com.b72.keep_canvas.data.summary
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val H = 3_600_000L

private fun caps(c: Color, s: Int = 11) = TextStyle(fontSize = s.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp, color = c)

// ---------------------------------------------------------------- trips

@Composable
private fun rememberNow(): Long = produceState(System.currentTimeMillis()) {
    while (true) { delay(30_000); value = System.currentTimeMillis() }
}.value

fun openTripLink(ctx: Context, l: TripLink) {
    l.copy?.let {
        runCatching { ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("PNR", it)) }
        Toast.makeText(ctx, "PNR copied. Paste it on the page.", Toast.LENGTH_SHORT).show()
    }
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun stamp(ms: Long, withTime: Boolean): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern(if (withTime) "EEE d MMM · HH:mm" else "EEE d MMM"))

fun tripStatus(t: Trip, now: Long): String {
    val d = t.dep - now
    val clock = DateTimeFormatter.ofPattern("HH:mm")
    return when (t.phase(now)) {
        Phase.Running -> if (t.arr > now) "On its way · arrives ${Instant.ofEpochMilli(t.arr).atZone(ZoneId.systemDefault()).format(clock)}" else "Should be arriving about now"
        Phase.Done -> "Journey over"
        else -> when {
            !t.timeKnown && d < 24 * H -> "Leaves today"
            d < H -> "Leaves in ${(d / 60_000).coerceAtLeast(1)} min"
            d < 24 * H -> "Leaves in ${d / H} h ${(d % H) / 60_000} min"
            d < 48 * H -> "Leaves tomorrow"
            else -> "Leaves in ${d / (24 * H)} days"
        }
    }
}

private fun phaseChip(p: Phase) = when (p) {
    Phase.Early -> "UPCOMING"
    Phase.Soon -> "CHECK PNR"
    Phase.Boarding -> "LEAVING SOON"
    Phase.Running -> "ON THE WAY"
    Phase.Done -> "DONE"
}

/** A ticket: where, when, what to look at right now. The buttons change with the time left (PNR early, live tracking once under way). */
@Composable
fun TripCard(t: Trip, bg: Color, ink: Color, accent: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val now = rememberNow()
    val phase = t.phase(now)
    val hair = ink.copy(alpha = .3f)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(bg)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Open this trip", onClick = onClick) else Modifier)
            .padding(22.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                listOf(t.mode.uppercase(), t.number, t.name.uppercase()).filter { it.isNotBlank() }.joinToString(" · "),
                style = caps(ink.copy(alpha = .7f)), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text(
                phaseChip(phase), style = caps(bg, 10),
                modifier = Modifier.clip(CircleShape).background(accent).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        HorizontalDivider(Modifier.padding(top = 10.dp, bottom = 14.dp), color = hair)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(t.fromCode.ifBlank { t.from }.ifBlank { "?" }, style = TextStyle(fontFamily = Serif, fontSize = 44.sp, lineHeight = 46.sp, color = ink), maxLines = 1)
                if (t.from.isNotBlank() && t.fromCode.isNotBlank()) Text(t.from, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.padding(horizontal = 10.dp, vertical = 12.dp).size(26.dp), tint = accent)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(t.toCode.ifBlank { t.to }.ifBlank { "?" }, style = TextStyle(fontFamily = Serif, fontSize = 44.sp, lineHeight = 46.sp, color = ink), maxLines = 1)
                if (t.to.isNotBlank() && t.toCode.isNotBlank()) Text(t.to, style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("DEPARTS", style = caps(ink.copy(alpha = .6f), 10))
                Text(stamp(t.dep, t.timeKnown), style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ink))
            }
            if (t.arr > 0) Column(Modifier.weight(1f)) {
                Text("ARRIVES", style = caps(ink.copy(alpha = .6f), 10))
                Text(stamp(t.arr, true), style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ink))
            }
        }
        val bits = listOf("PNR" to t.pnr, "CLASS" to t.cls, "SEAT" to t.seat).filter { it.second.isNotBlank() }
        if (bits.isNotEmpty()) FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for ((l, v) in bits) Column {
                Text(l, style = caps(ink.copy(alpha = .6f), 10))
                Text(v, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ink))
            }
        }
        Text(
            tripStatus(t, now),
            style = TextStyle(fontFamily = Serif, fontSize = 20.sp, fontStyle = FontStyle.Italic, color = ink.copy(alpha = .9f)),
            modifier = Modifier.padding(top = 14.dp),
        )
        val links = t.links(phase)
        if (links.isNotEmpty()) FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            links.forEachIndexed { i, l ->
                FilledTonalButton(
                    onClick = { openTripLink(ctx, l) },
                    colors = if (i == 0) ButtonDefaults.filledTonalButtonColors(containerColor = accent, contentColor = bg)
                    else ButtonDefaults.filledTonalButtonColors(containerColor = ink.copy(alpha = .16f), contentColor = ink),
                ) { Text(l.label) }
            }
        }
    }
}

// ---------------------------------------------------------------- assistant strip

/** The assistant's one-line summary and its suggested tags (tap one to add it). */
@Composable
fun AiStrip(note: Note, fg: Color, accent: Color, onAddTag: (String) -> Unit, modifier: Modifier = Modifier, onTitle: ((String) -> Unit)? = null) {
    // a title for each photo the assistant read (up to three), so a note of several photos is not named after the first only
    val names = if (note.title.isBlank() && onTitle != null) note.blocks.mapNotNull { b -> (b.data["aiTitle"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim()?.takeIf { it.length >= 3 } }.distinct().take(3) else emptyList()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val events = androidx.compose.runtime.remember(note.blocks) { com.b72.keep_canvas.data.findEvents(note.blocks.joinToString("\n") { it.tripText() }, note.title) }
    if (names.isEmpty() && events.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        if (events.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            for (e in events) AssistChip(
                onClick = {
                    val i = android.content.Intent(android.content.Intent.ACTION_INSERT).setData(android.provider.CalendarContract.Events.CONTENT_URI)
                        .putExtra(android.provider.CalendarContract.Events.TITLE, e.title)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.start)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, e.start + 3_600_000L)
                        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_ALL_DAY, !e.timed)
                    runCatching { ctx.startActivity(i) }
                },
                label = { Text(e.title.take(22) + " · " + java.time.format.DateTimeFormatter.ofPattern(if (e.timed) "d MMM, h:mm a" else "d MMM").format(java.time.Instant.ofEpochMilli(e.start).atZone(java.time.ZoneId.systemDefault()))) },
                leadingIcon = { Icon(Icons.Rounded.EditCalendar, null) },
                border = androidx.compose.foundation.BorderStroke(1.dp, fg.copy(alpha = .5f)), colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(labelColor = fg, leadingIconContentColor = fg),
            )
        }
        if (names.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            for (name in names) AssistChip(onClick = { onTitle?.invoke(name) }, label = { Text("Title it: $name", maxLines = 1, overflow = TextOverflow.Ellipsis) }, border = androidx.compose.foundation.BorderStroke(1.dp, fg.copy(alpha = .5f)), colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(labelColor = fg, leadingIconContentColor = fg))
        }
    }
}

// ---------------------------------------------------------------- related, laid out like a "Top albums" panel

/**
 * A tertiary panel with a tall, narrow title spread across its width and the Material uncontained carousel of the related notes:
 * cards keep their size and the one at the edge is cut by the mask as it scrolls off.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatedMosaic(from: String, related: List<Note>, pal: NotePalette, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    if (related.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    // tertiary container suits a page tinted from a photo; on a page in the plain system colours (and toned-down themes)
    // it is too close to the page, so the panel steps up to the solid tertiary instead
    val close = kotlin.math.abs(pal.bg.luminance() - cs.tertiaryContainer.luminance()) < .08f
    val panel = if (close) androidx.compose.ui.graphics.lerp(cs.tertiaryContainer, cs.onSurface, .1f) else cs.tertiaryContainer
    val ink = cs.onTertiaryContainer
    val head = flexStyle(40.sp, wght = 360, wdth = 52f, lh = 1f)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(panel).padding(vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("RELATED", style = head, color = ink)
            Text("NOTES", style = head, color = ink)
        }
        // the uncontained carousel: cards keep their size and the panel's own edge cuts them. The inset is on the carousel itself, not its
        // contentPadding: the carousel leaves the end padding out of how far it can scroll, which left the last card stuck partly out of the panel
        androidx.compose.material3.carousel.HorizontalUncontainedCarousel(
            state = androidx.compose.material3.carousel.rememberCarouselState { related.size },
            itemWidth = 160.dp,
            itemSpacing = 10.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp),
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(196.dp),
        ) { i ->
            val info = carouselItemDrawInfo
            // the share of the card still showing: its words are put away while it is cut by an edge
            // the carousel runs the panel's full width, so cards leave through its edge; the last card's slot carries a gap of its own,
            // since the carousel ignores end padding when it works out how far it can scroll
            Box(Modifier.fillMaxSize().maskClip(RoundedCornerShape(26.dp))) {
                RelatedTile(
                    from, related[i], ink, onOpen,
                    Modifier.fillMaxSize().padding(end = if (i == related.lastIndex) 16.dp else 0.dp).clip(RoundedCornerShape(26.dp)),
                ) { info.maskRect.width / info.size.coerceAtLeast(1f) }
            }
        }
    }
}

@Composable
private fun RelatedTile(from: String, r: Note, ink: Color, onOpen: (String) -> Unit, modifier: Modifier, visible: () -> Float = { 1f }) {
    val cs = MaterialTheme.colorScheme
    val path = r.cover?.path
    val ticks = rememberTicks()
    val handOff = rememberHandOff()
    Box(
        modifier.then(if (Opening.related[from] == r.id) Modifier.noteContainer(r.id, 26.dp) else Modifier).background(ink.copy(alpha = .16f))
            .clickable(onClickLabel = "Open note") { ticks.tick(); handOff({ Opening.related[from] = r.id }, { onOpen(r.id) }) },
    ) {
        path?.let { PhotoImage(it, 500, false, cs.tertiary, Modifier.fillMaxSize()) }
        if (path != null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.45f to Color.Transparent, 1f to Color.Black.copy(alpha = .7f))))
        val preview = remember(r) { notePreview(r).ifBlank { r.snippet(80) } }
        val tint = if (path != null) Color.White else ink
        // the words fade while the card is cut by the panel's edge, so a half-shown card is a clean tile, not a cut sentence; a note with no photo keeps its icon
        if (path == null) Icon(Icons.Rounded.EditNote, null, Modifier.align(Alignment.BottomEnd).padding(12.dp).size(22.dp), tint = ink.copy(alpha = .55f))
        Column(Modifier.align(if (path != null) Alignment.BottomStart else Alignment.TopStart).padding(12.dp).graphicsLayer { alpha = ((visible() - .72f) / .22f).coerceIn(0f, 1f) }) {
            if (r.title.isNotBlank()) Text(r.title, maxLines = if (path != null) 2 else 3, overflow = TextOverflow.Ellipsis, style = flexStyle(17.sp, wght = 700, rond = 40f, lh = 1.05f), color = tint)
            if (preview.isNotBlank() && preview != r.title) Text(
                preview, maxLines = if (path != null) 2 else 6, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = tint.copy(alpha = .82f),
                modifier = Modifier.padding(top = if (r.title.isNotBlank()) 6.dp else 0.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- toolbar pieces

/** "Add" opens the plus menu; the chevron holds smart extraction and an AI brainstorm (the title style lives in the three-dot menu). */
@Composable
fun EditSplit(
    container: Color, content: Color, smart: Boolean, layout: String,
    onAdd: () -> Unit, onLayout: (String) -> Unit, onSmart: () -> Unit, onBrainstorm: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content)
    val turn by animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec<Float>(), label = "chevron")
    Box {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(onClick = onAdd, colors = colors) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(SplitButtonDefaults.LeadingIconSize))
                    Spacer(Modifier.width(8.dp))
                    Text("Add")
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(checked = open, onCheckedChange = { open = it }, colors = colors) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Layout and smart tools", Modifier.size(SplitButtonDefaults.TrailingIconSize).graphicsLayer { rotationZ = turn })
                }
            },
        )
        GroupedMenu(open, { open = false }, listOf(
            MenuGroup("Tools", listOf(
                MenuEntry(if (smart) "Plain text" else "Smart extraction", { open = false; onSmart() }, Icons.Rounded.AutoAwesome, sub = if (smart) "Show the text as written" else "For notes built around one fact"),
                MenuEntry("Brainstorm with AI", { open = false; onBrainstorm() }, Icons.Rounded.Lightbulb, sub = "Next steps, questions, connections"),
            )),
        ))
    }
}

/** The three-dot menu: when the note was made and last changed, what is in it, and (kept apart, in red) delete. */
@Composable
fun DetailsMenu(note: Note, expanded: Boolean, onDismiss: () -> Unit, onDelete: () -> Unit, onShare: () -> Unit, onTag: (String) -> Unit, onStyle: (() -> Unit)? = null, onParts: (() -> Unit)? = null, onArchive: (() -> Unit)? = null, onRead: (() -> Unit)? = null, moveTo: List<com.b72.keep_canvas.data.Profile> = emptyList(), onMove: (String) -> Unit = {}) {
    val cs = MaterialTheme.colorScheme
    val now = System.currentTimeMillis()
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy · HH:mm")
    fun at(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(fmt)
    fun ago(ms: Long) = DateUtils.getRelativeTimeSpanString(ms, now, DateUtils.MINUTE_IN_MILLIS).toString()
    val born = note.id.toLongOrNull()?.div(1000)
    val words = note.blocks.sumOf { it.wordCount() }
    val items = note.blocks.filter { it.kind == Kind.Checklist }.flatMap { it.checkItems }
    val facts = buildList {
        if (words > 0) add("$words word${if (words == 1) "" else "s"}")
        note.photos.size.takeIf { it > 0 }?.let { add("$it photo${if (it == 1) "" else "s"}") }
        if (items.isNotEmpty()) add("${items.count { it.startsWith("x ") }} of ${items.size} done")
    }
    val rows = buildList {
        if (born != null) add(Triple(Icons.Rounded.Event, "Created", at(born) to ago(born)))
        add(Triple(Icons.Rounded.EditCalendar, "Last edited", if (note.edited > 0) at(note.edited) to ago(note.edited) else "Not changed since it was made" to ""))
        if (facts.isNotEmpty()) add(Triple(Icons.Rounded.Notes, "Inside", facts.joinToString(" · ") to ""))
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val csv = androidx.compose.runtime.remember(note.blocks) { com.b72.keep_canvas.data.ledgerCsv(note.blocks.joinToString("\n") { it.tripText() }) }
    var pickProfile by remember { mutableStateOf(false) }
    val acts = buildList {
        if (csv != null) add(Triple(Icons.Rounded.Notes, "Export ledger as CSV", {
            onDismiss()
            runCatching {
                val dir = java.io.File(ctx.cacheDir, "exports").apply { mkdirs() }
                val f = java.io.File(dir, (note.title.ifBlank { "ledger" }.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifBlank { "ledger" }) + ".csv")
                f.writeText(csv)
                val u = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                ctx.startActivity(android.content.Intent.createChooser(
                    android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/csv").putExtra(android.content.Intent.EXTRA_STREAM, u).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), "Export ledger"))
            }
            Unit
        }))
        if (onRead != null) add(Triple(Icons.Rounded.AutoAwesome, "Summarise and tag this note", { onDismiss(); onRead(); android.widget.Toast.makeText(ctx, "Reading the note…", android.widget.Toast.LENGTH_SHORT).show() }))
        if (onParts != null) add(Triple(Icons.Rounded.Layers, "Remove parts of this note", { onDismiss(); onParts() }))
        // one other profile: a direct entry; more than one would grow this menu, so they are chosen from a list afterwards
        if (moveTo.size == 1) add(Triple(Icons.Rounded.SwitchAccount, "Move to ${moveTo[0].name}", { onDismiss(); onMove(moveTo[0].id) }))
        else if (moveTo.size > 1) add(Triple(Icons.Rounded.SwitchAccount, "Move to another profile", { onDismiss(); pickProfile = true }))
        for (t in note.tags) add(Triple(Icons.Rounded.Dashboard, "Open the $t canvas", { onDismiss(); onTag(t) }))
    }
    if (pickProfile) androidx.compose.material3.AlertDialog(
        onDismissRequest = { pickProfile = false },
        title = { Text("Move to which profile?") },
        text = {
            Column {
                for (pr in moveTo) androidx.compose.material3.ListItem(
                    headlineContent = { Text(pr.name) },
                    leadingContent = { Icon(Icons.Rounded.SwitchAccount, null) },
                    colors = androidx.compose.material3.ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { pickProfile = false; onMove(pr.id) },
                )
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ pickProfile = false }) { Text("Cancel") } },
    )
    val groups = if (acts.isEmpty()) 2 else 3
    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, groups)) {
            MenuLabel("About this note")
            HorizontalDivider(Modifier.padding(MenuDefaults.HorizontalDividerPadding))
            Column(Modifier.widthIn(min = 280.dp).padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { (icon, label, value) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(icon, null, Modifier.size(20.dp), tint = cs.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            Text(value.first, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            if (value.second.isNotEmpty()) Text(value.second, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(MenuDefaults.GroupSpacing))
        // the common actions as bare icons, each in its own container, the way Chrome's menu does it: share is the pill, the rest circles; delete's container is red
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, groups)) {
            @Composable fun Tile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, wide: Boolean = false, container: Color = cs.surfaceContainerHighest, go: () -> Unit) {
                Box(
                    Modifier.height(44.dp).then(if (wide) Modifier.width(80.dp) else Modifier.width(44.dp)).clip(CircleShape).background(container).clickable(onClickLabel = label, onClick = go),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, label, Modifier.size(22.dp), tint = cs.onSurface) }
            }
            Row(Modifier.widthIn(min = 260.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Rounded.Share, "Share as text", wide = true) { onDismiss(); onShare() }
                if (onStyle != null) Tile(Icons.Rounded.Palette, "Colour and title style") { onDismiss(); onStyle() }
                if (onArchive != null) Tile(Icons.Rounded.Archive, "Archive") { onDismiss(); onArchive() }
                Tile(Icons.Rounded.DeleteOutline, "Delete note", container = cs.errorContainer) { onDismiss(); onDelete() }
            }
        }
        if (acts.isNotEmpty()) {
            Spacer(Modifier.height(MenuDefaults.GroupSpacing))
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(2, groups)) {
                acts.forEach { (icon, label, go) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = go, leadingIcon = { Icon(icon, null) })
                }
            }
        }
    }
}

/** Everything written in a block, including the fields a recipe, film or book was filled in with from the web. */
private fun Block.wordCount(): Int {
    fun n(t: String) = t.split(Regex("""\s+""")).count { it.isNotBlank() }
    fun JsonElement.w(): Int = when (this) {
        is JsonPrimitive -> if (isString) n(content) else 0
        is JsonArray -> sumOf { it.w() }
        is JsonObject -> values.sumOf { it.w() }
        else -> 0
    }
    var c = n(title) + n(body)
    if (body.isBlank()) c += items.sumOf { n(it) }
    for ((k, v) in data) if (k !in CUT_KEYS && k != "ocr") c += v.w()
    return c
}

// ---------------------------------------------------------------- brainstorm

/** A small-caps label with a hairline running to the far edge: how an assistant's addition is marked off from the writer's own words. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp, fontWeight = FontWeight.Medium), color = cs.onSurfaceVariant)
        Box(Modifier.padding(start = 12.dp).weight(1f).height(1.dp).background(cs.outlineVariant))
    }
}

/**
 * A thinking partner for one note. Each ask comes back as separate suggestions, each with the words of the note it comes from, and any of them
 * can be added to the note on its own: as a block of its own under a small label, so it is never mixed into what you wrote.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrainstormSheet(note: Note, all: List<Note>, onDismiss: () -> Unit, onInsert: (label: String, lines: List<String>) -> Unit, onOpenNote: (String) -> Unit, onSetup: () -> Unit) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    var ask by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<com.b72.keep_canvas.data.BsResult?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val added = remember { androidx.compose.runtime.mutableStateListOf<Int>() }
    fun go(block: suspend () -> com.b72.keep_canvas.data.BsResult?) {
        if (busy) return
        busy = true; result = null; failed = false; added.clear()
        scope.launch { val r = block(); result = r; failed = r == null; busy = false }
    }
    fun line(i: com.b72.keep_canvas.data.BsItem) = "\u2022 " + i.text + (i.noteTitle?.let { " [[$it]]" } ?: "")
    val ready = Assistant.installed || com.b72.keep_canvas.data.Cloud.on
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Brainstorm", style = flexStyle(32.sp, wght = 720, wdth = 108f, rond = 40f), color = cs.onSurface)
            Text(note.title.ifBlank { "This note" }, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!ready) {
                Text("This needs the assistant: the on-device one, or the cloud one with your own key.", style = MaterialTheme.typography.bodyLarge)
                Button(onClick = { onDismiss(); onSetup() }) { Text("Set up the assistant") }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in com.b72.keep_canvas.data.BsKind.entries) AssistChip(onClick = { go { com.b72.keep_canvas.data.Brainstorm.run(ctx, k, note, all) } }, label = { Text(k.label) }, enabled = !busy)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(ask, { ask = it }, Modifier.weight(1f), placeholder = { Text("Or ask anything about it") }, singleLine = true, shape = RoundedCornerShape(24.dp))
                    IconButton(onClick = { val q = ask; go { com.b72.keep_canvas.data.Brainstorm.ask(ctx, note, q) } }, enabled = !busy && ask.isNotBlank()) { Icon(Icons.AutoMirrored.Rounded.Send, "Ask") }
                }
                if (busy) LoadingIndicator(Modifier.size(48.dp).align(Alignment.CenterHorizontally))
                if (failed) Text("The assistant could not answer just now. Check the key or the day's allowance in Assistant settings, then try again.", style = MaterialTheme.typography.bodyMedium, color = cs.error)
                val r = result
                if (r != null) {
                    SectionLabel(r.section, Modifier.padding(top = 6.dp))
                    r.note?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant) }
                    r.prose?.let { prose ->
                        Surface(shape = RoundedCornerShape(28.dp), color = cs.tertiaryContainer) {
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(prose, style = TextStyle(fontFamily = Serif, fontSize = 18.sp, lineHeight = 25.sp, color = cs.onTertiaryContainer), modifier = Modifier.padding(20.dp))
                            }
                        }
                        FilledTonalButton(onClick = { onInsert(r.section, listOf(prose)); onDismiss() }) { Text("Add to this note") }
                    }
                    // an editorial list, not cards: the suggestion large, the words of the note it comes from beneath, a hairline between
                    Column(Modifier.fillMaxWidth()) {
                        r.items.forEachIndexed { idx, it ->
                            val done = idx in added
                            if (idx > 0) androidx.compose.material3.HorizontalDivider(color = cs.outlineVariant.copy(alpha = .6f))
                            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.Top) {
                                Text("${idx + 1}", style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = cs.onSurfaceVariant), modifier = Modifier.width(28.dp).padding(top = 7.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(it.text, style = flexStyle(22.sp, wght = if (done) 400 else 560, lh = 1.2f), color = if (done) cs.onSurfaceVariant else cs.onSurface)
                                    it.quote?.let { q -> Text("\u201C$q\u201D", style = TextStyle(fontFamily = Serif, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, fontSize = 15.sp, color = cs.onSurfaceVariant), maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                    if (it.noteId != null) AssistChip(onClick = { onDismiss(); onOpenNote(it.noteId) }, label = { Text(it.noteTitle.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) }, leadingIcon = { Icon(Icons.Rounded.Link, null, Modifier.size(18.dp)) })
                                }
                                IconButton(onClick = { if (!done) { onInsert(r.section, listOf(line(it))); added += idx } }, enabled = !done) {
                                    Icon(if (done) Icons.Rounded.Check else Icons.Rounded.Add, if (done) "Added" else "Add to this note")
                                }
                            }
                        }
                    }
                    if (r.items.size > 1 && added.size < r.items.size) FilledTonalButton(onClick = { onInsert(r.section, r.items.filterIndexed { i, _ -> i !in added }.map { line(it) }); onDismiss() }) { Text("Add all to this note") }
                }
            }
        }
    }
}

/** The title styles as a list you can read before choosing. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
/** Just the colours: for a whole selection of notes at once. */
@Composable
fun SwatchSheet(current: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = isAppDark()
    androidx.compose.material3.ModalBottomSheet(onClose) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Colour", style = flexStyle(26.sp, wght = 720, rond = 40f), modifier = Modifier.padding(bottom = 12.dp))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0..NOTE_SWATCHES.size) {
                    val p = swatchPalette(i, dark)
                    Box(
                        Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p?.bg ?: cs.primaryContainer)
                            .border(1.dp, cs.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = if (i == 0) "Automatic colour" else "Colour $i") { onPick(i) },
                        contentAlignment = Alignment.Center,
                    ) { if (i == 0) Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp), tint = cs.onPrimaryContainer.copy(alpha = .8f)) }
                }
            }
        }
    }
}

@Composable
fun LayoutSheet(current: String, onClose: () -> Unit, color: Int = 0, onColor: ((Int) -> Unit)? = null, onPick: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dark = isAppDark()
    androidx.compose.material3.ModalBottomSheet(onClose) {
        Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            if (onColor != null) {
                Text("Colour", style = flexStyle(26.sp, wght = 720, rond = 40f), modifier = Modifier.padding(bottom = 10.dp))
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 22.dp),
                ) {
                    // 0 is automatic: the cover photo's colour, else the one the system gives
                    for (i in 0..NOTE_SWATCHES.size) {
                        val p = swatchPalette(i, dark)
                        val on = color == i
                        Box(
                            Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p?.bg ?: cs.primaryContainer)
                                .border(if (on) 3.dp else 1.dp, if (on) (p?.primary ?: cs.primary) else cs.outlineVariant, androidx.compose.foundation.shape.CircleShape)
                                .clickable(role = androidx.compose.ui.semantics.Role.RadioButton, onClickLabel = if (i == 0) "Automatic colour" else "Colour $i") { onColor(i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (on) Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), tint = p?.fg ?: cs.onPrimaryContainer)
                            else if (i == 0) Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp), tint = cs.onPrimaryContainer.copy(alpha = .8f))
                        }
                    }
                }
            }
            Text("Title style", style = flexStyle(26.sp, wght = 720, rond = 40f), modifier = Modifier.padding(bottom = 10.dp))
            for (l in LAYOUTS) Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (current.substringBefore(':') == l.id) cs.tertiaryContainer else cs.surfaceContainerHigh)
                    .clickable { onPick(if (l.id == "script") "script" + (current.substringAfter(':', "").takeIf { it.isNotEmpty() && current.startsWith("script") }?.let { ":$it" } ?: "") else l.id); onClose() }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(l.name, style = MaterialTheme.typography.titleMedium, color = if (current.substringBefore(':') == l.id) cs.onTertiaryContainer else cs.onSurface)
                    Text(l.blurb, style = MaterialTheme.typography.bodySmall, color = if (current.substringBefore(':') == l.id) cs.onTertiaryContainer.copy(alpha = .8f) else cs.onSurfaceVariant)
                }
                if (current.substringBefore(':') == l.id) Icon(Icons.Rounded.Check, null, tint = cs.onTertiaryContainer)
            }
            // little pictures to set after a script title; they come from the Playlist Ornament font, when it is in the app
            val orn = ornamentFamily(androidx.compose.ui.platform.LocalContext.current)
            if (orn != null) {
                Text("Ornament", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val now = ornamentOf(current)
                    androidx.compose.material3.FilterChip(now == null, { onPick("script"); onClose() }, label = { Text("None") })
                    for (ch in 'A'..'X') androidx.compose.material3.FilterChip(now == ch.toString(), { onPick("script:$ch"); onClose() }, label = { Text(ch.toString(), style = TextStyle(fontFamily = orn, fontSize = 22.sp)) })
                }
            } else {
                Text("Ornaments need the Playlist Ornament font: put it in app/src/main/assets/fonts (any file name with \"ornament\" in it).", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 14.dp))
            }
        }
    }
}
