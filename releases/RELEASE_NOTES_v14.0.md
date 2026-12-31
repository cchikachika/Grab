# Grab v14.0 — Offline Voice Pitch & Resonance Training Studio

**Official Website (`github.io`):** [https://cchikachika.github.io/Grab/](https://cchikachika.github.io/Grab/) | **Languages:** [English](#english) | [日本語](#日本語) | [繁體中文（香港）](#繁體中文香港)

---

> **IMPORTANT DISCLAIMER — VIBE-CODED PROJECT / NO WARRANTY PROVIDED**
>
> - **EN:** Grab is an experimental **vibe-coded project** distributed strictly **"AS IS"**, **WITHOUT WARRANTY OF ANY KIND**, express or implied. It is not a medical, clinical, diagnostic, or certified speech-therapy device. Download, install, and use entirely at your own risk.
> - **JP:** 本プロジェクト（Grab）は実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。本リリースおよび同梱 APK は **「現状有姿（AS IS）」かつ完全無保証（NO WARRANTY）** で提供されます。医療機器や公認言語聴覚療法ツールではありません。導入および利用はすべて自己責任で行ってください。
> - **HK:** 本項目（Grab）屬實驗性質的 **Vibe-Coded 項目**，純粹按 **「現狀（AS IS）」** 發佈，**概不提供任何明示或暗示的保證（NO WARRANTY）**。本程式並非醫療器材、臨床診斷或認證言語治療工具，下載、安裝及使用風險概由用家自行承擔。

---

## Package & Verification Metadata

| Property | Value |
| :--- | :--- |
| **APK File** | `Grab-v14.0-release.apk` |
| **Application ID** | `com.aistudio.resona.vtxqmn` |
| **Version** | `14.0` (`versionCode = 14`) |
| **Android Compatibility** | Android 7.0 Nougat and newer (`minSdk 24` – `targetSdk 37`) |
| **Build Optimization** | R8 code shrinking, obfuscation & resource shrinking (~1.6 MB) |
| **Signature Scheme** | APK Signature Scheme v2 (`Verified: true`) |
| **Permissions** | `android.permission.RECORD_AUDIO` only (Zero `INTERNET` permission) |
| **SHA-256 Checksum** | `69412e747f025e5ce01d190c937509edfc2d5a39cf1d1dc60ed37af9211ee9a0` |

```bash
sha256sum -c Grab-v14.0-release.apk.sha256
```

---

## English

### What's Included in v14.0

- **Real-Time Pitch, VTL & Vocal Weight Studio (`Live`):** Low-latency parabolic YIN fundamental pitch (`F0` in Hz & musical note), vowel-invariant formant spacing (`Delta-F`), Apparent Vocal Tract Length (`VTL` in cm), and `H1 - H2` glottal vocal weight plotted on a live target-band contour canvas.
- **2D LPC Vowel Resonance Map & Guided Drills (`Resonance`):** 16th-order Levinson-Durbin LPC formant tracking (`F1`, `F2`, `F3`) inside an interactive vowel quadrilateral (`/i/`, `/e/`, `/ae/`, `/a/`, `/u/`) with guided resonance shaping drills.
- **Goal-Synced Harmonic Reference Drone (`Drone`):** Phase-continuous `Pure Sine`, `Warm Hum`, and `Soft Harmonics` reference pitch generator synced to your active goal preset or manual Hz target.
- **Multi-Factor Voice Spec & Coaching Replay (`Clips`):** Private on-device practice recordings with synchronized pitch & resonance contour scrubbing, cross-preset goal fit scoring (`% fit`), and automated acoustic coaching notes.
- **Cross-Section Config Synchronization & 100% Offline Privacy:** Unified preset, calibration, overlay, and mic state persistence across every section using **only** `RECORD_AUDIO` permission (zero `INTERNET` permission, plus hidden acoustic easter eggs inside the app).

### Installation Instructions

1. Download **`Grab-v14.0-release.apk`** from the **Assets** section below (or from [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)).
2. Verify the SHA-256 checksum if desired (`69412e747f025e5ce01d190c937509edfc2d5a39cf1d1dc60ed37af9211ee9a0`).
3. Open the `.apk` file on your Android 7.0+ device and allow installation from your browser or file manager when prompted.

---

## 日本語

### v14.0 リリースハイライト

- **リアルタイム音高・声道長・声帯ウェイト計測（Live）:** YIN 基本周波数（`F0`）、母音非依存フォルマント間隔（`Delta-F`・推定声道長 `VTL` cm）、`H1 - H2` 声帯ウェイトを目標帯域コンター上に同時描画。
- **2D LPC 母音共鳴マップ＆ガイド練習（Resonance）:** 16次 Levinson-Durbin LPC 解析による `F1 × F2` 母音四辺形トラッキングとステップ式共鳴シェイピング練習。
- **目標連動リファレンス・ドローン＆多角的録音スペック分析（Drone / Clips）:** 目標プリセットに連動する倍音基準音と、同期コンター再生・プリセット別適合度スコア診断を備えたプライベート録音機能。
- **全セクション間の設定完全同期＆100%オフライン設計:** `RECORD_AUDIO`（マイク）権限のみを使用し、`INTERNET` 権限は一切不要です。

### インストール方法

1. 本リリースページの **Assets**（または公式サイト [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)）から **`Grab-v14.0-release.apk`** をダウンロードします。
2. Android 7.0 以上の端末で APK ファイルを開き、必要に応じて提供元不明アプリのインストールを許可して導入してください。

---

## 繁體中文（香港）

### v14.0 版本重點更新

- **即時基頻音高、聲道長度與聲門重量監測（即時 / Live）：** 同步運算 YIN 基頻（`F0`）、跨母音平均共振峰間距（`Delta-F` 與估算聲道長度 `VTL` cm）及 `H1 - H2` 聲門閉合重量，於目標區間色帶上即時描繪發聲曲線。
- **2D LPC 母音共鳴地圖與塑形練習（共鳴 / Resonance）：** 16 階 Levinson-Durbin LPC 即時追蹤 `F1 × F2` 母音四邊形軌跡，附設循序漸進的共鳴塑形訓練。
- **目標同步參考音與多維度錄音聲學分析（參考音 / 片段）：** 自動跟隨目標預設中心頻率之連續相位參考音，以及支援同步軌跡回放、跨預設契合度評分（`% fit`）與發聲建議之本機錄音庫。
- **跨分頁設定全面同步與 100% 離線私隱設計：** 各分頁目標預設、參考音跟隨與顯示校準完全一致保存；僅需 `RECORD_AUDIO` 咪高峰權限，絕不申請 `INTERNET` 網絡權限。

### 安裝步驟

1. 於本發佈頁面的 **Assets** 區域（或官方網站 [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)）下載 **`Grab-v14.0-release.apk`**。
2. 在 Android 7.0 或以上裝置開啟該 APK 檔案，按系統提示允許瀏覽器或檔案管理員安裝即可離線使用。
