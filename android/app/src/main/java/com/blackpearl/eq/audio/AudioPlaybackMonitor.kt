package com.blackpearl.eq.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AudioPlaybackInfo(
    val isPlaying: Boolean = false,
    val formatLabel: String? = null // e.g. "24bit / 48kHz"
)

class AudioPlaybackMonitor(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _info = MutableStateFlow(AudioPlaybackInfo())
    val info: StateFlow<AudioPlaybackInfo> = _info.asStateFlow()

    private var started = false

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
            refresh(configs)
        }
    }

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refresh()
        }
    }

    fun start() {
        if (started) return
        started = true
        audioManager.registerAudioPlaybackCallback(playbackCallback, mainHandler)
        audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
        refresh()
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { audioManager.unregisterAudioPlaybackCallback(playbackCallback) }
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
    }

    fun refresh(configs: List<AudioPlaybackConfiguration>? = null) {
        val activeConfigs = configs ?: runCatching { audioManager.activePlaybackConfigurations }.getOrDefault(emptyList())
        val mediaPlaying = activeConfigs.any { cfg ->
            val usage = cfg.audioAttributes.usage
            usage == AudioAttributes.USAGE_MEDIA ||
                usage == AudioAttributes.USAGE_GAME ||
                usage == AudioAttributes.USAGE_UNKNOWN
        } || audioManager.isMusicActive

        val formatLabel = queryOutputFormatLabel()

        _info.update {
            it.copy(
                isPlaying = mediaPlaying,
                formatLabel = formatLabel
            )
        }
    }

    private fun queryOutputFormatLabel(): String? {
        val usbOut = findUsbOutputDevice()
        var sampleRateHz: Int? = null
        var bitDepth: Int? = null

        // Android 14+ (API 34): check preferred USB mixer attributes if set
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && usbOut != null) {
            val mediaAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val mixerAttrs = runCatching {
                audioManager.getPreferredMixerAttributes(mediaAttrs, usbOut)
            }.getOrNull()
            if (mixerAttrs != null) {
                val fmt = mixerAttrs.format
                if (fmt.sampleRate > 0) sampleRateHz = fmt.sampleRate
                bitDepth = encodingToBits(fmt.encoding)
            }
        }

        // Fallback sample rate: Android AudioFlinger output sample rate property
        if (sampleRateHz == null) {
            val propRate = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
            if (propRate != null && propRate > 0) {
                sampleRateHz = propRate
            } else if (usbOut != null) {
                val rates = usbOut.sampleRates
                if (rates.isNotEmpty()) {
                    sampleRateHz = if (48000 in rates) 48000 else rates.max()
                }
            }
        }

        // Fallback bit depth from USB device encodings
        if (bitDepth == null && usbOut != null) {
            val encodings = usbOut.encodings
            bitDepth = encodings.map { encodingToBits(it) }.filterNotNull().maxOrNull()
        }
        if (bitDepth == null) bitDepth = 16

        val rate = sampleRateHz ?: return null
        val rateStr = formatSampleRate(rate)
        return "${bitDepth}bit/$rateStr"
    }

    private fun findUsbOutputDevice(): AudioDeviceInfo? {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }
    }

    private fun encodingToBits(encoding: Int): Int? = when (encoding) {
        AudioFormat.ENCODING_PCM_8BIT -> 8
        AudioFormat.ENCODING_PCM_16BIT -> 16
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
        AudioFormat.ENCODING_PCM_32BIT -> 32
        AudioFormat.ENCODING_PCM_FLOAT -> 32
        else -> null
    }

    private fun formatSampleRate(hz: Int): String {
        val khz = hz / 1000.0
        return if (hz % 1000 == 0) "${hz / 1000}kHz" else "${"%.1f".format(khz)}kHz"
    }
}
