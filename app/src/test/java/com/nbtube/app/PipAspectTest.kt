package com.nbtube.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PipAspectTest {
    @Test
    fun clampsToAndroidLimits() {
        val wide = pipAspect(32f / 9f)
        val tall = pipAspect(9f / 32f)
        assertTrue(wide >= 0.418410f && wide <= 2.39f)
        assertTrue(tall >= 0.418410f && tall <= 2.39f)
        assertEquals(2.389f, wide, 0.0001f)
        assertEquals(0.419f, tall, 0.0001f)
    }

    @Test
    fun fallsBackToWidescreenForInvalidValues() {
        assertEquals(16f / 9f, pipAspect(0f), 0.0001f)
        assertEquals(16f / 9f, pipAspect(-2f), 0.0001f)
        assertEquals(16f / 9f, pipAspect(Float.NaN), 0.0001f)
    }
}
