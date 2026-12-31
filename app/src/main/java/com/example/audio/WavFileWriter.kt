package com.example.audio

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile

/**
 * Streams 16-bit mono PCM audio frames to an app-private WAV file without requiring any storage permissions.
 */
class WavFileWriter(
    private val file: File,
    private val sampleRate: Int = AcousticDspEngine.CAPTURE_SAMPLE_RATE
) {
    private var outputStream: BufferedOutputStream? = null
    private var dataBytesWritten: Long = 0L

    fun start() {
        file.parentFile?.mkdirs()
        val fos = FileOutputStream(file)
        outputStream = BufferedOutputStream(fos, 8192)
        // Reserve 44-byte WAV header
        outputStream?.write(ByteArray(44))
        dataBytesWritten = 0L
    }

    fun writeSamples(samples: ShortArray, count: Int) {
        val out = outputStream ?: return
        val bytes = ByteArray(count * 2)
        for (i in 0 until count) {
            val s = samples[i].toInt()
            bytes[i * 2] = (s and 0xFF).toByte()
            bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
        }
        out.write(bytes)
        dataBytesWritten += bytes.size
    }

    fun finish(): Long {
        try {
            outputStream?.flush()
            outputStream?.close()
        } finally {
            outputStream = null
        }

        val totalAudioLen = dataBytesWritten
        val totalDataLen = totalAudioLen + 36L
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.writeBytes("RIFF")
            raf.writeIntLE(totalDataLen.toInt())
            raf.writeBytes("WAVE")
            raf.writeBytes("fmt ")
            raf.writeIntLE(16) // PCM chunk size
            raf.writeShortLE(1) // AudioFormat = PCM
            raf.writeShortLE(channels)
            raf.writeIntLE(sampleRate)
            raf.writeIntLE(byteRate)
            raf.writeShortLE(channels * bitsPerSample / 8)
            raf.writeShortLE(bitsPerSample)
            raf.writeBytes("data")
            raf.writeIntLE(totalAudioLen.toInt())
        }

        return (totalAudioLen * 1000L) / byteRate
    }

    private fun RandomAccessFile.writeIntLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }

    private fun RandomAccessFile.writeShortLE(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }
}
