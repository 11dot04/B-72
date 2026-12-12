package com.b72.keep_canvas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Allkin (OFL), a font of 195 hand gestures kept on private-use code points; the file is res/font/allkin.ttf. */
val AllkinGlyphs: List<Pair<Int, String>> = listOf(
    0xE000 to "Drink",
    0xE001 to "Eat",
    0xE002 to "Sleep",
    0xE003 to "Medicine",
    0xE004 to "Healthcare",
    0xE005 to "Hygiene",
    0xE006 to "Air",
    0xE007 to "Shelter",
    0xE008 to "Safe",
    0xE009 to "Warmth",
    0xE00A to "Help",
    0xE00B to "Power",
    0xE00D to "Yes",
    0xE00E to "No",
    0xE00F to "Please",
    0xE010 to "Ok",
    0xE011 to "Agree china",
    0xE012 to "Alone",
    0xE013 to "Bye asia",
    0xE014 to "Bye india",
    0xE015 to "Bye western",
    0xE016 to "Cannothear",
    0xE017 to "Celebrate",
    0xE018 to "Come western",
    0xE019 to "Come japan",
    0xE01A to "Connection",
    0xE01B to "Empowerment",
    0xE01C to "Enemy",
    0xE01D to "Exchange",
    0xE01E to "Faster",
    0xE01F to "Friend uk us",
    0xE020 to "Friend france",
    0xE021 to "Friend spain",
    0xE022 to "Happy",
    0xE023 to "Hello",
    0xE024 to "Leave",
    0xE025 to "Listen",
    0xE026 to "Look",
    0xE027 to "Me",
    0xE028 to "Move",
    0xE029 to "Pause",
    0xE02A to "Payment",
    0xE02B to "Payment japan",
    0xE02C to "Phone",
    0xE02D to "Promise",
    0xE02E to "Protection",
    0xE02F to "Quiet",
    0xE030 to "Respect asia",
    0xE031 to "Slower",
    0xE032 to "Solidarity",
    0xE033 to "Sorry",
    0xE034 to "Speak",
    0xE035 to "Speakdown",
    0xE036 to "Speakup",
    0xE037 to "Support",
    0xE038 to "Thankyou western",
    0xE039 to "Thankyou asia",
    0xE03A to "Together",
    0xE03B to "Us",
    0xE03C to "Victory",
    0xE03D to "Wait",
    0xE03E to "Welcome india",
    0xE03F to "Welcome western",
    0xE040 to "What",
    0xE041 to "What italy",
    0xE042 to "When",
    0xE043 to "Where",
    0xE044 to "Win",
    0xE045 to "Work",
    0xE046 to "Write",
    0xE047 to "You",
    0xE048 to "You rock",
    0xE049 to "Aggressiveness",
    0xE04A to "Altruism",
    0xE04B to "Anticipation",
    0xE04C to "Anxious",
    0xE04D to "Boredom",
    0xE04E to "Calm",
    0xE04F to "Cold",
    0xE050 to "Confidence",
    0xE051 to "Confusion",
    0xE052 to "Contempt",
    0xE053 to "Curious",
    0xE054 to "Disapproval",
    0xE055 to "Disgust",
    0xE056 to "Distrust",
    0xE057 to "Fear",
    0xE058 to "Flourishing",
    0xE059 to "Forgiveness",
    0xE05A to "Gratitude",
    0xE05B to "Grief",
    0xE05C to "Guilt",
    0xE05D to "Heart (western)",
    0xE05E to "Heart (korea)",
    0xE05F to "Hope",
    0xE060 to "Hug",
    0xE061 to "Hurt",
    0xE062 to "Joy",
    0xE063 to "Liberation",
    0xE064 to "Love",
    0xE065 to "Luck",
    0xE066 to "Luck germany",
    0xE067 to "Optimism",
    0xE068 to "Pain",
    0xE069 to "Purity",
    0xE06A to "Relief",
    0xE06B to "Serenity",
    0xE06C to "Shock",
    0xE06D to "Shyness",
    0xE06E to "Stress",
    0xE06F to "Surprise",
    0xE070 to "Trust",
    0xE071 to "Uncertainty",
    0xE072 to "Upset",
    0xE073 to "Attack",
    0xE074 to "Break",
    0xE075 to "Build",
    0xE076 to "Captured",
    0xE077 to "Crouch",
    0xE078 to "Death western",
    0xE079 to "Death italy",
    0xE07A to "Evacuate",
    0xE07B to "Explosion",
    0xE07C to "Fight",
    0xE07D to "Freeze",
    0xE07E to "Getout",
    0xE07F to "Hurry",
    0xE080 to "Protect",
    0xE081 to "Protest",
    0xE082 to "Regroup",
    0xE083 to "Retaliate",
    0xE084 to "Surrender",
    0xE085 to "Tool",
    0xE086 to "Transport air",
    0xE087 to "Transport ground",
    0xE088 to "Vehicle",
    0xE089 to "Walk run",
    0xE08A to "Weapon",
    0xE08B to "Withdraw",
    0xE08C to "Agreement",
    0xE08D to "Applause",
    0xE08E to "Perfect",
    0xE08F to "Perfect italy",
    0xE090 to "Chill",
    0xE091 to "Clarifying",
    0xE092 to "Directresponse",
    0xE093 to "Disagreement",
    0xE094 to "Feelingbetter",
    0xE095 to "Feelingunderstood",
    0xE096 to "Hardblock",
    0xE097 to "Haveaquestion",
    0xE098 to "Oppose",
    0xE099 to "Play",
    0xE09A to "Pointofprocess",
    0xE09B to "Precision",
    0xE09C to "Silence",
    0xE09D to "Veto",
    0xE09E to "Wanttoadd",
    0xE09F to "Wanttotalk",
    0xE0A0 to "One europe",
    0xE0A1 to "One us china",
    0xE0A2 to "One japan",
    0xE0A3 to "Two europe",
    0xE0A4 to "Two us china",
    0xE0A5 to "Two japan",
    0xE0A6 to "Three europe",
    0xE0A7 to "Three us china",
    0xE0A8 to "Three japan",
    0xE0A9 to "Four europe",
    0xE0AA to "Four us china",
    0xE0AB to "Four japan",
    0xE0AC to "Five europe",
    0xE0AD to "Five us china",
    0xE0AE to "Five japan",
    0xE0AF to "Zero",
    0xE0B0 to "Adult",
    0xE0B1 to "Abit",
    0xE0B2 to "Again",
    0xE0B3 to "Child",
    0xE0B4 to "Less",
    0xE0B5 to "Container",
    0xE0B6 to "Converge",
    0xE0B7 to "Down",
    0xE0B8 to "Far",
    0xE0B9 to "Here",
    0xE0BA to "Left",
    0xE0BB to "Meetingpoint",
    0xE0BC to "More",
    0xE0BD to "Near",
    0xE0BE to "Picture",
    0xE0BF to "Right",
    0xE0C0 to "Stop",
    0xE0C1 to "Straight",
    0xE0C2 to "Turnaround",
    0xE0C3 to "Up",
    0xE0C4 to "Symbol"
)

