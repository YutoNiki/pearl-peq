# Black Pearl EQ

TRN Black Pearl（Walkplay `TE-C` / VID `0x3302`・PID `0x43E8`）向けの非公式 Android コントロールアプリです。
Kotlin + Jetpack Compose（Material Design 3）で実装し、Android の USB Host API から HID レポート（Report ID `0x4B`）を直接送受信します。

## 主な機能

- **Top 画面**
  - 再生中の曲名・アーティスト名・アルバムアートワーク表示（通知へのアクセス経由）
  - 再生バー（経過時間・総時間・シーク対応）＋再生コントロール
  - 現在の EQ / DAC フィルター / 動作モード / ゲインのサマリー
- **10バンド PEQ**
  - 20Hz〜20kHz 周波数特性グラフのリアルタイム描画
  - 10本縦スライダー（ダブルタップで `0.0 dB` リセット、誤操作防止ロック付き）
  - バンドごとの詳細設定（PK / LS / HS / LP / HP、周波数、Q、ゲイン）
  - EQ ON / OFF（バイパス）ワンタップ比較、プリセットプルダウン切替
- **DAC 設定**
  - デジタルフィルター 5 種（FAST-LL / FAST-PC / SLOW-LL / SLOW-PC / NON-OS）
  - 動作モード（Class-H / Class-AB）、出力ゲイン（Low / High）、左右バランス（-15〜+15 dB）
- **プリセット管理**
  - 内蔵 5 種＋マイプリセットの保存・適用・名前変更・削除
- **設定**
  - ダークモード（システム連動 / ライト / ダーク）
  - カラーテーマ（端末アクセントカラー / グレースケール）

## 構成

- `android/` — Android アプリ本体（Kotlin + Jetpack Compose）
- `mockup/` — ブラウザ確認用デザインモック
