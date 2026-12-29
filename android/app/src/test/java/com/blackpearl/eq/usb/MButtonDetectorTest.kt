package com.blackpearl.eq.usb

import com.blackpearl.eq.data.MButtonGesture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Test

class MButtonDetectorTest {

    @Test
    fun detectsSingleDoubleTripleAndLongPress() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val events = mutableListOf<MButtonGesture>()
            val detector = MButtonDetector(
                scope = scope,
                longPressMs = 120L,
                multiClickWindowMs = 80L
            ) { events.add(it) }

            // Single press
            detector.onPress()
            Thread.sleep(20)
            detector.onRelease()
            Thread.sleep(130)
            assertEquals(listOf(MButtonGesture.SINGLE), events)

            // Double press
            events.clear()
            detector.onPress(); Thread.sleep(15); detector.onRelease()
            Thread.sleep(25)
            detector.onPress(); Thread.sleep(15); detector.onRelease()
            Thread.sleep(130)
            assertEquals(listOf(MButtonGesture.DOUBLE), events)

            // Triple press (fires immediately on 3rd release)
            events.clear()
            repeat(3) {
                detector.onPress(); Thread.sleep(15); detector.onRelease()
                Thread.sleep(20)
            }
            assertEquals(listOf(MButtonGesture.TRIPLE), events)

            // Long press (fires while held, release does not emit single)
            events.clear()
            detector.onPress()
            Thread.sleep(170)
            assertEquals(listOf(MButtonGesture.LONG), events)
            detector.onRelease()
            Thread.sleep(120)
            assertEquals(listOf(MButtonGesture.LONG), events)
        } finally {
            scope.cancel()
        }
    }
}
