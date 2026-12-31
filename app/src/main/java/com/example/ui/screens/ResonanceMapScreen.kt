package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.ui.LiveUiState
import com.example.ui.components.MicPermissionCard
import com.example.ui.components.ResonaIcons
import com.example.ui.components.TargetRangeBar
import com.example.ui.components.VowelResonanceMapCanvas
import com.example.ui.localizedPresetName
import kotlin.math.roundToInt

private data class ResonanceDrill(
    val id: String,
    val titleRes: Int,
    val cueRes: Int,
    val tipRes: Int,
    val targetVowels: Set<String>
)

private val RESONANCE_DRILLS = listOf(
    ResonanceDrill(
        id = "bright_slide",
        titleRes = R.string.drill_bright_slide_title,
        cueRes = R.string.drill_bright_slide_cue,
        tipRes = R.string.drill_bright_slide_tip,
        targetVowels = setOf("/u/", "/i/")
    ),
    ResonanceDrill(
        id = "forward_e",
        titleRes = R.string.drill_forward_e_title,
        cueRes = R.string.drill_forward_e_cue,
        tipRes = R.string.drill_forward_e_tip,
        targetVowels = setOf("/e/", "/i/")
    ),
    ResonanceDrill(
        id = "open_bright",
        titleRes = R.string.drill_open_bright_title,
        cueRes = R.string.drill_open_bright_cue,
        tipRes = R.string.drill_open_bright_tip,
        targetVowels = setOf("/ae/", "/a/")
    ),
    ResonanceDrill(
        id = "dark_expand",
        titleRes = R.string.drill_dark_expand_title,
        cueRes = R.string.drill_dark_expand_cue,
        tipRes = R.string.drill_dark_expand_tip,
        targetVowels = setOf("/i/", "/u/")
    )
)

@Composable
fun ResonanceMapScreen(
    hasMicPermission: Boolean,
    micPermissionDenied: Boolean,
    onRequestMicPermission: () -> Unit,
    liveState: LiveUiState,
    activePreset: GoalPresetEntity,
    calibrationPrefs: CalibrationPrefs,
    onToggleMonitor: () -> Unit,
    onClearTrail: () -> Unit,
    onSelectDrill: (String) -> Unit,
    onOpenPresets: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val selectedDrill = RESONANCE_DRILLS.firstOrNull {
        it.id == calibrationPrefs.selectedResonanceDrillId
    } ?: RESONANCE_DRILLS.first()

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
            if (!hasMicPermission) {
                MicPermissionCard(
                    wasDenied = micPermissionDenied,
                    onRequestPermission = onRequestMicPermission
                )
            } else {
                // Header with live toggle and clear trail
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.res_map_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.res_map_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onToggleMonitor,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("resonance_monitor_toggle"),
                        contentPadding = PaddingValues(horizontal = 14.dp)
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
                                stringResource(R.string.res_listen)
                            }
                        )
                    }
                }

                // Shared Active Goal Preset & Target Resonance Bar
                Surface(
                    onClick = onOpenPresets,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resonance_active_preset_chip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = ResonaIcons.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = localizedPresetName(activePreset),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (calibrationPrefs.showTargetBand) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.res_target_brightness_fmt,
                                        (activePreset.targetBrightnessMin * 100).roundToInt(),
                                        (activePreset.targetBrightnessMax * 100).roundToInt()
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                TargetRangeBar(
                                    range = activePreset.targetBrightnessMin..activePreset.targetBrightnessMax,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    contentDesc = stringResource(R.string.cd_target_resonance_range),
                                    modifier = Modifier.width(56.dp)
                                )
                            }
                        }
                    }
                }

                // Live 2D F1/F2 Vowel Map (spacious height, unclamped points)
                VowelResonanceMapCanvas(
                    trail = liveState.formantTrail,
                    highlightedVowels = selectedDrill.targetVowels,
                    showTargetBand = calibrationPrefs.showTargetBand,
                    targetBrightnessMid = (activePreset.targetBrightnessMin + activePreset.targetBrightnessMax) * 0.5f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )

                // Legend for Hillenbrand (1995) reference vowel spaces
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.res_legend_bright),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.res_legend_dark),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live F1 / F2 / F3 & Apparent VTL numeric tiles (hold last measured values when silent)
                val frame = liveState.currentFrame?.takeIf { it.isVoiced && liveState.isMonitoring }
                    ?: liveState.lastVoicedFrame
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormantMetricTile(
                        label = stringResource(R.string.res_tile_f1),
                        value = frame?.f1Hz?.let { "${it.roundToInt()} Hz" } ?: "000 Hz",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    FormantMetricTile(
                        label = stringResource(R.string.res_tile_f2),
                        value = frame?.f2Hz?.let { "${it.roundToInt()} Hz" } ?: "000 Hz",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    FormantMetricTile(
                        label = stringResource(R.string.res_tile_f3),
                        value = frame?.f3Hz?.let { "${it.roundToInt()} Hz" } ?: "000 Hz",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    FormantMetricTile(
                        label = stringResource(R.string.res_tile_vtl),
                        value = frame?.apparentVtlCm?.let {
                            String.format(java.util.Locale.US, "%.1f cm", it)
                        } ?: "0.0 cm",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onClearTrail,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("resonance_clear_trail_button")
                    ) {
                        Icon(
                            imageVector = ResonaIcons.ClearTrail,
                            contentDescription = null,
                            modifier = Modifier.size(ResonaIcons.StandardSize)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.res_clear_trail))
                    }
                }

                // Interactive Resonance Shaping Drills
                Text(
                    text = stringResource(R.string.res_drills_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(RESONANCE_DRILLS, key = { it.id }) { drill ->
                        FilterChip(
                            selected = selectedDrill.id == drill.id,
                            onClick = { onSelectDrill(drill.id) },
                            modifier = Modifier.testTag("drill_chip_${drill.id}"),
                            label = { Text(stringResource(drill.titleRes)) }
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(selectedDrill.cueRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(selectedDrill.tipRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormantMetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
