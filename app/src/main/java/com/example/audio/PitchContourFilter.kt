package com.example.audio

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * Fast, responsive pitch & formant contour tracker using Schmitt-trigger register hysteresis
 * instead of heavy smoothing or median-window delay.
 *
 * - Normal pitch motion within the hysteresis band [-4.5 st, +7.5 st] tracks immediately on the
 *   current 32 ms frame with minimal micro-jitter polish (no median buffer lag, no slew limit).
 * - Sudden downward drops (> 4.5 st below the active/recent register anchor) are gated by a
 *   hysteresis dwell latch: transient 1-2 frame subharmonic or glottal-fry drops are rejected,
 *   while genuine sustained shifts into a lower register (>= 3 consistent frames) flip the
 *   register latch and snap directly to the new pitch without sluggish ramping.
 * - Sudden upward harmonic flips (> 7.5 st in 1 frame) use a 2-frame hysteresis latch and snap
 *   immediately once confirmed.
 */
class PitchContourFilter {

    private var activeLogPitch: Float? = null
    private var recentAnchorLogPitch: Float? = null
    private var framesSinceAnchor: Int = 1000
    private var unvoicedCount: Int = 100
    private var voicedStreak: Int = 0

    // Downward drop hysteresis state
    private var lowCandidateLog: Float? = null
    private var lowDwellCount: Int = 0

    // Upward harmonic-spike hysteresis state
    private var highCandidateLog: Float? = null
    private var highDwellCount: Int = 0

    private var smoothedF1: Float? = null
    private var smoothedF2: Float? = null
    private var smoothedF3: Float? = null
    private var smoothedDeltaF: Float? = null
    private var smoothedVtl: Float? = null
    private var smoothedH1H2: Float? = null
    private var smoothedBrightness: Float = 0.5f
    private var smoothedWeight: Float = 0.5f

    fun reset() {
        activeLogPitch = null
        recentAnchorLogPitch = null
        framesSinceAnchor = 1000
        unvoicedCount = 100
        voicedStreak = 0
        clearCandidates()
        smoothedF1 = null
        smoothedF2 = null
        smoothedF3 = null
        smoothedDeltaF = null
        smoothedVtl = null
        smoothedH1H2 = null
        smoothedBrightness = 0.5f
        smoothedWeight = 0.5f
    }

    private fun clearCandidates() {
        lowCandidateLog = null
        lowDwellCount = 0
        highCandidateLog = null
        highDwellCount = 0
    }

