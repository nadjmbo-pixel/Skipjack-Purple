package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCacheTest {
    @Test
    fun roundTripKeepsTheCards() {
        val items = listOf(
            VideoItem("abc", "Title", "Channel", "https://www.youtube.com/channel/UC1", "https://i.ytimg.com/vi/abc/hq.jpg", null, 125, 1000, "2 days ago"),
            VideoItem("def", "", "", null, null, "https://avatar", 0, -1, null),
        )
        assertEquals(items, homeCacheFromJson(homeCacheJson(items)))
    }

    @Test
    fun badOrMissingCacheIsEmpty() {
        assertTrue(homeCacheFromJson(null).isEmpty())
        assertTrue(homeCacheFromJson("").isEmpty())
        assertTrue(homeCacheFromJson("not json").isEmpty())
        assertTrue(homeCacheFromJson("{}").isEmpty())
    }
}
