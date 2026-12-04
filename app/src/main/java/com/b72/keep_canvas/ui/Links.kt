package com.b72.keep_canvas.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.ui.platform.LocalContext
import com.b72.keep_canvas.data.EntHit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.b72.keep_canvas.data.Note

private val LINKS = Regex("""\[\[([^\]]{1,80})\]\]|https?://[^\s]+""")

/**
 * Text with live links: web addresses open in the browser, and [[Another note's title]] jumps to that note, which is how
 * notes get tied together by hand (the target also shows the link as a backlink under "Related").
 */
@Composable
fun rememberLinked(text: String, notes: List<Note>, accent: Color, onOpen: (String) -> Unit, finds: List<EntHit> = emptyList()): AnnotatedString {
    val open by rememberUpdatedState(onOpen)
    val ctx = LocalContext.current
    val keys = finds.map { "${it.kind}|${it.text}|${it.millis}" }
    return remember(text, notes, accent, keys) {
        val linked = buildAnnotatedString {
            var last = 0
            for (m in LINKS.findAll(text)) {
                append(text.substring(last, m.range.first))
                val wiki = m.groupValues[1]
                if (wiki.isNotEmpty()) {
                    val target = notes.firstOrNull { it.title.equals(wiki.trim(), ignoreCase = true) }
                    if (target != null) {
                        withLink(
                            LinkAnnotation.Clickable(
                                "note:${target.id}",
                                TextLinkStyles(SpanStyle(color = accent, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)),
                            ) { open(target.id) },
                        ) { append(wiki) }
                    } else append(m.value)
                } else {
                    withLink(LinkAnnotation.Url(m.value, TextLinkStyles(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)))) { append(m.value) }
                }
                last = m.range.last + 1
            }
            append(text.substring(last))
        }
        // what ML Kit found in the words is marked where it stands, and a tap hands it to the app that can use it
        buildAnnotatedString {
            append(linked)
            val taken = linked.getLinkAnnotations(0, linked.length)
            for ((r, h) in findRanges(linked.text, finds)) {
                if (taken.any { it.start <= r.last && r.first < it.end }) continue
                addLink(LinkAnnotation.Clickable("find:${r.first}", TextLinkStyles(findMark(accent))) { openFind(ctx, h) }, r.first, r.last + 1)
            }
        }
    }
}

/** How a find is marked, both while reading and while typing. */
fun findMark(accent: Color) = SpanStyle(background = accent.copy(alpha = .18f), textDecoration = TextDecoration.Underline)

/** Where each find stands in [text]: whole words only, longer finds first, never one over another. */
fun findRanges(text: String, finds: List<EntHit>): List<Pair<IntRange, EntHit>> {
    val out = ArrayList<Pair<IntRange, EntHit>>()
    for (h in finds.sortedByDescending { it.text.length }) {
        if (h.text.isBlank()) continue
        var at = text.indexOf(h.text)
        while (at >= 0) {
            val end = at + h.text.length
            val whole = (at == 0 || !text[at - 1].isLetterOrDigit()) && (end == text.length || !text[end].isLetterOrDigit())
            if (whole && out.none { (r, _) -> r.first < end && at <= r.last }) out.add((at until end) to h)
            at = text.indexOf(h.text, end)
        }
    }
    return out
}

/** A date goes to the calendar, an address to maps, a number to the dialler, a flight or parcel to a web search. */
private fun openFind(ctx: Context, h: EntHit) {
    fun view(u: String) = Intent(Intent.ACTION_VIEW, Uri.parse(u))
    val intent = when (h.kind) {
        "When" -> Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
            if (h.millis > 0) {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, h.millis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, h.millis + 3_600_000L)
            }
        }
        "Where" -> view("geo:0,0?q=" + Uri.encode(h.text))
        "Phone" -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(h.text)))
        "Email" -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + h.text))
        "Link" -> view(if (h.text.contains("://")) h.text else "https://" + h.text)
        else -> view("https://www.google.com/search?q=" + Uri.encode(h.text))
    }
    runCatching { ctx.startActivity(intent) }
}
