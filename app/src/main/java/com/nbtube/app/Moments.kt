package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

data class Moment(val ms: Long, val note: String)

/**
 * Bookmarks at a point in a video, kept on the phone by video id. The dots on the scrubber
 * come from here; tapping near one seeks there.
 */
object Moments {
    private var prefs: SharedPreferences? = null
    var byVideo by mutableStateOf(emptyMap<String, List<Moment>>())
        private set

    fun init(context: Context) {
        val p = context.getSharedPreferences("moments", Context.MODE_PRIVATE).also { prefs = it }
        byVideo = runCatching {
            val o = JSONObject(p.getString("marks", "{}") ?: "{}")
            o.keys().asSequence().associate { id ->
                val a = o.getJSONArray(id)
                id to List(a.length()) { i ->
                    val m = a.getJSONObject(i)
                    Moment(m.getLong("ms"), m.optString("note"))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun marks(id: String?): List<Long> = if (GuestMode.active) emptyList() else id?.let { byVideo[it].orEmpty().map { m -> m.ms } }.orEmpty()

    fun add(id: String?, ms: Long, note: String) {
        if (GuestMode.active || id.isNullOrBlank() || ms < 0) return
        val list = byVideo[id].orEmpty() + Moment(ms, note.trim())
        write(id to list.sortedBy { it.ms })
    }

    fun remove(id: String?, ms: Long) {
        if (GuestMode.active || id.isNullOrBlank()) return
        write(id to byVideo[id].orEmpty().filterNot { it.ms == ms })
    }

    private fun write(entry: Pair<String, List<Moment>>) {
        val next = byVideo.toMutableMap().apply {
            if (entry.second.isEmpty()) remove(entry.first) else put(entry.first, entry.second)
        }
        byVideo = next
        val o = JSONObject()
        next.forEach { (id, list) ->
            val a = org.json.JSONArray()
            list.forEach { a.put(JSONObject().put("ms", it.ms).put("note", it.note)) }
            o.put(id, a)
        }
        prefs?.edit()?.putString("marks", o.toString())?.apply()
    }
}
