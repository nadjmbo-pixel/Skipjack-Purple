package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** NBTUBE Dock logic: slot labels, the dock-to-player outline blend and motion budgets. */
class DockTest {
    @Test
    fun dockLabelsUseFullTextWhenItFits() {
        assertEquals("Subscriptions", dockLabel("Subscriptions", "Subs", fullWidthPx = 72f, maxWidthPx = 80f))
        assertEquals("Home", dockLabel("Home", null, fullWidthPx = 200f, maxWidthPx = 40f))
        // Unmeasured / zero-width first frame keeps the full label instead of flashing the short one.
        assertEquals("Subscriptions", dockLabel("Subscriptions", "Subs", fullWidthPx = 72f, maxWidthPx = 0f))
        // No localized short form: the full label stays and ellipsizes inside its slot.
        assertEquals("Library", dockLabel("Library", "", fullWidthPx = 90f, maxWidthPx = 50f))
    }

    @Test
    fun dockLabelsFallBackToLocalizedShortFormWhenFullLabelOverflows() {
        assertEquals("Subs", dockLabel("Subscriptions", "Subs", fullWidthPx = 81f, maxWidthPx = 80f))
        assertEquals("Abos", dockLabel("Abonnements", "Abos", fullWidthPx = 110f, maxWidthPx = 60f))
    }

    @Test
    fun restRadiusBlendsDockToPlayerAndClampsProgress() {
        assertEquals(24f, dockRestRadius(24f, 28f, 0f), 0.001f)
        assertEquals(26f, dockRestRadius(24f, 28f, 0.5f), 0.001f)
        assertEquals(28f, dockRestRadius(24f, 28f, 1f), 0.001f)
        assertEquals(24f, dockRestRadius(24f, 28f, -0.5f), 0.001f)
        assertEquals(28f, dockRestRadius(24f, 28f, 1.5f), 0.001f)
    }

    @Test
    fun motionBudgetsStayShort() {
        assertTrue("dock travel ${Motion.DockTravelMs}ms", Motion.DockTravelMs in 150..240)
        assertTrue("player open ${Motion.MorphMs}ms", Motion.MorphMs in 240..480)
        assertTrue("player collapse ${Motion.CollapseMs}ms", Motion.CollapseMs in 200..380)
    }
}
