package com.example.audio

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
    val activeClipId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class VoiceClipPlayer(
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlayClip(clipId: Long, filePath: String) {
        val current = _state.value
        if (current.activeClipId == clipId && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        playNewClip(clipId, filePath)
    }

    private fun playNewClip(clipId: Long, filePath: String) {
        stop()
        val file = File(filePath)
        if (!file.exists()) return

        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0L
                    )
                    tickerJob?.cancel()
                }
            }
            mediaPlayer = mp
            mp.start()
            _state.value = PlaybackState(
                activeClipId = clipId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(1L)
            )
            startTicker()
        } catch (_: Exception) {
            stop()
        }
    }

    fun pause() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.pause()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = mp.currentPosition.toLong()
                )
            }
        } catch (_: Exception) {
        }
        tickerJob?.cancel()
    }

    fun resume() {
        try {
            mediaPlayer?.let { mp ->
                mp.start()
                _state.value = _state.value.copy(isPlaying = true)
                startTicker()
            }
        } catch (_: Exception) {
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            mediaPlayer?.let { mp ->
                val clamped = positionMs.coerceIn(0L, mp.duration.toLong().coerceAtLeast(1L))
                mp.seekTo(clamped.toInt())
                _state.value = _state.value.copy(positionMs = clamped)
            }
        } catch (_: Exception) {
        }
    }

    fun seekOrPlay(clipId: Long, filePath: String, fraction: Float) {
        val current = _state.value
        if (current.activeClipId != clipId || mediaPlayer == null) {
            playNewClip(clipId, filePath)
        }
        val dur = mediaPlayer?.duration?.toLong()?.coerceAtLeast(1L) ?: return
        seekTo((fraction.coerceIn(0f, 1f) * dur).toLong())
    }

    fun rewind5Seconds() {
        val next = (_state.value.positionMs - 5000L).coerceAtLeast(0L)
        seekTo(next)
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = PlaybackState()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (!mp.isPlaying) break
                _state.value = _state.value.copy(
                    positionMs = mp.currentPosition.toLong(),
                    durationMs = mp.duration.toLong().coerceAtLeast(1L)
                )
                delay(45L)
            }
        }
    }
}
