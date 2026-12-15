<p align="center">
  <img src="docs/icon.svg" width="128" height="128" alt="PearlPEQ icon" />
</p>

<p align="center">
  <a href="https://github.com/YutoNiki/pearl-peq/stargazers"><img src="https://img.shields.io/github/stars/YutoNiki/pearl-peq?style=social" alt="Stars" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/network/members"><img src="https://img.shields.io/github/forks/YutoNiki/pearl-peq?style=social" alt="Forks" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-4c1" alt="MIT License" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/releases/latest"><img src="https://img.shields.io/badge/platform-Android%2010%2B-007ec6" alt="Android 10+" /></a>
</p>

# PearlPEQ

<p align="center">
  <a href="https://github.com/YutoNiki/pearl-peq/releases/latest"><img src="https://img.shields.io/github/v/release/YutoNiki/pearl-peq?label=release" alt="Release" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/commits/main"><img src="https://img.shields.io/github/commits-since/YutoNiki/pearl-peq/latest" alt="Commits since latest release" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/graphs/contributors"><img src="https://img.shields.io/github/contributors/YutoNiki/pearl-peq" alt="Contributors" /></a>
  <a href="https://github.com/YutoNiki/pearl-peq/releases"><img src="https://img.shields.io/github/downloads/YutoNiki/pearl-peq/total" alt="Downloads" /></a>
</p>

**PearlPEQ** は、TRN Black Pearl（Walkplay `TE-C` / VID `0x3302`・PID `0x43E8`）向けの**非公式** Android コントロールアプリです。Kotlin + Jetpack Compose で独自実装し、Android の USB Host API から HID レポート（Report ID `0x4B`）を直接送受信します。

<h3 align="center">
  <a href="https://eucaly-labs.net/pearl-peq/">👉 Try the App UI Demo right now, no install needed 👈</a>
</h3>

## スクリーンショット / Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <strong>Top</strong><br />
      <img src="docs/screenshots/01_top.jpg" width="260" alt="Top" />
    </td>
    <td align="center" width="50%">
      <strong>10-Band PEQ</strong><br />
      <img src="docs/screenshots/02_eq.jpg" width="260" alt="10-Band PEQ" />
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <strong>Presets</strong><br />
      <img src="docs/screenshots/03_presets.jpg" width="260" alt="Presets" />
    </td>
    <td align="center" width="50%">
      <strong>DAC</strong><br />
      <img src="docs/screenshots/04_dac.jpg" width="260" alt="DAC" />
    </td>
  </tr>
</table>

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

## Disclaimer / 免責事項

- This is an **unofficial**, independent open-source project. It is **not affiliated with, endorsed by, or sponsored by TRN or Walkplay**. All product names and trademarks belong to their respective owners.
- 本アプリは個人が開発した**非公式**のオープンソースプロジェクトであり、**TRN および Walkplay とは一切関係ありません**。記載されている製品名・商標は各権利者に帰属します。
- This software is provided **"AS IS"** without warranty of any kind. Use at your own risk; the author is not responsible for any device malfunction, data loss, or hearing damage.
- 本ソフトウェアは無保証（AS IS）で提供されます。ハードウェアの不具合や音量による聴覚への影響を含め、利用はすべて自己責任でお願いします。

## 構成 / Structure

- `android/` — Android アプリ本体（Kotlin + Jetpack Compose）
- `docs/` — GitHub Pages 用 App UI Demo（`index.html`）・アイコン・スクリーンショット
- `mockup/` — ローカル確認用 UI モック

## License

MIT License — see [LICENSE](LICENSE) for details.
