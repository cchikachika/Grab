# Grab — Offline Voice Pitch & Resonance Training Studio

**Languages:** [English](#english) | [日本語 (Japanese)](#日本語-japanese) ([README.ja.md](README.ja.md)) | [繁體中文（香港）](#繁體中文香港) ([README.zh-HK.md](README.zh-HK.md))

**Official Website (`github.io`) & Release APK:** [Live Landing Page (`cchikachika.github.io/Grab`)](https://cchikachika.github.io/Grab/) | [GitHub Releases (`v14.1`)](https://github.com/cchikachika/Grab/releases/latest) | [Direct APK (`releases/Grab-v14.1-release.apk`)](releases/Grab-v14.1-release.apk) | [Landing Page Source (`docs/index.html`)](docs/index.html)

---

> **IMPORTANT NOTICE — VIBE-CODED PROJECT / NO WARRANTY PROVIDED**
>
> - **EN:** Grab is an experimental **vibe-coded project**. It is provided strictly **"AS IS"**, **WITHOUT WARRANTY OF ANY KIND**, express or implied, including without limitation any warranties of accuracy, reliability, fitness for a particular purpose, or non-infringement. It is **not** a medical, clinical, diagnostic, or certified speech-therapy tool. Download, install, and use entirely at your own risk.
> - **JP:** 本プロジェクト（Grab）は実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。本ソフトウェアおよび公開APKは **「現状有姿（AS IS）」** で提供され、明示または黙示を問わず **いかなる保証（無保証 / NO WARRANTY）も提供されません**。医療機器・臨床診断・公認言語聴覚療法ツールではありません。導入および利用はすべて自己責任で行ってください。
> - **HK:** 本項目（Grab）屬實驗性質的 **Vibe-Coded 項目**，純粹按 **「現狀（AS IS）」** 提供，**概不提供任何明示或暗示的保證（NO WARRANTY）**，包括但不限於準確性、穩定性或特定用途適用性保證。本程式並非醫療、臨床診斷或認證言語治療工具，下載、安裝及使用風險概由使用者自行承擔。

---

## Screen Captures (Synthetic UI Renders)

All screen captures below are rendered directly from Jetpack Compose code using synthetic acoustic telemetry (zero personal device screenshots or user recordings).

| Live Pitch & Resonance Monitor | 2D F1 / F2 Vowel Resonance Map | Goal-Synced Reference Drone |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Resonance Map](docs/screenshots/02-resonance-map.png) | ![Reference Drone](docs/screenshots/03-reference-drone.png) |
| **Real-Time F0, VTL (cm) & H1-H2 Weight** | **16th-Order LPC Vowel Quadrilateral** | **Pure Sine / Warm Hum / Soft Harmonics** |

| Offline Practice Clips Vault | Multi-Factor Voice Spec & Coaching |
| :---: | :---: |
| ![Practice Clips](docs/screenshots/04-practice-clips.png) | ![Voice Spec Detail](docs/screenshots/05-voice-spec-detail.png) |
| **Private Recordings Tagged with Hz, VTL & Target %** | **Synchronized Contour Replay & Goal Fit Score** |

---

## Compiled Release APK & Official Website

- **Live `github.io` Landing Page:** [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/) (source in [`docs/index.html`](docs/index.html))
- **Official GitHub Releases Page (`v14.1`):** [`https://github.com/cchikachika/Grab/releases/latest`](https://github.com/cchikachika/Grab/releases/latest)
- **Repository Release Folder:** [`releases/README.md`](releases/README.md)
  - APK: [`releases/Grab-v14.1-release.apk`](releases/Grab-v14.1-release.apk) (`v14.1`, `versionCode 15`, 48 kHz Native Audio Engine, R8-minified & resource-shrunk, APK Signature Scheme v2 verified, ~1.6 MB, Android 7.0+ / `minSdk 24`)
  - SHA-256 Checksum (`27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1`): [`releases/Grab-v14.1-release.apk.sha256`](releases/Grab-v14.1-release.apk.sha256)
  - Release Notes: [`releases/RELEASE_NOTES_v14.1.md`](releases/RELEASE_NOTES_v14.1.md)

---

## English

### Overview

**Grab** is a 100% offline, privacy-first Android voice pitch and formant resonance training studio built with Kotlin, Jetpack Compose, and Material 3. All digital signal processing (DSP), formant estimation, reference tone generation, and SQLite practice history execute locally on your device with zero cloud calls, zero analytics, and zero ads.

### Core Voice Training Modules

1. **Real-Time Pitch & Resonance Monitor (`Live`)**
   - Native 48 kHz mono PCM16 capture and full-bandwidth 48 kHz WAV clip recording, paired with a 21-tap Blackman-sinc anti-aliasing FIR 3:1 decimator (16 kHz) for parabolic-interpolated YIN fundamental frequency (`F0`) tracking and well-conditioned 16-pole LPC vocal-tract analysis.
   - Vowel-invariant formant spacing (`Delta-F`), estimated Apparent Vocal Tract Length (`VTL` in cm), and glottal vocal weight (`H1 - H2` in dB + spectral tilt).
   - Scrolling pitch & resonance contour canvas with customizable target bands (`Feminizing`, `Androgynous`, `Masculinizing`, or custom user presets) synchronized consistently across every tab.
2. **2D Vowel Resonance Map & Guided Drills (`Resonance`)**
   - Real-time 16th-order Levinson-Durbin LPC vocal-tract peak tracking (`F1`, `F2`, `F3`).
   - Interactive `F1` (jaw openness) vs. `F2` (oral brightness) vowel quadrilateral with cardinal vowel landmarks (`/i/`, `/e/`, `/ae/`, `/a/`, `/u/`) and guided resonance shaping drills.
3. **Goal-Synced Reference Pitch Drone (`Drone`)**
   - Continuous 48 kHz phase-coherent reference tone (`Pure Sine`, `Warm Hum`, `Soft Harmonics`) that automatically tracks your active Goal Preset center frequency or locks to a custom Hz target while you monitor your live voice.
4. **Offline Practice Clips & Multi-Factor Voice Spec (`Clips`)**
   - Record full-bandwidth 48 kHz private practice clips locally, scrub synchronized pitch and resonance contours, re-score any clip against different saved goal presets, and review research-backed multi-factor coaching feedback (`F0` pitch zone, `VTL`/`Delta-F` tract size, `H1-H2` glottal weight, and intonation range in semitones).

### Privacy & Permissions

- Requests **only** `android.permission.RECORD_AUDIO` (with `android.hardware.microphone` marked optional).
- **No** `INTERNET` permission — network transmission is impossible at the OS sandbox level.

### Build & Test Locally

```bash
# Run JVM DSP unit tests and Robolectric tests
./gradlew :app:testDebugUnitTest

# Assemble debug APK
./gradlew :app:assembleDebug
```

### Disclaimer & No Warranty

This project was built through **vibe coding** as a personal/experimental creation. **NO WARRANTY IS PROVIDED.** The authors and contributors disclaim all liability for any damages, audio loudness discomfort, vocal strain, or data loss arising from the use of this software. Do not use at excessive speaker/headphone volume, and consult a qualified clinician before undertaking intensive vocal modification practice.

---

## 日本語 (Japanese)

完全版の日本語ドキュメントは [README.ja.md](README.ja.md) でもご覧いただけます。

### 重要なお知らせ（バイブコーディング・無保証）

**Grab** は **バイブコーディング（Vibe-Coded）** によって制作された実験的オープンソース／個人プロジェクトです。本ソフトウェアおよび配布APKは **「現状有姿（AS IS）」かつ完全無保証（NO WARRANTY）** で提供されます。動作の正確性、安全性、特定目的への適合性について一切保証いたしません。また、本アプリは医療機器や公認の言語聴覚療法ツールではありません。音量や発声負荷に十分注意し、すべて利用者ご自身の責任でご利用ください。

### 概要と主な機能

**Grab** は、Kotlin・Jetpack Compose・Material 3 で構築された **完全オフライン・プライバシー重視** の Android 向け音声ピッチ＆声道共鳴トレーニングスタジオです。

- **リアルタイム・ピッチ＆共鳴モニター（Live）:** YIN アルゴリズムによる基本周波数（`F0` / Hz・音名）、母音非依存フォルマント間隔（`Delta-F`）、推定声道長（`VTL` cm）、声帯ウェイト（`H1 - H2` dB）をリアルタイム描画。目標プリセットと各種表示設定はすべての画面間で一貫して同期されます。
- **2D 母音フォルマント共鳴マップ（Resonance）:** 16次 LPC（Levinson-Durbin 法）により `F1`（開口度）と `F2`（口腔の明るさ）を母音四辺形上にリアルタイムプロットし、ガイド付き共鳴シェイピング練習を収録。
- **目標プリセット連動リファレンス・ドローン（Drone）:** 選択中の目標プリセットの中心周波数に自動追従（または手動 Hz 固定）する基準音ジェネレーター（`Pure Sine` / `Warm Hum` / `Soft Harmonics`）。
- **練習クリップ＆多角的音響スペック分析（Clips）:** 端末内のみで練習音声を録音し、ピッチ＆共鳴軌跡と同期再生。プリセット別の適合スコア（`% fit`）再計算や多角的な音響コーチング診断を確認できます。
- **完全オフライン設計:** 権限は `RECORD_AUDIO`（マイク）のみ。`INTERNET` 権限を持たないため、音声データが外部送信されることは一切ありません。

---

## 繁體中文（香港）

完整香港繁體中文說明亦可參閱 [README.zh-HK.md](README.zh-HK.md)。

### 重要聲明（Vibe-Coded 項目・概不提供任何保證）

**Grab** 是一個透過 **Vibe Coding** 開發的實驗性質項目。本軟件、原始碼及發佈之 APK 均純粹按 **「現狀（AS IS）」** 提供，**不附帶任何明示或暗示之保證（NO WARRANTY）**，包括但不限於準確性、可靠性、無錯誤或特定用途適用性。本程式並非醫療器材、臨床診斷或認證言語治療工具；使用時請注意揚聲器／耳機音量及聲帶負荷，一切使用風險概由用家自行承擔。

### 項目簡介與核心功能

**Grab** 是一款以 Kotlin、Jetpack Compose 及 Material 3 打造的 **100% 離線、私隱優先** Android 聲音音高與聲道共鳴訓練工作室。所有音訊 DSP 分析、參考音合成與練習錄音儲存均只在本機執行，絕無雲端連線、無追蹤分析、無廣告。

- **即時音高與共鳴監測（即時 / Live）：** 採用 YIN 基頻追蹤演算法即時顯示 `Hz` 與音名，並同時估算跨母音共振峰間距（`Delta-F`）、等效聲道長度（`VTL` cm）及聲門閉合重量（`H1 - H2` dB），支援多組目標預設並跨分頁一致同步設定。
- **2D 母音共鳴地圖（共鳴 / Resonance）：** 以 16 階 LPC 線性預測編碼即時追蹤 `F1`（下顎開口度）與 `F2`（口腔明亮度），在母音四邊形上繪製發聲軌跡並提供循序漸進的共鳴塑形練習。
- **目標同步參考音產生器（參考音 / Drone）：** 提供 `Pure Sine`、`Warm Hum`、`Soft Harmonics` 三種連續相位音色，可自動跟隨目標預設中心頻率或手動鎖定自訂 `Hz`。
- **本機錄音片段與多維度聲學分析報告（片段 / Clips）：** 離線錄製練習片段、同步回放音高與共鳴曲線、切換不同目標預設即時重算契合度評分（`% fit`），並提供多維度發聲調整建議。
- **極致私隱保障：** 僅申請 `android.permission.RECORD_AUDIO` 咪高峰權限，**完全不申請 `INTERNET` 網絡權限**，從系統底層確保聲音永不外傳。
