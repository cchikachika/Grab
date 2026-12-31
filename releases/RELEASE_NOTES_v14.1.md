# Grab v14.1 — 48 kHz Native Audio Engine & Offline Voice Resonance Studio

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
| **APK File** | `Grab-v14.1-release.apk` |
| **Application ID** | `com.aistudio.resona.vtxqmn` |
| **Version** | `14.1` (`versionCode = 15`) |
| **Android Compatibility** | Android 7.0 Nougat and newer (`minSdk 24` – `targetSdk 37`) |
| **Audio Pipeline** | Native 48 kHz Mono PCM16 capture, 48 kHz WAV recording & 48 kHz reference drone + 21-tap Blackman-sinc FIR 3:1 decimator (16 kHz LPC) |
| **Build Optimization** | R8 code shrinking, obfuscation & resource shrinking (`1,656,295 bytes`, ~1.6 MB) |
| **Signature Scheme** | APK Signature Scheme v2 (`Verified: true`) |
| **Permissions** | `android.permission.RECORD_AUDIO` only (Zero `INTERNET` permission) |
| **SHA-256 Checksum** | `27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1` |

```bash
sha256sum -c Grab-v14.1-release.apk.sha256
```

---

## English

### What's New in v14.1 (48 kHz Native Audio Upgrade)

- **Native 48 kHz Capture & Anti-Aliased Dual-Rate DSP (`Live`):** Upgraded real-time `AudioRecord` hardware capture, private WAV practice clip recording, and the reference pitch drone to **native 48,000 Hz Mono PCM16** (preserving full 0–24 kHz high-frequency sibilance and vocal air), paired with a zero-allocation **21-tap Blackman-sinc anti-aliasing FIR 3:1 decimator (`fc = 7.0 kHz` -> `16 kHz`)** feeding the 16-pole Levinson-Durbin LPC vocal-tract solver (`2 poles/kHz` across `0–8 kHz`).
- **Real-Time Pitch, VTL & Vocal Weight HUD (`Live`):** Simultaneous parabolic YIN fundamental pitch (`F0` in Hz & musical note), vowel-invariant formant spacing (`Delta-F`), Apparent Vocal Tract Length (`VTL` in cm), and `H1 - H2` glottal vocal weight plotted on a live target-band contour canvas.
- **2D LPC Vowel Resonance Map & Guided Drills (`Resonance`):** 16th-order Levinson-Durbin LPC formant tracking (`F1`, `F2`, `F3`) inside an interactive vowel quadrilateral (`/i/`, `/e/`, `/ae/`, `/a/`, `/u/`) with guided resonance shaping drills.
- **Goal-Synced 48 kHz Harmonic Reference Drone (`Drone`):** Phase-continuous 48 kHz `Pure Sine`, `Warm Hum`, and `Soft Harmonics` reference pitch generator synced to your active goal preset or manual Hz target.
- **Multi-Factor Voice Spec & Coaching Replay (`Clips`):** Private on-device 48 kHz WAV practice recordings with synchronized pitch & resonance contour scrubbing, cross-preset goal fit scoring (`% fit`), and automated acoustic coaching notes.
- **100% Offline Privacy:** Uses **only** `RECORD_AUDIO` permission (zero `INTERNET` permission, plus hidden acoustic easter eggs inside the app).

### Installation Instructions

1. Download **`Grab-v14.1-release.apk`** from the **Assets** section below (or from [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)).
2. Verify the SHA-256 checksum if desired (`27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1`).
3. If upgrading over an earlier sideloaded `v14.0` build signed with a previous ephemeral release key, uninstall the previous build first, then open `Grab-v14.1-release.apk` on your Android 7.0+ device to install.

---

## 日本語

### v14.1 リリースハイライト（48 kHz ネイティブ音響エンジン）

- **ネイティブ 48 kHz 収録＆アンチエイリアス二重レート DSP（Live）:** マイク収録・フル帯域 WAV 練習クリップ録音・リファレンス基準音をすべて **ネイティブ 48,000 Hz モノラル PCM16** にアップグレード。さらに **21タップ Blackman-sinc アンチエイリアス FIR 3:1 デシメータ（16 kHz）** を組み合わせ、高域の息遣い・歯擦音の忠実度と 16次 LPC フォルマント解析精度を両立しました。
- **2D LPC 母音共鳴マップ＆ガイド練習（Resonance）:** 16次 Levinson-Durbin LPC 解析による `F1 × F2` 母音四辺形トラッキングとステップ式共鳴シェイピング練習。
- **目標連動 48 kHz リファレンス・ドローン＆多角的録音スペック分析（Drone / Clips）:** 目標プリセットに連動する 48 kHz 倍音基準音と、同期コンター再生・プリセット別適合度スコア診断を備えたフル帯域 48 kHz プライベート録音機能。
- **全セクション間の設定完全同期＆100%オフライン設計:** `RECORD_AUDIO`（マイク）権限のみを使用し、`INTERNET` 権限は一切不要です。

### インストール方法

1. 本リリースページの **Assets**（または公式サイト [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)）から **`Grab-v14.1-release.apk`** をダウンロードします。
2. 旧バージョン（`v14.0`）をサイドロード済みの場合は署名鍵更新のため一度アンインストールしてから、Android 7.0 以上の端末で `Grab-v14.1-release.apk` を開いてインストールしてください。

---

## 繁體中文（香港）

### v14.1 版本重點更新（原生 48 kHz 音訊引擎升級）

- **原生 48 kHz 全頻寬收音與雙取樣率抗混疊 DSP（即時 / Live）：** 即時咪高峰收音、本機 WAV 練習錄音及參考音全面升級至 **原生 48,000 Hz 單聲道 PCM16**（完整保留 0–24 kHz 高頻氣音與齒擦音細節），並配合 **21 階 Blackman-sinc 抗混疊 FIR 3:1 降頻濾波器（16 kHz）** 驅動 16 階 LPC 共振峰求解器，兼顧錄音音質與聲道長度（`VTL` cm）運算穩定度。
- **2D LPC 母音共鳴地圖與塑形練習（共鳴 / Resonance）：** 16 階 Levinson-Durbin LPC 即時追蹤 `F1 × F2` 母音四邊形軌跡，附設循序漸進的共鳴塑形訓練。
- **目標同步 48 kHz 參考音與多維度錄音聲學分析（參考音 / 片段）：** 自動跟隨目標預設中心頻率之 48 kHz 連續相位參考音，以及支援同步軌跡回放、跨預設契合度評分（`% fit`）與發聲建議之本機 48 kHz WAV 錄音庫。
- **跨分頁設定全面同步與 100% 離線私隱設計：** 各分頁目標預設、參考音跟隨與顯示校準完全一致保存；僅需 `RECORD_AUDIO` 咪高峰權限，絕不申請 `INTERNET` 網絡權限。

### 安裝步驟

1. 於本發佈頁面的 **Assets** 區域（或官方網站 [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)）下載 **`Grab-v14.1-release.apk`**。
2. 如裝置先前已手動安裝舊版 `v14.0` APK，因發佈簽章金鑰更新，請先解除安裝舊版，再開啟 `Grab-v14.1-release.apk` 完成安裝。
