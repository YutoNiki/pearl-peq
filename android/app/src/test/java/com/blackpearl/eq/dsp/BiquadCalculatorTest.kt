package com.blackpearl.eq.dsp

import org.junit.Assert.assertEquals
import org.junit.Test

class BiquadCalculatorTest {
    private fun ByteArray.toHex(): String = joinToString(" ") { "%02x".format(it) }

    @Test
    fun matchesCapturedBlackPearlLogs() {
        val b0 = BiquadCalculator.encodeBandCommand(0, EqBand(31, 0.75f, 4.8f, FilterType.PEAKING))
        assertEquals(
            "01 09 18 00 00 00 00 ff 63 0c 40 c3 a7 21 80 7e 05 d2 3f 3d 58 de 7f 83 96 21 c0 1f 00 c0 00 cd 04 02 00 00",
            b0.toHex()
        )

        val b1 = BiquadCalculator.encodeBandCommand(1, EqBand(62, 0.75f, -3.9f, FilterType.PEAKING))
        assertEquals(
            "01 09 18 00 01 00 00 bd ff eb 3f 2b da 6e 80 ed 6a a5 3f d5 25 91 7f 56 95 6e c0 3e 00 c0 00 1a fc 02 00 00",
            b1.toHex()
        )

        val b9 = BiquadCalculator.encodeBandCommand(9, EqBand(16000, 0.75f, 4.0f, FilterType.PEAKING))
        assertEquals(
            "01 09 18 00 09 00 00 fc fd c4 4b ba 5a 1f d4 90 4c fc 0b 46 a5 e0 2b 74 b5 3e e8 80 3e c0 00 00 04 02 00 00",
            b9.toHex()
        )
    }
}
