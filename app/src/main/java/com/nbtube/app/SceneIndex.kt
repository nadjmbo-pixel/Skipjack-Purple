package com.nbtube.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * NBTUBE Scene Search (P0): a local, full-text index of transcript/caption lines the app has
 * loaded. Search happens entirely on the phone through SQLite FTS4; no remote AI service,
 * transcript text or query ever leaves the device. Every result carries the video it came
 * from and the exact start time of the matched caption cue, so opening it seeks to that line.
 */
@Immutable
data class SceneSegment(
    val videoId: String,
    val language: String,
    val startMs: Long,
    val endMs: Long,
    val source: String,
    val text: String,
    val normalized: String,
)

/** One indexed video's metadata, enough to show a card and open the video later. */
@Immutable
data class SceneVideo(
    val videoId: String,
    val title: String,
    val channel: String,
    val channelUrl: String?,
    val thumbnail: String?,
    val durationSec: Long,
    val views: Long,
    val uploaded: String?,
    val language: String,
    val source: String,
    val segments: Int,
    val updatedAt: Long,
)

/** A transcript match: actual stored line plus its video, language, source and timestamp. */
@Immutable
data class SceneSearchResult(
    val video: SceneVideo,
    val startMs: Long,
    val endMs: Long,
    val language: String,
    val source: String,
    val text: String,
    val excerpt: String,
) {
    val key: String get() = "${video.videoId}-$startMs-${text.hashCode()}"
    /** Where playback starts when this result is opened. */
    val openAtMs: Long get() = startMs
}

internal const val SceneSourceTranscript = "transcript"

/** Lowercased, accent-folded text for the FTS index. The original line is always kept alongside. */
internal fun sceneNormalize(text: String): String = foldWords(text).trim()

/** Query words split from punctuation and folded the same way as indexed lines. */
internal fun sceneQueryTokens(query: String): List<String> =
    sceneNormalize(query)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .asSequence()
        .map { it.take(48) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(8)
        .toList()

/**
 * An FTS4 query over the `norm` column. Tokens contain only letters/digits, so no FTS
 * operator or quote from the user can leak into the expression. Prefix matching keeps
 * partial words useful while typing.
 */
internal fun sceneFtsQuery(query: String): String? {
    val tokens = sceneQueryTokens(query)
    if (tokens.isEmpty()) return null
    return tokens.joinToString(" AND ") { "norm:$it*" }
}

/** A verbatim excerpt of [text] around the first matching query word, with ellipses if trimmed. */
internal fun sceneExcerpt(text: String, query: String, maxChars: Int = 180): String {
    val clean = text.replace(Regex("\\s+"), " ").trim()
    if (clean.length <= maxChars || maxChars <= 0) return clean
    val folded = foldWords(clean)
    val hits = sceneQueryTokens(query).map { folded.indexOf(it) }.filter { it >= 0 }
    val center = if (hits.isEmpty()) 0 else hits.minOrNull()!!
    // Keep a little context before the match; accented characters can shift folded indices by
    // a few places at most, so the centre is clamped to valid raw bounds before cutting.
    val start = (center - maxChars / 3).coerceIn(0, clean.length - maxChars)
    val end = min(clean.length, start + maxChars)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < clean.length) "…" else ""
    return prefix + clean.substring(start, end).trim() + suffix
}

/** Caption cues become timestamped segments; blank cues and invented/empty ranges are skipped. */
internal fun sceneSegmentsFromCues(
    videoId: String,
    language: String,
    cues: List<CaptionCue>,
    source: String = SceneSourceTranscript,
): List<SceneSegment> = cues.mapNotNull { cue ->
    val text = cue.text.replace(Regex("\\s+"), " ").trim()
    if (text.isBlank() || cue.startMs < 0L) return@mapNotNull null
    val end = if (cue.endMs > cue.startMs) cue.endMs else cue.startMs + 1L
    SceneSegment(videoId, language, cue.startMs, end, source, text, sceneNormalize(text))
        .takeIf { it.normalized.isNotBlank() }
}

