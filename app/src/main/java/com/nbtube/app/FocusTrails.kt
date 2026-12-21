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

/** Stage of a learning step in a Focus Trail. */
enum class TrailLevel { Beginner, Intermediate, Advanced }

/** One user-chosen video in a trail: why it is here, its level, a personal note and progress. */
@Immutable
data class TrailStep(
    val video: VideoItem,
    val level: TrailLevel = TrailLevel.Beginner,
    val why: String = "",
    val note: String = "",
    val done: Boolean = false,
)

/** A local, manually curated learning path (Focus Trails, P1). No automatic or expert claims. */
@Immutable
data class FocusTrail(
    val id: String,
    val title: String,
    val goal: String = "",
    val steps: List<TrailStep> = emptyList(),
)

/**
 * Focus Trails stored on this phone as JSON. Everything is user-controlled: add videos, set
 * beginner/intermediate/advanced, explain why each is included, take notes, mark progress,
 * reorder, remove, export and delete. Never calls a network or claims expert review.
 */
object FocusTrails {
    private const val PREFS = "focus_trails"
    private const val KEY = "trails"
    private const val ID_PREFIX = "trail:"
    private var prefs: SharedPreferences? = null

    var trails by mutableStateOf<List<FocusTrail>>(emptyList())
        private set

    fun init(context: Context) {
        StartupIo.loadPrefs("focus trails", context, PREFS, { p -> focusTrailsFromJson(p.getString(KEY, null)) }) { p, loaded ->
            prefs = p
            trails = loaded
        }
    }

    fun create(title: String, goal: String = ""): String {
        if (GuestMode.active) return ""
        val name = title.trim().take(120)
        if (name.isEmpty()) return ""
        val id = ID_PREFIX + UUID.randomUUID()
        update(trails + FocusTrail(id, name, goal.trim().take(500)))
        return id
    }

    fun rename(id: String, title: String, goal: String) {
        if (GuestMode.active) return
        val name = title.trim().take(120)
        if (name.isEmpty()) return
        update(trails.map { if (it.id != id) it else it.copy(title = name, goal = goal.trim().take(500)) })
    }

    fun delete(id: String) {
        if (GuestMode.active) return
        update(trails.filterNot { it.id == id })
    }

    /** Adds [video] to the end of the trail unless it is already a step. */
    fun addVideo(trailId: String, video: VideoItem, level: TrailLevel = TrailLevel.Beginner, why: String = ""): Boolean {
        if (GuestMode.active || video.id.isBlank()) return false
        val trail = trails.firstOrNull { it.id == trailId } ?: return false
        if (trail.steps.any { it.video.id == video.id }) return false
        val step = TrailStep(video, level, why.trim().take(500))
        update(trails.map { if (it.id == trailId) it.copy(steps = it.steps + step) else it })
        return true
    }

    fun removeStep(trailId: String, videoId: String) {
        if (GuestMode.active) return
        update(trails.map { if (it.id != trailId) it else it.copy(steps = it.steps.filterNot { s -> s.video.id == videoId }) })
    }

    /** Moves the step at [index] by [delta] (-1 up, +1 down); true when the order changed. */
    fun moveStep(trailId: String, index: Int, delta: Int): Boolean {
        if (GuestMode.active) return false
        val trail = trails.firstOrNull { it.id == trailId } ?: return false
        val moved = trailMoveStep(trail.steps, index, delta)
        if (moved == trail.steps) return false
        update(trails.map { if (it.id == trailId) it.copy(steps = moved) else it })
        return true
    }

    fun setDone(trailId: String, videoId: String, done: Boolean) {
        updateStep(trailId, videoId) { it.copy(done = done) }
    }

    fun setNote(trailId: String, videoId: String, note: String) {
        updateStep(trailId, videoId) { it.copy(note = note.trim().take(1_000)) }
    }

    fun setWhy(trailId: String, videoId: String, why: String) {
        updateStep(trailId, videoId) { it.copy(why = why.trim().take(500)) }
    }

