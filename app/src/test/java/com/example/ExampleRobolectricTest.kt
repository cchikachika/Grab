package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    org.junit.Assert.assertEquals("Grab", appName)
    org.junit.Assert.assertEquals("com.aistudio.resona.vtxqmn", context.packageName)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_live) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_brother) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_sister) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_talk) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_cousin) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_scholar) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_crown) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_nav_otter_bliss) != null)
    org.junit.Assert.assertEquals("Otter", context.getString(R.string.nav_otter))
    org.junit.Assert.assertEquals("Cat", context.getString(R.string.nav_cat))
    org.junit.Assert.assertEquals("Cousin", context.getString(R.string.otter_voice_cousin))
    org.junit.Assert.assertEquals("Nephew", context.getString(R.string.otter_voice_crown_nephew))
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_nap) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_nap_body) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_nap_head) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_tabby) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_tabby_talk) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_tuxedo) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_calico) != null)
    assertTrue(androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_cat_kitten) != null)
    org.junit.Assert.assertEquals("My Cat", context.getString(R.string.cat_voice_my_cat))
    org.junit.Assert.assertEquals("Call Her Name", context.getString(R.string.cat_action_call_name))
    org.junit.Assert.assertEquals("Flicking her tail!", context.getString(R.string.cat_nap_status_tail_reply))
    org.junit.Assert.assertEquals("Tail + Soft Purr", context.getString(R.string.cat_nap_mode_tail_purr))
    org.junit.Assert.assertEquals("Tail Only (Deep Nap)", context.getString(R.string.cat_nap_mode_tail_only))
    org.junit.Assert.assertEquals("Meow Now", context.getString(R.string.cat_action_meow_now))
    org.junit.Assert.assertEquals("Mrrow", context.getString(R.string.cat_syllable_mrrow))
    org.junit.Assert.assertEquals("Mrrow Length (1 Syllable)", context.getString(R.string.cat_param_meow_length))
    org.junit.Assert.assertEquals("Last Cat Call (1 Syllable)", context.getString(R.string.cat_last_phrase_label))
    org.junit.Assert.assertEquals("Show Resonance Contour Overlay", context.getString(R.string.calibration_show_resonance))
    org.junit.Assert.assertEquals("Mic Paused · Tap to Resume", context.getString(R.string.live_paused_resume))
    org.junit.Assert.assertEquals("Target 58-92%", context.getString(R.string.res_target_brightness_fmt, 58, 92))
    org.junit.Assert.assertEquals("Mean 198 Hz", context.getString(R.string.spec_metric_mean_only, 198))
  }

  @Test
  @Config(sdk = [36], qualifiers = "zh-rHK")
  fun `hk locale strings resolve and format cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    org.junit.Assert.assertEquals("即時", context.getString(R.string.nav_live))
    org.junit.Assert.assertEquals("水獺", context.getString(R.string.nav_otter))
    org.junit.Assert.assertEquals("貓咪", context.getString(R.string.nav_cat))
    org.junit.Assert.assertEquals("愛貓", context.getString(R.string.cat_voice_my_cat))
    org.junit.Assert.assertEquals("呼喚愛貓", context.getString(R.string.cat_action_call_name))
    org.junit.Assert.assertEquals("正在搖尾回應你！", context.getString(R.string.cat_nap_status_tail_reply))
    org.junit.Assert.assertEquals("橘貓", context.getString(R.string.cat_voice_tabby))
    org.junit.Assert.assertEquals("隨機喵叫", context.getString(R.string.cat_action_meow_now))
    org.junit.Assert.assertEquals("咕喵", context.getString(R.string.cat_syllable_mrrow))
    org.junit.Assert.assertEquals("咕喵拖音長度（單音節）", context.getString(R.string.cat_param_meow_length))
    org.junit.Assert.assertEquals("上一聲貓叫（單音節）", context.getString(R.string.cat_last_phrase_label))
    org.junit.Assert.assertEquals("表親", context.getString(R.string.otter_voice_cousin))
    org.junit.Assert.assertEquals("皇冠外甥", context.getString(R.string.otter_voice_crown_nephew))
    org.junit.Assert.assertEquals("開心姪仔", context.getString(R.string.otter_voice_bliss_nephew))
    org.junit.Assert.assertEquals("隨機發聲", context.getString(R.string.otter_action_chatter_now))
    org.junit.Assert.assertEquals("需要咪高峰權限", context.getString(R.string.mic_permission_title))
    org.junit.Assert.assertEquals("校準與私隱", context.getString(R.string.calibration_sheet_title))
    org.junit.Assert.assertEquals("顯示共鳴走勢疊加線", context.getString(R.string.calibration_show_resonance))
    org.junit.Assert.assertEquals("咪高峰已暫停 · 點擊繼續", context.getString(R.string.live_paused_resume))
    org.junit.Assert.assertEquals("目標 58-92%", context.getString(R.string.res_target_brightness_fmt, 58, 92))
    org.junit.Assert.assertEquals("平均 198 Hz", context.getString(R.string.spec_metric_mean_only, 198))
    org.junit.Assert.assertEquals("82% 達標", context.getString(R.string.clips_target_pct, 82))
    org.junit.Assert.assertEquals("91% 契合", context.getString(R.string.spec_fit_score, 91))
    org.junit.Assert.assertEquals("有聲比例 75%", context.getString(R.string.spec_metric_voiced_pct, 75))
    org.junit.Assert.assertEquals("參考音 196 Hz", context.getString(R.string.chart_drone_label, 196))
  }

  @Test
  fun `configs and settings stay consistent across sections and viewmodel restarts`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    app.getSharedPreferences("resona_calibration", Context.MODE_PRIVATE).edit().clear().commit()

    val vm1 = com.example.ui.ResonaViewModel(app)
    val deadline = System.currentTimeMillis() + 3000L
    while (vm1.presets.value.size < 3 && System.currentTimeMillis() < deadline) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(20L)
    }
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    assertTrue("Expected built-in presets to load", vm1.presets.value.size >= 3)

    // 1. Default Feminizing preset (165-255 Hz -> center 210 Hz) syncs Drone frequency automatically
    org.junit.Assert.assertEquals("Feminizing", vm1.activePreset.value.name)
    org.junit.Assert.assertEquals(210f, vm1.droneState.value.frequencyHz, 0.5f)
    assertTrue(vm1.droneState.value.followsGoalPreset)

    // 2. Switching Goal Preset to Masculinizing (85-145 Hz -> center 115 Hz) syncs activePreset AND Drone
    val mascPreset = vm1.presets.value.first { it.name == "Masculinizing" }
    vm1.selectPreset(mascPreset.id)
    val syncDeadline = System.currentTimeMillis() + 2000L
    while (vm1.activePreset.value.id != mascPreset.id && System.currentTimeMillis() < syncDeadline) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(15L)
    }
    for (i in 0 until 10) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      if (kotlin.math.abs(vm1.droneState.value.frequencyHz - mascPreset.pitchCenterHz) < 0.5f) break
      Thread.sleep(15L)
    }
    org.junit.Assert.assertEquals(mascPreset.id, vm1.activePreset.value.id)
    org.junit.Assert.assertEquals(mascPreset.pitchCenterHz, vm1.droneState.value.frequencyHz, 0.5f)

    // 3. Manual Drone Hz adjustment locks custom Hz across preset changes until snapped back to goal
    vm1.setDroneFrequency(220f)
    org.junit.Assert.assertFalse(vm1.droneState.value.followsGoalPreset)
    org.junit.Assert.assertEquals(220f, vm1.droneState.value.frequencyHz, 0.05f)

    val androPreset = vm1.presets.value.first { it.name == "Androgynous" }
    vm1.selectPreset(androPreset.id)
    val androDeadline = System.currentTimeMillis() + 2000L
    while (vm1.activePreset.value.id != androPreset.id && System.currentTimeMillis() < androDeadline) {
      org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
      Thread.sleep(15L)
    }
    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
    // Custom 220 Hz stays intact until user explicitly snaps back to goal center
    org.junit.Assert.assertEquals(220f, vm1.droneState.value.frequencyHz, 0.05f)
    vm1.snapDroneToGoalCenter()
    org.junit.Assert.assertTrue(vm1.droneState.value.followsGoalPreset)
    org.junit.Assert.assertEquals(androPreset.pitchCenterHz, vm1.droneState.value.frequencyHz, 0.5f)

    // 4. Modify global calibration, display, resonance drill, drone, companion, and mic pause settings
    vm1.setNoiseGateDb(-38f)
    vm1.setSmoothingFactor(0.52f)
    vm1.setShowNoteNames(false)
    vm1.setShowTargetBand(false)
    vm1.setShowResonanceOverlay(false)
    vm1.setSelectedResonanceDrill("dark_expand")
    vm1.setDroneTimbre(com.example.audio.DroneTimbre.entries.last())
    vm1.setDroneVolume(0.74f)
    vm1.setCatTailOnlyNap(true)
    vm1.setCatPitchScale(1.18f)
    vm1.setCatChattiness(0.64f)
    vm1.setCatExcitement(0.81f)
    vm1.setCatPurriness(0.77f)
    vm1.setCatMirrorProsody(false)
    vm1.setOtterPitchScale(0.91f)
    vm1.setOtterChattiness(0.48f)
    vm1.setOtterExcitement(0.69f)
    vm1.setOtterMirrorProsody(false)
    vm1.stopMonitoring(fromUserAction = true)
    vm1.setOtterTalkTabActive(true)

    org.junit.Assert.assertFalse(vm1.calibrationPrefs.value.micMonitoringEnabled)
    org.junit.Assert.assertFalse(vm1.liveState.value.showResonanceOverlay)
    org.junit.Assert.assertEquals(
      com.example.ui.OtterTalkPhase.PAUSED,
      vm1.otterTalkState.value.phase
    )

    // 5. Re-instantiate ViewModel to simulate config change / process restart and verify 100% persistence
    val vm2 = com.example.ui.ResonaViewModel(app)
    val prefs2 = vm2.calibrationPrefs.value
    org.junit.Assert.assertEquals(androPreset.id, prefs2.activePresetId)
    org.junit.Assert.assertEquals(-38f, prefs2.noiseGateDb, 0.01f)
    org.junit.Assert.assertEquals(0.52f, prefs2.smoothingFactor, 0.01f)
    org.junit.Assert.assertFalse(prefs2.showNoteNames)
    org.junit.Assert.assertFalse(prefs2.showTargetBand)
    org.junit.Assert.assertFalse(prefs2.showResonanceOverlay)
    org.junit.Assert.assertFalse(prefs2.micMonitoringEnabled)
    org.junit.Assert.assertEquals("dark_expand", prefs2.selectedResonanceDrillId)

    org.junit.Assert.assertFalse(vm2.liveState.value.showResonanceOverlay)
    org.junit.Assert.assertEquals(androPreset.pitchCenterHz, vm2.droneState.value.frequencyHz, 0.5f)
    org.junit.Assert.assertTrue(vm2.droneState.value.followsGoalPreset)
    org.junit.Assert.assertEquals(com.example.audio.DroneTimbre.entries.last(), vm2.droneState.value.timbre)
    org.junit.Assert.assertEquals(0.74f, vm2.droneState.value.volume, 0.01f)

    org.junit.Assert.assertTrue(vm2.otterTalkState.value.catTailOnlyNap)
    org.junit.Assert.assertEquals(1.18f, vm2.otterTalkState.value.catParams.pitchScale, 0.01f)
    org.junit.Assert.assertEquals(0.64f, vm2.otterTalkState.value.catParams.chattiness, 0.01f)
    org.junit.Assert.assertEquals(0.81f, vm2.otterTalkState.value.catParams.excitement, 0.01f)
    org.junit.Assert.assertEquals(0.77f, vm2.otterTalkState.value.catParams.purriness, 0.01f)
    org.junit.Assert.assertFalse(vm2.otterTalkState.value.catParams.mirrorUserProsody)
    org.junit.Assert.assertEquals(0.91f, vm2.otterTalkState.value.params.pitchScale, 0.01f)
    org.junit.Assert.assertEquals(0.48f, vm2.otterTalkState.value.params.chattiness, 0.01f)
    org.junit.Assert.assertEquals(0.69f, vm2.otterTalkState.value.params.excitement, 0.01f)
    org.junit.Assert.assertFalse(vm2.otterTalkState.value.params.mirrorUserProsody)
    org.junit.Assert.assertEquals(com.example.ui.OtterTalkPhase.PAUSED, vm2.otterTalkState.value.phase)
  }
}

