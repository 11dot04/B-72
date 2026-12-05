package com.b72.keep_canvas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.data.Block
import com.b72.keep_canvas.data.Fact
import com.b72.keep_canvas.data.Kind
import com.b72.keep_canvas.data.pairs
import com.b72.keep_canvas.data.posterFor

private fun caps(c: Color, s: Int = 11) = TextStyle(fontSize = s.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp, color = c)
private fun serif(s: Int, c: Color, italic: Boolean = true, lh: Float = 1.25f) =
    TextStyle(fontFamily = Serif, fontSize = s.sp, lineHeight = (s * lh).sp, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, color = c)

/** Quote, figure, details and smart-layout (zine) cards on the note page. */
@Composable
fun TplCard(b: Block, noteTitle: String, pal: NotePalette, modifier: Modifier = Modifier) {
    val fg = pal.fg
    val named = b.title.isNotEmpty() && b.title != noteTitle
    when (b.kind) {
        Kind.Quote -> {
            val ink = pal.bg
            val size = when { b.body.length < 70 -> 34; b.body.length < 160 -> 28; b.body.length < 320 -> 23; else -> 19 }
            Column(modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(fg).padding(24.dp)) {
                Text("“", style = serif(72, ink.copy(alpha = .6f), false, .7f))
                Text(b.body, style = serif(size, ink))
                if (named) Text("— ${b.title}", style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = .8f), modifier = Modifier.padding(top = 14.dp))
            }
        }
        Kind.Stat -> Column(modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(pal.primary.copy(alpha = .2f)).padding(24.dp)) {
            if (named) Text(b.title.uppercase(), style = caps(fg.copy(alpha = .7f), 12))
            Text(b.body, style = flexStyle(64.sp, wght = 820, wdth = 110f, rond = 30f, lh = 1f), color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
        Kind.Info -> Column(modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(fg.copy(alpha = .08f)).padding(22.dp)) {
            if (named) Text(b.title, style = serif(28, fg, false), modifier = Modifier.padding(bottom = 8.dp))
            for ((l, v) in pairs(b.body)) Column(Modifier.padding(vertical = 7.dp)) {
                if (l.isNotEmpty()) Text(l.uppercase(), style = caps(fg.copy(alpha = .6f)))
                Text(v, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = fg)
            }
        }
        else -> {
            val p = posterFor(if (b.title == noteTitle) "" else b.title, b)
            if (p.rows.size >= 2) Receipt(p, noteTitle, modifier) else SwissPoster(b.id, p, noteTitle, pal, modifier)
        }
    }
}

/** A till receipt: the title across the top, small facts, priced lines with dashed rules, a total. */
@Composable
private fun Receipt(p: com.b72.keep_canvas.data.Poster, noteTitle: String, modifier: Modifier) {
    val paper = Color(0xFFFBF7EE)
    val ink = Color(0xFF1B1713)
    val mono = FontFamily.Monospace
    @Composable fun rule() = androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(1.dp).padding(vertical = 0.dp)) {
        drawLine(ink.copy(alpha = .55f), androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(paper).padding(horizontal = 22.dp, vertical = 24.dp)) {
        Text(p.head.ifEmpty { noteTitle }.uppercase(), style = TextStyle(fontFamily = mono, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ink), modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        for (f in p.facts.take(3)) Text("${f.label}: ${f.value}", style = TextStyle(fontFamily = mono, fontSize = 12.sp, color = ink.copy(alpha = .7f)), modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(14.dp)); rule(); Spacer(Modifier.height(10.dp))
        for ((l, v) in p.rows) Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text(l, style = TextStyle(fontFamily = mono, fontSize = 14.sp, color = ink), modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(v, style = TextStyle(fontFamily = mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ink))
        }
        Spacer(Modifier.height(8.dp)); rule()
        p.big?.let { Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("TOTAL", style = TextStyle(fontFamily = mono, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ink), modifier = Modifier.weight(1f))
            Text(it.value, style = TextStyle(fontFamily = mono, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ink))
        } }
        Spacer(Modifier.height(14.dp)); rule()
        Text("THANK YOU", style = TextStyle(fontFamily = mono, fontSize = 12.sp, letterSpacing = 2.sp, color = ink.copy(alpha = .7f)), modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
