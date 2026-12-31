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
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Character voice profiles calibrated directly to acoustic spectrogram measurements of a real
 * domestic silver-torbie cat meow (~0.98 s plaintive human-directed meow: lower-register onset
 * F0 ~312-322 Hz stepping across a brief nonlinear laryngeal register break to ~374-385 Hz while
 * pharyngeal-oral F1 sweeps 1875 -> 1505 -> 1118 -> 758 -> 382 Hz and F2 sweeps 2815 -> 2520 ->
 * 2235 -> 1140 Hz).
 */
enum class CatVoice(
    val baseStartHz: Double,
    val basePeakHz: Double,
    val baseEndHz: Double,
    val formantScale: Double,
    val upwardTailBias: Double,
    val naturalPurriness: Double,
    val naturalRaspiness: Double
) {
    MY_CAT(
        baseStartHz = 316.0,
        basePeakHz = 382.0,
        baseEndHz = 338.0,
        formantScale = 1.00,
        upwardTailBias = 0.22,
        naturalPurriness = 0.54,
        naturalRaspiness = 0.62
    ),
    ORANGE_TABBY(
        baseStartHz = 328.0,
        basePeakHz = 402.0,
        baseEndHz = 348.0,
        formantScale = 1.02,
        upwardTailBias = 0.24,
        naturalPurriness = 0.42,
        naturalRaspiness = 0.50
    ),
    TUXEDO(
        baseStartHz = 282.0,
        basePeakHz = 348.0,
        baseEndHz = 296.0,
        formantScale = 0.92,
        upwardTailBias = 0.15,
        naturalPurriness = 0.50,
        naturalRaspiness = 0.54
    ),
    CALICO(
        baseStartHz = 358.0,
        basePeakHz = 444.0,
        baseEndHz = 394.0,
        formantScale = 1.07,
        upwardTailBias = 0.40,
        naturalPurriness = 0.45,
        naturalRaspiness = 0.46
    ),
    KITTEN(
        baseStartHz = 555.0,
        basePeakHz = 725.0,
        baseEndHz = 595.0,
        formantScale = 1.29,
        upwardTailBias = 0.48,
        naturalPurriness = 0.28,
        naturalRaspiness = 0.38
    )
}

/**
 * Conversational vocalization primitives observed in human-directed domestic cat speech.
 */
enum class CatSyllableKind {
    MEOW,
    MRROW,
    TRILL_CHIRRUP,
    MEW,
    PURR_MURMUR,
    CHATTER
}

/**
 * User-tunable synthesizer parameters for interactive "Talk to a Cat" mode.
 */
data class CatSynthParams(
    val voice: CatVoice = CatVoice.MY_CAT,
    val pitchScale: Float = 1.0f,
    val chattiness: Float = 0.44f,
    val excitement: Float = 0.54f,
    val purriness: Float = 0.42f,
    val mirrorUserProsody: Boolean = true
)

/**
 * Generated cat utterance with 16-bit mono PCM audio (44.1 kHz), duration,
 * syllable breakdown, and 30ms mouth-opening envelope frames.
 */
data class SynthesizedCatUtterance(
    val pcm: ShortArray,
    val durationMs: Long,
    val syllables: List<CatSyllableKind>,
    val envelopeFrames: List<Float>
)

/**
 * Ground-truth calibrated bioacoustic physical vocalizer for domestic cat (Felis catus) calls.
 *
 * Key physiological mechanisms modeled from high-resolution real cat meow spectrograms:
 * 1. Two-register feline cricothyroid F0 trajectory (~316 Hz onset cry stepping through a brief
 *    nonlinear vocal-fold bifurcation zone up to ~382 Hz upper-register plaintive glide, then
 *    relaxing on subglottal release) so dense harmonics (spaced every ~315-385 Hz) populate the
 *    1.1-2.9 kHz feline vocal-tract band and light up sequentially (H5 -> H6 -> H4 -> H3 -> H2 -> H1).
 * 2. Nonlinear vocal-fold bifurcation & formant-coupled glottal aspiration: transient subharmonic
 *    period-doubling (F0/2) and period-tripling (F0/3) plus pulsed open-glottis jet turbulence
 *    injected directly into the moving F1/F2 vocal-tract resonators during jaw-opening surges and
 *    register shifts, reproducing the organic raspy voice break of real domestic cats.
 * 3. Ground-truth feline formant trajectory (F1 opening 420 -> 1590 -> 1875 Hz, then gliding
 *    1875 -> 1505 -> 1118 -> 755 -> 385 Hz; F2 opening 1320 -> 2510 -> 2815 Hz, then gliding
 *    2815 -> 2520 -> 2235 -> 1140 Hz; F3 ~2.85-3.38 kHz with natural rolloff above 3.4 kHz and
 *    zero artificial metallic comb delays).
 * 4. Jaw-aperture-coupled small-muzzle acoustic radiation: dynamic baffle high-pass (280 + 620*lip Hz)
 *    suppresses H1/H2 by ~18-26 dB while the mouth is wide open, then naturally decays overall
 *    radiated SPL by ~10-12 dB as the jaw closes ("-ooow") so the tail is gentle and plaintive
 *    rather than booming.
 */
