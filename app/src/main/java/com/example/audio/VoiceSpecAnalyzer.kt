package com.example.audio

import kotlin.math.max
import kotlin.math.sqrt

object VoiceSpecAnalyzer {

    private const val MAX_CONTOUR_POINTS = 160

    fun analyzeRecording(
        frames: List<AcousticFrame>,
        durationMs: Long,
        targetPitchMinHz: Float,
        targetPitchMaxHz: Float
    ): VoiceSpecSummary {
        if (frames.isEmpty()) {
            return VoiceSpecSummary(
                durationMs = durationMs,
                medianPitchHz = 0f,
                meanPitchHz = 0f,
                minPitchHz = 0f,
                maxPitchHz = 0f,
                pitchRangeSemitones = 0f,
                pitchVariabilityHz = 0f,
                inTargetZonePercent = 0f,
                avgBrightness = 0f,
                avgCentroidHz = 0f,
                avgF1Hz = 0f,
                avgF2Hz = 0f,
                avgF3Hz = 0f,
                avgDeltaFHz = 0f,
                avgVtlCm = 0f,
                avgH1H2Db = 0f,
                avgVocalWeight = 0f,
                voicedRatio = 0f,
                pitchContour = emptyList(),
                brightnessContour = emptyList()
            )
        }

        val voicedFrames = frames.filter { it.isVoiced && it.pitchHz != null }
        val voicedRatio = voicedFrames.size.toFloat() / frames.size.toFloat()

        val sortedPitches = voicedFrames.mapNotNull { it.pitchHz }.sorted()
        val medianPitch = percentile(sortedPitches, 0.50f)
        val meanPitch = if (sortedPitches.isNotEmpty()) sortedPitches.average().toFloat() else 0f

        val minPitch = if (sortedPitches.size >= 5) percentile(sortedPitches, 0.05f) else sortedPitches.firstOrNull() ?: 0f
        val maxPitch = if (sortedPitches.size >= 5) percentile(sortedPitches, 0.95f) else sortedPitches.lastOrNull() ?: 0f
        val rangeSemitones = PitchUtils.semitonesBetween(minPitch, maxPitch)

        val stdDevHz = if (sortedPitches.size >= 2) {
            val variance = sortedPitches.sumOf { p ->
                val d = (p - meanPitch).toDouble()
                d * d
            } / sortedPitches.size
            sqrt(variance).toFloat()
        } else {
            0f
        }

        val inTargetCount = sortedPitches.count { it in targetPitchMinHz..targetPitchMaxHz }
        val inTargetPercent = if (sortedPitches.isNotEmpty()) {
            (inTargetCount.toFloat() / sortedPitches.size.toFloat()) * 100f
        } else {
            0f
        }

        val avgBrightness = if (voicedFrames.isNotEmpty()) {
            voicedFrames.map { it.resonanceBrightness }.average().toFloat()
        } else 0f

        val avgCentroid = if (voicedFrames.isNotEmpty()) {
            voicedFrames.map { it.spectralCentroidHz }.average().toFloat()
        } else 0f

        val f1List = voicedFrames.mapNotNull { it.f1Hz }
        val f2List = voicedFrames.mapNotNull { it.f2Hz }
        val f3List = voicedFrames.mapNotNull { it.f3Hz }
        val deltaFList = voicedFrames.mapNotNull { it.deltaFHz }
        val vtlList = voicedFrames.mapNotNull { it.apparentVtlCm }
        val h1H2List = voicedFrames.mapNotNull { it.h1MinusH2Db }

        val avgF1 = if (f1List.isNotEmpty()) f1List.average().toFloat() else 0f
        val avgF2 = if (f2List.isNotEmpty()) f2List.average().toFloat() else 0f
        val avgF3 = if (f3List.isNotEmpty()) f3List.average().toFloat() else 0f
        val avgDeltaF = if (deltaFList.isNotEmpty()) deltaFList.average().toFloat() else 0f
        val avgVtl = if (vtlList.isNotEmpty()) vtlList.average().toFloat() else 0f
        val avgH1H2 = if (h1H2List.isNotEmpty()) h1H2List.average().toFloat() else 0f

        val avgWeight = if (voicedFrames.isNotEmpty()) {
            voicedFrames.map { it.vocalWeight }.average().toFloat()
        } else 0f

        val (pitchContour, brightnessContour) = downsampleContours(frames)

        return VoiceSpecSummary(
            durationMs = durationMs,
            medianPitchHz = medianPitch,
            meanPitchHz = meanPitch,
            minPitchHz = minPitch,
            maxPitchHz = maxPitch,
            pitchRangeSemitones = rangeSemitones,
            pitchVariabilityHz = stdDevHz,
            inTargetZonePercent = inTargetPercent,
            avgBrightness = avgBrightness,
            avgCentroidHz = avgCentroid,
            avgF1Hz = avgF1,
            avgF2Hz = avgF2,
            avgF3Hz = avgF3,
            avgDeltaFHz = avgDeltaF,
            avgVtlCm = avgVtl,
            avgH1H2Db = avgH1H2,
            avgVocalWeight = avgWeight,
            voicedRatio = voicedRatio,
            pitchContour = pitchContour,
            brightnessContour = brightnessContour
        )
    }

    fun recomputeTargetPercent(
        pitchContour: List<Float>,
        targetPitchMinHz: Float,
        targetPitchMaxHz: Float
    ): Float {
        val voiced = pitchContour.filter { it > 0f }
        if (voiced.isEmpty()) return 0f
        val hits = voiced.count { it in targetPitchMinHz..targetPitchMaxHz }
        return (hits.toFloat() / voiced.size.toFloat()) * 100f
    }

    private fun downsampleContours(frames: List<AcousticFrame>): Pair<List<Float>, List<Float>> {
        if (frames.isEmpty()) return emptyList<Float>() to emptyList()
        val targetSize = frames.size.coerceAtMost(MAX_CONTOUR_POINTS)
        val pitchOut = ArrayList<Float>(targetSize)
        val brightOut = ArrayList<Float>(targetSize)
        val bucketSize = frames.size.toFloat() / targetSize.toFloat()

        for (i in 0 until targetSize) {
            val start = (i * bucketSize).toInt().coerceIn(0, frames.lastIndex)
            val end = max(start + 1, ((i + 1) * bucketSize).toInt().coerceAtMost(frames.size))
            val slice = frames.subList(start, end)
            val voiced = slice.filter { it.isVoiced && it.pitchHz != null }
            if (voiced.isEmpty()) {
                pitchOut.add(-1f)
                brightOut.add(-1f)
            } else {
                pitchOut.add(voiced.mapNotNull { it.pitchHz }.average().toFloat())
                brightOut.add(voiced.map { it.resonanceBrightness }.average().toFloat())
            }
        }
        return pitchOut to brightOut
    }

    private fun percentile(sorted: List<Float>, fraction: Float): Float {
        if (sorted.isEmpty()) return 0f
        if (sorted.size == 1) return sorted[0]
        val pos = fraction * (sorted.size - 1)
        val lower = pos.toInt().coerceIn(0, sorted.lastIndex)
        val upper = (lower + 1).coerceIn(0, sorted.lastIndex)
        val weight = pos - lower
        return sorted[lower] * (1f - weight) + sorted[upper] * weight
    }

    fun encodeContour(values: List<Float>): String {
        return values.joinToString(",") { v ->
            if (v < 0f) "-1" else String.format(java.util.Locale.US, "%.2f", v)
        }
    }

    fun decodeContour(encoded: String): List<Float> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(",").mapNotNull { it.trim().toFloatOrNull() }
    }
}
