/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.playback.automix

import kotlin.math.floor
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToLong

internal object AutoMixTransition {
    private const val MIN_BEAT_CONFIDENCE = 0.45
    const val MAX_INTRO_CUE_MS = 12_000L
    private const val SILENCE_RATIO = 0.05f
    const val END_GUARD_MS = 150L
    const val MAX_CUE_CORRECTION_MS = 160L

    private const val MAX_BLEND_MS = 18_000L
    private const val MIN_TEMPO_RATE = 0.92
    private const val MAX_TEMPO_RATE = 1.08

    /** Where the song stops being audible. A mix that finishes before this cuts the song off. */
    fun songEndMs(analysis: AutoMixAnalysis?, durationMs: Long): Long {
        val mediaEnd = (durationMs - END_GUARD_MS).coerceAtLeast(0L)
        if (analysis == null || !analysis.outroAnalyzed || analysis.energyCurve.isEmpty()) return mediaEnd
        val silence = analysis.energyCurve.average().toFloat() * SILENCE_RATIO
        val audibleEnd = (analysis.energyCurve.indexOfLast { it > silence } + 1) * AUTO_MIX_CURVE_STEP_MS
        return maxOf(audibleEnd, analysis.contentEndMs).coerceIn(0L, mediaEnd)
    }

    fun matchingRate(current: AutoMixAnalysis, next: AutoMixAnalysis): Double? {
        if (listOf(current, next).any {
                !it.bpm.isFinite() || it.bpm <= 0 || !it.beatIntervalMs.isFinite() ||
                    it.beatIntervalMs <= 0 || !it.downbeatPhaseMs.isFinite() ||
                    !it.beatConfidence.isFinite() || it.beatConfidence < MIN_BEAT_CONFIDENCE
            }
        ) return null
        return listOf(1.0, 0.5, 2.0)
            .map { current.bpm / (next.bpm * it) }
            // Stretching a song by more than this is audible, so those pairs blend without it.
            .firstOrNull { it in MIN_TEMPO_RATE..MAX_TEMPO_RATE }
    }

    fun beatBlend(
        current: AutoMixAnalysis,
        next: AutoMixAnalysis,
        currentDurationMs: Long,
        nextDurationMs: Long,
        positionMs: Long,
        minFadeMs: Long,
    ): AutoMixPlan? {
        if (!current.outroAnalyzed) return null
        val rate = matchingRate(current, next) ?: return null
        val outgoingKey = current.outroKey
        val incomingKey = next.introKey
        if (outgoingKey != null && incomingKey != null && !outgoingKey.isCompatibleWith(incomingKey)) return null

        val end = songEndMs(current, currentDurationMs)
        val nextEnd = minOf(next.contentEndMs, nextDurationMs.takeIf { it > 0 } ?: next.durationMs) - END_GUARD_MS
        if (end < minFadeMs || nextEnd < minFadeMs) return null
        val audibleStart = next.audibleStartMs.coerceAtLeast(0)
        val introLimit = minOf(audibleStart + MAX_INTRO_CUE_MS, nextEnd)
        val introAnchor = (next.mixInCandidatesMs + next.introEndMs)
            .firstOrNull { it in audibleStart..introLimit } ?: audibleStart
        val finalFade = current.finalFadeOnsetMs.takeIf { it in (end - MAX_BLEND_MS) until end }
        val outro = current.outroStartMs.coerceIn(maxOf(0L, end - MAX_BLEND_MS), end)
        val anchors = listOfNotNull(finalFade) + current.mixOutCandidatesMs.filter { it in outro until end } + outro
        for (anchor in anchors.distinct()) {
            val available = end - gridAtOrAfter(anchor, current)
            for (beats in listOf(32, 16, 8, 4)) {
                val duration = (beats * current.beatIntervalMs).roundToLong()
                if (duration !in minFadeMs..MAX_BLEND_MS || duration > available) continue
                // The mix finishes where the outgoing song does, starting on the last beat that allows it.
                val start = gridAtOrBefore(end - duration, current)
                if (start < 0 || start < positionMs - MAX_CUE_CORRECTION_MS) continue
                val fade = end - start
                val latestCue = minOf(introLimit, nextEnd - ceil(fade * maxOf(rate, 1.0)).toLong())
                if (latestCue < audibleStart) continue
                val cue = listOf(gridAtOrAfter(introAnchor, next, 4), gridAtOrAfter(introAnchor, next), gridAtOrAfter(audibleStart, next))
                    .firstOrNull { it in audibleStart..latestCue } ?: continue
                val overlap = (0..beats).map { beat ->
                    val offset = (beat * current.beatIntervalMs).roundToLong()
                    minOf(current.vocalAt(start + offset), next.vocalAt(cue + (offset * rate).roundToLong())).toDouble()
                }.average()
                if (overlap > 0.65) continue
                val swap = (1 until beats).filter { it.toDouble() / beats in 0.25..0.75 }
                    .minBy { beat ->
                        val offset = (beat * current.beatIntervalMs).roundToLong()
                        val incoming = cue + (offset * rate).roundToLong()
                        current.energyAt(start + offset) + next.energyAt(incoming) +
                            current.vocalAt(start + offset) + next.vocalAt(incoming) +
                            abs(beat.toDouble() / beats - 0.5) * 0.01
                    }

                return AutoMixPlan(
                    blocked = false,
                    reason = "beat matched",
                    style = AutoMixStyle.DJ_BLEND,
                    transitionStartMs = start,
                    transitionEndMs = end,
                    fadeMs = fade,
                    incomingCueMs = cue,
                    incomingPlaybackRate = rate,
                    bassSwap = true,
                    bassSwapFraction = swap * current.beatIntervalMs / fade,
                    filterSweep = 0.0,
                    vocalOverlap = overlap,
                    markerVisible = true,
                )
            }
        }
        return null
    }

    private fun gridAtOrAfter(anchor: Long, analysis: AutoMixAnalysis, beats: Int = 1): Long {
        val interval = analysis.beatIntervalMs * beats
        val phase = analysis.downbeatPhaseMs
        return (phase + ceil((anchor - phase) / interval) * interval).roundToLong()
    }

    private fun gridAtOrBefore(anchor: Long, analysis: AutoMixAnalysis): Long {
        val interval = analysis.beatIntervalMs
        val phase = analysis.downbeatPhaseMs
        return (phase + floor((anchor - phase) / interval) * interval).roundToLong()
    }

    fun tempoRate(initial: Double, progress: Double): Double =
        initial + (1.0 - initial) * smoothStep((progress - 0.72) / 0.28)

    fun bassCutoffs(progress: Double, swapAt: Double): Pair<Double, Double> {
        val swap = smoothStep((progress - swapAt + 0.055) / 0.11)
        return 10.0 * 22.0.pow(swap) to 10.0 * 22.0.pow(1.0 - swap)
    }

    fun filterCutoffs(progress: Double): Pair<Double, Double> {
        val p = smoothStep(progress)
        return 24_000.0 * (1_500.0 / 24_000.0).pow(p) to 600.0 * (10.0 / 600.0).pow(p)
    }

    private fun smoothStep(value: Double): Double {
        val p = value.coerceIn(0.0, 1.0)
        return p * p * (3 - 2 * p)
    }
}
