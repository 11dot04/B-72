package com.b72.keep_canvas

import com.b72.keep_canvas.data.Row
import com.b72.keep_canvas.data.RowKey
import com.b72.keep_canvas.data.Rows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RowsTest {
    private fun layout(ids: List<String>, old: Map<RowKey, Row> = emptyMap()): List<Row> {
        val keys = Rows.keys(ids)
        val places = Rows.places(Rows.NOTES, keys, old)
        return keys.mapIndexed { i, k -> Row(Rows.NOTES, k, places[i], "body of ${ids[i]}") }
    }

    private fun held(rows: List<Row>) = rows.associateBy { RowKey(it.box, it.key) }

    private fun order(rows: List<Row>) = rows.sortedBy { it.pos }.map { it.key }

    @Test fun addingOneWritesOne() {
        val a = held(layout(listOf("a", "b", "c")))
        val ch = Rows.changes(a, layout(listOf("a", "b", "c", "d"), a))
        assertEquals(listOf("d"), ch.write.map { it.key })
        assertTrue(ch.move.isEmpty() && ch.drop.isEmpty())
    }

    @Test fun removingOneDropsOne() {
        val a = held(layout(listOf("a", "b", "c")))
        val ch = Rows.changes(a, layout(listOf("a", "c"), a))
        assertEquals(listOf("b"), ch.drop.map { it.key })
        assertTrue(ch.write.isEmpty() && ch.move.isEmpty())
    }

    @Test fun reorderingMovesWithoutRewriting() {
        val a = held(layout(listOf("a", "b", "c")))
        val next = layout(listOf("c", "a", "b"), a)
        assertEquals(listOf("c", "a", "b"), order(next))
        assertTrue(Rows.changes(a, next).write.isEmpty())
    }

    @Test fun sameIdTwiceKeepsBoth() {
        assertEquals(2, Rows.keys(listOf("a", "a")).toSet().size)
    }

    @Test fun longBodiesSplitAndJoinWithoutBreakingCharacters() {
        val body = "ab🌸".repeat(50)
        for (size in 2..9) {
            val parts = Rows.split(body, size)
            assertEquals(body, parts.joinToString(""))
            assertTrue(parts.all { it.length <= size && !it.last().isHighSurrogate() })
        }
    }
}
