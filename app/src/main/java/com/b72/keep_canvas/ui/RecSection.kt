@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.b72.keep_canvas.data.str
import com.b72.keep_canvas.data.isLatin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.cutPath
import com.b72.keep_canvas.data.dbl
import com.b72.keep_canvas.data.field
import com.b72.keep_canvas.data.seedOf
import kotlin.math.roundToInt

/** The three stages a thing goes through, in the words that suit it. Stored as want, doing, done. */
fun statusLabels(kind: Kind): List<String> = when (kind) {
    Kind.Film -> listOf("To watch", "Watching", "Watched")
    Kind.Book -> listOf("To read", "Reading", "Read")
    Kind.Recipe -> listOf("To try", "Cooking", "Made")
    Kind.Track -> listOf("To hear", "On repeat", "Loved")
    else -> emptyList()
}
val STATUS_KEYS = listOf("want", "doing", "done")

/** Where you are with it, and what you thought: tap a stage, tap a star (tap the same star again to clear it). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Tracker(b: Block, fg: androidx.compose.ui.graphics.Color, onData: (String, kotlinx.serialization.json.JsonElement) -> Unit) {
    val labels = statusLabels(b.kind)
    val cur = b.str("status").orEmpty()
    val r = b.dbl("rating")?.roundToInt() ?: 0
    Column(Modifier.padding(bottom = 16.dp)) {
        if (labels.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { i, l ->
                androidx.compose.material3.FilterChip(cur == STATUS_KEYS[i], { onData("status", kotlinx.serialization.json.JsonPrimitive(if (cur == STATUS_KEYS[i]) "" else STATUS_KEYS[i])) }, label = { Text(l) })
            }
        }
        Row(Modifier.padding(top = 10.dp)) {
            for (i in 1..5) Icon(
                if (i <= r) Icons.Rounded.Star else Icons.Rounded.StarOutline, "Rate $i",
                Modifier.size(34.dp).clip(CircleShape).clickable { onData("rating", kotlinx.serialization.json.JsonPrimitive(if (i == r) 0 else i)) }.padding(3.dp), tint = fg,
            )
        }
    }
}

@Composable
private fun Stars(r: Int, color: androidx.compose.ui.graphics.Color, size: Dp) {
    Row { for (i in 1..5) Icon(if (i <= r) Icons.Rounded.Star else Icons.Rounded.StarOutline, null, Modifier.size(size), tint = color) }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String, fg: androidx.compose.ui.graphics.Color) {
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(fg.copy(alpha = .11f)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = fg)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = fg)
    }
}

@Composable
private fun Label(t: String, fg: androidx.compose.ui.graphics.Color) =
    Text(t, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp), color = fg.copy(alpha = .67f), modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))

@Composable
private fun Notes(l: String, text: String, fg: androidx.compose.ui.graphics.Color) {
    if (text.isEmpty()) return
    Column {
        Label(l, fg)
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp), color = fg)
    }
}

/** A film, book, track, recipe or link on the note page. [w] is the content width. */
@Composable
fun RecSection(b: Block, noteTitle: String, pal: NotePalette, w: Dp, modifier: Modifier = Modifier, onLyric: ((String) -> Unit)? = null, onData: ((String, kotlinx.serialization.json.JsonElement) -> Unit)? = null, onCover: ((String, Map<String, String>) -> Unit)? = null, hero: Boolean = false) {
    var pickCover by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var lyricSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val fg = pal.fg
    val showTitle = b.title != noteTitle
    val has = b.path != null
    fun v(k: String) = b.field(k)
    val rating = b.dbl("rating")?.roundToInt() ?: 0
    // a book saved before its English details were fetched (an author in Japanese, no description) is brought up to date once
    androidx.compose.runtime.LaunchedEffect(b.id, v("author"), v("overview")) {
        if (b.kind != Kind.Book || onData == null) return@LaunchedEffect
        if (isLatin(v("author")) && v("overview").isNotEmpty()) return@LaunchedEffect
        val gb = com.b72.keep_canvas.data.googleBook(b.title.ifBlank { noteTitle }, v("author"))
        // Google Books may not know the book under its foreign title; Wikipedia knows the author's English name
        val au = gb?.author?.takeIf { it.isNotEmpty() } ?: if (!isLatin(v("author"))) com.b72.keep_canvas.data.englishAuthor(v("author")) else null
        if (!isLatin(v("author")) && au != null) onData("author", kotlinx.serialization.json.JsonPrimitive(au))
        if (gb == null) return@LaunchedEffect
        if (v("overview").isEmpty() && gb.desc.isNotEmpty()) onData("overview", kotlinx.serialization.json.JsonPrimitive(gb.desc))
        if (v("pages").isEmpty() && gb.pages.isNotEmpty()) onData("pages", kotlinx.serialization.json.JsonPrimitive(gb.pages))
    }
    // a link saved before bookmarks carried their author, date, kind and icon is read again once, filling only what is missing
    val linkCtx = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(b.id, v("rev")) {
        if (b.kind != Kind.Link || onData == null || v("rev") == "2" || b.body.isBlank()) return@LaunchedEffect
        val p = com.b72.keep_canvas.data.linkPreview(linkUrl(b)).takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        for (k in com.b72.keep_canvas.data.LINK_KEYS) if (v(k).isEmpty()) p[k]?.takeIf { it.isNotEmpty() }?.let { onData(k, kotlinx.serialization.json.JsonPrimitive(it)) }
        com.b72.keep_canvas.data.saveImage(p["icon"], com.b72.keep_canvas.data.imageDir(linkCtx), 100)?.let { onData("icon", kotlinx.serialization.json.JsonPrimitive(it)) }
        onData("rev", kotlinx.serialization.json.JsonPrimitive("2"))
    }
    Column(modifier.padding(bottom = 26.dp)) {
        if (onData != null && b.kind != Kind.Link) Tracker(b, fg, onData)
        when (b.kind) {
            Kind.Film, Kind.Book -> {
                val book = b.kind == Kind.Book
                val meta = if (book) listOf(v("year"), v("pages").takeIf { it.isNotEmpty() && it != "0" }?.let { "$it pages" } ?: "", v("genre"))
                else listOf(if (v("series").isNotEmpty()) "Series" else "", v("year"), v("seasons").takeIf { it.isNotEmpty() }?.let { "$it seasons" } ?: v("runtime").takeIf { it.isNotEmpty() }?.let { "$it min" } ?: "", v("genre"))
                val by = if (book) v("author").takeIf { it.isNotEmpty() }?.let { "By $it" } ?: "" else v("director").takeIf { it.isNotEmpty() }?.let { (if (v("series").isNotEmpty()) "Created by " else "Directed by ") + it } ?: ""
                if (!book) FilmTicket(b, showTitle, meta, by, has, rating) else Row {
                    if (has) {
                        // the cover in its own proportions (unless they are far from a book's, which is then kept within a sensible range)
                        val ratio by androidx.compose.runtime.produceState(2f / 3f, b.path) {
                            com.b72.keep_canvas.data.Images.load(b.path!!, 700)?.let { value = (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(.55f, .8f) }
                        }
                        PhotoImage(b.path!!, 700, false, pal.primary, Modifier.width(w * .38f).aspectRatio(ratio).clip(RoundedCornerShape(22.dp)).let { if (book && onCover != null) it.clickable(onClickLabel = "Change cover") { pickCover = true } else it })
                        Spacer(Modifier.width(16.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (showTitle && b.title.isNotEmpty()) Text(b.title, style = flexStyle(26.sp, wght = 760, rond = 30f, lh = 1.05f), color = fg)
                        Spacer(Modifier.height(8.dp))
                        if (by.isNotEmpty()) Text(by, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), color = fg)
                        // the year, the pages and the genre each on a line of their own
                        for (line in meta.filter { it.isNotEmpty() }) Text(line, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp), color = fg.copy(alpha = .78f), modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (pickCover && onCover != null) CoverPicker(b.title.ifBlank { noteTitle }, v("author"), onPick = onCover, onDismiss = { pickCover = false })
                // the overview (kept in the note's data for search and related notes) is not shown here: the page is for the reader's own words
                OpenInRow(b, noteTitle, fg)
                Notes("YOUR THOUGHTS", b.body, fg)
            }
            Kind.Track -> {
                // after an early Material music-card concept: a colour block from the cover, its picture in two tones, a huge condensed title, small mono labels
                val hue by androidx.compose.runtime.produceState(seedOf(b.id) % 360f, b.path) { b.path?.let { pa -> hueOfPhoto(pa)?.let { value = it } } }
                val h0 = ((hue % 360f) + 360f) % 360f
                val dark = isAppDark()
                val block = androidx.compose.ui.graphics.Color.hsl(h0, if (dark) .4f else .45f, if (dark) .22f else .78f)
                val ink = androidx.compose.ui.graphics.Color.hsl(h0, .5f, if (dark) .92f else .1f)
                val deep = androidx.compose.ui.graphics.Color.hsl(h0, .6f, if (dark) .12f else .2f)
                val light = androidx.compose.ui.graphics.Color.hsl(h0, .6f, if (dark) .75f else .9f)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(block).padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text((statusLabels(Kind.Track).getOrNull(STATUS_KEYS.indexOf(v("status"))) ?: "Song").uppercase(), style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .8.sp), color = ink.copy(alpha = .8f))
                        Text(v("src").uppercase(), style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .8.sp), color = ink.copy(alpha = .8f))
                    }
                    if (has) {
                        val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, b.path) { value = com.b72.keep_canvas.data.Images.load(b.path!!, 800) }
                        img?.let {
                            androidx.compose.foundation.Image(
                                it, null, Modifier.padding(top = 12.dp).fillMaxWidth().aspectRatio(1.15f).clip(RoundedCornerShape(22.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(run {
                                    val lr = .2126f; val lg = .7152f; val lb = .0722f
                                    fun row(i: Float, p: Float) = floatArrayOf((p - i) * lr, (p - i) * lg, (p - i) * lb, 0f, i * 255f)
                                    row(deep.red, light.red) + row(deep.green, light.green) + row(deep.blue, light.blue) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
                                })),
                            )
                        }
                    }
                    if (showTitle && b.title.isNotEmpty()) Text(b.title.uppercase(), style = flexStyle(46.sp, wght = 700, wdth = 45f, lh = .95f), color = ink, modifier = Modifier.padding(top = 14.dp))
                    if (v("artist").isNotEmpty()) Text(v("artist").uppercase(), style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, letterSpacing = .8.sp), color = ink.copy(alpha = .85f), modifier = Modifier.padding(top = 6.dp))
                    Text(listOf(v("album"), v("year"), v("genre")).filter { it.isNotEmpty() }.joinToString("  ·  ").uppercase(), style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .6.sp), color = ink.copy(alpha = .65f), modifier = Modifier.padding(top = 4.dp))
                }
                if (v("url").startsWith("http")) {
                    val uri = LocalUriHandler.current
                    FilledTonalButton(onClick = { runCatching { uri.openUri(v("url")) } }, modifier = Modifier.padding(top = 12.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("OPEN IN ${v("src").ifEmpty { "APP" }.uppercase()}")
                    }
                }
                OpenInRow(b, noteTitle, fg)
                if (v("lyric").isNotBlank()) LyricsCard(v("lyric"), b.title, v("artist"), b.id, Modifier.padding(top = 18.dp), onEdit = onLyric?.let { { lyricSheet = true } })
                else if (onLyric != null) androidx.compose.material3.TextButton({ lyricSheet = true }, Modifier.padding(top = 6.dp)) { Text("Add a lyrics card") }
                if (lyricSheet && onLyric != null) LyricsSheet(b.title, v("artist"), v("lyric"), onLyric) { lyricSheet = false }
                Notes("WHY YOU LOVE IT", b.body, fg)
            }
            Kind.Recipe -> {
                val ing = v("ingredients").lines().filter { it.isNotBlank() }
                val steps = v("steps").lines().filter { it.isNotBlank() }
                // the page's header already shows the photo (and the title behind the dish) when [hero] is set, so it is not drawn twice
                if (!hero) {
                    if (has && canPopOut(b)) PopOut(b, pal.primary, pal.primary.copy(alpha = .47f), seedOf(b.id), Modifier.fillMaxWidth().height(w * .95f))
                    else if (has) PhotoImage(b.path!!, 1000, false, pal.primary, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(28.dp)))
                    if (showTitle && b.title.isNotEmpty()) Text(b.title, style = flexStyle(30.sp, wght = 760, rond = 30f, lh = 1.05f), color = fg, modifier = Modifier.padding(top = 14.dp))
                }
                // the facts in the middle of the page, each a figure with what it is under it
                val mins = v("time").takeIf { it.isNotEmpty() && it != "0" }
                val serves = v("servings").takeIf { it.isNotEmpty() }
                if (mins != null || serves != null) Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (mins != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$mins min", style = flexStyle(26.sp, wght = 600, lh = 1f), color = fg)
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Timer, null, Modifier.size(18.dp), tint = pal.primary); Spacer(Modifier.width(6.dp)); Text("Time", style = MaterialTheme.typography.labelLarge, color = pal.primary) }
                    }
                    if (serves != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(serves, style = flexStyle(26.sp, wght = 600, lh = 1f), color = fg)
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Group, null, Modifier.size(18.dp), tint = pal.primary); Spacer(Modifier.width(6.dp)); Text("Serves", style = MaterialTheme.typography.labelLarge, color = pal.primary) }
                    }
                }
                if (ing.isNotEmpty()) Column(Modifier.padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(fg.copy(alpha = .07f)).padding(20.dp)) {
                    Text("Ingredients", style = flexStyle(24.sp, wght = 700, rond = 30f, lh = 1f), color = fg, modifier = Modifier.padding(bottom = 8.dp))
                    for (e in ing) Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 10.dp, end = 12.dp).size(6.dp).clip(CircleShape).background(pal.primary))
                        Text(e, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 23.sp), color = fg)
                    }
                }
                if (steps.isNotEmpty()) Text("Method", style = flexStyle(24.sp, wght = 700, rond = 30f, lh = 1f), color = fg, modifier = Modifier.padding(top = 26.dp, bottom = 10.dp))
                steps.forEachIndexed { i, s ->
                    Row(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(fg.copy(alpha = .07f)).padding(16.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(pal.primary), contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = pal.bg) }
                        Spacer(Modifier.width(14.dp))
                        Text(s, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp), color = fg, modifier = Modifier.weight(1f))
                    }
                }
                Notes("NOTES", b.body, fg)
            }
            else -> LinkCard(b, fg, pal.primary) // link
        }
    }
}

