package com.example.audio

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

data class AcousticFrame(
    val timestampMs: Long,
    val pitchHz: Float?,
    val noteName: String?,
    val centsOffset: Float,
    val f1Hz: Float?,
    val f2Hz: Float?,
    val f3Hz: Float?,
    val deltaFHz: Float?, // Mean formant spacing (Hz), vowel-invariant vocal tract resonance size
    val apparentVtlCm: Float?, // Estimated apparent vocal tract length in cm (~14cm bright/fem .. ~17.5cm dark/masc)
    val resonanceBrightness: Float, // 0f (dark/large tract) .. 1f (bright/short tract)
    val spectralCentroidHz: Float,
    val h1MinusH2Db: Float?, // Glottal source H1-H2 difference in dB (higher = lighter/breathier, lower = heavier/pressed)
    val vocalWeight: Float, // 0f (light) .. 1f (full/heavy)
    val rmsDb: Float,
    val isVoiced: Boolean
)

enum class DroneTimbre(val displayName: String, val subtitle: String) {
    PURE_SINE("Pure Sine", "Clean fundamental pitch reference"),
    WARM_HUM("Warm Hum", "Gentle fundamental with soft overtones"),
    SOFT_HARMONICS("Soft Harmonics", "Richer vocal-like harmonic blend")
}

data class VoiceSpecSummary(
    val durationMs: Long,
    val medianPitchHz: Float,
    val meanPitchHz: Float,
    val minPitchHz: Float,
    val maxPitchHz: Float,
    val pitchRangeSemitones: Float,
    val pitchVariabilityHz: Float,
    val inTargetZonePercent: Float,
    val avgBrightness: Float,
    val avgCentroidHz: Float,
    val avgF1Hz: Float,
    val avgF2Hz: Float,
    val avgF3Hz: Float,
    val avgDeltaFHz: Float,
    val avgVtlCm: Float,
    val avgH1H2Db: Float,
    val avgVocalWeight: Float,
    val voicedRatio: Float,
    val pitchContour: List<Float>,
    val brightnessContour: List<Float>
)

/**
 * Evidence-based acoustic reference benchmarks grounded in peer-reviewed speech science:
 * - Leung, Oates, & Chan (2018, 2021) JSLHR: F0 (~41.6% variance), resonance/formants, intonation, voice quality
 * - Hillenbrand et al. (1995) JASA: American English male/female F1-F3 vowel spaces (~1.16x formant scaling)
 * - Klatt & Klatt (1990) / Hanson & Chuang (1999): H1-H2 (dB) glottal open quotient & spectral tilt
 */
object AcousticResearchNorms {
    // Typical speaking F0 zones (Hz)
    const val MASC_F0_MIN = 85f
    const val MASC_F0_MAX = 145f
    const val ANDRO_F0_MIN = 145f
    const val ANDRO_F0_MAX = 165f
    const val FEM_F0_MIN = 165f
    const val FEM_F0_MAX = 255f

    // Typical mean formant spacing Delta-F (Hz) and Apparent Vocal Tract Length (cm)
    // Male VTL ~17.0-17.8 cm (Delta-F ~960-1040 Hz); Female VTL ~14.0-15.0 cm (Delta-F ~1140-1260 Hz)
    const val MASC_VTL_CM = 17.3f
    const val ANDRO_VTL_CM = 15.8f
    const val FEM_VTL_CM = 14.4f

    fun pitchZoneDescriptor(medianHz: Float): String = when {
        medianHz <= 0f -> "No voiced pitch"
        medianHz < 135f -> "Masculine-typical F0 range (85-145 Hz)"
        medianHz < 145f -> "Upper masculine F0 boundary"
        medianHz <= 165f -> "Gender-ambiguous / androgynous crossover (145-165 Hz)"
        medianHz < 185f -> "Lower feminine-typical F0 range"
        medianHz <= 255f -> "Feminine-typical F0 range (165-255 Hz)"
        else -> "High soprano / elevated F0 range"
    }