    fun setLevel(trailId: String, videoId: String, level: TrailLevel) {
        updateStep(trailId, videoId) { it.copy(level = level) }
    }

    fun exportText(trailId: String): String = trails.firstOrNull { it.id == trailId }?.let(::focusTrailExportText).orEmpty()

    private fun updateStep(trailId: String, videoId: String, change: (TrailStep) -> TrailStep) {
        if (GuestMode.active) return
        update(
            trails.map { trail ->
                if (trail.id != trailId) trail
                else trail.copy(steps = trail.steps.map { if (it.video.id == videoId) change(it) else it })
            },
        )
    }

    private fun update(next: List<FocusTrail>) {
        trails = next
        prefs?.edit()?.putString(KEY, focusTrailsToJson(next))?.apply()
    }
}

/** Reorders [steps] by one move from [index] to [index] + [delta]; out-of-range moves are a no-op. */
internal fun trailMoveStep(steps: List<TrailStep>, index: Int, delta: Int): List<TrailStep> {
    val to = index + delta
    if (index !in steps.indices || to !in steps.indices || index == to) return steps
    return steps.toMutableList().also { list -> list.add(to, list.removeAt(index)) }
}

internal fun trailDoneCount(trail: FocusTrail): Int = trail.steps.count { it.done }

internal fun focusTrailsToJson(trails: List<FocusTrail>): String {
    val arr = JSONArray()
    trails.forEach { trail ->
        val steps = JSONArray()
        trail.steps.forEach { step ->
            steps.put(
                JSONObject()
                    .put("video", homeCacheJson(listOf(step.video)))
                    .put("level", step.level.name)
                    .put("why", step.why)
                    .put("note", step.note)
                    .put("done", step.done),
            )
        }
        arr.put(
            JSONObject()
                .put("id", trail.id)
                .put("title", trail.title)
                .put("goal", trail.goal)
                .put("steps", steps),
        )
    }
    return arr.toString()
}

internal fun focusTrailsFromJson(text: String?): List<FocusTrail> {
    if (text.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(text)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = o.optString("title").takeIf { it.isNotBlank() } ?: continue
                val stepsArr = o.optJSONArray("steps") ?: JSONArray()
                val steps = ArrayList<TrailStep>()
                for (j in 0 until stepsArr.length()) {
                    val s = stepsArr.optJSONObject(j) ?: continue
                    val video = homeCacheFromJson(s.optString("video")).firstOrNull() ?: continue
                    val level = TrailLevel.entries.firstOrNull { it.name == s.optString("level") } ?: TrailLevel.Beginner
                    steps += TrailStep(
                        video = video,
                        level = level,
                        why = s.optString("why"),
                        note = s.optString("note"),
                        done = s.optBoolean("done", false),
                    )
                }
                add(FocusTrail(id, title, o.optString("goal"), steps.distinctBy { it.video.id }))
            }
        }
    }.getOrDefault(emptyList())
}

/**
 * Plain-text export of one trail: goal, progress, and every step with its level, reason,
 * note, completion mark and a direct video link. Nothing is generated or inferred.
 */
internal fun focusTrailExportText(trail: FocusTrail): String {
    val lines = ArrayList<String>()
    lines += "# ${trail.title}"
    if (trail.goal.isNotBlank()) lines += trail.goal
    lines += "Progress: ${trailDoneCount(trail)}/${trail.steps.size}"
    trail.steps.forEachIndexed { i, step ->
        val mark = if (step.done) "[x]" else "[ ]"
        lines += "${i + 1}. $mark ${step.video.title} (${step.level.name}) — https://youtu.be/${step.video.id}"
        if (step.video.channel.isNotBlank()) lines += "   Channel: ${step.video.channel}"
        if (step.why.isNotBlank()) lines += "   Why: ${step.why}"
        if (step.note.isNotBlank()) lines += "   Note: ${step.note}"
    }
    return lines.joinToString("\n")
}
