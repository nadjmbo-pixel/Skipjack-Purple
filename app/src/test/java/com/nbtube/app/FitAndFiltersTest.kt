package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FitAndFiltersTest {
    private fun video(id: String, seconds: Long) = VideoItem(
        id = id, title = id, channel = "Channel " + id, channelUrl = null, thumbnail = null, avatar = null,
        durationSec = seconds, views = 0, uploaded = null,
    )

    @Test
    fun fitsShortestUnwatchedVideosInsideTheBudget() {
        val videos = listOf(video("a", 300), video("b", 600), video("c", 900), video("d", 1200))
        assertEquals(listOf("a", "b"), fitVideos(videos, 15).map { it.id })
        assertEquals(listOf("a"), fitVideos(videos, 10).map { it.id })
        assertTrue(fitVideos(videos, 2).isEmpty())
    }

    @Test
    fun homeNeverShowsTheEmptyCustomFeedChip() {
        val chips = listOf(
            FeedChip("Custom feed", "token1"), FeedChip("Todo", "token2"),
            FeedChip("Videojuegos", "token3"), FeedChip("All", null),
        )
        val shown = curatedChips(chips, chips[0])
        assertTrue(shown.none { it.title == "Custom feed" })
        assertTrue(shown.any { it.title == "Todo" })
    }

    @Test
    fun snoozedChannelIsBlockedUntilUnsnoozed() {
        val ref = ChannelRef("UC123", "Channel", null)
        FeedFilters.unsnooze(ref)
        assertTrue(FeedFilters.snoozeChannel(ref) != null)
        assertTrue(FeedFilters.blocksChannel(ref.id, ref.name))
        FeedFilters.unsnooze(ref)
        assertTrue(!FeedFilters.blocksChannel(ref.id, ref.name))
    }
}
