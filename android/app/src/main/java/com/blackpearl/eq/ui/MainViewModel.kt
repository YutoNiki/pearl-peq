package com.blackpearl.eq.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blackpearl.eq.PearlApplication
import com.blackpearl.eq.audio.AudioPlaybackInfo
import com.blackpearl.eq.audio.AudioPlaybackMonitor
import com.blackpearl.eq.audio.NowPlayingInfo
import com.blackpearl.eq.audio.NowPlayingTracker
import com.blackpearl.eq.data.AppLanguage
import com.blackpearl.eq.data.ColorPalette
import com.blackpearl.eq.data.MButtonAction
import com.blackpearl.eq.data.MButtonConfig
import com.blackpearl.eq.data.MButtonGesture
import com.blackpearl.eq.data.ThemeMode
import com.blackpearl.eq.dsp.DacFilter
import com.blackpearl.eq.dsp.DacWorkMode
import com.blackpearl.eq.dsp.DefaultEq
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import com.blackpearl.eq.dsp.OutputGainMode
import com.blackpearl.eq.usb.UsbDeviceState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String, val visualIndex: Int) {
    EQ("EQ", 0),
    PRESETS("Presets", 1),
    TOP("Top", 2),
    DAC("DAC", 3),
    SETTINGS("Settings", 4)
}

