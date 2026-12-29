package com.blackpearl.eq.usb

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.blackpearl.eq.data.AppPreferences
import com.blackpearl.eq.data.MButtonAction
import com.blackpearl.eq.data.MButtonConfig
import com.blackpearl.eq.data.MButtonGesture
import com.blackpearl.eq.dsp.DacFilter
import com.blackpearl.eq.dsp.DacWorkMode
import com.blackpearl.eq.dsp.DefaultEq
import com.blackpearl.eq.dsp.EqBand
import com.blackpearl.eq.dsp.EqPreset
import com.blackpearl.eq.dsp.FilterType
import com.blackpearl.eq.dsp.OutputGainMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DacHardwareState(
    val bands: List<EqBand> = DefaultEq.flatBands(),
    val eqEnabled: Boolean = true,
    val selectedBand: Int = 0,
    val activePresetId: String? = "flat",
    val isDirty: Boolean = false,
    val userPresets: List<EqPreset> = emptyList(),
    val dacFilter: DacFilter = DacFilter.NON_OS,
    val workMode: DacWorkMode = DacWorkMode.CLASS_AB,
    val gainMode: OutputGainMode = OutputGainMode.LOW,
    val balance: Int = 0,
    val usb: UsbDeviceState = UsbDeviceState(),
    val backgroundButtonEnabled: Boolean = true,
    val mButtonConfig: MButtonConfig = MButtonConfig()
)

/**
 * Application-scoped controller that owns the USB HID connection, EQ/DAC state,
 * and hardware button dispatcher so M-button actions work seamlessly even when
 * MainActivity is closed or the screen is off.
 */
class DacController(private val app: Application) {
    val prefs = AppPreferences(app)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow(
        DacHardwareState(
            userPresets = prefs.loadUserPresets(),
            backgroundButtonEnabled = prefs.loadBackgroundButtonEnabled(),
            mButtonConfig = prefs.loadMButtonConfig()
        )
    )
    val state: StateFlow<DacHardwareState> = _state.asStateFlow()

    private var eqSendJob: Job? = null
    private var balanceSendJob: Job? = null
    private var lastLeftAtten = 0
    private var lastRightAtten = 0

    private val mButtonDetector = MButtonDetector(scope = scope) { gesture ->
        val action = _state.value.mButtonConfig.actionFor(gesture)
        executeMButtonAction(action)
    }

