package com.blackpearl.eq.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.blackpearl.eq.dsp.BiquadCalculator
import com.blackpearl.eq.dsp.DacFilter
import com.blackpearl.eq.dsp.DacWorkMode
import com.blackpearl.eq.dsp.EqBand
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class UsbDeviceState(
    val isConnected: Boolean = false,
    val isPermissionPending: Boolean = false,
    val deviceName: String = "TRN Black Pearl",
    val productName: String = "TE-C",
    val fwVersion: String? = null,
    val statusMessage: String? = null
)

data class DeviceReadback(
    val filter: DacFilter? = null,
    val workMode: DacWorkMode? = null,
    val gainMode: OutputGainMode? = null,
    val leftAtten: Int? = null,
    val rightAtten: Int? = null
)

enum class HidButtonEvent {
    VOLUME_UP,
    VOLUME_DOWN,
    M_PRESS,
    M_RELEASE,
    VOICE_COMMAND
}

class BlackPearlUsbClient(
    private val context: Context,
    private val onReadback: (DeviceReadback) -> Unit,
    private val onButtonEvent: (HidButtonEvent) -> Unit = {}
) {
    companion object {
        const val WALKPLAY_VID = 0x3302
        const val BLACK_PEARL_PID = 0x43E8
        private const val ACTION_USB_PERMISSION = "com.blackpearl.eq.USB_PERMISSION"
        private const val REPORT_SIZE = 64
        private const val HID_REPORT_ID_BUTTON: Byte = 0x03
        private const val HID_REQ_SET_REPORT = 0x09
        private const val HID_REPORT_TYPE_OUTPUT = 0x02
    }

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private val _state = MutableStateFlow(UsbDeviceState())
    val state: StateFlow<UsbDeviceState> = _state.asStateFlow()

    private var activeDevice: UsbDevice? = null
    private var connection: UsbDeviceConnection? = null
    private var hidInterface: UsbInterface? = null
    private var epIn: UsbEndpoint? = null
    private var epOut: UsbEndpoint? = null
    private var readerJob: Job? = null
    private var receiversRegistered = false
    private var lastButtonMask = 0

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            if (intent.action != ACTION_USB_PERMISSION) return
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            _state.update { it.copy(isPermissionPending = false) }
            if (granted && device != null) {
                openDevice(device)
            } else {
                _state.update { it.copy(statusMessage = "USB接続の許可が拒否されました") }
            }
        }
    }

    private val attachDetachReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    if (device != null && isSupportedDevice(device)) {
                        connectOrRequestPermission(device)
                    }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    if (device == null || device.deviceId == activeDevice?.deviceId) {
                        disconnect()
                    }
                }
            }
        }
    }

    fun start() {
        if (!receiversRegistered) {
            ContextCompat.registerReceiver(
                context,
                permissionReceiver,
                IntentFilter(ACTION_USB_PERMISSION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            val usbFilter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            ContextCompat.registerReceiver(
                context,
                attachDetachReceiver,
                usbFilter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiversRegistered = true
        }
        scanAndConnect()
    }

    fun stop() {
        disconnect()
        if (receiversRegistered) {
            runCatching { context.unregisterReceiver(permissionReceiver) }
            runCatching { context.unregisterReceiver(attachDetachReceiver) }
            receiversRegistered = false
        }
    }

    fun scanAndConnect() {
        val devices = usbManager.deviceList.values
        val target = devices.firstOrNull { it.vendorId == WALKPLAY_VID && it.productId == BLACK_PEARL_PID }
            ?: devices.firstOrNull { isSupportedDevice(it) }

        if (target == null) {
            if (_state.value.isConnected) disconnect()
            _state.update { it.copy(statusMessage = null) }
            return
        }
        if (activeDevice?.deviceId == target.deviceId && _state.value.isConnected) return
        connectOrRequestPermission(target)
    }

    private fun isSupportedDevice(device: UsbDevice): Boolean = device.vendorId == WALKPLAY_VID

    private fun connectOrRequestPermission(device: UsbDevice) {
        if (usbManager.hasPermission(device)) {
            openDevice(device)
        } else {
            _state.update { it.copy(isPermissionPending = true, statusMessage = "USB権限を確認中…") }
            val explicitIntent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(context, 0, explicitIntent, flags)
            usbManager.requestPermission(device, pendingIntent)
        }
    }

    private fun openDevice(device: UsbDevice) {
        disconnect()

        // Find HID interface only (leave USB Audio interfaces untouched!)
        var foundIface: UsbInterface? = null
        var foundIn: UsbEndpoint? = null
        var foundOut: UsbEndpoint? = null

        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_HID) {
                var inEp: UsbEndpoint? = null
                var outEp: UsbEndpoint? = null
                for (e in 0 until iface.endpointCount) {
                    val ep = iface.getEndpoint(e)
                    if (ep.type == UsbConstants.USB_ENDPOINT_XFER_INT) {
                        if (ep.direction == UsbConstants.USB_DIR_IN) inEp = ep
                        else if (ep.direction == UsbConstants.USB_DIR_OUT) outEp = ep
                    }
                }
                if (inEp != null) {
                    foundIface = iface
                    foundIn = inEp
                    foundOut = outEp
                    break
                }
            }
        }

        if (foundIface == null || foundIn == null) {
            _state.update { it.copy(isConnected = false, statusMessage = "HIDインターフェースが見つかりません") }
            return
        }

        val conn = usbManager.openDevice(device)
        if (conn == null) {
            _state.update { it.copy(isConnected = false, statusMessage = "USBデバイスを開けませんでした") }
            return
        }

        if (!conn.claimInterface(foundIface, true)) {
            conn.close()
            _state.update { it.copy(isConnected = false, statusMessage = "HIDインターフェースの確保に失敗しました") }
            return
        }

        activeDevice = device
        connection = conn
        hidInterface = foundIface
        epIn = foundIn
        epOut = foundOut

        val prod = device.productName?.takeIf { it.isNotBlank() } ?: "TE-C"
        _state.update {
            it.copy(
                isConnected = true,
                isPermissionPending = false,
                productName = prod,
                fwVersion = null,
                statusMessage = null
            )
        }

        startReaderLoop(conn, foundIn)
        scope.launch {
            runInitSequence()
        }
    }

    fun disconnect() {
        readerJob?.cancel()
        readerJob = null
        val conn = connection
        val iface = hidInterface
        connection = null
        hidInterface = null
        epIn = null
        epOut = null
        activeDevice = null
        lastButtonMask = 0
        if (conn != null) {
            if (iface != null) runCatching { conn.releaseInterface(iface) }
            runCatching { conn.close() }
        }
        _state.update {
            it.copy(isConnected = false, isPermissionPending = false, fwVersion = null)
        }
    }

    private fun startReaderLoop(conn: UsbDeviceConnection, inEndpoint: UsbEndpoint) {
        val packetSize = inEndpoint.maxPacketSize.coerceAtLeast(REPORT_SIZE)
        readerJob = scope.launch {
            val buf = ByteArray(packetSize)
            while (isActive && connection === conn) {
                val read = conn.bulkTransfer(inEndpoint, buf, buf.size, 250)
                if (read > 0) {
                    handleInputReport(buf, read)
                }
            }
        }
    }

    private fun handleInputReport(raw: ByteArray, length: Int) {
        // HID Consumer Control button report: Report ID 0x03, 2 bytes [0x03, bitmask]
        // bit 0 (0x01) = Vol+, bit 1 (0x02) = Vol-, bit 2 (0x04) = M/PlayPause, bit 3 (0x08) = Voice
        if (length >= 2 && raw[0] == HID_REPORT_ID_BUTTON) {
            val mask = raw[1].toInt() and 0xFF
            val prev = lastButtonMask
            lastButtonMask = mask
            val pressed = mask and prev.inv()
            val released = prev and mask.inv()
            if ((pressed and 0x01) != 0) onButtonEvent(HidButtonEvent.VOLUME_UP)
            if ((pressed and 0x02) != 0) onButtonEvent(HidButtonEvent.VOLUME_DOWN)
            if ((pressed and 0x04) != 0) onButtonEvent(HidButtonEvent.M_PRESS)
            if ((released and 0x04) != 0) onButtonEvent(HidButtonEvent.M_RELEASE)
            if ((pressed and 0x08) != 0) onButtonEvent(HidButtonEvent.VOICE_COMMAND)
            return
        }

        if (length < 4) return
        // First byte may be Report ID 0x4B (75)
        val offset = if (raw[0] == BiquadCalculator.REPORT_ID) 1 else 0
        if (length - offset < 4) return
        if (raw[offset] != 0x80.toByte()) return

        val cmd = raw[offset + 1].toInt() and 0xFF
        val status = raw[offset + 2].toInt() and 0xFF
        if (status != 0x02) return

        when (cmd) {
            0x0C -> { // FW Version ASCII string
                val sb = StringBuilder()
                for (i in (offset + 3) until length.coerceAtMost(offset + 15)) {
                    val b = raw[i].toInt() and 0xFF
                    if (b == 0) break
                    if (b in 0x20..0x7E) sb.append(b.toChar())
                }
                val ver = sb.toString().ifBlank { null }
                if (ver != null) {
                    _state.update { it.copy(fwVersion = ver) }
                }
            }
            0x11 -> { // DAC digital filter (1..5)
                val idx = raw[offset + 3].toInt() and 0xFF
                if (idx in 1..5) {
                    onReadback(DeviceReadback(filter = DacFilter.fromCode(idx)))
                }
            }
            0x1D -> { // DAC work mode (0=Class-H, 1=Class-AB)
                val mode = raw[offset + 3].toInt() and 0xFF
                if (mode in 0..1) {
                    onReadback(DeviceReadback(workMode = DacWorkMode.fromCode(mode)))
                }
            }
            0x19 -> { // Output gain (0=Low, 1=High)
                val gain = raw[offset + 3].toInt() and 0xFF
                if (gain in 0..1) {
                    onReadback(DeviceReadback(gainMode = OutputGainMode.fromCode(gain)))
                }
            }
            0x16 -> { // Channel balance readback: 80 16 02 <ch> <atten:int8>
                if (length - offset >= 5) {
                    val ch = raw[offset + 3].toInt() and 0xFF
                    val atten = raw[offset + 4].toInt() // signed byte (-15..0)
                    if (ch == 0) onReadback(DeviceReadback(leftAtten = atten))
                    else if (ch == 1) onReadback(DeviceReadback(rightAtten = atten))
                }
            }
        }
    }

    private suspend fun runInitSequence() {
        sendPayload(BiquadCalculator.encodeInitCommand())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadVersion())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadFilter())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadWorkMode())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadGain())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadBalanceL())
        delay(30)
        sendPayload(BiquadCalculator.encodeReadBalanceR())
    }

    suspend fun sendPayload(payload: ByteArray): Boolean = writeMutex.withLock {
        val conn = connection ?: return false
        val iface = hidInterface ?: return false
        val outEp = epOut

        val packetSize = (outEp?.maxPacketSize ?: REPORT_SIZE).coerceAtLeast(payload.size + 1)
        val packet = ByteArray(packetSize)
        packet[0] = BiquadCalculator.REPORT_ID
        System.arraycopy(payload, 0, packet, 1, payload.size)

        val result = if (outEp != null) {
            conn.bulkTransfer(outEp, packet, packet.size, 500)
        } else {
            val wValue = (HID_REPORT_TYPE_OUTPUT shl 8) or (BiquadCalculator.REPORT_ID.toInt() and 0xFF)
            conn.controlTransfer(
                0x21, // Host-to-device | Class | Interface
                HID_REQ_SET_REPORT,
                wValue,
                iface.id,
                packet,
                packet.size,
                500
            )
        }
        result >= 0
    }

    suspend fun sendAllBands(bands: List<EqBand>) {
        if (!_state.value.isConnected) return
        bands.forEachIndexed { idx, band ->
            sendPayload(BiquadCalculator.encodeBandCommand(idx, band))
            delay(8)
        }
        sendPayload(BiquadCalculator.encodeApplyEqCommand())
    }

    suspend fun sendFilter(filter: DacFilter) {
        if (!_state.value.isConnected) return
        sendPayload(BiquadCalculator.encodeFilterCommand(filter))
    }

    suspend fun sendWorkMode(mode: DacWorkMode) {
        if (!_state.value.isConnected) return
        sendPayload(BiquadCalculator.encodeWorkModeCommand(mode))
    }

    suspend fun sendGain(gain: OutputGainMode) {
        if (!_state.value.isConnected) return
        sendPayload(BiquadCalculator.encodeGainCommand(gain))
    }

    suspend fun sendBalance(balance: Int) {
        if (!_state.value.isConnected) return
        for (cmd in BiquadCalculator.encodeBalanceCommands(balance)) {
            sendPayload(cmd)
            delay(10)
        }
    }
}
