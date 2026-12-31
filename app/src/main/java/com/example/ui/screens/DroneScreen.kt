package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.DroneTimbre
import com.example.audio.PitchUtils
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.ui.DroneUiState
import com.example.ui.LiveUiState
import com.example.ui.localizedName
import com.example.ui.localizedPitchMatchQuality
import com.example.ui.localizedPresetName
import com.example.ui.components.PitchMatchMeter
import com.example.ui.components.ResonaIcons
import com.example.ui.theme.LocalAcousticColors
import kotlin.math.abs
import kotlin.math.roundToInt

private data class QuickNote(val name: String, val hz: Float)

private val QUICK_NOTES = listOf(
    QuickNote("F2", 87.31f),
    QuickNote("A2", 110.00f),
    QuickNote("C3", 130.81f),
    QuickNote("E3", 164.81f),
    QuickNote("G3", 196.00f),
    QuickNote("A3", 220.00f),
    QuickNote("C4", 261.63f),
    QuickNote("D4", 293.66f),
    QuickNote("E4", 329.63f)
)

@Composable
fun DroneScreen(
    droneState: DroneUiState,
    liveState: LiveUiState,
    activePreset: GoalPresetEntity,
    calibrationPrefs: CalibrationPrefs,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onToggleDrone: () -> Unit,
    onSetFrequency: (Float) -> Unit,
    onAdjustFrequency: (Float) -> Unit,
    onSnapToGoalCenter: () -> Unit,
    onSetTimbre: (DroneTimbre) -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleMonitor: () -> Unit,
    onOpenPresets: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val scrollState = rememberScrollState()
    val (droneNote, _) = PitchUtils.hzToNoteInfo(droneState.frequencyHz)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Drone Readout & Play Control Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.drone_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        onClick = onOpenPresets,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("drone_active_preset_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ResonaIcons.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${localizedPresetName(activePreset)} · ${activePreset.pitchMinHz.roundToInt()}-${activePreset.pitchMaxHz.roundToInt()} Hz",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${droneState.frequencyHz.roundToInt()}",
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Hz",
                            style = MaterialTheme.typography.titleLarge,
                            color = acoustic.droneAccent,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        if (calibrationPrefs.showNoteNames) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = droneNote,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Slider(
                        value = droneState.frequencyHz,
                        onValueChange = onSetFrequency,
                        valueRange = 80f..400f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drone_frequency_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("80 Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("240 Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("400 Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Fine Hz Stepper Buttons (all >= 48.dp height)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(-5f to "-5 Hz", -1f to "-1 Hz", 1f to "+1 Hz", 5f to "+5 Hz").forEach { (delta, label) ->
                            OutlinedButton(
                                onClick = { onAdjustFrequency(delta) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("drone_step_${delta.toInt()}"),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Play/Stop + Snap to Goal Center
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onToggleDrone,
                            modifier = Modifier
                                .weight(1.1f)
                                .height(56.dp)
                                .testTag("drone_play_toggle_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = if (droneState.isPlaying) {
                                ButtonDefaults.buttonColors(
                                    containerColor = acoustic.droneAccent,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        ) {
                            Icon(
                                imageVector = if (droneState.isPlaying) ResonaIcons.Stop else ResonaIcons.PlayArrow,
                                contentDescription = stringResource(R.string.cd_toggle_drone),
                                modifier = Modifier.size(ResonaIcons.StandardSize)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (droneState.isPlaying) {
                                    stringResource(R.string.drone_stop)
                                } else {
                                    stringResource(R.string.drone_play)
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        FilledTonalButton(
                            onClick = onSnapToGoalCenter,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("drone_snap_goal_button"),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = ResonaIcons.TargetFocus,
                                contentDescription = null,
                                modifier = Modifier.size(ResonaIcons.StandardSize)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.drone_goal_hz, activePreset.pitchCenterHz.roundToInt()),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Quick Reference Musical Note Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(QUICK_NOTES, key = { it.name }) { note ->
                    val isSelected = abs(droneState.frequencyHz - note.hz) < 1.5f
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSetFrequency(note.hz) },
                        modifier = Modifier.testTag("drone_note_${note.name}"),
                        label = {
                            Text(
                                text = if (calibrationPrefs.showNoteNames) {
                                    "${note.name} · ${note.hz.roundToInt()}"
                                } else {
                                    "${note.hz.roundToInt()} Hz"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            // Timbre & Volume Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.drone_timbre_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DroneTimbre.entries.forEach { timbre ->
                            val selected = droneState.timbre == timbre
                            Surface(
                                onClick = { onSetTimbre(timbre) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) acoustic.droneAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drone_timbre_${timbre.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = timbre.localizedName(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = ResonaIcons.VolumeUp,
                            contentDescription = stringResource(R.string.drone_volume_label),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(ResonaIcons.StandardSize)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Slider(
                            value = droneState.volume,
                            onValueChange = onSetVolume,
                            valueRange = 0.05f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drone_volume_slider")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${(droneState.volume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Pitch Match Feedback Card (hum along with the drone)
            val voiceHz = liveState.currentFrame?.pitchHz?.takeIf {
                liveState.isMonitoring && liveState.currentFrame.isVoiced
            }
            val centsDiff = voiceHz?.let { PitchUtils.centsBetween(it, droneState.frequencyHz) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.drone_match_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    !hasMicPermission -> stringResource(R.string.drone_match_hint)
                                    !liveState.isMonitoring -> stringResource(
                                        R.string.drone_match_start_mic,
                                        droneState.frequencyHz.roundToInt()
                                    )
                                    voiceHz == null -> stringResource(R.string.drone_match_hum_prompt)
                                    else -> stringResource(
                                        R.string.drone_match_live_reading,
                                        voiceHz.roundToInt(),
                                        localizedPitchMatchQuality(centsDiff ?: 0f)
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                if (!hasMicPermission) onRequestMicPermission() else onToggleMonitor()
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("drone_match_mic_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (liveState.isMonitoring) ResonaIcons.Pause else ResonaIcons.PlayArrow,
                                contentDescription = stringResource(R.string.cd_toggle_monitor),
                                modifier = Modifier.size(ResonaIcons.StandardSize)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (liveState.isMonitoring) {
                                    stringResource(R.string.live_stop_monitor)
                                } else {
                                    stringResource(R.string.drone_match_action)
                                }
                            )
                        }
                    }

                    PitchMatchMeter(centsDiff = centsDiff)
                }
            }
        }
    }
}
