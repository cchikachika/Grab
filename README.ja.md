# Grab — オフライン音声ピッチ＆声道共鳴トレーニングスタジオ

**言語切替:** [English](README.md#english) | **日本語** | [繁體中文（香港）](README.zh-HK.md)

**公式サイト (`github.io`) ＆ APKダウンロード:** [公式ランディングページ (`cchikachika.github.io/Grab`)](https://cchikachika.github.io/Grab/) | [GitHub Releases (`v14.1`)](https://github.com/cchikachika/Grab/releases/latest) | [コンパイル済み APK (`releases/Grab-v14.1-release.apk`)](releases/Grab-v14.1-release.apk) | [ページソース (`docs/index.html`)](docs/index.html)

---

> **重要なお知らせ — バイブコーディング（Vibe-Coded）プロジェクト／完全無保証（NO WARRANTY）**
>
> 本プロジェクト（**Grab**）は実験的な **バイブコーディング（Vibe-Coded）プロジェクト** です。ソースコード、ドキュメント、および公開されているコンパイル済み APK はすべて **「現状有姿（AS IS）」** で提供され、明示または黙示を問わず、商品性、特定目的への適合性、正確性、信頼性、非侵害性を含む **いかなる保証（NO WARRANTY）も一切提供されません**。
>
> 本アプリは医療機器、臨床診断ツール、または公認の言語聴覚療法プログラムではありません。スピーカー・イヤホンの音量や発声練習による声帯への負担には十分ご注意いただき、インストールおよび使用に伴うすべてのリスクは利用者ご自身の責任において負うものとします。

---

## スクリーンキャプチャ（コードからレンダリングした合成UI画像）

以下の画面キャプチャはすべて Jetpack Compose のUIコードから合成音響データを用いて直接描画したものであり、個人の端末スクリーンショットや録音データは一切含まれていません。

| リアルタイム音高＆共鳴モニター | 2D 母音フォルマント共鳴マップ | 目標連動リファレンス・ドローン |
| :---: | :---: | :---: |
| ![Live Monitor](docs/screenshots/01-live-monitor.png) | ![Resonance Map](docs/screenshots/02-resonance-map.png) | ![Reference Drone](docs/screenshots/03-reference-drone.png) |

| プライベート練習録音クリップ | 多角的音響スペック＆コーチング診断 |
| :---: | :---: |
| ![Practice Clips](docs/screenshots/04-practice-clips.png) | ![Voice Spec Detail](docs/screenshots/05-voice-spec-detail.png) |

---

## コンパイル済み Release APK のダウンロード

- **公式サイト (`github.io`):** [`https://cchikachika.github.io/Grab/`](https://cchikachika.github.io/Grab/)
- **GitHub Releases (`v14.1`):** [`https://github.com/cchikachika/Grab/releases/latest`](https://github.com/cchikachika/Grab/releases/latest)
- **リポジトリ同梱版 APK:** [`releases/Grab-v14.1-release.apk`](releases/Grab-v14.1-release.apk)
  - バージョン: `v14.1` (`versionCode = 15`, 48 kHz ネイティブ音響エンジン、R8 最適化・リソース圧縮済み、約 1.6 MB)
  - 対応 OS: Android 7.0 以上 (`minSdk 24` – `targetSdk 37`)
  - 署名: APK Signature Scheme v2 検証済み
  - SHA-256 (`27f6be4faf2534940e026ef3e077a956a6ddcd63fcbe7d6f460f17f93bf62ca1`): [`releases/Grab-v14.1-release.apk.sha256`](releases/Grab-v14.1-release.apk.sha256)

---

## 主な音声トレーニング機能

1. **リアルタイム・ピッチ＆共鳴モニター（Live）**
   - ネイティブ 48 kHz モノラル PCM16 収録＆フル帯域 48 kHz WAV 録音に加え、21タップ Blackman-sinc アンチエイリアス FIR 3:1 デシメータ（16 kHz）を介して放物線補間付き YIN 基本周波数推定（`F0`）と高精度 LPC 声道解析を実行。
   - 母音に依存しない平均フォルマント間隔（`Delta-F`）、推定声道長（`VTL` cm）、声帯ウェイト（`H1 - H2` dB およびスペクトル傾斜）を同時計測。
   - 目標プリセット（`Feminizing` / `Androgynous` / `Masculinizing` / カスタム）や表示設定は全タブ間で一貫して同期・永続化されます。
2. **2D 母音共鳴マップ＆ガイド練習（Resonance）**
   - 16次 Levinson-Durbin LPC 解析により `F1`・`F2`・`F3` をリアルタイム追跡し、母音四辺形上に軌跡を描画。ステップ式の共鳴シェイピング練習を内蔵。
3. **目標連動リファレンス・ドローン基準音（Drone）**
   - 目標プリセットの中心周波数へ自動追従、または任意の Hz に手動ロック可能な 48 kHz 倍音基準音ジェネレーター（`Pure Sine` / `Warm Hum` / `Soft Harmonics`）。
4. **ローカル録音クリップ＆多角的音響スペック分析（Clips）**
   - 端末内 SQLite とローカルストレージのみでフル帯域 48 kHz WAV 録音・同期コンター再生・プリセット間比較・適合スコア（`% fit`）診断を完結。

## プライバシーと権限

- 使用する権限は `android.permission.RECORD_AUDIO`（マイク）のみです。
- `INTERNET` 権限を一切要求しないため、OS レベルで外部通信が発生しません。
