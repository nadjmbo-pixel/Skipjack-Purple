package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/**
 * Focus mode: Home becomes one card and a search button — no feed to fall into — either until it's turned off
 * or between two hours every day (7:00–14:00 and the like; start after end means overnight). The rest of the
 * app is untouched: Subscriptions, search, Library and the player work as usual, and Settings › Focus mode is
 * always there to change it.
 */
object FocusMode {
    private var prefs: SharedPreferences? = null

    /** On right now by hand. */
    var on by mutableStateOf(false)
        private set
    /** Between [startMinute] and [endMinute], every day. */
    var scheduled by mutableStateOf(false)
        private set
    var startMinute by mutableIntStateOf(7 * 60)
        private set
    var endMinute by mutableIntStateOf(14 * 60)
        private set
    /** The clock, every 30 s from the shell (state, so the schedule follows it while the app is open). */
    var now by mutableIntStateOf(minuteOfDay())
        private set
    /** "Turn off for now" inside a scheduled stretch: Home stays normal until it would have ended. */
    private var skippedUntil by mutableLongStateOf(0L)

    fun init(context: Context) {
        val p = context.getSharedPreferences("focus", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("on", false)
        scheduled = p.getBoolean("scheduled", false)
        startMinute = p.getInt("start", 7 * 60).coerceIn(0, 24 * 60 - 1)
        endMinute = p.getInt("end", 14 * 60).coerceIn(0, 24 * 60 - 1)
    }

    fun chooseOn(value: Boolean) {
        on = value
        if (value) skippedUntil = 0L
        prefs?.edit()?.putBoolean("on", value)?.apply()
    }

    fun chooseScheduled(value: Boolean) {
        scheduled = value
        prefs?.edit()?.putBoolean("scheduled", value)?.apply()
    }

    fun setStart(minute: Int) {
        startMinute = minute.coerceIn(0, 24 * 60 - 1)
        prefs?.edit()?.putInt("start", startMinute)?.apply()
    }

    fun setEnd(minute: Int) {
        endMinute = minute.coerceIn(0, 24 * 60 - 1)
        prefs?.edit()?.putInt("end", endMinute)?.apply()
    }

    /** Called every 30 s by the shell. */
    fun tick() {
        now = minuteOfDay()
    }

    /** Inside the picked hours (start after end: an overnight stretch, e.g. 22:00–06:00). */
    val inWindow: Boolean
        get() = scheduled && startMinute != endMinute && run {
            if (startMinute < endMinute) now >= startMinute && now < endMinute
            else now >= startMinute || now < endMinute
        }

    val active: Boolean
        get() = System.currentTimeMillis() >= skippedUntil && (on || inWindow)

    /** "Turn off for now": Home comes back until a scheduled stretch would have ended. */
    fun skipNow() {
        chooseOn(false)
        if (inWindow) skippedUntil = windowEnd()
    }

    /** The epoch ms the current (or next) scheduled stretch ends. */
    private fun windowEnd(): Long {
        val cal = Calendar.getInstance()
        val end = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, endMinute / 60)
            set(Calendar.MINUTE, endMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (end.timeInMillis <= System.currentTimeMillis()) end.add(Calendar.DAY_OF_YEAR, 1)
        return end.timeInMillis
    }

    /** "07:00", in the phone's own clock. */
    fun label(minute: Int): String = String.format(java.util.Locale.US, "%02d:%02d", minute / 60, minute % 60)

    private fun minuteOfDay(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }
}
