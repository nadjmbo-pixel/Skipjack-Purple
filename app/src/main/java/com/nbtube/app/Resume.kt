package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Where each video was left off. Written by the playback service (so it keeps saving in
 * the background and survives the app being killed), read when a video opens and by the
 * thumbnails' progress bars. Finished videos are forgotten, so they restart from 0.
 */
object ResumeStore {
    private const val MAX_ENTRIES = 500
    /** Closer than this to either end isn't worth resuming. */
    private const val EDGE_MS = 10_000L

    private var prefs: SharedPreferences? = null
    /** Ids read or changed on main before the background load landed, so it never overwrites them. */
    private val touched = HashSet<String>()
    /** Saves made before the prefs handle arrived on main: id → value (null = removed). */
    private val pending = LinkedHashMap<String, String?>()
    private var loaded = false
    /** id → (positionMs, durationMs), also observable by the UI. */
    val positions = mutableStateMapOf<String, Pair<Long, Long>>()

    fun init(context: Context) {
        // Opening the prefs file and parsing every saved position are disk/JSON work: StartupIo reads them,
        // then the result (and the handle) is published on main. Writes made meanwhile are kept in [pending].
        StartupIo.loadPrefs("resume positions", context, "resume", { p ->
            buildList {
                p.all.forEach { (id, value) ->
                    val parts = (value as? String)?.split(',') ?: return@forEach
                    val pos = parts.getOrNull(0)?.toLongOrNull() ?: return@forEach
                    val dur = parts.getOrNull(1)?.toLongOrNull() ?: 0L
                    add(id to (pos to dur))
                }
            }
        }) { p, read ->
            prefs = p
            if (pending.isNotEmpty()) {
                val edit = p.edit()
                pending.forEach { (id, value) ->
                    if (value == null) edit.remove(id) else edit.putString(id, value)
                }
                edit.apply()
                pending.clear()
            }
            loaded = true
            read.forEach { (id, spot) -> if (id !in touched && id !in positions) positions[id] = spot }
        }
    }

    /** Where to start [id], or 0. */
    fun startPosition(id: String): Long = positions[id]?.first ?: 0L

    /** The spot kept for [id], else the player's default position (a live stream's is its edge). */
    fun startPositionOrUnset(id: String): Long = positions[id]?.first ?: androidx.media3.common.C.TIME_UNSET

    /** 0..1 watched, or null if never started / finished. For thumbnail bars. */
    fun progress(id: String): Float? {
        val (pos, dur) = positions[id] ?: return null
        return if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else null
    }

    /** Unwatched time left in ms, or null if not partially watched. */
    fun remainingMs(id: String): Long? {
        val (pos, dur) = positions[id] ?: return null
        return if (dur > 0L) (dur - pos).coerceAtLeast(0L) else null
    }

    fun save(id: String, positionMs: Long, durationMs: Long) {
        if (GuestMode.active || id.isBlank() || durationMs <= 0 || durationMs == C.TIME_UNSET) return
        if (positionMs < EDGE_MS || positionMs > durationMs - EDGE_MS) {
            // Barely started or essentially finished: nothing to resume.
            if (!loaded) touched += id
            positions.remove(id)
            val p = prefs
            if (p != null) p.edit().remove(id).apply() else if (!loaded) pending[id] = null
            return
        }
        if (!loaded) touched += id
        positions[id] = positionMs to durationMs
        val value = "$positionMs,$durationMs"
        val p = prefs
        if (p != null) p.edit().putString(id, value).apply() else if (!loaded) pending[id] = value
        if (positions.size > MAX_ENTRIES) trim()
    }

    private fun trim() {
        // Oldest-first isn't tracked; dropping arbitrary extras is fine at this size.
        val extra = positions.keys.take(positions.size - MAX_ENTRIES)
        val p = prefs
        val edit = p?.edit()
        extra.forEach {
            if (!loaded) touched += it
            positions.remove(it)
            if (edit != null) edit.remove(it) else if (!loaded) pending[it] = null
        }
        edit?.apply()
    }
}

