package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time click-free reference pitch drone generator using Android AudioTrack.
 * Supports smooth continuous frequency glides and multiple harmonic timbres.
 */
class ReferenceDroneSynthesizer(
    private val scope: CoroutineScope
) {
    companion object {
        private const val SAMPLE_RATE = 48000
        private const val CHUNK_SAMPLES = 1024
    }

    private val isPlayingFlag = AtomicBoolean(false)
    private var synthJob: Job? = null

    @Volatile
    var targetFrequencyHz: Float = 196f

    @Volatile
    var volume: Float = 0.5f

    @Volatile
    var timbre: DroneTimbre = DroneTimbre.WARM_HUM

    fun isPlaying(): Boolean = isPlayingFlag.get()

    fun start() {
        if (isPlayingFlag.getAndSet(true)) return

        synthJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, CHUNK_SAMPLES * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                isPlayingFlag.set(false)
                return@launch
            }

            val buffer = ShortArray(CHUNK_SAMPLES)
            var phase = 0.0
            var currentFreq = targetFrequencyHz.toDouble()
            var envelope = 0.0
            val fadeStep = 1.0 / (SAMPLE_RATE * 0.035) // 35ms smooth fade-in

            try {
                track.play()
                while (isActive && isPlayingFlag.get()) {
                    val destFreq = targetFrequencyHz.coerceIn(70f, 450f).toDouble()
                    val vol = volume.coerceIn(0f, 1f).toDouble()
                    val activeTimbre = timbre

                    for (i in 0 until CHUNK_SAMPLES) {
                        // Gentle per-sample frequency glide to eliminate zipper noise at 48 kHz
                        currentFreq += (destFreq - currentFreq) * 0.002
                        envelope = (envelope + fadeStep).coerceAtMost(1.0)

                        val sample = when (activeTimbre) {
                            DroneTimbre.PURE_SINE -> sin(phase)
                            DroneTimbre.WARM_HUM -> {
                                0.72 * sin(phase) +
                                    0.20 * sin(2.0 * phase) +
                                    0.08 * sin(3.0 * phase)
                            }
                            DroneTimbre.SOFT_HARMONICS -> {
                                0.56 * sin(phase) +
                                    0.24 * sin(2.0 * phase) +
                                    0.12 * sin(3.0 * phase) +
                                    0.06 * sin(4.0 * phase) +
                                    0.02 * sin(5.0 * phase)
                            }
                        }

                        val scaled = (sample * envelope * vol * 0.65 * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = scaled.toShort()

                        phase += 2.0 * PI * currentFreq / SAMPLE_RATE
                        if (phase >= 2.0 * PI) {
                            phase -= 2.0 * PI
                        }
                    }

                    track.write(buffer, 0, CHUNK_SAMPLES)
                }

                // Short fade-out chunk to prevent stop click
                for (i in 0 until CHUNK_SAMPLES) {
                    val fadeOut = 1.0 - (i.toDouble() / CHUNK_SAMPLES)
                    val s = sin(phase) * fadeOut * envelope * volume * 0.65 * Short.MAX_VALUE
                    buffer[i] = s.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    phase += 2.0 * PI * currentFreq / SAMPLE_RATE
                }
                try {
                    track.write(buffer, 0, CHUNK_SAMPLES)
                } catch (_: Exception) {
                }
            } catch (_: Exception) {
            } finally {
                isPlayingFlag.set(false)
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            }
        }
    }

    fun stop() {
        isPlayingFlag.set(false)
        synthJob?.cancel()
        synthJob = null
    }
}
