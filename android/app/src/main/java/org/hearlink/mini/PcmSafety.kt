package org.hearlink.mini

import kotlin.math.roundToInt

/** Digital attenuation only. This is NOT an acoustic output or exposure limiter. */
internal class PcmSafety(private val sampleRate: Int) {
    init { require(sampleRate > 0) }
    private var level = 0f
    private val step = 1f / (sampleRate * 0.25f)
    companion object {
        const val PEAK_LIMIT = 6553 // ~20% of full scale, NOT a safe SPL guarantee
    }
    fun stereo(input: ShortArray, count: Int, output: ShortArray, percent: Int) {
        require(count in 0..input.size && output.size / 2 >= count)
        val target = percent.coerceIn(0, 100) / 100f * 0.25f
        for (i in 0 until count) {
            level += (target - level).coerceIn(-step, step)
            val sample = (input[i] * level).roundToInt()
                .coerceIn(-PEAK_LIMIT, PEAK_LIMIT).toShort()
            output[i * 2] = sample
            output[i * 2 + 1] = sample
        }
    }
}
internal object RoutePolicy {
    fun matches(expectedInput: Int, expectedOutput: Int, actualInput: Int?, actualOutput: Int?): Boolean =
        actualInput == expectedInput && actualOutput == expectedOutput
}
