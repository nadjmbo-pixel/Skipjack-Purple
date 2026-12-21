package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Playlists kept on this phone, so saving to a playlist works without a Google session.
 * shortcut: local only (not synced to YouTube or other devices) until offline account playlists exist.
 */
object LocalPlaylists {
    private const val PREFS = "local_playlists"
    private const val KEY = "lists"
    private const val ID_PREFIX = "local:"
    private var prefs: SharedPreferences? = null

    @Immutable
    data class Playlist(val id: String, val title: String, val videos: List<VideoItem>, val remoteId: String? = null)

    var lists by mutableStateOf<List<Playlist>>(emptyList())
        private set

    fun init(context: Context) {
        StartupIo.loadPrefs("local playlists", context, PREFS, { p -> localPlaylistsFromJson(p.getString(KEY, null)) }) { p, loaded ->
            prefs = p
            lists = loaded
        }
    }

    fun isLocal(id: String) = id.startsWith(ID_PREFIX)

    fun videos(id: String): List<VideoItem> = lists.firstOrNull { it.id == id }?.videos.orEmpty()

    fun remoteId(id: String): String? = lists.firstOrNull { it.id == id }?.remoteId

    fun setRemoteId(id: String, remoteId: String) {
        if (GuestMode.active) return
        lists = lists.map { if (it.id == id) it.copy(remoteId = remoteId) else it }
        save()
    }

    fun create(title: String, video: VideoItem?): String {
        if (GuestMode.active) return ""
        val id = ID_PREFIX + UUID.randomUUID()
        lists = lists + Playlist(id, title, listOfNotNull(video))
        save()
        return id
    }

    fun add(playlistId: String, video: VideoItem) {
        if (GuestMode.active) return
        lists = lists.map { pl ->
            if (pl.id != playlistId || pl.videos.any { it.id == video.id }) pl
            else pl.copy(videos = listOf(video) + pl.videos)
        }
        save()
    }

    /** Puts [video] back at [index] (Undo after a removal). */
    fun put(playlistId: String, index: Int, video: VideoItem) {
        if (GuestMode.active) return
        lists = lists.map { pl ->
            if (pl.id != playlistId || pl.videos.any { it.id == video.id }) pl
            else pl.copy(videos = pl.videos.toMutableList().also { it.add(index.coerceIn(0, it.size), video) })
        }
        save()
    }

    fun remove(playlistId: String, videoId: String) {
        if (GuestMode.active) return
        lists = lists.map { pl ->
            if (pl.id != playlistId) pl else pl.copy(videos = pl.videos.filterNot { it.id == videoId })
        }
        save()
    }

    fun delete(playlistId: String) {
        if (GuestMode.active) return
        lists = lists.filterNot { it.id == playlistId }
        save()
    }

    fun refs(): List<PlaylistRef> =
        lists.map { PlaylistRef(it.id, it.title, it.videos.firstOrNull()?.thumbnail, null) }

    /** How many duplicate playlists (same name) and repeated videos a merge would remove. */
    fun duplicates(): Int = duplicateExtras(lists)

    /** Merges same-named local playlists and drops repeated videos in each; returns how many entries went. */
    fun mergeDuplicates(): Int {
        if (GuestMode.active) return 0
        val gone = duplicateExtras(lists)
        if (gone == 0) return 0
        lists = mergeLocalPlaylists(lists)
        save()
        return gone
    }

    private fun save() {
        prefs?.edit()?.putString(KEY, localPlaylistsJson(lists))?.apply()
    }
}

internal fun localPlaylistsJson(lists: List<LocalPlaylists.Playlist>): String {
    val arr = JSONArray()
    lists.forEach { pl ->
        arr.put(JSONObject().put("id", pl.id).put("title", pl.title).put("videos", homeCacheJson(pl.videos)).put("r", pl.remoteId ?: ""))
    }
    return arr.toString()
}

/** Same-named lists (ignoring case and outer spaces) become one, videos keep first-seen order, ids unique. */
internal fun mergeLocalPlaylists(lists: List<LocalPlaylists.Playlist>): List<LocalPlaylists.Playlist> {
    val merged = LinkedHashMap<String, LocalPlaylists.Playlist>()
    lists.forEach { pl ->
        val key = pl.title.trim().lowercase()
        val videos = (merged[key]?.videos.orEmpty() + pl.videos).distinctBy { it.id }
        merged[key] = merged[key]?.copy(videos = videos) ?: pl.copy(videos = videos)
    }
    return merged.values.toList()
}

internal fun duplicateExtras(lists: List<LocalPlaylists.Playlist>): Int =
    (lists.size - mergeLocalPlaylists(lists).size) + (lists.sumOf { it.videos.size } - mergeLocalPlaylists(lists).sumOf { it.videos.size })

internal fun localPlaylistsFromJson(text: String?): List<LocalPlaylists.Playlist> {
    if (text.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(text)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            LocalPlaylists.Playlist(o.getString("id"), o.optString("title"), homeCacheFromJson(o.optString("videos")), o.optString("r").ifBlank { null })
        }
    }.getOrDefault(emptyList())
}
