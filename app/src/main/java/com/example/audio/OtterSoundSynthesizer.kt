package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Character voice profiles matching the Lutrinae otter personas.
 */
enum class OtterVoice(
    val baseStartHz: Double,
    val basePeakHz: Double,
    val baseEndHz: Double,
    val formantScale: Double,
    val upwardTailBias: Double
) {
    CLASSIC(
        baseStartHz = 1560.0,
        basePeakHz = 2740.0,
        baseEndHz = 1940.0,
        formantScale = 1.00,
        upwardTailBias = 0.08
    ),
    BROTHER(
        baseStartHz = 1340.0,
        basePeakHz = 2320.0,
        baseEndHz = 1620.0,
        formantScale = 0.91,
        upwardTailBias = 0.0
    ),
    SISTER(
        baseStartHz = 1720.0,
        basePeakHz = 2980.0,
        baseEndHz = 2460.0,
        formantScale = 1.09,
        upwardTailBias = 0.35
    ),
    COUSIN(
        baseStartHz = 1490.0,
        basePeakHz = 2640.0,
        baseEndHz = 2120.0,
        formantScale = 0.97,
        upwardTailBias = 0.22
    ),
    SCHOLAR(
        baseStartHz = 1410.0,
        basePeakHz = 2460.0,
        baseEndHz = 1790.0,
        formantScale = 0.94,
        upwardTailBias = 0.16
    ),
    CROWN_NEPHEW(
        baseStartHz = 1880.0,
        basePeakHz = 3240.0,
        baseEndHz = 2660.0,
        formantScale = 1.15,
        upwardTailBias = 0.34
    ),
    BLISS_NEPHEW(
        baseStartHz = 1810.0,
        basePeakHz = 3120.0,
        baseEndHz = 2740.0,
        formantScale = 1.13,
        upwardTailBias = 0.46
    )
}

/**
 * Distinct bioacoustic vocalization primitives observed in Asian small-clawed otter
 * conversational babbling (coos, staccato chirps, rolling chatter trills, squeaks, whistles).
 */
enum class OtterSyllableKind {
    COO,
    CHIRP,
    CHATTER_TRILL,
    SQUEAK,
    WHISTLE_WHINE
}

/**
 * User-tunable synthesizer parameters for interactive "Talk to an Otter" mode.
 */
data class OtterSynthParams(
    val voice: OtterVoice = OtterVoice.COUSIN,
    val pitchScale: Float = 1.0f,
    val chattiness: Float = 0.65f,
    val excitement: Float = 0.58f,
    val mirrorUserProsody: Boolean = true
)

/**
 * Prosodic summary of the human utterance the otter just listened to.
 */
data class UserSpeechCue(
    val durationMs: Long = 900L,
    val risingIntonation: Boolean = false,
    val energyNormalized: Float = 0.55f
)

/**
 * Generated multi-syllable otter utterance containing 16-bit mono PCM audio,
 * total duration, chosen syllable sequence, and a 30ms envelope curve for mouth animation.
 */
data class SynthesizedOtterUtterance(
    val pcm: ShortArray,
    val durationMs: Long,
    val syllables: List<OtterSyllableKind>,
    val envelopeFrames: List<Float>
)

/**
 * Procedural bioacoustic synthesizer for Asian small-clawed otter (Aonyx cinereus) contact
 * chirps and multi-syllable conversational babbling. Models a harmonic mammalian glottal source
 * with onset aspiration noise, laryngeal trill/flutter modulation, and dynamic vocal-tract
 * formant resonators (F1/F2/F3).
 */
