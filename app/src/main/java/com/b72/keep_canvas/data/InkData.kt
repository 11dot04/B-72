package com.b72.keep_canvas.data

/** One pen stroke of a drawing, in page units (the page is [INK_PAGE] wide). [xy] holds x, y, x, y, ... */
class InkStroke(val color: Int, val width: Float, val xy: FloatArray)

const val INK_PAGE = 1000f

/**
 * A drawing's strokes as one line of text, kept in the picture's block so the drawing can be opened again and changed.
 * Strokes are separated by '|'; each is "color,width,x,y,x,y,...". Coordinates keep one decimal.
 */
object InkData {
    private fun num(v: Float): String { val r = Math.round(v * 10f) / 10f; return if (r == Math.rint(r.toDouble()).toFloat()) r.toLong().toString() else r.toString() }

    fun encode(strokes: List<InkStroke>): String = strokes.joinToString("|") { s ->
        buildString { append(s.color); append(','); append(num(s.width)); for (v in s.xy) { append(','); append(num(v)) } }
    }

    fun decode(text: String): List<InkStroke> = text.split('|').mapNotNull { part ->
        runCatching {
            val f = part.split(',')
            if (f.size < 4) return@runCatching null
            val xy = FloatArray(f.size - 2) { f[it + 2].toFloat() }
            if (xy.size % 2 != 0) null else InkStroke(f[0].toInt(), f[1].toFloat(), xy)
        }.getOrNull()
    }
}