/** Rounded hours & minutes for short human labels ("14m left", "1h 12m left", "47 min"). */
internal data class CompactDuration(val hours: Int, val minutes: Int, val underOneMinute: Boolean)

internal fun compactDurationFromMs(ms: Long): CompactDuration? {
    if (ms <= 0L) return null
    if (ms < 60_000L) return CompactDuration(0, 0, underOneMinute = true)
    val totalMin = ((ms + 30_000L) / 60_000L).toInt().coerceAtLeast(1)
    return CompactDuration(totalMin / 60, totalMin % 60, underOneMinute = false)
}

/**
 * What was loaded when the app last went away: the current video and the queue behind it.
 * Written by the service on every playlist change, so a crash, force stop or swipe from
 * Recents leaves it in place; closing the mini-player empties the playlist and so clears it.
 * On the next launch the UI puts it back, paused, at the video's [ResumeStore] position.
 */
object SavedSession {
    class Entry(val id: String, val title: String, val channel: String, val thumbnail: String?, val durationSec: Long)

    private var prefs: SharedPreferences? = null
    /** Loaded in the background at startup; [save] updates it so reads stay coherent. */
    @Volatile private var cached: List<Entry>? = null
    /** True once the startup read/write has settled; main-thread callers restore only after this. */
    @Volatile private var diskLoaded = false
    private var dirty = false
    private val waiters = ArrayList<() -> Unit>()

    fun init(context: Context) {
        // Open and decode the saved queue off the main thread; publish on main. A read before this lands
        // must not overwrite the disk copy, so [load] returns empty until [diskLoaded] and callers wait.
        StartupIo.loadPrefs("saved session", context, "session", { p ->
            val raw = p.getString("items", null) ?: return@loadPrefs emptyList()
            parse(raw) { p.edit().remove("items").apply() }
        }) { p, loaded ->
            prefs = p
            val current = cached
            if (dirty && current != null) {
                dirty = false
                write(p, current)
            } else if (current == null) {
                cached = loaded
            }
            diskLoaded = true
            val pendingWaiters = waiters.toList()
            waiters.clear()
            pendingWaiters.forEach { it() }
        }
    }

    val isLoaded get() = diskLoaded
    fun whenLoaded(block: () -> Unit) {
        if (diskLoaded) block() else waiters += block
    }

    private fun parse(raw: String, drop: () -> Unit): List<Entry> = try {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Entry(o.getString("id"), o.optString("title"), o.optString("channel"), o.optString("thumbnail").ifBlank { null }, o.optLong("duration"))
        }
    } catch (e: JSONException) {
        // Unreadable (older format, partial write): start clean rather than fail every launch.
        AppLog.w("MyTube", "saved session unreadable, dropped", e)
        drop()
        emptyList()
    }

    /** Current video first, then the queue; empty when nothing was left open (or still loading). */
    fun load(): List<Entry> {
        cached?.let { return it }
        if (!diskLoaded) return emptyList()
        val raw = prefs?.getString("items", null)
        if (raw == null) {
            cached = emptyList()
            return emptyList()
        }
        return parse(raw) { prefs?.edit()?.remove("items")?.apply() }.also { cached = it }
    }

    fun save(items: List<Entry>) {
        val snapshot = items.toList()
        cached = snapshot
        val p = prefs
        if (p == null) { dirty = true; return }
        write(p, snapshot)
    }

    private fun write(p: SharedPreferences, snapshot: List<Entry>) {
        if (snapshot.isEmpty()) {
            StartupIo.write("saved session") { p.edit().remove("items").apply() }
            return
        }
        val json = JSONArray().apply {
            snapshot.forEach {
                put(
                    JSONObject().put("id", it.id).put("title", it.title).put("channel", it.channel)
                        .put("thumbnail", it.thumbnail.orEmpty()).put("duration", it.durationSec),
                )
            }
        }.toString()
        StartupIo.write("saved session") { p.edit().putString("items", json).apply() }
    }
}