class CatSoundSynthesizer(
    private val scope: CoroutineScope
) {
    companion object {
        const val SAMPLE_RATE = 44100
        private const val INTERNAL_RATE = 88200.0
        private const val TAIL_PAD_SAMPLES = 882
        private const val ENVELOPE_WINDOW_MS = 30

        /**
         * Pure PCM16 synthesis of an expressive single-syllable cat greeting call ("mrrow" / "咕喵")
         * when selecting or tapping a cat persona.
         */
        fun synthesizeGreetingCallPcm(
            voice: CatVoice = CatVoice.ORANGE_TABBY,
            variationIndex: Int = 0,
            pitchJitter: Double = 1.0
        ): ShortArray {
            val safeJitter = pitchJitter.coerceIn(0.94, 1.06)
            val rng = Random(4099 + variationIndex * 97)
            val questionEnding = when (voice) {
                CatVoice.MY_CAT -> variationIndex.mod(4) == 3
                else -> variationIndex.mod(3) == 2
            }
            val purrLevel = (voice.naturalPurriness + 0.12).coerceIn(0.35, 0.85)
            val spec = buildSyllableSpec(
                kind = CatSyllableKind.MRROW,
                voice = voice,
                pitchMult = safeJitter,
                excitement = 0.54,
                purriness = purrLevel,
                questionEnding = questionEnding,
                rng = rng,
                durationScale = 1.0
            )
            val wave = renderSyllable(spec)
            return finalizeWaveform(wave, targetPeakRatio = 0.84)
        }

        /**
         * Synthesizes an expressive single-syllable cat conversational reply ("mrrow" / "咕喵")
         * reacting to [cue]. Strictly restricted to 1 syllable for authentic domestic cat realism.
         */
        fun synthesizeConversationUtterance(
            params: CatSynthParams,
            cue: UserSpeechCue = UserSpeechCue(),
            seed: Int = Random.nextInt()
        ): SynthesizedCatUtterance {
            val rng = Random(seed)
            val voice = params.voice
            val pitchScale = params.pitchScale.coerceIn(0.75f, 1.35f).toDouble()
            val meowLengthPref = params.chattiness.coerceIn(0.12f, 1.0f).toDouble()
            val rawExcitement = params.excitement.coerceIn(0.10f, 1.0f).toDouble()
            val purriness = params.purriness.coerceIn(0.0f, 1.0f).toDouble()

            val effectiveExcitement = if (params.mirrorUserProsody) {
                (0.62 * rawExcitement + 0.38 * cue.energyNormalized.coerceIn(0.15f, 1.0f))
                    .coerceIn(0.12, 1.0)
            } else {
                rawExcitement
            }

            val questionEnding = (params.mirrorUserProsody && cue.risingIntonation && rng.nextDouble() < 0.72) ||
                rng.nextDouble() < (0.18 + 0.30 * voice.upwardTailBias)

            val cueStretch = if (params.mirrorUserProsody) {
                ((cue.durationMs - 600L).coerceIn(-250L, 1800L) / 1800.0) * 0.16
            } else {
                0.0
            }
            val drawlScale = (0.76 + 0.42 * meowLengthPref + cueStretch).coerceIn(0.72, 1.28)

            val singleKind = CatSyllableKind.MRROW
            val phraseLift = 1.0 + (if (questionEnding) 0.032 else 0.0)
            val pitchMult = rng.nextDouble(0.965, 1.035) * pitchScale * phraseLift

            val spec = buildSyllableSpec(
                kind = singleKind,
                voice = voice,
                pitchMult = pitchMult,
                excitement = effectiveExcitement,
                purriness = purriness,
                questionEnding = questionEnding,
                rng = rng,
                durationScale = drawlScale
            )
            val fullWave = renderSyllable(spec)

            val pcm = finalizeWaveform(fullWave, targetPeakRatio = 0.85)
            val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
            val envelope = extractMouthEnvelope(pcm)

            return SynthesizedCatUtterance(
                pcm = pcm,
                durationMs = durationMs,
                syllables = listOf(singleKind),
                envelopeFrames = envelope
            )
        }

        private fun buildSyllableSpec(
            kind: CatSyllableKind,
            voice: CatVoice,
            pitchMult: Double,
            excitement: Double,
            purriness: Double,
            questionEnding: Boolean,
            rng: Random,
            durationScale: Double = 1.0
        ): CatSyllableSpec {
            val excPitch = 0.96 + 0.10 * excitement
            val baseOq = (0.41 - 0.06 * excitement).coerceIn(0.34, 0.46)
            val rasp = (voice.naturalRaspiness * (0.82 + 0.34 * excitement)).coerceIn(0.22, 0.95)

            return when (kind) {
                CatSyllableKind.MEOW -> {
                    val dur = when (voice) {
                        CatVoice.KITTEN -> rng.nextDouble(0.46, 0.62)
                        CatVoice.MY_CAT -> rng.nextDouble(0.84, 1.02) * (1.04 - 0.08 * excitement)
                        else -> rng.nextDouble(0.74, 0.96) * (1.04 - 0.10 * excitement)
                    } * durationScale
                    val endMult = if (questionEnding) {
                        rng.nextDouble(1.06, 1.16)
                    } else {
                        rng.nextDouble(0.95, 1.03)
                    }
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * rng.nextDouble(0.96, 1.04) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(0.97, 1.04) * excPitch * pitchMult,
                        fEnd = (if (questionEnding) voice.basePeakHz else voice.baseEndHz) * endMult * pitchMult,
                        formantScale = voice.formantScale * rng.nextDouble(0.98, 1.02),
                        openQuotient = baseOq,
                        raspiness = rasp,
                        hasNasalOnset = rng.nextDouble() < 0.88,
                        questionEnding = questionEnding,
                        trillRateHz = 28.5,
                        trillDepth = 0.0,
                        effort = excitement,
                        amplitudeScale = rng.nextDouble(0.92, 1.0),
                        noiseSeed = rng.nextInt()
                    )
                }

                CatSyllableKind.MRROW -> {
                    val baseDur = when (voice) {
                        CatVoice.KITTEN -> rng.nextDouble(0.48, 0.58)
                        CatVoice.MY_CAT -> rng.nextDouble(0.80, 0.94)
                        else -> rng.nextDouble(0.74, 0.90)
                    } * (1.03 - 0.06 * excitement)
                    val minDur = if (voice == CatVoice.KITTEN) 0.36 else 0.52
                    val maxDur = if (voice == CatVoice.KITTEN) 0.76 else 1.16
                    val dur = (baseDur * durationScale).coerceIn(minDur, maxDur)
                    val endMult = if (questionEnding) rng.nextDouble(1.05, 1.15) else rng.nextDouble(0.94, 1.02)
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * rng.nextDouble(0.92, 1.00) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(0.97, 1.05) * excPitch * pitchMult,
                        fEnd = (if (questionEnding) voice.basePeakHz else voice.baseEndHz) * endMult * pitchMult,
                        formantScale = voice.formantScale * rng.nextDouble(0.98, 1.02),
                        openQuotient = baseOq,
                        raspiness = rasp,
                        hasNasalOnset = true,
                        questionEnding = questionEnding,
                        trillRateHz = rng.nextDouble(27.5, 31.5),
                        trillDepth = (0.68 + 0.27 * purriness).coerceIn(0.62, 0.96),
                        effort = excitement,
                        amplitudeScale = rng.nextDouble(0.90, 1.0),
                        noiseSeed = rng.nextInt()
                    )
                }

                CatSyllableKind.TRILL_CHIRRUP -> {
                    val dur = rng.nextDouble(0.21, 0.30)
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * rng.nextDouble(0.90, 0.98) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(1.00, 1.10) * excPitch * pitchMult,
                        fEnd = voice.basePeakHz * rng.nextDouble(1.08, 1.20) * excPitch * pitchMult,
                        formantScale = voice.formantScale * rng.nextDouble(0.98, 1.03),
                        openQuotient = (baseOq + 0.03).coerceAtMost(0.48),
                        raspiness = rasp * 0.65,
                        hasNasalOnset = true,
                        questionEnding = true,
                        trillRateHz = rng.nextDouble(28.5, 33.0),
                        trillDepth = (0.80 + 0.15 * purriness).coerceAtMost(0.96),
                        effort = excitement,
                        amplitudeScale = rng.nextDouble(0.84, 0.96),
                        noiseSeed = rng.nextInt()
                    )
                }

                CatSyllableKind.MEW -> {
                    val dur = rng.nextDouble(0.28, 0.42)
                    val endMult = if (questionEnding) rng.nextDouble(1.05, 1.16) else rng.nextDouble(0.92, 1.02)
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.basePeakHz * rng.nextDouble(0.92, 1.00) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(1.04, 1.12) * excPitch * pitchMult,
                        fEnd = (if (questionEnding) voice.basePeakHz else voice.baseEndHz) * endMult * pitchMult,
                        formantScale = (voice.formantScale * 1.03).coerceAtMost(1.33),
                        openQuotient = (baseOq - 0.02).coerceAtLeast(0.34),
                        raspiness = rasp * 0.72,
                        hasNasalOnset = rng.nextDouble() < 0.75,
                        questionEnding = questionEnding,
                        trillRateHz = 29.0,
                        trillDepth = 0.0,
                        effort = (excitement + 0.10).coerceAtMost(1.0),
                        amplitudeScale = rng.nextDouble(0.88, 0.98),
                        noiseSeed = rng.nextInt()
                    )
                }

                CatSyllableKind.PURR_MURMUR -> {
                    val dur = rng.nextDouble(0.46, 0.62)
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.baseStartHz * 0.94 * pitchMult,
                        fPeak = voice.basePeakHz * 0.98 * pitchMult,
                        fEnd = voice.baseEndHz * 0.96 * pitchMult,
                        formantScale = voice.formantScale,
                        openQuotient = 0.44,
                        raspiness = rasp * 0.55,
                        hasNasalOnset = true,
                        questionEnding = false,
                        trillRateHz = rng.nextDouble(24.8, 27.0),
                        trillDepth = 0.88,
                        effort = 0.42,
                        amplitudeScale = rng.nextDouble(0.80, 0.92),
                        noiseSeed = rng.nextInt()
                    )
                }

                CatSyllableKind.CHATTER -> {
                    val dur = rng.nextDouble(0.058, 0.086)
                    CatSyllableSpec(
                        kind = kind,
                        durationSec = dur,
                        fStart = voice.basePeakHz * rng.nextDouble(0.95, 1.04) * pitchMult,
                        fPeak = voice.basePeakHz * rng.nextDouble(1.04, 1.14) * excPitch * pitchMult,
                        fEnd = voice.baseStartHz * rng.nextDouble(0.96, 1.04) * pitchMult,
                        formantScale = voice.formantScale * 1.02,
                        openQuotient = 0.35,
                        raspiness = rasp * 0.90,
                        hasNasalOnset = false,
                        questionEnding = false,
                        trillRateHz = 30.0,
                        trillDepth = 0.0,
                        effort = 0.85,
                        amplitudeScale = rng.nextDouble(0.82, 0.96),
                        noiseSeed = rng.nextInt()
                    )
                }
            }
        }

        private data class CatSyllableSpec(
            val kind: CatSyllableKind,
            val durationSec: Double,
            val fStart: Double,
            val fPeak: Double,
            val fEnd: Double,
            val formantScale: Double,
            val openQuotient: Double,
            val raspiness: Double,
            val hasNasalOnset: Boolean,
            val questionEnding: Boolean,
            val trillRateHz: Double,
            val trillDepth: Double,
            val effort: Double,
            val amplitudeScale: Double,
            val noiseSeed: Int
        )

        private fun smoothStep(a: Double, b: Double, t: Double): Double {
            val c = t.coerceIn(0.0, 1.0)
            val s = 0.5 - 0.5 * cos(PI * c)
            return a + (b - a) * s
        }

        private data class TractTargets(
            val f1: Double,
            val q1: Double,
            val g1: Double,
            val f2: Double,
            val q2: Double,
            val g2: Double,
            val f3: Double,
            val g3: Double,
            val lipOpen: Double
        )

        /**
         * Ground-truth feline formant trajectory calibrated directly to real silver-torbie video:
         * [m] closed-lip nasal onset (F1 ~410-580 Hz, F2 ~1260-1560 Hz) ->
         * rapid jaw crack -> wide-open pharyngeal cry (F1: 1590 -> 1875 Hz, F2: 2510 -> 2815 Hz) ->
         * upper-register plaintive downward harmonic glide (F1: 1875 -> 1505 -> 1118 -> 755 -> 385 Hz,
         * F2: 2815 -> 2520 -> 2235 -> 1140 Hz) -> gentle low-pressure release.
         */
        private fun computeTractTargets(
            spec: CatSyllableSpec,
            u: Double
        ): TractTargets {
            val s = spec.formantScale
            return when (spec.kind) {
                CatSyllableKind.MEOW -> {
                    val mEnd = if (spec.hasNasalOnset) 0.068 else 0.015
                    val crackEnd = mEnd + 0.045
                    when {
                        u < mEnd -> {
                            // Closed-mouth [m] murmur before lips part
                            val k = u / mEnd.coerceAtLeast(1e-4)
                            TractTargets(
                                f1 = smoothStep(410.0, 560.0, k) * s,
                                q1 = 5.0,
                                g1 = smoothStep(0.72, 0.84, k),
                                f2 = smoothStep(1240.0, 1520.0, k) * s,
                                q2 = 5.5,
                                g2 = smoothStep(0.14, 0.22, k),
                                f3 = 2680.0 * s,
                                g3 = 0.03,
                                lipOpen = smoothStep(0.05, 0.20, k)
                            )
                        }
                        u < crackEnd -> {
                            // Rapid jaw-opening crack ("-ea!")
                            val k = (u - mEnd) / (crackEnd - mEnd).coerceAtLeast(1e-4)
                            TractTargets(
                                f1 = smoothStep(560.0, 1600.0, k) * s,
                                q1 = smoothStep(5.5, 12.0, k),
                                g1 = smoothStep(0.84, 1.04, k),
                                f2 = smoothStep(1520.0, 2520.0, k) * s,
                                q2 = smoothStep(6.0, 9.6, k),
                                g2 = smoothStep(0.26, 0.92, k),
                                f3 = smoothStep(2680.0, 3180.0, k) * s,
                                g3 = smoothStep(0.04, 0.24, k),
                                lipOpen = smoothStep(0.20, 0.94, k)
                            )
                        }
                        u < 0.27 -> {
                            // Wide-open pharyngeal cry peak (H5=1590 -> H6=1875 Hz dominant, F2=2520..2815 Hz at ~-6 dB)
                            val k = (u - crackEnd) / (0.27 - crackEnd).coerceAtLeast(1e-4)
                            TractTargets(
                                f1 = smoothStep(1600.0, 1875.0, k) * s,
                                q1 = 12.4,
                                g1 = 1.05,
                                f2 = smoothStep(2520.0, 2815.0, k) * s,
                                q2 = 9.4,
                                g2 = 0.98,
                                f3 = smoothStep(3180.0, 3380.0, k) * s,
                                g3 = 0.25,
                                lipOpen = smoothStep(0.94, 1.00, k)
                            )
                        }
                        u < 0.45 -> {
                            // Register shift & plaintive upper-register open "aaa-ao" (H4 ~ 1505 Hz)
                            val k = (u - 0.27) / 0.18
                            TractTargets(
                                f1 = smoothStep(1875.0, 1505.0, k) * s,
                                q1 = 12.0,
                                g1 = 1.02,
                                f2 = smoothStep(2815.0, 2520.0, k) * s,
                                q2 = 9.4,
                                g2 = smoothStep(0.98, 0.72, k),
                                f3 = smoothStep(3380.0, 3120.0, k) * s,
                                g3 = 0.20,
                                lipOpen = smoothStep(1.00, 0.84, k)
                            )
                        }
                        u < 0.60 -> {
                            // Mid-closing plaintive "-ooo-" (reaches H3 ~ 1118 Hz by u=0.58 with lip-rounded F2 drop)
                            val k = (u - 0.45) / 0.15
                            TractTargets(
                                f1 = smoothStep(1505.0, 1118.0, k) * s,
                                q1 = 11.8,
                                g1 = 1.04,
                                f2 = smoothStep(2520.0, 2235.0, k) * s,
                                q2 = 8.8,
                                g2 = smoothStep(0.72, 0.26, k),
                                f3 = 3010.0 * s,
                                g3 = 0.08,
                                lipOpen = smoothStep(0.84, 0.48, k)
                            )
                        }
                        else -> {
                            // Jaw & lip closure "-ooow" (H2 ~ 758 Hz -> H1 ~ 380 Hz)
                            val k = (u - 0.60) / 0.40
                            TractTargets(
                                f1 = smoothStep(1118.0, 395.0, k) * s,
                                q1 = smoothStep(11.2, 6.2, k),
                                g1 = 0.96,
                                f2 = smoothStep(2235.0, 1140.0, k) * s,
                                q2 = 7.6,
                                g2 = smoothStep(0.26, 0.16, k),
                                f3 = 2820.0 * s,
                                g3 = 0.03,
                                lipOpen = smoothStep(0.48, 0.15, k)
                            )
                        }
                    }
                }

                CatSyllableKind.MRROW -> {
                    when {
                        u < 0.26 -> {
                            // Rolled closed-to-parting "mrrr-" laryngeal trill
                            val k = u / 0.26
                            TractTargets(
                                f1 = smoothStep(440.0, 760.0, k) * s,
                                q1 = smoothStep(5.5, 8.5, k),
                                g1 = smoothStep(0.75, 0.92, k),
                                f2 = smoothStep(1360.0, 2120.0, k) * s,
                                q2 = 7.5,
                                g2 = smoothStep(0.22, 0.58, k),
                                f3 = 2920.0 * s,
                                g3 = 0.10,
                                lipOpen = smoothStep(0.08, 0.42, k)
                            )
                        }
                        u < 0.44 -> {
                            val k = (u - 0.26) / 0.18
                            TractTargets(
                                f1 = smoothStep(760.0, 1840.0, k) * s,
                                q1 = 12.0,
                                g1 = 1.04,
                                f2 = smoothStep(2120.0, 2780.0, k) * s,
                                q2 = 9.5,
                                g2 = 0.94,
                                f3 = 3340.0 * s,
                                g3 = 0.22,
                                lipOpen = smoothStep(0.42, 1.00, k)
                            )
                        }
                        u < 0.68 -> {
                            val k = (u - 0.44) / 0.24
                            TractTargets(
                                f1 = smoothStep(1840.0, 1140.0, k) * s,
                                q1 = 11.6,
                                g1 = 1.00,
                                f2 = smoothStep(2780.0, 2240.0, k) * s,
                                q2 = 9.2,
                                g2 = smoothStep(0.92, 0.48, k),
                                f3 = 3080.0 * s,
                                g3 = 0.14,
                                lipOpen = smoothStep(1.00, 0.50, k)
                            )
                        }
                        else -> {
                            val k = (u - 0.68) / 0.32
                            TractTargets(
                                f1 = smoothStep(1140.0, 410.0, k) * s,
                                q1 = smoothStep(10.5, 6.4, k),
                                g1 = 0.94,
                                f2 = smoothStep(2240.0, 1160.0, k) * s,
                                q2 = 7.8,
                                g2 = smoothStep(0.48, 0.24, k),
                                f3 = 2820.0 * s,
                                g3 = 0.04,
                                lipOpen = smoothStep(0.50, 0.16, k)
                            )
                        }
                    }
                }

                CatSyllableKind.TRILL_CHIRRUP -> {
                    // Closed-mouth "mrrrp?" popping open into bright "-up!" at the tail
                    val openTail = ((u - 0.46) / 0.54).coerceIn(0.0, 1.0)
                    TractTargets(
                        f1 = smoothStep(470.0, 1580.0, openTail) * s,
                        q1 = smoothStep(5.8, 11.5, openTail),
                        g1 = smoothStep(0.76, 1.02, openTail),
                        f2 = smoothStep(1420.0, 2660.0, openTail) * s,
                        q2 = smoothStep(6.5, 9.5, openTail),
                        g2 = smoothStep(0.24, 0.88, openTail),
                        f3 = smoothStep(2780.0, 3260.0, openTail) * s,
                        g3 = smoothStep(0.05, 0.20, openTail),
                        lipOpen = smoothStep(0.10, 0.88, openTail)
                    )
                }

                CatSyllableKind.MEW -> {
                    val mEnd = if (spec.hasNasalOnset) 0.09 else 0.0
                    when {
                        u < mEnd -> {
                            val k = u / mEnd.coerceAtLeast(1e-4)
                            TractTargets(
                                f1 = smoothStep(460.0, 1480.0, k) * s,
                                q1 = smoothStep(5.5, 11.5, k),
                                g1 = smoothStep(0.76, 1.02, k),
                                f2 = smoothStep(1440.0, 2680.0, k) * s,
                                q2 = 9.2,
                                g2 = smoothStep(0.26, 0.90, k),
                                f3 = 3280.0 * s,
                                g3 = 0.20,
                                lipOpen = smoothStep(0.08, 0.90, k)
                            )
                        }
                        u < 0.60 -> {
                            val k = (u - mEnd) / (0.60 - mEnd).coerceAtLeast(1e-4)
                            TractTargets(
                                f1 = smoothStep(1680.0, 1380.0, k) * s,
                                q1 = 12.0,
                                g1 = 1.04,
                                f2 = smoothStep(2780.0, 2460.0, k) * s,
                                q2 = 9.5,
                                g2 = 0.94,
                                f3 = 3340.0 * s,
                                g3 = 0.22,
                                lipOpen = 0.96
                            )
                        }
                        else -> {
                            val k = (u - 0.60) / 0.40
                            TractTargets(
                                f1 = smoothStep(1380.0, 480.0, k) * s,
                                q1 = smoothStep(11.0, 6.8, k),
                                g1 = 0.94,
                                f2 = smoothStep(2460.0, 1280.0, k) * s,
                                q2 = 8.2,
                                g2 = smoothStep(0.84, 0.26, k),
                                f3 = 2920.0 * s,
                                g3 = 0.06,
                                lipOpen = smoothStep(0.96, 0.20, k)
                            )
                        }
                    }
                }

                CatSyllableKind.PURR_MURMUR -> {
                    if (u < 0.44) {
                        TractTargets(
                            f1 = 460.0 * s,
                            q1 = 5.5,
                            g1 = 0.74,
                            f2 = 1420.0 * s,
                            q2 = 6.5,
                            g2 = 0.24,
                            f3 = 2780.0 * s,
                            g3 = 0.05,
                            lipOpen = 0.08
                        )
                    } else {
                        val k = (u - 0.44) / 0.56
                        val arch = sin(PI * k)
                        TractTargets(
                            f1 = (480.0 + 1120.0 * arch) * s,
                            q1 = 6.5 + 5.0 * arch,
                            g1 = 0.78 + 0.24 * arch,
                            f2 = (1440.0 + 1180.0 * arch) * s,
                            q2 = 7.0 + 4.2 * arch,
                            g2 = 0.24 + 0.36 * arch,
                            f3 = (2800.0 + 440.0 * arch) * s,
                            g3 = 0.06 + 0.10 * arch,
                            lipOpen = 0.10 + 0.78 * arch
                        )
                    }
                }

                CatSyllableKind.CHATTER -> {
                    TractTargets(
                        f1 = smoothStep(1760.0, 1180.0, u) * s,
                        q1 = 11.5,
                        g1 = 1.02,
                        f2 = smoothStep(2740.0, 2320.0, u) * s,
                        q2 = 11.0,
                        g2 = 0.60,
                        f3 = 3280.0 * s,
                        g3 = 0.18,
                        lipOpen = 0.94
                    )
                }
            }
        }

        /**
         * Ground-truth two-register feline cricothyroid pitch (F0) contour:
         * Real adult domestic cat meows begin in a raspy-open lower register (~312-328 Hz),
         * step rapidly across a nonlinear laryngeal register shift (~u = 0.25..0.38) up into the
         * plaintive upper register (~375-410 Hz), hold or gently descend across jaw closure, and
         * relax at subglottal release (or hook upward on inquisitive calls).
         */
        private fun computeF0Contour(spec: CatSyllableSpec, u: Double): Double {
            return when (spec.kind) {
                CatSyllableKind.MEOW -> {
                    when {
                        u < 0.25 -> {
                            // Lower-register open pharyngeal cry (slight jaw-stretch pitch dip)
                            val k = u / 0.25
                            smoothStep(spec.fStart, spec.fStart * 0.975, k)
                        }
                        u < 0.38 -> {
                            // Cricothyroid register step up into plaintive upper register
                            val k = (u - 0.25) / 0.13
                            smoothStep(spec.fStart * 0.975, spec.fPeak, k)
                        }
                        u < 0.80 -> {
                            val k = (u - 0.38) / 0.42
                            if (spec.questionEnding) {
                                val dip = spec.fPeak * (1.0 - 0.03 * sin(PI * (k / 0.45).coerceAtMost(1.0)))
                                if (k < 0.35) dip else smoothStep(spec.fPeak * 0.98, spec.fEnd, (k - 0.35) / 0.65)
                            } else {
                                // Plaintive upper-register sustain gently drifting ~3% downward
                                smoothStep(spec.fPeak, spec.fPeak * 0.965, k)
                            }
                        }
                        else -> {
                            val k = (u - 0.80) / 0.20
                            if (spec.questionEnding) {
                                smoothStep(spec.fEnd * 0.99, spec.fEnd * 1.03, k)
                            } else {
                                // Subglottal pressure release back toward fEnd
                                smoothStep(spec.fPeak * 0.965, spec.fEnd, k)
                            }
                        }
                    }
                }

                CatSyllableKind.MRROW -> {
                    when {
                        u < 0.28 -> smoothStep(spec.fStart, spec.fStart * 1.04, u / 0.28)
                        u < 0.42 -> smoothStep(spec.fStart * 1.04, spec.fPeak, (u - 0.28) / 0.14)
                        u < 0.78 -> smoothStep(spec.fPeak, spec.fPeak * 0.96, (u - 0.42) / 0.36)
                        else -> smoothStep(spec.fPeak * 0.96, spec.fEnd, (u - 0.78) / 0.22)
                    }
                }

                CatSyllableKind.TRILL_CHIRRUP -> {
                    val curved = u.pow(0.82)
                    spec.fStart + (spec.fEnd - spec.fStart) * curved
                }

                CatSyllableKind.MEW -> {
                    when {
                        u < 0.20 -> smoothStep(spec.fStart, spec.fPeak, u / 0.20)
                        u < 0.64 -> spec.fPeak * (1.0 - 0.03 * ((u - 0.20) / 0.44))
                        else -> smoothStep(spec.fPeak * 0.97, spec.fEnd, (u - 0.64) / 0.36)
                    }
                }

                CatSyllableKind.PURR_MURMUR -> {
                    val k = ((u - 0.42) / 0.58).coerceIn(0.0, 1.0)
                    if (k < 0.55) {
                        smoothStep(spec.fStart, spec.fPeak, k / 0.55)
                    } else {
                        smoothStep(spec.fPeak, spec.fEnd, (k - 0.55) / 0.45)
                    }
                }

                CatSyllableKind.CHATTER -> {
                    if (u < 0.28) {
                        smoothStep(spec.fStart, spec.fPeak, u / 0.28)
                    } else {
                        smoothStep(spec.fPeak, spec.fEnd, (u - 0.28) / 0.72)
                    }
                }
            }
        }

        private fun renderSyllable(spec: CatSyllableSpec): DoubleArray {
            val outSamples = (spec.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(64)
            val out = DoubleArray(outSamples)
            val rng = Random(spec.noiseSeed)
            val s = spec.formantScale

            // Jaw-aperture-coupled small-muzzle acoustic radiation high-pass
            val muzzleRadHp = BiquadHighPass()

            // High-Q Klatt alternating-sign parallel formant resonators (+bp1 - bp2 + bp3 + bpSub)
            val bp1 = BandPassResonator()
            val bp2 = BandPassResonator()
            val bp3 = BandPassResonator()
            val bpSub = BandPassResonator()

            // Closed-mouth nostril resonators ([m] onset and rolled trills)
            val bpNasal1 = BandPassResonator()
            val bpNasal2 = BandPassResonator()
            bpNasal1.setBandPass((395.0 * s).coerceIn(300.0, 620.0), q = 4.2)
            bpNasal2.setBandPass((1320.0 * s).coerceIn(980.0, 1950.0), q = 5.0)

            // Dedicated physiological purr resonators (throat thrum + velar breath rattle)
            val bpPurrThroat = BandPassResonator()
            val bpPurrChest = BandPassResonator()
            val bpPurrVelar = BandPassResonator()
            bpPurrThroat.setBandPass((195.0 * s).coerceIn(155.0, 270.0), q = 3.2)
            bpPurrChest.setBandPass((480.0 * s).coerceIn(370.0, 660.0), q = 3.8)
            bpPurrVelar.setBandPass((1380.0 * s).coerceIn(1020.0, 1950.0), q = 2.6)

            var targets = computeTractTargets(spec, 0.0)
            var currentBifurcation = 0.0

            fun updateTractFilters() {
                val effQ1 = (targets.q1 / (1.0 + 0.34 * currentBifurcation)).coerceIn(3.5, 16.0)
                val effQ2 = (targets.q2 / (1.0 + 0.24 * currentBifurcation)).coerceIn(4.0, 16.0)
                bp1.setBandPass(targets.f1, effQ1)
                bp2.setBandPass(targets.f2, effQ2)
                bp3.setBandPass(targets.f3, 8.5)
                bpSub.setBandPass((targets.f1 * 0.52).coerceAtLeast(290.0 * s), 3.2)
                val hpCutoff = (280.0 + 620.0 * targets.lipOpen) * s.pow(0.65)
                muzzleRadHp.setHighPass(hpCutoff.coerceIn(240.0, 1350.0), q = 0.68)
            }
            updateTractFilters()

            val attackTauSec = when (spec.kind) {
                CatSyllableKind.CHATTER -> 0.0020
                CatSyllableKind.TRILL_CHIRRUP -> 0.0070
                else -> 0.0140
            }
            val releaseSec = when (spec.kind) {
                CatSyllableKind.CHATTER -> 0.010
                CatSyllableKind.TRILL_CHIRRUP -> 0.028
                else -> 0.075
            }

            var tau = 0.0
            var pulseIndex = 0
            var cycleJitter = 1.0
            var cycleShimmer = 1.0
            var cycleOqDelta = 0.0
            var slowDrift = 0.0
            var microDrift = 0.0
            var purrPhase = 0.0
            var purrCycleCount = 0
            var prevDecimSample = 0.0

            // LF glottal pulse shape coefficients (exact zero-DC area balance)
            var lfTe = 0.39
            var lfTp = 0.288
            var lfTClose = 0.102
            var lfTa = 0.018
            var lfExpRem = 0.0
            var lfEe = 2.95

            fun refreshLfCoefficients(oq: Double) {
                lfTe = oq.coerceIn(0.33, 0.58)
                lfTp = 0.74 * lfTe
                lfTClose = (lfTe - lfTp).coerceAtLeast(0.04)
                lfTa = (0.015 + 0.026 * (lfTe - 0.33)).coerceIn(0.014, 0.030)
                val rem = (1.0 - lfTe).coerceAtLeast(0.12)
                lfExpRem = exp(-rem / lfTa)
                val aPos = (2.0 * lfTp) / PI
                val iClose = lfTClose / 2.35
                val iRet = lfTa * (1.0 - lfExpRem) - rem * lfExpRem
                lfEe = aPos / (iClose + iRet).coerceAtLeast(1e-5)
            }
            refreshLfCoefficients(spec.openQuotient)

            val dt = 1.0 / INTERNAL_RATE
            val totalInternal = outSamples * 2

            for (step in 0 until totalInternal) {
                val tSec = step * dt
                val u = step.toDouble() / (totalInternal - 1).coerceAtLeast(1)

                if ((step and 31) == 0) {
                    slowDrift = 0.985 * slowDrift + 0.015 * rng.nextDouble(-0.014, 0.014)
                    microDrift = 0.90 * microDrift + 0.10 * rng.nextDouble(-0.007, 0.007)
                }

                // Nonlinear vocal-fold bifurcation zones observed in real cat meows:
                // 1) high-airflow jaw-opening surge (u ~ 0.125), 2) cricothyroid register step (u ~ 0.315),
                // and 3) low-pressure terminal vocal fry (u > 0.82).
                val b1Zone = if (spec.kind == CatSyllableKind.MEOW || spec.kind == CatSyllableKind.MRROW) {
                    val d1 = (u - 0.125) / 0.028
                    exp(-(d1 * d1))
                } else {
                    0.0
                }
                val b2Zone = when (spec.kind) {
                    CatSyllableKind.MEOW -> {
                        val d2 = (u - 0.315) / 0.048
                        exp(-(d2 * d2))
                    }
                    CatSyllableKind.MRROW -> {
                        val d2 = (u - 0.355) / 0.044
                        exp(-(d2 * d2))
                    }
                    else -> 0.0
                }
                val tailFry = if (u > 0.82 && spec.kind != CatSyllableKind.TRILL_CHIRRUP) {
                    ((u - 0.82) / 0.18).coerceIn(0.0, 1.0)
                } else {
                    0.0
                }
                currentBifurcation = (spec.raspiness * (0.64 * b1Zone + 0.92 * b2Zone) + 0.58 * tailFry)
                    .coerceIn(0.0, 1.0)

                if ((step and 15) == 0) {
                    targets = computeTractTargets(spec, u)
                    updateTractFilters()
                    val dynamicOq = spec.openQuotient +
                        0.09 * (1.0 - targets.lipOpen) +
                        cycleOqDelta
                    refreshLfCoefficients(dynamicOq)
                }

                // Subglottal pressure + small-mouth jaw-aperture radiation envelope
                val onsetPressure = 1.0 - exp(-tSec / attackTauSec)
                val remSec = spec.durationSec - tSec
                val releaseEnv = if (remSec < releaseSec) {
                    0.5 - 0.5 * cos(PI * (remSec / releaseSec).coerceIn(0.0, 1.0))
                } else {
                    1.0
                }
                val lip = targets.lipOpen.coerceIn(0.0, 1.0)
                val jawRadiationGain = when (spec.kind) {
                    CatSyllableKind.TRILL_CHIRRUP, CatSyllableKind.PURR_MURMUR -> 0.42 + 0.58 * lip.pow(0.85)
                    else -> 0.14 + 0.86 * lip.pow(1.18)
                }
                val lungExhaustion = when (spec.kind) {
                    CatSyllableKind.MEOW, CatSyllableKind.MRROW, CatSyllableKind.MEW ->
                        1.0 - 0.52 * ((u - 0.44).coerceAtLeast(0.0) / 0.56).pow(1.15)
                    else -> 1.0
                }
                val bifurcDip = 1.0 - 0.20 * currentBifurcation
                val subglottalEnv = onsetPressure * releaseEnv * jawRadiationGain * lungExhaustion * bifurcDip

                // Purr / trill laryngeal oscillation (~25-33 Hz)
                purrPhase += spec.trillRateHz * dt
                if (purrPhase >= 1.0) {
                    purrPhase -= 1.0
                    purrCycleCount++
                }
                val trillActive = when (spec.kind) {
                    CatSyllableKind.MRROW -> (1.0 - ((u - 0.22).coerceAtLeast(0.0) / 0.14)).coerceIn(0.0, 1.0)
                    CatSyllableKind.TRILL_CHIRRUP -> (1.0 - ((u - 0.72).coerceAtLeast(0.0) / 0.24)).coerceIn(0.25, 1.0)
                    CatSyllableKind.PURR_MURMUR -> (1.0 - ((u - 0.52).coerceAtLeast(0.0) / 0.22)).coerceIn(0.18, 1.0)
                    else -> 0.0
                }
                val effTrill = spec.trillDepth * trillActive
                val trillWave = 0.5 - 0.5 * cos(2.0 * PI * purrPhase)

                val contourF0 = computeF0Contour(spec, u)
                val trillMicroFm = 1.0 + 0.012 * effTrill * sin(2.0 * PI * purrPhase)
                val f0 = (contourF0 * (1.0 + slowDrift + microDrift) * trillMicroFm)
                    .coerceIn(150.0, 2200.0)

                val onsetCatch = exp(-tSec / 0.020)
                tau += f0 * dt * cycleJitter
                if (tau >= 1.0) {
                    tau -= 1.0
                    pulseIndex++
                    val jitSpan = 0.0045 + 0.032 * currentBifurcation + 0.010 * onsetCatch
                    cycleJitter = 1.0 + rng.nextDouble(-jitSpan, jitSpan)
                    // Nonlinear period-doubling (F0/2) and period-tripling (F0/3) subharmonics during voice breaks
                    val sub2 = (if ((pulseIndex and 1) == 1) -1.0 else 1.0) *
                        (0.26 * currentBifurcation + 0.12 * onsetCatch)
                    val sub3 = (if (pulseIndex % 3 == 0) 1.0 else -0.5) * (0.16 * b2Zone * spec.raspiness)
                    val shimSpan = 0.038 + 0.13 * currentBifurcation
                    cycleShimmer = (1.0 + sub2 + sub3 + rng.nextDouble(-shimSpan, shimSpan)).coerceAtLeast(0.28)
                    cycleOqDelta = (if ((pulseIndex and 1) == 1) 1.0 else -1.0) *
                        0.020 * currentBifurcation + rng.nextDouble(-0.009, 0.009)
                }

                // Exact zero-DC Liljencrants-Fant (LF) sharp-closure glottal flow derivative
                val lfRaw = when {
                    tau < lfTp -> sin(PI * tau / lfTp)
                    tau < lfTe -> {
                        val kc = (tau - lfTp) / lfTClose
                        -lfEe * kc.pow(1.35)
                    }
                    else -> -lfEe * (exp(-(tau - lfTe) / lfTa) - lfExpRem)
                }
                val glottalDeriv = lfRaw * 0.38 * cycleShimmer

                // Formant-coupled pulsed open-glottis jet turbulence (passes through F1/F2 vocal tract!)
                val ugOpen = if (tau < lfTe) sin(PI * (tau / lfTe)).pow(0.75) else 0.0
                val white = rng.nextDouble(-1.0, 1.0)
                val aspGain = (0.042 + 0.040 * spec.effort + 0.22 * currentBifurcation + 0.055 * onsetCatch + 0.030 * effTrill) *
                    (0.20 + 0.80 * ugOpen)
                val glottalSource = glottalDeriv + white * aspGain

                val voicedWeight = if (spec.kind == CatSyllableKind.PURR_MURMUR) {
                    ((u - 0.36) / 0.18).coerceIn(0.0, 1.0)
                } else {
                    1.0
                }

                val oralExc = muzzleRadHp.process(glottalSource * voicedWeight)

                // Klatt alternating-sign parallel formant synthesis (+F1 - F2 + F3 + pharyngeal sub-band)
                val p1 = bp1.process(oralExc) * targets.g1
                val p2 = bp2.process(oralExc) * targets.g2
                val p3 = bp3.process(oralExc) * targets.g3
                val pSub = bpSub.process(oralExc) * 0.20
                val oralTract = p1 - p2 + p3 + pSub

                // Nostril murmur path during closed-lip [m] onset and rolled trills
                val nasalExcitation = glottalSource * voicedWeight
                val nasalScale = if (u > 0.50 && effTrill < 0.05) 0.32 else 1.0
                val nasalTract = (bpNasal1.process(nasalExcitation) * 0.52 +
                    bpNasal2.process(nasalExcitation) * 0.22) * nasalScale

                val vocalOut = (1.0 - 0.88 * lip) * nasalTract + lip.pow(0.68) * oralTract

                // Dedicated rhythmic laryngeal purr (~25.5 Hz glottal twitch + velar breath thrum)
                val purrOut = if (spec.kind == CatSyllableKind.PURR_MURMUR && u < 0.72) {
                    val altAmp = if ((purrCycleCount and 1) == 0) 1.0 else 0.84
                    val twitch = exp(-purrPhase * 13.0) * sin(2.0 * PI * 4.2 * purrPhase) * altAmp
                    val throat = bpPurrThroat.process(twitch) * 1.45 + bpPurrChest.process(twitch) * 1.15
                    val breath = bpPurrVelar.process(white) * trillWave.pow(1.6) * 0.26 * altAmp
                    val purrFade = (1.0 - ((u - 0.44).coerceAtLeast(0.0) / 0.28)).coerceIn(0.0, 1.0)
                    (throat + breath) * purrFade
                } else {
                    0.0
                }

                // Laryngeal trill amplitude gating for MRROW ("mrrr-ow") and TRILL_CHIRRUP ("mrrrp?")
                val trillGate = if (spec.kind == CatSyllableKind.PURR_MURMUR) {
                    1.0 - 0.45 * effTrill + 0.45 * effTrill * trillWave
                } else {
                    val pulse = trillWave.pow(1.30)
                    (1.0 - 0.84 * effTrill) + 0.84 * effTrill * pulse
                }

                val internalSample = (vocalOut * trillGate + purrOut) *
                    subglottalEnv * spec.amplitudeScale

                if ((step and 1) == 1) {
                    out[step ushr 1] = 0.5 * (prevDecimSample + internalSample)
                } else {
                    prevDecimSample = internalSample
                }
            }

            return out
        }

        private class BandPassResonator {
            private var b0 = 0.0
            private var a1 = 0.0
            private var a2 = 0.0
            private var x1 = 0.0
            private var x2 = 0.0
            private var y1 = 0.0
            private var y2 = 0.0

            fun setBandPass(centerHz: Double, q: Double) {
                val fc = centerHz.coerceIn(140.0, INTERNAL_RATE * 0.42)
                val w0 = 2.0 * PI * fc / INTERNAL_RATE
                val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.7))
                val invA0 = 1.0 / (1.0 + alpha)
                b0 = alpha * invA0
                a1 = (-2.0 * cos(w0)) * invA0
                a2 = (1.0 - alpha) * invA0
            }

            fun process(x: Double): Double {
                val y = b0 * (x - x2) - a1 * y1 - a2 * y2
                x2 = x1
                x1 = x
                y2 = y1
                y1 = y
                return y
            }
        }

        private class BiquadHighPass {
            private var b0 = 1.0
            private var b1 = -2.0
            private var b2 = 1.0
            private var a1 = 0.0
            private var a2 = 0.0
            private var x1 = 0.0
            private var x2 = 0.0
            private var y1 = 0.0
            private var y2 = 0.0

            fun setHighPass(cutoffHz: Double, q: Double) {
                val fc = cutoffHz.coerceIn(120.0, INTERNAL_RATE * 0.40)
                val w0 = 2.0 * PI * fc / INTERNAL_RATE
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.5))
                val invA0 = 1.0 / (1.0 + alpha)
                val half = 0.5 * (1.0 + cosW0)
                b0 = half * invA0
                b1 = -(1.0 + cosW0) * invA0
                b2 = half * invA0
                a1 = (-2.0 * cosW0) * invA0
                a2 = (1.0 - alpha) * invA0
            }

            fun process(x: Double): Double {
                val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
                x2 = x1
                x1 = x
                y2 = y1
                y1 = y
                return y
            }
        }

        private fun finalizeWaveform(
            samples: DoubleArray,
            targetPeakRatio: Double
        ): ShortArray {
            var prevX = 0.0
            var prevY = 0.0
            val rHp = 0.988

            var peak = 1e-6
            for (i in samples.indices) {
                val x = samples[i]
                val hp = x - prevX + rHp * prevY
                prevX = x
                prevY = hp
                val shaped = hp / (1.0 + 0.12 * abs(hp))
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

    private val callCounter = AtomicInteger(0)
    private val trackLock = Any()
    private var activeJob: Job? = null
    private var activeTrack: AudioTrack? = null

    fun playGreeting(voice: CatVoice): Long {
        val count = callCounter.getAndIncrement()
        val jitter = Random.nextDouble(0.96, 1.04)
        val pcm = synthesizeGreetingCallPcm(
            voice = voice,
            variationIndex = count,
            pitchJitter = jitter
        )
        val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
        playPcmAsync(pcm, durationMs, onEnvelopeLevel = null, onFinished = null)
        return durationMs
    }

    fun playConversationReply(
        params: CatSynthParams,
        cue: UserSpeechCue,
        onEnvelopeLevel: ((Float) -> Unit)? = null,
        onFinished: (() -> Unit)? = null
    ): SynthesizedCatUtterance {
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