class OtterSoundSynthesizer(
    private val scope: CoroutineScope
) {
    companion object {
        const val SAMPLE_RATE = 32000
        private const val TAIL_PAD_SAMPLES = 640
        private const val ENVELOPE_WINDOW_MS = 30

        /**
         * Pure PCM16 synthesis of a short navigation-bar otter chirp or double-chirp.
         */
        fun synthesizeChirpPcm(
            voice: OtterVoice = OtterVoice.CLASSIC,
            variationIndex: Int = 0,
            pitchJitter: Double = 1.0
        ): ShortArray {
            val safeJitter = pitchJitter.coerceIn(0.93, 1.07)
            val isDoubleChirp = (variationIndex.mod(3) == 1)

            val syllables = if (isDoubleChirp) {
                val grace = renderSyllable(
                    SyllableSpec(
                        kind = OtterSyllableKind.CHIRP,
                        durationSec = 0.068,
                        fStart = voice.baseStartHz * 0.95 * safeJitter,
                        fPeak = voice.basePeakHz * 0.88 * safeJitter,
                        fEnd = voice.baseEndHz * 0.94 * safeJitter,
                        formantScale = voice.formantScale,
                        upwardHook = 0.0,
                        amplitudeScale = 0.72,
                        trillRateHz = 32.0,
                        trillAmDepth = 0.06,
                        trillFmDepth = 0.016,
                        harmonicRichness = 1.0,
                        breathiness = 1.0,
                        noiseSeed = 1337 + variationIndex * 31
                    )
                )
                val gapSamples = (0.034 * SAMPLE_RATE).toInt()
                val main = renderSyllable(
                    SyllableSpec(
                        kind = OtterSyllableKind.SQUEAK,
                        durationSec = 0.142,
                        fStart = voice.baseStartHz * 1.02 * safeJitter,
                        fPeak = voice.basePeakHz * 1.04 * safeJitter,
                        fEnd = voice.baseEndHz * (1.0 + 0.08 * voice.upwardTailBias) * safeJitter,
                        formantScale = voice.formantScale,
                        upwardHook = voice.upwardTailBias,
                        amplitudeScale = 1.0,
                        trillRateHz = 33.0,
                        trillAmDepth = 0.08,
                        trillFmDepth = 0.018,
                        harmonicRichness = 1.0,
                        breathiness = 1.0,
                        noiseSeed = 7919 + variationIndex * 53
                    )
                )
                val combined = DoubleArray(grace.size + gapSamples + main.size)
                grace.copyInto(combined, destinationOffset = 0)
                main.copyInto(combined, destinationOffset = grace.size + gapSamples)
                combined
            } else {
                val curiousTilt = if (variationIndex.mod(3) == 2) 0.18 else 0.0
                renderSyllable(
                    SyllableSpec(
                        kind = OtterSyllableKind.SQUEAK,
                        durationSec = 0.148,
                        fStart = voice.baseStartHz * safeJitter,
                        fPeak = voice.basePeakHz * (1.0 + curiousTilt * 0.25) * safeJitter,
                        fEnd = voice.baseEndHz * (1.0 + (voice.upwardTailBias + curiousTilt) * 0.22) * safeJitter,
                        formantScale = voice.formantScale,
                        upwardHook = voice.upwardTailBias + curiousTilt,
                        amplitudeScale = 1.0,
                        trillRateHz = 33.0,
                        trillAmDepth = 0.08,
                        trillFmDepth = 0.018,
                        harmonicRichness = 1.0,
                        breathiness = 1.0,
                        noiseSeed = 4241 + variationIndex * 37
                    )
                )
            }

            return finalizeWaveform(syllables, highPassHz = 950.0, targetPeakRatio = 0.76)
        }

        /**
         * Synthesizes a randomized, expressive multi-syllable conversational otter reply
         * combining coos, staccato chirps, rolling chatter trills, squeaks, and melodic whistles.
         */
        fun synthesizeConversationUtterance(
            params: OtterSynthParams,
            cue: UserSpeechCue = UserSpeechCue(),
            seed: Int = Random.nextInt()
        ): SynthesizedOtterUtterance {
            val rng = Random(seed)
            val voice = params.voice
            val pitchScale = params.pitchScale.coerceIn(0.75f, 1.35f).toDouble()
            val chattiness = params.chattiness.coerceIn(0.15f, 1.0f).toDouble()
            val rawExcitement = params.excitement.coerceIn(0.10f, 1.0f).toDouble()

            val effectiveExcitement = if (params.mirrorUserProsody) {
                (0.65 * rawExcitement + 0.35 * cue.energyNormalized.coerceIn(0.15f, 1.0f))
                    .coerceIn(0.12, 1.0)
            } else {
                rawExcitement
            }

            // Determine syllable count (2..10 syllables) from chattiness, user speech length, and randomness
            val userDurationBoost = if (params.mirrorUserProsody) {
                ((cue.durationMs - 500L).coerceAtLeast(0L) / 750.0).coerceAtMost(3.2)
            } else {
                rng.nextDouble(0.0, 1.6)
            }
            val baseCount = 2.0 + chattiness * 4.8 + userDurationBoost * 0.75
            val syllableCount = (baseCount + rng.nextDouble(-1.2, 1.5))
                .toInt()
                .coerceIn(2, 10)

            val kinds = ArrayList<OtterSyllableKind>(syllableCount)
            val segments = ArrayList<DoubleArray>(syllableCount * 2)
            var totalSamples = 0

            val questionEnding = (params.mirrorUserProsody && cue.risingIntonation && rng.nextDouble() < 0.72) ||
                rng.nextDouble() < (0.28 + 0.25 * voice.upwardTailBias)

            for (idx in 0 until syllableCount) {
                val isFirst = idx == 0
                val isLast = idx == syllableCount - 1

                val kind = pickNextSyllableKind(
                    rng = rng,
                    voice = voice,
                    prev = kinds.lastOrNull(),
                    isFirst = isFirst,
                    isLast = isLast,
                    excitement = effectiveExcitement,
                    questionEnding = questionEnding
                )
                kinds.add(kind)

                // Phrase-level prosody arch (natural sentence intonation across syllables)
                val phrasePos = if (syllableCount > 1) idx.toDouble() / (syllableCount - 1) else 0.5
                val phraseArch = 0.94 + 0.12 * sin(PI * phrasePos) +
                    (if (isLast && questionEnding) 0.08 else if (isLast) -0.06 else 0.0)
                val syllableJitter = rng.nextDouble(0.91, 1.10) * pitchScale * phraseArch

                val spec = buildSyllableSpec(
                    kind = kind,
                    voice = voice,
                    pitchMult = syllableJitter,
                    excitement = effectiveExcitement,
                    isLast = isLast,
                    questionEnding = questionEnding,
                    rng = rng
                )
                val rendered = renderSyllable(spec)
                segments.add(rendered)
                totalSamples += rendered.size

                if (!isLast) {
                    // Rapid clustering for consecutive chirps/chatters, natural breath pause after coos/whistles
                    val baseGapSec = when (kind) {
                        OtterSyllableKind.CHIRP -> rng.nextDouble(0.024, 0.062)
                        OtterSyllableKind.CHATTER_TRILL -> rng.nextDouble(0.028, 0.075)
                        OtterSyllableKind.SQUEAK -> rng.nextDouble(0.045, 0.105)
                        OtterSyllableKind.COO -> rng.nextDouble(0.055, 0.125)
                        OtterSyllableKind.WHISTLE_WHINE -> rng.nextDouble(0.065, 0.135)
                    }
                    // Occasional expressive mid-sentence breath pause
                    val breathPause = if (idx > 0 && idx < syllableCount - 1 && rng.nextDouble() < 0.22) {
                        rng.nextDouble(0.07, 0.15)
                    } else {
                        0.0
                    }
                    val tempoScale = 1.14 - 0.28 * effectiveExcitement
                    val gapSamples = ((baseGapSec + breathPause) * tempoScale * SAMPLE_RATE)
                        .toInt()
                        .coerceAtLeast(320)
                    segments.add(DoubleArray(gapSamples))
                    totalSamples += gapSamples
                }
            }

            val fullWave = DoubleArray(totalSamples.coerceAtLeast(64))
            var cursor = 0
            for (seg in segments) {
                seg.copyInto(fullWave, destinationOffset = cursor)
                cursor += seg.size
            }

            val pcm = finalizeWaveform(fullWave, highPassHz = 380.0, targetPeakRatio = 0.80)
            val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
            val envelope = extractMouthEnvelope(pcm)

            return SynthesizedOtterUtterance(
                pcm = pcm,
                durationMs = durationMs,
                syllables = kinds,
                envelopeFrames = envelope
            )
        }

        private fun pickNextSyllableKind(
            rng: Random,
            voice: OtterVoice,
            prev: OtterSyllableKind?,
            isFirst: Boolean,
            isLast: Boolean,
            excitement: Double,
            questionEnding: Boolean
        ): OtterSyllableKind {
            if (isLast && questionEnding && rng.nextDouble() < 0.68) {
                return if (rng.nextBoolean()) OtterSyllableKind.WHISTLE_WHINE else OtterSyllableKind.SQUEAK
            }
            if (isFirst && (excitement < 0.45 || voice == OtterVoice.SCHOLAR || voice == OtterVoice.BLISS_NEPHEW) && rng.nextDouble() < 0.52) {
                return OtterSyllableKind.COO
            }
            // Rapid chirp clusters ("kyu-kyu-kyu!") are especially eager for Cousin and Crown Nephew
            val clusterProb = when (voice) {
                OtterVoice.COUSIN, OtterVoice.CROWN_NEPHEW -> 0.48 + 0.24 * excitement
                else -> 0.38 + 0.24 * excitement
            }
            if (prev == OtterSyllableKind.CHIRP && rng.nextDouble() < clusterProb) {
                return OtterSyllableKind.CHIRP
            }

            val r = rng.nextDouble()
            val cooWeight = when (voice) {
                OtterVoice.SCHOLAR -> (0.36 - 0.14 * excitement).coerceAtLeast(0.14)
                OtterVoice.BLISS_NEPHEW -> (0.32 - 0.14 * excitement).coerceAtLeast(0.12)
                else -> (0.28 - 0.18 * excitement).coerceAtLeast(0.07)
            }
            val trillWeight = when (voice) {
                OtterVoice.COUSIN -> 0.26 + 0.10 * excitement
                OtterVoice.CROWN_NEPHEW -> 0.24 + 0.10 * excitement
                else -> 0.20 + 0.10 * excitement
            }
            val chirpWeight = when (voice) {
                OtterVoice.CROWN_NEPHEW -> 0.28 + 0.10 * excitement
                else -> 0.24 + 0.12 * excitement
            }
            val squeakWeight = when (voice) {
                OtterVoice.BLISS_NEPHEW -> 0.12 + 0.06 * excitement
                else -> 0.18 + 0.08 * excitement
            }

            return when {
                r < cooWeight -> OtterSyllableKind.COO
                r < cooWeight + trillWeight -> OtterSyllableKind.CHATTER_TRILL
                r < cooWeight + trillWeight + chirpWeight -> OtterSyllableKind.CHIRP
                r < cooWeight + trillWeight + chirpWeight + squeakWeight -> OtterSyllableKind.SQUEAK
                else -> OtterSyllableKind.WHISTLE_WHINE
            }
        }

        private fun buildSyllableSpec(
            kind: OtterSyllableKind,
            voice: OtterVoice,
            pitchMult: Double,
            excitement: Double,
            isLast: Boolean,
            questionEnding: Boolean,
            rng: Random
        ): SyllableSpec {
            val excArch = 0.88 + 0.30 * excitement
            return when (kind) {
                OtterSyllableKind.COO -> {
                    val dur = rng.nextDouble(0.105, 0.175)
                    val base = voice.baseStartHz * 0.56 * pitchMult
                    SyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = base * rng.nextDouble(0.92, 1.02),
                        fPeak = base * rng.nextDouble(1.16, 1.34) * excArch.coerceAtMost(1.12),
                        fEnd = base * rng.nextDouble(0.88, 1.04),
                        formantScale = voice.formantScale * 0.82,
                        upwardHook = if (isLast && questionEnding) 0.18 else 0.0,
                        amplitudeScale = rng.nextDouble(0.62, 0.82),
                        trillRateHz = rng.nextDouble(19.0, 26.0),
                        trillAmDepth = 0.18,
                        trillFmDepth = 0.025,
                        harmonicRichness = 0.68,
                        breathiness = 1.15,
                        noiseSeed = rng.nextInt()
                    )
                }

                OtterSyllableKind.CHIRP -> {
                    val dur = rng.nextDouble(0.052, 0.094)
                    SyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * rng.nextDouble(0.92, 1.06) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(0.88, 1.05) * excArch * pitchMult,
                        fEnd = voice.baseEndHz * rng.nextDouble(0.90, 1.06) * pitchMult,
                        formantScale = voice.formantScale * rng.nextDouble(0.96, 1.05),
                        upwardHook = if (rng.nextDouble() < 0.35) 0.22 else 0.0,
                        amplitudeScale = rng.nextDouble(0.76, 0.96),
                        trillRateHz = rng.nextDouble(30.0, 38.0),
                        trillAmDepth = 0.08,
                        trillFmDepth = 0.016,
                        harmonicRichness = 1.0,
                        breathiness = 0.95,
                        noiseSeed = rng.nextInt()
                    )
                }

                OtterSyllableKind.CHATTER_TRILL -> {
                    val dur = rng.nextDouble(0.135, 0.235)
                    val baseStart = voice.baseStartHz * 0.78 * pitchMult
                    val basePeak = voice.basePeakHz * 0.76 * excArch * pitchMult
                    SyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = baseStart * rng.nextDouble(0.90, 1.05),
                        fPeak = basePeak * rng.nextDouble(0.94, 1.10),
                        fEnd = baseStart * rng.nextDouble(0.86, 1.06),
                        formantScale = voice.formantScale * 0.94,
                        upwardHook = if (isLast && questionEnding) 0.24 else 0.0,
                        amplitudeScale = rng.nextDouble(0.78, 0.95),
                        trillRateHz = rng.nextDouble(23.0, 33.0),
                        trillAmDepth = rng.nextDouble(0.36, 0.52),
                        trillFmDepth = rng.nextDouble(0.055, 0.095),
                        harmonicRichness = 1.15,
                        breathiness = 1.10,
                        noiseSeed = rng.nextInt()
                    )
                }

                OtterSyllableKind.SQUEAK -> {
                    val dur = rng.nextDouble(0.120, 0.195)
                    val hook = if ((isLast && questionEnding) || rng.nextDouble() < 0.35) {
                        voice.upwardTailBias + rng.nextDouble(0.15, 0.38)
                    } else {
                        voice.upwardTailBias * 0.5
                    }
                    SyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * rng.nextDouble(0.94, 1.08) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(0.96, 1.12) * excArch * pitchMult,
                        fEnd = voice.baseEndHz * rng.nextDouble(0.92, 1.10) * pitchMult,
                        formantScale = voice.formantScale * rng.nextDouble(0.98, 1.06),
                        upwardHook = hook,
                        amplitudeScale = rng.nextDouble(0.86, 1.0),
                        trillRateHz = rng.nextDouble(30.0, 37.0),
                        trillAmDepth = 0.12,
                        trillFmDepth = 0.020,
                        harmonicRichness = 1.02,
                        breathiness = 1.0,
                        noiseSeed = rng.nextInt()
                    )
                }

                OtterSyllableKind.WHISTLE_WHINE -> {
                    val dur = rng.nextDouble(0.165, 0.265)
                    val rising = (isLast && questionEnding) || rng.nextDouble() < 0.52
                    val start = voice.baseStartHz * (if (rising) 1.08 else 1.32) * pitchMult
                    val peak = voice.basePeakHz * rng.nextDouble(1.02, 1.16) * excArch * pitchMult
                    val end = if (rising) {
                        peak * rng.nextDouble(0.94, 1.06)
                    } else {
                        voice.baseEndHz * rng.nextDouble(0.82, 0.96) * pitchMult
                    }
                    SyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = start,
                        fPeak = peak,
                        fEnd = end,
                        formantScale = voice.formantScale * 1.06,
                        upwardHook = if (rising) rng.nextDouble(0.28, 0.52) else 0.0,
                        amplitudeScale = rng.nextDouble(0.80, 0.96),
                        trillRateHz = rng.nextDouble(27.0, 34.0),
                        trillAmDepth = 0.10,
                        trillFmDepth = 0.015,
                        harmonicRichness = 0.55,
                        breathiness = 0.75,
                        noiseSeed = rng.nextInt()
                    )
                }
            }
        }

        private data class SyllableSpec(
            val kind: OtterSyllableKind,
            val durationSec: Double,
            val fStart: Double,
            val fPeak: Double,
            val fEnd: Double,
            val formantScale: Double,
            val upwardHook: Double,
            val amplitudeScale: Double,
            val trillRateHz: Double,
            val trillAmDepth: Double,
            val trillFmDepth: Double,
            val harmonicRichness: Double,
            val breathiness: Double,
            val noiseSeed: Int
        )

        private fun renderSyllable(spec: SyllableSpec): DoubleArray {
            val totalSamples = (spec.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(64)
            val out = DoubleArray(totalSamples)
            val rng = Random(spec.noiseSeed)

            val f1Filter = BiquadFilter()
            val f2Filter = BiquadFilter()
            val f3Filter = BiquadFilter()
            val breathFilter = BiquadFilter()

            val baseF1 = 1620.0 * spec.formantScale
            val baseF2 = 3380.0 * spec.formantScale
            val baseF3 = 5620.0 * spec.formantScale

            f1Filter.setBandPass(baseF1, 3.0)
            f2Filter.setBandPass(baseF2, 3.8)
            f3Filter.setBandPass(baseF3, 4.3)
            breathFilter.setBandPass(2950.0 * spec.formantScale, 1.7)

            var phase = 0.0
            var subPhase = 0.0
            val peakPos = when (spec.kind) {
                OtterSyllableKind.CHIRP -> 0.26
                OtterSyllableKind.WHISTLE_WHINE -> 0.42
                else -> 0.32
            }
            val attackSec = if (spec.kind == OtterSyllableKind.CHIRP) 0.006 else 0.010
            val releaseSec = if (spec.kind == OtterSyllableKind.CHIRP) 0.016 else 0.024
            val nyquistLimit = SAMPLE_RATE * 0.44

            for (n in 0 until totalSamples) {
                val tSec = n.toDouble() / SAMPLE_RATE
                val u = n.toDouble() / (totalSamples - 1).coerceAtLeast(1)

                val archContour = if (u <= peakPos) {
                    val k = u / peakPos
                    val smooth = 0.5 - 0.5 * cos(PI * k)
                    spec.fStart + (spec.fPeak - spec.fStart) * smooth
                } else {
                    val k = (u - peakPos) / (1.0 - peakPos)
                    val smooth = 0.5 - 0.5 * cos(PI * k)
                    val base = spec.fPeak + (spec.fEnd - spec.fPeak) * smooth
                    val hook = if (spec.upwardHook > 0.0 && k > 0.52) {
                        val hk = (k - 0.52) / 0.48
                        spec.upwardHook * 260.0 * hk * hk
                    } else {
                        0.0
                    }
                    base + hook
                }

                val trillRamp = (u / 0.20).coerceAtMost(1.0)
                val trillOsc = sin(2.0 * PI * spec.trillRateHz * tSec)
                val fmMod = 1.0 +
                    (spec.trillFmDepth * trillRamp) * trillOsc +
                    0.004 * sin(2.0 * PI * 114.0 * tSec)
                val f0 = (archContour * fmMod).coerceIn(460.0, 5000.0)

                // Dynamic vowel/mouth articulation across the syllable
                if ((n and 31) == 0) {
                    val mouthOpen = sin(PI * u.coerceIn(0.0, 1.0)).pow(0.68)
                    val trillMouth = 1.0 + 0.06 * spec.trillAmDepth * trillOsc
                    f1Filter.setBandPass(baseF1 * (0.94 + 0.14 * mouthOpen) * trillMouth, 3.0)
                    f2Filter.setBandPass(baseF2 * (0.92 + 0.20 * mouthOpen) * trillMouth, 3.8)
                }

                val rich = spec.harmonicRichness
                var glottal = sin(phase)
                if (2.0 * f0 < nyquistLimit) glottal += (0.78 * rich) * sin(2.0 * phase + 0.35)
                if (3.0 * f0 < nyquistLimit) glottal += (0.42 * rich) * sin(3.0 * phase + 0.72)
                if (4.0 * f0 < nyquistLimit) glottal += (0.21 * rich) * sin(4.0 * phase + 1.10)
                if (5.0 * f0 < nyquistLimit) glottal += (0.10 * rich) * sin(5.0 * phase + 1.48)
                if (6.0 * f0 < nyquistLimit) glottal += (0.05 * rich) * sin(6.0 * phase + 1.85)

                // Subtle vocal-fold subharmonic roughness during chatty trills
                if (spec.kind == OtterSyllableKind.CHATTER_TRILL) {
                    glottal += 0.16 * sin(subPhase)
                }

                val onsetBurst = (1.0 - (tSec / 0.018)).coerceIn(0.0, 1.0)
                val white = rng.nextDouble(-1.0, 1.0)
                val breath = breathFilter.process(white) *
                    spec.breathiness * (0.028 + 0.13 * onsetBurst * onsetBurst)

                val excitation = glottal * 0.50 + breath
                val vocalTract = 0.28 * excitation +
                    0.52 * f1Filter.process(excitation) +
                    0.44 * f2Filter.process(excitation) +
                    0.18 * f3Filter.process(excitation)

                val attackEnv = if (tSec < attackSec) {
                    0.5 - 0.5 * cos(PI * (tSec / attackSec))
                } else {
                    1.0
                }
                val remSec = spec.durationSec - tSec
                val releaseEnv = if (remSec < releaseSec) {
                    0.5 - 0.5 * cos(PI * (remSec / releaseSec).coerceIn(0.0, 1.0))
                } else {
                    1.0
                }
                val bodyArch = sin(PI * u.coerceIn(0.0, 1.0)).pow(0.38)
                val amMod = 1.0 - spec.trillAmDepth * 0.5 * (1.0 - trillOsc) * trillRamp

                out[n] = vocalTract * attackEnv * releaseEnv * bodyArch * amMod * spec.amplitudeScale

                val phaseInc = (2.0 * PI * f0) / SAMPLE_RATE
                phase += phaseInc
                if (phase >= 2.0 * PI) phase -= 2.0 * PI
                subPhase += phaseInc * 0.5
                if (subPhase >= 2.0 * PI) subPhase -= 2.0 * PI
            }
            return out
        }

        private fun finalizeWaveform(
            samples: DoubleArray,
            highPassHz: Double,
            targetPeakRatio: Double
        ): ShortArray {
            val hp = BiquadFilter()
            hp.setHighPass(highPassHz, 0.7071)

            var peak = 1e-6
            for (i in samples.indices) {
                val filtered = hp.process(samples[i])
                val shaped = filtered / (1.0 + 0.35 * abs(filtered))
                samples[i] = shaped
                val a = abs(shaped)
                if (a > peak) peak = a
            }

            val normGain = (targetPeakRatio * Short.MAX_VALUE) / peak
            val out = ShortArray(samples.size)
            for (i in samples.indices) {
                val v = (samples[i] * normGain).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[i] = v.toShort()
            }
            return out
        }

        private fun extractMouthEnvelope(pcm: ShortArray): List<Float> {
            val winSamples = ((ENVELOPE_WINDOW_MS * SAMPLE_RATE) / 1000).coerceAtLeast(1)
            val frames = ArrayList<Float>((pcm.size / winSamples) + 1)
            var idx = 0
            var maxRms = 1e-4f
            while (idx < pcm.size) {
                val end = minOf(idx + winSamples, pcm.size)
                var sumSq = 0.0
                for (i in idx until end) {
                    val v = pcm[i] / 32768.0
                    sumSq += v * v
                }
                val rms = sqrt(sumSq / (end - idx).coerceAtLeast(1)).toFloat()
                if (rms > maxRms) maxRms = rms
                frames.add(rms)
                idx = end
            }
            return frames.map { (it / maxRms).coerceIn(0f, 1f) }
        }
    }

    private class BiquadFilter {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0
        private var z1 = 0.0
        private var z2 = 0.0

        fun setBandPass(centerHz: Double, q: Double) {
            val fc = centerHz.coerceIn(150.0, SAMPLE_RATE * 0.43)
            val safeQ = q.coerceAtLeast(0.5)
            val w0 = 2.0 * PI * fc / SAMPLE_RATE
            val alpha = sin(w0) / (2.0 * safeQ)
            val cosW0 = cos(w0)
            val invA0 = 1.0 / (1.0 + alpha)
            b0 = alpha * invA0
            b1 = 0.0
            b2 = -alpha * invA0
            a1 = (-2.0 * cosW0) * invA0
            a2 = (1.0 - alpha) * invA0
        }

        fun setHighPass(cutoffHz: Double, q: Double) {
            val fc = cutoffHz.coerceIn(80.0, SAMPLE_RATE * 0.43)
            val safeQ = q.coerceAtLeast(0.5)
            val w0 = 2.0 * PI * fc / SAMPLE_RATE
            val alpha = sin(w0) / (2.0 * safeQ)
            val cosW0 = cos(w0)
            val halfOnePlusCos = 0.5 * (1.0 + cosW0)
            val invA0 = 1.0 / (1.0 + alpha)
            b0 = halfOnePlusCos * invA0
            b1 = -(1.0 + cosW0) * invA0
            b2 = halfOnePlusCos * invA0
            a1 = (-2.0 * cosW0) * invA0
            a2 = (1.0 - alpha) * invA0
        }

        fun process(x: Double): Double {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }
    }

    private val tapCounter = AtomicInteger(0)
    private val trackLock = Any()
    private var activeJob: Job? = null
    private var activeTrack: AudioTrack? = null

    fun playChirp(voice: OtterVoice): Long {
        val count = tapCounter.getAndIncrement()
        val jitter = Random.nextDouble(0.965, 1.035)
        val pcm = synthesizeChirpPcm(
            voice = voice,
            variationIndex = count,
            pitchJitter = jitter
        )
        val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
        playPcmAsync(pcm, durationMs, onEnvelopeLevel = null, onFinished = null)
        return durationMs
    }

    /**
     * Synthesizes and plays a multi-syllable conversational otter reply, streaming real-time
     * mouth/energy envelope updates (~33 fps) and invoking [onFinished] when playback completes.
     */
    fun playConversationReply(
        params: OtterSynthParams,
        cue: UserSpeechCue,
        onEnvelopeLevel: ((Float) -> Unit)? = null,
        onFinished: (() -> Unit)? = null
    ): SynthesizedOtterUtterance {
        val utterance = synthesizeConversationUtterance(params = params, cue = cue)
        playPcmAsync(
            pcm = utterance.pcm,
            durationMs = utterance.durationMs,
            envelopeFrames = utterance.envelopeFrames,
            onEnvelopeLevel = onEnvelopeLevel,
            onFinished = onFinished
        )
        return utterance
    }

    private fun playPcmAsync(
        pcm: ShortArray,
        durationMs: Long,
        envelopeFrames: List<Float> = emptyList(),
        onEnvelopeLevel: ((Float) -> Unit)?,
        onFinished: (() -> Unit)?
    ) {
        stopCurrentTrack()

        activeJob = scope.launch(Dispatchers.IO) {
            val paddedSamples = pcm.size + TAIL_PAD_SAMPLES
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) {
                onEnvelopeLevel?.invoke(0f)
                onFinished?.invoke()
                return@launch
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBufBytes, minOf(paddedSamples * 2, SAMPLE_RATE * 2)))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                onEnvelopeLevel?.invoke(0f)
                onFinished?.invoke()
                return@launch
            }

            synchronized(trackLock) {
                activeTrack = track
            }

            var completedNormally = false
            try {
                val writeBuffer = ShortArray(paddedSamples)
                pcm.copyInto(writeBuffer, destinationOffset = 0)
                track.play()

                // Launch synchronized real-time mouth envelope ticker aligned to actual speaker output
                val envelopeJob = if (onEnvelopeLevel != null && envelopeFrames.isNotEmpty()) {
                    launch {
                        val playStartMs = System.currentTimeMillis()
                        while (true) {
                            val headSamples = try {
                                track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
                            } catch (_: Exception) {
                                ((System.currentTimeMillis() - playStartMs) * SAMPLE_RATE) / 1000L
                            }
                            if (headSamples >= pcm.size) break
                            val frameIdx = ((headSamples * 1000L) / (SAMPLE_RATE * ENVELOPE_WINDOW_MS))
                                .toInt()
                                .coerceIn(0, envelopeFrames.lastIndex)
                            onEnvelopeLevel.invoke(envelopeFrames[frameIdx])
                            delay(ENVELOPE_WINDOW_MS.toLong())
                        }
                    }
                } else {
                    null
                }

                val writeStartMs = System.currentTimeMillis()
                val chunkSamples = (SAMPLE_RATE * ENVELOPE_WINDOW_MS) / 1000
                var offset = 0
                while (offset < writeBuffer.size) {
                    val toWrite = minOf(chunkSamples * 2, writeBuffer.size - offset)
                    val written = track.write(writeBuffer, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                }

                // Wait for remaining buffered samples inside AudioTrack HAL to finish playing out
                val elapsedMs = System.currentTimeMillis() - writeStartMs
                val remainingMs = (durationMs + 65L - elapsedMs).coerceAtLeast(45L)
                delay(remainingMs)
                envelopeJob?.cancel()
                completedNormally = true
            } catch (_: Exception) {
            } finally {
                onEnvelopeLevel?.invoke(0f)
                synchronized(trackLock) {
                    if (activeTrack === track) {
                        activeTrack = null
                    }
                }
                releaseTrackSafely(track)
                if (completedNormally) {
                    onFinished?.invoke()
                }
            }
        }
    }

    fun stop() {
        stopCurrentTrack()
    }

    private fun stopCurrentTrack() {
        activeJob?.cancel()
        activeJob = null
        val prev = synchronized(trackLock) {
            val t = activeTrack
            activeTrack = null
            t
        }
        if (prev != null) {
            releaseTrackSafely(prev)
        }
    }

    private fun releaseTrackSafely(track: AudioTrack) {
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
                track.stop()
            }
        } catch (_: Exception) {
        }
        try {
            track.release()
        } catch (_: Exception) {
        }
    }
}