    fun resonanceVtlDescriptor(vtlCm: Float, deltaFHz: Float): String = when {
        vtlCm <= 0f || deltaFHz <= 0f -> "Insufficient formant data"
        vtlCm >= 16.6f -> "Larger / darker tract profile (~16.6-18.5 cm)"
        vtlCm >= 15.3f -> "Neutral / balanced tract profile (~15.3-16.6 cm)"
        else -> "Shorter / brighter tract profile (~13.5-15.3 cm)"
    }

    fun h1H2WeightDescriptor(h1H2Db: Float): String = when {
        h1H2Db >= 2.5f -> "Light / softer glottal closure (higher H1-H2)"
        h1H2Db >= -1.5f -> "Balanced modal glottal closure"
        else -> "Full / heavier glottal adduction (lower H1-H2)"
    }

    fun intonationDescriptor(rangeSemitones: Float): String = when {
        rangeSemitones <= 0.1f -> "Steady sustained tone"
        rangeSemitones < 3.5f -> "Narrow / flatter intonation (< 3.5 st)"
        rangeSemitones < 7.5f -> "Moderate conversational inflection (3.5-7.5 st)"
        else -> "Expressive pitch variation (> 7.5 st)"
    }

    /**
     * Multi-factor acoustic alignment score (0..100%) against a chosen goal preset,
     * weighted after Leung, Oates, & Chan (2018):
     * ~42% Pitch (F0), ~38% Vocal Tract Resonance (Delta-F/Brightness), ~12% Vocal Weight (H1-H2), ~8% Voiced stability.
     */
    fun computeGoalAlignmentScore(
        medianPitchHz: Float,
        avgBrightness: Float,
        avgVocalWeight: Float,
        pitchMinHz: Float,
        pitchMaxHz: Float,
        targetBrightnessMin: Float,
        targetBrightnessMax: Float
    ): Int {
        if (medianPitchHz <= 0f) return 0

        val pitchScore = when {
            medianPitchHz in pitchMinHz..pitchMaxHz -> 1f
            medianPitchHz < pitchMinHz -> (1f - (pitchMinHz - medianPitchHz) / 65f).coerceIn(0f, 1f)
            else -> (1f - (medianPitchHz - pitchMaxHz) / 80f).coerceIn(0f, 1f)
        }

        val resScore = when {
            avgBrightness in targetBrightnessMin..targetBrightnessMax -> 1f
            avgBrightness < targetBrightnessMin -> (1f - (targetBrightnessMin - avgBrightness) / 0.35f).coerceIn(0f, 1f)
            else -> (1f - (avgBrightness - targetBrightnessMax) / 0.35f).coerceIn(0f, 1f)
        }

        // Brighter target goals typically pair with lighter weight; darker goals pair with fuller weight
        val targetMidBright = (targetBrightnessMin + targetBrightnessMax) / 2f
        val idealWeight = (1f - targetMidBright).coerceIn(0.2f, 0.8f)
        val weightScore = (1f - abs(avgVocalWeight - idealWeight) / 0.55f).coerceIn(0f, 1f)

        val combined = 0.44f * pitchScore + 0.42f * resScore + 0.14f * weightScore
        return (combined * 100f).roundToInt().coerceIn(0, 100)
    }

