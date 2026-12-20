package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPlaylistsTest {
    private fun video(id: String) = VideoItem(
        id = id, title = "Title $id", channel = "Channel", channelUrl = null, thumbnail = "thumb",
        avatar = null, durationSec = 10, views = 5, uploaded = null,
    )

    @Test
    fun codecRoundTripsPlaylistsAndVideos() {
        val lists = listOf(
            LocalPlaylists.Playlist("local:1", "Favourites", listOf(video("a"), video("b"))),
            LocalPlaylists.Playlist("local:2", "Empty", emptyList()),
        )
        val decoded = localPlaylistsFromJson(localPlaylistsJson(lists))
        assertEquals(lists, decoded)
        assertTrue(localPlaylistsFromJson("garbage").isEmpty())
    }

    @Test
    fun createAddDuplicatePutAndRemove() {
        val id = LocalPlaylists.create("Mine", video("a"))
        assertTrue(LocalPlaylists.isLocal(id))
        assertEquals(listOf("a"), LocalPlaylists.videos(id).map { it.id })
        LocalPlaylists.add(id, video("a"))
        LocalPlaylists.add(id, video("b"))
        assertEquals(listOf("b", "a"), LocalPlaylists.videos(id).map { it.id })
        LocalPlaylists.remove(id, "b")
        LocalPlaylists.put(id, 1, video("b"))
        assertEquals(listOf("a", "b"), LocalPlaylists.videos(id).map { it.id })
        LocalPlaylists.remove(id, "a")
        assertEquals(listOf("b"), LocalPlaylists.videos(id).map { it.id })
        assertEquals(video("b").thumbnail, LocalPlaylists.refs().first { it.id == id }.thumbnail)
        LocalPlaylists.delete(id)
        assertTrue(LocalPlaylists.refs().none { it.id == id })
    }

    @Test
    fun mergeSameNamedListsAndDropRepeatedVideos() {
        val lists = listOf(
            LocalPlaylists.Playlist("local:1", "Favourites", listOf(video("a"), video("b"))),
            LocalPlaylists.Playlist("local:2", " Other ", listOf(video("c"))),
            LocalPlaylists.Playlist("local:3", "favourites", listOf(video("b"), video("d"))),
        )
        assertEquals(2, duplicateExtras(lists))
        val merged = mergeLocalPlaylists(lists)
        assertEquals(listOf("Favourites", " Other "), merged.map { it.title })
        assertEquals(listOf("a", "b", "d"), merged[0].videos.map { it.id })
        assertEquals(listOf("c"), merged[1].videos.map { it.id })
        assertEquals(0, duplicateExtras(merged))
    }
}
