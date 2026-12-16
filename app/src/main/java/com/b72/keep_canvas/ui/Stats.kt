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

    // pill-shaped columns: the chosen one (the tallest to begin with) takes the primary colour and shows its value above it
    @Composable fun Pills(values: List<Pair<String, Int>>, height: Dp) {
        val top = (values.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        var sel by remember(values) { mutableIntStateOf(values.indexOfFirst { it.second == top }.coerceAtLeast(0)) }
        Row(Modifier.fillMaxWidth().height(height + 58.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            values.forEachIndexed { i, (name, v) ->
                val on = i == sel
                val h = rise(v.toFloat() / top)
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).clickable { sel = i },
                    verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) { if (on) Text("$v", style = label, color = cs.primary) }
                    Box(
                        Modifier.fillMaxWidth().height((height * h).coerceAtLeast(14.dp)).clip(RoundedCornerShape(50))
                            .background(if (on) cs.primary else cs.secondaryContainer),
                    )
                    Box(
                        Modifier.padding(top = 8.dp).size(26.dp).clip(CircleShape).background(if (on) cs.primaryContainer else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { Text(name, style = label, color = if (on) cs.onPrimaryContainer else cs.onSurfaceVariant, textAlign = TextAlign.Center) }
                }
            }
        }
    }

    // a ring of what the notes hold, in round-capped arcs with gaps between them
    @Composable fun Ring(parts: List<Pair<String, Int>>, colors: List<Color>, centre: String) {
        val total = parts.sumOf { it.second }.coerceAtLeast(1)
        val grow = rise(1f)
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 22.dp.toPx()
                val inset = w / 2
                var from = -90f
                val gap = 7f
                parts.forEachIndexed { i, (_, v) ->
                    val sweep = (360f * v / total * grow - gap).coerceAtLeast(.5f)
                    drawArc(colors[i % colors.size], from + gap / 2, sweep, false, Offset(inset, inset), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                    from += 360f * v / total * grow
                }
            }
            Text(centre, style = flexStyle(30.sp, wght = 740, wdth = 90f, lh = 1f), color = ink)
        }
    }

    // one row of a ranked list: name and count, then a thick rounded bar (the leader's is wavy)
    @Composable fun Ranked(rows: List<Pair<String, Int>>, accent: Color, accentSoft: Color) {
        val top = (rows.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            rows.forEachIndexed { i, (name, v) ->
                val f = rise(v.toFloat() / top)
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Text(name, style = MaterialTheme.typography.titleMedium, color = ink, modifier = Modifier.weight(1f))
                        Text("$v", style = flexStyle(22.sp, wght = 680, wdth = 90f, lh = 1f), color = if (i == 0) accent else ink)
                    }
                    if (i == 0) LinearWavyProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = accent, trackColor = accentSoft)
                    else Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(accentSoft)) {
                        Box(Modifier.fillMaxWidth(f.coerceIn(.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(accent.copy(alpha = .85f)))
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
                Box(Modifier.weight(1.35f).fillMaxHeight().clip(RoundedCornerShape(40.dp)).background(cs.primaryContainer).padding(22.dp)) {
                    Box(Modifier.align(Alignment.TopEnd).size(84.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(cs.primary.copy(alpha = .22f)))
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 10.dp, bottomEnd = 10.dp), Modifier.weight(1f)) { Figure("${t.thisMonth}", "This month", ink) }
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(10.dp), Modifier.weight(1f)) { Figure("%,d".format(t.days), "Days in", ink) }
                Tile(cs.surfaceContainerHigh, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 28.dp, bottomEnd = 28.dp), Modifier.weight(1f)) { Figure("${t.tags}", "Tags", ink) }
            }
            Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Column {
                    Text("NOTES MADE, LAST TWELVE MONTHS", style = label, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
                    Pills(t.months, 110.dp)
                }
            }

            Heading("02", "What is in them")
            Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                Column {
                    val shown = t.kinds.take(4)
                    val other = t.kinds.drop(4).sumOf { it.second }
                    val parts = if (other > 0) shown + ("Other" to other) else shown
                    val ringColors = listOf(cs.primary, cs.tertiary, cs.secondary, cs.primaryContainer, cs.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ring(parts, ringColors, "%,d".format(t.kinds.sumOf { it.second }))
                        Column(Modifier.padding(start = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            parts.forEachIndexed { i, (name, v) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(ringColors[i % ringColors.size]))
                                    Text(name, style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(start = 10.dp).weight(1f, fill = false))
                                    Text("  $v", style = label, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Ranked(t.kinds, cs.primary, cs.primaryContainer.copy(alpha = .5f))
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
                    Pills(t.weekdays.mapIndexed { i, v -> names[i] to v }, 84.dp)
                }
            }

            if (t.topTags.isNotEmpty()) {
                Heading("04", "Tags")
                Tile(cs.surfaceContainerLow, RoundedCornerShape(32.dp), Modifier.fillMaxWidth()) {
                    Ranked(t.topTags.map { "#${it.first}" to it.second }, cs.tertiary, cs.tertiaryContainer.copy(alpha = .5f))
                }
            }
            t.longest?.let { (name, w) ->
                Heading(if (t.topTags.isNotEmpty()) "05" else "04", "The longest")
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(cs.tertiaryContainer).padding(24.dp)) {
                    Box(Modifier.align(Alignment.TopEnd).size(64.dp).clip(MaterialShapes.Flower.toShape()).background(cs.tertiary.copy(alpha = .22f)))
                    Column(Modifier.padding(end = 40.dp)) {
                        Text(name, style = flexStyle(30.sp, wght = 700, wdth = 92f, lh = 1.05f), color = cs.onTertiaryContainer, maxLines = 3)
                        Text("%,d WORDS".format(w), style = label, color = cs.onTertiaryContainer.copy(alpha = .78f), modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            Text("Counted on this phone. Nothing here leaves it.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 36.dp))
        }
    }
}
