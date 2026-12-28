/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback.automix

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The low-pass / high-pass pair used while Smart DJ Automix blends two songs.
 *
 * It never switches in or out abruptly: cutoffs glide, and the filtered signal is faded
 * against the untouched one over [RAMP_SECONDS], so engaging it can't click. It is a
 * trapezoidal state variable filter with no resonant peak, stable up to the highest cutoff.
 */
internal class TransitionFilter(
    private val channels: Int,
    private val sampleRate: Int,
) {
    @Volatile var targetLowHz = OPEN_HZ

    @Volatile var targetHighHz = OFF_HZ

    private val maxHz = sampleRate * 0.45f
    private val low = Band(channels)
    private val high = Band(channels)
    private val mixStep = 1f / (sampleRate * RAMP_SECONDS).coerceAtLeast(1f)
    private var framesUntilUpdate = 0

    private val lowWanted get() = targetLowHz < LOW_ENGAGE_HZ
    private val highWanted get() = targetHighHz > HIGH_ENGAGE_HZ

    /** True when audio can be passed through untouched. */
    val isIdle: Boolean
        get() = !lowWanted && !highWanted && low.mix == 0f && high.mix == 0f

    /** Forgets past audio, after a seek. */
    fun reset() {
        low.reset(targetLowHz.coerceAtMost(maxHz))
        high.reset(targetHighHz.coerceAtMost(maxHz))
        low.mix = if (lowWanted) 1f else 0f
        high.mix = if (highWanted) 1f else 0f
        framesUntilUpdate = 0
    }

    /** Filters one interleaved frame held in [frame], in place. */
    fun process(frame: FloatArray) {
        if (framesUntilUpdate <= 0) {
            updateBand(low, lowWanted, targetLowHz, LOW_ENGAGE_HZ)
            updateBand(high, highWanted, targetHighHz, HIGH_ENGAGE_HZ)
            framesUntilUpdate = UPDATE_FRAMES
        }
        framesUntilUpdate--

        low.mix = approach(low.mix, lowWanted)
        high.mix = approach(high.mix, highWanted)

        for (channel in 0 until channels) {
            var sample = frame[channel]
            if (low.mix > 0f) sample += (low.filter(channel, sample, isHighPass = false) - sample) * low.mix
            if (high.mix > 0f) sample += (high.filter(channel, sample, isHighPass = true) - sample) * high.mix
            frame[channel] = sample
        }
    }

    private fun approach(
        mix: Float,
        wanted: Boolean,
    ): Float = if (wanted) (mix + mixStep).coerceAtMost(1f) else (mix - mixStep).coerceAtLeast(0f)

    private fun updateBand(
        band: Band,
        wanted: Boolean,
        targetHz: Float,
        engageHz: Float,
    ) {
        if (!wanted && band.mix == 0f) {
            // Not in use: start the next sweep from the edge, with no old audio in the filter.
            band.reset(engageHz.coerceAtMost(maxHz))
            return
        }
        val target = targetHz.coerceIn(MIN_HZ, maxHz)
        band.moveTo(
            if (abs(target - band.cutoffHz) < 1f) target else band.cutoffHz * (target / band.cutoffHz).pow(GLIDE),
            sampleRate,
        )
    }

    private class Band(
        channels: Int,
    ) {
        var cutoffHz = 0f
            private set
        var mix = 0f
        private var a1 = 0f
        private var a2 = 0f
        private var a3 = 0f
        private val state1 = FloatArray(channels)
        private val state2 = FloatArray(channels)
        private var coefficientsRate = 0

        fun reset(hz: Float) {
            state1.fill(0f)
            state2.fill(0f)
            cutoffHz = hz.coerceAtLeast(MIN_HZ)
            coefficientsRate = 0
        }

        fun moveTo(
            hz: Float,
            sampleRate: Int,
        ) {
            if (hz == cutoffHz && sampleRate == coefficientsRate) return
            cutoffHz = hz
            coefficientsRate = sampleRate
            val g = tan(PI * hz / sampleRate).toFloat()
            a1 = 1f / (1f + g * (g + DAMPING))
            a2 = g * a1
            a3 = g * a2
        }

        fun filter(
            channel: Int,
            input: Float,
            isHighPass: Boolean,
        ): Float {
            val v3 = input - state2[channel]
            val v1 = a1 * state1[channel] + a2 * v3
            val v2 = state2[channel] + a2 * state1[channel] + a3 * v3
            state1[channel] = 2f * v1 - state1[channel]
            state2[channel] = 2f * v2 - state2[channel]
            return if (isHighPass) input - DAMPING * v1 - v2 else v2
        }
    }

    companion object {
        const val OPEN_HZ = 20_000f
        const val OFF_HZ = 10f
        private const val MIN_HZ = 10f
        private const val LOW_ENGAGE_HZ = 18_000f
        private const val HIGH_ENGAGE_HZ = 25f
        private const val RAMP_SECONDS = 0.03f
        private const val UPDATE_FRAMES = 32
        private const val GLIDE = 0.2f
        private val DAMPING = sqrt(2.0).toFloat()
    }
}