/** The numbers of a shared activity or track as big figures, with a small felt-tip picture of the service's world in the corner. */
@Composable
internal fun StatGrid(stats: String, src: String, fg: androidx.compose.ui.graphics.Color) {
    val rows = stats.lines().mapNotNull { l -> l.split('|', limit = 2).takeIf { it.size == 2 && it[1].isNotBlank() }?.let { it[0] to it[1] } }
    if (rows.isEmpty()) return
    val pic = when (src) { "Spotify" -> Pic.Music; "Google Maps" -> Pic.Pin; "Goodreads" -> Pic.Book; "Letterboxd" -> Pic.Camera; "YouTube" -> Pic.Music; else -> Pic.Mountain }
    Box(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val sz = size.height.coerceAtMost(size.width * .4f)
            drawPic(pic, size.width - sz, size.height - sz, sz, fg.copy(alpha = .13f), src.hashCode())
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for ((k, v) in rows) Column {
                Text(v, style = flexStyle(if (v.length > 9) 22.sp else 30.sp, wght = 780, rond = 30f, lh = 1f), color = fg)
                Text(k.uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = .8.sp), color = fg.copy(alpha = .6f), modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}


/** A ticket-shaped notch cut from both sides at [y] from the top, [r] deep. */
private class TicketShape(val corner: Dp, val y: Dp, val r: Dp) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
        val c = with(density) { corner.toPx() }; val yy = with(density) { y.toPx() }; val rr = with(density) { r.toPx() }
        val card = androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(c))) }
        val cut = androidx.compose.ui.graphics.Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(-rr, yy - rr, rr, yy + rr))
            addOval(androidx.compose.ui.geometry.Rect(size.width - rr, yy - rr, size.width + rr, yy + rr))
        }
        val out = androidx.compose.ui.graphics.Path.combine(androidx.compose.ui.graphics.PathOperation.Difference, card, cut)
        return androidx.compose.ui.graphics.Outline.Generic(out)
    }
}