/** Service-side: keeps [SavedSession] equal to the player's [current, ...queue]. */
@OptIn(UnstableApi::class)
class SessionSaver : Player.Listener {
    override fun onEvents(player: Player, events: Player.Events) {
        if (!events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_MEDIA_METADATA_CHANGED)) return
        // Without the UI connected nothing trims finished items off the front: start at the current one.
        val from = player.currentMediaItemIndex.takeIf { player.mediaItemCount > 0 } ?: 0
        SavedSession.save(
            (from until player.mediaItemCount).map { i ->
                val media = player.getMediaItemAt(i)
                val meta = media.mediaMetadata
                SavedSession.Entry(
                    id = media.mediaId,
                    title = meta.title?.toString().orEmpty(),
                    channel = meta.artist?.toString().orEmpty(),
                    thumbnail = meta.artworkUri?.toString(),
                    durationSec = (meta.durationMs ?: 0L) / 1000,
                )
            }.filter { it.id.isNotBlank() },
        )
    }
}

/**
 * Service-side saver: every 5 s while playing, and on pause, seek, item change and stop.
 * Runs on the player's (main) looper.
 */
class ResumeSaver(private val player: Player) : Player.Listener {
    private val handler = Handler(Looper.getMainLooper())
    private var lastId: String? = null
    private val tick = object : Runnable {
        override fun run() {
            if (player.isCurrentMediaItemLive) liveSeconds += 5
            saveNow()
            if (player.isPlaying) handler.postDelayed(this, 5_000)
        }
    }

    /** Seconds of a live stream played, counted by the 5 s tick: a minute marks it watched (it has no end). */
    private var liveSeconds = 0

    fun saveNow() {
        val id = player.currentMediaItem?.mediaId ?: return
        if (lastId != id) liveSeconds = 0
        lastId = id
        // A live stream's spot is in a window that moves with the stream: nothing to come back to (Live.kt).
        if (player.isCurrentMediaItemLive || StreamCache.isLive(id)) {
            if (liveSeconds >= 60) WatchedStore.mark(id)
            return
        }
        ResumeStore.save(id, player.currentPosition, player.duration)
        val duration = player.duration
        if (duration > 0 && duration != C.TIME_UNSET && player.currentPosition >= duration * WatchedStore.Share) WatchedStore.mark(id)
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        mediaItem?.let(RecentVideos::add)
        Downloads.playingId = mediaItem?.mediaId
        // Automatic downloads already watched go now that the player has moved off them (Downloads.deleteWatched).
        Downloads.clearWatched(currentId = mediaItem?.mediaId)
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        PlaybackService.playing = isPlaying
        handler.removeCallbacks(tick)
        if (isPlaying) handler.postDelayed(tick, 5_000) else saveNow()
    }

    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
        // Leaving a video (auto-advance, skip): record where the old one ended.
        val oldId = oldPosition.mediaItem?.mediaId
        if (oldId != null && oldId != newPosition.mediaItem?.mediaId) {
            val duration = player.duration.takeIf { lastId == oldId && !StreamCache.isLive(oldId) } ?: 0L
            if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) { ResumeStore.save(oldId, Long.MAX_VALUE, Long.MAX_VALUE); WatchedStore.mark(oldId) }
            else if (duration > 0) {
                ResumeStore.save(oldId, oldPosition.positionMs, duration)
                if (oldPosition.positionMs >= duration * WatchedStore.Share) WatchedStore.mark(oldId)
            }
        } else saveNow()
    }

    override fun onPlaybackStateChanged(state: Int) {
        if (state == Player.STATE_ENDED) player.currentMediaItem?.mediaId?.let { ResumeStore.save(it, Long.MAX_VALUE, Long.MAX_VALUE); WatchedStore.mark(it) }
    }
}

/**
 * Videos watched to the end, or past [Share] of their length (0.6.0): "Hide videos I've watched" on Home and
 * Subscriptions, Watch later's "Hide watched", Subscriptions' "Unwatched only", and Downloads' "Delete after
 * watching". [ResumeStore] forgets a finished video (so it restarts from 0), so it can't answer this. Only what
 * nbtube played counts. Written by the service (main looper), read by the UI.
 */