/** A curated pick of Noto Emoji (the one-colour font), in groups. */
val EmojiPicks: List<Pair<String, List<Int>>> = listOf(
    "Faces" to listOf(0x1F600, 0x1F602, 0x1F60D, 0x1F60E, 0x1F970, 0x1F914, 0x1F634, 0x1F62D, 0x1F621, 0x1F973, 0x1F92F, 0x1F60C, 0x1F972, 0x1F644, 0x1F631, 0x1F917),
    "Nature" to listOf(0x1F331, 0x1F33B, 0x1F338, 0x1F340, 0x1F341, 0x1F332, 0x1F335, 0x1F344, 0x1F30A, 0x1F319, 0x1F308, 0x1F525, 0x2744, 0x26A1, 0x1F30D, 0x1F33F),
    "Animals" to listOf(0x1F436, 0x1F431, 0x1F98A, 0x1F43B, 0x1F428, 0x1F989, 0x1F98B, 0x1F41D, 0x1F422, 0x1F40C, 0x1F41F, 0x1F418),
    "Food" to listOf(0x1F34E, 0x1F352, 0x1F353, 0x1F34B, 0x1F955, 0x1F35E, 0x1F9C0, 0x1F355, 0x1F354, 0x1F370, 0x2615, 0x1F375, 0x1F37A, 0x1F377),
    "Things" to listOf(0x1F4DA, 0x1F4D6, 0x1F4A1, 0x1F511, 0x1F4F7, 0x1F3A7, 0x1F3B5, 0x1F3AC, 0x1F4BC, 0x1F4CC, 0x1F4CE, 0x1F5FA, 0x1F9ED, 0x23F3, 0x1F3A8, 0x1F52D),
    "Places" to listOf(0x2708, 0x1F697, 0x1F6B2, 0x26F5, 0x1F3E0, 0x26FA, 0x1F5FB, 0x1F3D4, 0x1F3D6, 0x1F686),
    "Symbols" to listOf(0x2764, 0x1F499, 0x2B50, 0x2728, 0x1F4AF, 0x2705, 0x2757, 0x2753, 0x1F389, 0x1F3C6, 0x1F381, 0x1F4A5)
)

