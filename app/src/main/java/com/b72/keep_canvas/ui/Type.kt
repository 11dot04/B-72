package com.b72.keep_canvas.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.b72.keep_canvas.R

private val families = HashMap<String, FontFamily>()

/** The journal profile's text face: Shantell Sans, when the build fetched it. Null makes the page keep the app's usual body font. */
val LocalJournalFont = androidx.compose.runtime.compositionLocalOf<FontFamily?> { null }
private var shantell: FontFamily? = null
private var shantellChecked = false

/** Shantell Sans as the "handwriting" face of the text toolbar (null when the build did not have it). */
object Hand { var family: FontFamily? = null }
fun journalFamily(ctx: android.content.Context): FontFamily? {
    if (!shantellChecked) {
        shantellChecked = true
        val id = ctx.resources.getIdentifier("shantellsans", "font", ctx.packageName)
        shantell = if (id == 0) null else runCatching {
            // the font's own axes give it a hand's unevenness: a little bounce in the baseline, a loosened, informal letterform. Both stay well inside what reads cleanly.
            fun f(w: FontWeight, wt: Int) = Font(id, w, variationSettings = FontVariation.Settings(FontVariation.weight(wt), FontVariation.Setting("BNCE", 25f), FontVariation.Setting("INFM", 55f), FontVariation.Setting("SPAC", 0f)))
            FontFamily(f(FontWeight.Normal, 400), f(FontWeight.Medium, 500), f(FontWeight.Bold, 700))
        }.getOrNull()
        Hand.family = shantell
    }
    return shantell
}

/**
 * Google Sans Flex is one variable file; each call picks a point on its axes and is cached,
 * because building a typeface per frame is what made the old animation stutter.
 * wght 1..1000, wdth 25..151, ROND 0..100, opsz 6..144, GRAD, slnt -10..0.
 */
fun flex(wght: Int = 400, wdth: Float = 100f, rond: Float = 0f, slnt: Float = 0f, grade: Float = 0f, opsz: Float? = null): FontFamily {
    val key = "$wght|${wdth.toInt()}|${rond.toInt()}|${slnt.toInt()}|${grade.toInt()}|${opsz?.toInt()}"
    return families.getOrPut(key) {
        val s = buildList {
            add(FontVariation.weight(wght))
            add(FontVariation.width(wdth.coerceIn(25f, 151f)))
            add(FontVariation.Setting("ROND", rond))
            add(FontVariation.Setting("GRAD", grade))
            add(FontVariation.slant(slnt))
            if (opsz != null) add(FontVariation.Setting("opsz", opsz.coerceIn(6f, 144f)))
        }
        FontFamily(Font(R.font.googlesansflex, FontWeight(wght), variationSettings = FontVariation.Settings(*s.toTypedArray())))
    }
}

/**
 * Roboto Flex, fetched by CI when it is reachable (the app falls back to Google Sans Flex without it). Thirteen axes; the ones used are
 * wght, wdth, opsz and GRAD for the usual things, plus XTRA (counter width, so a line can be fitted without thickening strokes) and
 * YTDE / YTAS (descender depth / ascender height, so a lowercase title can be tightened or given room without changing its size).
 */
object Rf {
    private var id = 0
    private val cache = HashMap<String, FontFamily>()
    fun init(ctx: android.content.Context) { if (id == 0) id = ctx.resources.getIdentifier("robotoflex", "font", ctx.packageName) }
    val ready get() = id != 0