object WatchedStore {
    const val Share = 0.9f
    private const val MAX = 2_000
    private var prefs: SharedPreferences? = null
    /** Oldest first (for trimming). */
    private val order = ArrayList<String>()
    val ids = mutableStateMapOf<String, Unit>()

    fun init(context: Context) {
        StartupIo.loadPrefs("watched", context, "watched", { p ->
            p.getString("ids", null)?.split(',')?.filter { it.isNotBlank() }?.distinct().orEmpty()
        }) { p, saved ->
            prefs = p
            saved.forEach { id -> if (id !in ids) { order += id; ids[id] = Unit } }
        }
    }

    fun watched(id: String) = id in ids

    /** Watched ids, oldest first (for eviction when downloads run out of space). */
    internal fun watchedOrder(): List<String> = order.toList()

    fun mark(id: String) {
        if (GuestMode.active || id.isBlank() || id in ids) return
        order += id
        ids[id] = Unit
        while (order.size > MAX) ids.remove(order.removeAt(0))
        prefs?.edit()?.putString("ids", order.joinToString(","))?.apply()
    }

    /** A card's long-press: the video counts as new again ("Hide watched" shows it, a download stays). */
    fun unmark(id: String) {
        if (ids.remove(id) == null) return
        order.remove(id)
        prefs?.edit()?.putString("ids", order.joinToString(","))?.apply()
    }
}

/**
 * The videos opened lately, newest first, with what a card needs (0.6.0): the home-screen widget's Continue
 * watching works signed out and offline from it (Library's comes from the account's history). Written by the
 * service as the player moves to a video.
 */
object RecentVideos {
    private const val MAX = 500
    private var prefs: SharedPreferences? = null
    val items = mutableStateListOf<VideoItem>()

    fun init(context: Context) {
        StartupIo.loadPrefs("recent videos", context, "recent", { p ->
            runCatching {
                val arr = JSONArray(p.getString("items", null) ?: return@loadPrefs emptyList())
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    VideoItem(
                        id = o.getString("id"), title = o.optString("title"), channel = o.optString("channel"), channelUrl = null,
                        thumbnail = o.optString("thumbnail").ifBlank { null }, avatar = null, durationSec = o.optLong("durationSec"),
                        views = -1, uploaded = null,
                    )
                }
            }.onFailure { p.edit().remove("items").apply() }.getOrDefault(emptyList())
        }) { p, saved ->
            prefs = p
            val existing = items.mapTo(HashSet()) { it.id }
            // A video played before the load finished stays newest; older saved ones follow.
            items += saved.filterNot { it.id in existing }
        }
    }

    fun add(media: MediaItem) {
        if (GuestMode.active) return
        val id = media.mediaId.ifBlank { return }
        val m = media.mediaMetadata
        val title = m.title?.toString().orEmpty()
        if (title.isBlank()) return
        val item = VideoItem(
            id = id, title = title, channel = m.artist?.toString().orEmpty(), channelUrl = null,
            thumbnail = m.artworkUri?.toString() ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg", avatar = null,
            durationSec = (m.durationMs ?: 0L) / 1000L, views = -1, uploaded = null,
        )
        items.removeAll { it.id == id }
        items.add(0, item)
        Wrapped.add(item)
        while (items.size > MAX) items.removeAt(items.lastIndex)
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("title", it.title).put("channel", it.channel).put("thumbnail", it.thumbnail).put("durationSec", it.durationSec)) }
        prefs?.edit()?.putString("items", arr.toString())?.apply()
    }

    /** Started but not finished, newest first: Continue watching. */
    fun unfinished(): List<VideoItem> = if (GuestMode.active) emptyList() else items.filter { ResumeStore.progress(it.id) != null }
}

/** Watch history shown in the app: local plays first, then account entries not played here. */
internal fun mergeWatchHistory(local: List<VideoItem>, remote: List<VideoItem>): List<VideoItem> =
    (local + remote).distinctBy { it.id }
