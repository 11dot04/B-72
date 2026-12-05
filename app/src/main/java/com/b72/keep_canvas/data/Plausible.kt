package com.b72.keep_canvas.data

/*
 * A second opinion on what ML Kit picks out. Its models read ordinary phrases as finds ("in second person" as a time), so a find has to
 * show something that only the real thing would have. Applied when finds are read, so notes already searched are cleaned up too.
 */

private val IC = RegexOption.IGNORE_CASE

/** Words that make something a time even with no figure in it. */
private val TIME_WORDS = Regex(
    """\b(?:today|tonight|tomorrow|tmrw|yesterday|noon|midnight|weekend|o'?clock|half past|quarter (?:past|to))\b|""" +
        """\b(?:mon|tues|wednes|thurs|fri|satur|sun)days?\b|""" +
        """\b(?:january|february|april|june|july|august|september|october|november|december)\b|""" +
        """\b(?:next|last|this|coming|every) (?:week|month|year|morning|afternoon|evening|night|spring|summer|autumn|winter|march|may)\b|""" +
        """\b(?:two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|few|couple of) (?:hours|days|weeks|months|years)\b|""" +
        """\b(?:in|after) (?:a|an|one) (?:hour|day|week|fortnight|month|year)\b|""" +
        """\b(?:a|an|one) (?:day|week|fortnight|month|year) (?:ago|later|from now)\b""", IC)

/** What an ordinal counts when it is not a day of the month: "2nd person", "3rd floor". */
internal const val ORDINAL_NOUNS = """(?:person|time|place|floor|class|year|half|one|edition|generation|attempt|round|stage|platform|semester|sem|grade|standard|century|hand|party|thing|row|line|page|chapter|season|innings|day of)"""

private val BARE_ORDINAL = Regex("""^(?:the\s+)?(\d{1,2}(?:st|nd|rd|th))$""", IC)

/** Whether [said], found as a [kind] in [body], is believable. */
fun plausible(kind: String, said: String, body: String): Boolean {
    val s = said.trim()
    val digits = s.count { it.isDigit() }
    return when (kind) {
        "When" -> {
            val ordinal = BARE_ORDINAL.find(s)?.groupValues?.get(1)
            when {
                ordinal != null -> Regex("""\b$ordinal\b(?![ -]$ORDINAL_NOUNS\b)""", IC).containsMatchIn(body)
                digits > 0 -> !(s.length <= 2 && digits == s.length)
                else -> TIME_WORDS.containsMatchIn(s) || Regex("""\bin (?:March|May)\b""").containsMatchIn(s)
            }
        }
        "Phone" -> digits >= 7
        // an address has a name or a number in it; "my place" has neither
        "Where" -> s.length >= 3 && (digits > 0 || s.any { it.isUpperCase() })
        // airline codes are written in capitals
        "Flight" -> s.any { it.isUpperCase() } && digits > 0
        "Tracking" -> s.count { it.isLetterOrDigit() } >= 8 && digits >= 4
        "Email" -> '@' in s
        "Link" -> '.' in s
        else -> true
    }
}