/** Ready-made text stickers: short internet slang, set in Modak in rotating looks. */
val SLANG = listOf(
    "peak", "mid", "absolute cinema", "no notes", "it's giving", "main character", "locked in", "cooked", "so back", "lowkey",
    "ate", "slay", "valid", "goated", "based", "fr fr", "iykyk", "touch grass", "core memory", "delulu", "chef's kiss", "that's a wrap", "10/10", "bet",
)

/** "a:E017" is an Allkin gesture, "e:1F600" a Noto Emoji; both are drawn as plain glyphs in the pen colour. */
fun glyphOf(k: String): Pair<Char, Int>? {
    if (k.length < 3 || k[1] != ':' || (k[0] != 'a' && k[0] != 'e')) return null
    return k[0] to (k.substring(2).toIntOrNull(16) ?: return null)
}

@Composable
private fun glyphFamily(kind: Char): FontFamily? {
    val ctx = LocalContext.current
    return remember(kind) { if (kind == 'a') resFamily(ctx, "allkin") else EmojiFont.family(ctx, 400) }
}

/** The glyph large, in the pen colour, with no badge: its own shape is the stamp. */
@Composable
fun GlyphStampView(kind: Char, cp: Int, c: Int, modifier: Modifier = Modifier, onPage: Color = Color.Unspecified) {
    val pal = LocalMarkColors.current
    val a = pal[c.mod(pal.size)].let { if (onPage == Color.Unspecified) it else readableOn(onPage, it) }
    val fam = glyphFamily(kind) ?: return
    BoxWithConstraints(modifier.aspectRatio(1f), contentAlignment = androidx.compose.ui.Alignment.Center) {
        val unit = with(LocalDensity.current) { maxWidth.toSp() }
        BasicText(
            String(Character.toChars(cp)) + if (kind == 'e') "\uFE0E" else "", maxLines = 1, softWrap = false,
            style = TextStyle(
                fontFamily = fam, fontSize = unit * .8f, lineHeight = unit * .8f, color = a, textAlign = TextAlign.Center,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both),
            ),
        )
    }
}

/** The tray's gesture and emoji sections; each is left out when the build does not have its font. */
@Composable
fun glyphSections(color: Int, onStamp: (String, Int) -> Unit): LazyGridScope.() -> Unit {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val gestures = remember { resFamily(ctx, "allkin") != null }
    val emoji = remember { EmojiFont.family(ctx, 400) != null }
    val modak = remember { resFamily(ctx, "modak") }
    return {
        fun header(t: String) = item(span = { GridItemSpan(maxLineSpan) }) {
            Text(t.uppercase(), style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = .6.sp), color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
        fun tile(kind: Char, cp: Int, name: String) = item {
            Box(
                Modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(cs.surfaceContainerHigh)
                    .clickable(onClickLabel = name) { onStamp("$kind:" + Integer.toHexString(cp).uppercase(), color) }.padding(10.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { GlyphStampView(kind, cp, color, Modifier) }
        }
        if (modak != null) {
            header("Words")
            for ((i, w) in SLANG.withIndex()) item(span = { GridItemSpan(2) }) {
                val look = i % 6 + 1
                Box(
                    Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(18.dp)).background(cs.surfaceContainerHigh)
                        .clickable(onClickLabel = w) { onStamp("t:" + withLook(look, w), color) }.padding(horizontal = 12.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { ModakText(w, look, cs.primary, with(LocalDensity.current) { 190.dp.toPx() }, modak) }
            }
        }
        if (gestures) {
            header("Gestures")
            for ((cp, n) in AllkinGlyphs) tile('a', cp, n)
        }
        if (emoji) for ((g, cps) in EmojiPicks) {
            header(g)
            for (cp in cps) tile('e', cp, g)
        }
    }
}
