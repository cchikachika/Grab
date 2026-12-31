package com.example

import com.example.audio.AcousticDspEngine
import com.example.audio.AcousticFrame
import com.example.audio.AcousticResearchNorms
import com.example.audio.PitchUtils
import com.example.audio.VoiceSpecAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AcousticDspUnitTest {

    private fun synthesizeHarmonicTone(
        freqHz: Float,
        h1Amp: Float = 0.5f,
        h2Amp: Float = 0.15f
    ): ShortArray {
        val sr = AcousticDspEngine.SAMPLE_RATE
        return ShortArray(AcousticDspEngine.FRAME_SIZE) { i ->
            val v = h1Amp * sin(2.0 * PI * freqHz * i / sr) +
                h2Amp * sin(2.0 * PI * freqHz * 2.0 * i / sr)
            (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Test
    fun yinDetects220HzPitchAndPositiveH1H2() {
        val engine = AcousticDspEngine()
        // Strong H1 relative to H2 -> positive H1-H2 dB (lighter vocal weight)
        val frame = engine.analyzeFrame(synthesizeHarmonicTone(220f, h1Amp = 0.55f, h2Amp = 0.15f), noiseGateDb = -50f)
        assertTrue("Expected voiced frame", frame.isVoiced)
        assertNotNull(frame.pitchHz)
        assertEquals(220f, frame.pitchHz!!, 2.0f)
        assertEquals("A3", frame.noteName)
        assertNotNull(frame.h1MinusH2Db)
        assertTrue("Expected positive H1-H2 dB for dominant fundamental", frame.h1MinusH2Db!! > 5f)
    }

    @Test
    fun yinDetects110HzPitchAccurately() {
        val engine = AcousticDspEngine()
        val frame = engine.analyzeFrame(synthesizeHarmonicTone(110f, h1Amp = 0.45f, h2Amp = 0.35f), noiseGateDb = -50f)
        assertTrue("Expected voiced frame", frame.isVoiced)
        assertNotNull(frame.pitchHz)
        assertEquals(110f, frame.pitchHz!!, 2.0f)
        assertEquals("A2", frame.noteName)
    }

    @Test
    fun yinDetects880HzHighPitchAccurately() {
        val engine = AcousticDspEngine()
        val frame = engine.analyzeFrame(synthesizeHarmonicTone(880f, h1Amp = 0.55f, h2Amp = 0.15f), noiseGateDb = -50f)
        assertTrue("Expected voiced high-pitch frame", frame.isVoiced)
        assertNotNull(frame.pitchHz)
        assertEquals(880f, frame.pitchHz!!, 5.0f)
        assertEquals("A5", frame.noteName)
    }

    @Test
    fun silenceIsRejectedByNoiseGate() {
        val engine = AcousticDspEngine()
        val silent = ShortArray(AcousticDspEngine.FRAME_SIZE) { 0 }
        val frame = engine.analyzeFrame(silent, noiseGateDb = -46f)
        assertFalse("Silence should not be voiced", frame.isVoiced)
    }

    @Test
    fun voiceSpecAnalyzerAndResearchNormsComputeCorrectly() {
        val frames = listOf(180f, 195f, 200f, 210f, 260f).mapIndexed { idx, hz ->
            AcousticFrame(
                timestampMs = idx * 32L,
                pitchHz = hz,
                noteName = PitchUtils.hzToNoteInfo(hz).first,
                centsOffset = 0f,
                f1Hz = 520f,
                f2Hz = 1950f,
                f3Hz = 2950f,
                deltaFHz = 1190f,
                apparentVtlCm = 14.7f,
                resonanceBrightness = 0.72f,
                spectralCentroidHz = 1780f,
                h1MinusH2Db = 4.2f,
                vocalWeight = 0.28f,
                rmsDb = -18f,
                isVoiced = true
            )
        }
        val summary = VoiceSpecAnalyzer.analyzeRecording(
            frames = frames,
            durationMs = 2000L,
            targetPitchMinHz = 165f,
            targetPitchMaxHz = 255f
        )
        assertEquals(200f, summary.medianPitchHz, 0.5f)
        assertEquals(80f, summary.inTargetZonePercent, 0.5f)
        assertEquals(14.7f, summary.avgVtlCm, 0.1f)
        assertEquals(4.2f, summary.avgH1H2Db, 0.1f)

        val fitScore = AcousticResearchNorms.computeGoalAlignmentScore(
            medianPitchHz = summary.medianPitchHz,
            avgBrightness = summary.avgBrightness,
            avgVocalWeight = summary.avgVocalWeight,
            pitchMinHz = 165f,
            pitchMaxHz = 255f,
            targetBrightnessMin = 0.58f,
            targetBrightnessMax = 0.92f
        )
        assertTrue("Expected high alignment score for aligned feminizing profile, got $fitScore", fitScore >= 90)
    }

    private fun testFrame(ts: Long, hz: Float?): AcousticFrame = AcousticFrame(
        timestampMs = ts,
        pitchHz = hz,
        noteName = hz?.let { PitchUtils.hzToNoteInfo(it).first },
        centsOffset = 0f,
        f1Hz = if (hz != null) 520f else null,
        f2Hz = if (hz != null) 1900f else null,
        f3Hz = if (hz != null) 2900f else null,
        deltaFHz = if (hz != null) 1180f else null,
        apparentVtlCm = if (hz != null) 14.8f else null,
        resonanceBrightness = 0.65f,
        spectralCentroidHz = 1600f,
        h1MinusH2Db = if (hz != null) 6.0f else null,
        vocalWeight = 0.35f,
        rmsDb = if (hz != null) -20f else -60f,
        isVoiced = hz != null
    )

    @Test
    fun pitchContourFilterSuppressesMidPhraseAndOnsetOctaveDrops() {
        val filter = com.example.audio.PitchContourFilter()
        // 1. Onset subharmonic attack fry (98 Hz right before true 198-204 Hz voice)
        val onsetSeq = listOf(null, 98f, 198f, 200f, 202f, 204f)
        val onsetOut = onsetSeq.mapIndexed { i, hz ->
            filter.process(testFrame(i * 32L, hz), smoothingFactor = 0.35f)
        }
        val voicedOnsetPitches = onsetOut.filter { it.isVoiced }.mapNotNull { it.pitchHz }
        assertTrue("Expected voiced frames after onset confirmation", voicedOnsetPitches.isNotEmpty())
        assertTrue(
            "Onset 98 Hz drop should never leak into voiced contour, got $voicedOnsetPitches",
            voicedOnsetPitches.all { it >= 190f }
        )

        // 2. Single-frame AND two-frame mid-phrase octave drops (e.g. 204 -> 98 -> 99 -> 203 Hz)
        val midDropOut = listOf(98f, 99f, 203f, 205f).mapIndexed { i, hz ->
            filter.process(testFrame((10 + i) * 32L, hz), smoothingFactor = 0.35f)
        }
        val midPitches = midDropOut.mapNotNull { it.pitchHz }
        assertEquals(4, midPitches.size)
        assertTrue(
            "1-2 frame 98 Hz drop must be held by hysteresis without dropping contour, got $midPitches",
            midPitches.all { it >= 195f }
        )

        // 3. Fast in-band expressive inflection (205 -> 235 Hz, +2.36 st) responds immediately on frame 1
        val fastSlide = filter.process(testFrame(16 * 32L, 235f), smoothingFactor = 0.35f)
        assertTrue(
            "In-band pitch inflection should respond immediately without median lag, got ${fastSlide.pitchHz}",
            (fastSlide.pitchHz ?: 0f) >= 226f
        )

        // 4. Brief pause (~160 ms / 5 unvoiced frames) followed by 98 Hz onset glitch then 196 Hz resume
        repeat(5) { k ->
            filter.process(testFrame((20 + k) * 32L, null), smoothingFactor = 0.35f)
        }
        val resumeGlitch = filter.process(testFrame(26 * 32L, 98f), smoothingFactor = 0.35f)
        assertFalse("Post-pause 98 Hz drop must be suppressed by hysteresis", resumeGlitch.isVoiced)
        val resumeValid = filter.process(testFrame(27 * 32L, 196f), smoothingFactor = 0.35f)
        assertTrue("Post-pause matching 196 Hz frame should snap immediately", resumeValid.isVoiced)
        assertEquals(196f, resumeValid.pitchHz!!, 1.0f)
    }

    @Test
    fun pitchContourFilterAllowsSustainedRegisterShift() {
        val filter = com.example.audio.PitchContourFilter()
        // Upward sustained shift (2-frame hysteresis latch snaps directly to ~242 Hz)
        val upOut = listOf(130f, 131f, 130f, 240f, 242f).mapIndexed { i, hz ->
            filter.process(testFrame(i * 32L, hz), smoothingFactor = 0.35f)
        }
        assertEquals(242f, upOut.last().pitchHz!!, 2.0f)

        // Downward sustained shift (3-frame hysteresis latch flips cleanly to ~115 Hz)
        val downOut = listOf(115f, 114f, 115f).mapIndexed { i, hz ->
            filter.process(testFrame((10 + i) * 32L, hz), smoothingFactor = 0.35f)
        }
        assertEquals(115f, downOut.last().pitchHz!!, 2.0f)
    }

    @Test
    fun liveHistoryWindowSpansTenSeconds() {
        val hopSeconds = AcousticDspEngine.HOP_SIZE.toDouble() / AcousticDspEngine.SAMPLE_RATE.toDouble()
        val windowSeconds = (AcousticDspEngine.LIVE_HISTORY_FRAMES - 1) * hopSeconds
        assertEquals(10.0, windowSeconds, hopSeconds)
    }

    @Test
    fun otterChirpSynthesizerProducesClickFreeWaveforms() {
        for (voice in com.example.audio.OtterVoice.entries) {
            for (variation in 0..2) {
                val pcm = com.example.audio.OtterSoundSynthesizer.synthesizeChirpPcm(
                    voice = voice,
                    variationIndex = variation,
                    pitchJitter = 1.0
                )
                assertTrue("Chirp buffer should be at least 120ms", pcm.size >= 3800)
                val maxAmp = pcm.maxOf { kotlin.math.abs(it.toInt()) }
                assertTrue("Normalized otter chirp peak should be audible, got $maxAmp", maxAmp in 20000..28000)
                // Click-free start and end envelope checks
                assertTrue("Start sample must be near zero to avoid click", kotlin.math.abs(pcm.first().toInt()) < 300)
                assertTrue("End sample must be near zero to avoid click", kotlin.math.abs(pcm.last().toInt()) < 500)
            }
        }
    }

    @Test
    fun parameterizedOtterConversationSynthesizerGeneratesVariedMultiSyllableReplies() {
        val quietParams = com.example.audio.OtterSynthParams(
            voice = com.example.audio.OtterVoice.BROTHER,
            pitchScale = 0.85f,
            chattiness = 0.18f,
            excitement = 0.25f,
            mirrorUserProsody = true
        )
        val chattyParams = com.example.audio.OtterSynthParams(
            voice = com.example.audio.OtterVoice.SISTER,
            pitchScale = 1.22f,
            chattiness = 0.95f,
            excitement = 0.90f,
            mirrorUserProsody = true
        )
        val shortCue = com.example.audio.UserSpeechCue(durationMs = 350L, risingIntonation = false, energyNormalized = 0.35f)
        val longQuestionCue = com.example.audio.UserSpeechCue(durationMs = 2800L, risingIntonation = true, energyNormalized = 0.85f)

        val quietReply = com.example.audio.OtterSoundSynthesizer.synthesizeConversationUtterance(
            params = quietParams,
            cue = shortCue,
            seed = 101
        )
        val chattyReply = com.example.audio.OtterSoundSynthesizer.synthesizeConversationUtterance(
            params = chattyParams,
            cue = longQuestionCue,
            seed = 101
        )

        assertTrue("Expected >= 2 syllables in quiet reply", quietReply.syllables.size in 2..10)
        assertTrue(
            "Chatty reply to long speech should contain more syllables than quiet reply (${chattyReply.syllables.size} vs ${quietReply.syllables.size})",
            chattyReply.syllables.size > quietReply.syllables.size
        )
        assertTrue("Duration must be positive", chattyReply.durationMs >= 450L)
        assertTrue("Mouth envelope frames must be populated and normalized", chattyReply.envelopeFrames.isNotEmpty() && chattyReply.envelopeFrames.all { it in 0f..1f })
        val peak = chattyReply.pcm.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("Normalized conversation peak should be clearly audible, got $peak", peak in 22000..29000)

        // Different random seeds must produce randomized utterances
        val seedA = com.example.audio.OtterSoundSynthesizer.synthesizeConversationUtterance(chattyParams, longQuestionCue, seed = 7)
        val seedB = com.example.audio.OtterSoundSynthesizer.synthesizeConversationUtterance(chattyParams, longQuestionCue, seed = 999)
        assertFalse(
            "Different seeds should synthesize distinct random otter waveforms",
            seedA.pcm.contentEquals(seedB.pcm)
        )

        // All 7 family members (including Cousin, Scholar, Crown Nephew, Bliss Nephew) synthesize valid phrases
        for (voice in com.example.audio.OtterVoice.entries) {
            val reply = com.example.audio.OtterSoundSynthesizer.synthesizeConversationUtterance(
                params = com.example.audio.OtterSynthParams(voice = voice),
                cue = shortCue,
                seed = 42
            )
            assertTrue("Expected valid multi-syllable reply for $voice", reply.syllables.size in 2..10)
            val voicePeak = reply.pcm.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Expected audible peak for $voice, got $voicePeak", voicePeak in 22000..29000)
        }
    }

    @Test
    fun otterTurnTrackerEmitsRisingProsodyCueAfterTrailingSilence() {
        val tracker = com.example.ui.OtterTurnTracker()
        // 1-2 transient voiced frames followed by silence should NOT false-trigger an otter reply
        tracker.onFrame(testFrame(0L, 175f), noiseGateDb = -46f)
        val falseAlarm = tracker.onFrame(testFrame(32L, null), noiseGateDb = -46f)
        assertFalse(falseAlarm.isUserSpeaking)
        assertEquals(null, falseAlarm.completedCue)

        // Genuine rising-intonation phrase (180 Hz -> 230 Hz over 12 frames = 384 ms)
        var t = 100L
        for (i in 0 until 12) {
            val hz = 180f + i * 4.5f
            val step = tracker.onFrame(testFrame(t, hz), noiseGateDb = -46f)
            if (i >= 2) {
                assertTrue("Expected active user speaking state on frame $i", step.isUserSpeaking)
            }
            assertEquals(null, step.completedCue)
            t += 32L
        }

        // 15 frames (~480 ms) of trailing silence completes the user's turn and triggers the otter cue
        var emittedCue: com.example.audio.UserSpeechCue? = null
        for (s in 0 until 15) {
            val step = tracker.onFrame(testFrame(t, null), noiseGateDb = -46f)
            if (step.completedCue != null) {
                emittedCue = step.completedCue
            }
            t += 32L
        }
        assertNotNull("Expected completed UserSpeechCue after 15 trailing silence frames", emittedCue)
        assertTrue("Expected rising question intonation to be detected", emittedCue!!.risingIntonation)
        assertTrue("Expected realistic speech duration, got ${emittedCue.durationMs}", emittedCue.durationMs >= 350L)
    }

    @Test
    fun sensitiveCatNameCallTrackerDetectsShortNameCallsAndSibilantPspsps() {
        val tracker = com.example.ui.OtterTurnTracker()

        // 1. Short 2-frame (~64 ms) voiced name call triggers USER_SPEAKING immediately on frame 2
        // and emits a completed cue after 11 quiet frames (~352 ms).
        val step0 = tracker.onFrame(testFrame(0L, 210f), noiseGateDb = -46f, sensitiveCatCall = true)
        assertFalse(step0.isUserSpeaking)
        val step1 = tracker.onFrame(testFrame(32L, 232f), noiseGateDb = -46f, sensitiveCatCall = true)
        assertTrue("Expected short 2-frame name call to trigger cat listening/tail movement", step1.isUserSpeaking)

        var shortNameCue: com.example.audio.UserSpeechCue? = null
        var t = 64L
        for (s in 0 until 11) {
            val step = tracker.onFrame(testFrame(t, null), noiseGateDb = -46f, sensitiveCatCall = true)
            if (step.completedCue != null) {
                shortNameCue = step.completedCue
            }
            t += 32L
        }
        assertNotNull("Expected completed cat name-call cue after 11 quiet frames", shortNameCue)

        // 2. Unvoiced sibilant "pspsps" call (isVoiced = false, rmsDb above noiseGateDb + 7.5f, centroid >= 2050 Hz)
        val pspspsFrame = { ts: Long ->
            AcousticFrame(
                timestampMs = ts,
                pitchHz = null,
                noteName = null,
                centsOffset = 0f,
                f1Hz = null,
                f2Hz = null,
                f3Hz = null,
                deltaFHz = null,
                apparentVtlCm = null,
                resonanceBrightness = 0.85f,
                spectralCentroidHz = 3200f,
                h1MinusH2Db = null,
                vocalWeight = 0.15f,
                rmsDb = -26f,
                isVoiced = false
            )
        }

        tracker.onFrame(pspspsFrame(1000L), noiseGateDb = -46f, sensitiveCatCall = true)
        val sibilantActive = tracker.onFrame(pspspsFrame(1032L), noiseGateDb = -46f, sensitiveCatCall = true)
        assertTrue("Expected sibilant 'pspsps' call to activate cat tail response", sibilantActive.isUserSpeaking)

        var pspspsCue: com.example.audio.UserSpeechCue? = null
        t = 1064L
        for (s in 0 until 11) {
            val step = tracker.onFrame(testFrame(t, null), noiseGateDb = -46f, sensitiveCatCall = true)
            if (step.completedCue != null) {
                pspspsCue = step.completedCue
            }
            t += 32L
        }
        assertNotNull("Expected completed cue after sibilant 'pspsps' call", pspspsCue)
    }

    @Test
    fun catGreetingAndConversationSynthesizerProducesClickFreeExpressiveWaveforms() {
        for (voice in com.example.audio.CatVoice.entries) {
            for (variation in 0..3) {
                val greetingPcm = com.example.audio.CatSoundSynthesizer.synthesizeGreetingCallPcm(
                    voice = voice,
                    variationIndex = variation,
                    pitchJitter = 1.0
                )
                assertTrue("Cat greeting call should be at least 350ms", greetingPcm.size >= 15435)
                val maxAmp = greetingPcm.maxOf { kotlin.math.abs(it.toInt()) }
                assertTrue("Normalized cat greeting peak should be audible, got $maxAmp", maxAmp in 20000..29500)
                assertTrue("Start sample must be near zero to avoid click", kotlin.math.abs(greetingPcm.first().toInt()) < 300)
                assertTrue("End sample must be near zero to avoid click", kotlin.math.abs(greetingPcm.last().toInt()) < 500)
            }
        }

        val conciseTabbyParams = com.example.audio.CatSynthParams(
            voice = com.example.audio.CatVoice.ORANGE_TABBY,
            pitchScale = 1.0f,
            chattiness = 0.16f,
            excitement = 0.45f,
            purriness = 0.65f,
            mirrorUserProsody = true
        )
        val drawnOutTabbyParams = conciseTabbyParams.copy(chattiness = 0.96f)
        val chattyKittenParams = com.example.audio.CatSynthParams(
            voice = com.example.audio.CatVoice.KITTEN,
            pitchScale = 1.18f,
            chattiness = 0.96f,
            excitement = 0.90f,
            purriness = 0.55f,
            mirrorUserProsody = true
        )
        val shortCue = com.example.audio.UserSpeechCue(durationMs = 380L, risingIntonation = false, energyNormalized = 0.35f)
        val longQuestionCue = com.example.audio.UserSpeechCue(durationMs = 2900L, risingIntonation = true, energyNormalized = 0.88f)

        val conciseReply = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(
            params = conciseTabbyParams,
            cue = shortCue,
            seed = 202
        )
        val drawnOutReply = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(
            params = drawnOutTabbyParams,
            cue = longQuestionCue,
            seed = 202
        )
        val kittenReply = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(
            params = chattyKittenParams,
            cue = longQuestionCue,
            seed = 202
        )

        assertEquals(
            "Concise cat reply must be strictly 1 MRROW syllable",
            listOf(com.example.audio.CatSyllableKind.MRROW),
            conciseReply.syllables
        )
        assertEquals(
            "Drawn-out cat reply must be strictly 1 MRROW syllable",
            listOf(com.example.audio.CatSyllableKind.MRROW),
            drawnOutReply.syllables
        )
        assertEquals(
            "Kitten reply must be strictly 1 MRROW syllable",
            listOf(com.example.audio.CatSyllableKind.MRROW),
            kittenReply.syllables
        )
        assertTrue(
            "Higher mrrow-length slider + longer mirrored user cue must draw out the single MRROW syllable (${drawnOutReply.durationMs}ms vs ${conciseReply.durationMs}ms)",
            drawnOutReply.durationMs > conciseReply.durationMs + 180L
        )
        assertTrue("Cat reply duration must be realistic single-syllable length", kittenReply.durationMs in 350L..800L)
        assertTrue(
            "Cat mouth envelope frames must be populated and normalized",
            drawnOutReply.envelopeFrames.isNotEmpty() && drawnOutReply.envelopeFrames.all { it in 0f..1f }
        )

        val seedA = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(chattyKittenParams, longQuestionCue, seed = 11)
        val seedB = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(chattyKittenParams, longQuestionCue, seed = 888)
        assertFalse(
            "Different seeds should synthesize distinct random cat waveforms",
            seedA.pcm.contentEquals(seedB.pcm)
        )

        for (voice in com.example.audio.CatVoice.entries) {
            for (testSeed in listOf(7, 42, 77, 314, 999)) {
                for (lenSlider in listOf(0.15f, 0.55f, 1.0f)) {
                    val reply = com.example.audio.CatSoundSynthesizer.synthesizeConversationUtterance(
                        params = com.example.audio.CatSynthParams(
                            voice = voice,
                            chattiness = lenSlider,
                            excitement = 0.82f,
                            purriness = 0.75f
                        ),
                        cue = longQuestionCue,
                        seed = testSeed
                    )
                    assertEquals(
                        "Every cat utterance for $voice (seed=$testSeed, len=$lenSlider) must be strictly 1 MRROW ('咕喵') syllable",
                        listOf(com.example.audio.CatSyllableKind.MRROW),
                        reply.syllables
                    )
                    val peak = reply.pcm.maxOf { kotlin.math.abs(it.toInt()) }
                    assertTrue("Expected audible cat peak for $voice, got $peak", peak in 22000..30000)
                }
            }
        }

        // Verify bioacoustic spectral signatures of the hi-fi single-syllable MRROW ("mrrr-aa-ooow" / "咕喵"):
        // Phase 1 (u~0.08): Rolled laryngeal trill onset ("咕-")
        // Phase 2 (u~0.44): Wide-open pharyngeal cry peak ("-喵") where upper harmonics (950-4200 Hz) strongly dominate H1
        // Phase 3 (u~0.68): Mid-closing glide down onto H3 (~1.14 kHz)
        // Phase 4 (u~0.88): Dark rounded "-ooow" jaw closure with natural lung-pressure decay.
        val tabbyMrrow = com.example.audio.CatSoundSynthesizer.synthesizeGreetingCallPcm(
            voice = com.example.audio.CatVoice.ORANGE_TABBY,
            variationIndex = 0,
            pitchJitter = 1.0
        )

        fun bandPeakAndCentroid(
            pcm: ShortArray,
            centerFrac: Double,
            minHz: Double,
            maxHz: Double
        ): Pair<Double, Double> {
            val nFft = 2048
            val start = ((pcm.size - nFft) * centerFrac).toInt().coerceIn(0, pcm.size - nFft)
            val binHz = com.example.audio.CatSoundSynthesizer.SAMPLE_RATE.toDouble() / nFft
            val kMin = (minHz / binHz).toInt().coerceAtLeast(1)
            val kMax = (maxHz / binHz).toInt().coerceAtMost(nFft / 2 - 1)
            var peakMag = 1e-12
            var weightedFreq = 0.0
            var magSum = 1e-12
            for (k in kMin..kMax) {
                var re = 0.0
                var im = 0.0
                val wStep = -2.0 * PI * k / nFft
                for (n in 0 until nFft) {
                    val hann = 0.5 - 0.5 * kotlin.math.cos(2.0 * PI * n / (nFft - 1))
                    val s = (pcm[start + n] / 32768.0) * hann
                    re += s * kotlin.math.cos(wStep * n)
                    im += s * sin(wStep * n)
                }
                val mag = kotlin.math.hypot(re, im)
                if (mag > peakMag) peakMag = mag
                val freq = k * binHz
                weightedFreq += freq * mag
                magSum += mag
            }
            return peakMag to (weightedFreq / magSum)
        }

        val (_, trillOnsetCentroid) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.08, minHz = 200.0, maxHz = 6500.0)
        val (_, openVowelCentroid) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.44, minHz = 200.0, maxHz = 6500.0)
        val (_, closedTailCentroid) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.90, minHz = 200.0, maxHz = 6500.0)

        val (h1BandPeak, _) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.44, minHz = 260.0, maxHz = 680.0)
        val (f1UpperHarmonicPeak, _) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.44, minHz = 950.0, maxHz = 1980.0)
        val (f2TwangHarmonicPeak, _) = bandPeakAndCentroid(tabbyMrrow, centerFrac = 0.44, minHz = 2150.0, maxHz = 4200.0)
        val dominantUpperPeak = maxOf(f1UpperHarmonicPeak, f2TwangHarmonicPeak)

        assertTrue(
            "Upper harmonics (H4..H8) must strongly dominate H1/H2 during open mrrow peak (upper=$dominantUpperPeak vs H1=$h1BandPeak)",
            dominantUpperPeak > h1BandPeak * 3.0
        )
        assertTrue(
            "Feline F2 band (2.15-4.2 kHz) must cut through clearly alongside F1 (F2=$f2TwangHarmonicPeak vs F1=$f1UpperHarmonicPeak)",
            f2TwangHarmonicPeak > f1UpperHarmonicPeak * 0.40
        )
        assertTrue(
            "Open vowel peak must be much brighter than rolled trill [mrrr-] onset ($openVowelCentroid Hz vs $trillOnsetCentroid Hz)",
            openVowelCentroid > trillOnsetCentroid + 400.0
        )
        assertTrue(
            "Open vowel peak must glide down into dark rounded '-ooow' tail ($openVowelCentroid Hz vs $closedTailCentroid Hz)",
            openVowelCentroid > closedTailCentroid + 500.0
        )
        assertTrue(
            "Open-vowel cat spectral centroid should sit in real feline 1.6-3.2 kHz zone, got $openVowelCentroid Hz",
            openVowelCentroid in 1600.0..3200.0
        )

        // Verify MY_CAT single-syllable MRROW ("咕喵") signature:
        val myCatMrrow = com.example.audio.CatSoundSynthesizer.synthesizeGreetingCallPcm(
            voice = com.example.audio.CatVoice.MY_CAT,
            variationIndex = 0,
            pitchJitter = 1.0
        )
        val (myCatH1Open, _) = bandPeakAndCentroid(myCatMrrow, centerFrac = 0.44, minHz = 260.0, maxHz = 460.0)
        val (myCatF1Open, _) = bandPeakAndCentroid(myCatMrrow, centerFrac = 0.44, minHz = 1450.0, maxHz = 2000.0)
        val (myCatScreechBand, _) = bandPeakAndCentroid(myCatMrrow, centerFrac = 0.44, minHz = 4800.0, maxHz = 7500.0)
        assertTrue(
            "MY_CAT open mrrow peak H5/H6 (1.45-2.0 kHz) must exceed H1 by >12 dB (open=$myCatF1Open vs H1=$myCatH1Open)",
            myCatF1Open > myCatH1Open * 4.0
        )
        assertTrue(
            "MY_CAT must roll off naturally above 4.8 kHz without metallic synth screech (screech=$myCatScreechBand vs F1=$myCatF1Open)",
            myCatScreechBand < myCatF1Open * 0.22
        )

        val (myCatMidH3, _) = bandPeakAndCentroid(myCatMrrow, centerFrac = 0.68, minHz = 960.0, maxHz = 1360.0)
        val (myCatMidHigh, _) = bandPeakAndCentroid(myCatMrrow, centerFrac = 0.68, minHz = 1750.0, maxHz = 2400.0)
        assertTrue(
            "MY_CAT mid-closing glide must shift dominant energy down onto H3 (~1.14 kHz) ($myCatMidH3 vs $myCatMidHigh)",
            myCatMidH3 > myCatMidHigh * 1.3
        )

        fun windowRms(pcm: ShortArray, centerFrac: Double): Double {
            val win = 1764
            val st = ((pcm.size - win) * centerFrac).toInt().coerceIn(0, pcm.size - win)
            var sum = 0.0
            for (i in 0 until win) {
                val v = pcm[st + i] / 32768.0
                sum += v * v
            }
            return kotlin.math.sqrt(sum / win)
        }
        val openRms = windowRms(myCatMrrow, 0.44)
        val tailRms = windowRms(myCatMrrow, 0.88)
        assertTrue(
            "Closing jaw '-ooow' tail must decay naturally rather than booming (tail=$tailRms vs open=$openRms)",
            tailRms < openRms * 0.65
        )
    }

    @Test
    fun caudalTailRig_deliversLargeUnclippedSweepAndExactRestPose() {
        val rig = com.example.ui.screens.CaudalTailRig()
        val boundTip = rig.bind(16.8f, 51.8f)
        val boundHipStart = rig.bind(52.8f, 45.2f)
        val boundHipEnd = rig.bind(49.4f, 42.4f)

        // 1. Exact flush rest pose when idle (0, 0, 0)
        rig.pose(0f, 0f, 0f)
        val restTip = rig.map(boundTip, scale = 1f)
        val restErr = kotlin.math.hypot((restTip.x - 16.8f).toDouble(), (restTip.y - 51.8f).toDouble())
        assertTrue("Rest pose tail tip must match original SVG within 0.005 units, got err=$restErr", restErr < 0.005)

        // 2. Sweep across the 2.4s name-call burst and verify dramatic >30-unit peak-to-peak tip travel
        var minTipY = Float.POSITIVE_INFINITY
        var maxTipY = Float.NEGATIVE_INFINITY
        var minTipX = Float.POSITIVE_INFINITY
        var maxTipX = Float.NEGATIVE_INFINITY
        var maxHipDrift = 0.0

        for (step in 0..240) {
            val p = step / 240f
            val angles = com.example.ui.screens.computeNapCatTailAngles(
                burstProgress = p,
                burstActive = step < 240,
                isHearingUserCall = false,
                liveCallPhaseRad = 0f,
                userVoiceLevel = 0f,
                excitement = 0.55f
            )
            rig.pose(angles.hipDeg, angles.midDeg, angles.tipDeg)
            val tip = rig.map(boundTip, scale = 1f)
            if (tip.y < minTipY) minTipY = tip.y
            if (tip.y > maxTipY) maxTipY = tip.y
            if (tip.x < minTipX) minTipX = tip.x
            if (tip.x > maxTipX) maxTipX = tip.x

            val hipS = rig.map(boundHipStart, scale = 1f)
            val hipE = rig.map(boundHipEnd, scale = 1f)
            val driftS = kotlin.math.hypot((hipS.x - 52.8f).toDouble(), (hipS.y - 45.2f).toDouble())
            val driftE = kotlin.math.hypot((hipE.x - 49.4f).toDouble(), (hipE.y - 42.4f).toDouble())
            maxHipDrift = maxOf(maxHipDrift, driftS, driftE)
        }

        val verticalSpan = maxTipY - minTipY
        val outwardDrop = maxTipY - 51.8f
        val upwardLift = 51.8f - minTipY

        assertTrue(
            "Tail tip must sweep >30 SVG units vertically peak-to-peak (got span=$verticalSpan, y=[$minTipY..$maxTipY])",
            verticalSpan > 30.0f
        )
        assertTrue(
            "Outward uncurl must drop tail tip >20 SVG units below rest (got drop=$outwardDrop, maxTipY=$maxTipY)",
            outwardDrop > 20.0f
        )
        assertTrue(
            "Upward chin-ruff thump must lift tail tip >8.5 SVG units above rest without covering pink nose (minTipY=$minTipY)",
            upwardLift > 8.5f && minTipY > 38.5f
        )
        assertTrue(
            "Hip socket root vertices must stay tightly anchored to body (<2.0 units drift), got $maxHipDrift",
            maxHipDrift < 2.0
        )

        // 3. Verify 216.dp circular stage (radius = 108.dp) never clips 148.dp avatar shifted by -10.dp
        val dpPerUnit = 148f / 64f
        val stickerPadUnits = 2.5f
        val maxStageRadiusDp = kotlin.math.hypot(
            ((maxTipX - 32f) * dpPerUnit).toDouble(),
            (-10f + (maxTipY + stickerPadUnits - 32f) * dpPerUnit).toDouble()
        )
        assertTrue(
            "Max outward tail sweep + sticker border must fit inside 108.dp stage radius (got ${maxStageRadiusDp}dp)",
            maxStageRadiusDp < 104.0
        )
    }

    @Test
    fun decimator48kTo16kPreservesPitchAndRejectsHighFrequencyAliasing() {
        val engine = AcousticDspEngine()
        val fs48 = AcousticDspEngine.CAPTURE_SAMPLE_RATE
        // Generate 4096 samples at 48 kHz containing 220 Hz voice tone + 13,500 Hz sibilant hiss
        // (Without anti-aliasing FIR, 13,500 Hz would alias to |16,000 - 13,500| = 2,500 Hz inside F2/F3!)
        val input48k = ShortArray(AcousticDspEngine.FRAME_SIZE * AcousticDspEngine.DECIMATION_FACTOR + 120) { n ->
            val voice = 0.50 * sin(2.0 * PI * 220.0 * n / fs48) +
                0.16 * sin(2.0 * PI * 440.0 * n / fs48)
            val sibilant = 0.25 * sin(2.0 * PI * 13500.0 * n / fs48)
            ((voice + sibilant) * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        val decimated = ShortArray(input48k.size / AcousticDspEngine.DECIMATION_FACTOR + 8)
        val outCount = engine.decimate48kTo16k(input48k, input48k.size, decimated)
        assertTrue("Expected at least 1024 decimated samples, got $outCount", outCount >= AcousticDspEngine.FRAME_SIZE)

        val tailWindow = decimated.copyOfRange(outCount - AcousticDspEngine.FRAME_SIZE, outCount)
        val frame = engine.analyzeFrame(tailWindow, noiseGateDb = -50f)
        assertTrue("Expected voiced frame after 48k->16k FIR decimation", frame.isVoiced)
        assertNotNull(frame.pitchHz)
        assertEquals(220f, frame.pitchHz!!, 2.0f)
        assertEquals("A3", frame.noteName)

        // Pure 13.5 kHz ultrasonic/sibilant signal alone must be strongly attenuated by the 7 kHz Blackman-sinc FIR
        engine.resetState()
        val pureHigh48k = ShortArray(AcousticDspEngine.FRAME_SIZE * AcousticDspEngine.DECIMATION_FACTOR + 120) { n ->
            (0.50 * sin(2.0 * PI * 13500.0 * n / fs48) * Short.MAX_VALUE).toInt().toShort()
        }
        val highDec = ShortArray(pureHigh48k.size / AcousticDspEngine.DECIMATION_FACTOR + 8)
        val highCount = engine.decimate48kTo16k(pureHigh48k, pureHigh48k.size, highDec)
        val highWindow = highDec.copyOfRange(highCount - AcousticDspEngine.FRAME_SIZE, highCount)
        var sumSq = 0.0
        for (s in highWindow) {
            val v = s / 32768.0
            sumSq += v * v
        }
        val rmsDb = 10.0 * kotlin.math.log10((sumSq / highWindow.size).coerceAtLeast(1e-12))
        assertTrue("Expected >35 dB stopband attenuation on 13.5 kHz component, got rmsDb=$rmsDb", rmsDb < -42.0)
    }
}




