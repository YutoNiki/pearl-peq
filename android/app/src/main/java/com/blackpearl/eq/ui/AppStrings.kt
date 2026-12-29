package com.blackpearl.eq.ui

import com.blackpearl.eq.data.AppLanguage
import com.blackpearl.eq.data.MButtonAction
import com.blackpearl.eq.data.MButtonGesture
import com.blackpearl.eq.dsp.DacFilter

data class AppStrings(
    val connected: String,
    val disconnected: String,
    val demoMode: String,
    val waitingPermission: String,
    val tabEq: String,
    val tabPresets: String,
    val tabDac: String,
    val tabSettings: String,
    val notPlaying: String,
    val playingFallback: String,
    val notifPromptTitle: String,
    val notifPromptBtn: String,
    val notifSubEmpty: String,
    val notifSubNoPerm: String,
    val equalizer: String,
    val gainLabel: String,
    val myPresets: String,
    val builtInPresets: String,
    val custom: String,
    val tapFreqDetail: String,
    val locked: String,
    val bandParams: (Int) -> String,
    val freqLabel: String,
    val dacFilterSection: String,
    val ampSection: String,
    val outGainSection: String,
    val balanceSection: String,
    val saveCurrentEq: String,
    val countPresets: (Int) -> String,
    val noSavedPresets: String,
    val appearanceSection: String,
    val uiStyleLabel: String,
    val uiStyleDap: String,
    val uiStyleSimple: String,
    val themeModeLabel: String,
    val themeSystem: String,
    val themeDark: String,
    val themeLight: String,
    val accentLabel: String,
    val accentBronze: String,
    val accentMono: String,
    val accentDynamic: String,
    val languageSection: String,
    val usbSection: String,
    val autoLaunchLabel: String,
    val autoLaunchDesc: String,
    val bgButtonLabel: String,
    val bgButtonDesc: String,
    val mButtonSection: String,
    val mGestureLabel: (MButtonGesture) -> String,
    val mActionLabel: (MButtonAction) -> String,
    val aboutSection: String,
    val aboutDisclaimer: String,
    val noDacTitle: String,
    val noDacDesc: String,
    val rescanUsb: String,
    val tryDemo: String,
    val saveDialogTitle: String,
    val renameDialogTitle: String,
    val nameFieldLabel: String,
    val saveBtn: String,
    val renameBtn: String,
    val deleteBtn: String,
    val cancelBtn: String,
    val snackFlat: String,
    val snackSaved: (String) -> String,
    val snackApplied: (String) -> String,
    val snackDeleted: String,
    val snackDisconnected: String,
    val filterDesc: (DacFilter) -> String,
    val presetDesc: (String) -> String
)

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.JA -> AppStrings(
        connected = "接続中",
        disconnected = "未接続",
        demoMode = "デモモード",
        waitingPermission = "USB権限を確認中…",
        tabEq = "EQ",
        tabPresets = "プリセット",
        tabDac = "DAC",
        tabSettings = "設定",
        notPlaying = "再生していません",
        playingFallback = "音楽を再生中",
        notifPromptTitle = "曲名・アートワーク・再生バーを有効にする",
        notifPromptBtn = "通知許可",
        notifSubEmpty = "音楽アプリで再生するとここに表示されます",
        notifSubNoPerm = "通知へのアクセスを許可すると曲名を表示できます",
        equalizer = "EQUALIZER",
        gainLabel = "GAIN",
        myPresets = "マイプリセット",
        builtInPresets = "内蔵プリセット",
        custom = "カスタム",
        tapFreqDetail = "周波数タップで詳細",
        locked = "ロック中",
        bandParams = { "BAND $it パラメータ" },
        freqLabel = "周波数",
        dacFilterSection = "DIGITAL FILTER",
        ampSection = "AMP ARCHITECTURE",
        outGainSection = "OUTPUT GAIN",
        balanceSection = "CHANNEL BALANCE",
        saveCurrentEq = "現在のEQを保存",
        countPresets = { "${it}件" },
        noSavedPresets = "保存されたプリセットはありません",
        appearanceSection = "外観・テーマ",
        uiStyleLabel = "UIスタイル",
        uiStyleDap = "DAP",
        uiStyleSimple = "シンプル",
        themeModeLabel = "テーマ",
        themeSystem = "システム",
        themeDark = "ダーク",
        themeLight = "ライト",
        accentLabel = "アクセント",
        accentBronze = "ブロンズ",
        accentMono = "モノクロ",
        accentDynamic = "端末色",
        languageSection = "言語 / LANGUAGE",
        usbSection = "USB 接続",
        autoLaunchLabel = "機器接続時に自動起動",
        autoLaunchDesc = "DAC を USB-C で接続したときに自動でアプリを開く",
        bgButtonLabel = "バックグラウンドで M ボタン有効",
        bgButtonDesc = "画面オフや他アプリ使用中も M ボタン操作を受け付ける",
        mButtonSection = "M ボタン割り当て",
        mGestureLabel = { g ->
            when (g) {
                MButtonGesture.SINGLE -> "1 回押し"
                MButtonGesture.DOUBLE -> "2 回押し"
                MButtonGesture.TRIPLE -> "3 回押し"
                MButtonGesture.LONG -> "長押し"
            }
        },
        mActionLabel = { a ->
            when (a) {
                MButtonAction.PLAY_PAUSE -> "再生 / 一時停止"
                MButtonAction.NEXT_TRACK -> "次の曲"
                MButtonAction.PREV_TRACK -> "前の曲"
                MButtonAction.TOGGLE_EQ -> "EQ ON / BYPASS 切替"
                MButtonAction.NEXT_PRESET -> "次のプリセットへ切替"
                MButtonAction.VOLUME_UP -> "音量を上げる"
                MButtonAction.VOLUME_DOWN -> "音量を下げる"
                MButtonAction.NONE -> "なし"
            }
        },
        aboutSection = "ABOUT",
        aboutDisclaimer = "PearlPEQ v1.1.0（非公式オープンソースアプリ）\nTRN および Walkplay とは一切関係ありません。本アプリの利用は自己責任でお願いします。",
        noDacTitle = "DAC未接続",
        noDacDesc = "TRN Black Pearl を USB-C で接続すると自動で認識します",
        rescanUsb = "USBデバイスを再検索",
        tryDemo = "未接続のままUIを試す（デモ）",
        saveDialogTitle = "プリセットとして保存",
        renameDialogTitle = "プリセット名を変更",
        nameFieldLabel = "プリセット名",
        saveBtn = "保存",
        renameBtn = "変更",
        deleteBtn = "削除",
        cancelBtn = "キャンセル",
        snackFlat = "フラットに戻しました",
        snackSaved = { "「$it」を保存しました" },
        snackApplied = { "「$it」を適用しました" },
        snackDeleted = "削除しました",
        snackDisconnected = "接続を解除しました",
        filterDesc = { f ->
            when (f) {
                DacFilter.FAST_LL -> "低遅延・厚みと温かみのあるボーカル向き"
                DacFilter.FAST_PC -> "位相補償・自然な再現と締まったリズム"
                DacFilter.SLOW_LL -> "緩やかな低遅延・広がりのある音場"
                DacFilter.SLOW_PC -> "緩やかな位相補償・クリアでモニター調"
                DacFilter.NON_OS -> "非オーバーサンプリング・原音忠実"
            }
        },
        presetDesc = { id ->
            when (id) {
                "flat" -> "すべて 0.0 dB"
                "bass" -> "低域ブースト"
                "vocal" -> "中域をクリアに"
                "bright" -> "高域に艶を足す"
                "vshape" -> "低域・高域を強調"
                else -> "マイプリセット"
            }
        }
    )

    AppLanguage.EN -> AppStrings(
        connected = "CONNECTED",
        disconnected = "DISCONNECTED",
        demoMode = "DEMO MODE",
        waitingPermission = "WAITING USB PERMISSION…",
        tabEq = "EQ",
        tabPresets = "Presets",
        tabDac = "DAC",
        tabSettings = "Settings",
        notPlaying = "Not Playing",
        playingFallback = "Now Playing",
        notifPromptTitle = "Enable track info, artwork & seek bar",
        notifPromptBtn = "Allow",
        notifSubEmpty = "Start playback in any music app",
        notifSubNoPerm = "Grant Notification Access to show track info",
        equalizer = "EQUALIZER",
        gainLabel = "GAIN",
        myPresets = "MY PRESETS",
        builtInPresets = "BUILT-IN",
        custom = "Custom",
        tapFreqDetail = "Tap freq to edit",
        locked = "Locked",
        bandParams = { "BAND $it PARAMETERS" },
        freqLabel = "Freq",
        dacFilterSection = "DIGITAL FILTER",
        ampSection = "AMP ARCHITECTURE",
        outGainSection = "OUTPUT GAIN",
        balanceSection = "CHANNEL BALANCE",
        saveCurrentEq = "Save Current EQ",
        countPresets = { "$it" },
        noSavedPresets = "No saved presets yet",
        appearanceSection = "APPEARANCE",
        uiStyleLabel = "UI Style",
        uiStyleDap = "DAP",
        uiStyleSimple = "Simple",
        themeModeLabel = "Theme",
        themeSystem = "System",
        themeDark = "Dark",
        themeLight = "Light",
        accentLabel = "Accent",
        accentBronze = "Bronze",
        accentMono = "Mono",
        accentDynamic = "Dynamic",
        languageSection = "LANGUAGE / 言語",
        usbSection = "USB CONNECTION",
        autoLaunchLabel = "Auto-launch on USB connect",
        autoLaunchDesc = "Automatically open app when the DAC is plugged in",
        bgButtonLabel = "Background M-button control",
        bgButtonDesc = "Keep M-button active while screen is off or in background",
        mButtonSection = "M BUTTON",
        mGestureLabel = { g ->
            when (g) {
                MButtonGesture.SINGLE -> "Single Press"
                MButtonGesture.DOUBLE -> "Double Press"
                MButtonGesture.TRIPLE -> "Triple Press"
                MButtonGesture.LONG -> "Long Press"
            }
        },
        mActionLabel = { a ->
            when (a) {
                MButtonAction.PLAY_PAUSE -> "Play / Pause"
                MButtonAction.NEXT_TRACK -> "Next Track"
                MButtonAction.PREV_TRACK -> "Previous Track"
                MButtonAction.TOGGLE_EQ -> "Toggle EQ (ON / BYPASS)"
                MButtonAction.NEXT_PRESET -> "Next Preset"
                MButtonAction.VOLUME_UP -> "Volume Up"
                MButtonAction.VOLUME_DOWN -> "Volume Down"
                MButtonAction.NONE -> "None"
            }
        },
        aboutSection = "ABOUT",
        aboutDisclaimer = "PearlPEQ v1.1.0 (Unofficial Open-Source App)\nNot affiliated with or endorsed by TRN or Walkplay. Provided AS IS without warranty.",
        noDacTitle = "No DAC Connected",
        noDacDesc = "Connect TRN Black Pearl via USB-C to detect automatically",
        rescanUsb = "Rescan USB",
        tryDemo = "Preview UI (Demo Mode)",
        saveDialogTitle = "Save Preset",
        renameDialogTitle = "Rename Preset",
        nameFieldLabel = "Preset name",
        saveBtn = "Save",
        renameBtn = "Rename",
        deleteBtn = "Delete",
        cancelBtn = "Cancel",
        snackFlat = "Reset to Flat",
        snackSaved = { "Saved \"$it\"" },
        snackApplied = { "Applied \"$it\"" },
        snackDeleted = "Deleted",
        snackDisconnected = "Disconnected",
        filterDesc = { f ->
            when (f) {
                DacFilter.FAST_LL -> "Low-latency · Warm, full-bodied vocals"
                DacFilter.FAST_PC -> "Phase-compensated · Tight natural rhythm"
                DacFilter.SLOW_LL -> "Slow low-latency · Expansive soundstage"
                DacFilter.SLOW_PC -> "Slow phase-compensated · Neutral monitor"
                DacFilter.NON_OS -> "Non-oversampling · Pure original signal"
            }
        },
        presetDesc = { id ->
            when (id) {
                "flat" -> "All bands 0.0 dB"
                "bass" -> "Sub-bass warmth"
                "vocal" -> "Forward presence"
                "bright" -> "Airy treble detail"
                "vshape" -> "Dynamic lows & highs"
                else -> "User preset"
            }
        }
    )
}