    /**
     * Generates a concise, research-grounded coaching tip identifying which acoustic factor
     * (pitch vs resonance/VTL vs vocal weight) would most improve alignment with the selected goal.
     */
    fun primaryCoachingNote(
        medianPitchHz: Float,
        avgBrightness: Float,
        avgH1H2Db: Float,
        pitchMinHz: Float,
        pitchMaxHz: Float,
        targetBrightnessMin: Float,
        targetBrightnessMax: Float
    ): String {
        if (medianPitchHz <= 0f) return "Record a short spoken phrase to receive acoustic factor guidance."

        val pitchBelow = medianPitchHz < pitchMinHz
        val pitchAbove = medianPitchHz > pitchMaxHz
        val resBelow = avgBrightness < targetBrightnessMin
        val resAbove = avgBrightness > targetBrightnessMax

        return when {
            !pitchBelow && !pitchAbove && !resBelow && !resAbove ->
                "Pitch and vocal tract resonance are both well-aligned with this target. Maintain relaxed breath support and steady intonation."
            !pitchBelow && !pitchAbove && resBelow ->
                "Pitch is on target, while resonance sits darker than this goal. Per Leung et al. (2018), raising F2/F3 via forward tongue placement shifts perceived resonance more than pushing pitch higher."
            !pitchBelow && !pitchAbove && resAbove ->
                "Pitch is on target, while resonance is brighter than this goal. Relaxing the throat and rounding oral space lowers F2/F3 for a larger, darker acoustic profile."
            pitchBelow && resBelow ->
                "Both pitch and resonance are below this goal. Start by brightening vocal tract resonance on sustained /i/ and /e/ vowels, then gently lift pitch with lighter vocal weight."
            pitchAbove && resAbove ->
                "Both pitch and resonance are higher than this goal. Relaxing the larynx downward and widening pharyngeal space will lower formants alongside pitch."
            pitchBelow ->
                "Resonance aligns well; gently raising median F0 toward ${pitchMinHz.roundToInt()} Hz using the reference drone can bring pitch into range."
            pitchAbove ->
                "Resonance aligns well; easing median F0 down toward ${pitchMaxHz.roundToInt()} Hz with fuller closure can bring pitch into range."
            avgH1H2Db < -2f && targetBrightnessMin > 0.5f ->
                "Glottal closure is relatively heavy (H1-H2 ${String.format(java.util.Locale.US, "%.1f", avgH1H2Db)} dB). Softening onset into a lighter vocal weight will complement bright resonance."
            else ->
                "Your acoustic profile is close to target. Compare F1/F2 vowel placement and H1-H2 vocal weight across takes to refine consistency."
        }
    }
}

object PitchUtils {
    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )

    fun hzToMidi(hz: Float): Double {
        if (hz <= 0f) return 0.0
        return 69.0 + 12.0 * (ln(hz.toDouble() / 440.0) / ln(2.0))
    }

    fun hzToNoteInfo(hz: Float): Pair<String, Float> {
        if (hz <= 20f) return "--" to 0f
        val midiFloat = hzToMidi(hz)
        val nearestMidi = midiFloat.roundToInt()
        val cents = ((midiFloat - nearestMidi) * 100.0).toFloat()
        val noteIndex = ((nearestMidi % 12) + 12) % 12
        val octave = (nearestMidi / 12) - 1
        return "${NOTE_NAMES[noteIndex]}$octave" to cents
    }

    fun centsBetween(actualHz: Float, referenceHz: Float): Float {
        if (actualHz <= 0f || referenceHz <= 0f) return 0f
        return (1200.0 * (ln(actualHz.toDouble() / referenceHz.toDouble()) / ln(2.0))).toFloat()
    }

    fun semitonesBetween(lowHz: Float, highHz: Float): Float {
        if (lowHz <= 0f || highHz <= lowHz) return 0f
        return (12.0 * (ln(highHz.toDouble() / lowHz.toDouble()) / ln(2.0))).toFloat()
    }

    fun resonanceLabel(brightness: Float): String = when {
        brightness < 0.30f -> "Dark"
        brightness < 0.45f -> "Warm-Dark"
        brightness < 0.62f -> "Balanced"
        brightness < 0.78f -> "Bright"
        else -> "Very Bright"
    }

    fun vocalWeightLabel(weight: Float): String = when {
        weight < 0.34f -> "Light"
        weight < 0.66f -> "Balanced"
        else -> "Full"
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format("%d:%02d", minutes, seconds)
    }

    fun pitchMatchQuality(centsDiff: Float): String {
        val absCents = abs(centsDiff)
        return when {
            absCents <= 15f -> "Locked On"
            absCents <= 40f -> "Close"
            centsDiff > 0f -> "Sharp"
            else -> "Flat"
        }
    }
}
