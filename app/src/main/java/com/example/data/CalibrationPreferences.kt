package com.example.data

import android.content.Context
import com.example.audio.CatSynthParams
import com.example.audio.CatVoice
import com.example.audio.DroneTimbre
import com.example.audio.OtterSynthParams
import com.example.audio.OtterVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalibrationPrefs(
    val activePresetId: Long = 1L,
    val noiseGateDb: Float = -46f,
    val smoothingFactor: Float = 0.35f,
    val showNoteNames: Boolean = true,
    val showTargetBand: Boolean = true,
    val showResonanceOverlay: Boolean = true,
    val micMonitoringEnabled: Boolean = true,
    val selectedResonanceDrillId: String = "bright_slide",
    val droneFrequencyHz: Float = 210f,
    val droneFollowsPreset: Boolean = true,
    val droneTimbre: DroneTimbre = DroneTimbre.WARM_HUM,
    val droneVolume: Float = 0.55f,
    val companionSpeciesName: String = "CAT",
    val companionAutoListen: Boolean = true,
    val otterParams: OtterSynthParams = OtterSynthParams(),
    val catParams: CatSynthParams = CatSynthParams(),
    val catTailOnlyNap: Boolean = false
)

/**
 * Zero-dependency SharedPreferences store for unified cross-section calibration and studio settings.
 */
class CalibrationPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "resona_calibration",
        Context.MODE_PRIVATE
    )

    private object Keys {
        const val ACTIVE_PRESET_ID = "active_preset_id"
        const val NOISE_GATE_DB = "noise_gate_db"
        const val SMOOTHING_FACTOR = "smoothing_factor"
        const val SHOW_NOTE_NAMES = "show_note_names"
        const val SHOW_TARGET_BAND = "show_target_band"
        const val SHOW_RESONANCE_OVERLAY = "show_resonance_overlay"
        const val MIC_MONITORING_ENABLED = "mic_monitoring_enabled"
        const val SELECTED_DRILL_ID = "selected_resonance_drill_id"

        const val DRONE_FREQUENCY_HZ = "drone_frequency_hz"
        const val DRONE_FOLLOWS_PRESET = "drone_follows_preset"
        const val DRONE_TIMBRE = "drone_timbre"
        const val DRONE_VOLUME = "drone_volume"

        const val COMPANION_SPECIES = "companion_species"
        const val COMPANION_AUTO_LISTEN = "companion_auto_listen"

        const val OTTER_VOICE = "otter_voice"
        const val OTTER_PITCH_SCALE = "otter_pitch_scale"
        const val OTTER_CHATTINESS = "otter_chattiness"
        const val OTTER_EXCITEMENT = "otter_excitement"
        const val OTTER_MIRROR_PROSODY = "otter_mirror_prosody"

        const val CAT_VOICE = "cat_voice"
        const val CAT_PITCH_SCALE = "cat_pitch_scale"
        const val CAT_CHATTINESS = "cat_chattiness"
        const val CAT_EXCITEMENT = "cat_excitement"
        const val CAT_PURRINESS = "cat_purriness"
        const val CAT_MIRROR_PROSODY = "cat_mirror_prosody"
        const val CAT_TAIL_ONLY_NAP = "cat_tail_only_nap"
    }

    private val _prefsFlow = MutableStateFlow(readCurrent())
    val prefsFlow: StateFlow<CalibrationPrefs> = _prefsFlow.asStateFlow()

    private fun readCurrent(): CalibrationPrefs {
        val defaultOtter = OtterSynthParams()
        val defaultCat = CatSynthParams()

        val droneTimbre = prefs.getString(Keys.DRONE_TIMBRE, DroneTimbre.WARM_HUM.name)
            ?.let { raw -> DroneTimbre.entries.firstOrNull { it.name == raw } }
            ?: DroneTimbre.WARM_HUM

        val otterVoice = prefs.getString(Keys.OTTER_VOICE, defaultOtter.voice.name)
            ?.let { raw -> OtterVoice.entries.firstOrNull { it.name == raw } }
            ?: defaultOtter.voice

        val catVoice = prefs.getString(Keys.CAT_VOICE, defaultCat.voice.name)
            ?.let { raw -> CatVoice.entries.firstOrNull { it.name == raw } }
            ?: defaultCat.voice

        return CalibrationPrefs(
            activePresetId = prefs.getLong(Keys.ACTIVE_PRESET_ID, 1L),
            noiseGateDb = prefs.getFloat(Keys.NOISE_GATE_DB, -46f).coerceIn(-65f, -20f),
            smoothingFactor = prefs.getFloat(Keys.SMOOTHING_FACTOR, 0.35f).coerceIn(0f, 0.8f),
            showNoteNames = prefs.getBoolean(Keys.SHOW_NOTE_NAMES, true),
            showTargetBand = prefs.getBoolean(Keys.SHOW_TARGET_BAND, true),
            showResonanceOverlay = prefs.getBoolean(Keys.SHOW_RESONANCE_OVERLAY, true),
            micMonitoringEnabled = prefs.getBoolean(Keys.MIC_MONITORING_ENABLED, true),
            selectedResonanceDrillId = prefs.getString(Keys.SELECTED_DRILL_ID, "bright_slide") ?: "bright_slide",
            droneFrequencyHz = prefs.getFloat(Keys.DRONE_FREQUENCY_HZ, 210f).coerceIn(75f, 420f),
            droneFollowsPreset = prefs.getBoolean(Keys.DRONE_FOLLOWS_PRESET, true),
            droneTimbre = droneTimbre,
            droneVolume = prefs.getFloat(Keys.DRONE_VOLUME, 0.55f).coerceIn(0.05f, 1f),
            companionSpeciesName = prefs.getString(Keys.COMPANION_SPECIES, "CAT") ?: "CAT",
            companionAutoListen = prefs.getBoolean(Keys.COMPANION_AUTO_LISTEN, true),
            otterParams = OtterSynthParams(
                voice = otterVoice,
                pitchScale = prefs.getFloat(Keys.OTTER_PITCH_SCALE, defaultOtter.pitchScale).coerceIn(0.75f, 1.35f),
                chattiness = prefs.getFloat(Keys.OTTER_CHATTINESS, defaultOtter.chattiness).coerceIn(0.15f, 1.0f),
                excitement = prefs.getFloat(Keys.OTTER_EXCITEMENT, defaultOtter.excitement).coerceIn(0.10f, 1.0f),
                mirrorUserProsody = prefs.getBoolean(Keys.OTTER_MIRROR_PROSODY, defaultOtter.mirrorUserProsody)
            ),
            catParams = CatSynthParams(
                voice = catVoice,
                pitchScale = prefs.getFloat(Keys.CAT_PITCH_SCALE, defaultCat.pitchScale).coerceIn(0.75f, 1.35f),
                chattiness = prefs.getFloat(Keys.CAT_CHATTINESS, defaultCat.chattiness).coerceIn(0.15f, 1.0f),
                excitement = prefs.getFloat(Keys.CAT_EXCITEMENT, defaultCat.excitement).coerceIn(0.10f, 1.0f),
                purriness = prefs.getFloat(Keys.CAT_PURRINESS, defaultCat.purriness).coerceIn(0.0f, 1.0f),
                mirrorUserProsody = prefs.getBoolean(Keys.CAT_MIRROR_PROSODY, defaultCat.mirrorUserProsody)
            ),
            catTailOnlyNap = prefs.getBoolean(Keys.CAT_TAIL_ONLY_NAP, false)
        )
    }

    fun setActivePresetId(id: Long) {
        prefs.edit().putLong(Keys.ACTIVE_PRESET_ID, id).apply()
        _prefsFlow.value = _prefsFlow.value.copy(activePresetId = id)
    }

    fun setNoiseGateDb(db: Float) {
        val clamped = db.coerceIn(-65f, -20f)
        prefs.edit().putFloat(Keys.NOISE_GATE_DB, clamped).apply()
        _prefsFlow.value = _prefsFlow.value.copy(noiseGateDb = clamped)
    }

    fun setSmoothingFactor(factor: Float) {
        val clamped = factor.coerceIn(0f, 0.8f)
        prefs.edit().putFloat(Keys.SMOOTHING_FACTOR, clamped).apply()
        _prefsFlow.value = _prefsFlow.value.copy(smoothingFactor = clamped)
    }

    fun setShowNoteNames(show: Boolean) {
        prefs.edit().putBoolean(Keys.SHOW_NOTE_NAMES, show).apply()
        _prefsFlow.value = _prefsFlow.value.copy(showNoteNames = show)
    }

    fun setShowTargetBand(show: Boolean) {
        prefs.edit().putBoolean(Keys.SHOW_TARGET_BAND, show).apply()
        _prefsFlow.value = _prefsFlow.value.copy(showTargetBand = show)
    }

    fun setShowResonanceOverlay(show: Boolean) {
        prefs.edit().putBoolean(Keys.SHOW_RESONANCE_OVERLAY, show).apply()
        _prefsFlow.value = _prefsFlow.value.copy(showResonanceOverlay = show)
    }

    fun setMicMonitoringEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(Keys.MIC_MONITORING_ENABLED, enabled).apply()
        _prefsFlow.value = _prefsFlow.value.copy(micMonitoringEnabled = enabled)
    }

    fun setSelectedResonanceDrillId(drillId: String) {
        prefs.edit().putString(Keys.SELECTED_DRILL_ID, drillId).apply()
        _prefsFlow.value = _prefsFlow.value.copy(selectedResonanceDrillId = drillId)
    }

    fun setDroneFrequency(hz: Float, followsPreset: Boolean) {
        val clamped = hz.coerceIn(75f, 420f)
        prefs.edit()
            .putFloat(Keys.DRONE_FREQUENCY_HZ, clamped)
            .putBoolean(Keys.DRONE_FOLLOWS_PRESET, followsPreset)
            .apply()
        _prefsFlow.value = _prefsFlow.value.copy(
            droneFrequencyHz = clamped,
            droneFollowsPreset = followsPreset
        )
    }

    fun setDroneTimbre(timbre: DroneTimbre) {
        prefs.edit().putString(Keys.DRONE_TIMBRE, timbre.name).apply()
        _prefsFlow.value = _prefsFlow.value.copy(droneTimbre = timbre)
    }

    fun setDroneVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1f)
        prefs.edit().putFloat(Keys.DRONE_VOLUME, clamped).apply()
        _prefsFlow.value = _prefsFlow.value.copy(droneVolume = clamped)
    }

    fun setCompanionSpeciesName(speciesName: String) {
        prefs.edit().putString(Keys.COMPANION_SPECIES, speciesName).apply()
        _prefsFlow.value = _prefsFlow.value.copy(companionSpeciesName = speciesName)
    }

    fun setCompanionAutoListen(enabled: Boolean) {
        prefs.edit().putBoolean(Keys.COMPANION_AUTO_LISTEN, enabled).apply()
        _prefsFlow.value = _prefsFlow.value.copy(companionAutoListen = enabled)
    }

    fun setOtterParams(params: OtterSynthParams) {
        val clamped = params.copy(
            pitchScale = params.pitchScale.coerceIn(0.75f, 1.35f),
            chattiness = params.chattiness.coerceIn(0.15f, 1.0f),
            excitement = params.excitement.coerceIn(0.10f, 1.0f)
        )
        prefs.edit()
            .putString(Keys.OTTER_VOICE, clamped.voice.name)
            .putFloat(Keys.OTTER_PITCH_SCALE, clamped.pitchScale)
            .putFloat(Keys.OTTER_CHATTINESS, clamped.chattiness)
            .putFloat(Keys.OTTER_EXCITEMENT, clamped.excitement)
            .putBoolean(Keys.OTTER_MIRROR_PROSODY, clamped.mirrorUserProsody)
            .apply()
        _prefsFlow.value = _prefsFlow.value.copy(otterParams = clamped)
    }

    fun setCatParams(params: CatSynthParams) {
        val clamped = params.copy(
            pitchScale = params.pitchScale.coerceIn(0.75f, 1.35f),
            chattiness = params.chattiness.coerceIn(0.15f, 1.0f),
            excitement = params.excitement.coerceIn(0.10f, 1.0f),
            purriness = params.purriness.coerceIn(0.0f, 1.0f)
        )
        prefs.edit()
            .putString(Keys.CAT_VOICE, clamped.voice.name)
            .putFloat(Keys.CAT_PITCH_SCALE, clamped.pitchScale)
            .putFloat(Keys.CAT_CHATTINESS, clamped.chattiness)
            .putFloat(Keys.CAT_EXCITEMENT, clamped.excitement)
            .putFloat(Keys.CAT_PURRINESS, clamped.purriness)
            .putBoolean(Keys.CAT_MIRROR_PROSODY, clamped.mirrorUserProsody)
            .apply()
        _prefsFlow.value = _prefsFlow.value.copy(catParams = clamped)
    }

    fun setCatTailOnlyNap(tailOnly: Boolean) {
        prefs.edit().putBoolean(Keys.CAT_TAIL_ONLY_NAP, tailOnly).apply()
        _prefsFlow.value = _prefsFlow.value.copy(catTailOnlyNap = tailOnly)
    }
}
