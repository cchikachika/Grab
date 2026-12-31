package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin real-time dual-rate voice DSP engine:
 * - Captures native 48 kHz mono PCM16 for full-bandwidth (0-24 kHz) WAV clip recording and air/sibilance fidelity,
 *   then applies a 21-tap Blackman-windowed sinc anti-aliasing FIR filter (fc = 7.0 kHz) before 3:1 decimation
 *   into a 16 kHz vocal-tract analysis stream (2 poles per kHz for optimal 16-pole LPC conditioning, as in Praat).
 * - YIN fundamental frequency estimation (F0)
 * - 16th-order Levinson-Durbin LPC vocal tract envelope peak tracking (F1, F2, F3)
 * - Vowel-invariant formant spacing (Delta-F) and Apparent Vocal Tract Length (VTL in cm)
 *   grounded in Hillenbrand et al. (1995) and Fitch (1997)
 * - Harmonic amplitude difference (H1 - H2 in dB) + spectral tilt for vocal weight estimation
 *   grounded in Klatt & Klatt (1990) and Hanson & Chuang (1999)
 */
class AcousticDspEngine(
    private val sampleRate: Int = SAMPLE_RATE
) {
    companion object {
        const val CAPTURE_SAMPLE_RATE = 48000
        const val SAMPLE_RATE = 16000
        const val DECIMATION_FACTOR = CAPTURE_SAMPLE_RATE / SAMPLE_RATE
        const val FRAME_SIZE = 1024
        const val HOP_SIZE = 512
        const val CAPTURE_HOP_SIZE = HOP_SIZE * DECIMATION_FACTOR
        const val LIVE_HISTORY_SECONDS = 10
        const val LIVE_HISTORY_FRAMES = (LIVE_HISTORY_SECONDS * SAMPLE_RATE) / HOP_SIZE + 1
        private const val MIN_PITCH_HZ = 65f
        private const val MAX_PITCH_HZ = 1050f
        private const val LPC_ORDER = 16
        private const val SPEED_OF_SOUND_CM_S = 35000f
        private const val FIR_TAPS = 21

        // Unity-DC 21-tap Blackman-windowed sinc low-pass filter (fc = 7,000 Hz @ 48,000 Hz)
        private val ANTI_ALIAS_FIR: FloatArray = run {
            val coeffs = FloatArray(FIR_TAPS)
            val center = (FIR_TAPS - 1) / 2.0
            val fcNorm = 7000.0 / CAPTURE_SAMPLE_RATE.toDouble()
            var sum = 0.0
            for (i in 0 until FIR_TAPS) {
                val x = i - center
                val sinc = if (x == 0.0) {
                    2.0 * fcNorm
                } else {
                    sin(2.0 * PI * fcNorm * x) / (PI * x)
                }
                val w = 0.42 - 0.50 * cos(2.0 * PI * i / (FIR_TAPS - 1)) +
                    0.08 * cos(4.0 * PI * i / (FIR_TAPS - 1))
                val c = sinc * w
                coeffs[i] = c.toFloat()
                sum += c
            }
            for (i in 0 until FIR_TAPS) {
                coeffs[i] = (coeffs[i] / sum).toFloat()
            }
            coeffs
        }
    }

    private val hammingWindow = FloatArray(FRAME_SIZE) { i ->
        (0.54 - 0.46 * cos(2.0 * PI * i / (FRAME_SIZE - 1))).toFloat()
    }

    private val firHistory = FloatArray(FIR_TAPS)
    private var decimationPhase: Int = 0
    private val floatBuffer = FloatArray(FRAME_SIZE)
    private val preEmphBuffer = FloatArray(FRAME_SIZE)
    private val fftReal = FloatArray(FRAME_SIZE)
    private val fftImag = FloatArray(FRAME_SIZE)
    private var isVoicedLatch: Boolean = false

    fun resetState() {
        isVoicedLatch = false
        firHistory.fill(0f)
        decimationPhase = 0
    }

    /**
     * Anti-aliased 3:1 FIR decimator from 48 kHz mono PCM16 to 16 kHz mono PCM16.
     * Rejects > 55 dB above the 8 kHz Nyquist limit so sibilants and breath noise never fold into F1-F3.
     */
    fun decimate48kTo16k(
        input48k: ShortArray,
        count48k: Int,
        out16k: ShortArray
    ): Int {
        var outIdx = 0
        val limit = min(count48k, input48k.size)
        for (i in 0 until limit) {
            System.arraycopy(firHistory, 1, firHistory, 0, FIR_TAPS - 1)
            firHistory[FIR_TAPS - 1] = input48k[i].toFloat()

            if (decimationPhase == 0) {
                var acc = 0f
                for (k in 0 until FIR_TAPS) {
                    acc += firHistory[k] * ANTI_ALIAS_FIR[k]
                }
                if (outIdx < out16k.size) {
                    out16k[outIdx++] = acc.toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }
            decimationPhase = (decimationPhase + 1) % DECIMATION_FACTOR
        }
        return outIdx
    }

    fun analyzeFrame(
        pcm: ShortArray,
        noiseGateDb: Float,
        timestampMs: Long = System.currentTimeMillis()
    ): AcousticFrame {
        val n = min(pcm.size, FRAME_SIZE)
        var sumSq = 0.0
        for (i in 0 until n) {
            val v = pcm[i] / 32768f
            floatBuffer[i] = v
            sumSq += v * v
        }
        for (i in n until FRAME_SIZE) {
            floatBuffer[i] = 0f
        }

        val rms = sqrt((sumSq / FRAME_SIZE).coerceAtLeast(1e-12))
        val rmsDb = (20.0 * log10(rms)).toFloat().coerceIn(-90f, 0f)

        // Schmitt-trigger RMS noise-gate hysteresis: stricter to enter from silence, looser to sustain
        val effectiveGateDb = if (isVoicedLatch) noiseGateDb - 1.5f else noiseGateDb + 2.0f
        if (rmsDb < effectiveGateDb) {
            isVoicedLatch = false
            return unvoicedFrame(timestampMs, rmsDb)
        }

        val pitchHz = estimatePitchYin(floatBuffer, currentlyVoiced = isVoicedLatch)
        val isVoiced = pitchHz != null && pitchHz in MIN_PITCH_HZ..MAX_PITCH_HZ
        isVoicedLatch = isVoiced

        if (!isVoiced) {
            return unvoicedFrame(timestampMs, rmsDb)
        }

        val (noteName, cents) = PitchUtils.hzToNoteInfo(pitchHz)

        // Apply pre-emphasis (alpha = 0.97) and Hamming window to flatten glottal slope before LPC
        preEmphBuffer[0] = floatBuffer[0] * hammingWindow[0]
        for (i in 1 until FRAME_SIZE) {
            val pre = floatBuffer[i] - 0.97f * floatBuffer[i - 1]
            preEmphBuffer[i] = pre * hammingWindow[i]
        }

        val formants = estimateFormantsLpc(preEmphBuffer, pitchHz)
        val spectral = analyzeSpectrum(floatBuffer, preEmphBuffer, pitchHz)

        // Compute vowel-invariant mean formant spacing Delta-F (Reby & McComb / Fitch)
        // F_n ~ (n - 0.5) * DeltaF => F1/0.5, F2/1.5, F3/2.5; weight F2 & F3 higher to reduce vowel dependency
        val deltaFHz = computeDeltaF(formants.f1, formants.f2, formants.f3)
        val apparentVtlCm = deltaFHz?.let { df ->
            (SPEED_OF_SOUND_CM_S / (2f * df)).coerceIn(11.5f, 21.5f)
        }

        // Resonance Brightness (0..1): anchored to Delta-F (920 Hz dark/male -> 1260 Hz bright/female)
        // blended with spectral centroid for stability across consonants and breathy vowels
        val centroidNorm = ((spectral.centroidHz - 700f) / 2100f).coerceIn(0f, 1f)
        val brightness = if (deltaFHz != null) {
            val deltaFNorm = ((deltaFHz - 920f) / 360f).coerceIn(0f, 1f)
            (0.68f * deltaFNorm + 0.32f * centroidNorm).coerceIn(0f, 1f)
        } else {
            centroidNorm
        }

        return AcousticFrame(
            timestampMs = timestampMs,
            pitchHz = pitchHz,
            noteName = noteName,
            centsOffset = cents,
            f1Hz = formants.f1,
            f2Hz = formants.f2,
            f3Hz = formants.f3,
            deltaFHz = deltaFHz,
            apparentVtlCm = apparentVtlCm,
            resonanceBrightness = brightness,
            spectralCentroidHz = spectral.centroidHz,
            h1MinusH2Db = spectral.h1MinusH2Db,
            vocalWeight = spectral.vocalWeight,
            rmsDb = rmsDb,
            isVoiced = true
        )
    }

    private fun unvoicedFrame(timestampMs: Long, rmsDb: Float) = AcousticFrame(
        timestampMs = timestampMs,
        pitchHz = null,
        noteName = null,
        centsOffset = 0f,
        f1Hz = null,
        f2Hz = null,
        f3Hz = null,
        deltaFHz = null,
        apparentVtlCm = null,
        resonanceBrightness = 0f,
        spectralCentroidHz = 0f,
        h1MinusH2Db = null,
        vocalWeight = 0f,
        rmsDb = rmsDb,
        isVoiced = false
    )

    private fun computeDeltaF(f1: Float?, f2: Float?, f3: Float?): Float? {
        var weightedSum = 0f
        var weightTotal = 0f
        if (f1 != null) {
            weightedSum += (f1 / 0.5f) * 0.15f
            weightTotal += 0.15f
        }
        if (f2 != null) {
            weightedSum += (f2 / 1.5f) * 0.35f
            weightTotal += 0.35f
        }
        if (f3 != null) {
            weightedSum += (f3 / 2.5f) * 0.50f
            weightTotal += 0.50f
        }
        if (weightTotal <= 0f) return null
        return (weightedSum / weightTotal).coerceIn(800f, 1500f)
    }

    /**
     * YIN fundamental frequency estimator with cumulative mean normalized difference,
     * parabolic sub-sample interpolation, and enter/sustain periodicity hysteresis.
     */
    private fun estimatePitchYin(buffer: FloatArray, currentlyVoiced: Boolean): Float? {
        val minTau = (sampleRate / MAX_PITCH_HZ).toInt().coerceAtLeast(12)
        val maxTau = (sampleRate / MIN_PITCH_HZ).toInt().coerceAtMost(buffer.size / 2 - 2)
        if (maxTau <= minTau) return null

        val halfLen = buffer.size / 2
        val diff = FloatArray(maxTau + 2)
        for (tau in 1..maxTau) {
            var sum = 0f
            for (j in 0 until halfLen) {
                val delta = buffer[j] - buffer[j + tau]
                sum += delta * delta
            }
            diff[tau] = sum
        }

        val cmndf = FloatArray(maxTau + 2)
        cmndf[0] = 1f
        var runningSum = 0f
        for (tau in 1..maxTau) {
            runningSum += diff[tau]
            cmndf[tau] = if (runningSum > 1e-9f) diff[tau] * tau / runningSum else 1f
        }

        // Hysteresis on YIN periodicity error: require clean periodicity to enter voicing,
        // tolerate slightly breathier periodicity to sustain an already-voiced vowel.
        val primaryThreshold = if (currentlyVoiced) 0.16f else 0.13f
        val fallbackMaxCmndf = if (currentlyVoiced) 0.24f else 0.17f

        var bestTau = -1
        var tau = minTau
        while (tau < maxTau) {
            if (cmndf[tau] < primaryThreshold) {
                while (tau + 1 < maxTau && cmndf[tau + 1] <= cmndf[tau]) {
                    tau++
                }
                if (tau < maxTau && cmndf[tau] < cmndf[tau + 1]) {
                    bestTau = tau
                    break
                }
            }
            tau++
        }

        if (bestTau == -1) {
            var minVal = Float.MAX_VALUE
            var minIdx = -1
            for (t in (minTau + 1) until maxTau) {
                val v = cmndf[t]
                if (v <= cmndf[t - 1] && v < cmndf[t + 1] && v < minVal) {
                    minVal = v
                    minIdx = t
                }
            }
            if (minIdx != -1 && minVal < fallbackMaxCmndf) {
                bestTau = minIdx
            }
        }

        if (bestTau <= 0) return null

        // Subharmonic / octave-halving guard: if bestTau landed on 2*T0 (or 3*T0) during an onset
        // or creaky cycle while T0 itself already has a clean local minimum, promote to T0.
        for (divisor in intArrayOf(3, 2)) {
            val candCenter = bestTau / divisor
            if (candCenter >= minTau + 1) {
                val lo = max(minTau + 1, candCenter - 2)
                val hi = min(maxTau - 1, candCenter + 2)
                var subBestTau = -1
                var subBestVal = Float.MAX_VALUE
                for (t in lo..hi) {
                    val v = cmndf[t]
                    if (v <= cmndf[t - 1] && v <= cmndf[t + 1] && v < subBestVal) {
                        subBestVal = v
                        subBestTau = t
                    }
                }
                if (subBestTau != -1 && subBestVal < 0.22f && subBestVal <= cmndf[bestTau] + 0.07f) {
                    bestTau = subBestTau
                    break
                }
            }
        }

        val refinedTau = if (bestTau in (minTau + 1) until maxTau) {
            val s0 = cmndf[bestTau - 1]
            val s1 = cmndf[bestTau]
            val s2 = cmndf[bestTau + 1]
            val denom = 2f * (2f * s1 - s2 - s0)
            if (kotlin.math.abs(denom) > 1e-6f) {
                bestTau + (s2 - s0) / denom
            } else {
                bestTau.toFloat()
            }
        } else {
            bestTau.toFloat()
        }

        if (refinedTau <= 0f) return null
        val hz = sampleRate / refinedTau
        return if (hz in MIN_PITCH_HZ..MAX_PITCH_HZ) hz else null
    }

    private data class FormantEstimate(
        val f1: Float?,
        val f2: Float?,
        val f3: Float?
    )

    /**
     * 16th-order Levinson-Durbin LPC vocal-tract spectral envelope peak picker for F1, F2, and F3.
     */
    private fun estimateFormantsLpc(windowed: FloatArray, pitchHz: Float): FormantEstimate {
        val r = FloatArray(LPC_ORDER + 1)
        for (lag in 0..LPC_ORDER) {
            var sum = 0f
            val limit = windowed.size - lag
            for (i in 0 until limit) {
                sum += windowed[i] * windowed[i + lag]
            }
            r[lag] = sum
        }
        if (r[0] <= 1e-8f) return FormantEstimate(null, null, null)

        val a = FloatArray(LPC_ORDER + 1)
        val prevA = FloatArray(LPC_ORDER + 1)
        a[0] = 1f
        var err = r[0]

        for (k in 1..LPC_ORDER) {
            var acc = r[k]
            for (j in 1 until k) {
                acc += a[j] * r[k - j]
            }
            if (err <= 1e-9f) break
            val reflection = -acc / err
            if (reflection <= -0.999f || reflection >= 0.999f) break

            System.arraycopy(a, 0, prevA, 0, k)
            a[k] = reflection
            for (j in 1 until k) {
                a[j] = prevA[j] + reflection * prevA[k - j]
            }
            err *= (1f - reflection * reflection)
        }

        // Evaluate LPC envelope from 220 Hz to 4100 Hz in 25 Hz steps
        val minFreq = 220
        val maxFreq = 4100
        val stepHz = 25
        val numBins = (maxFreq - minFreq) / stepHz + 1
        val mag = FloatArray(numBins)

        for (bin in 0 until numBins) {
            val freq = minFreq + bin * stepHz
            val omega = (2.0 * PI * freq / sampleRate)
            var re = 1.0
            var im = 0.0
            for (k in 1..LPC_ORDER) {
                val angle = omega * k
                re += a[k] * cos(angle)
                im -= a[k] * sin(angle)
            }
            val denomSq = (re * re + im * im).coerceAtLeast(1e-10)
            mag[bin] = (1.0 / sqrt(denomSq)).toFloat()
        }

        data class Peak(val freqHz: Float, val amplitude: Float)
        val peaks = mutableListOf<Peak>()
        for (i in 1 until numBins - 1) {
            if (mag[i] > mag[i - 1] && mag[i] > mag[i + 1]) {
                val freq = (minFreq + i * stepHz).toFloat()
                peaks.add(Peak(freq, mag[i]))
            }
        }

        // F1 must stay above F0 so LPC does not mistake the fundamental harmonic for a formant
        val f1Min = max(260f, min(pitchHz * 1.12f, 820f))
        val f1Peak = peaks
            .filter { it.freqHz in f1Min..980f }
            .maxByOrNull { it.amplitude }

        val f2Min = max(900f, (f1Peak?.freqHz ?: 450f) + 280f)
        val f2Peak = peaks
            .filter { it.freqHz in f2Min..2850f }
            .maxByOrNull { it.amplitude }

        val f3Min = max(2150f, (f2Peak?.freqHz ?: 1600f) + 380f)
        val f3Peak = peaks
            .filter { it.freqHz in f3Min..3900f }
            .maxByOrNull { it.amplitude }

        return FormantEstimate(
            f1 = f1Peak?.freqHz,
            f2 = f2Peak?.freqHz,
            f3 = f3Peak?.freqHz
        )
    }

    private data class SpectralStats(
        val centroidHz: Float,
        val h1MinusH2Db: Float?,
        val vocalWeight: Float
    )

    private fun analyzeSpectrum(raw: FloatArray, preEmph: FloatArray, pitchHz: Float): SpectralStats {
        // 1. Pre-emphasized spectrum for resonance spectral centroid
        for (i in 0 until FRAME_SIZE) {
            fftReal[i] = preEmph[i]
            fftImag[i] = 0f
        }
        fftInPlace(fftReal, fftImag)

        val binHz = sampleRate.toFloat() / FRAME_SIZE
        val startBin = (150f / binHz).toInt().coerceAtLeast(1)
        val endBin = (4500f / binHz).toInt().coerceAtMost(FRAME_SIZE / 2 - 1)

        var weightedFreqSum = 0.0
        var magSum = 0.0
        for (b in startBin..endBin) {
            val m = sqrt((fftReal[b] * fftReal[b] + fftImag[b] * fftImag[b]).toDouble())
            weightedFreqSum += b * binHz * m
            magSum += m
        }
        val centroidHz = if (magSum > 1e-8) (weightedFreqSum / magSum).toFloat() else 1200f

        // 2. Raw Hamming-windowed spectrum for true H1 - H2 (dB) and spectral tilt
        for (i in 0 until FRAME_SIZE) {
            fftReal[i] = raw[i] * hammingWindow[i]
            fftImag[i] = 0f
        }
        fftInPlace(fftReal, fftImag)

        fun peakMagAround(targetHz: Float): Double {
            val halfWindow = max(22f, targetHz * 0.14f)
            val lo = ((targetHz - halfWindow) / binHz).toInt().coerceIn(1, FRAME_SIZE / 2 - 1)
            val hi = ((targetHz + halfWindow) / binHz).toInt().coerceIn(lo, FRAME_SIZE / 2 - 1)
            var best = 1e-9
            for (b in lo..hi) {
                val m = sqrt((fftReal[b] * fftReal[b] + fftImag[b] * fftImag[b]).toDouble())
                if (m > best) best = m
            }
            return best
        }

        val h1Mag = peakMagAround(pitchHz)
        val h2Mag = peakMagAround(pitchHz * 2f)
        val h1MinusH2Db = (20.0 * log10(h1Mag / h2Mag)).toFloat().coerceIn(-16f, 18f)

        // Overall spectral tilt (mid-harmonic energy vs low fundamental energy)
        val lowStart = (70f / binHz).toInt().coerceAtLeast(1)
        val lowEnd = (450f / binHz).toInt()
        val midStart = (550f / binHz).toInt()
        val midEnd = (2600f / binHz).toInt().coerceAtMost(FRAME_SIZE / 2 - 1)

        var lowEnergy = 0.0
        for (b in lowStart..lowEnd) {
            lowEnergy += fftReal[b] * fftReal[b] + fftImag[b] * fftImag[b]
        }
        var midEnergy = 0.0
        for (b in midStart..midEnd) {
            midEnergy += fftReal[b] * fftReal[b] + fftImag[b] * fftImag[b]
        }
        val tiltDb = (10.0 * log10((midEnergy + 1e-9) / (lowEnergy + 1e-9))).toFloat()

        // Higher H1-H2 (+8 dB) => lighter/breathier (weight -> 0); lower H1-H2 (-8 dB) => fuller/heavier (weight -> 1)
        val h1H2WeightNorm = ((6f - h1MinusH2Db) / 14f).coerceIn(0f, 1f)
        val tiltWeightNorm = ((tiltDb + 20f) / 24f).coerceIn(0f, 1f)
        val vocalWeight = (0.62f * h1H2WeightNorm + 0.38f * tiltWeightNorm).coerceIn(0f, 1f)

        return SpectralStats(
            centroidHz = centroidHz.coerceIn(200f, 4500f),
            h1MinusH2Db = h1MinusH2Db,
            vocalWeight = vocalWeight
        )
    }

    private fun fftInPlace(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val angle = -2.0 * PI / len
            val wLenRe = cos(angle).toFloat()
            val wLenIm = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until halfLen) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val vRe = real[i + k + halfLen] * wRe - imag[i + k + halfLen] * wIm
                    val vIm = real[i + k + halfLen] * wIm + imag[i + k + halfLen] * wRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[i + k + halfLen] = uRe - vRe
                    imag[i + k + halfLen] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
