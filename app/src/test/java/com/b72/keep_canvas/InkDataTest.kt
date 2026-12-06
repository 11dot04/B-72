package com.b72.keep_canvas

import com.b72.keep_canvas.data.InkData
import com.b72.keep_canvas.data.InkStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InkDataTest {
    @Test fun strokesComeBackAsTheyWereSaved() {
        val a = listOf(InkStroke(-1, 8f, floatArrayOf(1f, 2.5f, 300f, -4.3f)), InkStroke(-16777216, 20f, floatArrayOf(5f, 5f)))
        val b = InkData.decode(InkData.encode(a))
        assertEquals(2, b.size)
        assertEquals(-1, b[0].color)
        assertEquals(listOf(1f, 2.5f, 300f, -4.3f), b[0].xy.toList())
    }

    @Test fun brokenTextGivesNoStrokes() {
        assertTrue(InkData.decode("").isEmpty())
        assertTrue(InkData.decode("x,y|1,2,3").isEmpty())
    }
}
