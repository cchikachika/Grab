package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AcousticResearchNorms
import com.example.audio.PitchUtils
import com.example.audio.PlaybackState
import com.example.audio.VoiceSpecAnalyzer
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.data.VoiceClipEntity
import com.example.ui.LiveUiState
import com.example.ui.localizedH1H2WeightDescriptor
import com.example.ui.localizedIntonationDescriptor
import com.example.ui.localizedPitchZoneDescriptor
import com.example.ui.localizedPresetName
import com.example.ui.localizedPresetNameFromRaw
import com.example.ui.localizedPrimaryCoachingNote
import com.example.ui.localizedResonanceVtlDescriptor
import com.example.ui.components.AcousticTargetRing
import com.example.ui.components.CircularRecordButton
import com.example.ui.components.PitchContourCanvas
import com.example.ui.components.ResonaIcons
import com.example.ui.theme.LocalAcousticColors
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ClipsListScreen(
    clips: List<VoiceClipEntity>,
    liveState: LiveUiState,
    playbackState: PlaybackState,
    activePreset: GoalPresetEntity,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onToggleQuickRecord: () -> Unit,
    onTogglePlayClip: (VoiceClipEntity) -> Unit,
    onSeekClip: (VoiceClipEntity, Float) -> Unit,
    onOpenClipSpec: (Long) -> Unit,
    onOpenPresets: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val locale = Locale.getDefault()
    val dateFmt = remember(locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "MMMdHHmm")
        SimpleDateFormat(pattern, locale)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Record Banner Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (liveState.isRecording) {
                                    stringResource(
                                        R.string.clips_recording_elapsed,
                                        PitchUtils.formatDuration(liveState.recordingElapsedMs)
                                    )
                                } else {
                                    stringResource(R.string.clips_record_card_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (liveState.isRecording) acoustic.recordingActive else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (liveState.isRecording) {
                                    stringResource(R.string.clips_recording_subtitle)
                                } else {
                                    stringResource(R.string.clips_record_card_subtitle)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                onClick = onOpenPresets,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("clips_active_preset_chip")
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
                                        text = "${localizedPresetName(activePreset)} · ${activePreset.pitchMinHz.roundToInt()}-${activePreset.pitchMaxHz.roundToInt()} Hz",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        CircularRecordButton(
                            isRecording = liveState.isRecording,
                            onClick = {
                                if (!hasMicPermission) onRequestMicPermission() else onToggleQuickRecord()
                            },
                            diameter = 56.dp,
                            modifier = Modifier.testTag("clips_quick_record_button")
                        )
                    }
                }
            }

            if (clips.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = ResonaIcons.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ResonaIcons.HeroSize)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(R.string.clips_empty_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.clips_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(clips, key = { it.id }) { clip ->
                    val isThisClipActive = playbackState.activeClipId == clip.id
                    val isPlayingThis = isThisClipActive && playbackState.isPlaying
                    val showProgressBar = isThisClipActive && (playbackState.isPlaying || playbackState.positionMs > 0L)
                    val currentPosMs = if (isThisClipActive) playbackState.positionMs else 0L
                    val totalDurMs = (if (isThisClipActive && playbackState.durationMs > 0L) {
                        playbackState.durationMs
                    } else {
                        clip.durationMs
                    }).coerceAtLeast(1L)
                    val clipProgress = (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f)

                    Card(
                        onClick = { onOpenClipSpec(clip.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_clip_card_${clip.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (showProgressBar) 1.5.dp else 1.dp,
                            color = if (showProgressBar) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onTogglePlayClip(clip) },
                                    modifier = Modifier.testTag("clip_play_button_${clip.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) ResonaIcons.Pause else ResonaIcons.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause_clip),
                                        modifier = Modifier.size(ResonaIcons.StandardSize)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clip.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${dateFmt.format(Date(clip.createdAtEpochMs))} · ${PitchUtils.formatDuration(clip.durationMs)} · ${localizedPresetNameFromRaw(clip.goalPresetName)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SpecChip(
                                            text = if (clip.medianPitchHz > 0f) {
                                                "${clip.medianPitchHz.roundToInt()} Hz"
                                            } else {
                                                stringResource(R.string.clips_no_voice)
                                            },
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        SpecChip(
                                            text = if (clip.avgVtlCm > 0f) {
                                                String.format(Locale.US, "%.1f cm", clip.avgVtlCm)
                                            } else {
                                                "${(clip.avgBrightness * 100).roundToInt()}%"
                                            },
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        SpecChip(
                                            text = stringResource(
                                                R.string.clips_target_pct,
                                                clip.inTargetZonePercent.roundToInt()
                                            ),
                                            color = acoustic.inTarget
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showProgressBar,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    Slider(
                                        value = clipProgress,
                                        onValueChange = { frac -> onSeekClip(clip, frac) },
                                        colors = SliderDefaults.colors(
                                            thumbColor = acoustic.pitchTrace,
                                            activeTrackColor = acoustic.pitchTrace,
                                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clip_progress_slider_${clip.id}")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = PitchUtils.formatDuration(currentPosMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = acoustic.pitchTrace
                                        )
                                        Text(
                                            text = PitchUtils.formatDuration(totalDurMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
private fun SpecChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VoiceSpecDetailScreen(
    clip: VoiceClipEntity?,
    presets: List<GoalPresetEntity>,
    activePreset: GoalPresetEntity,
    calibrationPrefs: CalibrationPrefs,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onTogglePlay: (VoiceClipEntity) -> Unit,
    onSeek: (VoiceClipEntity, Float) -> Unit,
    onRewind5s: () -> Unit,
    onSelectPreset: (Long) -> Unit,
    onSetShowResonanceOverlay: (Boolean) -> Unit,
    onUpdateMetadata: (Long, String, String) -> Unit,
    onDeleteClip: (VoiceClipEntity) -> Unit,
    onOpenPresets: () -> Unit = {},
    onOpenCalibration: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    if (clip == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.spec_not_found), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = onBack) { Text(stringResource(R.string.spec_back_to_clips)) }
            }
        }
        return
    }

    val acoustic = LocalAcousticColors.current
    val scrollState = rememberScrollState()

    val pitchContour = remember(clip.pitchContourEncoded) {
        VoiceSpecAnalyzer.decodeContour(clip.pitchContourEncoded).map { if (it > 0f) it else null }
    }
    val brightnessContour = remember(clip.brightnessContourEncoded) {
        VoiceSpecAnalyzer.decodeContour(clip.brightnessContourEncoded).map { if (it >= 0f) it else null }
    }

    val comparisonPreset = presets.firstOrNull { it.id == activePreset.id } ?: activePreset
    val compareMinHz = comparisonPreset.pitchMinHz
    val compareMaxHz = comparisonPreset.pitchMaxHz
    val comparedTargetPct = remember(clip.pitchContourEncoded, compareMinHz, compareMaxHz) {
        val rawPitch = VoiceSpecAnalyzer.decodeContour(clip.pitchContourEncoded)
        if (rawPitch.any { it > 0f }) {
            VoiceSpecAnalyzer.recomputeTargetPercent(rawPitch, compareMinHz, compareMaxHz)
        } else {
            clip.inTargetZonePercent
        }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val isThisClipActive = playbackState.activeClipId == clip.id
    val isPlaying = isThisClipActive && playbackState.isPlaying
    val currentPosMs = if (isThisClipActive) playbackState.positionMs else 0L
    val totalDurMs = (if (isThisClipActive && playbackState.durationMs > 0L) playbackState.durationMs else clip.durationMs)
        .coerceAtLeast(1L)
    val progress = (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Detail Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("spec_back_button")
                ) {
                    Icon(
                        imageVector = ResonaIcons.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clip.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${PitchUtils.formatDuration(clip.durationMs)} · ${stringResource(R.string.spec_recorded_goal_fmt, localizedPresetNameFromRaw(clip.goalPresetName))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenPresets,
                    modifier = Modifier.testTag("spec_presets_button")
                ) {
                    Icon(
                        imageVector = ResonaIcons.Tune,
                        contentDescription = stringResource(R.string.cd_goal_presets),
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                }
                IconButton(
                    onClick = onOpenCalibration,
                    modifier = Modifier.testTag("spec_calibration_button")
                ) {
                    Icon(
                        imageVector = ResonaIcons.Settings,
                        contentDescription = stringResource(R.string.cd_calibration_settings),
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                }
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("spec_edit_button")
                ) {
                    Icon(
                        imageVector = ResonaIcons.Edit,
                        contentDescription = stringResource(R.string.cd_edit_clip),
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                }
                IconButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.testTag("spec_delete_button")
                ) {
                    Icon(
                        imageVector = ResonaIcons.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_clip),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(ResonaIcons.StandardSize)
                    )
                }
            }

            // Replay & Synchronized Pitch/Resonance Contour Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.spec_replay_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FilterChip(
                            selected = calibrationPrefs.showResonanceOverlay,
                            onClick = { onSetShowResonanceOverlay(!calibrationPrefs.showResonanceOverlay) },
                            modifier = Modifier.testTag("spec_resonance_overlay_chip"),
                            label = {
                                Text(
                                    stringResource(R.string.live_hud_resonance),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }

                    PitchContourCanvas(
                        pitchPoints = pitchContour,
                        brightnessPoints = brightnessContour,
                        targetMinHz = compareMinHz,
                        targetMaxHz = compareMaxHz,
                        showTargetBand = calibrationPrefs.showTargetBand,
                        showResonanceOverlay = calibrationPrefs.showResonanceOverlay,
                        showNoteNames = calibrationPrefs.showNoteNames,
                        playbackProgress = progress,
                        isLiveHead = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )

                    Slider(
                        value = progress,
                        onValueChange = { frac -> onSeek(clip, frac) },
                        colors = SliderDefaults.colors(
                            thumbColor = acoustic.pitchTrace,
                            activeTrackColor = acoustic.pitchTrace,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spec_replay_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = PitchUtils.formatDuration(currentPosMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = onRewind5s,
                                modifier = Modifier.testTag("spec_rewind_button")
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Rewind5,
                                    contentDescription = stringResource(R.string.cd_rewind_5s),
                                    modifier = Modifier.size(ResonaIcons.StandardSize)
                                )
                            }

                            Button(
                                onClick = { onTogglePlay(clip) },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("spec_play_pause_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) ResonaIcons.Pause else ResonaIcons.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause_clip),
                                    modifier = Modifier.size(ResonaIcons.StandardSize)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isPlaying) {
                                        stringResource(R.string.live_stop_monitor)
                                    } else {
                                        stringResource(R.string.spec_replay)
                                    }
                                )
                            }
                        }

                        Text(
                            text = PitchUtils.formatDuration(totalDurMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Compare Against Any Saved Goal Preset
            if (presets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.spec_compare_goal),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets, key = { it.id }) { preset ->
                            FilterChip(
                                selected = comparisonPreset.id == preset.id,
                                onClick = { onSelectPreset(preset.id) },
                                modifier = Modifier.testTag("spec_compare_preset_${preset.id}"),
                                label = {
                                    Text("${localizedPresetName(preset)} (${preset.pitchMinHz.roundToInt()}-${preset.pitchMaxHz.roundToInt()} Hz)")
                                }
                            )
                        }
                    }
                }
            }

            // Research-Backed Multi-Factor Acoustic Alignment Card
            val compareBrightMin = comparisonPreset.targetBrightnessMin
            val compareBrightMax = comparisonPreset.targetBrightnessMax
            val alignmentScore = AcousticResearchNorms.computeGoalAlignmentScore(
                medianPitchHz = clip.medianPitchHz,
                avgBrightness = clip.avgBrightness,
                avgVocalWeight = clip.avgVocalWeight,
                pitchMinHz = compareMinHz,
                pitchMaxHz = compareMaxHz,
                targetBrightnessMin = compareBrightMin,
                targetBrightnessMax = compareBrightMax
            )
            val coachingNote = localizedPrimaryCoachingNote(
                medianPitchHz = clip.medianPitchHz,
                avgBrightness = clip.avgBrightness,
                avgH1H2Db = clip.avgH1H2Db,
                pitchMinHz = compareMinHz,
                pitchMaxHz = compareMaxHz,
                targetBrightnessMin = compareBrightMin,
                targetBrightnessMax = compareBrightMax
            )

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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.spec_profile_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.spec_profile_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = acoustic.inTarget.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = stringResource(R.string.spec_fit_score, alignmentScore),
                                style = MaterialTheme.typography.titleMedium,
                                color = acoustic.inTarget,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Text(
                        text = coachingNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.spec_factor_f0_zone,
                                    localizedPitchZoneDescriptor(clip.medianPitchHz)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.spec_factor_tract_size,
                                    localizedResonanceVtlDescriptor(clip.avgVtlCm, clip.avgDeltaFHz)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.spec_factor_glottal_weight,
                                    localizedH1H2WeightDescriptor(clip.avgH1H2Db)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.spec_factor_intonation,
                                    localizedIntonationDescriptor(clip.pitchRangeSemitones)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.spec_reference_norms),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Full Acoustic Voice Spec Breakdown Grid
            val (medianNote, _) = PitchUtils.hzToNoteInfo(clip.medianPitchHz)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_median_pitch),
                    primary = if (clip.medianPitchHz > 0f) "${clip.medianPitchHz.roundToInt()} Hz" else "--",
                    secondary = if (clip.medianPitchHz > 0f) {
                        if (calibrationPrefs.showNoteNames) {
                            stringResource(R.string.spec_metric_note_mean, medianNote, clip.meanPitchHz.roundToInt())
                        } else {
                            stringResource(R.string.spec_metric_mean_only, clip.meanPitchHz.roundToInt())
                        }
                    } else {
                        stringResource(R.string.spec_no_voiced_audio)
                    },
                    accent = acoustic.pitchTrace,
                    modifier = Modifier.weight(1f)
                )
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_in_target),
                    primary = "${comparedTargetPct.roundToInt()}%",
                    secondary = stringResource(
                        R.string.spec_metric_hz_target,
                        compareMinHz.roundToInt(),
                        compareMaxHz.roundToInt()
                    ),
                    accent = acoustic.inTarget,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_inflection),
                    primary = if (clip.maxPitchHz > 0f) "${clip.minPitchHz.roundToInt()}-${clip.maxPitchHz.roundToInt()} Hz" else "--",
                    secondary = stringResource(
                        R.string.spec_metric_semitones_sd,
                        clip.pitchRangeSemitones,
                        clip.pitchVariabilityHz
                    ),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_resonance),
                    primary = if (clip.avgVtlCm > 0f) {
                        String.format(Locale.US, "%.1f cm", clip.avgVtlCm)
                    } else "--",
                    secondary = if (clip.avgDeltaFHz > 0f) {
                        "Delta-F ${clip.avgDeltaFHz.roundToInt()} Hz"
                    } else "--",
                    accent = MaterialTheme.colorScheme.onSurface,
                    ringValue = clip.avgBrightness.takeIf { clip.medianPitchHz > 0f },
                    ringTargetRange = compareBrightMin..compareBrightMax,
                    ringContentDesc = stringResource(R.string.cd_clip_resonance_ring),
                    showRingTargetZone = calibrationPrefs.showTargetBand,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_formants),
                    primary = if (clip.avgF1Hz > 0f && clip.avgF2Hz > 0f) {
                        "${clip.avgF1Hz.roundToInt()} / ${clip.avgF2Hz.roundToInt()} / ${clip.avgF3Hz.roundToInt()}"
                    } else "--",
                    secondary = stringResource(R.string.spec_metric_formants_sub),
                    accent = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                val idealWeight = (1f - (compareBrightMin + compareBrightMax) / 2f).coerceIn(0.2f, 0.8f)
                val weightTargetRange = (idealWeight - 0.16f).coerceAtLeast(0.05f)..(idealWeight + 0.16f).coerceAtMost(0.95f)
                SpecMetricCard(
                    title = stringResource(R.string.spec_metric_weight),
                    primary = if (clip.medianPitchHz > 0f) {
                        val sign = if (clip.avgH1H2Db >= 0f) "+" else ""
                        "$sign${String.format(Locale.US, "%.1f", clip.avgH1H2Db)} dB"
                    } else "--",
                    secondary = stringResource(
                        R.string.spec_metric_voiced_pct,
                        (clip.voicedRatio * 100).roundToInt()
                    ),
                    accent = MaterialTheme.colorScheme.onSurface,
                    ringValue = clip.avgVocalWeight.takeIf { clip.medianPitchHz > 0f },
                    ringTargetRange = weightTargetRange,
                    ringContentDesc = stringResource(R.string.cd_clip_weight_ring),
                    showRingTargetZone = calibrationPrefs.showTargetBand,
                    modifier = Modifier.weight(1f)
                )
            }

            // Practice Notes Card
            Card(
                onClick = { showEditDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.spec_practice_notes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = clip.notes.ifBlank { stringResource(R.string.spec_notes_placeholder) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (clip.notes.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        var titleInput by remember(clip.title) { mutableStateOf(clip.title) }
        var notesInput by remember(clip.notes) { mutableStateOf(clip.notes) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(stringResource(R.string.spec_edit_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(stringResource(R.string.spec_edit_clip_title)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_clip_title_input")
                    )
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text(stringResource(R.string.spec_edit_notes)) },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_clip_notes_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            onUpdateMetadata(clip.id, titleInput, notesInput)
                        }
                        showEditDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.spec_delete_confirm_title)) },
            text = { Text(stringResource(R.string.spec_delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteClip(clip)
                        onBack()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SpecMetricCard(
    title: String,
    primary: String,
    secondary: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    ringValue: Float? = null,
    ringTargetRange: ClosedFloatingPointRange<Float> = 0.4f..0.7f,
    ringContentDesc: String = "",
    showRingTargetZone: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = primary,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (ringValue != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    AcousticTargetRing(
                        value = ringValue,
                        hasValue = true,
                        targetRange = ringTargetRange,
                        accentColor = accent,
                        contentDesc = ringContentDesc,
                        diameter = 32.dp,
                        showTargetZone = showRingTargetZone,
                        animateDecay = false
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
