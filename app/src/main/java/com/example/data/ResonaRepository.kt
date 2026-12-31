package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

class ResonaRepository(
    private val db: ResonaDatabase,
    private val calibrationPreferences: CalibrationPreferences
) {
    private val _presets = MutableStateFlow<List<GoalPresetEntity>>(emptyList())
    val presets: StateFlow<List<GoalPresetEntity>> = _presets.asStateFlow()

    private val _clips = MutableStateFlow<List<VoiceClipEntity>>(emptyList())
    val clips: StateFlow<List<VoiceClipEntity>> = _clips.asStateFlow()

    val calibrationPrefs: StateFlow<CalibrationPrefs> = calibrationPreferences.prefsFlow

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (db.getPresetCount() == 0) {
            listOf(
                GoalPresetEntity(
                    name = "Feminizing",
                    isBuiltIn = true,
                    pitchMinHz = 165f,
                    pitchMaxHz = 255f,
                    targetBrightnessMin = 0.58f,
                    targetBrightnessMax = 0.92f,
                    description = "Leung et al. / Hillenbrand norms: 165-255 Hz, shorter apparent VTL (~13.8-15.2 cm), lighter H1-H2 weight."
                ),
                GoalPresetEntity(
                    name = "Androgynous",
                    isBuiltIn = true,
                    pitchMinHz = 145f,
                    pitchMaxHz = 165f,
                    targetBrightnessMin = 0.42f,
                    targetBrightnessMax = 0.65f,
                    description = "Gender-neutral crossover zone (145-165 Hz), balanced tract resonance (~15.3-16.5 cm), moderate vocal weight."
                ),
                GoalPresetEntity(
                    name = "Masculinizing",
                    isBuiltIn = true,
                    pitchMinHz = 85f,
                    pitchMaxHz = 145f,
                    targetBrightnessMin = 0.14f,
                    targetBrightnessMax = 0.46f,
                    description = "Lower F0 (85-145 Hz), larger darker vocal tract (~16.6-18.2 cm), fuller glottal closure (lower H1-H2)."
                )
            ).forEach { db.insertPreset(it) }
        }
        _presets.value = db.getAllPresets()
        _clips.value = db.getAllClips()
    }

    fun selectPreset(id: Long) = calibrationPreferences.setActivePresetId(id)

    suspend fun savePreset(preset: GoalPresetEntity): Long = withContext(Dispatchers.IO) {
        val id = if (preset.id == 0L) {
            db.insertPreset(preset)
        } else {
            db.updatePreset(preset)
            preset.id
        }
        _presets.value = db.getAllPresets()
        id
    }

    suspend fun deleteCustomPreset(id: Long) = withContext(Dispatchers.IO) {
        db.deleteCustomPreset(id)
        _presets.value = db.getAllPresets()
    }

    suspend fun saveClip(clip: VoiceClipEntity): Long = withContext(Dispatchers.IO) {
        val id = db.insertClip(clip)
        _clips.value = db.getAllClips()
        id
    }

    suspend fun updateClipMetadata(id: Long, title: String, notes: String) = withContext(Dispatchers.IO) {
        db.updateClipMetadata(id, title.trim(), notes.trim())
        _clips.value = db.getAllClips()
    }

    suspend fun deleteClip(clip: VoiceClipEntity) = withContext(Dispatchers.IO) {
        db.deleteClipById(clip.id)
        try {
            File(clip.audioFilePath).delete()
        } catch (_: Exception) {
        }
        _clips.value = db.getAllClips()
    }

    fun setNoiseGateDb(dbValue: Float) = calibrationPreferences.setNoiseGateDb(dbValue)
    fun setSmoothingFactor(factor: Float) = calibrationPreferences.setSmoothingFactor(factor)
    fun setShowNoteNames(show: Boolean) = calibrationPreferences.setShowNoteNames(show)
    fun setShowTargetBand(show: Boolean) = calibrationPreferences.setShowTargetBand(show)
    fun setShowResonanceOverlay(show: Boolean) = calibrationPreferences.setShowResonanceOverlay(show)
    fun setMicMonitoringEnabled(enabled: Boolean) = calibrationPreferences.setMicMonitoringEnabled(enabled)
    fun setSelectedResonanceDrillId(drillId: String) = calibrationPreferences.setSelectedResonanceDrillId(drillId)
    fun setDroneFrequency(hz: Float, followsPreset: Boolean) =
        calibrationPreferences.setDroneFrequency(hz, followsPreset)
    fun setDroneTimbre(timbre: com.example.audio.DroneTimbre) = calibrationPreferences.setDroneTimbre(timbre)
    fun setDroneVolume(volume: Float) = calibrationPreferences.setDroneVolume(volume)
    fun setCompanionSpeciesName(speciesName: String) = calibrationPreferences.setCompanionSpeciesName(speciesName)
    fun setCompanionAutoListen(enabled: Boolean) = calibrationPreferences.setCompanionAutoListen(enabled)
    fun setOtterParams(params: com.example.audio.OtterSynthParams) = calibrationPreferences.setOtterParams(params)
    fun setCatParams(params: com.example.audio.CatSynthParams) = calibrationPreferences.setCatParams(params)
    fun setCatTailOnlyNap(tailOnly: Boolean) = calibrationPreferences.setCatTailOnlyNap(tailOnly)
}
