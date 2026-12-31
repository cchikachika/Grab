package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.CatVoice
import com.example.audio.OtterVoice
import com.example.ui.CompanionSpecies
import com.example.ui.OtterTalkPhase
import com.example.ui.OtterTalkUiState
import com.example.ui.catVoiceDrawableRes
import com.example.ui.components.ResonaIcons
import com.example.ui.otterVoiceDrawableRes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAcousticColors
import kotlin.math.roundToInt

@Composable
fun OtterTalkScreen(
    otterState: OtterTalkUiState,
    hasMicPermission: Boolean,
    isMonitoring: Boolean,
    onRequestMicPermission: () -> Unit,
    onSetSpecies: (CompanionSpecies) -> Unit,
    onSetAutoListen: (Boolean) -> Unit,
    onTriggerManualTalk: () -> Unit,
    onSetVoice: (OtterVoice) -> Unit,
    onSetPitchScale: (Float) -> Unit,
    onSetChattiness: (Float) -> Unit,
    onSetExcitement: (Float) -> Unit,
    onSetMirrorProsody: (Boolean) -> Unit,
    onSetCatVoice: (CatVoice) -> Unit,
    onSetCatPitchScale: (Float) -> Unit,
    onSetCatChattiness: (Float) -> Unit,
    onSetCatExcitement: (Float) -> Unit,
    onSetCatPurriness: (Float) -> Unit,
    onSetCatMirrorProsody: (Boolean) -> Unit,
    onSetCatTailOnlyNap: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    val scrollState = rememberScrollState()
    val isCat = otterState.species == CompanionSpecies.CAT
    val isMyNapCat = isCat && otterState.catParams.voice == CatVoice.MY_CAT

    val effectivePhase = when {
        otterState.phase == OtterTalkPhase.OTTER_TALKING -> OtterTalkPhase.OTTER_TALKING
        otterState.phase == OtterTalkPhase.THINKING -> OtterTalkPhase.THINKING
        !hasMicPermission -> OtterTalkPhase.PAUSED
        !otterState.autoListenEnabled || !isMonitoring -> OtterTalkPhase.PAUSED
        else -> otterState.phase
    }

    val statusText = when {
        effectivePhase == OtterTalkPhase.OTTER_TALKING -> stringResource(
            when {
                isMyNapCat -> R.string.cat_nap_status_tail_reply
                isCat -> R.string.cat_status_talking
                else -> R.string.otter_status_talking
            }
        )
        effectivePhase == OtterTalkPhase.THINKING -> stringResource(
            when {
                isMyNapCat -> R.string.cat_nap_status_hearing
                isCat -> R.string.cat_status_thinking
                else -> R.string.otter_status_thinking
            }
        )
        !hasMicPermission -> stringResource(
            when {
                isMyNapCat -> R.string.cat_nap_status_no_mic
                isCat -> R.string.cat_status_no_mic
                else -> R.string.otter_status_no_mic
            }
        )
        effectivePhase == OtterTalkPhase.USER_SPEAKING -> stringResource(
            if (isMyNapCat) R.string.cat_nap_status_hearing else R.string.otter_status_hearing_user
        )
        effectivePhase == OtterTalkPhase.LISTENING_FOR_USER -> stringResource(
            if (isMyNapCat) R.string.cat_nap_status_listening else R.string.otter_status_listening
        )
        else -> stringResource(R.string.otter_status_paused)
    }

    val statusAccent = when (effectivePhase) {
        OtterTalkPhase.OTTER_TALKING -> acoustic.navHaloRim
        OtterTalkPhase.THINKING -> acoustic.droneAccent
        OtterTalkPhase.USER_SPEAKING -> acoustic.inTarget
        OtterTalkPhase.LISTENING_FOR_USER -> acoustic.pitchTrace
        OtterTalkPhase.PAUSED -> MaterialTheme.colorScheme.outline
    }

    val animatedMouth by animateFloatAsState(
        targetValue = if (otterState.phase == OtterTalkPhase.OTTER_TALKING) {
            otterState.otterMouthLevel.coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "companion_mouth_env"
    )

    val animatedUserVoice by animateFloatAsState(
        targetValue = if (effectivePhase == OtterTalkPhase.USER_SPEAKING ||
            effectivePhase == OtterTalkPhase.LISTENING_FOR_USER
        ) {
            otterState.userVoiceLevel.coerceIn(0f, 1f)
        } else {
            0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "user_voice_env"
    )

    val headTiltDeg by animateFloatAsState(
        targetValue = when (effectivePhase) {
            OtterTalkPhase.THINKING -> if (isCat) -7.0f else -8.5f
            OtterTalkPhase.USER_SPEAKING -> 3.5f
            OtterTalkPhase.OTTER_TALKING -> (animatedMouth - 0.45f) * 9f
            else -> 0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "companion_head_tilt"
    )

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
            // 0. Cat / Otter Companion Switcher
            CompanionSpeciesSwitcher(
                selectedSpecies = otterState.species,
                activeCatVoice = otterState.catParams.voice,
                activeOtterVoice = otterState.params.voice,
                onSelectSpecies = onSetSpecies
            )

            // 1. Interactive Companion Conversation Stage Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Canvas(modifier = Modifier.size(8.dp)) {
                                    drawCircle(color = statusAccent)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (otterState.turnCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.otter_turns_badge, otterState.turnCount),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(
                            when {
                                isMyNapCat -> R.string.cat_nap_stage_subtitle
                                isCat -> R.string.cat_stage_subtitle
                                else -> R.string.otter_stage_subtitle
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val avatarDrawableRes = if (isCat) {
                        if (effectivePhase == OtterTalkPhase.OTTER_TALKING &&
                            otterState.catParams.voice == CatVoice.ORANGE_TABBY &&
                            animatedMouth > 0.22f
                        ) {
                            R.drawable.ic_cat_tabby_talk
                        } else {
                            catVoiceDrawableRes(otterState.catParams.voice)
                        }
                    } else {
                        if (effectivePhase == OtterTalkPhase.OTTER_TALKING &&
                            otterState.params.voice == OtterVoice.CLASSIC &&
                            animatedMouth > 0.22f
                        ) {
                            R.drawable.ic_nav_otter_talk
                        } else {
                            otterVoiceDrawableRes(otterState.params.voice)
                        }
                    }

                    val heroScale = when (effectivePhase) {
                        OtterTalkPhase.OTTER_TALKING -> 1f + 0.11f * animatedMouth
                        OtterTalkPhase.USER_SPEAKING -> 1f + 0.045f * animatedUserVoice
                        else -> 1f
                    }

                    Box(
                        modifier = Modifier
                            .size(if (isMyNapCat) 216.dp else 184.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onTriggerManualTalk
                            )
                            .testTag("otter_hero_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        val haloGold = acoustic.navHaloGlow
                        val haloRim = acoustic.navHaloRim
                        val listenGreen = acoustic.inTarget
                        val neutralRing = MaterialTheme.colorScheme.outlineVariant

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            val baseRadius = size.minDimension * 0.34f

                            if (effectivePhase == OtterTalkPhase.OTTER_TALKING) {
                                val auraR = baseRadius * (1.18f + 0.34f * animatedMouth)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        0.0f to haloGold.copy(alpha = 0.38f),
                                        0.68f to haloRim.copy(alpha = 0.22f * (0.4f + animatedMouth)),
                                        1.0f to Color.Transparent,
                                        center = center,
                                        radius = auraR
                                    ),
                                    radius = auraR,
                                    center = center
                                )
                                drawCircle(
                                    color = haloRim.copy(alpha = 0.55f),
                                    radius = baseRadius * (1.06f + 0.16f * animatedMouth),
                                    center = center,
                                    style = Stroke(width = 2.4.dp.toPx())
                                )
                                drawCircle(
                                    color = haloGold.copy(alpha = 0.36f * (0.3f + animatedMouth)),
                                    radius = baseRadius * (1.20f + 0.26f * animatedMouth),
                                    center = center,
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            } else if (effectivePhase == OtterTalkPhase.USER_SPEAKING) {
                                val listenR = baseRadius * (1.12f + 0.26f * animatedUserVoice)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        0.0f to listenGreen.copy(alpha = 0.22f),
                                        0.75f to listenGreen.copy(alpha = 0.12f),
                                        1.0f to Color.Transparent,
                                        center = center,
                                        radius = listenR
                                    ),
                                    radius = listenR,
                                    center = center
                                )
                                drawCircle(
                                    color = listenGreen.copy(alpha = 0.55f),
                                    radius = baseRadius * (1.05f + 0.18f * animatedUserVoice),
                                    center = center,
                                    style = Stroke(width = 2.2.dp.toPx())
                                )
                            } else {
                                drawCircle(
                                    color = neutralRing.copy(alpha = 0.65f),
                                    radius = baseRadius * 1.04f,
                                    center = center,
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                            }
                        }

                        if (isMyNapCat) {
                            CurledNapCatStageAvatar(
                                isHearingUserCall = effectivePhase == OtterTalkPhase.USER_SPEAKING ||
                                    effectivePhase == OtterTalkPhase.THINKING,
                                isRespondingWithTail = effectivePhase == OtterTalkPhase.OTTER_TALKING ||
                                    otterState.isTailMoving,
                                tailFlickNonce = otterState.tailFlickNonce,
                                userVoiceLevel = animatedUserVoice,
                                catMouthOrPurrLevel = animatedMouth,
                                contentDescription = stringResource(R.string.cd_cat_avatar),
                                excitement = otterState.catParams.excitement,
                                modifier = Modifier
                                    .size(148.dp)
                                    .offset(y = (-10).dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(avatarDrawableRes),
                                contentDescription = stringResource(
                                    if (isCat) R.string.cd_cat_avatar else R.string.cd_otter_avatar
                                ),
                                modifier = Modifier
                                    .size(132.dp)
                                    .graphicsLayer {
                                        scaleX = heroScale
                                        scaleY = heroScale
                                        rotationZ = headTiltDeg
                                    }
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            when {
                                isMyNapCat -> R.string.cat_nap_tap_hint
                                isCat -> R.string.cat_tap_hint
                                else -> R.string.otter_tap_hint
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isMyNapCat) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NapTailResponseModeToggle(
                            tailOnlyNap = otterState.catTailOnlyNap,
                            onSetTailOnlyNap = onSetCatTailOnlyNap
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isCat) {
                        CatPersonaSelectorRow(
                            selectedVoice = otterState.catParams.voice,
                            onSelectVoice = onSetCatVoice
                        )
                    } else {
                        OtterFamilyRosterGrid(
                            selectedVoice = otterState.params.voice,
                            onSelectVoice = onSetVoice
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Primary Controls: Auto-Listen Toggle (or Allow Mic) + Meow / Chatter Now
                    val isAutoListening = otterState.autoListenEnabled && isMonitoring
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!hasMicPermission) {
                            FilledTonalButton(
                                onClick = onRequestMicPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("otter_request_mic_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.otter_action_allow_mic),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (isAutoListening) {
                            FilledTonalButton(
                                onClick = { onSetAutoListen(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("otter_auto_listen_toggle"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.otter_action_auto_listen_on),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onSetAutoListen(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("otter_auto_listen_toggle"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.otter_action_auto_listen_off),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = onTriggerManualTalk,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("otter_talk_now_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = ResonaIcons.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        isMyNapCat -> R.string.cat_action_call_name
                                        isCat -> R.string.cat_action_meow_now
                                        else -> R.string.otter_action_chatter_now
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Last Companion Utterance Envelope & Syllable Breakdown Card
            val phraseLabels = if (isCat) {
                otterState.lastCatSyllables.map { catSyllableLabel(it) }
            } else {
                otterState.lastSyllables.map { otterSyllableLabel(it) }
            }
            val phraseEnvelope = if (isCat) otterState.lastCatEnvelope else otterState.lastEnvelope

            CompanionPhraseBreakdownCard(
                title = stringResource(
                    if (isCat) R.string.cat_last_phrase_label else R.string.otter_last_phrase_label
                ),
                emptyHint = stringResource(
                    if (isCat) R.string.cat_last_phrase_empty else R.string.otter_last_phrase_empty
                ),
                syllableLabels = phraseLabels,
                envelope = phraseEnvelope,
                isTalkingNow = effectivePhase == OtterTalkPhase.OTTER_TALKING
            )

            // 3. Parameterized Bioacoustic Synthesizer Controls Card
            val activePitch = if (isCat) otterState.catParams.pitchScale else otterState.params.pitchScale
            val activeChattiness = if (isCat) otterState.catParams.chattiness else otterState.params.chattiness
            val activeExcitement = if (isCat) otterState.catParams.excitement else otterState.params.excitement
            val activeMirror = if (isCat) otterState.catParams.mirrorUserProsody else otterState.params.mirrorUserProsody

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
                        text = stringResource(R.string.otter_params_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    ParameterSliderRow(
                        label = stringResource(R.string.otter_param_pitch),
                        valueText = stringResource(
                            R.string.otter_param_pct,
                            (activePitch * 100f).roundToInt()
                        ),
                        value = activePitch,
                        valueRange = 0.75f..1.35f,
                        onValueChange = if (isCat) onSetCatPitchScale else onSetPitchScale,
                        sliderTag = "otter_pitch_slider"
                    )

                    ParameterSliderRow(
                        label = stringResource(
                            if (isCat) R.string.cat_param_meow_length else R.string.otter_param_chattiness
                        ),
                        valueText = stringResource(
                            R.string.otter_param_pct,
                            (activeChattiness * 100f).roundToInt()
                        ),
                        value = activeChattiness,
                        valueRange = 0.15f..1.0f,
                        onValueChange = if (isCat) onSetCatChattiness else onSetChattiness,
                        sliderTag = "otter_chattiness_slider"
                    )

                    ParameterSliderRow(
                        label = stringResource(R.string.otter_param_excitement),
                        valueText = stringResource(
                            R.string.otter_param_pct,
                            (activeExcitement * 100f).roundToInt()
                        ),
                        value = activeExcitement,
                        valueRange = 0.10f..1.0f,
                        onValueChange = if (isCat) onSetCatExcitement else onSetExcitement,
                        sliderTag = "otter_excitement_slider"
                    )

                    if (isCat) {
                        ParameterSliderRow(
                            label = stringResource(R.string.cat_param_purriness),
                            valueText = stringResource(
                                R.string.otter_param_pct,
                                (otterState.catParams.purriness * 100f).roundToInt()
                            ),
                            value = otterState.catParams.purriness,
                            valueRange = 0.0f..1.0f,
                            onValueChange = onSetCatPurriness,
                            sliderTag = "cat_purriness_slider"
                        )
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    val onToggleMirror = if (isCat) onSetCatMirrorProsody else onSetMirrorProsody
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                role = Role.Switch,
                                onClick = { onToggleMirror(!activeMirror) }
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.otter_param_mirror_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    if (isCat) R.string.cat_param_mirror_sub else R.string.otter_param_mirror_sub
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = activeMirror,
                            onCheckedChange = onToggleMirror,
                            modifier = Modifier.testTag("otter_mirror_prosody_switch")
                        )
                    }
                }
            }
        }
    }
}
