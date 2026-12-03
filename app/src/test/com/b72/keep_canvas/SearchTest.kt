package com.b72.keep_canvas

import com.b72.keep_canvas.data.fold
import com.b72.keep_canvas.data.matchesQuery
import com.b72.keep_canvas.data.wordsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    @Test fun accentsFoldButOtherScriptsKeepTheirMarks() {
        assertEquals("cafe creme", fold("Café Crème"))
        assertEquals("हिन्दी", fold("हिन्दी"))
    }

    @Test fun accentedAndPlainFindEachOther() {
        assertTrue(matchesQuery(fold("meet at the café"), "cafe"))
        assertTrue(matchesQuery(fold("meet at the cafe"), "café"))
    }

    @Test fun aLongWordMayHaveASlipButAShortOneMayNot() {
        assertTrue(matchesQuery(fold("Itinerary for the trip"), "itinerery"))
        assertFalse(matchesQuery(fold("Itinerary for the trip"), "itx"))
    }

    @Test fun everyWordMustMatchInAnyOrder() {
        assertFalse(matchesQuery(fold("buy milk"), "milk bread"))
        assertTrue(matchesQuery(fold("buy milk and bread"), "bread milk"))
    }

    @Test fun hindiWordsAreNotSplitAtTheirMarks() {
        assertTrue(matchesQuery(fold("मैं हिन्दी में लिखता हूँ"), "हिन्दी"))
        assertEquals(3, wordsOf("one,two  three").size)
    }
}