    private val usbClient = BlackPearlUsbClient(
        context = app,
        onReadback = { rb ->
            _state.update { cur ->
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
        },
        onButtonEvent = { ev ->
            when (ev) {
                HidButtonEvent.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
                HidButtonEvent.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
                HidButtonEvent.M_PRESS -> mButtonDetector.onPress()
                HidButtonEvent.M_RELEASE -> mButtonDetector.onRelease()
                HidButtonEvent.VOICE_COMMAND -> executeMButtonAction(_state.value.mButtonConfig.longPress)
            }
        }
    )

    init {
        scope.launch {
            usbClient.state.collect { usbState ->
                val wasConnected = _state.value.usb.isConnected
                _state.update { it.copy(usb = usbState) }
                if (usbState.isConnected && !wasConnected) {
                    if (_state.value.backgroundButtonEnabled) {
                        DacBackgroundService.start(app)
                    }
                } else if (!usbState.isConnected && wasConnected) {
                    mButtonDetector.reset()
                    DacBackgroundService.stop(app)
                }
            }
        }
        usbClient.start()
    }

    fun ensureConnected() {
        usbClient.scanAndConnect()
    }

    fun onUsbAttached() {
        usbClient.scanAndConnect()
        if (_state.value.backgroundButtonEnabled) {
            DacBackgroundService.start(app)
        }
    }

    fun disconnectDevice() {
        mButtonDetector.reset()
        usbClient.disconnect()
        DacBackgroundService.stop(app)
    }

    fun selectBand(index: Int) {
        _state.update { it.copy(selectedBand = index.coerceIn(0, 9)) }
    }

    fun toggleEqEnabled() {
        val next = !_state.value.eqEnabled
        _state.update { it.copy(eqEnabled = next) }
        val toSend = if (next) _state.value.bands else DefaultEq.flatBands()
        scheduleSendBands(toSend, immediate = true)
    }

    fun updateBand(index: Int, transform: (EqBand) -> EqBand, immediate: Boolean = false) {
        val idx = index.coerceIn(0, 9)
        var updatedBands: List<EqBand> = emptyList()
        _state.update { cur ->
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
        _state.update {
            it.copy(
                bands = flat,
                eqEnabled = true,
                activePresetId = "flat",
                isDirty = false
            )
        }
        scheduleSendBands(flat, immediate = true)
    }

    fun applyPreset(preset: EqPreset) {
        _state.update {
            it.copy(
                bands = preset.bands,
                eqEnabled = true,
                activePresetId = preset.id,
                isDirty = false
            )
        }
        scheduleSendBands(preset.bands, immediate = true)
    }

    fun cycleNextPreset() {
        val all = DefaultEq.BUILT_IN_PRESETS + _state.value.userPresets
        if (all.isEmpty()) return
        val curIdx = all.indexOfFirst { it.id == _state.value.activePresetId }
        val next = all[(curIdx + 1) % all.size]
        applyPreset(next)
    }

    fun saveCurrentAsPreset(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        val newPreset = EqPreset(
            id = "u_${System.currentTimeMillis()}",
            name = trimmed,
            description = "",
            bands = _state.value.bands,
            isBuiltIn = false
        )
        val updated = _state.value.userPresets + newPreset
        prefs.saveUserPresets(updated)
        _state.update {
            it.copy(
                userPresets = updated,
                activePresetId = newPreset.id,
                isDirty = false
            )
        }
        return true
    }

    fun renamePreset(id: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = _state.value.userPresets.map {
            if (it.id == id) it.copy(name = trimmed) else it
        }
        prefs.saveUserPresets(updated)
        _state.update { it.copy(userPresets = updated) }
    }

    fun deletePreset(id: String) {
        val updated = _state.value.userPresets.filterNot { it.id == id }
        prefs.saveUserPresets(updated)
        _state.update {
            it.copy(
                userPresets = updated,
                activePresetId = if (it.activePresetId == id) null else it.activePresetId
            )
        }
    }

    fun setDacFilter(filter: DacFilter) {
        _state.update { it.copy(dacFilter = filter) }
        scope.launch { usbClient.sendFilter(filter) }
    }

    fun setWorkMode(mode: DacWorkMode) {
        _state.update { it.copy(workMode = mode) }
        scope.launch { usbClient.sendWorkMode(mode) }
    }

    fun setGainMode(gain: OutputGainMode) {
        _state.update { it.copy(gainMode = gain) }
        scope.launch { usbClient.sendGain(gain) }
    }

    fun setBalance(balance: Int, immediate: Boolean = false) {
        val clamped = balance.coerceIn(-15, 15)
        _state.update { it.copy(balance = clamped) }
        balanceSendJob?.cancel()
        balanceSendJob = scope.launch {
            if (!immediate) delay(60)
            usbClient.sendBalance(clamped)
        }
    }

    fun setBackgroundButtonEnabled(enabled: Boolean) {
        prefs.saveBackgroundButtonEnabled(enabled)
        _state.update { it.copy(backgroundButtonEnabled = enabled) }
        if (enabled && _state.value.usb.isConnected) {
            DacBackgroundService.start(app)
        } else if (!enabled) {
            DacBackgroundService.stop(app)
        }
    }

    fun setMButtonAction(gesture: MButtonGesture, action: MButtonAction) {
        val updated = _state.value.mButtonConfig.withAction(gesture, action)
        prefs.saveMButtonConfig(updated)
        _state.update { it.copy(mButtonConfig = updated) }
    }

    private fun executeMButtonAction(action: MButtonAction) {
        when (action) {
            MButtonAction.PLAY_PAUSE -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            MButtonAction.NEXT_TRACK -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            MButtonAction.PREV_TRACK -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            MButtonAction.TOGGLE_EQ -> toggleEqEnabled()
            MButtonAction.NEXT_PRESET -> cycleNextPreset()
            MButtonAction.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            MButtonAction.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
            MButtonAction.NONE -> Unit
        }
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    private fun adjustVolume(direction: Int) {
        runCatching {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
        }
    }

    private fun scheduleSendBands(bands: List<EqBand>, immediate: Boolean) {
        eqSendJob?.cancel()
        eqSendJob = scope.launch {
            if (!immediate) delay(80)
            usbClient.sendAllBands(bands)
        }
    }
}