    fun process(frame: AcousticFrame, smoothingFactor: Float): AcousticFrame {
        if (!frame.isVoiced || frame.pitchHz == null || frame.pitchHz <= 0f) {
            unvoicedCount++
            framesSinceAnchor++
            clearCandidates()
            // Keep active contour across brief 1-2 frame voiceless consonants (~64 ms);
            // end segment cleanly after >= 3 unvoiced frames while retaining recentAnchorLogPitch.
            if (unvoicedCount >= 3) {
                activeLogPitch = null
                voicedStreak = 0
            }
            if (framesSinceAnchor > ANCHOR_MEMORY_FRAMES) {
                recentAnchorLogPitch = null
            }
            return frame
        }

        val rawHz = frame.pitchHz
        val rawLog = ln(rawHz.toDouble()).toFloat()
        // Direct, high-responsiveness alpha: 0.81 at default 0.35 slider, 1.0 at 0.0 slider
        val alpha = (1f - smoothingFactor.coerceIn(0f, 0.85f) * 0.55f).coerceIn(0.50f, 1.0f)

        val referenceLog = activeLogPitch ?: recentAnchorLogPitch

        if (referenceLog == null) {
            // Very first voiced utterance of session (no anchor yet):
            // Guard only sub-118 Hz creaky glottal-attack frames with a 2-frame dwell check;
            // any normal speech frequency >= 118 Hz locks in immediately on Frame 1 with zero lag.
            if (rawHz < COLD_START_FRY_GUARD_HZ) {
                val prevLow = lowCandidateLog
                if (prevLow != null && absSemitones(rawLog, prevLow) <= DWELL_CONSISTENCY_ST) {
                    clearCandidates()
                    return commitDirectSnap(frame, rawLog, alpha)
                } else {
                    lowCandidateLog = rawLog
                    lowDwellCount = 1
                    return suppressToUnvoiced(frame)
                }
            }
            clearCandidates()
            return commitDirectSnap(frame, rawLog, alpha)
        }

        // Signed semitone delta from active/recent register anchor (negative = drop, positive = rise)
        val signedDiffSt = signedSemitones(rawLog, referenceLog)

        // Schmitt-trigger hysteresis release thresholds (tighter than trip thresholds)
        val inActiveHysteresisBand = if (lowDwellCount > 0) {
            signedDiffSt >= -DROP_RELEASE_ST && signedDiffSt <= RISE_TRIP_ST
        } else if (highDwellCount > 0) {
            signedDiffSt <= RISE_RELEASE_ST && signedDiffSt >= -DROP_TRIP_ST
        } else {
            signedDiffSt >= -DROP_TRIP_ST && signedDiffSt <= RISE_TRIP_ST
        }

        if (inActiveHysteresisBand) {
            clearCandidates()
            unvoicedCount = 0
            voicedStreak++
            val currentActive = activeLogPitch
            // If resuming after a pause, snap directly to rawLog without dragging from old phrase;
            // otherwise apply light micro-jitter polish with zero median/slew lag.
            val nextLog = if (currentActive == null) {
                rawLog
            } else {
                currentActive + alpha * (rawLog - currentActive)
            }
            activeLogPitch = nextLog
            recentAnchorLogPitch = nextLog
            framesSinceAnchor = 0
            return rebuildFrameWithPitch(frame, exp(nextLog.toDouble()).toFloat(), alpha)
        }

        if (signedDiffSt < -DROP_TRIP_ST) {
            // Downward drop outside hysteresis band (e.g. 200 Hz -> 98 Hz subharmonic drop)
            highCandidateLog = null
            highDwellCount = 0
            val prevLow = lowCandidateLog
            if (prevLow != null && absSemitones(rawLog, prevLow) <= DWELL_CONSISTENCY_ST) {
                lowDwellCount++
                lowCandidateLog = 0.5f * (prevLow + rawLog)
            } else {
                lowCandidateLog = rawLog
                lowDwellCount = 1
            }

            if (lowDwellCount >= DROP_CONFIRM_FRAMES) {
                // Genuine sustained shift into lower register confirmed -> flip latch & snap cleanly
                clearCandidates()
                return commitDirectSnap(frame, rawLog, alpha)
            }

            // Hysteresis latch holds: suppress onset/post-consonant drop or hold active vowel contour
            val currentActive = activeLogPitch
            return if (currentActive == null || unvoicedCount > 0) {
                unvoicedCount++
                framesSinceAnchor++
                suppressToUnvoiced(frame)
            } else {
                framesSinceAnchor = 0
                rebuildFrameWithPitch(frame, exp(currentActive.toDouble()).toFloat(), alpha)
            }
        } else {
            // Upward jump > +7.5 semitones (harmonic spike vs intentional head-voice jump)
            lowCandidateLog = null
            lowDwellCount = 0

            // If frame 1 of a cold start happened to catch a subharmonic and frame 2 jumps up to true F0, snap immediately
            if (voicedStreak <= 1 && activeLogPitch != null) {
                clearCandidates()
                return commitDirectSnap(frame, rawLog, alpha)
            }

            val prevHigh = highCandidateLog
            if (prevHigh != null && absSemitones(rawLog, prevHigh) <= DWELL_CONSISTENCY_ST) {
                highDwellCount++
                highCandidateLog = 0.5f * (prevHigh + rawLog)
            } else {
                highCandidateLog = rawLog
                highDwellCount = 1
            }

            if (highDwellCount >= RISE_CONFIRM_FRAMES) {
                // Confirmed intentional register jump -> flip latch & snap directly without ramp lag
                clearCandidates()
                return commitDirectSnap(frame, rawLog, alpha)
            }

            val currentActive = activeLogPitch
            return if (currentActive == null || unvoicedCount > 0) {
                unvoicedCount++
                framesSinceAnchor++
                suppressToUnvoiced(frame)
            } else {
                framesSinceAnchor = 0
                rebuildFrameWithPitch(frame, exp(currentActive.toDouble()).toFloat(), alpha)
            }
        }
    }

