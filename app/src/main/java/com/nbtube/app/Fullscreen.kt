package com.nbtube.app

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.core.app.MultiWindowModeChangedInfo
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt

/**
 * Decides the activity's orientation, YouTube-style:
 *  - Only the open player may rotate; tabs and the mini-player stay portrait.
 *  - With the player open, it follows the phone (and the system rotation lock), but never
 *    upside down: USER, not FULL_USER, which allowed reverse portrait (the author, 2026-10-10).
 *  - The fullscreen button forces landscape even while the phone is upright, and lets go
 *    once the phone is physically turned, so turning it back later exits naturally. The
 *    exit button does the mirror image.
 *  - Split screen (any multi-window mode) gets a pane, not the phone: locking the orientation
 *    there only letterboxed the app into a grey-barred box when the pane was wider than tall
 *    (the author, 2026-10-23). It asks for nothing and lays out in the pane's own shape, and
 *    fullscreen fills the pane: on by itself in a wide pane (as turning the phone does), and
 *    the button / swipe up / Back toggle it either way.
 *  - A vertical video (taller than wide; GitHub issues #20/#22) goes fullscreen UPRIGHT: the
 *    button / swipe up keep the phone portrait and fill the screen. Turning the phone sideways
 *    then makes it ordinary landscape fullscreen (and turning it back exits, as usual).
 *  - A near-square phone ([onSquareScreen]: keyboard phones like the Titan 2 Elite; GitHub #38)
 *    does the same for every video: there's next to nothing to gain from turning it, and its owners
 *    hold it upright. Turning it sideways still gives landscape fullscreen.
 *  - Folding or unfolding (another screen) starts over from how the phone is held: a landscape
 *    forced on the inner screen kept the cover screen sideways in fullscreen while it was held
 *    upright, and only turning the phone sideways and back (with auto-rotate on) let go
 *    (Z Fold 6 user, 2026-11-02).
 *  - A large screen (tablet, open foldable; Adaptive.kt) is never held portrait and is laid out for
 *    whichever way it's turned (the two-pane player, Rail 3). Turning it isn't fullscreen there:
 *    as in split screen, the button / swipe up / Back toggle it, and it carries on across a turn
 *    and from the cover screen to the open one.
 *  - Leaving landscape fullscreen (swipe down, the button, Back) holds the player upright for
 *    [ExitRotationHoldMs] whatever the phone does: the phone is still sideways at that moment, and
 *    it used to turn straight back into fullscreen before it could be turned upright (the author,
 *    2026-11-26). Going fullscreen again on purpose (button / swipe up) ends the hold.
 */
@Stable
class OrientationController(private val activity: ComponentActivity) {
    private enum class Forced { Landscape, Portrait }

    private var forced by mutableStateOf<Forced?>(null)
    private var playerOpen = false

    var multiWindow by mutableStateOf(activity.isInMultiWindowMode)
        private set
    /** A tablet or an open foldable's inner screen ([onLargeScreen]). */
    var largeScreen by mutableStateOf(activity.onLargeScreen())
        private set
    /** The pane's or the large screen's own shape decides, not the phone's: fullscreen is a choice there. */
    private val free get() = multiWindow || largeScreen
    /** Split screen: fullscreen chosen with the button; null follows the pane's shape. */
    private var paneFullscreen by mutableStateOf<Boolean?>(null)
    /** A near-square phone ([onSquareScreen]): fullscreen stays upright for every video. */
    private var squareScreen by mutableStateOf(activity.onSquareScreen())
    /** Fullscreen in portrait, for a vertical video or a square screen; dropped once the window turns landscape. */
    private var portraitFullscreen by mutableStateOf(false)
    /** Until this uptime the open player stays portrait (left landscape fullscreen just now). */
    private var holdUntil = 0L
    private val holdHandler = Handler(Looper.getMainLooper())
    private val holdEnded = Runnable { apply() }
    private val holding get() = SystemClock.uptimeMillis() < holdUntil

