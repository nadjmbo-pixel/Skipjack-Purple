package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Adaptive Stream (P2): quality caps from device conditions, manual lock and hysteresis. */
class AdaptiveStreamTest {
    private val fastWifi = StreamConditions(
        transport = StreamTransport.Wifi,
        metered = false,
        validated = true,
        bandwidthKbps = 20_000,
        screenShortSidePx = 1080,
    )

    @Test
    fun unconstrainedConnectionUsesFullCeiling() {
        val choice = AdaptiveStreamPolicy.choose(fastWifi)
        assertEquals(1080, choice.height)
        assertEquals(AdaptiveReason.FullSpeed, choice.reason)
        assertFalse(choice.locked)
    }

    @Test
    fun manualPickIsAHardLockAndIgnoresEveryConstraint() {
        val constrained = fastWifi.copy(
            dataSaver = true,
            batterySaver = true,
            batteryPercent = 5,
            stability = StreamStability.Unstable,
            metered = true,
            bandwidthKbps = 500,
        )
        val locked = AdaptiveStreamPolicy.choose(constrained, manualHeight = 1080)
        assertEquals(1080, locked.height)
        assertEquals(AdaptiveReason.ManualLock, locked.reason)
        assertTrue(locked.locked)
        // Auto under the same conditions would be much lower.
        assertTrue(AdaptiveStreamPolicy.choose(constrained).height <= 360)
    }

    @Test
    fun dataSaverAndBatteryConstraintsLowerTheCap() {
        assertEquals(
            AdaptiveReason.DataSaver to 480,
            AdaptiveStreamPolicy.choose(fastWifi.copy(dataSaver = true)).let { it.reason to it.height },
        )
        assertEquals(
            AdaptiveReason.BatterySaver to 480,
            AdaptiveStreamPolicy.choose(fastWifi.copy(batterySaver = true)).let { it.reason to it.height },
        )
        assertEquals(
            AdaptiveReason.LowBattery to 360,
            AdaptiveStreamPolicy.choose(fastWifi.copy(batteryPercent = 15)).let { it.reason to it.height },
        )
        // Low battery combined with Data Saver keeps the tighter (360p) limit.
        val both = AdaptiveStreamPolicy.choose(fastWifi.copy(dataSaver = true, batteryPercent = 10))
        assertEquals(360, both.height)
        assertEquals(AdaptiveReason.LowBattery, both.reason)
    }

    @Test
    fun connectionQualityAndMeteringCapWithoutOscillating() {
        assertEquals(360, AdaptiveStreamPolicy.choose(fastWifi.copy(bandwidthKbps = 800)).height)
        assertEquals(480, AdaptiveStreamPolicy.choose(fastWifi.copy(bandwidthKbps = 2_000)).height)
        assertEquals(720, AdaptiveStreamPolicy.choose(fastWifi.copy(bandwidthKbps = 4_000)).height)
        assertEquals(720, AdaptiveStreamPolicy.choose(fastWifi.copy(transport = StreamTransport.Cellular, metered = true, bandwidthKbps = 50_000)).height)
        assertEquals(720, AdaptiveStreamPolicy.choose(fastWifi.copy(stability = StreamStability.Uncertain)).height)
        assertEquals(480, AdaptiveStreamPolicy.choose(fastWifi.copy(stability = StreamStability.Unstable)).height)
        assertEquals(480, AdaptiveStreamPolicy.choose(fastWifi.copy(transport = StreamTransport.None)).height)
        assertEquals(AdaptiveReason.Offline, AdaptiveStreamPolicy.choose(fastWifi.copy(transport = StreamTransport.None)).reason)
    }

    @Test
    fun screenSizeCapsTheLadderAtItsPhysicalShortSide() {
        assertEquals(1080, AdaptiveStreamPolicy.screenCap(1080))
        assertEquals(1080, AdaptiveStreamPolicy.screenCap(1440))
        assertEquals(720, AdaptiveStreamPolicy.screenCap(800))
        assertEquals(720, AdaptiveStreamPolicy.screenCap(720))
        assertEquals(480, AdaptiveStreamPolicy.screenCap(540))
        assertEquals(720, AdaptiveStreamPolicy.choose(fastWifi.copy(screenShortSidePx = 800)).height)
        val small = AdaptiveStreamPolicy.choose(fastWifi.copy(screenShortSidePx = 480))
        assertEquals(480, small.height)
        assertEquals(AdaptiveReason.ScreenLimit, small.reason)
    }

    @Test
    fun hysteresisLowersImmediatelyButDelaysUpgrades() {
        val low = AdaptiveStreamPolicy.choose(fastWifi.copy(dataSaver = true)) // 480
        val high = AdaptiveStreamPolicy.choose(fastWifi) // 1080
        assertEquals(high, AdaptiveStreamPolicy.applyHysteresis(null, high, 0))
        assertEquals(low, AdaptiveStreamPolicy.applyHysteresis(high, low, 0))
        // An upgrade waits out the hold window even if the target is higher.
        assertEquals(low, AdaptiveStreamPolicy.applyHysteresis(low, high, AdaptiveStreamPolicy.UPGRADE_HOLD_MS - 1))
        assertEquals(high, AdaptiveStreamPolicy.applyHysteresis(low, high, AdaptiveStreamPolicy.UPGRADE_HOLD_MS))
        // A manual lock replaces the state at once.
        val manual = AdaptiveStreamPolicy.choose(fastWifi, manualHeight = 360)
        assertEquals(manual, AdaptiveStreamPolicy.applyHysteresis(high, manual, 0))
        assertEquals(high, AdaptiveStreamPolicy.applyHysteresis(manual, high, 0))
    }
}