    private fun commitDirectSnap(
        frame: AcousticFrame,
        targetLog: Float,
        alpha: Float
    ): AcousticFrame {
        unvoicedCount = 0
        voicedStreak++
        activeLogPitch = targetLog
        recentAnchorLogPitch = targetLog
        framesSinceAnchor = 0
        return rebuildFrameWithPitch(frame, exp(targetLog.toDouble()).toFloat(), alpha)
    }

    private fun rebuildFrameWithPitch(
        frame: AcousticFrame,
        nextPitch: Float,
        alpha: Float
    ): AcousticFrame {
        val nextF1 = frame.f1Hz?.let { cur ->
            val prev = smoothedF1
            val res = if (prev != null) prev + alpha * (cur - prev) else cur
            smoothedF1 = res
            res
        }
        val nextF2 = frame.f2Hz?.let { cur ->
            val prev = smoothedF2
            val res = if (prev != null) prev + alpha * (cur - prev) else cur
            smoothedF2 = res
            res
        }
        val nextF3 = frame.f3Hz?.let { cur ->
            val prev = smoothedF3
            val res = if (prev != null) prev + alpha * (cur - prev) else cur
            smoothedF3 = res
            res
        }
        val timbreAlpha = (alpha * 0.65f).coerceIn(0.28f, 0.65f)

        val nextDeltaF = frame.deltaFHz?.let { cur ->
            val prev = smoothedDeltaF
            val res = if (prev != null) prev + timbreAlpha * (cur - prev) else cur
            smoothedDeltaF = res
            res
        }
        val nextVtl = frame.apparentVtlCm?.let { cur ->
            val prev = smoothedVtl
            val res = if (prev != null) prev + timbreAlpha * (cur - prev) else cur
            smoothedVtl = res
            res
        }
        val nextH1H2 = frame.h1MinusH2Db?.let { cur ->
            val prev = smoothedH1H2
            val res = if (prev != null) prev + timbreAlpha * (cur - prev) else cur
            smoothedH1H2 = res
            res
        }

        smoothedBrightness += timbreAlpha * (frame.resonanceBrightness - smoothedBrightness)
        smoothedWeight += timbreAlpha * (frame.vocalWeight - smoothedWeight)
        val (note, cents) = PitchUtils.hzToNoteInfo(nextPitch)

        return frame.copy(
            pitchHz = nextPitch,
            noteName = note,
            centsOffset = cents,
            f1Hz = nextF1,
            f2Hz = nextF2,
            f3Hz = nextF3,
            deltaFHz = nextDeltaF,
            apparentVtlCm = nextVtl,
            h1MinusH2Db = nextH1H2,
            resonanceBrightness = smoothedBrightness,
            vocalWeight = smoothedWeight
        )
    }

    private fun suppressToUnvoiced(frame: AcousticFrame): AcousticFrame = frame.copy(
        pitchHz = null,
        noteName = null,
        centsOffset = 0f,
        f1Hz = null,
        f2Hz = null,
        f3Hz = null,
        deltaFHz = null,
        apparentVtlCm = null,
        h1MinusH2Db = null,
        isVoiced = false
    )

    private fun signedSemitones(logValue: Float, logAnchor: Float): Float {
        return ((logValue - logAnchor) * (12.0 / LN_2)).toFloat()
    }

    private fun absSemitones(logA: Float, logB: Float): Float {
        return (abs(logA - logB) * (12.0 / LN_2)).toFloat()
    }

    companion object {
        private val LN_2 = ln(2.0)
        // Schmitt-trigger downward register hysteresis: trip at -4.5 st, release at -3.6 st, 3-frame dwell
        private const val DROP_TRIP_ST = 4.5f
        private const val DROP_RELEASE_ST = 3.6f
        private const val DROP_CONFIRM_FRAMES = 3

        // Schmitt-trigger upward spike hysteresis: trip at +7.5 st, release at +6.2 st, 2-frame dwell
        private const val RISE_TRIP_ST = 7.5f
        private const val RISE_RELEASE_ST = 6.2f
        private const val RISE_CONFIRM_FRAMES = 2

        private const val DWELL_CONSISTENCY_ST = 2.8f
        private const val COLD_START_FRY_GUARD_HZ = 118f
        // Remember recent speaking register across pauses up to ~8 seconds (250 * 32 ms)
        private const val ANCHOR_MEMORY_FRAMES = 250
    }
}