/** Join a stored video with one of its stored segments into a UI/search result. */
internal fun sceneResultOf(video: SceneVideo, segment: SceneSegment, query: String): SceneSearchResult {
    require(segment.videoId == video.videoId) { "segment does not belong to the video" }
    return SceneSearchResult(
        video = video,
        startMs = segment.startMs,
        endMs = segment.endMs,
        language = segment.language,
        source = segment.source,
        text = segment.text,
        excerpt = sceneExcerpt(segment.text, query),
    )
}

/** Keep at most [perVideo] matches per video and [limit] overall, preserving index order. */
internal fun sceneCollapseResults(
    results: List<SceneSearchResult>,
    perVideo: Int = 3,
    limit: Int = 40,
): List<SceneSearchResult> {
    val counts = HashMap<String, Int>()
    val out = ArrayList<SceneSearchResult>(min(limit, results.size))
    for (r in results) {
        val n = counts[r.video.videoId] ?: 0
        if (n >= perVideo) continue
        counts[r.video.videoId] = n + 1
        out += r
        if (out.size >= limit) break
    }
    return out
}

/** The video item and exact playback start a Scene Search tap should hand to the player. */
internal fun sceneOpenTarget(result: SceneSearchResult): Pair<VideoItem, Long> =
    result.video.toVideoItem() to result.openAtMs

internal fun SceneVideo.toVideoItem(): VideoItem = VideoItem(
    id = videoId,
    title = title,
    channel = channel,
    channelUrl = channelUrl,
    thumbnail = thumbnail,
    avatar = null,
    durationSec = durationSec,
    views = views,
    uploaded = uploaded,
)

/** App-wide local scene index state, backed by one SQLite FTS4 database in the app's private storage. */
object SceneIndex {
    private var appContext: Context? = null
    private var helper: SceneDb? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    /** Latest cues signature queued or already stored per video; identical repeats are ignored. */
    private val pending = ConcurrentHashMap<String, Int>()
    private val running = HashSet<String>()
    private val writeMutex = Mutex()

    var ready by mutableStateOf(false)
        private set
    /** Video ids with caption segments queued or being written right now. */
    var indexingIds by mutableStateOf<List<String>>(emptyList())
        private set
    var indexedVideos by mutableIntStateOf(0)
        private set
    var indexedSegments by mutableIntStateOf(0)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Bumped after every write/delete so open UI can refresh its results and video list. */
    var generation by mutableIntStateOf(0)
        private set

    /** Called from Application.onCreate: only remembers the context and reads counts off the main thread. */
    fun init(context: Context) {
        appContext = context.applicationContext
        scope.launch {
            runCatching { refreshStats() }
                .onFailure { AppLog.w(TAG, "scene index: couldn't read counts", it) }
        }
    }

    private fun db(): SceneDb {
        val ctx = appContext ?: throw IllegalStateException("SceneIndex is not initialised")
        return helper ?: synchronized(this) {
            helper ?: SceneDb(ctx).also { helper = it }
        }
    }

