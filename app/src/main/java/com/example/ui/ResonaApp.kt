package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.audio.CatVoice
import com.example.audio.OtterVoice
import com.example.ui.components.ResonaIcons
import com.example.ui.screens.CalibrationAndPrivacySheet
import com.example.ui.screens.ClipsListScreen
import com.example.ui.screens.DroneScreen
import com.example.ui.screens.GoalPresetsBottomSheet
import com.example.ui.screens.LiveMonitorScreen
import com.example.ui.screens.OtterTalkScreen
import com.example.ui.screens.ResonanceMapScreen
import com.example.ui.screens.VoiceSpecDetailScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAcousticColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ResonaTab(
    val routeKey: String,
    val labelRes: Int
) {
    LIVE("live", R.string.nav_live),
    RESONANCE("resonance", R.string.nav_resonance),
    DRONE("drone", R.string.nav_drone),
    OTTER("otter", R.string.nav_otter),
    CLIPS("clips", R.string.nav_clips)
}

private val NavIconSlotSize = 50.dp
private val NavOtterIconSize = 48.dp
private const val HaloSampleCount = 12

@Composable
internal fun tabDisplayLabelRes(tab: ResonaTab, companionSpecies: CompanionSpecies): Int {
    return if (tab == ResonaTab.OTTER && companionSpecies == CompanionSpecies.CAT) {
        R.string.nav_cat
    } else {
        tab.labelRes
    }
}

@Composable
private fun ResonaTabIcon(
    tab: ResonaTab,
    selected: Boolean,
    companionSpecies: CompanionSpecies,
    activeCatVoice: CatVoice,
    activeOtterVoice: OtterVoice
) {
    val acousticColors = LocalAcousticColors.current
    val haloRimColor = acousticColors.navHaloRim
    val haloGlowColor = acousticColors.navHaloGlow

    val painter: Painter = when (tab) {
        ResonaTab.LIVE -> painterResource(R.drawable.ic_nav_otter_live)
        ResonaTab.RESONANCE -> painterResource(R.drawable.ic_nav_otter_brother)
        ResonaTab.DRONE -> painterResource(R.drawable.ic_nav_otter_sister)
        ResonaTab.OTTER -> if (companionSpecies == CompanionSpecies.CAT) {
            painterResource(catVoiceDrawableRes(activeCatVoice))
        } else {
            painterResource(otterVoiceDrawableRes(activeOtterVoice))
        }
        ResonaTab.CLIPS -> painterResource(R.drawable.ic_nav_otter_scholar)
    }

    val haloProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_gold_halo"
    )

    val targetIconDp = NavOtterIconSize

    Canvas(
        modifier = Modifier.size(NavIconSlotSize)
    ) {
        val iconPx = targetIconDp.toPx()
        val drawSize = Size(iconPx, iconPx)
        val baseX = (size.width - iconPx) * 0.5f
        val baseY = (size.height - iconPx) * 0.5f

        if (haloProgress > 0.01f) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val auraRadius = (size.minDimension * 0.5f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to haloGlowColor.copy(alpha = 0.42f * haloProgress),
                    0.62f to haloGlowColor.copy(alpha = 0.28f * haloProgress),
                    0.86f to haloRimColor.copy(alpha = 0.14f * haloProgress),
                    1.0f to Color.Transparent,
                    center = center,
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = center
            )

            val outerRadiusPx = 2.8.dp.toPx()
            val outerFilter = ColorFilter.tint(haloGlowColor, BlendMode.SrcIn)
            for (i in 0 until HaloSampleCount) {
                val angleRad = (2.0 * PI * i) / HaloSampleCount
                val dx = (cos(angleRad) * outerRadiusPx).toFloat()
                val dy = (sin(angleRad) * outerRadiusPx).toFloat()
                translate(left = baseX + dx, top = baseY + dy) {
                    with(painter) {
                        draw(
                            size = drawSize,
                            alpha = 0.22f * haloProgress,
                            colorFilter = outerFilter
                        )
                    }
                }
            }

            val innerRadiusPx = 1.6.dp.toPx()
            val innerFilter = ColorFilter.tint(haloRimColor, BlendMode.SrcIn)
            for (i in 0 until HaloSampleCount) {
                val angleRad = (2.0 * PI * i) / HaloSampleCount
                val dx = (cos(angleRad) * innerRadiusPx).toFloat()
                val dy = (sin(angleRad) * innerRadiusPx).toFloat()
                translate(left = baseX + dx, top = baseY + dy) {
                    with(painter) {
                        draw(
                            size = drawSize,
                            alpha = 0.95f * haloProgress,
                            colorFilter = innerFilter
                        )
                    }
                }
            }
        }

        translate(left = baseX, top = baseY) {
            with(painter) {
                draw(
                    size = drawSize,
                    alpha = 0.86f + 0.14f * haloProgress
                )
            }
        }
    }
}

