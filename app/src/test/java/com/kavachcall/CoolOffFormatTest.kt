package com.kavachcall

import com.kavachcall.ui.screens.formatCoolOff
import org.junit.Assert.assertEquals
import org.junit.Test

class CoolOffFormatTest {

    @Test
    fun formatsFullFifteenMinutes() {
        assertEquals("15:00", formatCoolOff(15 * 60 * 1000L))
    }

    @Test
    fun formatsMinuteAndSecondParts() {
        assertEquals("04:05", formatCoolOff(4 * 60_000L + 5_000L))
        assertEquals("00:09", formatCoolOff(9_000L))
    }

    @Test
    fun clampsNegativeToZero() {
        assertEquals("00:00", formatCoolOff(-5_000L))
    }
}
