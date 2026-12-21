package com.nbtube.app

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Small preference/JSON loads that are not needed synchronously for the first frame. They run in
 * order on one named background thread and deliver their result on the main thread, so Compose
 * state is still created and updated on the main thread without holding up Application.onCreate.
 */
internal object StartupIo {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "nbtube-startup").apply { isDaemon = true }
    }
    /**
     * A separate lane for the one read that must not wait behind preference/JSON jobs (the encrypted
     * account session). It runs alongside the main startup queue and hands its result back on main.
     */
    private val criticalExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "nbtube-critical").apply { isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())

    /** Serializes small disk writes with the startup jobs; never blocks the caller. */
    fun write(tag: String, block: () -> Unit) {
        executor.execute {
            runCatching(block).onFailure { AppLog.w("MyTube", "write: $tag", it) }
        }
    }

    fun <T> load(tag: String, read: () -> T, apply: (T) -> Unit) = enqueue(executor, tag, read, apply)

    /** Like [load], on [criticalExecutor] so it doesn't queue behind the other startup reads. */
    fun <T> critical(tag: String, read: () -> T, apply: (T) -> Unit) = enqueue(criticalExecutor, tag, read, apply)

    private fun <T> enqueue(
        target: java.util.concurrent.Executor,
        tag: String,
        read: () -> T,
        apply: (T) -> Unit,
    ) {
        target.execute {
            val result = runCatching(read)
            result.onFailure { AppLog.w("MyTube", "startup: $tag", it) }
            main.post { result.onSuccess(apply) }
        }
    }

    /** Opens a private preferences file off the main thread and hands it (with its value) back on main. */
    fun <T> loadPrefs(
        tag: String,
        context: android.content.Context,
        name: String,
        read: (SharedPreferences) -> T,
        apply: (SharedPreferences, T) -> Unit,
    ) {
        val app = context.applicationContext
        load(tag, {
            val prefs = app.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
            prefs to read(prefs)
        }) { (prefs, value) -> apply(prefs, value) }
    }
}
