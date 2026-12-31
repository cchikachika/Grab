package com.example.ui

import com.example.R
import com.example.audio.AcousticFrame
import com.example.audio.CatSyllableKind
import com.example.audio.CatSynthParams
import com.example.audio.CatVoice
import com.example.audio.OtterSyllableKind
import com.example.audio.OtterSynthParams
import com.example.audio.OtterVoice
import com.example.audio.UserSpeechCue

enum class CompanionSpecies {
    CAT,
    OTTER
}

fun otterVoiceDrawableRes(voice: OtterVoice): Int = when (voice) {
    OtterVoice.CLASSIC -> R.drawable.ic_nav_otter_live
    OtterVoice.BROTHER -> R.drawable.ic_nav_otter_brother
    OtterVoice.SISTER -> R.drawable.ic_nav_otter_sister
    OtterVoice.COUSIN -> R.drawable.ic_nav_otter_cousin
    OtterVoice.SCHOLAR -> R.drawable.ic_nav_otter_scholar
    OtterVoice.CROWN_NEPHEW -> R.drawable.ic_nav_otter_crown
    OtterVoice.BLISS_NEPHEW -> R.drawable.ic_nav_otter_bliss
}

fun catVoiceDrawableRes(voice: CatVoice): Int = when (voice) {
    CatVoice.MY_CAT -> R.drawable.ic_cat_nap
    CatVoice.ORANGE_TABBY -> R.drawable.ic_cat_tabby
    CatVoice.TUXEDO -> R.drawable.ic_cat_tuxedo
    CatVoice.CALICO -> R.drawable.ic_cat_calico
    CatVoice.KITTEN -> R.drawable.ic_cat_kitten
}

enum class OtterTalkPhase {
    LISTENING_FOR_USER,
    USER_SPEAKING,
    THINKING,
    OTTER_TALKING,
    PAUSED
}

data class OtterTalkUiState(
    val isTabActive: Boolean = false,
    val species: CompanionSpecies = CompanionSpecies.CAT,
    val autoListenEnabled: Boolean = true,
    val phase: OtterTalkPhase = OtterTalkPhase.LISTENING_FOR_USER,
    val params: OtterSynthParams = OtterSynthParams(),
    val catParams: CatSynthParams = CatSynthParams(),
    val userVoiceLevel: Float = 0f,
    val otterMouthLevel: Float = 0f,
    val lastSyllables: List<OtterSyllableKind> = emptyList(),
    val lastEnvelope: List<Float> = emptyList(),
    val lastCatSyllables: List<CatSyllableKind> = emptyList(),
    val lastCatEnvelope: List<Float> = emptyList(),
    val catTailOnlyNap: Boolean = false,
    val tailFlickNonce: Int = 0,
    val isTailMoving: Boolean = false,
    val turnCount: Int = 0
)

/**
 * Pure turn-taking voice activity & prosody tracker for "Talk to an Otter" mode.
 * Accumulates user speech frames while speaking and emits a [UserSpeechCue] once
 * a natural end-of-sentence silence gap (~480 ms) or max turn duration (~7.5 s) is reached.
 */
class OtterTurnTracker {
    companion object {
        // 3 voiced hops (~96 ms) confirms genuine speech onset rather than a transient click
        private const val MIN_VOICED_ONSET_FRAMES = 3
        // 2 hops (~64 ms) catches crisp 1-syllable cat name calls or "pspsps"
        private const val MIN_CAT_CALL_ONSET_FRAMES = 2
        // 15 unvoiced hops (~480 ms) marks end of user sentence without cutting off mid-phrase pauses
        private const val END_OF_SPEECH_SILENCE_FRAMES = 15
        // 11 quiet hops (~352 ms) lets a napping cat flick her tail promptly right after her name is called
        private const val END_OF_CAT_CALL_SILENCE_FRAMES = 11
        // ~7.5 seconds max continuous turn before otter eagerly chimes in
        private const val MAX_SPEECH_TURN_FRAMES = 235
    }

    private var onsetVoicedCount = 0
    private var activeSpeechTotalFrames = 0
    private var activeSpeechVoicedFrames = 0
    private var trailingSilenceFrames = 0
    private var speechStartMs = 0L
    private var earlyPitchSum = 0f
    private var earlyPitchCount = 0
    private var latePitchWindow = FloatArray(8)
    private var latePitchCount = 0
    private var latePitchCursor = 0
    private var peakRmsDb = -90f
    private var inSpeechTurn = false

    fun reset() {
        onsetVoicedCount = 0
        activeSpeechTotalFrames = 0
        activeSpeechVoicedFrames = 0
        trailingSilenceFrames = 0
        speechStartMs = 0L
        earlyPitchSum = 0f
        earlyPitchCount = 0
        latePitchCount = 0
        latePitchCursor = 0
        peakRmsDb = -90f
        inSpeechTurn = false
    }

