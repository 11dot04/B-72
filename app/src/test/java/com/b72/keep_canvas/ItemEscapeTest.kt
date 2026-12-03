package com.b72.keep_canvas

import com.b72.keep_canvas.data.escItem
import com.b72.keep_canvas.data.unescItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** An item is ticked when it starts with "x ", so an unticked item that really starts that way must be marked. */
class ItemEscapeTest {
    private fun ticked(s: String) = s.startsWith("x ")

    @Test fun plainTextIsUntouched() {
        assertEquals("milk", escItem("milk"))
        assertEquals("xylophone", escItem("xylophone"))
    }

    @Test fun anUntickedItemStartingWithXIsNotReadAsTicked() {
        val stored = escItem("x ray appointment")
        assertFalse(ticked(stored))
        assertEquals("x ray appointment", unescItem(stored))
    }

    @Test fun aTickedItemStillReadsAsTicked() {
        assertTrue(ticked("x " + escItem("x ray appointment")))
    }
}