    private val listener = object : OrientationEventListener(activity) {
        override fun onOrientationChanged(degrees: Int) {
            if (degrees == ORIENTATION_UNKNOWN) return
            val physicallyLandscape = degrees in 60..120 || degrees in 240..300
            val physicallyPortrait = degrees <= 30 || degrees >= 330
            when {
                // Only release a forced landscape when auto-rotate is on; with the rotation
                // lock on, releasing would snap straight back to portrait.
                forced == Forced.Landscape && physicallyLandscape && autoRotateOn() -> forced = null
                forced == Forced.Portrait && physicallyPortrait -> forced = null
            }
        }
    }

    private fun autoRotateOn() =
        Settings.System.getInt(activity.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    /** Whether the open player shows fullscreen; [landscape] is the window's (pane's) shape. */
    fun showsFullscreen(playerOpen: Boolean, landscape: Boolean): Boolean = when {
        !playerOpen -> false
        // Audio only has no picture to fill the pane with.
        multiWindow -> !AudioOnly.enabled && (paneFullscreen ?: landscape)
        largeScreen -> !AudioOnly.enabled && paneFullscreen == true
        else -> landscape || (portraitFullscreen && !AudioOnly.enabled)
    }

    /** [vertical]: the video is taller than wide, so fullscreen stays portrait (as on a square screen). */
    fun enterFullscreen(vertical: Boolean) {
        endHold()
        when {
            free -> paneFullscreen = true
            vertical || squareScreen -> portraitFullscreen = true
            else -> forced = Forced.Landscape
        }
        // Asked for at once: left to Bind's effect, the turn waited for the next frame to be composed
        // and drawn first (35–145 ms after letting go of a swipe, GitHub #94).
        apply()
    }

    fun exitFullscreen() {
        when {
            free -> paneFullscreen = false
            portraitFullscreen -> portraitFullscreen = false
            else -> {
                forced = Forced.Portrait
                holdUntil = SystemClock.uptimeMillis() + ExitRotationHoldMs
                holdHandler.removeCallbacks(holdEnded)
                holdHandler.postDelayed(holdEnded, ExitRotationHoldMs)
            }
        }
        // The system bars come back BEFORE the turn is asked for (GitHub #94). Android freezes the
        // screen while it turns and waits for the portrait frame; bars shown only once that frame was
        // composed (SystemBarsHidden) changed the insets and cost it a second frame. Measured on the
        // release build: letting go → the turn starting ~510 ms before, ~375 ms with this and apply().
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).show(WindowInsetsCompat.Type.systemBars())
        apply()
    }

    fun setPlayerOpen(open: Boolean) {
        playerOpen = open
        if (!open) { forced = null; paneFullscreen = null; portraitFullscreen = false }
        apply()
    }

    fun apply() {
        activity.requestedOrientation = when {
            free -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            !playerOpen -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            holding -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            forced == Forced.Landscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            forced == Forced.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_USER
        }
    }

    private fun endHold() {
        holdUntil = 0L
        holdHandler.removeCallbacks(holdEnded)
    }

    @Composable
    fun Bind(playerOpen: Boolean, landscape: Boolean) {
        DisposableEffect(Unit) {
            if (listener.canDetectOrientation()) listener.enable()
            val windowListener = Consumer<MultiWindowModeChangedInfo> { info ->
                multiWindow = info.isInMultiWindowMode
                forced = null
            }
            activity.addOnMultiWindowModeChangedListener(windowListener)
            onDispose {
                listener.disable()
                endHold()
                activity.removeOnMultiWindowModeChangedListener(windowListener)
            }
        }
        // A pane that changes shape (the divider dragged) starts over from its new shape. A large
        // screen just turned keeps what was chosen.
        LaunchedEffect(landscape, multiWindow) {
            if (multiWindow || !largeScreen) paneFullscreen = null
            // Turned sideways: from here it's landscape fullscreen, which turning back exits.
            if (landscape || multiWindow) portraitFullscreen = false
        }
        // Another screen (fold / unfold): no forced side. Not the smallest width: on the near-square
        // inner screen that changes with rotation too (the system bars come off it).
        val config = LocalConfiguration.current
        val screen = remember(config.screenWidthDp, config.screenHeightDp, config.densityDpi) { activity.screenSides() }
        // Fullscreen as it was just before the screen changed: the open screen carries it on.
        val wasFullscreen = remember { booleanArrayOf(false) }
        LaunchedEffect(screen) {
            forced = null
            val large = activity.onLargeScreen()
            if (large && !largeScreen) paneFullscreen = if (wasFullscreen[0]) true else null
            largeScreen = large
            squareScreen = activity.onSquareScreen()
        }
        SideEffect { wasFullscreen[0] = showsFullscreen(playerOpen, landscape) }
        LaunchedEffect(playerOpen, forced, multiWindow, largeScreen) { setPlayerOpen(playerOpen) }
    }
}

