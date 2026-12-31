# Grab — 離線聲音共鳴訓練室與生物聲學伴侶

**語言切換:** [English](README.md#english) | [日本語](README.ja.md) | **繁體中文（香港）**

**官方網站 (`github.io`) 與 APK 下載:** [官方網站 (`cchikachika.github.io/Grab-VoiceTrain`)](https://cchikachika.github.io/Grab-VoiceTrain/) | [GitHub Releases (`v14.0`)](https://github.com/cchikachika/Grab-VoiceTrain/releases/latest) | [編譯版 APK (`releases/Grab-v14.0-release.apk`)](releases/Grab-v14.0-release.apk) | [網頁原始碼 (`docs/index.html`)](docs/index.html)

---

> **重要免責聲明 — VIBE-CODED 實驗項目／概不提供任何保證（NO WARRANTY）**
>
> **Grab** 是一個以 **Vibe Coding** 方式開發的個人實驗項目。本儲存庫內之原始碼、說明文件及已編譯之 APK 檔案均純粹按 **「現狀（AS IS）」** 提供，**概不提供任何形式之明示或暗示保證（NO WARRANTY）**，包括但不限於準確性、穩定性、無瑕疵、非侵權或特定用途適用性保證。
>
> 本應用程式 **並非** 醫療器材、臨床診斷工具或認證言語治療課程。使用時請留意揚聲器與耳機音量以及發聲負荷，因下載、安裝或使用本軟件而引致之任何直接或間接損失，概由使用者自行承擔全部風險。

---

## 畫面截圖（由程式碼直接渲染之合成介面圖）

以下所有畫面截圖均由 Jetpack Compose 介面程式碼配合模擬測試數據直接渲染生成，**絕不包含** 任何個人手機截圖、相片或真實錄音。

| 即時音高與共鳴監測 | 貓咪伴侶（單音節「咕喵」） | 水獺家族互動對話 |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Cat Companion HK](docs/screenshots/02-cat-companion-hk.png) | ![Otter Companion](docs/screenshots/03-otter-companion.png) |

| 2D 母音共鳴地圖（F1 / F2） | 目標同步參考音產生器 |
| :---: | :---: |
| ![Resonance Map](docs/screenshots/04-resonance-map.png) | ![Reference Drone](docs/screenshots/05-reference-drone.png) |

---

## 下載編譯版 Release APK

- **儲存庫內置編譯版 APK：** [`releases/Grab-v14.0-release.apk`](releases/Grab-v14.0-release.apk)
  - 版本：`v14.0`（`versionCode = 14`，經 R8 壓縮與資源精簡，檔案大小約 1.6 MB）
  - 系統需求：Android 7.0 或以上（`minSdk 24` 至 `targetSdk 37`）
  - 簽章驗證：已通過 APK Signature Scheme v2 驗證
  - SHA-256 校驗碼：[`releases/Grab-v14.0-release.apk.sha256`](releases/Grab-v14.0-release.apk.sha256)
- **GitHub Releases 自動編譯與發佈：**
  - 已內置 GitHub Actions 工作流程 [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml)。
  - 只需推送任何 `v*` 版本標籤（例如 `git tag v14.0 && git push origin v14.0`），或前往 GitHub 儲存庫的 **Actions** 分頁選擇 **Build and Publish Release APK** 並按 **Run workflow**，即可自動編譯、簽署並將 APK 發佈至 **GitHub Releases**。

---

## 核心功能一覽

1. **即時音高與共鳴監測（即時 / Live）**
   - 以 16 kHz 單聲道 PCM16 音訊流執行 YIN 基頻（`F0`）追蹤，即時顯示 `Hz` 與音名。
   - 同步計算跨母音平均共振峰間距（`Delta-F`）、估算聲道長度（`VTL` cm）及聲帶重量（`H1 - H2` dB 與頻譜斜率）。
   - 目標預設、雜訊閘門、平滑度、共鳴疊加線與咪高峰暫停狀態於所有分頁之間完全同步並持久保存。
2. **2D 母音共鳴地圖（共鳴 / Resonance）**
   - 透過 16 階 Levinson-Durbin LPC 線性預測編碼即時追蹤 `F1`（開口度）、`F2`（口腔明亮度）與 `F3`，於母音四邊形上即時描繪共鳴軌跡，並附設共鳴塑形練習指引。
3. **目標同步參考音（參考音 / Drone）**
   - 內置 `Pure Sine`、`Warm Hum`、`Soft Harmonics` 三款音色，可自動對齊當前目標預設中心頻率，或手動鎖定指定 `Hz` 頻率。
4. **單音節「咕喵」高擬真貓咪合成器與熟睡搖尾互動（貓咪 / Cat）**
   - 依據真實家貓叫聲頻譜校準雙聲區基頻、口腔／鼻腔共振峰滑音及喉部顫音模型。
   - 所有貓咪發聲嚴格限制為最自然逼真的 **單音節「咕喵（Mrrow）」**，並可透過滑桿調整音調高低、單音節「咕喵」拖音長度、興奮度、呼嚕顫音濃度，以及疑問語氣尾音上揚呼應。
   - 「愛貓」蜷縮熟睡舞台採用 24 節尾椎骨骼系統，當你對咪高峰呼喚她的名字或發出 `pspsps` 時，尾巴會大幅度擺動回應；同時提供「搖尾 + 輕柔呼嚕」及靜音「只搖尾巴（熟睡）」兩種模式。
5. **水獺家族對話合成器（水獺 / Otter）**
   - 提供 7 位水獺家族聲線角色（經典、哥哥、妹妹、表親、博士表親、皇冠外甥、開心姪仔），根據你的說話長度與語氣隨機合成多音節叫聲回應。
6. **離線錄音片段與聲學規格分析（片段 / Clips）**
   - 所有錄音片段與分析數據均只儲存在本機 SQLite 與內部儲存空間，支援隨時重播、檢視達標率與編輯備註。

---

## 私隱與權限架構

- 全程 **100% 本機離線運算**，只申請 `android.permission.RECORD_AUDIO` 咪高峰權限。
- **絕不申請 `android.permission.INTERNET` 網絡權限**，無任何雲端伺服器、無遙測追蹤、無第三方廣告 SDK。

---

## 本機編譯與測試

```bash
# 執行 JVM 聲學單元測試與 Robolectric 測試
./gradlew :app:testDebugUnitTest

# 編譯 Debug APK
./gradlew :app:assembleDebug
```
