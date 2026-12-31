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

## Latest Release: Grab v14.0 (`versionCode 14`)

### Direct Download Assets

| Asset | Size | Description |
| :--- | :--- | :--- |
| **[`Grab-v14.0-release.apk`](./Grab-v14.0-release.apk)** | `1.6 MB` | Compiled universal Android Release APK (R8-minified, resource-shrunk, V2-signed, Android 7.0+ / API 24–37) |
| **[`Grab-v14.0-release.apk.sha256`](./Grab-v14.0-release.apk.sha256)** | `89 B` | SHA-256 integrity checksum file |
| **[`RELEASE_NOTES_v14.0.md`](./RELEASE_NOTES_v14.0.md)** | `5.0 KB` | Full EN / JP / HK release notes used for GitHub Releases |

### SHA-256 Checksum Verification

```text
69412e747f025e5ce01d190c937509edfc2d5a39cf1d1dc60ed37af9211ee9a0  Grab-v14.0-release.apk
```

```bash
sha256sum -c Grab-v14.0-release.apk.sha256
```

---

## Voice Studio Previews (Synthetic UI Renders)

| Live Pitch & Resonance | 2D F1 / F2 Vowel Map | Multi-Factor Voice Spec |
| :---: | :---: | :---: |
| ![Live](../docs/screenshots/01-live-monitor.png) | ![Resonance](../docs/screenshots/02-resonance-map.png) | ![Spec](../docs/screenshots/05-voice-spec-detail.png) |

---

## Release Highlights (EN / JP / HK)

### English
- **Real-Time Pitch, VTL & Vocal Weight HUD:** Simultaneous parabolic YIN `F0` pitch contour, vowel-invariant formant spacing (`Delta-F` & Apparent `VTL` in cm), and `H1 - H2` glottal vocal weight tracking.
- **2D LPC Vowel Resonance Map & Reference Drone:** Live 16th-order Levinson-Durbin `F1` vs `F2` vowel quadrilateral with guided resonance shaping drills and a goal-synced harmonic pitch drone.
- **Unified Cross-Tab Presets & 100% Offline Privacy:** Goal presets, calibration settings, and multi-factor practice clip analysis stay synchronized across all views using **only** `RECORD_AUDIO` permission (zero `INTERNET` permission).

### 日本語
- **ピッチ・推定声道長・声帯ウェイトの同時計測:** YIN 基本周波数（`F0`）、フォルマント間隔（`Delta-F`・推定声道長 `VTL` cm）、`H1 - H2` 声帯ウェイトをリアルタイム可視化。
- **2D LPC 母音共鳴マップ＆目標連動基準ドローン:** 16次 LPC による母音四辺形トラッキングと、目標プリセット中心周波数に自動追従する基準音ジェネレーターを搭載。
- **全タブ設定同期＆完全オフライン設計:** `INTERNET` 権限なし・`RECORD_AUDIO` のみで動作し、外部通信ゼロ。

### 繁體中文（香港）
- **基頻音高、聲道長度與聲門重量同步監測：** 即時追蹤 YIN 基頻（`F0`）、跨母音平均共振峰間距（`Delta-F` 與估算聲道長度 `VTL` cm）及 `H1 - H2` 聲門閉合重量。
- **2D LPC 母音共鳴地圖與目標同步參考音：** 16 階 LPC 母音四邊形動態軌跡、共鳴塑形練習與自動跟隨目標預設之諧波參考音。
- **跨分頁設定同步與 100% 離線私隱：** 絕無 `INTERNET` 權限，所有音訊運算與練習錄音均只留在本機。
