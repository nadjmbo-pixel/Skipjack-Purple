package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Focus Trails (P1): local manual learning paths, ordering, progress, explanations and export. */
class FocusTrailsTest {
    private fun video(id: String, title: String = "Video $id") = VideoItem(
        id = id, title = title, channel = "Channel $id", channelUrl = null, thumbnail = "thumb-$id",
        avatar = null, durationSec = 120, views = 10, uploaded = null,
    )

    @Test
    fun codecRoundTripsLevelsReasonsNotesAndOrder() {
        val trail = FocusTrail(
            id = "trail:1",
            title = "Learn memory",
            goal = "Remember names",
            steps = listOf(
                TrailStep(video("a"), TrailLevel.Beginner, "Start here", "note a", done = true),
                TrailStep(video("b"), TrailLevel.Intermediate, "Builds on a", "", done = false),
                TrailStep(video("c"), TrailLevel.Advanced),
            ),
        )
        val decoded = focusTrailsFromJson(focusTrailsToJson(listOf(trail)))
        assertEquals(listOf(trail), decoded)
        assertEquals(TrailLevel.Advanced, decoded.first().steps.last().level)
        assertTrue(focusTrailsFromJson("broken").isEmpty())
        assertTrue(focusTrailsFromJson(null).isEmpty())
    }

    @Test
    fun moveStepReordersOrDoesNothingAtEdges() {
        val steps = listOf("a", "b", "c").map { TrailStep(video(it)) }
        assertEquals(listOf("b", "a", "c"), trailMoveStep(steps, 0, 1).map { it.video.id })
        assertEquals(listOf("a", "c", "b"), trailMoveStep(steps, 2, -1).map { it.video.id })
        assertEquals(steps, trailMoveStep(steps, 0, -1))
        assertEquals(steps, trailMoveStep(steps, 2, 1))
        assertEquals(steps, trailMoveStep(steps, 9, 1))
    }

    @Test
    fun exportListsEveryStepWithLinkLevelReasonNoteAndProgress() {
        val trail = FocusTrail(
            id = "trail:1",
            title = "Memorise names",
            goal = "Never forget a name",
            steps = listOf(
                TrailStep(video("a", "Palace intro"), TrailLevel.Beginner, "Why a", "Note a", done = true),
                TrailStep(video("b", "Palace drill"), TrailLevel.Advanced, "Why b", "", done = false),
            ),
        )
        val text = focusTrailExportText(trail)
        assertTrue(text.startsWith("# Memorise names"))
        assertTrue(text.contains("Never forget a name"))
        assertTrue(text.contains("Progress: 1/2"))
        assertTrue(text.contains("1. [x] Palace intro (Beginner) — https://youtu.be/a"))
        assertTrue(text.contains("   Why: Why a"))
        assertTrue(text.contains("   Note: Note a"))
        assertTrue(text.contains("2. [ ] Palace drill (Advanced) — https://youtu.be/b"))
        assertEquals(1, trailDoneCount(trail))
    }

    @Test
    fun storeEditsStepsProgressAndDeletes() {
        FocusTrails.trails.toList().forEach { FocusTrails.delete(it.id) }
        try {
            val id = FocusTrails.create("  Guitar  ", "Play one song")
            assertTrue(id.startsWith("trail:"))
            assertTrue(FocusTrails.create("   ").isEmpty())
            assertTrue(FocusTrails.addVideo(id, video("a")))
            assertFalse("duplicate video is rejected", FocusTrails.addVideo(id, video("a")))
            assertTrue(FocusTrails.addVideo(id, video("b"), TrailLevel.Advanced, "Second"))
            FocusTrails.setDone(id, "a", true)
            FocusTrails.setNote(id, "a", "  practice daily ")
            FocusTrails.setWhy(id, "a", " Basic chords ")
            FocusTrails.setLevel(id, "a", TrailLevel.Intermediate)
            assertTrue(FocusTrails.moveStep(id, 0, 1))
            val trail = FocusTrails.trails.first { it.id == id }
            assertEquals(listOf("b", "a"), trail.steps.map { it.video.id })
            val a = trail.steps.last()
            assertEquals(TrailLevel.Intermediate, a.level)
            assertEquals("practice daily", a.note)
            assertEquals("Basic chords", a.why)
            assertTrue(a.done)
            assertEquals(1, trailDoneCount(trail))
            assertEquals("Second", trail.steps.first().why)

            FocusTrails.rename(id, "Guitar basics", "Play two songs")
            assertEquals("Guitar basics", FocusTrails.trails.first { it.id == id }.title)
            FocusTrails.removeStep(id, "b")
            assertEquals(listOf("a"), FocusTrails.trails.first { it.id == id }.steps.map { it.video.id })
            assertTrue(FocusTrails.exportText(id).contains("https://youtu.be/a"))
            FocusTrails.delete(id)
            assertTrue(FocusTrails.trails.none { it.id == id })
        } finally {
            FocusTrails.trails.toList().forEach { FocusTrails.delete(it.id) }
        }
    }
}
