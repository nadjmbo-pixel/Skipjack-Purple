package com.nbtube.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/**
 * Return YouTube Dislike (returnyoutubedislikeapi.com): the count next to the dislike button. Third-party and
 * anonymous — it gets the video id and nothing else, as SponsorBlock's lookups do. The answer is kept for this
 * run; a video it doesn't know, or a request that fails, shows no count rather than a wrong one.
 */
object Dislikes {
    private const val TAG = "MyTube"
    private const val MAX = 500
    private val cache = LinkedHashMap<String, Long>()
    /** The API asks for at most one request a second. */
    private val gate = Mutex()

    fun cached(id: String): Long? = synchronized(cache) { cache[id] }

    suspend fun count(id: String): Long? {
        synchronized(cache) { cache[id] }?.let { return it }
        return withContext(Dispatchers.IO) {
            gate.withLock {
                synchronized(cache) { cache[id] }?.let { return@withLock it }
                val n = runCatching {
                    val request = Request.Builder()
                        .url("https://returnyoutubedislikeapi.com/votes?videoId=$id")
                        .header("User-Agent", Net.USER_AGENT)
                        .build()
                    Net.client.newCall(request).execute().use { r ->
                        if (r.isSuccessful) parse(r.body?.string().orEmpty()) else null
                    }
                }.onFailure { AppLog.w(TAG, "dislikes: no count for $id", it) }.getOrNull()
                if (n != null) synchronized(cache) {
                    cache[id] = n
                    if (cache.size > MAX) cache.keys.firstOrNull()?.let(cache::remove)
                }
                n
            }
        }
    }

    /** The API's answer's `dislikes`; null when there's none to show (none yet, or unknown). */
    internal fun parse(body: String): Long? =
        runCatching { JSONObject(body).optLong("dislikes", 0) }.getOrNull()?.takeIf { it > 0 }
}
