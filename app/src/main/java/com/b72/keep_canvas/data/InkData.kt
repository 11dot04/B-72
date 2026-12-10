package com.b72.keep_canvas.data

/** One pen stroke of a drawing, in page units (the page is [INK_PAGE] wide). [xy] holds x, y, x, y, ... */
class InkStroke(
    val color: Int, val width: Float, val xy: FloatArray,
    /** How thick the line is at each point, as a share of [width] (a pen that follows pressure or speed); null for an even line. */
    val pr: FloatArray? = null,
    /** The kind of tip: 0 a round pen, 1 a marker with a flat end. */
    val tip: Int = 0,
)

const val INK_PAGE = 1000f

/**
 * A drawing's strokes as one line of text, kept in the picture's block so the drawing can be opened again and changed.
 * Strokes are separated by '|'; each is "color,width,x,y,x,y,...". Coordinates keep one decimal. The width field can carry more:
 * "9^1" is a marker (tip 1), and "9~.8;1;1.1;..." gives a width factor per point for a pen that follows pressure. Strokes written before these
 * existed have neither and read as before.
 */
object InkData {
    private fun num(v: Float): String { val r = Math.round(v * 10f) / 10f; return if (r == Math.rint(r.toDouble()).toFloat()) r.toLong().toString() else r.toString() }

    private fun fac(v: Float): String { val r = Math.round(v * 100f) / 100f; return if (r == Math.rint(r.toDouble()).toFloat()) r.toLong().toString() else r.toString() }

    fun encode(strokes: List<InkStroke>): String = strokes.joinToString("|") { s ->
        buildString {
            append(s.color); append(','); append(num(s.width))
            if (s.tip != 0) { append('^'); append(s.tip) }
            if (s.pr != null && s.pr.size * 2 == s.xy.size) { append('~'); append(s.pr.joinToString(";") { fac(it) }) }
            for (v in s.xy) { append(','); append(num(v)) }
        }
    }

    fun decode(text: String): List<InkStroke> = text.split('|').mapNotNull { part ->
        runCatching {
            val f = part.split(',')
            if (f.size < 4) return@runCatching null
            val xy = FloatArray(f.size - 2) { f[it + 2].toFloat() }
            val (head, pr) = f[1].substringBefore('~') to f[1].substringAfter('~', "")
            val width = head.substringBefore('^').toFloat()
            val tip = head.substringAfter('^', "0").toInt()
            val k = if (pr.isEmpty()) null else pr.split(';').map { it.toFloat() }.toFloatArray().takeIf { it.size * 2 == xy.size }
            if (xy.size % 2 != 0) null else InkStroke(f[0].toInt(), width, xy, k, tip)
        }.getOrNull()
    }
}
