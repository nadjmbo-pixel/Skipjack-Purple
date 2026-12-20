package com.nbtube.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.TextureView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Ambient light (Appearance), the way the "Ambient Light for YouTube" extension does it: a tiny copy of the
 * WHOLE video, drawn across the page and scaled up so the bilinear filtering becomes the blur — it follows the
 * picture as it plays (every frame the decoder draws, up to 30 a second; slower if reading a frame is costly).
 * The picture on screen is never touched; a copy 32×18 pixels big is all that changes.
 */
object Ambient {
    private const val TAG = "MyTube"
    private var prefs: SharedPreferences? = null
    var on by mutableStateOf(true)
        private set

    /** Read into every time; a fresh copy is kept below (a bitmap the GPU already uploaded may not refresh). */
    private val scratch = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)

    /** The last frame, as the page draws it; null on a new video until its own first frame. */
    var image by mutableStateOf<ImageBitmap?>(null)
        private set
    /** The frame before it: drawn under [image] so changes glide (the extension's "smooth motion"). */
    var previous by mutableStateOf<ImageBitmap?>(null)
        private set

    /** The open player is on screen with its picture: sample only then. */
    @Volatile var sampling = false

    /** A little more colour than the video has, as the extension does, so the wash is a wash and not mud. */
    val filter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.7f) })

    private var lastAt = 0L
    /** At least this long between reads: 33 ms (30 a second), longer when a read turns out to be costly. */
    private var gapMs = 33L

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("ambient", true)
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean("ambient", value)?.apply()
        if (!value) clear()
    }

    /** A new video: no blur until its own first frame. */
    fun clear() {
        image = null
        previous = null
        lastAt = 0L
    }

    private fun keep(bitmap: ImageBitmap) {
        previous = image
        image = bitmap
    }

    /** The bottom of [frame] as one row of 16 colours: the video's own edge, which the page then elongates. */
    private fun paletteOf(frame: Bitmap): ImageBitmap {
        val top = (frame.height * 0.85f).toInt().coerceIn(0, frame.height - 1)
        val band = Bitmap.createBitmap(frame, 0, top, frame.width, frame.height - top)
        val row = Bitmap.createScaledBitmap(band, 16, 1, true)
        band.recycle()
        return row.asImageBitmap()
    }

    /** A frame was drawn by [view] (from the TextureView's own callback): keep the blur up to date. */
    fun onFrame(view: TextureView) {
        if (!sampling || !on) return
        val now = SystemClock.uptimeMillis()
        if (now - lastAt < gapMs) return
        lastAt = now
        val started = SystemClock.uptimeMillis()
        val ok = runCatching { view.getBitmap(scratch) }.getOrNull() != null && view.isAvailable
        val cost = SystemClock.uptimeMillis() - started
        // Reading a frame should cost a fraction of the gap; if it doesn't, slow down rather than drop frames.
        gapMs = (cost * 3).coerceIn(33L, 150L)
        if (!ok) return
        // The colour palette: the video's last rows, squeezed into one row of 16 — drawn stretched down the page
        // it becomes vertical bands of the picture's own edge, soft between neighbours.
        keep(paletteOf(scratch))
    }

    /** Fallback while nothing draws (a still frame, a view that never reported): reads the shown view now. */
    fun sampleNow() {
        val view = SharedVideoTexture.shown ?: return
        if (!sampling || !on || !view.isAvailable) return
        lastAt = SystemClock.uptimeMillis()
        val ok = runCatching { view.getBitmap(scratch) }.getOrNull() != null
        if (!ok) {
            AppLog.w(TAG, "ambient: no frame could be read")
            return
        }
        keep(scratch.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap())
    }
}
