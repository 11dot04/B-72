@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.b72.keep_canvas.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.Note
import java.util.Calendar

/** Everything the page says, counted once from the notes. */
private class Tally(
    val notes: Int, val words: Int, val photos: Int, val tags: Int, val days: Int, val thisMonth: Int,
    val months: List<Pair<String, Int>>, val kinds: List<Pair<String, Int>>, val weekdays: List<Int>,
    val topTags: List<Pair<String, Int>>, val longest: Pair<String, Int>?,
)

private fun wordsIn(s: String) = s.split(Regex("\\s+")).count { it.isNotBlank() }

private fun tally(all: List<Note>): Tally {
    val now = Calendar.getInstance()
    val mk = { c: Calendar -> c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH) }
    val nowKey = mk(now)
    val perMonth = IntArray(12)
    val perDay = IntArray(7)
    var words = 0; var photos = 0; var thisMonth = 0
    var oldest = Long.MAX_VALUE
    var longest: Pair<String, Int>? = null
    val kinds = linkedMapOf("Text" to 0, "Photos" to 0, "Checklists" to 0, "Quotes" to 0, "Links" to 0, "Films" to 0, "Books" to 0, "Tracks" to 0, "Recipes" to 0, "Recordings" to 0)
    val tagCount = HashMap<String, Int>()
    for (n in all) {
        val millis = n.id.toLongOrNull()?.div(1000)
        if (millis != null && millis > 0) {
            oldest = minOf(oldest, millis)
            val c = Calendar.getInstance().apply { timeInMillis = millis }
            val back = nowKey - mk(c)
            if (back in 0..11) perMonth[11 - back]++
            if (back == 0) thisMonth++
            perDay[(c.get(Calendar.DAY_OF_WEEK) + 5) % 7]++   // Monday first
        }
        var w = 0
        for (b in n.blocks) {
            w += wordsIn(b.body) + wordsIn(b.title)
            val key = when (b.kind) {
                Kind.Text -> if (b.body.isNotBlank()) "Text" else null
                Kind.Photo -> "Photos"; Kind.Checklist -> "Checklists"; Kind.Quote -> "Quotes"; Kind.Link -> "Links"
                Kind.Film -> "Films"; Kind.Book -> "Books"; Kind.Track -> "Tracks"; Kind.Recipe -> "Recipes"; Kind.Audio -> "Recordings"
                else -> null
            }
            if (key != null) kinds[key] = (kinds[key] ?: 0) + 1
            if (b.kind == Kind.Photo) photos++
        }
        words += w
        if (w > (longest?.second ?: 0)) longest = (n.title.ifBlank { n.snippet(40) }.ifBlank { "Untitled" }) to w
        for (t in n.tags) tagCount[t] = (tagCount[t] ?: 0) + 1
    }
    val names = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    val months = (0 until 12).map { i ->
        val c = Calendar.getInstance().apply { add(Calendar.MONTH, i - 11) }
        names[c.get(Calendar.MONTH)] to perMonth[i]
    }
    val days = if (oldest == Long.MAX_VALUE) 0 else ((System.currentTimeMillis() - oldest) / 86_400_000L).toInt()
    return Tally(
        all.size, words, photos, tagCount.size, days, thisMonth, months,
        kinds.filter { it.value > 0 }.toList().sortedByDescending { it.second }, perDay.toList(),
        tagCount.toList().sortedByDescending { it.second }.take(6), longest,
    )
}

/**
 * The statistics page: the same Swiss type and the same counts, drawn with Material 3 Expressive parts. Figures sit in rounded tiles in the
 * theme's three accent roles, the charts are pill-shaped bars that grow in with the motion scheme (tap one to read it), the mix of what the
 * notes hold is a ring with round caps, and the leading category is a wavy line while the rest are thick and flat.
 */