    /**
     * Stores [cues] for [video] with [track]'s language, replacing any earlier copy. Indexing is
     * skipped in Guest Mode, and repeated calls with the same cues are ignored. Returns at once;
     * the database work runs on the IO dispatcher and progress is exposed through this object.
     */
    fun indexCaptions(video: VideoItem, track: CaptionTrack, cues: List<CaptionCue>) {
        if (GuestMode.active) return
        val segments = sceneSegmentsFromCues(video.id, track.base, cues)
        if (segments.isEmpty()) return
        val signature = segments.hashCode()
        synchronized(pending) {
            if (pending[video.id] == signature) return
            pending[video.id] = signature
        }
        scope.launch {
            synchronized(running) { running += video.id }
            publishIndexing()
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    writeMutex.withLock {
                        // Newer cues arrived while this job waited: let the newer job write instead.
                        if (pending[video.id] != signature) return@withLock false
                        db().replaceVideo(
                            SceneVideo(
                                videoId = video.id,
                                title = video.title,
                                channel = video.channel,
                                channelUrl = video.channelUrl,
                                thumbnail = video.thumbnail,
                                durationSec = video.durationSec,
                                views = video.views,
                                uploaded = video.uploaded,
                                language = track.base,
                                source = SceneSourceTranscript,
                                segments = segments.size,
                                updatedAt = System.currentTimeMillis(),
                            ),
                            segments,
                        )
                        true
                    }
                }
            }
            result.onSuccess { stored ->
                if (stored) {
                    error = null
                    refreshStats()
                    generation++
                } else if (pending[video.id] == signature) {
                    pending.remove(video.id)
                }
            }.onFailure {
                AppLog.w(TAG, "scene index: couldn't index ${video.id}", it)
                if (pending[video.id] == signature) pending.remove(video.id)
                error = it.message ?: it.javaClass.simpleName
            }
            synchronized(running) { running -= video.id }
            publishIndexing()
        }
    }

    private fun publishIndexing() {
        // Ids only: the UI counts what is being indexed without holding stale titles.
        indexingIds = synchronized(running) { running.toList() }
    }

    suspend fun search(query: String, limit: Int = 40): List<SceneSearchResult> {
        val fts = sceneFtsQuery(query) ?: return emptyList()
        return withContext(Dispatchers.IO) {
            db().search(fts, query, limit)
        }
    }

    suspend fun videos(): List<SceneVideo> = withContext(Dispatchers.IO) { db().videos() }

    suspend fun deleteVideo(videoId: String) {
        withContext(Dispatchers.IO) { db().deleteVideo(videoId) }
        pending.remove(videoId)
        synchronized(running) { running -= videoId }
        publishIndexing()
        refreshStats()
        generation++
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { db().clear() }
        pending.clear()
        synchronized(running) { running.clear() }
        publishIndexing()
        refreshStats()
        error = null
        generation++
    }

    suspend fun refreshStats() {
        val (videos, segments) = withContext(Dispatchers.IO) { db().stats() }
        indexedVideos = videos
        indexedSegments = segments
        ready = true
    }

    private class SceneDb(context: Context) : SQLiteOpenHelper(context, "scene_index.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE scene_videos (
                    video_id TEXT PRIMARY KEY,
                    title TEXT NOT NULL,
                    channel TEXT NOT NULL,
                    channel_url TEXT,
                    thumbnail TEXT,
                    duration_sec INTEGER NOT NULL,
                    views INTEGER NOT NULL,
                    uploaded TEXT,
                    language TEXT NOT NULL,
                    source TEXT NOT NULL,
                    segments INTEGER NOT NULL,
                    updated_at INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE scene_segments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    video_id TEXT NOT NULL,
                    language TEXT NOT NULL,
                    start_ms INTEGER NOT NULL,
                    end_ms INTEGER NOT NULL,
                    source TEXT NOT NULL,
                    text TEXT NOT NULL,
                    norm TEXT NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX idx_scene_segments_video ON scene_segments(video_id)")
            createFts(db)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // The index is derived from captions and can always be rebuilt; never touches user data.
            db.execSQL("DROP TABLE IF EXISTS scene_fts")
            db.execSQL("DROP TABLE IF EXISTS scene_segments")
            db.execSQL("DROP TABLE IF EXISTS scene_videos")
            onCreate(db)
        }

        private fun createFts(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE VIRTUAL TABLE scene_fts USING fts4(
                    video_id, language, source, text, norm,
                    tokenize=unicode61 "remove_diacritics=2"
                )""",
            )
        }

        fun replaceVideo(video: SceneVideo, segments: List<SceneSegment>) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                deleteRows(db, video.videoId)
                val cv = ContentValues().apply {
                    put("video_id", video.videoId)
                    put("title", video.title)
                    put("channel", video.channel)
                    put("channel_url", video.channelUrl)
                    put("thumbnail", video.thumbnail)
                    put("duration_sec", video.durationSec)
                    put("views", video.views)
                    put("uploaded", video.uploaded)
                    put("language", video.language)
                    put("source", video.source)
                    put("segments", video.segments)
                    put("updated_at", video.updatedAt)
                }
                db.insertOrThrow("scene_videos", null, cv)
                for (s in segments) {
                    val scv = ContentValues().apply {
                        put("video_id", s.videoId)
                        put("language", s.language)
                        put("start_ms", s.startMs)
                        put("end_ms", s.endMs)
                        put("source", s.source)
                        put("text", s.text)
                        put("norm", s.normalized)
                    }
                    val rowId = db.insertOrThrow("scene_segments", null, scv)
                    db.execSQL(
                        "INSERT INTO scene_fts(docid, video_id, language, source, text, norm) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf(rowId, s.videoId, s.language, s.source, s.text, s.normalized),
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        fun deleteVideo(videoId: String) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                deleteRows(db, videoId)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        private fun deleteRows(db: SQLiteDatabase, videoId: String) {
            db.execSQL("DELETE FROM scene_fts WHERE docid IN (SELECT id FROM scene_segments WHERE video_id = ?)", arrayOf(videoId))
            db.delete("scene_segments", "video_id = ?", arrayOf(videoId))
            db.delete("scene_videos", "video_id = ?", arrayOf(videoId))
        }

        fun clear() {
            val db = writableDatabase
            db.beginTransaction()
            try {
                db.execSQL("DELETE FROM scene_fts")
                db.delete("scene_segments", null, null)
                db.delete("scene_videos", null, null)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        fun stats(): Pair<Int, Int> {
            val db = readableDatabase
            val videos = db.rawQuery("SELECT COUNT(*) FROM scene_videos", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            val segments = db.rawQuery("SELECT COUNT(*) FROM scene_segments", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            return videos to segments
        }

        fun videos(): List<SceneVideo> {
            val out = ArrayList<SceneVideo>()
            readableDatabase.rawQuery(
                "SELECT video_id, title, channel, channel_url, thumbnail, duration_sec, views, uploaded, language, source, segments, updated_at " +
                    "FROM scene_videos ORDER BY updated_at DESC, title COLLATE NOCASE ASC",
                null,
            ).use { c ->
                while (c.moveToNext()) out += c.readVideo(0)
            }
            return out
        }

        fun search(ftsQuery: String, rawQuery: String, limit: Int): List<SceneSearchResult> {
            val out = ArrayList<SceneSearchResult>()
            val args = arrayOf(ftsQuery, (limit * 3).coerceAtLeast(limit).toString())
            readableDatabase.rawQuery(
                """
                SELECT v.video_id, v.title, v.channel, v.channel_url, v.thumbnail, v.duration_sec, v.views,
                       v.uploaded, v.language, v.source, v.segments, v.updated_at,
                       s.language, s.start_ms, s.end_ms, s.source, s.text
                FROM scene_fts
                JOIN scene_segments s ON s.id = scene_fts.docid
                JOIN scene_videos v ON v.video_id = s.video_id
                WHERE scene_fts MATCH ?
                ORDER BY v.updated_at DESC, s.start_ms ASC
                LIMIT ?
                """.trimIndent(),
                args,
            ).use { c ->
                val video = c.readVideo(0)
                val language = c.getString(12)
                val start = c.getLong(13)
                val end = c.getLong(14)
                val source = c.getString(15)
                val text = c.getString(16)
                val segment = SceneSegment(video.videoId, language, start, end, source, text, sceneNormalize(text))
                out += sceneResultOf(video, segment, rawQuery)
            }
            return sceneCollapseResults(out, perVideo = 3, limit = limit)
        }

        private fun android.database.Cursor.readVideo(offset: Int): SceneVideo = SceneVideo(
            videoId = getString(offset),
            title = getString(offset + 1),
            channel = getString(offset + 2),
            channelUrl = if (isNull(offset + 3)) null else getString(offset + 3),
            thumbnail = if (isNull(offset + 4)) null else getString(offset + 4),
            durationSec = getLong(offset + 5),
            views = getLong(offset + 6),
            uploaded = if (isNull(offset + 7)) null else getString(offset + 7),
            language = getString(offset + 8),
            source = getString(offset + 9),
            segments = getInt(offset + 10),
            updatedAt = getLong(offset + 11),
        )
    }
}

private const val TAG = "MyTube"
