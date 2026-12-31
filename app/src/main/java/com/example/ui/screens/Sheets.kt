package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.ui.localizedPresetDescription
import com.example.ui.localizedPresetName
import com.example.ui.components.ResonaIcons
import com.example.ui.components.TargetRangeBar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalPresetsBottomSheet(
    presets: List<GoalPresetEntity>,
    activePresetId: Long,
    onSelectPreset: (Long) -> Unit,
    onSavePreset: (GoalPresetEntity) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingPreset by remember { mutableStateOf<GoalPresetEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (editingPreset != null) {
                PresetEditorForm(
                    initial = editingPreset!!,
                    onCancel = { editingPreset = null },
                    onSave = { updated ->
                        onSavePreset(updated)
                        editingPreset = null
                    }
                )
            } else {
                val defaultCustomName = stringResource(R.string.preset_default_custom_name)
                val defaultCustomDesc = stringResource(R.string.preset_default_custom_desc)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.presets_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = {
                            editingPreset = GoalPresetEntity(
                                id = 0L,
                                name = defaultCustomName,
                                isBuiltIn = false,
                                pitchMinHz = 155f,
                                pitchMaxHz = 215f,
                                targetBrightnessMin = 0.45f,
                                targetBrightnessMax = 0.78f,
                                description = defaultCustomDesc
                            )
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_custom_preset_button")
                    ) {
                        Icon(
                            imageVector = ResonaIcons.Add,
                            contentDescription = stringResource(R.string.cd_add_preset),
                            modifier = Modifier.size(ResonaIcons.StandardSize)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.presets_custom_button))
                    }
                }

                presets.forEach { preset ->
                    val isSelected = preset.id == activePresetId
                    val displayName = localizedPresetName(preset)
                    val displayDesc = localizedPresetDescription(preset)
                    Surface(
                        onClick = {
                            onSelectPreset(preset.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_option_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) ResonaIcons.CheckCircle else ResonaIcons.RadioUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(ResonaIcons.StandardSize)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${preset.pitchMinHz.roundToInt()}-${preset.pitchMaxHz.roundToInt()} Hz",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TargetRangeBar(
                                        range = preset.targetBrightnessMin..preset.targetBrightnessMax,
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        contentDesc = stringResource(R.string.cd_target_resonance_range),
                                        modifier = Modifier.width(64.dp)
                                    )
                                }
                                if (displayDesc.isNotBlank()) {
                                    Text(
                                        text = displayDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { editingPreset = preset },
                                modifier = Modifier.testTag("edit_preset_${preset.id}")
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Edit,
                                    contentDescription = stringResource(R.string.cd_customize_preset, displayName),
                                    modifier = Modifier.size(ResonaIcons.StandardSize)
                                )
                            }
                            if (!preset.isBuiltIn) {
                                IconButton(
                                    onClick = { onDeleteCustomPreset(preset.id) },
                                    modifier = Modifier.testTag("delete_preset_${preset.id}")
                                ) {
                                    Icon(
                                        imageVector = ResonaIcons.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_preset, displayName),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(ResonaIcons.StandardSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetEditorForm(
    initial: GoalPresetEntity,
    onCancel: () -> Unit,
    onSave: (GoalPresetEntity) -> Unit
) {
    val initialDisplayName = localizedPresetName(initial)
    val initialDisplayDesc = localizedPresetDescription(initial)
    val defaultCustomName = stringResource(R.string.preset_default_custom_name)
    var name by remember(initial) { mutableStateOf(initialDisplayName) }
    var description by remember(initial) { mutableStateOf(initialDisplayDesc) }
    var pitchRange by remember(initial) { mutableStateOf(initial.pitchMinHz..initial.pitchMaxHz) }
    var brightnessRange by remember(initial) { mutableStateOf(initial.targetBrightnessMin..initial.targetBrightnessMax) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = if (initial.id == 0L) {
                stringResource(R.string.presets_custom_create)
            } else {
                stringResource(R.string.preset_editor_customize, initialDisplayName)
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.preset_editor_name)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("preset_name_input")
        )

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.preset_editor_pitch_range), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${pitchRange.start.roundToInt()} - ${pitchRange.endInclusive.roundToInt()} Hz",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            RangeSlider(
                value = pitchRange,
                onValueChange = { range ->
                    if (range.endInclusive - range.start >= 15f) {
                        pitchRange = range
                    }
                },
                valueRange = 75f..340f
            )
        }

        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.preset_editor_brightness_range), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${(brightnessRange.start * 100).roundToInt()}% - ${(brightnessRange.endInclusive * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            RangeSlider(
                value = brightnessRange,
                onValueChange = { range ->
                    if (range.endInclusive - range.start >= 0.12f) {
                        brightnessRange = range
                    }
                },
                valueRange = 0.05f..0.95f
            )
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.preset_editor_note)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
            Button(
                onClick = {
                    val trimmed = name.trim().ifBlank { defaultCustomName }
                    val trimmedDesc = description.trim()
                    val persistedName = if (initial.isBuiltIn && trimmed == initialDisplayName) {
                        initial.name
                    } else {
                        trimmed
                    }
                    val persistedDesc = if (initial.isBuiltIn && trimmedDesc == initialDisplayDesc) {
                        initial.description
                    } else {
                        trimmedDesc
                    }
                    onSave(
                        initial.copy(
                            name = persistedName,
                            description = persistedDesc,
                            pitchMinHz = pitchRange.start,
                            pitchMaxHz = pitchRange.endInclusive,
                            targetBrightnessMin = brightnessRange.start,
                            targetBrightnessMax = brightnessRange.endInclusive
                        )
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_preset_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationAndPrivacySheet(
    prefs: CalibrationPrefs,
    liveRmsDb: Float?,
    onSetNoiseGate: (Float) -> Unit,
    onSetSmoothing: (Float) -> Unit,
    onSetShowNotes: (Boolean) -> Unit,
    onSetShowTargetBand: (Boolean) -> Unit,
    onSetShowResonanceOverlay: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.calibration_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Noise Gate Calibration
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.calibration_noise_gate),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (liveRmsDb != null) {
                            stringResource(
                                R.string.calibration_noise_gate_live,
                                prefs.noiseGateDb.roundToInt(),
                                liveRmsDb.roundToInt()
                            )
                        } else {
                            "${prefs.noiseGateDb.roundToInt()} dB"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = prefs.noiseGateDb,
                    onValueChange = onSetNoiseGate,
                    valueRange = -65f..-20f,
                    modifier = Modifier.testTag("calibration_noise_gate_slider")
                )
                Text(
                    text = stringResource(R.string.calibration_noise_gate_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Pitch Smoothing
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.calibration_smoothing),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${(prefs.smoothingFactor * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = prefs.smoothingFactor,
                    onValueChange = onSetSmoothing,
                    valueRange = 0f..0.75f,
                    modifier = Modifier.testTag("calibration_smoothing_slider")
                )
            }

            // Display Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.calibration_show_notes),
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(
                    checked = prefs.showNoteNames,
                    onCheckedChange = onSetShowNotes,
                    modifier = Modifier.testTag("calibration_show_notes_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.calibration_show_band),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = prefs.showTargetBand,
                    onCheckedChange = onSetShowTargetBand,
                    modifier = Modifier.testTag("calibration_show_band_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.calibration_show_resonance),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = prefs.showResonanceOverlay,
                    onCheckedChange = onSetShowResonanceOverlay,
                    modifier = Modifier.testTag("calibration_show_resonance_switch")
                )
            }

            // Zero-Telemetry Privacy Audit Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = ResonaIcons.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(ResonaIcons.StandardSize)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_audit_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.privacy_audit_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
