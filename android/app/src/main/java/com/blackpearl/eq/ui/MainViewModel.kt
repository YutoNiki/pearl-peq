package com.blackpearl.eq.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blackpearl.eq.audio.AudioPlaybackInfo
import com.blackpearl.eq.audio.AudioPlaybackMonitor
import com.blackpearl.eq.audio.NowPlayingInfo
import com.blackpearl.eq.audio.NowPlayingTracker
import com.blackpearl.eq.data.AppLanguage
import com.blackpearl.eq.data.AppPreferences
import com.blackpearl.eq.data.ColorPalette
import com.blackpearl.eq.data.ThemeMode
import com.blackpearl.eq.dsp.DacFilter
import com.blackpearl.eq.dsp.DacWorkMode
import com.blackpearl.eq.dsp.DefaultEq
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import com.blackpearl.eq.dsp.OutputGainMode
import com.blackpearl.eq.usb.BlackPearlUsbClient
import com.blackpearl.eq.usb.UsbDeviceState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String, val visualIndex: Int) {
    EQ("EQ", 0),
    PRESETS("プリセット", 1),
    TOP("Top", 2),
    DAC("DAC設定", 3),
    SETTINGS("設定", 4)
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
    private val prefs = AppPreferences(application)

    private val _ui = MutableStateFlow(
        MainUiState(
            userPresets = prefs.loadUserPresets(),
            themeMode = prefs.loadThemeMode(),
            colorPalette = prefs.loadColorPalette(),
            language = prefs.loadLanguage()
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private var eqSendJob: Job? = null
    private var balanceSendJob: Job? = null
    private var lastLeftAtten = 0
    private var lastRightAtten = 0

    private val audioMonitor = AudioPlaybackMonitor(application)
    private val nowPlayingTracker = NowPlayingTracker(application)

    private val usbClient = BlackPearlUsbClient(application) { rb ->
        _ui.update { cur ->
            var bal = cur.balance
            if (rb.leftAtten != null || rb.rightAtten != null) {
                if (rb.leftAtten != null) lastLeftAtten = rb.leftAtten
                if (rb.rightAtten != null) lastRightAtten = rb.rightAtten
                bal = when {
                    lastLeftAtten < 0 -> (-lastLeftAtten).coerceIn(-15, 15)
                    lastRightAtten < 0 -> lastRightAtten.coerceIn(-15, 15)
                    else -> 0
                }
            }
            cur.copy(
                dacFilter = rb.filter ?: cur.dacFilter,
                workMode = rb.workMode ?: cur.workMode,
                gainMode = rb.gainMode ?: cur.gainMode,
                balance = bal
            )
        }
    }

    init {
        viewModelScope.launch {
            usbClient.state.collect { usbState ->
                _ui.update { cur -> cur.copy(usb = usbState) }
            }
        }
        usbClient.start()
        audioMonitor.start()
        nowPlayingTracker.start()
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
        usbClient.stop()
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

    fun rescanUsb() {
        usbClient.scanAndConnect()
    }

    fun disconnectDevice() {
        usbClient.disconnect()
        _ui.update { it.copy(snackbarMessage = it.strings.snackDisconnected) }
    }

    fun selectTab(tab: AppTab) {
        _ui.update { it.copy(tab = tab) }
    }

    fun selectBand(index: Int) {
        _ui.update { it.copy(selectedBand = index.coerceIn(0, 9)) }
    }

    fun toggleEqEnabled() {
        val next = !_ui.value.eqEnabled
        _ui.update { it.copy(eqEnabled = next) }
        val toSend = if (next) _ui.value.bands else DefaultEq.flatBands()
        scheduleSendBands(toSend, immediate = true)
    }

    fun updateBand(index: Int, transform: (EqBand) -> EqBand, immediate: Boolean = false) {
        val idx = index.coerceIn(0, 9)
        var updatedBands: List<EqBand> = emptyList()
        _ui.update { cur ->
            val list = cur.bands.toMutableList()
            list[idx] = transform(list[idx])
            updatedBands = list
            cur.copy(bands = list, eqEnabled = true, selectedBand = idx, isDirty = true)
        }
        scheduleSendBands(updatedBands, immediate)
    }

    fun updateBandType(index: Int, type: FilterType) {
        updateBand(
            index = index,
            transform = { b ->
                if (!type.hasGain) b.copy(type = type, gainDb = 0f, q = 0.71f)
                else b.copy(type = type)
            },
            immediate = true
        )
    }

    fun resetEq() {
        val flat = DefaultEq.flatBands()
        _ui.update {
            it.copy(
                bands = flat,
                eqEnabled = true,
                activePresetId = "flat",
                isDirty = false,
                snackbarMessage = it.strings.snackFlat
            )
        }
        scheduleSendBands(flat, immediate = true)
    }

    fun applyPreset(preset: EqPreset) {
        _ui.update {
            it.copy(
                bands = preset.bands,
                eqEnabled = true,
                activePresetId = preset.id,
                isDirty = false,
                snackbarMessage = it.strings.snackApplied(preset.name)
            )
        }
        scheduleSendBands(preset.bands, immediate = true)
    }

    fun saveCurrentAsPreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newPreset = EqPreset(
            id = "u_${System.currentTimeMillis()}",
            name = trimmed,
            description = "",
            bands = _ui.value.bands,
            isBuiltIn = false
        )
        val updated = _ui.value.userPresets + newPreset
        prefs.saveUserPresets(updated)
        _ui.update {
            it.copy(
                userPresets = updated,
                activePresetId = newPreset.id,
                isDirty = false,
                snackbarMessage = it.strings.snackSaved(trimmed)
            )
        }
    }

    fun renamePreset(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = _ui.value.userPresets.map {
            if (it.id == id) it.copy(name = trimmed) else it
        }
        prefs.saveUserPresets(updated)
        _ui.update { it.copy(userPresets = updated) }
    }

    fun deletePreset(id: String) {
        val updated = _ui.value.userPresets.filterNot { it.id == id }
        prefs.saveUserPresets(updated)
        _ui.update {
            it.copy(
                userPresets = updated,
                activePresetId = if (it.activePresetId == id) null else it.activePresetId,
                snackbarMessage = it.strings.snackDeleted
            )
        }
    }

    fun setDacFilter(filter: DacFilter) {
        _ui.update { it.copy(dacFilter = filter) }
        viewModelScope.launch { usbClient.sendFilter(filter) }
    }

    fun setWorkMode(mode: DacWorkMode) {
        _ui.update { it.copy(workMode = mode) }
        viewModelScope.launch { usbClient.sendWorkMode(mode) }
    }

    fun setGainMode(gain: OutputGainMode) {
        _ui.update { it.copy(gainMode = gain) }
        viewModelScope.launch { usbClient.sendGain(gain) }
    }

    fun setBalance(balance: Int, immediate: Boolean = false) {
        val clamped = balance.coerceIn(-15, 15)
        _ui.update { it.copy(balance = clamped) }
        balanceSendJob?.cancel()
        balanceSendJob = viewModelScope.launch {
            if (!immediate) delay(60)
            usbClient.sendBalance(clamped)
        }
    }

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

    fun clearSnackbar() {
        _ui.update { it.copy(snackbarMessage = null) }
    }

    private fun scheduleSendBands(bands: List<EqBand>, immediate: Boolean) {
        eqSendJob?.cancel()
        eqSendJob = viewModelScope.launch {
            if (!immediate) delay(80)
            usbClient.sendAllBands(bands)
        }
    }
}
