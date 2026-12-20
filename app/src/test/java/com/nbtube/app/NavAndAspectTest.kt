package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavAndAspectTest {
    @Test
    fun fullscreenScalesFitZoomAndStretch() {
        // Portrait stage with a 16:9 picture: fit box shares are (1, 3.16).
        val fit = fullscreenScale(0f, 1f, 3.1605f)
        assertEquals(1f, fit.width, 0.001f)
        assertEquals(1f, fit.height, 0.001f)

        val zoom = fullscreenScale(1f, 1f, 3.1605f)
        assertEquals(3.1605f, zoom.width, 0.001f)
        assertEquals(3.1605f, zoom.height, 0.001f)

        // Stretch fills the screen's shape instead of cropping: width back to the box, height covering the stage.
        val fill = fullscreenScale(2f, 1f, 3.1605f)
        assertEquals(1f, fill.width, 0.001f)
        assertEquals(3.1605f, fill.height, 0.001f)

        // The cropped axis eases back between Zoom and Stretch.
        val half = fullscreenScale(1.5f, 1f, 3.1605f)
        assertEquals(2.08025f, half.width, 0.001f)
        assertEquals(3.1605f, half.height, 0.001f)

        // Landscape stage with a vertical picture mirrors it.
        val tallFill = fullscreenScale(2f, 1.7777f, 1f)
        assertEquals(1.7777f, tallFill.width, 0.001f)
        assertEquals(1f, tallFill.height, 0.001f)
    }

    @Test
    fun navHidesOnDownwardScrollAndShowsOnUpwardScroll() {
        val nav = NavAutoHide(hideAfter = 24f, showAfter = 12f)
        assertFalse(nav.onScroll(-10f))
        assertFalse(nav.onScroll(-10f))
        assertTrue(nav.onScroll(-10f)) // 30 px down passed 24
        assertTrue(nav.onScroll(5f)) // still hidden
        assertFalse(nav.onScroll(10f)) // 15 px up passed 12
        assertFalse(nav.onScroll(-20f)) // not enough down again
        assertFalse(nav.onScroll(10f)) // reversal resets the down travel
        assertTrue(nav.onScroll(-25f))
        nav.reset()
        assertFalse(nav.onScroll(-10f))
    }
}
