package com.example.data

data class GoalPresetEntity(
    val id: Long = 0L,
    val name: String,
    val isBuiltIn: Boolean = false,
    val pitchMinHz: Float,
    val pitchMaxHz: Float,
    val targetBrightnessMin: Float,
    val targetBrightnessMax: Float,
    val description: String = ""
) {
    val pitchCenterHz: Float
        get() = (pitchMinHz + pitchMaxHz) / 2f
}

data class VoiceClipEntity(
    val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val createdAtEpochMs: Long,
    val durationMs: Long,
    val audioFilePath: String,
    val goalPresetName: String,
    val goalMinHz: Float,
    val goalMaxHz: Float,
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
    val avgF3Hz: Float = 0f,
    val avgDeltaFHz: Float = 0f,
    val avgVtlCm: Float = 0f,
    val avgH1H2Db: Float = 0f,
    val avgVocalWeight: Float,
    val voicedRatio: Float,
    val pitchContourEncoded: String,
    val brightnessContourEncoded: String
)
