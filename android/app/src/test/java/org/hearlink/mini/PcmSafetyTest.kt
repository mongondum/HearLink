package org.hearlink.mini

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class PcmSafetyTest {
    @Test fun startsMuted() {
        val output = ShortArray(8)
        PcmSafety(48000).stereo(shortArrayOf(32767, -32768, 100, -100), 4, output, 0)
        assertTrue(output.all { it == 0.toShort() })
    }
    @Test fun clampsExtremeSignalsAndDuplicatesChannels() {
        val input = ShortArray(48000) { if (it % 2 == 0) 32767 else -32768 }
        val output = ShortArray(input.size * 2)
        PcmSafety(48000).stereo(input, input.size, output, 1000)
        assertTrue(output.all { abs(it.toInt()) <= PcmSafety.PEAK_LIMIT })
        assertTrue(output.any { it.toInt() == PcmSafety.PEAK_LIMIT })
        for (i in input.indices) assertEquals(output[i * 2], output[i * 2 + 1])
    }
    @Test fun rampsRatherThanJumping() {
        val input = ShortArray(480) { 32767 }
        val output = ShortArray(960)
        PcmSafety(48000).stereo(input, input.size, output, 100)
        assertTrue(output.first().toInt() < 10)
        assertTrue(output.last().toInt() > output.first().toInt())
    }
    @Test fun zeroTargetRampsDown() {
        val safety = PcmSafety(48000)
        val input = ShortArray(12000) { 32767 }
        val output = ShortArray(24000)
        safety.stereo(input, input.size, output, 100)
        safety.stereo(input, input.size, output, 0)
        assertEquals(0, output.last().toInt())
    }
    @Test fun rejectsUnverifiedOrFallbackRoute() {
        assertTrue(RoutePolicy.matches(1, 2, 1, 2))
        assertFalse(RoutePolicy.matches(1, 2, null, 2))
        assertFalse(RoutePolicy.matches(1, 2, 1, null))
        assertFalse(RoutePolicy.matches(1, 2, 3, 2))
        assertFalse(RoutePolicy.matches(1, 2, 1, 3))
    }
}
