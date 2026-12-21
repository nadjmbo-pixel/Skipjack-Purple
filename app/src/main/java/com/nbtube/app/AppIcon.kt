package com.nbtube.app

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The launcher icon and header brand (Settings › Appearance): one activity-alias per style in the manifest,
 * only the chosen one enabled. The four styles are nbtube 1, nbtube 2, Pill 1 and Pill 2; the header's
 * brand mark follows this pick too.
 */
object AppIcon {
    enum class Choice(
        val key: String,
        /** The activity-alias in AndroidManifest.xml. */
        val alias: String,
        @StringRes val labelRes: Int,
        @DrawableRes val previewRes: Int,
        /** Glyph only, tinted in the header (no tile behind it). */
        @DrawableRes val markRes: Int,
    ) {
        Red("red", "MainActivityRed", R.string.settings_icon_red, R.drawable.ic_icon_red, R.drawable.ic_mark_nbtube),
        Black("black", "MainActivityBlack", R.string.settings_icon_black, R.drawable.ic_icon_black, R.drawable.ic_mark_nbtube),
        DarkPill("dark_pill", "MainActivityDarkPill", R.string.settings_icon_dark_pill, R.drawable.ic_icon_dark_pill, R.drawable.ic_mark_pill),
        Pill("pill", "MainActivityPill", R.string.settings_icon_pill, R.drawable.ic_icon_pill, R.drawable.ic_mark_pill),
    }

    private var prefs: SharedPreferences? = null
    var selected by mutableStateOf(Choice.Red)
        private set

    fun init(context: Context) {
        val app = context.applicationContext
        val p = app.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        val stored = p.getString("icon", null)
        val choice = Choice.entries.firstOrNull { it.key == stored } ?: Choice.Red
        selected = choice
        // Querying/syncing the launcher activity-alias is PackageManager binder work: do it after startup
        // instead of during Application.onCreate. The selected alias is already the one the launcher started.
        val needsPersist = stored != choice.key
        StartupIo.write("app icon") {
            // A removed icon ("original"/"original_light") falls back to Red; force-sync so its alias is enabled.
            if (needsPersist) p.edit().putString("icon", choice.key).apply()
            sync(app, choice, onlyIfNeeded = !needsPersist)
        }
    }

    fun choose(context: Context, choice: Choice) {
        if (choice == selected) return
        selected = choice
        prefs?.edit()?.putString("icon", choice.key)?.apply()
        sync(context.applicationContext, choice, onlyIfNeeded = false)
    }

    /**
     * Enables the chosen alias before disabling the others, so the app never has no launcher entry.
     * DONT_KILL_APP: changing the icon must not close the Settings page it was picked from.
     */
    private fun sync(context: Context, chosen: Choice, onlyIfNeeded: Boolean) {
        val pm = context.packageManager
        val pkg = context.packageName
        val order = listOf(chosen) + Choice.entries.filter { it != chosen }
        for (choice in order) {
            val component = ComponentName(pkg, "$pkg.${choice.alias}")
            val state = if (choice == chosen) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (onlyIfNeeded && pm.getComponentEnabledSetting(component) == state) continue
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }
}