@Composable
fun StatsPage(notes: List<Note>) {
    val cs = MaterialTheme.colorScheme
    val t = remember(notes) { tally(notes) }
    val ink = cs.onSurface
    val label = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Medium)
    val margin = 20.dp

    // grows from nothing to its value the first time it is shown, on the app's own spatial spring
    @Composable fun rise(target: Float): Float {
        var go by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { go = true }
        val v by animateFloatAsState(if (go) target else 0f, MaterialTheme.motionScheme.defaultSpatialSpec<Float>(), label = "rise")
        return v
    }

    @Composable fun Heading(no: String, title: String) {
        Row(Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                Text(no, style = label, color = cs.onSecondaryContainer)
            }
            Text(title.uppercase(), style = label, color = ink, modifier = Modifier.padding(start = 12.dp))
        }
    }

    @Composable fun Tile(container: Color, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
        Box(modifier.clip(shape).background(container).padding(18.dp)) { content() }
    }

    @Composable fun Figure(value: String, name: String, on: Color, modifier: Modifier = Modifier) {
        Column(modifier) {
            Text(value, style = flexStyle(40.sp, wght = 720, wdth = 90f, lh = 1f), color = on)
            Text(name.uppercase(), style = label, color = on.copy(alpha = .78f), modifier = Modifier.padding(top = 4.dp))
        }
    }

    // a smooth line through the months; markers sit on it, and the chosen one grows, takes a gap ring and carries its value
    @Composable fun Trend(values: List<Pair<String, Int>>, plotH: Dp) {
        val top = (values.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        val n = values.size
        var sel by remember(values) { mutableIntStateOf(values.indexOfFirst { it.second == top }.coerceAtLeast(0)) }
        val grow = rise(1f)
        val lineColor = cs.primary
        val plotTop = 58.dp
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(plotTop + plotH + 56.dp).pointerInput(n) {
                detectTapGestures { o -> sel = (o.x / size.width * n).toInt().coerceIn(0, n - 1) }
            },
        ) {
            val slot = maxWidth / n
            fun cy(v: Int): Dp = plotTop + plotH * (1f - v.toFloat() / top * grow)
            Canvas(Modifier.fillMaxSize()) {
                val path = Path()
                values.forEachIndexed { i, (_, v) ->
                    val x = (slot * (i + .5f)).toPx()
                    val y = cy(v).toPx()
                    if (i == 0) path.moveTo(x, y) else {
                        val px = (slot * (i - .5f)).toPx()
                        val py = cy(values[i - 1].second).toPx()
                        val mx = (px + x) / 2
                        path.cubicTo(mx, py, mx, y, x, y)
                    }
                }
                drawPath(path, lineColor, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            values.forEachIndexed { i, (name, v) ->
                val on = i == sel
                val r = if (on) 19.dp else 6.dp
                val cx = slot * (i + .5f)
                Box(
                    Modifier.offset(x = cx - r, y = cy(v) - r).size(r * 2).clip(CircleShape).background(cs.primary)
                        .then(if (on) Modifier.border(4.dp, cs.surfaceContainerLow, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { if (on) Text("$v", style = flexStyle(15.sp, wght = 760, wdth = 90f, lh = 1f), color = cs.onPrimary) }
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = cx - 15.dp).size(30.dp)
                        .clip(CircleShape).background(if (on) cs.tertiaryContainer else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Text(name, style = label, color = if (on) cs.onTertiaryContainer else cs.onSurfaceVariant, textAlign = TextAlign.Center) }
            }
        }
    }

    // seven round marks in a row: each grows with its day's count, and the chosen day takes the tertiary colour and shows its value
    @Composable fun Dots(values: List<Pair<String, Int>>, biggest: Dp) {
        val top = (values.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        var sel by remember(values) { mutableIntStateOf(values.indexOfFirst { it.second == top }.coerceAtLeast(0)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            values.forEachIndexed { i, (name, v) ->
                val on = i == sel
                val grow = rise(v.toFloat() / top)
                val size = 20.dp + (biggest - 20.dp) * grow
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable { sel = i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(biggest), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(size).clip(CircleShape).background(if (on) cs.tertiary else cs.secondaryContainer))
                        if (on) Text("$v", style = flexStyle(20.sp, wght = 760, wdth = 90f, lh = 1f), color = cs.onTertiary)
                    }
                    Text(name, style = label, color = if (on) cs.tertiary else cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                }
            }
        }
    }

    // ranked pills: an icon and the name inside the bar, the count in a round badge at the tip; the bar is never narrower than what it holds,
    // and each row takes the next accent role
    @Composable fun Bars(rows: List<Pair<String, Int>>, fills: List<Pair<Color, Color>>, icons: Map<String, ImageVector> = emptyMap()) {
        val top = (rows.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { i, (name, v) ->
                val f = rise(v.toFloat() / top)
                val (bg, on) = fills[i % fills.size]
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    Box(Modifier.widthIn(min = maxWidth * f.coerceIn(0f, 1f)).height(52.dp).clip(CircleShape).background(bg)) {
                        Row(Modifier.align(Alignment.CenterStart).padding(start = 18.dp, end = 58.dp), verticalAlignment = Alignment.CenterVertically) {
                            icons[name]?.let { Icon(it, null, Modifier.padding(end = 10.dp).size(22.dp), tint = on) }
                            Text(name, style = MaterialTheme.typography.titleMedium, color = on, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(40.dp).clip(CircleShape).background(on), contentAlignment = Alignment.Center) {
                            Text("$v", style = flexStyle(18.sp, wght = 740, wdth = 90f, lh = 1f), color = bg)
                        }
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(cs.surface)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = margin).padding(top = 64.dp, bottom = NavInset)) {
            Text("B-72", style = label, color = cs.onSurfaceVariant)
            Text("Statistics", style = flexStyle(56.sp, wght = 800, wdth = 85f, lh = .95f), color = ink, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(28.dp))

            // the big count in a tile with a cookie-shaped mark behind it, words and photos in two smaller ones
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1.35f).fillMaxHeight().clip(RoundedCornerShape(topStart = 48.dp, topEnd = 16.dp, bottomEnd = 48.dp, bottomStart = 16.dp)).background(cs.primaryContainer).padding(22.dp)) {
                    Column(Modifier.align(Alignment.BottomStart)) {
                        Text("%,d".format(t.notes), style = flexStyle(88.sp, wght = 800, wdth = 82f, lh = .9f), color = cs.onPrimaryContainer)
                        Text("NOTES AND LIBRARY ITEMS", style = label, color = cs.onPrimaryContainer.copy(alpha = .78f), modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(190.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile(cs.secondaryContainer, RoundedCornerShape(28.dp), Modifier.fillMaxWidth().weight(1f)) { Figure("%,d".format(t.words), "Words", cs.onSecondaryContainer) }
                    Tile(cs.tertiaryContainer, RoundedCornerShape(28.dp), Modifier.fillMaxWidth().weight(1f)) { Figure("%,d".format(t.photos), "Photos", cs.onTertiaryContainer) }
                }
            }

            Heading("01", "Over time")
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 10.dp, bottomEnd = 10.dp), Modifier.weight(1f).fillMaxHeight()) { Figure("${t.thisMonth}", "This month", ink) }
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(10.dp), Modifier.weight(1f).fillMaxHeight()) { Figure("%,d".format(t.days), "Days in", ink) }
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 28.dp, bottomEnd = 28.dp), Modifier.weight(1f).fillMaxHeight()) { Figure("${t.tags}", "Tags", ink) }
            }
            Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column {
                    Text("NOTES MADE, LAST TWELVE MONTHS", style = label, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
                    Trend(t.months, 96.dp)
                }
            }

            val kindIcons = mapOf(
                "Photos" to Icons.Rounded.AddPhotoAlternate, "Text" to Icons.Rounded.EditNote, "Links" to Icons.Rounded.Link, "Tracks" to Icons.Rounded.MusicNote,
                "Films" to Icons.Rounded.Movie, "Recipes" to Icons.Rounded.LocalDining, "Checklists" to Icons.Rounded.Checklist, "Quotes" to Icons.Rounded.FormatQuote,
                "Books" to Icons.Rounded.MenuBook, "Recordings" to Icons.Rounded.Mic,
            )
            val accents = listOf(cs.primary to cs.onPrimary, cs.tertiary to cs.onTertiary, cs.secondaryContainer to cs.onSecondaryContainer, cs.primaryContainer to cs.onPrimaryContainer, cs.tertiaryContainer to cs.onTertiaryContainer, cs.secondary to cs.onSecondary)
            Heading("02", "What is in them")
            Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                Column {
                    Bars(t.kinds, accents, kindIcons)
                }
            }

            Heading("03", "Which days")
            val names = listOf("M", "T", "W", "T", "F", "S", "S")
            val full = listOf("Mondays", "Tuesdays", "Wednesdays", "Thursdays", "Fridays", "Saturdays", "Sundays")
            val busiest = t.weekdays.indices.maxByOrNull { t.weekdays[it] }
            Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                Column {
                    if (busiest != null && t.weekdays[busiest] > 0) Text(full[busiest], style = flexStyle(40.sp, wght = 700, wdth = 90f, lh = 1f), color = ink)
                    Text("THE DAY MOST NOTES BEGIN ON", style = label, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
                    Dots(t.weekdays.mapIndexed { i, v -> names[i] to v }, 56.dp)
                }
            }

            if (t.topTags.isNotEmpty()) {
                Heading("04", "Tags")
                Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                    Bars(t.topTags.map { "#${it.first}" to it.second }, accents.drop(1) + accents.take(1))
                }
            }
            t.longest?.let { (name, w) ->
                Heading(if (t.topTags.isNotEmpty()) "05" else "04", "The longest")
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(cs.tertiaryContainer).padding(24.dp)) {
                    Column {
                        Text(name, style = flexStyle(30.sp, wght = 700, wdth = 92f, lh = 1.05f), color = cs.onTertiaryContainer, maxLines = 3)
                        Text("%,d WORDS".format(w), style = label, color = cs.onTertiaryContainer.copy(alpha = .78f), modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            Text("Counted on this phone. Nothing here leaves it.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 36.dp))
        }
    }
}
