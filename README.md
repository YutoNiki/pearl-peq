# PearlPEQ

**PearlPEQ** は、TRN Black Pearl（Walkplay `TE-C` / VID `0x3302`・PID `0x43E8`）向けの**非公式** Android コントロールアプリです。
Kotlin + Jetpack Compose（Material Design 3）で独自実装し、Android の USB Host API から HID レポート（Report ID `0x4B`）を直接送受信します。

> **Disclaimer / 免責事項**
> - This is an **unofficial**, independent open-source project. It is **not affiliated with, endorsed by, or sponsored by TRN or Walkplay**. All product names and trademarks belong to their respective owners.
> - 本アプリは個人が開発した**非公式**のオープンソースプロジェクトであり、**TRN および Walkplay とは一切関係ありません**。記載されている製品名・商標は各権利者に帰属します。
> - This software is provided **"AS IS"** without warranty of any kind. Use at your own risk; the author is not responsible for any device malfunction, data loss, or hearing damage.
> - 本ソフトウェアは無保証（AS IS）で提供されます。ハードウェアの不具合や音量による聴覚への影響を含め、利用はすべて自己責任でお願いします。

## スクリーンショット / Screenshots

| Top | 10-Band PEQ | Presets | DAC |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_top.jpg" width="200" alt="Top" /> | <img src="docs/screenshots/02_eq.jpg" width="200" alt="10-Band PEQ" /> | <img src="docs/screenshots/03_presets.jpg" width="200" alt="Presets" /> | <img src="docs/screenshots/04_dac.jpg" width="200" alt="DAC" /> |

## インタラクティブ UI モック / Live UI Demo

ブラウザ上で 5 画面（Top・EQ・DAC 設定・プリセット・設定）の操作感を確認できます。

👉 **[PearlPEQ App UI Demo を開く（GitHub Pages）](https://eucaly-labs.net/pearl-peq/)**

## ダウンロード / Download

最新の APK は [Releases](https://github.com/YutoNiki/pearl-peq/releases/latest) からダウンロードできます。
Android 端末で「提供元不明のアプリのインストール」を許可した上でインストールしてください。

## 主な機能 / Features

- **Top 画面**
  - 再生中の曲名・アーティスト名・アルバムアートワーク表示（通知へのアクセス経由）
  - 再生バー（経過時間・総時間・シーク対応）＋再生コントロール
  - シグナルパス表示・現在の EQ / DAC 設定サマリー
- **10バンド PEQ**
  - 20Hz〜20kHz 周波数特性グラフのリアルタイム描画
  - 10本コンソールフェーダー（ダブルタップで `0.0 dB` リセット、誤操作防止ロック付き）
  - バンドごとの詳細設定（PK / LS / HS / LP / HP、周波数、Q、ゲイン）
  - EQ ON / BYPASS ワンタップ比較、プリセットプルダウン切替
- **DAC 設定**
  - デジタルフィルター 5 種（FAST-LL / FAST-PC / SLOW-LL / SLOW-PC / NON-OS）＋インパルス応答グラフ
  - 動作モード（Class-H / Class-AB）、出力ゲイン（Low / High）、左右バランス（-15〜+15 dB）
- **プリセット管理**
  - 内蔵 5 種＋マイプリセットの保存・適用・名前変更・削除
- **設定 / Settings**
  - テーマ（ダーク / ライト / システム連動）
  - アクセント（ブロンズ / モノクロ / 端末アクセントカラー）
  - 言語切替（日本語 / English）

## 構成 / Structure

- `android/` — Android アプリ本体（Kotlin + Jetpack Compose）
- `docs/` — GitHub Pages 用インタラクティブ UI モック（`index.html`）およびスクリーンショット
- `mockup/` — ローカル確認用 UI モック

## License

MIT License — see [LICENSE](LICENSE) for details.
