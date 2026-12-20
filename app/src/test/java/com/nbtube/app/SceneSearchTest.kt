package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scene Search foundation: transcript segments, normalized local queries, excerpts and timestamps. */
class SceneSearchTest {
    private val video = VideoItem(
        id = "vid-1",
        title = "Memory Palace Basics",
        channel = "Study Lab",
        channelUrl = "https://www.youtube.com/channel/UC1",
        thumbnail = "https://i.ytimg.com/vi/vid-1/hqdefault.jpg",
        avatar = null,
        durationSec = 600,
        views = 1200,
        uploaded = "2 days ago",
    )

    private fun sceneVideo(
        id: String = video.id,
        title: String = video.title,
        channel: String = video.channel,
    ) = SceneVideo(
        videoId = id,
        title = title,
        channel = channel,
        channelUrl = video.channelUrl,
        thumbnail = video.thumbnail,
        durationSec = video.durationSec,
        views = video.views,
        uploaded = video.uploaded,
        language = "en",
        source = SceneSourceTranscript,
        segments = 1,
        updatedAt = 1L,
    )

    @Test
    fun cuesBecomeTimestampedSegmentsWithNormalizedText() {
        val cues = listOf(
            CaptionCue(1500, 3200, "  Café   résumé  "),
            CaptionCue(4000, 5000, "   "),
            CaptionCue(-1, 1000, "negative start dropped"),
            CaptionCue(6000, 6000, "The Method of Loci"),
        )
        val segs = sceneSegmentsFromCues("vid-1", "en", cues)
        assertEquals(2, segs.size)
        assertEquals(1500L, segs[0].startMs)
        assertEquals(3200L, segs[0].endMs)
        assertEquals("Café résumé", segs[0].text)
        assertEquals("cafe resume", segs[0].normalized)
        assertEquals(SceneSourceTranscript, segs[0].source)
        // A zero-length cue still gets a valid, positive range.
        assertEquals(6000L, segs[1].startMs)
        assertTrue(segs[1].endMs > segs[1].startMs)
        assertTrue(segs.all { it.videoId == "vid-1" && it.language == "en" })
    }

    @Test
    fun queriesAreSanitizedIntoFtsPrefixTokens() {
        assertNull(sceneFtsQuery("   "))
        assertNull(sceneFtsQuery("?!..."))
        assertEquals("norm:memory* AND norm:palace*", sceneFtsQuery("Memory, PALACE*"))
        // FTS operators and quotes in raw user input never reach the expression.
        assertEquals("norm:not* AND norm:in* AND norm:or* AND norm:memory*", sceneFtsQuery("NOT \"in\" OR (memory)"))
        // Accents fold, duplicates collapse, and very long words are clipped.
        assertEquals("norm:cafe* AND norm:resume*", sceneFtsQuery("Café CAFE résumé"))
        val long = sceneFtsQuery("a".repeat(200))!!
        assertTrue(long.startsWith("norm:"))
        assertTrue(long.length <= 48 + "norm:*".length)
        // At most eight distinct tokens.
        assertEquals(8, sceneFtsQuery("a b c d e f g h i j")!!.split(" AND ").size)
    }

    @Test
    fun excerptCentersOnMatchedPhraseWithinBudget() {
        val long = "Intro words. " + "filler ".repeat(40) + "the memory palace technique helps recall " + "tail ".repeat(30)
        val excerpt = sceneExcerpt(long, "memory palace", maxChars = 80)
        assertTrue(excerpt.length <= 84)
        assertTrue(excerpt.contains("memory palace"))
        assertTrue(excerpt.startsWith("…"))
        assertTrue(excerpt.endsWith("…"))
        // Short lines stay verbatim, whitespace collapsed.
        assertEquals("one two three", sceneExcerpt("  one\n two\tthree  ", "one", 80))
    }

    @Test
    fun resultCarriesActualStoredTextAndTimestampOfItsVideo() {
        val segment = SceneSegment("vid-1", "en", 12_300, 15_000, SceneSourceTranscript, "The method of loci", "the method of loci")
        val result = sceneResultOf(sceneVideo(), segment, "loci")
        assertEquals("vid-1", result.video.videoId)
        assertEquals(12_300L, result.startMs)
        assertEquals(12_300L, result.openAtMs)
        assertEquals("The method of loci", result.text)
        assertEquals("The method of loci", result.excerpt)
        val (item, atMs) = sceneOpenTarget(result)
        assertEquals("vid-1", item.id)
        assertEquals("Study Lab", item.channel)
        assertEquals("Memory Palace Basics", item.title)
        assertEquals(12_300L, atMs)
    }

    @Test
    fun mismatchedSegmentIsRejected() {
        val segment = SceneSegment("other", "en", 0, 1, SceneSourceTranscript, "x", "x")
        val failed = runCatching { sceneResultOf(sceneVideo(), segment, "x") }.isFailure
        assertTrue("cross-video segment must not produce a result", failed)
    }

    @Test
    fun collapseKeepsMatchesOrderedAndLimitsPerVideo() {
        fun hit(id: String, ms: Long) = sceneResultOf(
            sceneVideo(id = id),
            SceneSegment(id, "en", ms, ms + 100, SceneSourceTranscript, "line $ms", "line $ms"),
            "line",
        )
        val results = listOf(
            hit("a", 10), hit("a", 20), hit("a", 30), hit("a", 40),
            hit("b", 50), hit("b", 60), hit("b", 70),
            hit("c", 80), hit("c", 90),
        )
        val collapsed = sceneCollapseResults(results, perVideo = 2, limit = 5)
        assertEquals(listOf("a", "a", "b", "b", "c"), collapsed.map { it.video.videoId })
        assertEquals(listOf(10L, 20L, 50L, 60L, 80L), collapsed.map { it.startMs })
        assertNotNull(sceneFtsQuery("line"))
    }
}
