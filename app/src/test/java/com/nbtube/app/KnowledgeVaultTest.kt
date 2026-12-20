package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Knowledge Vault (P2): local search, grouping, export and exact moment-to-video links. */
class KnowledgeVaultTest {
    private fun video(id: String, title: String, channel: String = "Channel") = VideoItem(
        id = id, title = title, channel = channel, channelUrl = null, thumbnail = null,
        avatar = null, durationSec = 300, views = 10, uploaded = null,
    )

    private fun sample(): VaultData {
        val palace = video("abc", "Memory Palace Basics", "Curious Lab")
        val cafe = video("def", "Café Notes", "Studio")
        return VaultData(
            moments = listOf(
                VaultMoment("abc", palace, 65_000, "Remember the loci technique"),
                VaultMoment("def", null, 12_000, ""),
            ),
            trails = listOf(
                FocusTrail(
                    id = "trail:1",
                    title = "Memory Foundations",
                    goal = "Build a reliable palace",
                    steps = listOf(
                        TrailStep(palace, TrailLevel.Beginner, "Start with loci", "review daily", done = true),
                        TrailStep(cafe, TrailLevel.Advanced, "Complex examples", "", done = false),
                    ),
                ),
            ),
            playlists = listOf(
                VaultPlaylist("local:1", "Study Night", listOf(palace, cafe)),
            ),
            videos = listOf(
                VaultVideo(palace, VaultSource.History),
                VaultVideo(video("ghi", "Cellular Repair", "Maker"), VaultSource.Download),
                VaultVideo(cafe, VaultSource.Playlist, "Study Night"),
            ),
        )
    }

    @Test
    fun blankQueryBrowsesMomentsTrailsAndPlaylistsOnly() {
        val hits = vaultSearch(sample(), "  ")
        assertEquals(
            listOf("moment:abc:65000", "moment:def:12000", "trail:trail:1", "playlist:local:1"),
            hits.map { it.key },
        )
        assertTrue(hits[0] is VaultHit.Moment)
        assertTrue(hits[2] is VaultHit.Trail)
        assertTrue(hits[3] is VaultHit.Playlist)
    }

    @Test
    fun searchFindsNotesTimestampsAndDoesNotMixVideos() {
        val data = sample()
        val moment = vaultSearch(data, "Loci TECHNIQUE").single() as VaultHit.Moment
        assertEquals("abc", moment.moment.videoId)
        assertEquals(65_000L, moment.moment.ms)
        assertEquals("Remember the loci technique", moment.moment.note)
        // The timestamp link is generated from that same moment's video id.
        assertTrue(vaultExportText(data).contains("https://youtu.be/abc?t=65"))
    }

    @Test
    fun searchFoldsAccentsAndMatchesTrailStepsAndLevels() {
        val data = sample()
        assertTrue(vaultSearch(data, "cafe").any { it is VaultHit.Step && it.step.video.id == "def" })
        val step = vaultSearch(data, "loci daily").single() as VaultHit.Step
        assertEquals("trail:1", step.trail.id)
        assertEquals("abc", step.step.video.id)
        assertTrue(vaultSearch(data, "ADVANCED complex").any { it is VaultHit.Step && it.step.video.id == "def" })
        assertTrue(vaultSearch(data, "memory foundations").any { it is VaultHit.Trail && it.trail.id == "trail:1" })
        assertTrue(vaultSearch(data, "reliable palace").any { it is VaultHit.Trail })
    }

    @Test
    fun searchFindsLocalVideosAndPlaylists() {
        val data = sample()
        val downloaded = vaultSearch(data, "repair maker").single() as VaultHit.Video
        assertEquals("ghi", downloaded.entry.video.id)
        assertEquals(VaultSource.Download, downloaded.entry.source)
        // The playlist's name is also the source detail on its video entries, so both hit.
        val hits = vaultSearch(data, "study night")
        val playlist = hits.filterIsInstance<VaultHit.Playlist>().single()
        assertEquals("local:1", playlist.playlist.id)
        assertEquals(2, playlist.playlist.videos.size)
        assertTrue(hits.any { it is VaultHit.Video && it.entry.video.id == "def" })
        assertTrue(vaultSearch(data, "nothingmatches").isEmpty())
        assertTrue(vaultSearch(data, "loci", limit = 0).isEmpty())
        assertEquals(1, vaultSearch(data, "a", limit = 1).size)
    }

    @Test
    fun exportContainsEveryStoredFactAndNoGeneratedSummary() {
        val text = vaultExportText(sample())
        assertTrue(text.startsWith("# NBTUBE Knowledge Vault"))
        assertTrue(text.contains("## Saved moments"))
        assertTrue(text.contains("Remember the loci technique"))
        assertTrue(text.contains("https://youtu.be/abc?t=65"))
        assertTrue(text.contains("https://youtu.be/def?t=12"))
        assertTrue(text.contains("## Focus Trails"))
        assertTrue(text.contains("# Memory Foundations"))
        assertTrue(text.contains("Progress: 1/2"))
        assertTrue(text.contains("Why: Start with loci"))
        assertTrue(text.contains("Note: review daily"))
        assertTrue(text.contains("## Local playlists"))
        assertTrue(text.contains("Study Night"))
        assertTrue(text.contains("## Videos on this phone"))
        assertTrue(text.contains("Cellular Repair"))
        assertTrue(text.contains("(download)"))
        // Videos already listed in a playlist are not repeated in the extra section.
        assertEquals(1, Regex("https://youtu\\.be/ghi").findAll(text).count())
        assertFalse(text.contains("(empty)"))
        assertTrue(vaultExportText(VaultData()).contains("No saved moments, trails, playlists or videos"))
    }
}
