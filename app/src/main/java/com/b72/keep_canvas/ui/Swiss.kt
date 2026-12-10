package com.b72.keep_canvas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.b72.keep_canvas.data.Poster
import kotlin.math.max
import kotlin.math.min

/*
 * The smart-layout poster, set the Swiss editorial way: one flat sheet, one grotesque, flush-left on a grid, a very large
 * headline against very small captions, hairlines instead of boxes, and the empty space left empty.
 * Only the typography is Swiss: the colours are the app's own Material You ones and the corners are as round as the other cards.
 * The note page and the canvas cards draw from the same plan, so a card's height is exactly what gets drawn.
 */

private sealed class Part(val gap: Float) {
    class Rule(gap: Float) : Part(gap)
    class Meta(gap: Float, val left: String, val right: String, val style: TextStyle) : Part(gap)
    class Words(gap: Float, val text: String, val style: TextStyle, val width: Float, val maxLines: Int, val end: Boolean = false, val accent: Boolean = false) : Part(gap)
    class Line(gap: Float, val label: String, val value: String, val labelStyle: TextStyle, val valueStyle: TextStyle, val end: Boolean = false) : Part(gap)
}

class SwissPlan internal constructor(
    internal val body: List<Any>, internal val footer: List<Any>, internal val w: Float, internal val pad: Float, val height: Float, internal val id: String,
)

private val PLACE_LABELS = setOf("where", "destination", "place", "location", "venue", "city")

/** Sets out the poster for a sheet [w] pixels wide. [tight] is the canvas card: fewer facts and a short subtext. */
/** [maxH] (canvas cards) is the tallest the sheet may be: a long table then loses its last rows to a "+ n more" line, so nothing is cut off mid-row. */
fun swissPlan(id: String, p: Poster, noteTitle: String, w: Float, d: Density, tm: TextMeasurer, tight: Boolean = false, maxH: Float = Float.MAX_VALUE): SwissPlan {
    val pad = w * .065f
    val inner = max(1f, w - 2 * pad)

    fun style(px: Float, wght: Int, track: Float, lh: Float) = with(d) {
        TextStyle(
            fontFamily = Rf.family(wght, 100f, if (px > w * .08f) 96f else 14f), fontWeight = FontWeight(wght),
            fontSize = px.toSp(), lineHeight = (px * lh).toSp(), letterSpacing = track.em,
        )
    }
    fun measure(text: String, st: TextStyle, width: Float, maxLines: Int = Int.MAX_VALUE) =
        tm.measure(text, style = st, maxLines = maxLines, overflow = TextOverflow.Ellipsis, constraints = Constraints(maxWidth = max(1, width.toInt())))

    /** The largest size at which no word is broken and the lines stay within [maxLines]. */
    fun fit(text: String, width: Float, top: Float, floor: Float, maxLines: Int, wght: Int, track: Float, lh: Float): TextStyle {
        val ref = style(100f, wght, track, lh)
        val widest = text.split(Regex("""\s+""")).maxOfOrNull { tm.measure(it, style = ref, softWrap = false, maxLines = 1).size.width } ?: 1
        var px = max(floor, min(top, width * .97f / max(1, widest) * 100f))
        while (px > floor && measure(text, style(px, wght, track, lh), width).lineCount > maxLines) px *= .92f
        return style(max(px, floor), wght, track, lh)
    }

    val where = p.facts.firstOrNull { it.label.lowercase() in PLACE_LABELS && it.value.length <= 34 }
    var facts = p.facts.filter { it !== where }
    val hero = p.big ?: facts.firstOrNull { it.label.equals("When", true) }
    facts = facts.filter { it !== hero }
    var rest = p.rest.trim()
    var head = p.head.trim()
    // a few words and nothing else: they are the poster
    if (head.isEmpty() && rest.length in 1..90) { head = rest.replace('\n', ' '); rest = "" }
    if (head.isEmpty() && hero == null && facts.isEmpty()) head = noteTitle

    val small = style(w * .03f, 600, .02f, 1.15f)
    val label = style(w * .03f, 500, .01f, 1.2f)
    val value = style(w * .047f, 700, -.015f, 1.1f)
    val parts = ArrayList<Part>()
    parts += Part.Meta(0f, "( ${(where?.value ?: "Note").uppercase()} )", "B-72", small)
    parts += Part.Rule(w * .022f)
    if (head.isNotEmpty()) {
        val shown = if (head.length <= 60) head.uppercase() else head
        val st = fit(shown, inner, w * .25f, w * .08f, 4, 800, -.045f, .92f)
        parts += Part.Words(w * .035f, shown, st, inner, if (tight) 4 else 8)
    }
    hero?.let { f ->
        parts += Part.Words(w * .085f, f.label.uppercase(), small, inner, 1)
        // several dates or a day and a time each take a line of their own, stepping from one edge to the other
        val bits = f.value.split(" · ", " & ").map { it.trim() }.filter { it.isNotEmpty() }.take(3)
        bits.forEachIndexed { i, bit ->
            val st = fit(bit, inner, w * .19f, w * .075f, 2, 500, -.04f, .98f)
            parts += Part.Words(if (i == 0) w * .01f else 0f, bit, st, inner, 3, end = i % 2 == 1, accent = true)
        }
    }
    val shownFacts = if (tight) facts.take(3) else facts
    if (shownFacts.isNotEmpty() || p.rows.isNotEmpty()) parts += Part.Rule(w * .07f)
    shownFacts.forEach { parts += Part.Line(w * .022f, it.label, it.value, label, value); parts += Part.Rule(w * .022f) }
    val top = ArrayList(parts)

    val foot = ArrayList<Part>()
    if (rest.isNotEmpty()) {
        val short = rest.length <= 110
        val shown = if (short) rest.uppercase() else rest
        val st = if (short) style(w * .047f, 750, -.02f, 1.02f) else style(w * .038f, 500, -.005f, 1.22f)
        foot += Part.Words(w * .12f, shown, st, inner * .74f, if (tight) 4 else Int.MAX_VALUE)
    }

    fun heightOf(part: Part): Float = part.gap + when (part) {
        is Part.Rule -> max(1f, w * .0022f)
        is Part.Meta -> measure(part.right, part.style, inner, 1).size.height.toFloat()
        is Part.Words -> measure(part.text, part.style, part.width, part.maxLines).size.height.toFloat()
        is Part.Line -> max(measure(part.label, part.labelStyle, inner * .3f, 2).size.height, measure(part.value, part.valueStyle, inner * .7f, 3).size.height).toFloat()
    }
    fun total(ps: List<Part>) = 2 * pad + (ps + foot).sumOf { heightOf(it).toDouble() }.toFloat()
    fun withRows(k: Int): List<Part> {
        val ps = ArrayList(top)
        p.rows.take(k).forEach { (l, v) -> ps += Part.Line(w * .022f, l, v, label, value, end = true); ps += Part.Rule(w * .022f) }
        if (k < p.rows.size) ps += Part.Words(w * .022f, "+ ${p.rows.size - k} MORE", small, inner, 1)
        return ps
    }
    var shown = p.rows.size
    var all = withRows(shown)
    while (tight && shown > 0 && total(all) > maxH) { shown--; all = withRows(shown) }
    // an upright sheet at the least, so there is room to breathe
    return SwissPlan(all, foot, w, pad, max(total(all), w * (if (tight) 1.05f else 1.2f)), id)
}

