package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Return YouTube Dislike's answers (Dislikes.kt). */
class DislikesTest {
    @Test
    fun countsWhatTheApiSays() {
        assertEquals(1234L, Dislikes.parse("""{"id":"dQw4w9WgXcQ","dislikes":1234,"likes":15000000,"viewCount":1600000000}"""))
    }

    @Test
    fun nothingToShowIsNull() {
        assertNull(Dislikes.parse("""{"id":"x","dislikes":0}"""))
        assertNull(Dislikes.parse("""{"id":"x"}"""))
        assertNull(Dislikes.parse("<html>rate limited</html>"))
    }
}
