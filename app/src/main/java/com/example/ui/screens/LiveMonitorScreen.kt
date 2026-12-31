package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AcousticDspEngine
import com.example.audio.PitchUtils
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.ui.DroneUiState
import com.example.ui.LiveUiState
import com.example.ui.components.AcousticTargetRing
import com.example.ui.components.CircularRecordButton
import com.example.ui.components.FullscreenPitchGraphOverlay
import com.example.ui.components.MicPermissionCard
import com.example.ui.components.ResonaIcons
import com.example.ui.localizedPresetName
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAcousticColors
import java.util.Locale

/**
 * Fullscreen edge-to-edge acoustic line graph (70 Hz to 1000 Hz logarithmic scale).
 * Live monitoring starts automatically once microphone permission is granted.
 * Bottom control is a single centered, strictly circular pure-SVG record shutter icon with zero text.
 */
@Composable
fun LiveMonitorScreen(
    hasMicPermission: Boolean,
    micPermissionDenied: Boolean,
    onRequestMicPermission: () -> Unit,
    liveState: LiveUiState,
    droneState: DroneUiState,
    activePreset: GoalPresetEntity,
    calibrationPrefs: CalibrationPrefs,
    onRetryMonitor: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenSavedClip: (Long) -> Unit,
    onDismissSavedNotice: () -> Unit,
    onOpenPresets: () -> Unit = {},
    onResumeMonitor: () -> Unit = onRetryMonitor,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current

    if (!hasMicPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            MicPermissionCard(
                wasDenied = micPermissionDenied,
                onRequestPermission = onRequestMicPermission,
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
        return
    }

    val frame = liveState.currentFrame
    val liveVoicedFrame = frame?.takeIf { it.isVoiced && it.pitchHz != null && liveState.isMonitoring }
    // Always display the last measured numeric value when no sound is currently received
    val displayFrame = liveVoicedFrame ?: liveState.lastVoicedFrame

    val sinceLastVoicedMs = if (displayFrame != null && frame != null) {
        (frame.timestampMs - displayFrame.timestampMs).coerceAtLeast(0L)
    } else {
        Long.MAX_VALUE
    }
    // Bridge brief consonants (300ms) then let AcousticTargetRing's 650ms half-life decay smoothly
    val hasLiveRing = liveState.isMonitoring && displayFrame != null && sinceLastVoicedMs <= 300L
    val resonanceValue = displayFrame?.resonanceBrightness ?: 0f
    val resonanceTargetRange = activePreset.targetBrightnessMin..activePreset.targetBrightnessMax
    val idealWeight = (1f - (activePreset.targetBrightnessMin + activePreset.targetBrightnessMax) / 2f)
        .coerceIn(0.2f, 0.8f)
    val weightTargetRange = (idealWeight - 0.16f).coerceAtLeast(0.05f)..(idealWeight + 0.16f).coerceAtMost(0.95f)
    val vtlNumberText = displayFrame?.apparentVtlCm?.let { String.format(Locale.US, "%.1f", it) } ?: "0.0"
    val weightValue = displayFrame?.vocalWeight ?: 0f
    val h1h2NumberText = displayFrame?.h1MinusH2Db?.let { db ->
        val sign = if (db >= 0f) "+" else "-"
        "$sign${String.format(Locale.US, "%.1f", kotlin.math.abs(db))}"
    } ?: "0.0"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(acoustic.chartWell)
    ) {
        // LAYER 1: Full-contrast, fixed-anchor instrumentation HUD tucked in the high-frequency zone,
        // spaced cleanly below the top-center overlapping Hz readout and clear of the right-side Hz axis.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 66.dp, top = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Recording badge (when active) or tappable active preset pill + paused-monitor resume chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (liveState.isRecording) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = acoustic.recordingActive.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, acoustic.recordingActive.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(acoustic.recordingActive)
                            )
                            Text(
                                text = stringResource(
                                    R.string.live_rec_badge,
                                    PitchUtils.formatDuration(liveState.recordingElapsedMs)
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = acoustic.recordingActive,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onOpenPresets,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("live_active_preset_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                text = localizedPresetName(activePreset),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!liveState.isMonitoring) {
                        Surface(
                            onClick = onResumeMonitor,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("live_resume_monitor_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.live_paused_resume),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Row 2: Resonance — Fixed label | Concentric target ring & dynamic circle | Fixed right-aligned VTL number
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.live_hud_resonance),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(104.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AcousticTargetRing(
                        value = resonanceValue,
                        hasValue = hasLiveRing,
                        targetRange = resonanceTargetRange,
                        accentColor = acoustic.resonanceTrace,
                        contentDesc = stringResource(R.string.cd_resonance_ring),
                        diameter = 38.dp,
                        showTargetZone = calibrationPrefs.showTargetBand,
                        modifier = Modifier.testTag("live_resonance_ring")
                    )
                }
                Text(
                    text = vtlNumberText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 21.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(68.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "cm",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(22.dp)
                )
            }

            // Row 3: Vocal Weight — Fixed label | Concentric target ring & dynamic circle | Fixed right-aligned H1-H2 number
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.live_hud_vocal_weight),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(104.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    AcousticTargetRing(
                        value = weightValue,
                        hasValue = hasLiveRing,
                        targetRange = weightTargetRange,
                        accentColor = MaterialTheme.colorScheme.onSurface,
                        contentDesc = stringResource(R.string.cd_weight_ring),
                        diameter = 38.dp,
                        showTargetZone = calibrationPrefs.showTargetBand,
                        modifier = Modifier.testTag("live_weight_ring")
                    )
                }
                Text(
                    text = h1h2NumberText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 21.sp,
                        letterSpacing = 0.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(68.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "dB",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(22.dp)
                )
            }
        }

        // LAYER 2: Fullscreen 70-1000 Hz Logarithmic Pitch & Resonance Line Graph OVER the backdrop
        FullscreenPitchGraphOverlay(
            pitchPoints = liveState.pitchHistory,
            resonanceHzPoints = liveState.resonanceHzHistory,
            targetMinHz = activePreset.pitchMinHz,
            targetMaxHz = activePreset.pitchMaxHz,
            showTargetBand = calibrationPrefs.showTargetBand,
            showResonanceOverlay = calibrationPrefs.showResonanceOverlay,
            showNoteNames = calibrationPrefs.showNoteNames,
            droneHz = if (droneState.isPlaying) droneState.frequencyHz else null,
            minDisplayHz = 70f,
            maxDisplayHz = 1000f,
            maxSlots = AcousticDspEngine.LIVE_HISTORY_FRAMES,
            topSafePaddingDp = 16f,
            bottomSafePaddingDp = 88f,
            modifier = Modifier.fillMaxSize()
        )

        // LAYER 3: Bottom floating notices + centered pure circular SVG record button (zero text)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = liveState.lastSavedClipId != null) {
                val savedId = liveState.lastSavedClipId
                if (savedId != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.live_clip_saved),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TextButton(
                                onClick = {
                                    onDismissSavedNotice()
                                    onOpenSavedClip(savedId)
                                },
                                modifier = Modifier.testTag("view_saved_spec_button")
                            ) {
                                Text(stringResource(R.string.live_view_spec))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = liveState.errorMessage != null) {
                Surface(
                    onClick = onRetryMonitor,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveState.errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            CircularRecordButton(
                isRecording = liveState.isRecording,
                onClick = onToggleRecord,
                diameter = 68.dp,
                modifier = Modifier.testTag("live_record_toggle_button")
            )
        }
    }
}