@Composable
internal fun ResonaBottomNavigationBar(
    selectedTab: ResonaTab,
    companionSpecies: CompanionSpecies,
    activeCatVoice: CatVoice,
    activeOtterVoice: OtterVoice,
    onSelectTab: (ResonaTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResonaTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .selectable(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                role = Role.Tab
                            )
                            .padding(1.dp)
                            .testTag("nav_${tab.routeKey}")
                    ) {
                        ResonaTabIcon(
                            tab = tab,
                            selected = selected,
                            companionSpecies = companionSpecies,
                            activeCatVoice = activeCatVoice,
                            activeOtterVoice = activeOtterVoice
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = stringResource(tabDisplayLabelRes(tab, companionSpecies)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResonaSideNavigationRail(
    selectedTab: ResonaTab,
    companionSpecies: CompanionSpecies,
    activeCatVoice: CatVoice,
    activeOtterVoice: OtterVoice,
    onSelectTab: (ResonaTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(NavigationRailDefaults.windowInsets)
                    .width(76.dp)
                    .padding(horizontal = 1.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResonaTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .selectable(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                role = Role.Tab
                            )
                            .padding(1.dp)
                            .testTag("rail_${tab.routeKey}")
                    ) {
                        ResonaTabIcon(
                            tab = tab,
                            selected = selected,
                            companionSpecies = companionSpecies,
                            activeCatVoice = activeCatVoice,
                            activeOtterVoice = activeOtterVoice
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = stringResource(tabDisplayLabelRes(tab, companionSpecies)),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            VerticalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResonaApp(
    viewModel: ResonaViewModel = viewModel()
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(ResonaTab.LIVE) }
    var openedClipId by rememberSaveable { mutableStateOf<Long?>(null) }

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val droneState by viewModel.droneState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
    val clips by viewModel.clips.collectAsStateWithLifecycle()
    val calibrationPrefs by viewModel.calibrationPrefs.collectAsStateWithLifecycle()
    val otterTalkState by viewModel.otterTalkState.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var micPermissionDenied by remember { mutableStateOf(false) }
    var pendingAutoAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        micPermissionDenied = !granted
        if (granted) {
            pendingAutoAction?.invoke()
            pendingAutoAction = null
        }
    }

    fun requestMicAndRun(action: (() -> Unit)? = null) {
        if (hasMicPermission) {
            action?.invoke()
        } else {
            pendingAutoAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var showPresetsSheet by remember { mutableStateOf(false) }
    var showCalibrationSheet by remember { mutableStateOf(false) }

    val hostView = LocalView.current
    val keepAwake = liveState.isRecording ||
        (selectedTab == ResonaTab.OTTER &&
            otterTalkState.autoListenEnabled &&
            calibrationPrefs.micMonitoringEnabled &&
            hasMicPermission &&
            openedClipId == null)
    DisposableEffect(hostView, keepAwake) {
        hostView.keepScreenOn = keepAwake
        onDispose {
            hostView.keepScreenOn = false
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        viewModel.onAppPaused()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        viewModel.onAppResumed(granted)
    }

    LaunchedEffect(selectedTab, openedClipId) {
        viewModel.setOtterTalkTabActive(selectedTab == ResonaTab.OTTER && openedClipId == null)
    }

    // Honor the shared micMonitoringEnabled setting across all live-input tabs without overriding user pause
    LaunchedEffect(
        hasMicPermission,
        selectedTab,
        openedClipId,
        calibrationPrefs.micMonitoringEnabled,
        otterTalkState.autoListenEnabled
    ) {
        val tabUsesLiveMic = selectedTab == ResonaTab.LIVE ||
            selectedTab == ResonaTab.RESONANCE ||
            selectedTab == ResonaTab.DRONE ||
            (selectedTab == ResonaTab.OTTER && otterTalkState.autoListenEnabled)
        if (hasMicPermission && openedClipId == null && calibrationPrefs.micMonitoringEnabled && tabUsesLiveMic) {
            viewModel.startMonitoring()
        }
    }

    val isDetailRoute = openedClipId != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (!isDetailRoute) {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(tabDisplayLabelRes(selectedTab, otterTalkState.species)),
                                style = MaterialTheme.typography.headlineMedium
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { showPresetsSheet = true },
                                modifier = Modifier.testTag("top_bar_presets_button")
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Tune,
                                    contentDescription = stringResource(R.string.cd_goal_presets),
                                    modifier = Modifier.size(ResonaIcons.StandardSize)
                                )
                            }
                            IconButton(
                                onClick = { showCalibrationSheet = true },
                                modifier = Modifier.testTag("top_bar_calibration_button")
                            ) {
                                Icon(
                                    imageVector = ResonaIcons.Settings,
                                    contentDescription = stringResource(R.string.cd_calibration_settings),
                                    modifier = Modifier.size(ResonaIcons.StandardSize)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail && !isDetailRoute) {
                    ResonaBottomNavigationBar(
                        selectedTab = selectedTab,
                        companionSpecies = otterTalkState.species,
                        activeCatVoice = otterTalkState.catParams.voice,
                        activeOtterVoice = otterTalkState.params.voice,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && !isDetailRoute) {
                    ResonaSideNavigationRail(
                        selectedTab = selectedTab,
                        companionSpecies = otterTalkState.species,
                        activeCatVoice = otterTalkState.catParams.voice,
                        activeOtterVoice = otterTalkState.params.voice,
                        onSelectTab = { selectedTab = it }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val clipId = openedClipId
                    if (clipId != null) {
                        val clip = clips.firstOrNull { it.id == clipId }
                        VoiceSpecDetailScreen(
                            clip = clip,
                            presets = presets,
                            activePreset = activePreset,
                            calibrationPrefs = calibrationPrefs,
                            playbackState = playbackState,
                            onBack = {
                                viewModel.stopClipPlayback()
                                openedClipId = null
                            },
                            onTogglePlay = viewModel::togglePlayClip,
                            onSeek = viewModel::seekClip,
                            onRewind5s = viewModel::rewindClip5s,
                            onSelectPreset = viewModel::selectPreset,
                            onSetShowResonanceOverlay = viewModel::setShowResonanceOverlay,
                            onUpdateMetadata = viewModel::updateClipMetadata,
                            onDeleteClip = viewModel::deleteClip,
                            onOpenPresets = { showPresetsSheet = true },
                            onOpenCalibration = { showCalibrationSheet = true }
                        )
                    } else {
                        when (selectedTab) {
                            ResonaTab.LIVE -> LiveMonitorScreen(
                                hasMicPermission = hasMicPermission,
                                micPermissionDenied = micPermissionDenied,
                                onRequestMicPermission = {
                                    requestMicAndRun { viewModel.startMonitoring(fromUserAction = true) }
                                },
                                liveState = liveState,
                                droneState = droneState,
                                activePreset = activePreset,
                                calibrationPrefs = calibrationPrefs,
                                onRetryMonitor = {
                                    requestMicAndRun {
                                        viewModel.startMonitoring(forceRestart = true, fromUserAction = true)
                                    }
                                },
                                onToggleRecord = {
                                    requestMicAndRun {
                                        if (liveState.isRecording) {
                                            viewModel.stopAndSaveRecording()
                                        } else {
                                            viewModel.startRecordingClip()
                                        }
                                    }
                                },
                                onOpenSavedClip = { id ->
                                    selectedTab = ResonaTab.CLIPS
                                    openedClipId = id
                                },
                                onDismissSavedNotice = viewModel::clearLastSavedClipNotice,
                                onOpenPresets = { showPresetsSheet = true },
                                onResumeMonitor = {
                                    requestMicAndRun { viewModel.startMonitoring(fromUserAction = true) }
                                }
                            )

                            ResonaTab.RESONANCE -> ResonanceMapScreen(
                                hasMicPermission = hasMicPermission,
                                micPermissionDenied = micPermissionDenied,
                                onRequestMicPermission = {
                                    requestMicAndRun { viewModel.startMonitoring(fromUserAction = true) }
                                },
                                liveState = liveState,
                                activePreset = activePreset,
                                calibrationPrefs = calibrationPrefs,
                                onToggleMonitor = {
                                    requestMicAndRun { viewModel.toggleMonitoring() }
                                },
                                onClearTrail = viewModel::clearFormantTrail,
                                onSelectDrill = viewModel::setSelectedResonanceDrill,
                                onOpenPresets = { showPresetsSheet = true }
                            )

                            ResonaTab.DRONE -> DroneScreen(
                                droneState = droneState,
                                liveState = liveState,
                                activePreset = activePreset,
                                calibrationPrefs = calibrationPrefs,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = {
                                    requestMicAndRun { viewModel.startMonitoring(fromUserAction = true) }
                                },
                                onToggleDrone = viewModel::toggleDrone,
                                onSetFrequency = viewModel::setDroneFrequency,
                                onAdjustFrequency = viewModel::adjustDroneFrequency,
                                onSnapToGoalCenter = viewModel::snapDroneToGoalCenter,
                                onSetTimbre = viewModel::setDroneTimbre,
                                onSetVolume = viewModel::setDroneVolume,
                                onToggleMonitor = {
                                    requestMicAndRun { viewModel.toggleMonitoring() }
                                },
                                onOpenPresets = { showPresetsSheet = true }
                            )

                            ResonaTab.OTTER -> OtterTalkScreen(
                                otterState = otterTalkState,
                                hasMicPermission = hasMicPermission,
                                isMonitoring = liveState.isMonitoring,
                                onRequestMicPermission = {
                                    requestMicAndRun {
                                        viewModel.setOtterAutoListen(true)
                                        viewModel.startMonitoring(fromUserAction = true)
                                    }
                                },
                                onSetSpecies = viewModel::setCompanionSpecies,
                                onSetAutoListen = { enabled ->
                                    requestMicAndRun {
                                        viewModel.setOtterAutoListen(enabled)
                                        if (enabled) {
                                            viewModel.startMonitoring(fromUserAction = true)
                                        }
                                    }
                                },
                                onTriggerManualTalk = viewModel::triggerManualOtterTalk,
                                onSetVoice = viewModel::setOtterVoice,
                                onSetPitchScale = viewModel::setOtterPitchScale,
                                onSetChattiness = viewModel::setOtterChattiness,
                                onSetExcitement = viewModel::setOtterExcitement,
                                onSetMirrorProsody = viewModel::setOtterMirrorProsody,
                                onSetCatVoice = viewModel::setCatVoice,
                                onSetCatPitchScale = viewModel::setCatPitchScale,
                                onSetCatChattiness = viewModel::setCatChattiness,
                                onSetCatExcitement = viewModel::setCatExcitement,
                                onSetCatPurriness = viewModel::setCatPurriness,
                                onSetCatMirrorProsody = viewModel::setCatMirrorProsody,
                                onSetCatTailOnlyNap = viewModel::setCatTailOnlyNap
                            )

                            ResonaTab.CLIPS -> ClipsListScreen(
                                clips = clips,
                                liveState = liveState,
                                playbackState = playbackState,
                                activePreset = activePreset,
                                hasMicPermission = hasMicPermission,
                                onRequestMicPermission = {
                                    requestMicAndRun { viewModel.startRecordingClip() }
                                },
                                onToggleQuickRecord = {
                                    requestMicAndRun {
                                        if (liveState.isRecording) {
                                            viewModel.stopAndSaveRecording { savedId ->
                                                openedClipId = savedId
                                            }
                                        } else {
                                            viewModel.startRecordingClip()
                                        }
                                    }
                                },
                                onTogglePlayClip = viewModel::togglePlayClip,
                                onSeekClip = viewModel::seekClip,
                                onOpenClipSpec = { id -> openedClipId = id },
                                onOpenPresets = { showPresetsSheet = true }
                            )
                        }
                    }
                }
            }
        }

        // Top-center large Hz pitch readout overlapping the title bar on the Live tab
        if (!isDetailRoute && selectedTab == ResonaTab.LIVE && hasMicPermission) {
            val acoustic = LocalAcousticColors.current
            val liveFrame = liveState.currentFrame
            val liveVoicedFrame = liveFrame?.takeIf {
                it.isVoiced && it.pitchHz != null && liveState.isMonitoring
            }
            val displayFrame = liveVoicedFrame ?: liveState.lastVoicedFrame
            val pitchHz = displayFrame?.pitchHz
            val inTarget = pitchHz != null &&
                pitchHz in activePreset.pitchMinHz..activePreset.pitchMaxHz
            val digitSize = if (maxWidth >= 380.dp) 74.sp else 64.sp

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(
                        start = if (maxWidth >= 390.dp) 78.dp else 70.dp,
                        end = 100.dp,
                        top = 4.dp
                    )
                    .testTag("live_top_pitch_readout"),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = pitchHz?.roundToInt()?.toString() ?: "000",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = digitSize,
                        lineHeight = digitSize,
                        letterSpacing = (-1.5).sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (inTarget) acoustic.inTarget else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column(
                    modifier = Modifier.padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    val activeNote = displayFrame?.noteName?.takeIf {
                        pitchHz != null && it.isNotBlank() && it != "--"
                    }
                    if (calibrationPrefs.showNoteNames && activeNote != null) {
                        Text(
                            text = activeNote,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Text(
                        text = "Hz",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    if (showPresetsSheet) {
        GoalPresetsBottomSheet(
            presets = presets,
            activePresetId = activePreset.id,
            onSelectPreset = viewModel::selectPreset,
            onSavePreset = { viewModel.savePreset(it, selectAfterSave = true) },
            onDeleteCustomPreset = viewModel::deleteCustomPreset,
            onDismiss = { showPresetsSheet = false }
        )
    }

    if (showCalibrationSheet) {
        CalibrationAndPrivacySheet(
            prefs = calibrationPrefs,
            liveRmsDb = if (liveState.isMonitoring) liveState.currentFrame?.rmsDb else null,
            onSetNoiseGate = viewModel::setNoiseGateDb,
            onSetSmoothing = viewModel::setSmoothingFactor,
            onSetShowNotes = viewModel::setShowNoteNames,
            onSetShowTargetBand = viewModel::setShowTargetBand,
            onSetShowResonanceOverlay = viewModel::setShowResonanceOverlay,
            onDismiss = { showCalibrationSheet = false }
        )
    }
}
