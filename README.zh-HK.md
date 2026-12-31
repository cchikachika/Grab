# Grab — 離線聲音音高與聲道共鳴訓練工作室

**語言切換:** [English](README.md#english) | [日本語](README.ja.md) | **繁體中文（香港）**

**官方網站 (`github.io`) 與 APK 下載:** [官方網站 (`cchikachika.github.io/Grab`)](https://cchikachika.github.io/Grab/) | [GitHub Releases (`v14.1`)](https://github.com/cchikachika/Grab/releases/latest) | [編譯版 APK (`releases/Grab-v14.1-release.apk`)](releases/Grab-v14.1-release.apk) | [網頁原始碼 (`docs/index.html`)](docs/index.html)

---

> **重要免責聲明 — VIBE-CODED 實驗項目／概不提供任何保證（NO WARRANTY）**
>
> **Grab** 是一個以 **Vibe Coding** 方式開發的個人實驗項目。本儲存庫內之原始碼、說明文件及已編譯之 APK 檔案均純粹按 **「現狀（AS IS）」** 提供，**概不提供任何形式之明示或暗示保證（NO WARRANTY）**，包括但不限於準確性、穩定性、無瑕疵、非侵權或特定用途適用性保證。
>
> 本應用程式 **並非** 醫療器材、臨床診斷工具或認證言語治療課程。使用時請留意揚聲器與耳機音量以及發聲負荷，因下載、安裝或使用本軟件而引致之任何直接或間接損失，概由使用者自行承擔全部風險。

---

## 畫面截圖（由程式碼直接渲染之合成介面圖）

以下所有畫面截圖均由 Jetpack Compose 介面程式碼配合模擬聲學數據直接渲染生成，**絕不包含** 任何個人手機截圖、相片或真實錄音。

| 即時音高與共鳴監測 | 2D 母音共鳴地圖（F1 / F2） | 目標同步參考音產生器 |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Resonance Map](docs/screenshots/02-resonance-map.png) | ![Reference Drone](docs/screenshots/03-reference-drone.png) |

| 本機私密練習錄音庫 | 多維度聲學規格報告與發聲建議 |
| :---: | :---: |
| ![Practice Clips](docs/screenshots/04-practice-clips.png) | ![Voice Spec Detail](docs/screenshots/05-voice-spec-detail.png) |

---

## 下載編譯版 Release APK

- **官方網站 (`github.io`)：** [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)
- **GitHub Releases 專頁 (`v14.1`)：** [`https://github.com/cchikachika/Grab/releases/latest`](https://github.com/cchikachika/Grab/releases/latest)
- **儲存庫內置編譯版 APK：** [`releases/Grab-v14.1-release.apk`](releases/Grab-v14.1-release.apk)
  - 版本：`v14.1`（`versionCode = 15`，原生 48 kHz 音訊引擎，經 R8 壓縮與資源精簡，檔案大小約 1.6 MB）
  - 系統需求：Android 7.0 或以上（`minSdk 24` 至 `targetSdk 37`）
  - 簽章驗證：已通過 APK Signature Scheme v2 驗證
  - SHA-256 校驗碼（`27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1`）：[`releases/Grab-v14.1-release.apk.sha256`](releases/Grab-v14.1-release.apk.sha256)

---

## 核心聲音訓練功能

1. **即時音高與共鳴監測（即時 / Live）**
   - 採用原生 48 kHz 單聲道 PCM16 收音與全頻寬 48 kHz WAV 錄音，配合 21 階 Blackman-sinc 抗混疊 FIR 3:1 降頻濾波（16 kHz）執行拋物線插值 YIN 基頻（`F0`）追蹤與高穩定度 LPC 聲道解析，即時顯示 `Hz` 與音名。
   - 同步計算跨母音平均共振峰間距（`Delta-F`）、估算聲道長度（`VTL` cm）及聲門閉合重量（`H1 - H2` dB 與頻譜斜率）。
   - 目標預設、雜訊閘門、平滑度、共鳴疊加線與咪高峰暫停狀態於所有分頁之間完全同步並持久保存。
2. **2D 母音共鳴地圖與塑形練習（共鳴 / Resonance）**
   - 透過 16 階 Levinson-Durbin LPC 線性預測編碼即時追蹤 `F1`（下顎開口度）、`F2`（口腔明亮度）與 `F3`，於母音四邊形上即時描繪共鳴軌跡，並附設循序漸進的共鳴塑形練習指引。
3. **目標同步參考音（參考音 / Drone）**
   - 內置 48 kHz `Pure Sine`、`Warm Hum`、`Soft Harmonics` 三款連續相位音色，可自動對齊當前目標預設中心頻率，或手動鎖定指定 `Hz` 頻率。
4. **離線錄音片段與多維度聲學規格分析（片段 / Clips）**
   - 於本機私密錄製全頻寬 48 kHz WAV 練習片段，支援時間軸同步回放音高與共鳴曲線、切換不同目標預設即時重算契合度評分（`% fit`），並提供基頻區間、聲道長度、聲帶重量與語調起伏分析建議。

## 私隱與權限設計

- 全程式僅申請 `android.permission.RECORD_AUDIO` 咪高峰權限。
- **完全不申請 `INTERNET` 網絡權限**，從系統沙盒底層杜絕任何錄音或個人數據外洩。
