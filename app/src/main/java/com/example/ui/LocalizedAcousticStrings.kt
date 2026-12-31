package com.example.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.audio.DroneTimbre
import com.example.data.GoalPresetEntity
import kotlin.math.abs
import kotlin.math.roundToInt

private const val RAW_FEMINIZING_NAME = "Feminizing"
private const val RAW_ANDROGYNOUS_NAME = "Androgynous"
private const val RAW_MASCULINIZING_NAME = "Masculinizing"

private const val RAW_FEMINIZING_DESC =
    "Leung et al. / Hillenbrand norms: 165-255 Hz, shorter apparent VTL (~13.8-15.2 cm), lighter H1-H2 weight."
private const val RAW_FEMINIZING_FALLBACK_DESC =
    "Higher fundamental range with brighter oral resonance."
private const val RAW_ANDROGYNOUS_DESC =
    "Gender-neutral crossover zone (145-165 Hz), balanced tract resonance (~15.3-16.5 cm), moderate vocal weight."
private const val RAW_MASCULINIZING_DESC =
    "Lower F0 (85-145 Hz), larger darker vocal tract (~16.6-18.2 cm), fuller glottal closure (lower H1-H2)."

fun localizedPresetName(context: Context, rawName: String): String = when (rawName) {
    RAW_FEMINIZING_NAME -> context.getString(R.string.preset_feminizing_name)
    RAW_ANDROGYNOUS_NAME -> context.getString(R.string.preset_androgynous_name)
    RAW_MASCULINIZING_NAME -> context.getString(R.string.preset_masculinizing_name)
    else -> rawName
}

@Composable
fun localizedPresetName(preset: GoalPresetEntity): String =
    localizedPresetNameFromRaw(preset.name)

@Composable
fun localizedPresetNameFromRaw(rawName: String): String = when (rawName) {
    RAW_FEMINIZING_NAME -> stringResource(R.string.preset_feminizing_name)
    RAW_ANDROGYNOUS_NAME -> stringResource(R.string.preset_androgynous_name)
    RAW_MASCULINIZING_NAME -> stringResource(R.string.preset_masculinizing_name)
    else -> rawName
}

@Composable
fun localizedPresetDescription(preset: GoalPresetEntity): String = when (preset.description) {
    RAW_FEMINIZING_DESC, RAW_FEMINIZING_FALLBACK_DESC -> stringResource(R.string.preset_feminizing_desc)
    RAW_ANDROGYNOUS_DESC -> stringResource(R.string.preset_androgynous_desc)
    RAW_MASCULINIZING_DESC -> stringResource(R.string.preset_masculinizing_desc)
    else -> preset.description
}

@Composable
fun DroneTimbre.localizedName(): String = when (this) {
    DroneTimbre.PURE_SINE -> stringResource(R.string.drone_timbre_pure_sine)
    DroneTimbre.WARM_HUM -> stringResource(R.string.drone_timbre_warm_hum)
    DroneTimbre.SOFT_HARMONICS -> stringResource(R.string.drone_timbre_soft_harmonics)
}

@Composable
fun localizedPitchMatchQuality(centsDiff: Float): String {
    val absCents = abs(centsDiff)
    return when {
        absCents <= 15f -> stringResource(R.string.pitch_match_locked)
        absCents <= 40f -> stringResource(R.string.pitch_match_close)
        centsDiff > 0f -> stringResource(R.string.pitch_match_sharp)
        else -> stringResource(R.string.pitch_match_flat)
    }
}

@Composable
fun localizedPitchZoneDescriptor(medianHz: Float): String = when {
    medianHz <= 0f -> stringResource(R.string.norm_f0_none)
    medianHz < 135f -> stringResource(R.string.norm_f0_masc)
    medianHz < 145f -> stringResource(R.string.norm_f0_upper_masc)
    medianHz <= 165f -> stringResource(R.string.norm_f0_andro)
    medianHz < 185f -> stringResource(R.string.norm_f0_lower_fem)
    medianHz <= 255f -> stringResource(R.string.norm_f0_fem)
    else -> stringResource(R.string.norm_f0_high)
}

@Composable
fun localizedResonanceVtlDescriptor(vtlCm: Float, deltaFHz: Float): String = when {
    vtlCm <= 0f || deltaFHz <= 0f -> stringResource(R.string.norm_vtl_insufficient)
    vtlCm >= 16.6f -> stringResource(R.string.norm_vtl_dark)
    vtlCm >= 15.3f -> stringResource(R.string.norm_vtl_neutral)
    else -> stringResource(R.string.norm_vtl_bright)
}

@Composable
fun localizedH1H2WeightDescriptor(h1H2Db: Float): String = when {
    h1H2Db >= 2.5f -> stringResource(R.string.norm_weight_light)
    h1H2Db >= -1.5f -> stringResource(R.string.norm_weight_balanced)
    else -> stringResource(R.string.norm_weight_heavy)
}

@Composable
fun localizedIntonationDescriptor(rangeSemitones: Float): String = when {
    rangeSemitones <= 0.1f -> stringResource(R.string.norm_intonation_steady)
    rangeSemitones < 3.5f -> stringResource(R.string.norm_intonation_narrow)
    rangeSemitones < 7.5f -> stringResource(R.string.norm_intonation_moderate)
    else -> stringResource(R.string.norm_intonation_expressive)
}

@Composable
fun localizedPrimaryCoachingNote(
    medianPitchHz: Float,
    avgBrightness: Float,
    avgH1H2Db: Float,
    pitchMinHz: Float,
    pitchMaxHz: Float,
    targetBrightnessMin: Float,
    targetBrightnessMax: Float
): String {
    if (medianPitchHz <= 0f) return stringResource(R.string.coach_no_voice)

    val pitchBelow = medianPitchHz < pitchMinHz
    val pitchAbove = medianPitchHz > pitchMaxHz
    val resBelow = avgBrightness < targetBrightnessMin
    val resAbove = avgBrightness > targetBrightnessMax

    return when {
        !pitchBelow && !pitchAbove && !resBelow && !resAbove ->
            stringResource(R.string.coach_all_aligned)
        !pitchBelow && !pitchAbove && resBelow ->
            stringResource(R.string.coach_res_darker)
        !pitchBelow && !pitchAbove && resAbove ->
            stringResource(R.string.coach_res_brighter)
        pitchBelow && resBelow ->
            stringResource(R.string.coach_both_below)
        pitchAbove && resAbove ->
            stringResource(R.string.coach_both_above)
        pitchBelow ->
            stringResource(R.string.coach_pitch_below, pitchMinHz.roundToInt())
        pitchAbove ->
            stringResource(R.string.coach_pitch_above, pitchMaxHz.roundToInt())
        avgH1H2Db < -2f && targetBrightnessMin > 0.5f ->
            stringResource(R.string.coach_weight_heavy, avgH1H2Db)
        else ->
            stringResource(R.string.coach_close_to_target)
    }
}