/** How long leaving landscape fullscreen keeps the player upright, so the phone can be turned without it coming back. */
const val ExitRotationHoldMs = 5_000L

@Composable
fun rememberOrientationController(activity: ComponentActivity) = remember(activity) { OrientationController(activity) }

/** Hides the status and navigation bars while [hidden]; a swipe from the edge peeks them. */
@Composable
fun SystemBarsHidden(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(hidden) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        if (hidden) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

/**
 * Picture-in-picture (the author, 2026-10-10): the button beside the quality pill shrinks the app
 * into a floating window that shows only the video, with rewind / play-pause / forward controls.
 * Expanding the window brings the player back; closing it pauses, as YouTube does.
 */
@Stable
class PipController(private val activity: ComponentActivity) {
    var isInPictureInPictureMode by mutableStateOf(activity.isInPictureInPictureMode)
        private set
    val supported = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    /** The video's bounds in the window, so the floating window grows out of it. */
    var videoBounds by mutableStateOf<Rect?>(null)
        private set

    private var aspect = 16f / 9f
    private var playing = false
    private var autoEnterWanted = false
    private var actionsEnabled = false

    internal fun updateVideoBounds(bounds: Rect) {
        if (bounds != videoBounds) videoBounds = bounds
    }

    /** False when the system refused (PiP switched off for the app in Settings). */
    fun enter(videoAspect: Float): Boolean {
        if (!supported) return false
        aspect = videoAspect
        val params = buildParams()
        return runCatching {
            if (Build.VERSION.SDK_INT < 31) setParams(params)
            activity.enterPictureInPictureMode(params)
        }.getOrElse {
            AppLog.w("MyTube", "pip: couldn't enter", it)
            false
        }
    }

    private fun setParams(params: PictureInPictureParams) {
        runCatching { activity.setPictureInPictureParams(params) }
            .onFailure { AppLog.w("MyTube", "pip: params refused", it) }
    }

    private fun buildParams(): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(pipAspectRatio(aspect))
            .setActions(if (actionsEnabled) pipActions(playing) else emptyList())
            .apply {
                if (Build.VERSION.SDK_INT >= 31) {
                    setAutoEnterEnabled(autoEnterWanted)
                    setSeamlessResizeEnabled(true)
                }
                videoBounds?.let { b ->
                    setSourceRectHint(
                        android.graphics.Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt()),
                    )
                }
            }
            .build()

    private fun pipActions(playing: Boolean): List<RemoteAction> {
        val back = activity.getString(R.string.app_live_back, "10")
        val forward = activity.getString(R.string.app_live_forward, "10")
        val toggle = activity.getString(if (playing) R.string.bar_pause else R.string.bar_play)
        return listOf(
            remoteAction(R.drawable.ic_pip_rewind, back, ACTION_REWIND, 1),
            remoteAction(if (playing) R.drawable.ic_pip_pause else R.drawable.ic_pip_play, toggle, ACTION_TOGGLE, 2),
            remoteAction(R.drawable.ic_pip_forward, forward, ACTION_FORWARD, 3),
        )
    }

    private fun remoteAction(icon: Int, label: String, action: String, requestCode: Int) = RemoteAction(
        Icon.createWithResource(activity, icon), label, label,
        PendingIntent.getBroadcast(
            activity, requestCode, Intent(action).setPackage(activity.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        ),
    )

    private fun sync(videoAspect: Float, playingNow: Boolean, wanted: Boolean, actions: Boolean) {
        aspect = videoAspect
        playing = playingNow
        autoEnterWanted = wanted
        actionsEnabled = actions
        if (Build.VERSION.SDK_INT >= 31 || isInPictureInPictureMode) setParams(buildParams())
    }

    /**
     * Keeps the PiP window's shape, system controls and auto-enter in step with playback (#42, [AutoPip]):
     * auto-enter only while [wanted] (a video actively playing on the player screen), so pausing or
     * leaving the player turns it off; Android 8–11 fall back to the user-leave hint (Home / Recents).
     */
    @Composable
    fun Sync(wanted: Boolean, videoAspect: Float, playing: Boolean, actionsEnabled: Boolean) {
        if (!supported) return
        val currentWanted by rememberUpdatedState(wanted)
        val currentAspect by rememberUpdatedState(videoAspect)
        val bounds = videoBounds
        LaunchedEffect(wanted, videoAspect, playing, actionsEnabled, bounds) {
            sync(videoAspect, playing, wanted, actionsEnabled)
        }
        if (Build.VERSION.SDK_INT < 31) {
            DisposableEffect(activity) {
                val listener = Runnable { if (currentWanted && !isInPictureInPictureMode) enter(currentAspect) }
                activity.addOnUserLeaveHintListener(listener)
                onDispose { activity.removeOnUserLeaveHintListener(listener) }
            }
        }
    }

    /** The PiP window's RemoteActions (rewind, play/pause, forward); dynamic while the window lives. */
    @Composable
    fun BindActions(onRewind: () -> Unit, onTogglePlay: () -> Unit, onForward: () -> Unit) {
        if (!supported) return
        val rewind by rememberUpdatedState(onRewind)
        val toggle by rememberUpdatedState(onTogglePlay)
        val forward by rememberUpdatedState(onForward)
        DisposableEffect(activity) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    when (intent.action) {
                        ACTION_REWIND -> rewind()
                        ACTION_TOGGLE -> toggle()
                        ACTION_FORWARD -> forward()
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(ACTION_REWIND)
                addAction(ACTION_TOGGLE)
                addAction(ACTION_FORWARD)
            }
            ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            onDispose { runCatching { activity.unregisterReceiver(receiver) } }
        }
    }

    @Composable
    fun Bind(onClosed: () -> Unit) {
        DisposableEffect(activity) {
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPictureInPictureMode = info.isInPictureInPictureMode
                // Closing the window stops the activity; expanding it doesn't.
                if (!info.isInPictureInPictureMode && !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) onClosed()
            }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
        }
    }

    companion object {
        const val ACTION_REWIND = "com.nbtube.app.pip.REWIND"
        const val ACTION_TOGGLE = "com.nbtube.app.pip.TOGGLE"
        const val ACTION_FORWARD = "com.nbtube.app.pip.FORWARD"
    }
}

// Android accepts 1:2.39 (0.418410) to 2.39:1; stay safely inside so a rounded Rational never throws.
private const val PIP_MIN_ASPECT = 0.419f
private const val PIP_MAX_ASPECT = 2.389f

internal fun pipAspect(aspect: Float): Float =
    if (aspect.isFinite() && aspect > 0f) aspect.coerceIn(PIP_MIN_ASPECT, PIP_MAX_ASPECT) else 16f / 9f

internal fun pipAspectRatio(aspect: Float): Rational =
    Rational((pipAspect(aspect) * 10_000f).roundToInt(), 10_000)

/** The app's [PipController]; null where there's none (previews). */
val LocalPictureInPicture = staticCompositionLocalOf<PipController?> { null }
