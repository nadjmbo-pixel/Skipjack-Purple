package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Video Memory (P1): local moment notes, replacement, export links and timestamps. */
class MemoryTest {
    @Test
    fun jsonCodecRoundTripsSortedMoments() {
        val marks = mapOf(
            "vid-b" to listOf(Moment(5_000, "second"), Moment(1_000, "first")),
            "vid-a" to listOf(Moment(12_000, "")),
        )
        val decoded = momentsFromJson(momentsToJson(marks))
        assertEquals(mapOf("vid-a" to listOf(Moment(12_000, "")), "vid-b" to listOf(Moment(1_000, "first"), Moment(5_000, "second"))), decoded)
        assertTrue(momentsFromJson("not json").isEmpty())
        assertTrue(momentsFromJson(null).isEmpty())
    }

    @Test
    fun addReplacesSameTimestampAndUpdateMovesNote() {
        Moments.clear()
        try {
            Moments.add("abc", 10_000, "  first note ")
            Moments.add("abc", 10_000, "edited note")
            Moments.add("abc", 5_000, "earlier")
            assertEquals(listOf(Moment(5_000, "earlier"), Moment(10_000, "edited note")), Moments.byVideo["abc"])

            Moments.update("abc", 10_000, 20_000, "moved note")
            assertEquals(listOf(Moment(5_000, "earlier"), Moment(20_000, "moved note")), Moments.byVideo["abc"])
            assertEquals(listOf(5_000L, 20_000L), Moments.marks("abc"))

            Moments.remove("abc", 20_000)
            assertEquals(listOf(Moment(5_000, "earlier")), Moments.byVideo["abc"])
            Moments.removeVideo("abc")
            assertFalse(Moments.byVideo.containsKey("abc"))
        } finally {
            Moments.clear()
        }
    }

    @Test
    fun exportCarriesTimestampVideoIdAndExactSeekSeconds() {
        val text = momentsExportText(
            mapOf(
                "vid-1" to listOf(Moment(65_000, "Remember this"), Moment(3_723_000, "")),
                "empty" to emptyList(),
            ),
        ) { if (it == "vid-1") "My Video" else null }
        assertTrue(text.contains("# My Video"))
        assertTrue(text.contains("- [1:05] Remember this — https://youtu.be/vid-1?t=65"))
        assertTrue(text.contains("- [1:02:03] (no note) — https://youtu.be/vid-1?t=3723"))
        assertFalse(text.contains("empty"))
        assertEquals("0:00", momentClock(-5))
        assertEquals("0:42", momentClock(42_900))
        assertEquals("2:00:01", momentClock(7_201_000))
    }
}