/**
 * A film as a cinema ticket, after a ticket-stub layout: a colour taken from the poster, the title large, director and genre under it, a row of
 * small facts, the poster beside, then a notched tear-off with a barcode that is the same for the same film.
 */
@Composable
private fun FilmTicket(b: Block, showTitle: Boolean, meta: List<String>, by: String, has: Boolean, rating: Int) {
    fun v(k: String) = b.field(k)
    val hue by androidx.compose.runtime.produceState(seedOf(b.id) % 360f, b.path) { b.path?.let { pa -> hueOfPhoto(pa)?.let { value = it } } }
    val h0 = ((hue % 360f) + 360f) % 360f
    val dark = isAppDark()
    val block = androidx.compose.ui.graphics.Color.hsl(h0, if (dark) .45f else .55f, if (dark) .26f else .76f)
    val ink = androidx.compose.ui.graphics.Color.hsl(h0, .5f, if (dark) .94f else .1f)
    val mono = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .8.sp)
    val facts = listOf(
        "YEAR" to v("year"),
        (if (v("seasons").isNotEmpty()) "SEASONS" else "MINUTES") to (v("seasons").ifEmpty { v("runtime") }),
        "RATING" to if (rating > 0) "$rating / 5" else "",
        "STATUS" to (statusLabels(Kind.Film).getOrNull(STATUS_KEYS.indexOf(v("status"))) ?: ""),
    ).filter { it.second.isNotEmpty() }
    val genres = v("genre").split(",", "/").map { it.trim() }.filter { it.isNotEmpty() }
    val bars = androidx.compose.runtime.remember(b.id) { val r = java.util.Random(b.id.hashCode().toLong()); List(46) { 1 + r.nextInt(4) } }
    Column(Modifier.fillMaxWidth().clip(TicketShape(28.dp, 232.dp, 12.dp)).background(block)) {
        Row(Modifier.fillMaxWidth().height(232.dp).padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 16.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Text((if (v("series").isNotEmpty()) "SERIES" else "FILM") + " TICKET", style = mono, color = ink.copy(alpha = .75f))
                if (showTitle && b.title.isNotEmpty()) Text(b.title, style = flexStyle(30.sp, wght = 780, rond = 20f, lh = 1.02f), color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                if (by.isNotEmpty()) Text(by, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .85f), modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.weight(1f))
                if (genres.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.take(3).forEach { g -> Text(g, style = MaterialTheme.typography.labelMedium, color = ink, modifier = Modifier.clip(RoundedCornerShape(50)).background(ink.copy(alpha = .14f)).padding(horizontal = 10.dp, vertical = 4.dp), maxLines = 1) }
                }
            }
            if (has) {
                Spacer(Modifier.width(14.dp))
                val ratio by androidx.compose.runtime.produceState(2f / 3f, b.path) {
                    com.b72.keep_canvas.data.Images.load(b.path!!, 500)?.let { value = (it.width.toFloat() / it.height.coerceAtLeast(1)).coerceIn(.55f, .8f) }
                }
                PhotoImage(b.path!!, 500, false, block, Modifier.fillMaxHeight().aspectRatio(ratio).clip(RoundedCornerShape(18.dp)))
            }
        }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp)) {
            if (facts.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                facts.forEach { (k, x) -> Column { Text(k, style = mono.copy(fontSize = 10.sp), color = ink.copy(alpha = .65f)); Text(x, style = MaterialTheme.typography.titleSmall, color = ink) } }
            }
            androidx.compose.foundation.Canvas(Modifier.padding(top = 16.dp).fillMaxWidth().height(34.dp)) {
                var x = 0f
                val u = size.width / (bars.sumOf { it + 1 })
                for (n in bars) { drawRect(ink.copy(alpha = .85f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(n * u, size.height)); x += (n + 1) * u }
            }
        }
    }
}