    /**
     * [axes] are the parametric axes by name: XOPQ (thickness of vertical strokes), YOPQ (thickness of horizontal strokes), YTLC (lowercase
     * height), YTUC (capital height), YTAS (ascender), YTDE (descender), YTFI (figure height), XTRA (counter width).
     */
    fun family(wght: Int = 400, wdth: Float = 100f, opsz: Float = 14f, grad: Float = 0f, xtra: Float? = null, ytde: Float? = null, ytas: Float? = null, axes: Map<String, Float>? = null): FontFamily {
        if (id == 0) return flex(wght, wdth)
        // every request is pulled inside the safe envelope first, so no caller can reach the ends of an axis
        val w = wght.coerceIn(SAFE_WGHT.first, SAFE_WGHT.last)
        val x = wdth.coerceIn(if (w > 750) 60f else SAFE_WDTH.start, SAFE_WDTH.endInclusive)
        val key = "$w|${x.toInt()}|${opsz.toInt()}|${grad.toInt()}|${xtra?.toInt()}|${ytde?.toInt()}|${ytas?.toInt()}|${axes?.toSortedMap()}"
        return cache.getOrPut(key) {
            val s = buildList {
                add(FontVariation.weight(w)); add(FontVariation.width(x))
                add(FontVariation.Setting("opsz", opsz.coerceIn(8f, 144f))); add(FontVariation.Setting("GRAD", grad.coerceIn(SAFE["GRAD"]!!.first, SAFE["GRAD"]!!.second)))
                xtra?.let { add(FontVariation.Setting("XTRA", it.coerceIn(SAFE["XTRA"]!!.first, SAFE["XTRA"]!!.second))) }
                ytde?.let { add(FontVariation.Setting("YTDE", it.coerceIn(SAFE["YTDE"]!!.first, SAFE["YTDE"]!!.second))) }
                ytas?.let { add(FontVariation.Setting("YTAS", it.coerceIn(SAFE["YTAS"]!!.first, SAFE["YTAS"]!!.second))) }
                axes?.forEach { (k, v) ->
                    val r = SAFE[k] ?: RANGE[k] ?: return@forEach
                    add(FontVariation.Setting(k, v.coerceIn(r.first, r.second)))
                }
            }
            FontFamily(Font(id, FontWeight(w), variationSettings = FontVariation.Settings(*s.toTypedArray())))
        }
    }

    /**
     * Roboto Flex is delicate: at the ends of its axes strokes collide, counters close up, tall ascenders and deep descenders run into the
     * neighbouring lines. The envelope keeps each axis a margin inside its full range (and heavy weights off the narrowest widths).
     */
    private val SAFE_WGHT = 200..850
    private val SAFE_WDTH = 40f..130f
    private val SAFE = mapOf(
        "GRAD" to (-150f to 100f), "XTRA" to (345f to 580f), "YTDE" to (-285f to -125f), "YTAS" to (670f to 830f),
        "XOPQ" to (45f to 150f), "YOPQ" to (45f to 115f), "YTLC" to (430f to 550f), "YTUC" to (540f to 740f), "YTFI" to (580f to 770f),
    )

    private val RANGE = mapOf(
        "XOPQ" to (27f to 175f), "YOPQ" to (25f to 135f), "YTLC" to (416f to 570f), "YTUC" to (528f to 760f),
        "YTAS" to (649f to 854f), "YTDE" to (-305f to -98f), "YTFI" to (560f to 788f), "XTRA" to (323f to 603f),
    )
}

/** Like [flexStyle], but in Roboto Flex when it is there. Display sizes get the optical size to match. */
fun rflexStyle(size: TextUnit, wght: Int = 600, wdth: Float = 100f, lh: Float = 1.05f, grad: Float = 0f, ytde: Float? = null) =
    TextStyle(fontFamily = Rf.family(wght, wdth, size.value.coerceIn(8f, 144f), grad, ytde = ytde), fontSize = size, lineHeight = size * lh, letterSpacing = (-0.01).sp)

/** The script face: Playfair Display Italic at Bold, shipped with the app (the phone's own 'cursive' font is missing on many devices). */
val Script = FontFamily(Font(R.font.playfair_italic, FontWeight.Bold, FontStyle.Italic, variationSettings = FontVariation.Settings(FontVariation.weight(700))))

