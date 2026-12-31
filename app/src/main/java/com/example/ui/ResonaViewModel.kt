package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AcousticDspEngine
import com.example.audio.AcousticFrame
import com.example.audio.AudioCaptureController
import com.example.audio.CatSoundSynthesizer
import com.example.audio.CatVoice
import com.example.audio.DroneTimbre
import com.example.audio.OtterSoundSynthesizer
import com.example.audio.OtterVoice
import com.example.audio.PlaybackState
import com.example.audio.ReferenceDroneSynthesizer
import com.example.audio.UserSpeechCue
import com.example.audio.VoiceClipPlayer
import com.example.audio.VoiceSpecAnalyzer
import com.example.data.CalibrationPreferences
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.data.ResonaDatabase
import com.example.data.ResonaRepository
import com.example.data.VoiceClipEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.text.format.DateFormat
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class FormantPoint(
    val f1Hz: Float,
    val f2Hz: Float,
    val brightness: Float
)

data class LiveUiState(
    val isMonitoring: Boolean = false,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val currentFrame: AcousticFrame? = null,
    val lastVoicedFrame: AcousticFrame? = null,
    val pitchHistory: List<Float?> = emptyList(),
    val brightnessHistory: List<Float?> = emptyList(),
    val resonanceHzHistory: List<Float?> = emptyList(),
    val formantTrail: List<FormantPoint> = emptyList(),
    val showResonanceOverlay: Boolean = true,
    val errorMessage: String? = null,
    val lastSavedClipId: Long? = null
)

data class DroneUiState(
    val isPlaying: Boolean = false,
    val frequencyHz: Float = 210f,
    val followsGoalPreset: Boolean = true,
    val timbre: DroneTimbre = DroneTimbre.WARM_HUM,
    val volume: Float = 0.55f
)

class ResonaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ResonaDatabase.getInstance(application)
    private val repository = ResonaRepository(
        db = database,
        calibrationPreferences = CalibrationPreferences(application)
    )

    private val audioCapture = AudioCaptureController(application, viewModelScope)
    private val droneSynth = ReferenceDroneSynthesizer(viewModelScope)
    private val otterSynth = OtterSoundSynthesizer(viewModelScope)
    private val catSynth = CatSoundSynthesizer(viewModelScope)
    private val clipPlayer = VoiceClipPlayer(viewModelScope)

    @Volatile
    private var suppressSpeakerEchoUntilMs: Long = 0L

    val calibrationPrefs: StateFlow<CalibrationPrefs> = repository.calibrationPrefs

    private val initialPrefs: CalibrationPrefs = calibrationPrefs.value

    private val _liveState = MutableStateFlow(
        LiveUiState(showResonanceOverlay = initialPrefs.showResonanceOverlay)
    )
    val liveState: StateFlow<LiveUiState> = _liveState.asStateFlow()

    private val _droneState = MutableStateFlow(
        DroneUiState(
            isPlaying = false,
            frequencyHz = initialPrefs.droneFrequencyHz,
            followsGoalPreset = initialPrefs.droneFollowsPreset,
            timbre = initialPrefs.droneTimbre,
            volume = initialPrefs.droneVolume
        )
    )
    val droneState: StateFlow<DroneUiState> = _droneState.asStateFlow()

    private val _otterTalkState = MutableStateFlow(
        OtterTalkUiState(
            species = CompanionSpecies.entries.firstOrNull {
                it.name == initialPrefs.companionSpeciesName
            } ?: CompanionSpecies.CAT,
            autoListenEnabled = initialPrefs.companionAutoListen,
            phase = if (initialPrefs.companionAutoListen && initialPrefs.micMonitoringEnabled) {
                OtterTalkPhase.LISTENING_FOR_USER
            } else {
                OtterTalkPhase.PAUSED
            },
            params = initialPrefs.otterParams,
            catParams = initialPrefs.catParams,
            catTailOnlyNap = initialPrefs.catTailOnlyNap
        )
    )
    val otterTalkState: StateFlow<OtterTalkUiState> = _otterTalkState.asStateFlow()

    private val otterTurnTracker = OtterTurnTracker()
    private val turnLock = Any()
    private var otterReplyJob: Job? = null
    private var tailSettleJob: Job? = null

    val playbackState: StateFlow<PlaybackState> = clipPlayer.state

    val presets: StateFlow<List<GoalPresetEntity>> = repository.presets

    val clips: StateFlow<List<VoiceClipEntity>> = repository.clips

    val activePreset: StateFlow<GoalPresetEntity> = combine(presets, calibrationPrefs) { list, prefs ->
        list.firstOrNull { it.id == prefs.activePresetId }
            ?: list.firstOrNull()
            ?: GoalPresetEntity(
                id = 1L,
                name = "Feminizing",
                isBuiltIn = true,
                pitchMinHz = 165f,
                pitchMaxHz = 255f,
                targetBrightnessMin = 0.58f,
                targetBrightnessMax = 0.92f,
                description = "Higher fundamental range with brighter oral resonance."
            )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        GoalPresetEntity(
            id = 1L,
            name = "Feminizing",
            isBuiltIn = true,
            pitchMinHz = 165f,
            pitchMaxHz = 255f,
            targetBrightnessMin = 0.58f,
            targetBrightnessMax = 0.92f
        )
    )

    private var recordingTimerJob: Job? = null
    private var resumeMonitoringJob: Job? = null
    private var shouldResumeMonitoringOnForeground = false
    private val maxHistoryPoints = AcousticDspEngine.LIVE_HISTORY_FRAMES
    private val maxFormantTrail = 28

    init {
        audioCapture.noiseGateDb = initialPrefs.noiseGateDb
        audioCapture.smoothingFactor = initialPrefs.smoothingFactor
        droneSynth.targetFrequencyHz = initialPrefs.droneFrequencyHz
        droneSynth.timbre = initialPrefs.droneTimbre
        droneSynth.volume = initialPrefs.droneVolume

        viewModelScope.launch {
            repository.initialize()
        }
        viewModelScope.launch {
            calibrationPrefs.collect { prefs ->
                audioCapture.noiseGateDb = prefs.noiseGateDb
                audioCapture.smoothingFactor = prefs.smoothingFactor
                _liveState.update { state ->
                    if (state.showResonanceOverlay == prefs.showResonanceOverlay) {
                        state
                    } else {
                        state.copy(showResonanceOverlay = prefs.showResonanceOverlay)
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(presets, calibrationPrefs) { list, prefs ->
                val resolved = list.firstOrNull { it.id == prefs.activePresetId } ?: list.firstOrNull()
                resolved to prefs.droneFollowsPreset
            }.collect { (resolvedPreset, followsPreset) ->
                if (followsPreset && resolvedPreset != null) {
                    val centerHz = resolvedPreset.pitchCenterHz.coerceIn(75f, 420f)
                    droneSynth.targetFrequencyHz = centerHz
                    _droneState.update {
                        it.copy(
                            frequencyHz = centerHz,
                            followsGoalPreset = true
                        )
                    }
                    if (kotlin.math.abs(calibrationPrefs.value.droneFrequencyHz - centerHz) > 0.05f) {
                        repository.setDroneFrequency(centerHz, followsPreset = true)
                    }
                }
            }
        }
    }

    fun startMonitoring(forceRestart: Boolean = false, fromUserAction: Boolean = false): Boolean {
        if (fromUserAction) {
            repository.setMicMonitoringEnabled(true)
        }
        resumeMonitoringJob?.cancel()
        resumeMonitoringJob = null
        return startMonitoringInternal(forceRestart)
    }

    private fun startMonitoringInternal(forceRestart: Boolean): Boolean {
        val currentPrefs = calibrationPrefs.value
        audioCapture.noiseGateDb = currentPrefs.noiseGateDb
        audioCapture.smoothingFactor = currentPrefs.smoothingFactor
        if (!forceRestart && _liveState.value.isMonitoring && audioCapture.isRunning()) return true
        val started = audioCapture.startMonitoring(
            onFrame = { frame -> handleIncomingFrame(frame) },
            onError = { msg ->
                _liveState.update {
                    it.copy(isMonitoring = false, isRecording = false, errorMessage = msg)
                }
            },
            forceRestart = forceRestart
        )
        if (started) {
            shouldResumeMonitoringOnForeground = false
            _liveState.update { it.copy(isMonitoring = true, errorMessage = null) }
            _otterTalkState.update { s ->
                if (s.phase == OtterTalkPhase.PAUSED && s.autoListenEnabled) {
                    s.copy(phase = OtterTalkPhase.LISTENING_FOR_USER)
                } else {
                    s
                }
            }
        }
        return started
    }

    fun stopMonitoring(fromUserAction: Boolean = true) {
        if (fromUserAction) {
            repository.setMicMonitoringEnabled(false)
        }
        resumeMonitoringJob?.cancel()
        resumeMonitoringJob = null
        shouldResumeMonitoringOnForeground = false
        if (_liveState.value.isRecording) {
            stopAndSaveRecording()
        }
        audioCapture.stopMonitoring()
        _liveState.update {
            it.copy(
                isMonitoring = false,
                isRecording = false,
                recordingElapsedMs = 0L
            )
        }
        _otterTalkState.update { s ->
            if (s.phase == OtterTalkPhase.LISTENING_FOR_USER || s.phase == OtterTalkPhase.USER_SPEAKING) {
                s.copy(phase = OtterTalkPhase.PAUSED, userVoiceLevel = 0f)
            } else {
                s
            }
        }
    }

    fun toggleMonitoring() {
        if (_liveState.value.isMonitoring) {
            stopMonitoring(fromUserAction = true)
        } else {
            startMonitoring(fromUserAction = true)
        }
    }

    fun toggleResonanceOverlay() {
        setShowResonanceOverlay(!calibrationPrefs.value.showResonanceOverlay)
    }

    fun clearFormantTrail() {
        _liveState.update { it.copy(formantTrail = emptyList()) }
    }

    fun dismissError() {
        _liveState.update { it.copy(errorMessage = null) }
    }

    fun clearLastSavedClipNotice() {
        _liveState.update { it.copy(lastSavedClipId = null) }
    }

    fun startRecordingClip() {
        // Pause clip playback so recorded voice doesn't capture playback
        clipPlayer.stop()
        if (!_liveState.value.isMonitoring) {
            startMonitoring(fromUserAction = true)
        }
        if (!_liveState.value.isMonitoring) return

        val file = audioCapture.startRecordingToFile()
        if (file == null) {
            _liveState.update {
                it.copy(errorMessage = getApplication<Application>().getString(R.string.err_create_audio_file))
            }
            return
        }

        val startMs = System.currentTimeMillis()
        _liveState.update {
            it.copy(isRecording = true, recordingElapsedMs = 0L, errorMessage = null)
        }

        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            while (isActive && _liveState.value.isRecording) {
                _liveState.update { it.copy(recordingElapsedMs = System.currentTimeMillis() - startMs) }
                delay(100L)
            }
        }
    }

    fun stopAndSaveRecording(onSaved: ((Long) -> Unit)? = null) {
        if (!_liveState.value.isRecording) return
        recordingTimerJob?.cancel()
        recordingTimerJob = null
        _liveState.update { it.copy(isRecording = false, recordingElapsedMs = 0L) }

        val completed = audioCapture.stopRecording() ?: return
        val preset = activePreset.value

        viewModelScope.launch {
            val clipId = withContext(Dispatchers.Default) {
                val summary = VoiceSpecAnalyzer.analyzeRecording(
                    frames = completed.frames,
                    durationMs = completed.durationMs,
                    targetPitchMinHz = preset.pitchMinHz,
                    targetPitchMaxHz = preset.pitchMaxHz
                )
                val timestamp = System.currentTimeMillis()
                val locale = Locale.getDefault()
                val titlePattern = DateFormat.getBestDateTimePattern(locale, "MMMdHHmm")
                val titleFormatter = SimpleDateFormat(titlePattern, locale)
                val appContext = getApplication<Application>()
                val defaultTitle = appContext.getString(
                    R.string.clip_default_title_format,
                    localizedPresetName(appContext, preset.name),
                    titleFormatter.format(Date(timestamp))
                )

                val entity = VoiceClipEntity(
                    title = defaultTitle,
                    notes = "",
                    createdAtEpochMs = timestamp,
                    durationMs = summary.durationMs,
                    audioFilePath = completed.file.absolutePath,
                    goalPresetName = preset.name,
                    goalMinHz = preset.pitchMinHz,
                    goalMaxHz = preset.pitchMaxHz,
                    medianPitchHz = summary.medianPitchHz,
                    meanPitchHz = summary.meanPitchHz,
                    minPitchHz = summary.minPitchHz,
                    maxPitchHz = summary.maxPitchHz,
                    pitchRangeSemitones = summary.pitchRangeSemitones,
                    pitchVariabilityHz = summary.pitchVariabilityHz,
                    inTargetZonePercent = summary.inTargetZonePercent,
                    avgBrightness = summary.avgBrightness,
                    avgCentroidHz = summary.avgCentroidHz,
                    avgF1Hz = summary.avgF1Hz,
                    avgF2Hz = summary.avgF2Hz,
                    avgF3Hz = summary.avgF3Hz,
                    avgDeltaFHz = summary.avgDeltaFHz,
                    avgVtlCm = summary.avgVtlCm,
                    avgH1H2Db = summary.avgH1H2Db,
                    avgVocalWeight = summary.avgVocalWeight,
                    voicedRatio = summary.voicedRatio,
                    pitchContourEncoded = VoiceSpecAnalyzer.encodeContour(summary.pitchContour),
                    brightnessContourEncoded = VoiceSpecAnalyzer.encodeContour(summary.brightnessContour)
                )
                repository.saveClip(entity)
            }
            _liveState.update { it.copy(lastSavedClipId = clipId) }
            onSaved?.invoke(clipId)
        }
    }

    private fun <T> appendBounded(list: List<T>, item: T, maxSize: Int): List<T> {
        val dropCount = (list.size + 1 - maxSize).coerceAtLeast(0)
        val result = ArrayList<T>((list.size - dropCount) + 1)
        for (i in dropCount until list.size) {
            result.add(list[i])
        }
        result.add(item)
        return result
    }

    private fun handleIncomingFrame(rawFrame: AcousticFrame) {
        val suppressEcho = !_liveState.value.isRecording &&
            System.currentTimeMillis() < suppressSpeakerEchoUntilMs
        val frame = if (suppressEcho && rawFrame.isVoiced) {
            rawFrame.copy(
                pitchHz = null,
                isVoiced = false
            )
        } else {
            rawFrame
        }
        _liveState.update { state ->
            val nextPitchHistory = appendBounded(state.pitchHistory, frame.pitchHz, maxHistoryPoints)
            val nextBrightnessHistory = appendBounded(
                state.brightnessHistory,
                if (frame.isVoiced) frame.resonanceBrightness else null,
                maxHistoryPoints
            )
            // Effective vocal-tract first resonance R1 = c / (4 * VTL) = Delta-F / 2 in Hz (physically >= F0)
            val frameResonanceHz = if (frame.isVoiced && frame.pitchHz != null) {
                val rawR1 = frame.deltaFHz?.div(2f) ?: frame.f1Hz
                rawR1?.let { maxOf(it, frame.pitchHz) }
            } else {
                null
            }
            val nextResonanceHzHistory = appendBounded(
                state.resonanceHzHistory,
                frameResonanceHz,
                maxHistoryPoints
            )

            val nextTrail = if (frame.isVoiced && frame.f1Hz != null && frame.f2Hz != null) {
                appendBounded(
                    state.formantTrail,
                    FormantPoint(frame.f1Hz, frame.f2Hz, frame.resonanceBrightness),
                    maxFormantTrail
                )
            } else {
                state.formantTrail
            }

            val prevVoiced = state.lastVoicedFrame
            val nextLastVoiced = if (frame.isVoiced && frame.pitchHz != null) {
                frame.copy(
                    f1Hz = frame.f1Hz ?: prevVoiced?.f1Hz,
                    f2Hz = frame.f2Hz ?: prevVoiced?.f2Hz,
                    f3Hz = frame.f3Hz ?: prevVoiced?.f3Hz,
                    apparentVtlCm = frame.apparentVtlCm ?: prevVoiced?.apparentVtlCm,
                    h1MinusH2Db = frame.h1MinusH2Db ?: prevVoiced?.h1MinusH2Db
                )
            } else {
                prevVoiced
            }

            state.copy(
                currentFrame = frame,
                lastVoicedFrame = nextLastVoiced,
                pitchHistory = nextPitchHistory,
                brightnessHistory = nextBrightnessHistory,
                resonanceHzHistory = nextResonanceHzHistory,
                formantTrail = nextTrail
            )
        }

        processOtterConversationFrame(rawFrame = rawFrame, suppressEcho = suppressEcho)
    }

    private fun processOtterConversationFrame(rawFrame: AcousticFrame, suppressEcho: Boolean) {
        val currentOtter = _otterTalkState.value
        if (!currentOtter.isTabActive || !currentOtter.autoListenEnabled || _liveState.value.isRecording) {
            return
        }
        if (suppressEcho ||
            currentOtter.phase == OtterTalkPhase.THINKING ||
            currentOtter.phase == OtterTalkPhase.OTTER_TALKING
        ) {
            return
        }

        val isCatMode = currentOtter.species == CompanionSpecies.CAT
        val step = synchronized(turnLock) {
            otterTurnTracker.onFrame(
                frame = rawFrame,
                noiseGateDb = audioCapture.noiseGateDb,
                sensitiveCatCall = isCatMode
            )
        }
        val completedCue = step.completedCue
        if (completedCue != null) {
            val delayMs = if (isCatMode && currentOtter.catParams.voice == CatVoice.MY_CAT) {
                Random.nextLong(90L, 180L)
            } else {
                Random.nextLong(180L, 320L)
            }
            launchOtterReply(
                cue = completedCue,
                preThinkDelayMs = delayMs
            )
        } else {
            val nextPhase = if (step.isUserSpeaking) {
                OtterTalkPhase.USER_SPEAKING
            } else {
                OtterTalkPhase.LISTENING_FOR_USER
            }
            _otterTalkState.update { s ->
                if (s.phase == OtterTalkPhase.THINKING || s.phase == OtterTalkPhase.OTTER_TALKING || !s.autoListenEnabled) {
                    s
                } else {
                    val startedSpeaking = s.phase != OtterTalkPhase.USER_SPEAKING &&
                        nextPhase == OtterTalkPhase.USER_SPEAKING
                    s.copy(
                        phase = nextPhase,
                        userVoiceLevel = step.normalizedLevel,
                        isTailMoving = if (startedSpeaking && isCatMode) true else s.isTailMoving
                    )
                }
            }
        }
    }

    private fun scheduleTailSettle(durationMs: Long = 2200L) {
        tailSettleJob?.cancel()
        tailSettleJob = viewModelScope.launch {
            delay(durationMs)
            _otterTalkState.update { it.copy(isTailMoving = false) }
        }
    }

    private fun launchOtterReply(cue: UserSpeechCue, preThinkDelayMs: Long) {
        otterReplyJob?.cancel()
        synchronized(turnLock) {
            otterTurnTracker.reset()
        }
        otterReplyJob = viewModelScope.launch {
            if (preThinkDelayMs > 0L) {
                _otterTalkState.update {
                    it.copy(
                        phase = OtterTalkPhase.THINKING,
                        userVoiceLevel = 0f,
                        otterMouthLevel = 0f,
                        isTailMoving = it.species == CompanionSpecies.CAT
                    )
                }
                delay(preThinkDelayMs)
            }
            val snapshot = _otterTalkState.value
            if (!snapshot.isTabActive) return@launch

            clipPlayer.stop()
            val onEnvelope: (Float) -> Unit = { env ->
                _otterTalkState.update { s ->
                    if (s.phase == OtterTalkPhase.OTTER_TALKING) {
                        s.copy(otterMouthLevel = env)
                    } else {
                        s
                    }
                }
            }
            val onReplyFinished: () -> Unit = {
                viewModelScope.launch {
                    delay(200L)
                    synchronized(turnLock) {
                        otterTurnTracker.reset()
                    }
                    _otterTalkState.update { s ->
                        s.copy(
                            otterMouthLevel = 0f,
                            userVoiceLevel = 0f,
                            phase = if (s.autoListenEnabled) {
                                OtterTalkPhase.LISTENING_FOR_USER
                            } else {
                                OtterTalkPhase.PAUSED
                            }
                        )
                    }
                }
            }

            if (snapshot.species == CompanionSpecies.CAT) {
                otterSynth.stop()
                scheduleTailSettle(2450L)

                if (snapshot.catParams.voice == CatVoice.MY_CAT && snapshot.catTailOnlyNap) {
                    catSynth.stop()
                    val tailEnvelope = List(36) { idx ->
                        val p = idx / 35.0
                        val env = kotlin.math.sin(Math.PI * p)
                        val swish = kotlin.math.abs(kotlin.math.sin(2.0 * Math.PI * 2.25 * p))
                        (0.18 + 0.82 * env * swish).toFloat().coerceIn(0f, 1f)
                    }
                    _otterTalkState.update { s ->
                        s.copy(
                            phase = OtterTalkPhase.OTTER_TALKING,
                            userVoiceLevel = 0f,
                            otterMouthLevel = 0.55f,
                            tailFlickNonce = s.tailFlickNonce + 1,
                            isTailMoving = true,
                            lastCatSyllables = listOf(com.example.audio.CatSyllableKind.PURR_MURMUR),
                            lastCatEnvelope = tailEnvelope,
                            turnCount = s.turnCount + 1
                        )
                    }
                    for (env in tailEnvelope) {
                        onEnvelope(env)
                        delay(52L)
                    }
                    onReplyFinished()
                } else {
                    val catUtterance = catSynth.playConversationReply(
                        params = snapshot.catParams,
                        cue = cue,
                        onEnvelopeLevel = onEnvelope,
                        onFinished = onReplyFinished
                    )
                    suppressSpeakerEchoUntilMs = System.currentTimeMillis() + catUtterance.durationMs + 260L
                    _otterTalkState.update { s ->
                        s.copy(
                            phase = OtterTalkPhase.OTTER_TALKING,
                            userVoiceLevel = 0f,
                            tailFlickNonce = s.tailFlickNonce + 1,
                            isTailMoving = true,
                            lastCatSyllables = catUtterance.syllables,
                            lastCatEnvelope = catUtterance.envelopeFrames,
                            turnCount = s.turnCount + 1
                        )
                    }
                }
            } else {
                catSynth.stop()
                val utterance = otterSynth.playConversationReply(
                    params = snapshot.params,
                    cue = cue,
                    onEnvelopeLevel = onEnvelope,
                    onFinished = onReplyFinished
                )
                suppressSpeakerEchoUntilMs = System.currentTimeMillis() + utterance.durationMs + 260L
                _otterTalkState.update { s ->
                    s.copy(
                        phase = OtterTalkPhase.OTTER_TALKING,
                        userVoiceLevel = 0f,
                        lastSyllables = utterance.syllables,
                        lastEnvelope = utterance.envelopeFrames,
                        turnCount = s.turnCount + 1
                    )
                }
            }
        }
    }

    fun setOtterTalkTabActive(active: Boolean) {
        synchronized(turnLock) {
            otterTurnTracker.reset()
        }
        if (!active) {
            otterReplyJob?.cancel()
            otterReplyJob = null
            if (_otterTalkState.value.phase == OtterTalkPhase.OTTER_TALKING) {
                otterSynth.stop()
                catSynth.stop()
            }
        }
        _otterTalkState.update { s ->
            s.copy(
                isTabActive = active,
                userVoiceLevel = 0f,
                otterMouthLevel = 0f,
                phase = if (s.autoListenEnabled &&
                    (_liveState.value.isMonitoring || calibrationPrefs.value.micMonitoringEnabled)
                ) {
                    OtterTalkPhase.LISTENING_FOR_USER
                } else {
                    OtterTalkPhase.PAUSED
                }
            )
        }
    }

    fun setCompanionSpecies(species: CompanionSpecies) {
        val current = _otterTalkState.value
        if (current.species == species) return
        repository.setCompanionSpeciesName(species.name)
        otterReplyJob?.cancel()
        otterReplyJob = null
        otterSynth.stop()
        catSynth.stop()
        synchronized(turnLock) {
            otterTurnTracker.reset()
        }
        _otterTalkState.update { s ->
            s.copy(
                species = species,
                userVoiceLevel = 0f,
                otterMouthLevel = 0f,
                phase = if (s.autoListenEnabled && _liveState.value.isMonitoring) {
                    OtterTalkPhase.LISTENING_FOR_USER
                } else {
                    OtterTalkPhase.PAUSED
                }
            )
        }
        val greetDurationMs = if (species == CompanionSpecies.CAT) {
            if (current.catParams.voice == CatVoice.MY_CAT && current.catTailOnlyNap) {
                0L
            } else {
                catSynth.playGreeting(current.catParams.voice)
            }
        } else {
            otterSynth.playChirp(current.params.voice)
        }
        if (greetDurationMs > 0L) {
            suppressSpeakerEchoUntilMs = System.currentTimeMillis() + greetDurationMs + 200L
        }
    }

    fun setOtterAutoListen(enabled: Boolean) {
        repository.setCompanionAutoListen(enabled)
        if (enabled) {
            repository.setMicMonitoringEnabled(true)
        }
        synchronized(turnLock) {
            otterTurnTracker.reset()
        }
        if (!enabled) {
            otterReplyJob?.cancel()
            otterReplyJob = null
        }
        _otterTalkState.update { s ->
            val nextPhase = when {
                s.phase == OtterTalkPhase.OTTER_TALKING -> OtterTalkPhase.OTTER_TALKING
                enabled -> OtterTalkPhase.LISTENING_FOR_USER
                else -> OtterTalkPhase.PAUSED
            }
            s.copy(
                autoListenEnabled = enabled,
                userVoiceLevel = 0f,
                phase = nextPhase
            )
        }
    }

    fun triggerManualOtterTalk() {
        val state = _otterTalkState.value
        val energy = if (state.species == CompanionSpecies.CAT) {
            state.catParams.excitement
        } else {
            state.params.excitement
        }
        val randomCue = UserSpeechCue(
            durationMs = Random.nextLong(650L, 1950L),
            risingIntonation = Random.nextBoolean(),
            energyNormalized = energy
        )
        launchOtterReply(cue = randomCue, preThinkDelayMs = 0L)
    }

    fun setOtterVoice(voice: OtterVoice) {
        val prev = _otterTalkState.value.params.voice
        val updated = _otterTalkState.value.params.copy(voice = voice)
        repository.setOtterParams(updated)
        _otterTalkState.update { it.copy(params = updated) }
        if (prev != voice && _otterTalkState.value.phase != OtterTalkPhase.OTTER_TALKING) {
            val durationMs = otterSynth.playChirp(voice)
            suppressSpeakerEchoUntilMs = System.currentTimeMillis() + durationMs + 180L
        }
    }

    fun setOtterPitchScale(scale: Float) {
        val updated = _otterTalkState.value.params.copy(pitchScale = scale.coerceIn(0.75f, 1.35f))
        repository.setOtterParams(updated)
        _otterTalkState.update { it.copy(params = updated) }
    }

    fun setOtterChattiness(chattiness: Float) {
        val updated = _otterTalkState.value.params.copy(chattiness = chattiness.coerceIn(0.15f, 1.0f))
        repository.setOtterParams(updated)
        _otterTalkState.update { it.copy(params = updated) }
    }

    fun setOtterExcitement(excitement: Float) {
        val updated = _otterTalkState.value.params.copy(excitement = excitement.coerceIn(0.10f, 1.0f))
        repository.setOtterParams(updated)
        _otterTalkState.update { it.copy(params = updated) }
    }

    fun setOtterMirrorProsody(mirror: Boolean) {
        val updated = _otterTalkState.value.params.copy(mirrorUserProsody = mirror)
        repository.setOtterParams(updated)
        _otterTalkState.update { it.copy(params = updated) }
    }

    fun setCatVoice(voice: CatVoice) {
        val prev = _otterTalkState.value.catParams.voice
        val updated = _otterTalkState.value.catParams.copy(voice = voice)
        repository.setCatParams(updated)
        _otterTalkState.update {
            it.copy(
                catParams = updated,
                tailFlickNonce = if (voice == CatVoice.MY_CAT) it.tailFlickNonce + 1 else it.tailFlickNonce,
                isTailMoving = voice == CatVoice.MY_CAT
            )
        }
        if (voice == CatVoice.MY_CAT) {
            scheduleTailSettle(2450L)
        }
        if (prev != voice && _otterTalkState.value.phase != OtterTalkPhase.OTTER_TALKING) {
            if (!(voice == CatVoice.MY_CAT && _otterTalkState.value.catTailOnlyNap)) {
                val durationMs = catSynth.playGreeting(voice)
                suppressSpeakerEchoUntilMs = System.currentTimeMillis() + durationMs + 200L
            }
        }
    }

    fun setCatTailOnlyNap(tailOnly: Boolean) {
        repository.setCatTailOnlyNap(tailOnly)
        _otterTalkState.update {
            it.copy(
                catTailOnlyNap = tailOnly,
                tailFlickNonce = it.tailFlickNonce + 1,
                isTailMoving = true
            )
        }
        scheduleTailSettle(2450L)
    }

    fun setCatPitchScale(scale: Float) {
        val updated = _otterTalkState.value.catParams.copy(pitchScale = scale.coerceIn(0.75f, 1.35f))
        repository.setCatParams(updated)
        _otterTalkState.update { it.copy(catParams = updated) }
    }

    fun setCatChattiness(chattiness: Float) {
        val updated = _otterTalkState.value.catParams.copy(chattiness = chattiness.coerceIn(0.15f, 1.0f))
        repository.setCatParams(updated)
        _otterTalkState.update { it.copy(catParams = updated) }
    }

    fun setCatExcitement(excitement: Float) {
        val updated = _otterTalkState.value.catParams.copy(excitement = excitement.coerceIn(0.10f, 1.0f))
        repository.setCatParams(updated)
        _otterTalkState.update { it.copy(catParams = updated) }
    }

    fun setCatPurriness(purriness: Float) {
        val updated = _otterTalkState.value.catParams.copy(purriness = purriness.coerceIn(0.0f, 1.0f))
        repository.setCatParams(updated)
        _otterTalkState.update { it.copy(catParams = updated) }
    }

    fun setCatMirrorProsody(mirror: Boolean) {
        val updated = _otterTalkState.value.catParams.copy(mirrorUserProsody = mirror)
        repository.setCatParams(updated)
        _otterTalkState.update { it.copy(catParams = updated) }
    }

    // --- Drone Generator Actions ---

    fun toggleDrone() {
        val current = _droneState.value
        if (current.isPlaying) {
            droneSynth.stop()
            _droneState.update { it.copy(isPlaying = false) }
        } else {
            clipPlayer.stop()
            droneSynth.targetFrequencyHz = current.frequencyHz
            droneSynth.timbre = current.timbre
            droneSynth.volume = current.volume
            droneSynth.start()
            _droneState.update { it.copy(isPlaying = true) }
        }
    }

    fun setDroneFrequency(hz: Float) {
        val clamped = hz.coerceIn(75f, 420f)
        droneSynth.targetFrequencyHz = clamped
        repository.setDroneFrequency(clamped, followsPreset = false)
        _droneState.update {
            it.copy(
                frequencyHz = clamped,
                followsGoalPreset = false
            )
        }
    }

    fun adjustDroneFrequency(deltaHz: Float) {
        setDroneFrequency(_droneState.value.frequencyHz + deltaHz)
    }

    fun snapDroneToGoalCenter() {
        val centerHz = activePreset.value.pitchCenterHz.coerceIn(75f, 420f)
        droneSynth.targetFrequencyHz = centerHz
        repository.setDroneFrequency(centerHz, followsPreset = true)
        _droneState.update {
            it.copy(
                frequencyHz = centerHz,
                followsGoalPreset = true
            )
        }
    }

    fun setDroneTimbre(timbre: DroneTimbre) {
        droneSynth.timbre = timbre
        repository.setDroneTimbre(timbre)
        _droneState.update { it.copy(timbre = timbre) }
    }

    fun setDroneVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1f)
        droneSynth.volume = clamped
        repository.setDroneVolume(clamped)
        _droneState.update { it.copy(volume = clamped) }
    }

    // --- Clip Replay & CRUD Actions ---

    fun togglePlayClip(clip: VoiceClipEntity) {
        if (_droneState.value.isPlaying) {
            toggleDrone()
        }
        clipPlayer.togglePlayClip(clip.id, clip.audioFilePath)
    }

    fun seekClip(clip: VoiceClipEntity, fraction: Float) {
        if (_droneState.value.isPlaying) {
            toggleDrone()
        }
        clipPlayer.seekOrPlay(clip.id, clip.audioFilePath, fraction)
    }

    fun rewindClip5s() {
        clipPlayer.rewind5Seconds()
    }

    fun stopClipPlayback() {
        clipPlayer.stop()
    }

    fun updateClipMetadata(clipId: Long, title: String, notes: String) {
        viewModelScope.launch {
            repository.updateClipMetadata(clipId, title, notes)
        }
    }

    fun deleteClip(clip: VoiceClipEntity) {
        if (playbackState.value.activeClipId == clip.id) {
            clipPlayer.stop()
        }
        viewModelScope.launch {
            repository.deleteClip(clip)
        }
    }

    // --- Goal Preset & Calibration Actions ---

    fun selectPreset(presetId: Long) {
        viewModelScope.launch {
            repository.selectPreset(presetId)
        }
    }

    fun savePreset(preset: GoalPresetEntity, selectAfterSave: Boolean = true) {
        viewModelScope.launch {
            val savedId = repository.savePreset(preset)
            if (selectAfterSave) {
                repository.selectPreset(savedId)
            }
        }
    }

    fun deleteCustomPreset(presetId: Long) {
        viewModelScope.launch {
            repository.deleteCustomPreset(presetId)
            if (calibrationPrefs.value.activePresetId == presetId) {
                presets.value.firstOrNull { it.id != presetId }?.let { fallback ->
                    repository.selectPreset(fallback.id)
                }
            }
        }
    }

    fun setNoiseGateDb(db: Float) {
        repository.setNoiseGateDb(db)
    }

    fun setSmoothingFactor(factor: Float) {
        repository.setSmoothingFactor(factor)
    }

    fun setShowNoteNames(show: Boolean) {
        repository.setShowNoteNames(show)
    }

    fun setShowTargetBand(show: Boolean) {
        repository.setShowTargetBand(show)
    }

    fun setShowResonanceOverlay(show: Boolean) {
        repository.setShowResonanceOverlay(show)
        _liveState.update { it.copy(showResonanceOverlay = show) }
    }

    fun setSelectedResonanceDrill(drillId: String) {
        repository.setSelectedResonanceDrillId(drillId)
    }

    fun onAppPaused() {
        resumeMonitoringJob?.cancel()
        resumeMonitoringJob = null
        val wasMonitoring = _liveState.value.isMonitoring || audioCapture.isRunning()
        if (_liveState.value.isRecording) {
            stopAndSaveRecording()
        }
        if (wasMonitoring) {
            shouldResumeMonitoringOnForeground = true
            audioCapture.stopMonitoring()
            _liveState.update { it.copy(isMonitoring = false) }
        }
        if (_droneState.value.isPlaying) {
            droneSynth.stop()
            _droneState.update { it.copy(isPlaying = false) }
        }
        otterReplyJob?.cancel()
        otterReplyJob = null
        tailSettleJob?.cancel()
        tailSettleJob = null
        otterSynth.stop()
        catSynth.stop()
        _otterTalkState.update { s ->
            s.copy(
                userVoiceLevel = 0f,
                otterMouthLevel = 0f,
                isTailMoving = false,
                phase = if (s.autoListenEnabled && calibrationPrefs.value.micMonitoringEnabled) {
                    OtterTalkPhase.LISTENING_FOR_USER
                } else {
                    OtterTalkPhase.PAUSED
                }
            )
        }
        clipPlayer.pause()
    }

    fun onAppResumed(hasMicPermission: Boolean) {
        if (!hasMicPermission || !calibrationPrefs.value.micMonitoringEnabled) {
            shouldResumeMonitoringOnForeground = false
            return
        }
        val needsRestart = shouldResumeMonitoringOnForeground ||
            (_liveState.value.isMonitoring && !audioCapture.isRunning())
        if (!needsRestart) return

        resumeMonitoringJob?.cancel()
        resumeMonitoringJob = viewModelScope.launch {
            // Brief settle delay so Android AudioPolicy marks the resumed app UID as active foreground
            // before opening AudioRecord (prevents silent-zero capture right after lock-screen wake).
            delay(180L)
            if (!startMonitoringInternal(forceRestart = true)) {
                delay(450L)
                startMonitoringInternal(forceRestart = true)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        resumeMonitoringJob?.cancel()
        otterReplyJob?.cancel()
        tailSettleJob?.cancel()
        audioCapture.stopMonitoring()
        droneSynth.stop()
        otterSynth.stop()
        catSynth.stop()
        clipPlayer.stop()
    }
}
