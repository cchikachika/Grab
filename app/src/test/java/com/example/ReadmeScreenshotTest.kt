package com.example

import android.app.Activity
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AcousticFrame
import com.example.audio.CatSyllableKind
import com.example.audio.CatSynthParams
import com.example.audio.CatVoice
import com.example.audio.DroneTimbre
import com.example.audio.OtterSyllableKind
import com.example.audio.OtterSynthParams
import com.example.audio.OtterVoice
import com.example.data.CalibrationPrefs
import com.example.data.GoalPresetEntity
import com.example.ui.CompanionSpecies
import com.example.ui.DroneUiState
import com.example.ui.FormantPoint
import com.example.ui.LiveUiState
import com.example.ui.OtterTalkPhase
import com.example.ui.OtterTalkUiState
import com.example.ui.ResonaBottomNavigationBar
import com.example.ui.ResonaTab
import com.example.ui.components.ResonaIcons
import com.example.ui.screens.DroneScreen
import com.example.ui.screens.LiveMonitorScreen
import com.example.ui.screens.OtterTalkScreen
import com.example.ui.screens.ResonanceMapScreen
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

    private fun feminizingPreset() = GoalPresetEntity(
        id = 1L,
        name = "Feminizing",
        isBuiltIn = true,
        pitchMinHz = 165f,
        pitchMaxHz = 255f,
        targetBrightnessMin = 0.58f,
        targetBrightnessMax = 0.92f,
        description = "Higher fundamental range with brighter oral resonance."
    )

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ScreenshotShell(
        selectedTab: ResonaTab,
        species: CompanionSpecies = CompanionSpecies.CAT,
        activeCatVoice: CatVoice = CatVoice.MY_CAT,
        activeOtterVoice: OtterVoice = OtterVoice.CLASSIC,
        livePitchHz: Float? = null,
        liveNote: String? = null,
        inTarget: Boolean = true,
        content: @Composable () -> Unit
    ) {
        ResonaTheme {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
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
                    },
                    bottomBar = {
                        ResonaBottomNavigationBar(
                            selectedTab = selectedTab,
                            companionSpecies = species,
                            activeCatVoice = activeCatVoice,
                            activeOtterVoice = activeOtterVoice,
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
    fun captureEnglishScreensForReadme() {
        val live = sampleLiveState()
        val preset = feminizingPreset()
        val prefs = CalibrationPrefs()
        val drone = DroneUiState(
            isPlaying = true,
            frequencyHz = 210f,
            followsGoalPreset = true,
            timbre = DroneTimbre.WARM_HUM,
            volume = 0.62f
        )

        // 1. Live Monitor Screen
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.LIVE,
                species = CompanionSpecies.CAT,
                livePitchHz = 212f,
                liveNote = "G#3",
                inTarget = true
            ) {
                LiveMonitorScreen(
                    hasMicPermission = true,
                    micPermissionDenied = false,
                    onRequestMicPermission = {},
                    liveState = live,
                    droneState = drone.copy(isPlaying = false),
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
    @Config(sdk = [36], qualifiers = "zh-rHK-w393dp-h852dp-xxhdpi")
    fun captureCatCompanionHkScreenForReadme() {
        val catEnvelope = List(30) { i ->
            val u = i / 29.0
            val trill = 0.55 + 0.45 * sin(2.0 * PI * 5.0 * u)
            val arch = sin(PI * u)
            (arch * (if (u < 0.30) trill else 1.0)).toFloat().coerceIn(0.08f, 1f)
        }
        val catState = OtterTalkUiState(
            isTabActive = true,
            species = CompanionSpecies.CAT,
            autoListenEnabled = true,
            phase = OtterTalkPhase.OTTER_TALKING,
            catParams = CatSynthParams(
                voice = CatVoice.MY_CAT,
                pitchScale = 1.0f,
                chattiness = 0.58f,
                excitement = 0.62f,
                purriness = 0.68f,
                mirrorUserProsody = true
            ),
            otterMouthLevel = 0.72f,
            lastCatSyllables = listOf(CatSyllableKind.MRROW),
            lastCatEnvelope = catEnvelope,
            catTailOnlyNap = false,
            tailFlickNonce = 3,
            isTailMoving = true,
            turnCount = 5
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.OTTER,
                species = CompanionSpecies.CAT,
                activeCatVoice = CatVoice.MY_CAT
            ) {
                OtterTalkScreen(
                    otterState = catState,
                    hasMicPermission = true,
                    isMonitoring = true,
                    onRequestMicPermission = {},
                    onSetSpecies = {},
                    onSetAutoListen = {},
                    onTriggerManualTalk = {},
                    onSetVoice = {},
                    onSetPitchScale = {},
                    onSetChattiness = {},
                    onSetExcitement = {},
                    onSetMirrorProsody = {},
                    onSetCatVoice = {},
                    onSetCatPitchScale = {},
                    onSetCatChattiness = {},
                    onSetCatExcitement = {},
                    onSetCatPurriness = {},
                    onSetCatMirrorProsody = {},
                    onSetCatTailOnlyNap = {}
                )
            }
        }
        saveDecorScreenshot("02-cat-companion-hk.png")
    }

    @Test
    fun captureOtterResonanceAndDroneScreensForReadme() {
        val live = sampleLiveState()
        val preset = feminizingPreset()
        val prefs = CalibrationPrefs()

        // 3. Otter Family Companion Screen (EN)
        val otterEnv = List(32) { i ->
            val u = i / 31.0
            (0.22 + 0.76 * kotlin.math.abs(sin(4.0 * PI * u))).toFloat().coerceIn(0.1f, 1f)
        }
        val otterState = OtterTalkUiState(
            isTabActive = true,
            species = CompanionSpecies.OTTER,
            autoListenEnabled = true,
            phase = OtterTalkPhase.OTTER_TALKING,
            params = OtterSynthParams(
                voice = OtterVoice.CROWN_NEPHEW,
                pitchScale = 1.08f,
                chattiness = 0.65f,
                excitement = 0.72f,
                mirrorUserProsody = true
            ),
            otterMouthLevel = 0.68f,
            lastSyllables = listOf(
                OtterSyllableKind.CHIRP,
                OtterSyllableKind.CHATTER_TRILL,
                OtterSyllableKind.COO,
                OtterSyllableKind.WHISTLE_WHINE
            ),
            lastEnvelope = otterEnv,
            turnCount = 8
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.OTTER,
                species = CompanionSpecies.OTTER,
                activeOtterVoice = OtterVoice.CROWN_NEPHEW
            ) {
                OtterTalkScreen(
                    otterState = otterState,
                    hasMicPermission = true,
                    isMonitoring = true,
                    onRequestMicPermission = {},
                    onSetSpecies = {},
                    onSetAutoListen = {},
                    onTriggerManualTalk = {},
                    onSetVoice = {},
                    onSetPitchScale = {},
                    onSetChattiness = {},
                    onSetExcitement = {},
                    onSetMirrorProsody = {},
                    onSetCatVoice = {},
                    onSetCatPitchScale = {},
                    onSetCatChattiness = {},
                    onSetCatExcitement = {},
                    onSetCatPurriness = {},
                    onSetCatMirrorProsody = {},
                    onSetCatTailOnlyNap = {}
                )
            }
        }
        saveDecorScreenshot("03-otter-companion.png")
    }

    @Test
    fun captureResonanceMapScreenForReadme() {
        val live = sampleLiveState()
        val preset = feminizingPreset()
        val prefs = CalibrationPrefs()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScreenshotShell(
                selectedTab = ResonaTab.RESONANCE,
                species = CompanionSpecies.CAT
            ) {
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
        saveDecorScreenshot("04-resonance-map.png")
    }

    @Test
    fun captureReferenceDroneScreenForReadme() {
        val live = sampleLiveState()
        val preset = feminizingPreset()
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
            ScreenshotShell(
                selectedTab = ResonaTab.DRONE,
                species = CompanionSpecies.CAT
            ) {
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
        saveDecorScreenshot("05-reference-drone.png")
    }
}
