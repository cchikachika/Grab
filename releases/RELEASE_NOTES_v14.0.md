# Grab v14.0 — Universal Android Release

**Languages:** [English](#english) | [日本語](#日本語) | [繁體中文（香港）](#繁體中文香港)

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

- **Single-Syllable Hi-Fi Cat Vocalizer (`Mrrow` / `咕喵`):** Restricted all synthesized feline greetings and conversational replies strictly to 1 syllable using the rolled laryngeal-trill `Mrrow` (`咕喵`) physical vocal-tract trajectory, with dedicated single-syllable drawl-length scaling and rising-question intonation mirroring.
- **24-Segment Curled Nap Cat Tail Rig:** Wide, unclipped caudal-spine tail sweep and chin-ruff flick animations when calling her name or making `pspsps` sibilant calls, supporting both `Tail + Soft Purr` and silent `Tail Only (Deep Nap)` modes.
- **Cross-Section Config & Preset Synchronization:** Unified `SharedPreferences` and Room persistence across `Live`, `Resonance`, `Drone`, `Cat` / `Otter`, and `Clips` tabs so goal presets, reference drone tracking, resonance overlays, and mic pause states remain consistent everywhere.
- **100% Offline Acoustic Studio:** Real-time YIN fundamental pitch (`F0`), vowel-invariant formant spacing (`Delta-F`), estimated vocal tract length (`VTL`), `H1 - H2` vocal weight, 16th-order LPC 2D `F1 / F2` vowel map, harmonic reference drone, 7-persona multi-syllable Otter synthesizer, and local voice clip analyzer.

### Installation Instructions

1. Download **`Grab-v14.0-release.apk`** from the **Assets** section of this release (or from `releases/Grab-v14.0-release.apk`).
2. Verify the SHA-256 checksum if desired (`69412e747f025e5ce01d190c937509edfc2d5a39cf1d1dc60ed37af9211ee9a0`).
3. Open the `.apk` file on your Android 7.0+ device and allow installation from your browser or file manager when prompted.

---

## 日本語

### v14.0 リリースハイライト

- **単音節ハイファイ猫音声シンセサイザー（「咕喵 / Mrrow」限定）:** 本物の飼い猫の鳴き声に近づけるため、すべての猫ボイスの挨拶および対話応答を **1音節の喉鳴りロール音「咕喵（Mrrow）」のみ** に制限。スライダーで単音節の伸び（長さ）、ピッチ、抑揚、ゴロゴロ濃度を自然に調整できます。
- **24セグメント骨格の丸寝猫テールアニメーション:** 名前を呼ぶか `pspsps` と呼びかけると、丸くなって眠る愛猫の尻尾が大きくスウィープして応えます（「尻尾＋呼嚕」および無音の「尻尾のみ（熟睡）」モード対応）。
- **全セクション間の設定・プリセット完全同期:** `Live`・`Resonance`・`Drone`・`Cat / Otter`・`Clips` の全画面間で、目標プリセット、基準音追従、共鳴オーバーレイ、マイク一時停止状態が一貫して保持されます。
- **100% オフライン＆プライバシー保護:** `RECORD_AUDIO`（マイク）権限のみを使用し、`INTERNET` 権限は一切不要です。

### インストール方法

1. 本リリースページの **Assets**（または `releases/Grab-v14.0-release.apk`）から **`Grab-v14.0-release.apk`** をダウンロードします。
2. Android 7.0 以上の端末で APK ファイルを開き、必要に応じて提供元不明アプリのインストールを許可して導入してください。

---

## 繁體中文（香港）

### v14.0 版本重點更新

- **單音節高擬真「咕喵」貓咪發聲合成器：** 為貼近真實家貓叫聲，所有貓咪角色之打招呼及對話回應現已嚴格限制為 **1 個音節**，並只播放最高擬真度的喉部顫音 **「咕喵（Mrrow）」**；滑桿可微調單音節拖音長度、音調高低、興奮度、呼嚕顫音濃度及疑問尾音上揚。
- **24 節尾椎骨骼蜷縮熟睡搖尾動畫：** 對咪高峰呼喚愛貓名字或發出 `pspsps` 聲，即可觸發大幅度自然搖尾回應，支援「搖尾 + 輕柔呼嚕」與靜音「只搖尾巴（熟睡）」模式。
- **跨分頁設定與目標預設全面同步：** `即時`、`共鳴`、`參考音`、`貓咪 / 水獺` 及 `片段` 各分頁之間的目標預設、參考音自動跟隨、共鳴走勢疊加線與咪高峰暫停狀態現已全面同步並持久保存。
- **100% 離線私隱設計：** 僅需 `RECORD_AUDIO` 咪高峰權限，絕不申請 `INTERNET` 網絡權限。

### 安裝步驟

1. 於本發佈頁面的 **Assets** 區域（或儲存庫 `releases/Grab-v14.0-release.apk`）下載 **`Grab-v14.0-release.apk`**。
2. 在 Android 7.0 或以上裝置開啟該 APK 檔案，按系統提示允許瀏覽器或檔案管理員安裝即可離線使用。
