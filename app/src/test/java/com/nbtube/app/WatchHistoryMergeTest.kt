package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Test

class WatchHistoryMergeTest {
    private fun video(id: String) = VideoItem(id, id, "ch", null, null, null, 60, -1, null)

    @Test fun localFirstAndDeduplicates() {
        val merged = mergeWatchHistory(listOf(video("b"), video("a")), listOf(video("a"), video("c")))
        assertEquals(listOf("b", "a", "c"), merged.map { it.id })
    }

    @Test fun localPlayReachesHistoryBeyondOldThirtyLimit() {
        val local = (1..50).map { video("v$it") }
        val merged = mergeWatchHistory(local, emptyList())
        assertEquals(50, merged.size)
        assertEquals("v1", merged.first().id)
    }
}
