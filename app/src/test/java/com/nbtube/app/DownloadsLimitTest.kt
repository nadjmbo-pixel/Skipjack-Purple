package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadsLimitTest {
    private fun entry(id: String, bytes: Long, ready: Boolean = true, auto: Boolean = false) = Downloads.Entry(
        item = VideoItem(
            id = id, title = "Title $id", channel = "Channel", channelUrl = null, thumbnail = null,
            avatar = null, durationSec = 60, views = -1, uploaded = null,
        ),
        height = 720,
        source = if (auto) Downloads.Source.Queue else Downloads.Source.Manual,
        addedAt = 0,
        status = if (ready) Downloads.Status.Done else Downloads.Status.Queued,
        totalBytes = bytes,
    )

    @Test
    fun evictsOldestWatchedFirstOnlyWhenNeeded() {
        val entries = listOf(
            entry("old", 600), entry("new", 400), entry("unwatched", 500),
            entry("playing", 700), entry("pending", 999, ready = false),
        )
        val watched = listOf("old", "new") // oldest first; playing isn't evictable either
        // Under the limit: nothing.
        assertTrue(evictionsFor(entries, 1_000, 2_000, "playing", watched).isEmpty())
        // At or over it: oldest watched goes first, until it fits again.
        assertEquals(listOf("old"), evictionsFor(entries, 2_500, 2_000, "playing", watched).map { it.id })
        assertEquals(listOf("old", "new"), evictionsFor(entries, 3_500, 2_000, "playing", watched).map { it.id })
        assertEquals(listOf("old", "new"), evictionsFor(entries, 3_500, 2_000, "playing", listOf("old", "new", "playing")).map { it.id })
        // Watched only after an unknown list entry: that one isn't a download here.
        assertEquals(listOf("new"), evictionsFor(entries, 2_300, 2_000, null, listOf("gone", "new", "old")).map { it.id })
        // Nothing watched: the limit can't be met (they wait, instead of deleting something unwatched).
        assertTrue(evictionsFor(entries, 2_500, 2_000, "playing", emptyList()).isEmpty())
        // A pending download is never evicted either.
        assertTrue(evictionsFor(listOf(entry("pending", 999, ready = false)), 999, 500, null, listOf("pending")).isEmpty())
    }
}