val Serif = FontFamily(
    Font(R.font.instrumentserif_regular, FontWeight.Normal),
    Font(R.font.instrumentserif_italic, FontWeight.Normal, FontStyle.Italic),
)

fun flexStyle(size: TextUnit, wght: Int = 600, wdth: Float = 100f, rond: Float = 0f, lh: Float = 1.05f) =
    TextStyle(fontFamily = flex(wght, wdth, rond), fontSize = size, lineHeight = size * lh, letterSpacing = (-0.01).sp)

/** Google Sans Flex plays the brand role (display, headline, title); body and labels stay plain. */
fun b72Typography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = flex(700, 112f, 40f), lineBreak = LineBreak.Heading),
        displayMedium = base.displayMedium.copy(fontFamily = flex(700, 108f, 40f), lineBreak = LineBreak.Heading),
        displaySmall = base.displaySmall.copy(fontFamily = flex(650, 104f, 30f), lineBreak = LineBreak.Heading),
        headlineLarge = base.headlineLarge.copy(fontFamily = flex(650, 100f, 30f), lineBreak = LineBreak.Heading),
        headlineMedium = base.headlineMedium.copy(fontFamily = flex(600, 100f, 30f), lineBreak = LineBreak.Heading),
        headlineSmall = base.headlineSmall.copy(fontFamily = flex(600, 100f, 20f), lineBreak = LineBreak.Heading),
        titleLarge = base.titleLarge.copy(fontFamily = flex(600, 100f, 20f), lineBreak = LineBreak.Heading),
        titleMedium = base.titleMedium.copy(fontFamily = flex(600, 100f, 10f), lineBreak = LineBreak.Heading),
        titleSmall = base.titleSmall.copy(fontFamily = flex(600, 100f, 10f), lineBreak = LineBreak.Heading),
        bodyLarge = base.bodyLarge.copy(fontFamily = flex(400, 100f, 0f), lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto),
        bodyMedium = base.bodyMedium.copy(fontFamily = flex(400, 100f, 0f), lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto),
        bodySmall = base.bodySmall.copy(fontFamily = flex(400, 100f, 0f), lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto),
        labelLarge = base.labelLarge.copy(fontFamily = flex(550, 100f, 0f)),
        labelMedium = base.labelMedium.copy(fontFamily = flex(550, 100f, 0f)),
        labelSmall = base.labelSmall.copy(fontFamily = flex(550, 100f, 0f)),
    )
}

/** The one heading every top-level tab uses: Material 3 display type with the count as a small label beside it. */
@androidx.compose.runtime.Composable
fun TabTitle(text: String, count: Int? = null, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, color: androidx.compose.ui.graphics.Color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface) {
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
        androidx.compose.material3.Text(text, style = androidx.compose.material3.MaterialTheme.typography.displaySmall, color = color)
        if (count != null) androidx.compose.material3.Text(
            "$count", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = color.copy(alpha = .55f),
            modifier = androidx.compose.ui.Modifier.padding(start = 10.dp, bottom = 6.dp),
        )
    }
}


/** The monospace face for code: Geist Mono when the project ships it (assets/fonts or res/font), the system monospace otherwise. */
object CodeFace {
    var family: FontFamily = FontFamily.Monospace
        private set
    fun init(ctx: android.content.Context) {
        val res = ctx.resources.getIdentifier("geist_mono", "font", ctx.packageName)
        if (res != 0) { family = runCatching { FontFamily(Font(res, FontWeight.Normal)) }.getOrDefault(family); return }
        for (n in listOf("GeistMono-Regular.ttf", "GeistMono[wght].ttf", "GeistMono.ttf", "geist_mono.ttf", "geistmono.ttf", "GeistMono-Variable.ttf")) {
            val ok = runCatching { ctx.assets.open("fonts/$n").close() }.isSuccess
            if (ok) { runCatching { family = FontFamily(android.graphics.Typeface.createFromAsset(ctx.assets, "fonts/$n")) }; return }
        }
    }
}
