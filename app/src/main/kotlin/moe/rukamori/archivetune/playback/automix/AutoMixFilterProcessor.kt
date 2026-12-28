/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback.automix

import android.util.Log
import androidx.annotation.Keep
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

@Keep
@UnstableApi
class AutoMixFilterProcessor : BaseAudioProcessor() {
    @Volatile var normalization = 1f

    @Volatile internal var fade: moe.rukamori.archivetune.playback.PcmFade? = null
    internal var timestampUs = 0L

    private fun finish(buffer: ByteBuffer) {
        buffer.flip()
        if (!moe.rukamori.archivetune.playback.dsp.BitPerfectRuntime.chainBypassActive) {
            moe.rukamori.archivetune.playback.scalePcm(buffer.order(ByteOrder.nativeOrder()), isFloat, normalization,
                fade, timestampUs, sampleRate, channelCount)
        }
    }

    @Volatile
    private var targetLowPassHz = OPEN_HZ

    @Volatile
    private var targetHighPassHz = OFF_HZ

    private var channelCount = 0
    private var sampleRate = 0
    private var isFloat = false

    // Only touched on the audio thread.
    private var filter: TransitionFilter? = null
    private var frameScratch = FloatArray(0)

    fun setCutoffs(
        lowPassHz: Double,
        highPassHz: Double,
    ) {
        targetLowPassHz = lowPassHz.toFloat().coerceIn(MIN_HZ, OPEN_HZ)
        targetHighPassHz = highPassHz.toFloat().coerceIn(OFF_HZ, MAX_HIGH_PASS_HZ)
    }

    fun open() = setCutoffs(OPEN_HZ.toDouble(), OFF_HZ.toDouble())

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (moe.rukamori.archivetune.playback.dsp.BitPerfectRuntime.chainBypassActive) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.channelCount < 1 ||
            (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
                inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT)
        ) {
            Log.w(
                TAG,
                "automix filter inactive: encoding=${inputAudioFormat.encoding} " +
                    "channels=${inputAudioFormat.channelCount} is not 16-bit/float PCM",
            )
            return AudioProcessor.AudioFormat.NOT_SET
        }
        channelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        filter = null
        return inputAudioFormat
    }

    override fun onFlush() {
        filter?.let {
            it.targetLowHz = targetLowPassHz
            it.targetHighHz = targetHighPassHz
            it.reset()
        }
    }

    override fun onReset() {
        targetLowPassHz = OPEN_HZ
        targetHighPassHz = OFF_HZ
        filter = null
        frameScratch = FloatArray(0)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bytesPerSample = if (isFloat) FLOAT_BYTES else SHORT_BYTES
        val bytesPerFrame = bytesPerSample * channelCount
        if (bytesPerFrame == 0) return
        val frameCount = inputBuffer.remaining() / bytesPerFrame
        if (frameCount == 0) return
        val outputBuffer = replaceOutputBuffer(frameCount * bytesPerFrame)

        val active =
            filter ?: TransitionFilter(channelCount, sampleRate).also {
                filter = it
                frameScratch = FloatArray(channelCount)
            }
        active.targetLowHz = targetLowPassHz
        active.targetHighHz = targetHighPassHz
        if (active.isIdle) {
            outputBuffer.put(inputBuffer)
            finish(outputBuffer)
            return
        }

        inputBuffer.order(ByteOrder.nativeOrder())
        outputBuffer.order(ByteOrder.nativeOrder())
        repeat(frameCount) {
            for (channel in 0 until channelCount) {
                frameScratch[channel] = if (isFloat) inputBuffer.float else inputBuffer.short / 32768f
            }
            active.process(frameScratch)
            for (channel in 0 until channelCount) {
                if (isFloat) {
                    outputBuffer.putFloat(frameScratch[channel])
                } else {
                    outputBuffer.putShort((frameScratch[channel] * 32768f).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
        }
        finish(outputBuffer)
    }

    companion object {
        private const val TAG = "AutoMixFilter"

        const val OPEN_HZ = 20_000f
        const val OFF_HZ = 10f
        const val MIN_HZ = 20f
        const val MAX_HIGH_PASS_HZ = 7_000f

        private const val SHORT_BYTES = 2
        private const val FLOAT_BYTES = 4
    }
}