/** Draws a plan. The subtext and anything after it sits at the foot of the sheet. */
@Composable
fun SwissSheet(plan: SwissPlan, paper: Color, ink: Color, accent: Color, modifier: Modifier = Modifier, corner: Dp = 0.dp) {
    val d = LocalDensity.current
    fun dp(px: Float) = with(d) { px.toDp() }
    val inner = plan.w - 2 * plan.pad

    @Composable
    fun draw(part: Part) {
        if (part.gap > 0f) Spacer(Modifier.height(dp(part.gap)))
        when (part) {
            is Part.Rule -> Box(Modifier.fillMaxWidth().height(dp(max(1f, plan.w * .0022f))).background(ink))
            is Part.Meta -> Row(Modifier.fillMaxWidth()) {
                Text(part.left, style = part.style, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(part.right, style = part.style, color = ink, maxLines = 1)
            }
            is Part.Words -> Text(
                part.text, style = part.style, color = if (part.accent) accent else ink, maxLines = part.maxLines, overflow = TextOverflow.Ellipsis,
                textAlign = if (part.end) TextAlign.End else TextAlign.Start, modifier = Modifier.width(dp(part.width)),
            )
            is Part.Line -> Row(Modifier.fillMaxWidth()) {
                Text(part.label, style = part.labelStyle, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(dp(inner * .3f)))
                Text(part.value, style = part.valueStyle, color = ink, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = if (part.end) TextAlign.End else TextAlign.Start, modifier = Modifier.weight(1f))
            }
        }
    }

    Column(modifier.fillMaxWidth().heightIn(min = dp(plan.height)).clip(RoundedCornerShape(corner)).background(paper).padding(dp(plan.pad))) {
        for (part in plan.body) draw(part as Part)
        Spacer(Modifier.weight(1f))
        for (part in plan.footer) draw(part as Part)
    }
}

/** The poster on the note page, as wide as the page gives it. */
@Composable
fun SwissPoster(id: String, p: Poster, noteTitle: String, pal: NotePalette, modifier: Modifier = Modifier) {
    val d = LocalDensity.current
    val tm = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = constraints.maxWidth.toFloat()
        val key = "${p.head}|${p.big?.value}|${p.facts.joinToString { it.label + it.value }}|${p.rest}"
        SwissSheet(
            remember(id, key, noteTitle, w, d) { swissPlan(id, p, noteTitle, w, d, tm) },
            paper = pal.fg, ink = pal.bg, accent = pal.primary, corner = 32.dp,
        )
    }
}
