# Grab — オフライン音声共鳴スタジオ＆生物音響コンパニオン

**言語切替:** [English](README.md#english) | **日本語** | [繁體中文（香港）](README.zh-HK.md)

**公式サイト (`github.io`) ＆ APKダウンロード:** [公式ランディングページ (`cchikachika.github.io/Grab-VoiceTrain`)](https://cchikachika.github.io/Grab-VoiceTrain/) | [GitHub Releases (`v14.0`)](https://github.com/cchikachika/Grab-VoiceTrain/releases/latest) | [コンパイル済み APK (`releases/Grab-v14.0-release.apk`)](releases/Grab-v14.0-release.apk) | [ページソース (`docs/index.html`)](docs/index.html)

---

> **重要なお知らせ — バイブコーディング（Vibe-Coded）プロジェクト／完全無保証（NO WARRANTY）**
>
> 本プロジェクト（**Grab**）は実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。ソースコード、ドキュメント、および公開されているコンパイル済み APK はすべて **「現状有姿（AS IS）」** で提供され、明示または黙示を問わず、商品性、特定目的への適合性、正確性、信頼性、非侵害性を含む **いかなる保証（NO WARRANTY）も一切提供されません**。
>
> 本アプリは医療機器、臨床診断ツール、または公認の言語聴覚療法プログラムではありません。スピーカー・イヤホンの音量や発声練習による声帯への負担には十分ご注意いただき、インストールおよび使用に伴うすべてのリスクは利用者ご自身の責任において負うものとします。

---

## スクリーンキャプチャ（コードからレンダリングした合成UI画像）

以下の画面キャプチャはすべて Jetpack Compose のUIコードから合成テストデータを用いて直接描画したものであり、個人の端末スクリーンショットや録音データは一切含まれていません。

| リアルタイム音高＆共鳴モニター | 猫コンパニオン（単音節「咕喵」） | カワウソファミリー対話 |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Cat Companion](docs/screenshots/02-cat-companion-hk.png) | ![Otter Companion](docs/screenshots/03-otter-companion.png) |

| 2D 母音フォルマント共鳴マップ | 目標連動リファレンス・ドローン |
| :---: | :---: |
| ![Resonance Map](docs/screenshots/04-resonance-map.png) | ![Reference Drone](docs/screenshots/05-reference-drone.png) |

---

## コンパイル済み Release APK のダウンロード

- **リポジトリ同梱版 APK:** [`releases/Grab-v14.0-release.apk`](releases/Grab-v14.0-release.apk)
  - バージョン: `v14.0` (`versionCode = 14`, R8 最適化・リソース圧縮済み、約 1.6 MB)
  - 対応 OS: Android 7.0 以上 (`minSdk 24` – `targetSdk 37`)
  - 署名: APK Signature Scheme v2 検証済み
  - SHA-256: [`releases/Grab-v14.0-release.apk.sha256`](releases/Grab-v14.0-release.apk.sha256)
- **GitHub Releases 自動公開:**
  - [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml) により、`v*` タグのプッシュ（例: `v14.0`）または GitHub の **Actions** タブから **Build and Publish Release APK** を手動実行（Run workflow）することで、自動的に Release APK がビルドされ **GitHub Releases** に公開されます。

---

## 主な機能

1. **リアルタイム・ピッチ＆共鳴モニター（Live）**
   - 16 kHz モノラル PCM16 ストリームに対し YIN 基本周波数推定（`F0`）を実行。
   - 母音に依存しない平均フォルマント間隔（`Delta-F`）、推定声道長（`VTL` cm）、声帯ウェイト（`H1 - H2` dB およびスペクトル傾斜）を同時計測。
   - 目標プリセットや表示設定は全タブ間で一貫して同期・永続化されます。
2. **2D 母音共鳴マップ（Resonance）**
   - 16次 Levinson-Durbin LPC 解析により `F1`・`F2`・`F3` をリアルタイム追跡し、母音四辺形上に軌跡を描画。
3. **リファレンス・ドローン基準音（Drone）**
   - 目標プリセットの中心周波数へ自動追従、または任意の Hz に手動ロック可能な倍音基準音ジェネレーター。
4. **単音節「咕喵（Mrrow）」猫バイオアコースティック・シンセサイザー（Cat）**
   - 実在する飼い猫の鳴き声スペクトログラムに基づいて声道共鳴と喉頭トリルを物理モデリング。
   - 本物の猫に最も近いハイファイな **1音節の「咕喵（Mrrow）」** のみに限定して発声し、スライダーで単音節の伸び（長さ）、ピッチ、抑揚、ゴロゴロ喉鳴り濃度を調整可能。
   - 丸くなって眠る「愛猫」ステージでは、名前を呼ぶと24セグメント尾椎リグによる大きな尻尾スウィープで応答します（静かに尻尾だけを振る熟睡モードにも対応）。
5. **カワウソファミリー対話モード（Otter）**
   - 7種類のカワウソ声色ペルソナが発話の長さや疑問調イントネーションに反応して多音節チャターを合成。
6. **ローカル録音クリップ＆音響スペック分析（Clips）**
   - 端末内 SQLite とローカルストレージのみで録音・再生・目標適合スコア分析を完結。

---

## プライバシー設計

- 使用する権限は `android.permission.RECORD_AUDIO`（マイク入力）のみです。
- `android.permission.INTERNET` を宣言していないため、OS レベルで外部通信が遮断されており、音声や設定データが外部サーバーへ送信されることはありません。

---

## ローカルビルド手順

```bash
# ユニットテストおよび Robolectric テストの実行
./gradlew :app:testDebugUnitTest

# デバッグ APK のビルド
./gradlew :app:assembleDebug
```
