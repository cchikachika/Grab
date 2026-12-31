# Grab Release Page — Compiled Android APK Downloads

**Official Website (`github.io`):** [https://cchikachika.github.io/Grab/](https://cchikachika.github.io/Grab/) | **GitHub Releases:** [https://github.com/cchikachika/Grab/releases](https://github.com/cchikachika/Grab/releases)

**Back to Project Home:** [README.md](../README.md) | [日本語 README](../README.ja.md) | [繁體中文（香港）README](../README.zh-HK.md)

---

> **VIBE-CODED PROJECT / NO WARRANTY ("AS IS")**
>
> - **EN:** This is an experimental **vibe-coded project**. All compiled APK binaries on this page are provided strictly **"AS IS"**, **WITHOUT WARRANTY OF ANY KIND**, express or implied. Not a medical or clinical speech-therapy tool. Install and use at your own risk.
> - **JP:** 本プロジェクトは実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。本ページのコンパイル済み APK は **「現状有姿（AS IS）」かつ完全無保証（NO WARRANTY）** で提供されます。自己責任でご利用ください。
> - **HK:** 本項目屬實驗性質的 **Vibe-Coded 項目**。本頁提供之編譯版 APK 純粹按 **「現狀（AS IS）」** 提供，**概不提供任何明示或暗示保證（NO WARRANTY）**，下載及安裝風險概由用家自行承擔。

---

## Latest Release: Grab v14.1 (`versionCode 15`, 48 kHz Native Audio Engine)

### Direct Download Assets

| Asset | Size | Description |
| :--- | :--- | :--- |
| **[`Grab-v14.1-release.apk`](./Grab-v14.1-release.apk)** | `1.6 MB` | Compiled universal Android Release APK (48 kHz Native Audio Engine, R8-minified, resource-shrunk, V2-signed, Android 7.0+ / API 24–37) |
| **[`Grab-v14.1-release.apk.sha256`](./Grab-v14.1-release.apk.sha256)** | `89 B` | SHA-256 integrity checksum file |
| **[`RELEASE_NOTES_v14.1.md`](./RELEASE_NOTES_v14.1.md)** | `6.8 KB` | Full EN / JP / HK release notes used for GitHub Releases |

### SHA-256 Checksum Verification

```text
27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1  Grab-v14.1-release.apk
```

```bash
sha256sum -c Grab-v14.1-release.apk.sha256
```

---

## Voice Studio Previews (Synthetic UI Renders)

| Live Pitch & Resonance | 2D F1 / F2 Vowel Map | Multi-Factor Voice Spec |
| :---: | :---: | :---: |
| ![Live](../docs/screenshots/01-live-monitor.png) | ![Resonance](../docs/screenshots/02-resonance-map.png) | ![Spec](../docs/screenshots/05-voice-spec-detail.png) |

---

## Release Highlights (EN / JP / HK)

### English
- **Native 48 kHz Capture + Anti-Aliased Dual-Rate DSP:** Full-bandwidth 48 kHz hardware `AudioRecord`, 48 kHz WAV practice clip recording, and 48 kHz reference pitch drone paired with a 21-tap Blackman-sinc FIR 3:1 decimator (16 kHz) for rock-solid 16-pole LPC formant conditioning.
- **Real-Time Pitch, VTL & Vocal Weight HUD:** Simultaneous parabolic YIN `F0` pitch contour, vowel-invariant formant spacing (`Delta-F` & Apparent `VTL` in cm), `H1 - H2` glottal vocal weight tracking, and 2D `F1` vs `F2` vowel quadrilateral drills.
- **Unified Cross-Tab Presets & 100% Offline Privacy:** Goal presets, calibration settings, and multi-factor practice clip analysis stay synchronized across all views using **only** `RECORD_AUDIO` permission (zero `INTERNET` permission).

### 日本語
- **ネイティブ 48 kHz 収録＆アンチエイリアス二重レート DSP:** フル帯域 48 kHz マイク収録・48 kHz WAV 録音・48 kHz 基準ドローンと、21タップ Blackman-sinc FIR デシメータ（16 kHz）による高精度 16次 LPC フォルマント解析を両立。
- **ピッチ・推定声道長・声帯ウェイト・2D 母音共鳴マップ:** YIN 基本周波数（`F0`）、フォルマント間隔（`Delta-F`・推定声道長 `VTL` cm）、`H1 - H2` 声帯ウェイト、2D 母音四辺形をリアルタイム可視化。
- **全タブ設定同期＆完全オフライン設計:** `INTERNET` 権限なし・`RECORD_AUDIO` のみで動作し、外部通信ゼロ。

### 繁體中文（香港）
- **原生 48 kHz 全頻寬收音與雙取樣率抗混疊 DSP：** 原生 48 kHz 收音、48 kHz WAV 錄音及 48 kHz 參考音，結合 21 階 Blackman-sinc FIR 抗混疊降頻（16 kHz）確保 16 階 LPC 共振峰數值極致穩定。
- **基頻音高、聲道長度、聲門重量與 2D 母音共鳴地圖：** 即時追蹤 YIN 基頻（`F0`）、跨母音平均共振峰間距（`Delta-F` 與估算聲道長度 `VTL` cm）、`H1 - H2` 聲門閉合重量及母音四邊形塑形練習。
- **跨分頁設定同步與 100% 離線私隱：** 絕無 `INTERNET` 權限，所有音訊運算與練習錄音均只留在本機。
