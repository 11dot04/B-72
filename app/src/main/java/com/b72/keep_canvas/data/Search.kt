package com.b72.keep_canvas.data

import java.text.Normalizer
import kotlinx.serialization.json.JsonPrimitive

/** Everything a note says, folded for searching: titles, text, list items, tags, record fields and the words read from its photos. */
fun Note.searchText(): String = fold(buildString {
    tags.forEach { append(it).append(' ') }
    for (b in blocks) {
        append(b.title).append(' ').append(b.body).append(' ')
        b.items.forEach { append(it).append(' ') }
        for ((k, v) in b.data) {
            if (k in CUT_KEYS) continue
            (v as? JsonPrimitive)?.takeIf { it.isString }?.let { append(it.content).append(' ') }
        }
    }
})

/**
 * Lower-case, with Latin letters stripped of their accents, so "café" finds "cafe" and the other way round. Only the combining accents of
 * Latin script go; the marks of Devanagari and other scripts are part of their letters and stay.
 */
fun fold(s: String): String {
    val lower = s.lowercase(java.util.Locale.ROOT)
    if (lower.all { it.code < 0x80 }) return lower
    val stripped = Normalizer.normalize(lower, Normalizer.Form.NFD).filter { it.code !in 0x0300..0x036F }
    return Normalizer.normalize(stripped, Normalizer.Form.NFC)
}

private val NOT_WORD = Regex("[^\\p{L}\\p{M}\\p{N}]+")

/** The words of already-folded text (letters, their marks and digits; everything else separates). */
fun wordsOf(folded: String): List<String> = folded.split(NOT_WORD).filter { it.isNotEmpty() }

/** Whether two words are within [max] edits (a letter added, dropped or changed) of each other. */
private fun within(a: String, b: String, max: Int): Boolean {
    if (kotlin.math.abs(a.length - b.length) > max) return false
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1)
        cur[0] = i
        var best = cur[0]
        for (j in 1..b.length) {
            cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            if (cur[j] < best) best = cur[j]
        }
        if (best > max) return false   // every way of lining them up is already too far apart
        prev = cur
    }
    return prev[b.length] <= max
}

/** A longer word may have a slip in it: one edit from five letters, two from eight. */
private fun slip(token: String) = when { token.length >= 8 -> 2; token.length >= 5 -> 1; else -> 0 }

private fun tokenFound(text: String, token: String): Boolean {
    if (token in text) return true
    val tol = slip(token)
    return tol > 0 && wordsOf(text).any { w -> within(w, token, tol) || (w.length > token.length && within(w.substring(0, token.length), token, tol)) }
}

/** Every word of the query has to be somewhere in the note: as typed, at the start of a word, or a slip away from one. */
fun matchesQuery(text: String, q: String): Boolean {
    val tokens = wordsOf(fold(q))
    return tokens.isNotEmpty() && tokens.all { tokenFound(text, it) }
}

/** How well a note answers the query: a word in the title counts most, then tags, then whole words in the text, then fragments, then slips. */
fun searchScore(n: Note, text: String, q: String): Int {
    val folded = fold(q)
    val tokens = wordsOf(folded)
    if (tokens.isEmpty()) return 0
    val title = fold(n.title)
    val titleWords = wordsOf(title)
    val tags = n.tags.map { fold(it) }
    val words = wordsOf(text)
    var score = 0
    for (t in tokens) {
        score += when {
            titleWords.any { it.startsWith(t) } -> 40
            t in title -> 25
            tags.any { it.startsWith(t) } -> 20
            words.any { it == t } -> 8
            t in text -> 4
            else -> 1
        }
    }
    if (tokens.size > 1 && folded.trim() in text) score += 12   // the words together, as typed
    return score
}
