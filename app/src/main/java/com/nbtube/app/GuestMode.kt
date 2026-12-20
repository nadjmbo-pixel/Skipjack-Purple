package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * One tap from the avatar sheet: the player keeps working, but nothing about this session is
 * written (history, stats, moments, watch-time pings) and the personal pages are out of sight.
 * Existing data stays on the phone, untouched; turning this off brings it back.
 */
object GuestMode {
    private var prefs: SharedPreferences? = null
    var active by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("guest", Context.MODE_PRIVATE)
        active = prefs?.getBoolean("active", false) ?: false
    }

    fun set(on: Boolean) {
        active = on
        prefs?.edit()?.putBoolean("active", on)?.apply()
    }
}
