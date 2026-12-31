# Grab — Offline Voice Resonance Studio & Bioacoustic Companion

**Languages:** [English](#english) | [日本語 (Japanese)](#日本語-japanese) ([README.ja.md](README.ja.md)) | [繁體中文（香港）](#繁體中文香港) ([README.zh-HK.md](README.zh-HK.md))

**Official Website (`github.io`) & Release APK:** [Live Landing Page (`cchikachika.github.io/Grab-VoiceTrain`)](https://cchikachika.github.io/Grab-VoiceTrain/) | [GitHub Releases (`v14.0`)](https://github.com/cchikachika/Grab-VoiceTrain/releases/latest) | [Direct APK (`releases/Grab-v14.0-release.apk`)](releases/Grab-v14.0-release.apk) | [Landing Page Source (`docs/index.html`)](docs/index.html)

---

> **IMPORTANT NOTICE — VIBE-CODED PROJECT / NO WARRANTY PROVIDED**
>
> - **EN:** Grab is an experimental **vibe-coded project**. It is provided strictly **"AS IS"**, **WITHOUT WARRANTY OF ANY KIND**, express or implied, including without limitation any warranties of accuracy, reliability, fitness for a particular purpose, or non-infringement. It is **not** a medical, clinical, diagnostic, or certified speech-therapy tool. Download, install, and use entirely at your own risk.
> - **JP:** 本プロジェクト（Grab）は実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。本ソフトウェアおよび公開APKは **「現状有姿（AS IS）」** で提供され、明示または黙示を問わず **いかなる保証（無保証 / NO WARRANTY）も提供されません**。医療機器・臨床診断・公認言語聴覚療法ツールではありません。導入および利用はすべて自己責任で行ってください。
> - **HK:** 本項目（Grab）屬實驗性質的 **Vibe-Coded 項目**，純粹按 **「現狀（AS IS）」** 提供，**概不提供任何明示或暗示的保證（NO WARRANTY）**，包括但不限於準確性、穩定性或特定用途適用性保證。本程式並非醫療、臨床診斷或認證言語治療工具，下載、安裝及使用風險概由使用者自行承擔。

---

## Screen Captures (Synthetic UI Renders)

All screen captures below are rendered directly from Jetpack Compose code using synthetic test telemetry (zero personal device screenshots or user recordings).

| Live Pitch & Resonance | Cat Companion (`咕喵` / HK) | Otter Family Companion |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Cat Companion HK](docs/screenshots/02-cat-companion-hk.png) | ![Otter Companion](docs/screenshots/03-otter-companion.png) |
| **Real-Time F0, VTL & Vocal Weight** | **1-Syllable `咕喵` & Nap Tail Rig** | **7-Persona Multi-Syllable Chatter** |

| 2D F1 / F2 Vowel Resonance Map | Goal-Synced Reference Pitch Drone |
| :---: | :---: |
| ![Resonance Map](docs/screenshots/04-resonance-map.png) | ![Reference Drone](docs/screenshots/05-reference-drone.png) |
| **Live LPC Formant Tracking (`/i/` to `/u/`)** | **Harmonic Reference Tone (`Pure Sine` / `Warm Hum`)** |

---

## Compiled Release APK & Release Page

- **Dedicated Repository Release Page:** [`releases/README.md`](releases/README.md) (plus GitHub Pages web release page at [`docs/index.html`](docs/index.html) with [`docs/apk/Grab-v14.0-release.apk`](docs/apk/Grab-v14.0-release.apk))
- **Pre-Compiled Universal Release APK:**
  - APK: [`releases/Grab-v14.0-release.apk`](releases/Grab-v14.0-release.apk) (`v14.0`, `versionCode 14`, R8-minified & resource-shrunk, APK Signature Scheme v2 verified, ~1.6 MB, Android 7.0+ / `minSdk 24`)
  - SHA-256 Checksum (`69412e747f025e5ce01d190c937509edfc2d5a39cf1d1dc60ed37af9211ee9a0`): [`releases/Grab-v14.0-release.apk.sha256`](releases/Grab-v14.0-release.apk.sha256)
  - Release Notes: [`releases/RELEASE_NOTES_v14.0.md`](releases/RELEASE_NOTES_v14.0.md)
- **Automated GitHub Releases Page Publishing:**
  - Workflow: [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml)
  - Automatically publishes the official **GitHub Release (`v14.0`)** with [`releases/RELEASE_NOTES_v14.0.md`](releases/RELEASE_NOTES_v14.0.md) and attaches `Grab-v14.0-release.apk` + `.sha256` whenever you push to `main` / `master`, push a `v*` tag, or click **Run workflow** in GitHub Actions.

---

## English

### Overview

**Grab** is a 100% offline, privacy-first Android voice training studio and bioacoustic animal companion built with Kotlin, Jetpack Compose, and Material 3. All digital signal processing (DSP), formant estimation, waveform synthesis, and SQLite storage execute locally on your device with zero cloud calls, zero analytics, and zero ads.

### Key Features

1. **Real-Time Pitch & Resonance Monitor (`Live`)**
   - Low-latency 16 kHz mono PCM16 analysis powered by YIN fundamental frequency (`F0`) tracking.
   - Vowel-invariant formant spacing (`Delta-F`), estimated Apparent Vocal Tract Length (`VTL` in cm), and glottal vocal weight (`H1 - H2` in dB + spectral tilt).
   - Scrolling pitch & resonance contour canvas with customizable target bands (`Feminizing`, `Androgynous`, `Masculinizing`, or custom user presets).
2. **2D Vowel Resonance Map (`Resonance`)**
   - Real-time 16th-order Levinson-Durbin LPC vocal-tract peak tracking (`F1`, `F2`, `F3`).
   - Interactive `F1` (jaw openness) vs. `F2` (oral brightness) vowel quadrilateral with cardinal vowel landmarks (`/i/`, `/e/`, `/ae/`, `/a/`, `/u/`) and guided resonance shaping drills.
3. **Goal-Synced Reference Pitch Drone (`Drone`)**
   - Continuous phase-coherent reference tone (`Pure Sine`, `Warm Hum`, `Soft Harmonics`) that automatically tracks your active Goal Preset center frequency or locks to a custom Hz target.
4. **Bioacoustic Cat Companion (`Cat`)**
   - Ground-truth physical vocal-tract synthesizer calibrated to domestic cat (`Felis catus`) acoustic spectrograms.
   - Strictly restricted to realistic **single-syllable rolled `Mrrow` (`咕喵`)** vocalizations shaped by pitch, drawl length, excitement, purr-trill richness, and rising-question prosody mirroring.
   - Interactive **Curled Nap Cat (`My Cat`)** stage with a 24-segment caudal-spine tail rig that sweeps and flicks in response to calling her name or `pspsps` sibilants, supporting both `Tail + Soft Purr` and silent `Tail Only (Deep Nap)` modes.
5. **Bioacoustic Otter Family Companion (`Otter`)**
   - Turn-taking conversational synthesizer across 7 otter personas (`Classic`, `Brother`, `Sister`, `Cousin`, `Scholar`, `Nephew`, `Lil Nephew`) rendering expressive multi-syllable `Coo`, `Chirp`, `Trill`, `Squeak`, and `Whistle` replies.
6. **Local Voice Clips & Acoustic Spec Sheet (`Clips`)**
   - Record practice clips locally, inspect pitch/brightness/voiced-ratio fit scores against any preset, scrub playback, and tag notes completely offline.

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

**Grab** は、Kotlin・Jetpack Compose・Material 3 で構築された **完全オフライン・プライバシー重視** の Android 向け音声共鳴トレーニング＆バイオアコースティック（生物音響）コンパニオンアプリです。

- **リアルタイム・ピッチ＆共鳴モニター（Live）:** YIN アルゴリズムによる基本周波数（`F0` / Hz・音名）、フォルマント間隔（`Delta-F`）、推定声道長（`VTL` cm）、声帯ウェイト（`H1 - H2` dB）をリアルタイム描画。
- **2D 母音フォルマント共鳴マップ（Resonance）:** 16次 LPC（Levinson-Durbin 法）により `F1`（口の開き）と `F2`（口腔の明るさ）を母音四辺形上にリアルタイムプロット。
- **目標プリセット連動リファレンス・ドローン（Drone）:** 選択中の目標プリセットの中心周波数に自動追従（または手動 Hz 固定）する基準音シンセサイザー（`Pure Sine` / `Warm Hum` / `Soft Harmonics`）。
- **単音節「咕喵（Mrrow）」猫バイオアコースティック対話＆尻尾アニメーション（Cat）:** 本物の飼い猫のスペクトログラムに基づき、最も自然でハイファイな **1音節の「咕喵（Mrrow）」** のみを物理モデル合成。丸くなって眠る愛猫モードでは、名前を呼ぶと24セグメント骨格の尻尾が大きく揺れて応えます（声なし「尻尾のみ」モード対応）。
- **カワウソファミリー対話シンセサイザー（Otter）:** 7匹の個性豊かなカワウソキャラクターが、話しかけた長さや疑問文のイントネーションに呼応して多音節の鳴き声で返事します。
- **完全オフライン設計:** 権限は `RECORD_AUDIO`（マイク）のみ。`INTERNET` 権限を持たないため、音声データが外部送信されることは一切ありません。

### APK のインストールとリリース公開

- リポジトリ同梱のコンパイル済み Release APK: [`releases/Grab-v14.0-release.apk`](releases/Grab-v14.0-release.apk)（Android 7.0 以上対応、V2 署名検証済み）。
- GitHub Actions ワークフロー（[`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml)）により、`v*` タグのプッシュまたは Actions タブからの手動実行で **GitHub Releases** へ自動的にコンパイル済み APK が公開されます。

---

## 繁體中文（香港）

完整香港繁體中文說明亦可參閱 [README.zh-HK.md](README.zh-HK.md)。

### 重要聲明（Vibe-Coded 項目・概不提供任何保證）

**Grab** 是一個透過 **Vibe Coding** 開發的實驗性質項目。本軟件、原始碼及發佈之 APK 均純粹按 **「現狀（AS IS）」** 提供，**不附帶任何明示或暗示之保證（NO WARRANTY）**，包括但不限於準確性、可靠性、無錯誤或特定用途適用性。本程式並非醫療器材、臨床診斷或認證言語治療工具；使用時請注意揚聲器／耳機音量及聲帶負荷，一切使用風險概由用家自行承擔。

### 項目簡介與核心功能

**Grab** 是一款以 Kotlin、Jetpack Compose 及 Material 3 打造的 **100% 離線、私隱優先** Android 聲音共鳴訓練室及生物聲學寵物互動伴侶。所有音訊分析、物理聲道合成與錄音儲存均只在本機執行，絕無雲端連線、無追蹤分析、無廣告。

- **即時音高與共鳴監測（即時 / Live）：** 採用 YIN 基頻追蹤演算法即時顯示 `Hz` 與音名，並同時估算跨母音共振峰間距（`Delta-F`）、等效聲道長度（`VTL` cm）及聲帶重量（`H1 - H2` dB），支援多組目標預設並跨頁面同步設定。
- **2D 母音共鳴地圖（共鳴 / Resonance）：** 以 16 階 LPC 線性預測編碼即時追蹤 `F1`（口腔開合度）與 `F2`（口腔明亮度），在母音四邊形上繪製發聲軌跡並提供共鳴引導練習。
- **目標同步參考音產生器（參考音 / Drone）：** 提供 `Pure Sine`、`Warm Hum`、`Soft Harmonics` 三種柔和音色，可自動跟隨目標預設中心頻率或手動鎖定自訂 `Hz`。
- **單音節「咕喵」高擬真貓咪合成器與熟睡搖尾互動（貓咪 / Cat）：** 根據真實家貓聲譜校準物理聲道與喉部顫音模型，嚴格限制為 **單音節高擬真「咕喵（Mrrow）」** 回應，可微調音調、單音節拖音長度、興奮度及呼嚕顫音濃度。「愛貓」蜷縮熟睡模式配備 24 節尾椎骨骼動畫，呼喚名字或發出 `pspsps` 即可觸發大幅度搖尾回應（支援「搖尾 + 輕柔呼嚕」或靜音「只搖尾巴（熟睡）」）。
- **水獺家族多音節對話合成器（水獺 / Otter）：** 內置 7 位水獺家族角色，會因應你的句長與上揚疑問語氣隨機合成多音節叫聲回應。
- **本機錄音片段與聲學分析報告（片段 / Clips）：** 離線錄製練習片段、檢視達標率與契合度評分，並隨時重播比對。
- **極致私隱保障：** 僅申請 `android.permission.RECORD_AUDIO` 咪高峰權限，**完全不申請 `INTERNET` 網絡權限**，從系統底層確保聲音永不外傳。

### 下載編譯版 APK 與 GitHub Releases 發佈

- 直接下載儲存庫內已編譯及通過 V2 簽章驗證的 Release APK：[`releases/Grab-v14.0-release.apk`](releases/Grab-v14.0-release.apk)（支援 Android 7.0+ / API 24–37，約 1.6 MB）。
- 儲存庫已配置自動化發佈流程 [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml)：推送 `v*` 標籤（例如 `v14.0`）或於 GitHub **Actions** 頁面手動點擊 **Run workflow**，即可自動編譯並發佈 APK 至 **GitHub Releases**。
