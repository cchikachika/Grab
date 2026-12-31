package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Manages real-time AudioRecord capture, feeds AcousticDspEngine, and optionally tees audio
 * to a local WAV file while recording voice clips.
 *
 * Uses a monotonic session generation token and sequential job handoff (`previousJob?.join()`)
 * so rapid sleep/wake/AFK pause-resume cycles always finish releasing the old AudioRecord HAL
 * handle before opening a new one, without blocking the UI thread.
 * Automatically recovers from AudioRecord DEAD_OBJECT, stalled reads, and OS-silenced streams.
 */
class AudioCaptureController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val dspEngine = AcousticDspEngine()
    private val recorderLock = Any()
    private val recordingLock = Any()

    private var captureJob: Job? = null
    private val activeRecorder = AtomicReference<AudioRecord?>(null)
    private val sessionCounter = AtomicLong(0L)
    private val isCapturing = AtomicBoolean(false)
    private val isRecording = AtomicBoolean(false)
    private val activeWavWriter = AtomicReference<WavFileWriter?>(null)
    private var activeRecordingFile: File? = null
    private val recordedFrames = mutableListOf<AcousticFrame>()

    @Volatile
    var noiseGateDb: Float = -46f

    @Volatile
    var smoothingFactor: Float = 0.35f

    private val contourFilter = PitchContourFilter()

    fun isRunning(): Boolean = isCapturing.get() && captureJob?.isActive == true

    @SuppressLint("MissingPermission")
    fun startMonitoring(
        onFrame: (AcousticFrame) -> Unit,
        onError: (String) -> Unit,
        forceRestart: Boolean = false
    ): Boolean {
        if (!forceRestart && isRunning()) return true

        val minBuf = AudioRecord.getMinBufferSize(
            AcousticDspEngine.SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf == AudioRecord.ERROR || minBuf == AudioRecord.ERROR_BAD_VALUE) {
            onError(context.getString(R.string.err_mic_unavailable))
            return false
        }

        val previousJob = stopCaptureInternal(keepRecordingState = false)
        val bufferSize = maxOf(minBuf * 2, AcousticDspEngine.FRAME_SIZE * 4)
        val sessionId = sessionCounter.incrementAndGet()
        isCapturing.set(true)
        resetSmoothing()

        captureJob = scope.launch(Dispatchers.IO) {
            // Wait for any previous capture job to finish stop()+release() on its AudioRecord
            try {
                previousJob?.join()
            } catch (_: CancellationException) {
                return@launch
            } catch (_: Exception) {
            }

            if (!isActive || !isCapturing.get() || sessionCounter.get() != sessionId) {
                return@launch
            }

            val readChunk = ShortArray(AcousticDspEngine.HOP_SIZE)
            val rollingWindow = ShortArray(AcousticDspEngine.FRAME_SIZE)
            var currentRecorder: AudioRecord? = null
            var consecutiveFailures = 0
            var consecutiveZeroReads = 0
            var consecutiveDigitalZeroChunks = 0
            var lastSilenceRecycleMs = System.currentTimeMillis()

            try {
                while (isActive && isCapturing.get() && sessionCounter.get() == sessionId) {
                    val rec = currentRecorder ?: run {
                        val created = try {
                            createRecorder(bufferSize)
                        } catch (_: SecurityException) {
                            onError(context.getString(R.string.err_mic_permission_required))
                            return@launch
                        } catch (_: Exception) {
                            null
                        }
                        if (created == null) {
                            consecutiveFailures++
                            if (consecutiveFailures >= MAX_RECOVERY_ATTEMPTS) {
                                onError(context.getString(R.string.err_mic_unavailable_wake))
                                return@launch
                            }
                            delay(RECOVERY_BACKOFF_MS * consecutiveFailures)
                            continue
                        }
                        currentRecorder = created
                        created
                    }

                    if (!ensureRecordingStarted(rec, sessionId)) {
                        releaseRecorderSafely(rec)
                        currentRecorder = null
                        consecutiveFailures++
                        if (consecutiveFailures >= MAX_RECOVERY_ATTEMPTS) {
                            onError(context.getString(R.string.err_mic_resume_failed))
                            return@launch
                        }
                        delay(RECOVERY_BACKOFF_MS * consecutiveFailures)
                        continue
                    }

                    val read = try {
                        rec.read(readChunk, 0, readChunk.size, AudioRecord.READ_BLOCKING)
                    } catch (_: Exception) {
                        AudioRecord.ERROR_INVALID_OPERATION
                    }

                    if (sessionCounter.get() != sessionId || !isCapturing.get()) {
                        break
                    }

                    if (read < 0) {
                        // AudioServer died, audio route changed, or sleep invalidated AudioRecord
                        releaseRecorderSafely(rec)
                        currentRecorder = null
                        rollingWindow.fill(0)
                        consecutiveFailures++
                        if (consecutiveFailures >= MAX_RECOVERY_ATTEMPTS) {
                            onError(context.getString(R.string.err_audio_interrupted_resume))
                            return@launch
                        }
                        delay(RECOVERY_BACKOFF_MS * consecutiveFailures)
                        continue
                    }

                    if (read == 0) {
                        consecutiveZeroReads++
                        if (consecutiveZeroReads >= MAX_ZERO_READS ||
                            rec.recordingState != AudioRecord.RECORDSTATE_RECORDING
                        ) {
                            releaseRecorderSafely(rec)
                            currentRecorder = null
                            consecutiveZeroReads = 0
                            consecutiveFailures++
                            if (consecutiveFailures >= MAX_RECOVERY_ATTEMPTS) {
                                onError(context.getString(R.string.err_mic_stalled))
                                return@launch
                            }
                            delay(RECOVERY_BACKOFF_MS)
                        } else {
                            delay(25L)
                        }
                        continue
                    }

                    // Healthy read received
                    consecutiveFailures = 0
                    consecutiveZeroReads = 0

                    // Detect Android OS silent-mic preemption (100% exact digital zeros for ~4s)
                    // while idle-monitoring and recycle AudioRecord gracefully once per cooldown.
                    var allDigitalZero = true
                    for (i in 0 until read) {
                        if (readChunk[i].toInt() != 0) {
                            allDigitalZero = false
                            break
                        }
                    }
                    if (allDigitalZero) {
                        consecutiveDigitalZeroChunks++
                        val now = System.currentTimeMillis()
                        if (!isRecording.get() &&
                            consecutiveDigitalZeroChunks >= SILENCED_CHUNK_THRESHOLD &&
                            now - lastSilenceRecycleMs >= SILENCE_RECYCLE_COOLDOWN_MS
                        ) {
                            lastSilenceRecycleMs = now
                            consecutiveDigitalZeroChunks = 0
                            releaseRecorderSafely(rec)
                            currentRecorder = null
                            rollingWindow.fill(0)
                            delay(120L)
                            continue
                        }
                    } else {
                        consecutiveDigitalZeroChunks = 0
                    }

                    if (isRecording.get()) {
                        synchronized(recordingLock) {
                            activeWavWriter.get()?.writeSamples(readChunk, read)
                        }
                    }

                    // Slide rolling 1024-sample window by HOP_SIZE
                    if (read >= AcousticDspEngine.FRAME_SIZE) {
                        System.arraycopy(readChunk, 0, rollingWindow, 0, AcousticDspEngine.FRAME_SIZE)
                    } else {
                        val keep = AcousticDspEngine.FRAME_SIZE - read
                        System.arraycopy(rollingWindow, read, rollingWindow, 0, keep)
                        System.arraycopy(readChunk, 0, rollingWindow, keep, read)
                    }

                    val rawFrame = dspEngine.analyzeFrame(rollingWindow, noiseGateDb)
                    val smoothed = applySmoothing(rawFrame)

                    if (isRecording.get()) {
                        synchronized(recordingLock) {
                            recordedFrames.add(smoothed)
                        }
                    }

                    if (sessionCounter.get() == sessionId && isCapturing.get()) {
                        onFrame(smoothed)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                if (sessionCounter.get() == sessionId && isCapturing.get()) {
                    onError(context.getString(R.string.err_audio_interrupted))
                }
            } finally {
                currentRecorder?.let { releaseRecorderSafely(it) }
                if (sessionCounter.get() == sessionId) {
                    isCapturing.set(false)
                }
            }
        }
        return true
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(bufferSize: Int): AudioRecord? {
        synchronized(recorderLock) {
            val primary = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                AcousticDspEngine.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            val chosen = if (primary.state == AudioRecord.STATE_INITIALIZED) {
                primary
            } else {
                primary.release()
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    AcousticDspEngine.SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )
            }
            if (chosen.state != AudioRecord.STATE_INITIALIZED) {
                chosen.release()
                return null
            }
            activeRecorder.set(chosen)
            return chosen
        }
    }

    private fun ensureRecordingStarted(recorder: AudioRecord, sessionId: Long): Boolean {
        if (sessionCounter.get() != sessionId || !isCapturing.get()) return false
        synchronized(recorderLock) {
            if (sessionCounter.get() != sessionId || !isCapturing.get()) return false
            if (recorder.state != AudioRecord.STATE_INITIALIZED) return false
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) return true
            return try {
                recorder.startRecording()
                recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun releaseRecorderSafely(recorder: AudioRecord) {
        synchronized(recorderLock) {
            activeRecorder.compareAndSet(recorder, null)
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (_: Exception) {
            }
            try {
                recorder.release()
            } catch (_: Exception) {
            }
        }
    }

    fun startRecordingToFile(): File? {
        val recordingsDir = File(context.filesDir, "recordings")
        recordingsDir.mkdirs()
        val file = File(recordingsDir, "clip_${System.currentTimeMillis()}.wav")
        val writer = WavFileWriter(file, AcousticDspEngine.SAMPLE_RATE)
        return try {
            writer.start()
            synchronized(recordingLock) {
                recordedFrames.clear()
                activeRecordingFile = file
                activeWavWriter.set(writer)
                isRecording.set(true)
            }
            file
        } catch (_: Exception) {
            null
        }
    }

    data class CompletedRecording(
        val file: File,
        val durationMs: Long,
        val frames: List<AcousticFrame>
    )

    fun stopRecording(): CompletedRecording? {
        if (!isRecording.getAndSet(false)) return null
        val writer: WavFileWriter?
        val file: File?
        val framesCopy: List<AcousticFrame>
        synchronized(recordingLock) {
            writer = activeWavWriter.getAndSet(null)
            file = activeRecordingFile
            activeRecordingFile = null
            framesCopy = recordedFrames.toList()
            recordedFrames.clear()
        }
        if (writer == null || file == null) return null
        val durationMs = try {
            writer.finish()
        } catch (_: Exception) {
            0L
        }
        return CompletedRecording(file = file, durationMs = durationMs, frames = framesCopy)
    }

    fun stopMonitoring() {
        if (isRecording.get()) {
            stopRecording()?.file?.delete()
        }
        stopCaptureInternal(keepRecordingState = false)
        resetSmoothing()
    }

    private fun stopCaptureInternal(keepRecordingState: Boolean): Job? {
        sessionCounter.incrementAndGet()
        isCapturing.set(false)
        // Immediately stop the active AudioRecord so any blocked native read() unblocks right away
        val rec = activeRecorder.getAndSet(null)
        if (rec != null) {
            synchronized(recorderLock) {
                try {
                    if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        rec.stop()
                    }
                } catch (_: Exception) {
                }
            }
        }
        val oldJob = captureJob
        captureJob = null
        oldJob?.cancel()
        if (!keepRecordingState) {
            resetSmoothing()
        }
        return oldJob
    }

    private fun resetSmoothing() {
        dspEngine.resetState()
        contourFilter.reset()
    }

    private fun applySmoothing(frame: AcousticFrame): AcousticFrame {
        return contourFilter.process(frame, smoothingFactor)
    }

    companion object {
        private const val MAX_RECOVERY_ATTEMPTS = 5
        private const val MAX_ZERO_READS = 12
        private const val RECOVERY_BACKOFF_MS = 250L
        // ~170 hops * 23ms ≈ 4 seconds of continuous bit-for-bit zero PCM
        private const val SILENCED_CHUNK_THRESHOLD = 170
        private const val SILENCE_RECYCLE_COOLDOWN_MS = 10_000L
    }
}
