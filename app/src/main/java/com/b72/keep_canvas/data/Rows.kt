package com.b72.keep_canvas.data

/*
 * How a library is laid out as database rows, and what has to change between two layouts. No Android and no serialization in here.
 * A note is one row of JSON (cut into parts when it is very long), so a change to one note writes that note and nothing else.
 */

/** [box] is which list it belongs to, [key] names it within that list, [pos] is its place there. */
data class Row(val box: Int, val key: String, val pos: Long, val body: String)

data class RowKey(val box: Int, val key: String)

/** [write] are new or reworded, [move] only changed place, [drop] are gone. */
data class RowChanges(val write: List<Row>, val move: List<Row>, val drop: List<RowKey>)

object Rows {
    const val NOTES = 0
    const val ARCHIVE = 1
    const val TRASH = 2
    /** Everything in a library that is not one of the three note lists, as one row. */
    const val REST = 3

    /** Android reads a row through a 2 MB window: a part stays well under that even when every character takes three bytes. */
    const val PART = 200_000

    /** One name per entry. Two notes with the same id (it should not happen) both stay. */
    fun keys(ids: List<String>): List<String> {
        val seen = HashMap<String, Int>()
        return ids.map { id -> val n = (seen[id] ?: 0) + 1; seen[id] = n; if (n == 1) id else "$id\u0001$n" }
    }

    /** Places that keep the order of [keys], reusing the old ones where they still fit, so adding or removing rewrites little. */
    fun places(box: Int, keys: List<String>, old: Map<RowKey, Row>): List<Long> {
        var last = -1L
        return keys.map { k ->
            val was = old[RowKey(box, k)]?.pos
            last = if (was != null && was > last) was else last + 1
            last
        }
    }

    fun changes(old: Map<RowKey, Row>, new: List<Row>): RowChanges {
        val write = ArrayList<Row>(); val move = ArrayList<Row>()
        val kept = HashSet<RowKey>()
        for (r in new) {
            val k = RowKey(r.box, r.key)
            kept.add(k)
            val was = old[k]
            if (was == null || was.body != r.body) write.add(r) else if (was.pos != r.pos) move.add(r)
        }
        return RowChanges(write, move, old.keys.filter { it !in kept })
    }

    /** Cuts [body] into parts of at most [size] characters, never between the two halves of one (an emoji, say). */
    fun split(body: String, size: Int = PART): List<String> {
        if (body.length <= size) return listOf(body)
        val out = ArrayList<String>()
        var i = 0
        while (i < body.length) {
            var end = minOf(i + size, body.length)
            if (end < body.length && body[end - 1].isHighSurrogate() && end - 1 > i) end--
            out.add(body.substring(i, end))
            i = end
        }
        return out
    }
}
