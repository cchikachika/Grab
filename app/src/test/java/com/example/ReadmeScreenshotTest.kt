package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AcousticFrame
import com.example.audio.CatVoice
import com.example.audio.DroneTimbre
import com.example.audio.OtterVoice
import com.example.audio.PlaybackState
import com.example.audio.VoiceSpecAnalyzer
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.data.VoiceClipEntity
import com.example.ui.CompanionSpecies
import com.example.ui.DroneUiState
import com.example.ui.FormantPoint
import com.example.ui.LiveUiState
import com.example.ui.ResonaBottomNavigationBar
import com.example.ui.ResonaTab
import com.example.ui.components.ResonaIcons
import com.example.ui.screens.ClipsListScreen
import com.example.ui.screens.DroneScreen
import com.example.ui.screens.LiveMonitorScreen
import com.example.ui.screens.ResonanceMapScreen
import com.example.ui.screens.VoiceSpecDetailScreen
import com.example.ui.tabDisplayLabelRes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.ResonaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w393dp-h852dp-xxhdpi")
class ReadmeScreenshotTest {

    @get:Rule
    val composeRule = androidx.compose.ui.test.junit4.createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private fun resolveScreenshotsDir(): File {
        val parentRoot = File("..")
        val repoRoot = if (File(parentRoot, "settings.gradle.kts").exists()) parentRoot else File(".")
        return File(repoRoot, "docs/screenshots").apply { mkdirs() }
    }

