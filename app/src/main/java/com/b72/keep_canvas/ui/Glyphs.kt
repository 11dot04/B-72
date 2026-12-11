package com.b72.keep_canvas.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Watermarks: a Noto Emoji (the one-colour font) drawn small and faint in the corner of a page, chosen from what the note is about. Only some notes get
 * one, picked by their id, so it stays a surprise; and nothing is drawn where the build has no font, since the coloured system emoji would look wrong.
 * Matching is careful on purpose: whole words only (with plurals and -ing/-ed), the title counting most, then tags, then the opening of the text,
 * and a glyph needs a clear score before it is used. No match is better than a wrong one.
 */
object Glyphs {
    private val table: List<Pair<List<String>, String>> = listOf(
        listOf("flower", "bloom", "garden", "bouquet", "florist", "petal", "tulip", "rose", "daisy", "blossom") to "\uD83C\uDF37",
        listOf("plant", "leaf", "nature", "hiking", "hike", "trail", "botanical", "succulent") to "\uD83C\uDF3F",
        listOf("tree", "forest", "woods", "wood") to "\uD83C\uDF32",
        listOf("coffee", "cafe", "espresso", "latte", "tea", "chai", "brew") to "\u2615",
        listOf("pasta", "noodle", "ramen", "soup", "biryani", "curry") to "\uD83C\uDF5C",
        listOf("cake", "baking", "dessert", "cookie", "pastry", "bread") to "\uD83C\uDF70",
        listOf("pizza") to "\uD83C\uDF55",
        listOf("burger") to "\uD83C\uDF54",
        listOf("recipe", "cooking", "dinner", "lunch", "breakfast", "kitchen", "ingredient") to "\uD83C\uDF73",
        listOf("grocery", "groceries", "supermarket") to "\uD83D\uDED2",
        listOf("wine", "beer", "cocktail", "whisky", "whiskey") to "\uD83C\uDF77",
        listOf("flight", "airport", "airline", "boarding", "passport", "visa", "layover") to "\u2708",
        listOf("train", "railway", "metro") to "\uD83D\uDE86",
        listOf("roadtrip", "highway", "petrol", "driving") to "\uD83D\uDE97",
        listOf("hotel", "hostel", "airbnb") to "\uD83C\uDFE8",
        listOf("beach", "ocean", "island", "surf", "swim", "snorkel") to "\uD83C\uDF0A",
        listOf("mountain", "summit", "glacier") to "\u26F0",
        listOf("camping", "tent", "campsite") to "\u26FA",
        listOf("movie", "film", "cinema", "trailer", "screenplay") to "\uD83C\uDFAC",
        listOf("song", "playlist", "album", "lyrics", "concert", "guitar", "melody", "chords") to "\uD83C\uDFB5",
        listOf("book", "novel", "library", "author", "paperback", "chapter") to "\uD83D\uDCD6",
        listOf("gym", "workout", "running", "marathon", "fitness", "yoga", "exercise", "cardio") to "\uD83C\uDFC3",
        listOf("cycling", "bicycle", "cyclist") to "\uD83D\uDEB2",
        listOf("football", "soccer") to "\u26BD",
        listOf("cricket") to "\uD83C\uDFCF",
        listOf("idea", "brainstorm", "concept", "invention") to "\uD83D\uDCA1",
        listOf("budget", "expense", "salary", "invoice", "savings", "finance", "mortgage", "taxes") to "\uD83D\uDCB0",
        listOf("birthday", "wedding", "anniversary", "celebration") to "\uD83C\uDF89",
        listOf("gift", "present") to "\uD83C\uDF81",
        listOf("doctor", "medicine", "hospital", "pharmacy", "dentist", "symptoms", "prescription") to "\uD83D\uDC8A",
        listOf("sleep", "insomnia", "dream", "lullaby") to "\uD83C\uDF19",
        listOf("meeting", "presentation", "deadline", "client", "quarterly", "agenda") to "\uD83D\uDCBC",
        listOf("code", "coding", "debug", "software", "javascript", "python", "kotlin", "github") to "\uD83D\uDCBB",
        listOf("exam", "lecture", "homework", "syllabus", "university", "revision", "thesis") to "\uD83C\uDF93",
        listOf("dog", "puppy") to "\uD83D\uDC15",
        listOf("cat", "kitten") to "\uD83D\uDC08",
        listOf("apartment", "landlord", "furniture", "decor", "renovation") to "\uD83C\uDFE0",
        listOf("photography", "camera", "lens", "photoshoot", "aperture") to "\uD83D\uDCF7",
        listOf("sketch", "painting", "watercolour", "watercolor", "illustration", "canvas") to "\uD83C\uDFA8",
        listOf("umbrella", "monsoon", "rainy", "rain") to "\u2614",
        listOf("snow", "snowfall", "winter") to "\u2744",
        listOf("gaming", "playstation", "xbox", "steam", "nintendo") to "\uD83C\uDFAE",
        listOf("valentine", "romantic", "anniversary") to "\uD83D\uDC97",
    )

    private fun words(s: String) = s.lowercase().split(Regex("[^a-z]+")).filter { it.length >= 3 }

    /** A whole-word match, allowing a plural or an -ing/-ed ending, so "trip" does not match "triple". */
    private fun hit(t: String, k: String) = t == k || t == k + "s" || t == k + "es" || t == k + "ing" || t == k + "ed" ||
        (k.endsWith("e") && (t == k.dropLast(1) + "ing" || t == k + "d")) || (k.endsWith("y") && t == k.dropLast(1) + "ies")

    /** The glyph that best fits, or null when nothing fits clearly. A title word is worth 4, a tag 3, and a word of the opening text up to 2 per keyword. */
    fun best(title: String, tags: List<String>, body: String): String? {
        val tt = words(title)
        val tg = tags.flatMap { words(it) }
        val bt = words(body.take(400))
        var pick: String? = null
        var top = 0
        for ((keys, g) in table) {
            var s = 0
            for (k in keys) {
                if (tt.any { hit(it, k) }) s += 4
                if (tg.any { hit(it, k) }) s += 3
                s += minOf(2, bt.count { hit(it, k) })
            }
            if (s > top) { top = s; pick = g }
        }
        return if (top >= 4) pick else null
    }

    /** A note's glyph: about half of the notes that have a clear one get it, decided by the note's id. */
    fun forNote(id: String, title: String, tags: List<String>, body: String): String? {
        val h = id.hashCode() and 0x7fffffff
        return if (h % 100 < 55) best(title, tags, body) else null
    }
}

/** The glyph at [size], in [color] (faint, for a watermark). Draws nothing when the font is not in the build. */
@Composable
fun GlyphMark(glyph: String, size: Dp, color: Color, modifier: Modifier = Modifier, weight: Int = 300) {
    val ctx = LocalContext.current
    val fam = remember { EmojiFont.family(ctx, weight) } ?: return
    Text(glyph, modifier, color = color, fontFamily = fam, fontSize = size.value.sp, lineHeight = size.value.sp, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Visible)
}

/** A sheet of dotted paper behind whatever is drawn on it. */
fun Modifier.dotGrid(color: Color, step: Dp = 14.dp): Modifier = drawBehind {
    val s = step.toPx()
    val r = 1.1.dp.toPx()
    var y = s / 2
    while (y < size.height) {
        var x = s / 2
        while (x < size.width) { drawCircle(color, r, Offset(x, y)); x += s }
        y += s
    }
}