    data class TurnStepResult(
        val isUserSpeaking: Boolean,
        val normalizedLevel: Float,
        val completedCue: UserSpeechCue? = null
    )

    fun onFrame(
        frame: AcousticFrame,
        noiseGateDb: Float,
        sensitiveCatCall: Boolean = false
    ): TurnStepResult {
        val isSibilantCatCall = sensitiveCatCall &&
            !frame.isVoiced &&
            frame.rmsDb > (noiseGateDb + 7.5f) &&
            frame.spectralCentroidHz >= 2050f
        val isCallActive = (frame.isVoiced && frame.pitchHz != null) || isSibilantCatCall
        val requiredOnsetFrames = if (sensitiveCatCall) MIN_CAT_CALL_ONSET_FRAMES else MIN_VOICED_ONSET_FRAMES
        val requiredSilenceFrames = if (sensitiveCatCall) END_OF_CAT_CALL_SILENCE_FRAMES else END_OF_SPEECH_SILENCE_FRAMES

        val level = if (isCallActive) {
            ((frame.rmsDb - noiseGateDb) / 30f).coerceIn(0.16f, 1f)
        } else {
            ((frame.rmsDb - (noiseGateDb - 8f)) / 36f).coerceIn(0f, 0.25f)
        }

        if (!inSpeechTurn) {
            if (isCallActive) {
                if (onsetVoicedCount == 0) {
                    speechStartMs = frame.timestampMs
                    peakRmsDb = frame.rmsDb
                    earlyPitchSum = 0f
                    earlyPitchCount = 0
                    latePitchCount = 0
                    latePitchCursor = 0
                }
                onsetVoicedCount++
                recordPitchAndEnergy(frame)
                if (onsetVoicedCount >= requiredOnsetFrames) {
                    inSpeechTurn = true
                    activeSpeechTotalFrames = onsetVoicedCount
                    activeSpeechVoicedFrames = onsetVoicedCount
                    trailingSilenceFrames = 0
                    return TurnStepResult(isUserSpeaking = true, normalizedLevel = level)
                }
            } else {
                onsetVoicedCount = 0
            }
            return TurnStepResult(isUserSpeaking = false, normalizedLevel = level * 0.4f)
        }

        // Currently inside an active user speech turn
        activeSpeechTotalFrames++
        if (isCallActive) {
            activeSpeechVoicedFrames++
            trailingSilenceFrames = 0
            recordPitchAndEnergy(frame)
        } else {
            trailingSilenceFrames++
        }

        val reachedSilenceEnd = trailingSilenceFrames >= requiredSilenceFrames
        val reachedMaxCap = activeSpeechTotalFrames >= MAX_SPEECH_TURN_FRAMES
        if (reachedSilenceEnd || reachedMaxCap) {
            val cue = buildCompletedCue(frame.timestampMs, noiseGateDb)
            reset()
            return TurnStepResult(
                isUserSpeaking = false,
                normalizedLevel = 0f,
                completedCue = cue
            )
        }

        return TurnStepResult(isUserSpeaking = true, normalizedLevel = level)
    }

    private fun recordPitchAndEnergy(frame: AcousticFrame) {
        if (frame.rmsDb > peakRmsDb) {
            peakRmsDb = frame.rmsDb
        }
        val hz = frame.pitchHz ?: return
        if (earlyPitchCount < 8) {
            earlyPitchSum += hz
            earlyPitchCount++
        }
        latePitchWindow[latePitchCursor] = hz
        latePitchCursor = (latePitchCursor + 1) % latePitchWindow.size
        if (latePitchCount < latePitchWindow.size) {
            latePitchCount++
        }
    }

    private fun buildCompletedCue(nowMs: Long, noiseGateDb: Float): UserSpeechCue {
        val rawDurationMs = (nowMs - speechStartMs).coerceAtLeast(activeSpeechVoicedFrames * 32L)
        val earlyMean = if (earlyPitchCount > 0) earlyPitchSum / earlyPitchCount else 180f
        var lateSum = 0f
        for (i in 0 until latePitchCount) {
            lateSum += latePitchWindow[i]
        }
        val lateMean = if (latePitchCount > 0) lateSum / latePitchCount else earlyMean
        // Rising question intonation if final voiced pitch exceeds opening pitch by >= ~1.5 semitones (~9%)
        val rising = lateMean > earlyMean * 1.09f
        val energyNorm = ((peakRmsDb - noiseGateDb) / 26f).coerceIn(0.2f, 1.0f)
        return UserSpeechCue(
            durationMs = rawDurationMs.coerceIn(180L, 8000L),
            risingIntonation = rising,
            energyNormalized = energyNorm
        )
    }
}
