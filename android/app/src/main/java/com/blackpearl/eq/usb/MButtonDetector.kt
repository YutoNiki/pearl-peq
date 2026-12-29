package com.blackpearl.eq.usb

import com.blackpearl.eq.data.MButtonGesture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Classifies raw press/release transitions from the DAC's M button
 * (HID Report ID 0x03, bit 2 = 0x04) into single, double, triple, or long press.
 */
class MButtonDetector(
    private val scope: CoroutineScope,
    private val longPressMs: Long = 550L,
    private val multiClickWindowMs: Long = 320L,
    private val onGesture: (MButtonGesture) -> Unit
) {
    private var isPressed = false
    private var longPressFired = false
    private var clickCount = 0
    private var longPressJob: Job? = null
    private var multiClickJob: Job? = null

    @Synchronized
    fun onPress() {
        if (isPressed) return
        isPressed = true
        longPressFired = false
        multiClickJob?.cancel()
        multiClickJob = null

        longPressJob?.cancel()
        longPressJob = scope.launch {
            delay(longPressMs)
            val fire = synchronized(this@MButtonDetector) {
                if (isPressed) {
                    longPressFired = true
                    clickCount = 0
                    true
                } else {
                    false
                }
            }
            if (fire) onGesture(MButtonGesture.LONG)
        }
    }

    @Synchronized
    fun onRelease() {
        if (!isPressed) return
        isPressed = false
        longPressJob?.cancel()
        longPressJob = null

        if (longPressFired) {
            longPressFired = false
            return
        }

        clickCount += 1
        if (clickCount >= 3) {
            clickCount = 0
            multiClickJob?.cancel()
            multiClickJob = null
            onGesture(MButtonGesture.TRIPLE)
            return
        }

        val expected = clickCount
        multiClickJob?.cancel()
        multiClickJob = scope.launch {
            delay(multiClickWindowMs)
            val gesture = synchronized(this@MButtonDetector) {
                if (!isPressed && clickCount == expected) {
                    clickCount = 0
                    if (expected == 1) MButtonGesture.SINGLE else MButtonGesture.DOUBLE
                } else {
                    null
                }
            }
            if (gesture != null) onGesture(gesture)
        }
    }

    @Synchronized
    fun reset() {
        isPressed = false
        longPressFired = false
        clickCount = 0
        longPressJob?.cancel()
        longPressJob = null
        multiClickJob?.cancel()
        multiClickJob = null
    }
}