data class MainUiState(
    val tab: AppTab = AppTab.TOP,
    val bands: List<EqBand> = DefaultEq.flatBands(),
    val eqEnabled: Boolean = true,
    val selectedBand: Int = 0,
    val activePresetId: String? = "flat",
    val isDirty: Boolean = false,
    val userPresets: List<EqPreset> = emptyList(),
    val dacFilter: DacFilter = DacFilter.NON_OS,
    val workMode: DacWorkMode = DacWorkMode.CLASS_AB,
    val gainMode: OutputGainMode = OutputGainMode.LOW,
    val balance: Int = 0, // -15 (L) .. 0 .. +15 (R)
    val usb: UsbDeviceState = UsbDeviceState(),
    val audio: AudioPlaybackInfo = AudioPlaybackInfo(),
    val nowPlaying: NowPlayingInfo = NowPlayingInfo(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: ColorPalette = ColorPalette.BRONZE,
    val language: AppLanguage = AppLanguage.JA,
    val autoLaunchOnUsb: Boolean = true,
    val backgroundButtonEnabled: Boolean = true,
    val mButtonConfig: MButtonConfig = MButtonConfig(),
    val snackbarMessage: String? = null
) {
    val isActive: Boolean get() = usb.isConnected
    val strings: AppStrings get() = stringsFor(language)

    fun currentPresetName(): String {
        val all = DefaultEq.BUILT_IN_PRESETS + userPresets
        val name = all.firstOrNull { it.id == activePresetId }?.name ?: strings.custom
        return if (isDirty) "$name *" else name
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dac = (application as PearlApplication).dacController
    private val prefs = dac.prefs

    private val _ui = MutableStateFlow(
        MainUiState(
            userPresets = dac.state.value.userPresets,
            themeMode = prefs.loadThemeMode(),
            colorPalette = prefs.loadColorPalette(),
            language = prefs.loadLanguage(),
            autoLaunchOnUsb = prefs.loadAutoLaunchOnUsb(),
            backgroundButtonEnabled = dac.state.value.backgroundButtonEnabled,
            mButtonConfig = dac.state.value.mButtonConfig
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private val audioMonitor = AudioPlaybackMonitor(application)
    private val nowPlayingTracker = NowPlayingTracker(application)

    init {
        dac.ensureConnected()
        audioMonitor.start()
        nowPlayingTracker.start()

        viewModelScope.launch {
            dac.state.collect { hw ->
                _ui.update { cur ->
                    cur.copy(
                        bands = hw.bands,
                        eqEnabled = hw.eqEnabled,
                        selectedBand = hw.selectedBand,
                        activePresetId = hw.activePresetId,
                        isDirty = hw.isDirty,
                        userPresets = hw.userPresets,
                        dacFilter = hw.dacFilter,
                        workMode = hw.workMode,
                        gainMode = hw.gainMode,
                        balance = hw.balance,
                        usb = hw.usb,
                        backgroundButtonEnabled = hw.backgroundButtonEnabled,
                        mButtonConfig = hw.mButtonConfig
                    )
                }
            }
        }
        viewModelScope.launch {
            audioMonitor.info.collect { audioInfo ->
                _ui.update { it.copy(audio = audioInfo) }
            }
        }
        viewModelScope.launch {
            nowPlayingTracker.info.collect { np ->
                _ui.update { it.copy(nowPlaying = np) }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1500)
                audioMonitor.refresh()
            }
        }
    }

    override fun onCleared() {
        nowPlayingTracker.stop()
        audioMonitor.stop()
        // Keep dacController alive if background M-button service is active
        if (!_ui.value.backgroundButtonEnabled) {
            dac.disconnectDevice()
        }
        super.onCleared()
    }

    fun refreshPermissionsAndMedia() {
        nowPlayingTracker.refresh()
        audioMonitor.refresh()
    }

    fun playPause() = nowPlayingTracker.playPause()
    fun skipToNext() = nowPlayingTracker.skipToNext()
    fun skipToPrevious() = nowPlayingTracker.skipToPrevious()
    fun seekTo(positionMs: Long) = nowPlayingTracker.seekTo(positionMs)

    fun rescanUsb() = dac.ensureConnected()

    fun disconnectDevice() {
        dac.disconnectDevice()
        _ui.update { it.copy(snackbarMessage = it.strings.snackDisconnected) }
    }

    fun selectTab(tab: AppTab) {
        _ui.update { it.copy(tab = tab) }
    }

    fun selectBand(index: Int) = dac.selectBand(index)

    fun toggleEqEnabled() = dac.toggleEqEnabled()

    fun updateBand(index: Int, transform: (EqBand) -> EqBand, immediate: Boolean = false) =
        dac.updateBand(index, transform, immediate)

    fun updateBandType(index: Int, type: FilterType) = dac.updateBandType(index, type)

    fun resetEq() {
        dac.resetEq()
        _ui.update { it.copy(snackbarMessage = it.strings.snackFlat) }
    }

    fun applyPreset(preset: EqPreset) {
        dac.applyPreset(preset)
        _ui.update { it.copy(snackbarMessage = it.strings.snackApplied(preset.name)) }
    }

    fun saveCurrentAsPreset(name: String) {
        if (dac.saveCurrentAsPreset(name)) {
            _ui.update { it.copy(snackbarMessage = it.strings.snackSaved(name.trim())) }
        }
    }

    fun renamePreset(id: String, newName: String) = dac.renamePreset(id, newName)

    fun deletePreset(id: String) {
        dac.deletePreset(id)
        _ui.update { it.copy(snackbarMessage = it.strings.snackDeleted) }
    }

    fun setDacFilter(filter: DacFilter) = dac.setDacFilter(filter)

    fun setWorkMode(mode: DacWorkMode) = dac.setWorkMode(mode)

    fun setGainMode(gain: OutputGainMode) = dac.setGainMode(gain)

    fun setBalance(balance: Int, immediate: Boolean = false) = dac.setBalance(balance, immediate)

    fun setThemeMode(mode: ThemeMode) {
        prefs.saveThemeMode(mode)
        _ui.update { it.copy(themeMode = mode) }
    }

    fun setColorPalette(palette: ColorPalette) {
        prefs.saveColorPalette(palette)
        _ui.update { it.copy(colorPalette = palette) }
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.saveLanguage(lang)
        _ui.update { it.copy(language = lang) }
    }

    fun setAutoLaunchOnUsb(enabled: Boolean) {
        prefs.saveAutoLaunchOnUsb(enabled)
        _ui.update { it.copy(autoLaunchOnUsb = enabled) }
    }

    fun setBackgroundButtonEnabled(enabled: Boolean) = dac.setBackgroundButtonEnabled(enabled)

    fun setMButtonAction(gesture: MButtonGesture, action: MButtonAction) =
        dac.setMButtonAction(gesture, action)

    fun clearSnackbar() {
        _ui.update { it.copy(snackbarMessage = null) }
    }
}