    private fun saveDecorScreenshot(fileName: String): File {
        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(450L)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        val decorView = composeRule.activity.window.decorView
        val width = decorView.width.coerceAtLeast(1)
        val height = decorView.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        decorView.draw(canvas)

        val outFile = File(resolveScreenshotsDir(), fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        assertTrue("Expected screenshot $fileName to be non-empty", outFile.exists() && outFile.length() > 4000L)
        return outFile
    }

    private fun sampleLiveState(): LiveUiState {
        val historyCount = 140
        val pitchHist = List(historyCount) { idx ->
            if (idx in 18..24) null
            else (204f + 11f * sin(idx * 0.11) + 4f * cos(idx * 0.27)).toFloat()
        }
        val brightHist = List(historyCount) { idx ->
            if (idx in 18..24) null
            else (0.72f + 0.08f * sin(idx * 0.09)).toFloat().coerceIn(0.45f, 0.90f)
        }
        val resHzHist = List(historyCount) { idx ->
            if (idx in 18..24) null
            else (1185f + 85f * sin(idx * 0.09)).toFloat()
        }
        val trail = List(34) { idx ->
            val t = idx / 33f
            FormantPoint(
                f1Hz = 440f + 155f * sin(t * PI).toFloat(),
                f2Hz = 1860f + 420f * t,
                brightness = (0.64f + 0.18f * t).coerceIn(0f, 1f)
            )
        }
        val frame = AcousticFrame(
            timestampMs = 12_400L,
            pitchHz = 212f,
            noteName = "G#3",
            centsOffset = 3.2f,
            f1Hz = 535f,
            f2Hz = 2240f,
            f3Hz = 3090f,
            deltaFHz = 1218f,
            apparentVtlCm = 14.4f,
            resonanceBrightness = 0.76f,
            spectralCentroidHz = 1980f,
            h1MinusH2Db = 4.6f,
            vocalWeight = 0.34f,
            rmsDb = -19.5f,
            isVoiced = true
        )
        return LiveUiState(
            isMonitoring = true,
            isRecording = false,
            currentFrame = frame,
            lastVoicedFrame = frame,
            pitchHistory = pitchHist,
            brightnessHistory = brightHist,
            resonanceHzHistory = resHzHist,
            formantTrail = trail,
            showResonanceOverlay = true
        )
    }

    private fun builtInPresets(): List<GoalPresetEntity> = listOf(
        GoalPresetEntity(
            id = 1L,
            name = "Feminizing",
            isBuiltIn = true,
            pitchMinHz = 165f,
            pitchMaxHz = 255f,
            targetBrightnessMin = 0.58f,
            targetBrightnessMax = 0.92f,
            description = "Higher fundamental range with brighter oral resonance."
        ),
        GoalPresetEntity(
            id = 2L,
            name = "Androgynous",
            isBuiltIn = true,
            pitchMinHz = 135f,
            pitchMaxHz = 185f,
            targetBrightnessMin = 0.42f,
            targetBrightnessMax = 0.68f,
            description = "Balanced mid-register pitch and neutral tract length."
        ),
        GoalPresetEntity(
            id = 3L,
            name = "Masculinizing",
            isBuiltIn = true,
            pitchMinHz = 85f,
            pitchMaxHz = 145f,
            targetBrightnessMin = 0.18f,
            targetBrightnessMax = 0.48f,
            description = "Lower fundamental pitch with warmer pharyngeal space."
        )
    )

    private fun samplePracticeClips(): List<VoiceClipEntity> {
        val pitchValues = List(120) { idx ->
            if (idx in 28..33 || idx in 78..82) -1f
            else (208f + 14f * sin(idx * 0.12) + 5f * cos(idx * 0.25)).toFloat()
        }
        val brightValues = List(120) { idx ->
            if (idx in 28..33 || idx in 78..82) -1f
            else (0.74f + 0.07f * sin(idx * 0.10)).toFloat().coerceIn(0.45f, 0.92f)
        }
        val encodedPitch = VoiceSpecAnalyzer.encodeContour(pitchValues)
        val encodedBright = VoiceSpecAnalyzer.encodeContour(brightValues)
        val baseEpoch = 1_767_190_000_000L

        return listOf(
            VoiceClipEntity(
                id = 101L,
                title = "Rainbow Passage — Bright Forward /i/",
                notes = "Maintained soft palate lift and light glottal closure across phrase endings.",
                createdAtEpochMs = baseEpoch,
                durationMs = 18_400L,
                audioFilePath = "/data/user/0/com.aistudio.resona.vtxqmn/files/clip_101.wav",
                goalPresetName = "Feminizing",
                goalMinHz = 165f,
                goalMaxHz = 255f,
                medianPitchHz = 211f,
                meanPitchHz = 209f,
                minPitchHz = 186f,
                maxPitchHz = 236f,
                pitchRangeSemitones = 4.1f,
                pitchVariabilityHz = 11.4f,
                inTargetZonePercent = 94f,
                avgBrightness = 0.75f,
                avgCentroidHz = 2010f,
                avgF1Hz = 520f,
                avgF2Hz = 2260f,
                avgF3Hz = 3110f,
                avgDeltaFHz = 1222f,
                avgVtlCm = 14.3f,
                avgH1H2Db = 4.8f,
                avgVocalWeight = 0.33f,
                voicedRatio = 0.86f,
                pitchContourEncoded = encodedPitch,
                brightnessContourEncoded = encodedBright
            ),
            VoiceClipEntity(
                id = 102L,
                title = "Morning Warm-Hum Glide Drill",
                notes = "Matched 210 Hz Warm Hum drone before transitioning into conversational sentences.",
                createdAtEpochMs = baseEpoch - 86_400_000L,
                durationMs = 14_200L,
                audioFilePath = "/data/user/0/com.aistudio.resona.vtxqmn/files/clip_102.wav",
                goalPresetName = "Feminizing",
                goalMinHz = 165f,
                goalMaxHz = 255f,
                medianPitchHz = 204f,
                meanPitchHz = 202f,
                minPitchHz = 178f,
                maxPitchHz = 228f,
                pitchRangeSemitones = 4.3f,
                pitchVariabilityHz = 10.8f,
                inTargetZonePercent = 89f,
                avgBrightness = 0.71f,
                avgCentroidHz = 1915f,
                avgF1Hz = 540f,
                avgF2Hz = 2170f,
                avgF3Hz = 3040f,
                avgDeltaFHz = 1196f,
                avgVtlCm = 14.6f,
                avgH1H2Db = 4.2f,
                avgVocalWeight = 0.36f,
                voicedRatio = 0.84f,
                pitchContourEncoded = encodedPitch,
                brightnessContourEncoded = encodedBright
            ),
            VoiceClipEntity(
                id = 103L,
                title = "Neutral Reading Baseline Check",
                notes = "Steady mid-register resonance balance check.",
                createdAtEpochMs = baseEpoch - 172_800_000L,
                durationMs = 21_000L,
                audioFilePath = "/data/user/0/com.aistudio.resona.vtxqmn/files/clip_103.wav",
                goalPresetName = "Androgynous",
                goalMinHz = 135f,
                goalMaxHz = 185f,
                medianPitchHz = 164f,
                meanPitchHz = 163f,
                minPitchHz = 146f,
                maxPitchHz = 181f,
                pitchRangeSemitones = 3.7f,
                pitchVariabilityHz = 8.9f,
                inTargetZonePercent = 91f,
                avgBrightness = 0.56f,
                avgCentroidHz = 1650f,
                avgF1Hz = 560f,
                avgF2Hz = 1820f,
                avgF3Hz = 2760f,
                avgDeltaFHz = 1085f,
                avgVtlCm = 16.1f,
                avgH1H2Db = 2.6f,
                avgVocalWeight = 0.46f,
                voicedRatio = 0.82f,
                pitchContourEncoded = encodedPitch,
                brightnessContourEncoded = encodedBright
            )
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ScreenshotShell(
        selectedTab: ResonaTab,
        showTopAppBar: Boolean = true,
        livePitchHz: Float? = null,
        liveNote: String? = null,
        inTarget: Boolean = true,
        content: @Composable () -> Unit
    ) {
        val species = CompanionSpecies.OTTER
        ResonaTheme {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        if (showTopAppBar) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(
                                            tabDisplayLabelRes(selectedTab, species)
                                        ),
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                },
                                actions = {
                                    IconButton(onClick = {}) {
                                        Icon(
                                            imageVector = ResonaIcons.Tune,
                                            contentDescription = "Goal Presets",
                                            modifier = Modifier.size(ResonaIcons.StandardSize)
                                        )
                                    }
                                    IconButton(onClick = {}) {
                                        Icon(
                                            imageVector = ResonaIcons.Settings,
                                            contentDescription = "Calibration",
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
                        ResonaBottomNavigationBar(
                            selectedTab = selectedTab,
                            companionSpecies = species,
                            activeCatVoice = CatVoice.MY_CAT,
                            activeOtterVoice = OtterVoice.CLASSIC,
                            onSelectTab = {}
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        content()
                    }
                }

                if (selectedTab == ResonaTab.LIVE && livePitchHz != null) {
                    val acoustic = LocalAcousticColors.current
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = 78.dp, end = 100.dp, top = 4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = livePitchHz.roundToInt().toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 72.sp,
                                lineHeight = 72.sp,
                                letterSpacing = (-1.5).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (inTarget) acoustic.inTarget else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.padding(bottom = 10.dp)) {
                            if (liveNote != null) {
                                Text(
                                    text = liveNote,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Hz",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun captureLiveMonitorScreen() {
        val live = sampleLiveState()
        val preset = builtInPresets().first()
        val prefs = CalibrationPrefs()
        val drone = DroneUiState(isPlaying = false, frequencyHz = 210f)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.LIVE,
                livePitchHz = 212f,
                liveNote = "G#3",
                inTarget = true
            ) {
                LiveMonitorScreen(
                    hasMicPermission = true,
                    micPermissionDenied = false,
                    onRequestMicPermission = {},
                    liveState = live,
                    droneState = drone,
                    activePreset = preset,
                    calibrationPrefs = prefs,
                    onRetryMonitor = {},
                    onToggleRecord = {},
                    onOpenSavedClip = {},
                    onDismissSavedNotice = {},
                    onOpenPresets = {},
                    onResumeMonitor = {}
                )
            }
        }
        saveDecorScreenshot("01-live-monitor.png")
    }

    @Test
    fun captureResonanceMapScreen() {
        val live = sampleLiveState()
        val preset = builtInPresets().first()
        val prefs = CalibrationPrefs()

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(selectedTab = ResonaTab.RESONANCE) {
                ResonanceMapScreen(
                    hasMicPermission = true,
                    micPermissionDenied = false,
                    onRequestMicPermission = {},
                    liveState = live,
                    activePreset = preset,
                    calibrationPrefs = prefs,
                    onToggleMonitor = {},
                    onClearTrail = {},
                    onSelectDrill = {},
                    onOpenPresets = {}
                )
            }
        }
        saveDecorScreenshot("02-resonance-map.png")
    }

    @Test
    fun captureReferenceDroneScreen() {
        val live = sampleLiveState()
        val preset = builtInPresets().first()
        val prefs = CalibrationPrefs()
        val drone = DroneUiState(
            isPlaying = true,
            frequencyHz = 210f,
            followsGoalPreset = true,
            timbre = DroneTimbre.WARM_HUM,
            volume = 0.64f
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(selectedTab = ResonaTab.DRONE) {
                DroneScreen(
                    droneState = drone,
                    liveState = live,
                    activePreset = preset,
                    calibrationPrefs = prefs,
                    hasMicPermission = true,
                    onRequestMicPermission = {},
                    onToggleDrone = {},
                    onSetFrequency = {},
                    onAdjustFrequency = {},
                    onSnapToGoalCenter = {},
                    onSetTimbre = {},
                    onSetVolume = {},
                    onToggleMonitor = {},
                    onOpenPresets = {}
                )
            }
        }
        saveDecorScreenshot("03-reference-drone.png")
    }

    @Test
    fun capturePracticeClipsListScreen() {
        val live = sampleLiveState()
        val preset = builtInPresets().first()
        val clips = samplePracticeClips()
        val playback = PlaybackState(
            activeClipId = 101L,
            isPlaying = true,
            positionMs = 7_600L,
            durationMs = 18_400L
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(selectedTab = ResonaTab.CLIPS) {
                ClipsListScreen(
                    clips = clips,
                    liveState = live,
                    playbackState = playback,
                    activePreset = preset,
                    hasMicPermission = true,
                    onRequestMicPermission = {},
                    onToggleQuickRecord = {},
                    onTogglePlayClip = {},
                    onSeekClip = { _, _ -> },
                    onOpenClipSpec = {},
                    onOpenPresets = {}
                )
            }
        }
        saveDecorScreenshot("04-practice-clips.png")
    }

    @Test
    fun captureVoiceSpecDetailScreen() {
        val presets = builtInPresets()
        val activePreset = presets.first()
        val clip = samplePracticeClips().first()
        val prefs = CalibrationPrefs()
        val playback = PlaybackState(
            activeClipId = clip.id,
            isPlaying = false,
            positionMs = 8_100L,
            durationMs = clip.durationMs
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.CLIPS,
                showTopAppBar = false
            ) {
                VoiceSpecDetailScreen(
                    clip = clip,
                    presets = presets,
                    activePreset = activePreset,
                    calibrationPrefs = prefs,
                    playbackState = playback,
                    onBack = {},
                    onTogglePlay = {},
                    onSeek = { _, _ -> },
                    onRewind5s = {},
                    onSelectPreset = {},
                    onSetShowResonanceOverlay = {},
                    onUpdateMetadata = { _, _, _ -> },
                    onDeleteClip = {},
                    onOpenPresets = {},
                    onOpenCalibration = {}
                )
            }
        }
        saveDecorScreenshot("05-voice-spec-detail.png")
    }
}
