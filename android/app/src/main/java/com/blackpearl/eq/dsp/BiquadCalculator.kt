package com.blackpearl.eq.dsp

import kotlin.math.*

/**
 * RBJ Audio EQ Cookbook biquad calculator at fs = 96 kHz + Walkplay HID protocol encoder.
 * Verified byte-for-byte against TRN Black Pearl (TE-C, VID 0x3302 / PID 0x43E8) WebHID logs.
 */
object BiquadCalculator {
    const val SAMPLE_RATE = 96000.0
    const val REPORT_ID: Byte = 0x4B // 75
    private const val Q30 = 1073741824.0 // 2^30

    /**
     * Returns normalized coefficients [b0/a0, b1/a0, b2/a0, a1/a0, a2/a0].
     */
    fun computeCoefficients(band: EqBand): DoubleArray {
        val freq = band.freqHz.coerceIn(20, 20000).toDouble()
        val q = band.q.coerceIn(0.1f, 10f).toDouble()
        val gain = if (band.type.hasGain) band.gainDb.coerceIn(-12f, 12f).toDouble() else 0.0

        val aAmp = 10.0.pow(gain / 40.0)
        val w0 = 2.0 * PI * freq / SAMPLE_RATE
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / (2.0 * q)

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double

        when (band.type) {
            FilterType.PEAKING -> {
                b0 = 1.0 + alpha * aAmp
                b1 = -2.0 * cosW
                b2 = 1.0 - alpha * aAmp
                a0 = 1.0 + alpha / aAmp
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha / aAmp
            }
            FilterType.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(aAmp) * alpha
                b0 = aAmp * ((aAmp + 1.0) - (aAmp - 1.0) * cosW + twoSqrtAAlpha)
                b1 = 2.0 * aAmp * ((aAmp - 1.0) - (aAmp + 1.0) * cosW)
                b2 = aAmp * ((aAmp + 1.0) - (aAmp - 1.0) * cosW - twoSqrtAAlpha)
                a0 = (aAmp + 1.0) + (aAmp - 1.0) * cosW + twoSqrtAAlpha
                a1 = -2.0 * ((aAmp - 1.0) + (aAmp + 1.0) * cosW)
                a2 = (aAmp + 1.0) + (aAmp - 1.0) * cosW - twoSqrtAAlpha
            }
            FilterType.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(aAmp) * alpha
                b0 = aAmp * ((aAmp + 1.0) + (aAmp - 1.0) * cosW + twoSqrtAAlpha)
                b1 = -2.0 * aAmp * ((aAmp - 1.0) + (aAmp + 1.0) * cosW)
                b2 = aAmp * ((aAmp + 1.0) + (aAmp - 1.0) * cosW - twoSqrtAAlpha)
                a0 = (aAmp + 1.0) - (aAmp - 1.0) * cosW + twoSqrtAAlpha
                a1 = 2.0 * ((aAmp - 1.0) - (aAmp + 1.0) * cosW)
                a2 = (aAmp + 1.0) - (aAmp - 1.0) * cosW - twoSqrtAAlpha
            }
            FilterType.LOW_PASS -> {
                b0 = (1.0 - cosW) / 2.0
                b1 = 1.0 - cosW
                b2 = (1.0 - cosW) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                b0 = (1.0 + cosW) / 2.0
                b1 = -(1.0 + cosW)
                b2 = (1.0 + cosW) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW
                a2 = 1.0 - alpha
            }
        }

        return doubleArrayOf(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    fun magnitudeDb(coeffs: DoubleArray, freqHz: Double): Double {
        val w = 2.0 * PI * freqHz / SAMPLE_RATE
        val c1 = cos(w)
        val c2 = cos(2.0 * w)
        val s1 = sin(w)
        val s2 = sin(2.0 * w)
        val nr = coeffs[0] + coeffs[1] * c1 + coeffs[2] * c2
        val ni = -(coeffs[1] * s1 + coeffs[2] * s2)
        val dr = 1.0 + coeffs[3] * c1 + coeffs[4] * c2
        val di = -(coeffs[3] * s1 + coeffs[4] * s2)
        val ratio = (nr * nr + ni * ni) / (dr * dr + di * di).coerceAtLeast(1e-20)
        return 10.0 * log10(ratio.coerceAtLeast(1e-20))
    }

    fun totalMagnitudeDb(bands: List<EqBand>, freqHz: Double): Double {
        var sum = 0.0
        for (b in bands) {
            if (b.type == FilterType.PEAKING && b.gainDb == 0f) continue
            sum += magnitudeDb(computeCoefficients(b), freqHz)
        }
        return sum
    }

    /**
     * Encodes cmd 0x09 (PEQ band write), 36 bytes (without Report ID).
     */
    fun encodeBandCommand(bandIndex: Int, band: EqBand): ByteArray {
        val c = computeCoefficients(band)
        val out = ByteArray(36)
        out[0] = 0x01
        out[1] = 0x09
        out[2] = 0x18
        out[3] = 0x00
        out[4] = bandIndex.toByte()
        out[5] = 0x00
        out[6] = 0x00

        // b0, b1, b2, -a1, -a2 in Q30 signed int32 LE
        val packed = doubleArrayOf(c[0], c[1], c[2], -c[3], -c[4])
        var pos = 7
        for (v in packed) {
            val fixed = (v * Q30).roundToLong().coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
            out[pos++] = (fixed and 0xFF).toByte()
            out[pos++] = ((fixed ushr 8) and 0xFF).toByte()
            out[pos++] = ((fixed ushr 16) and 0xFF).toByte()
            out[pos++] = ((fixed ushr 24) and 0xFF).toByte()
        }

        // freq: u16 LE
        val freq = band.freqHz.coerceIn(20, 20000)
        out[pos++] = (freq and 0xFF).toByte()
        out[pos++] = ((freq ushr 8) and 0xFF).toByte()

        // Q * 256: u16 LE
        val qFixed = (band.q * 256.0f).roundToInt() and 0xFFFF
        out[pos++] = (qFixed and 0xFF).toByte()
        out[pos++] = ((qFixed ushr 8) and 0xFF).toByte()

        // gain * 256: int16 LE
        val gFixed = if (band.type.hasGain) (band.gainDb * 256.0f).roundToInt() else 0
        out[pos++] = (gFixed and 0xFF).toByte()
        out[pos++] = ((gFixed ushr 8) and 0xFF).toByte()

        // type, preamp(0), tagId(0)
        out[pos++] = band.type.code.toByte()
        out[pos++] = 0x00
        out[pos] = 0x00
        return out
    }

    fun encodeInitCommand(): ByteArray = byteArrayOf(0x01, 0x03, 0x02, 0x00, 0x00)
    fun encodeApplyEqCommand(): ByteArray = byteArrayOf(0x01, 0x0A, 0x04, 0x00, 0x00, 0xFF.toByte(), 0xFF.toByte())
    fun encodeFilterCommand(filter: DacFilter): ByteArray = byteArrayOf(0x01, 0x11, 0x01, filter.code.toByte())
    fun encodeWorkModeCommand(mode: DacWorkMode): ByteArray = byteArrayOf(0x01, 0x1D, 0x01, mode.code.toByte())
    fun encodeGainCommand(gain: OutputGainMode): ByteArray = byteArrayOf(0x01, 0x19, 0x01, gain.code.toByte())

    /**
     * Balance: -15 (full L) .. 0 (center) .. +15 (full R).
     * Negative attenuates R; positive attenuates L.
     */
    fun encodeBalanceCommands(balance: Int): List<ByteArray> {
        val b = balance.coerceIn(-15, 15)
        return when {
            b < 0 -> listOf(
                byteArrayOf(0x01, 0x16, 0x04, 0x01, 0x00, b.toByte(), 0x00),
                byteArrayOf(0x01, 0x16, 0x04, 0x00, 0x00, 0x00, 0x00)
            )
            b > 0 -> listOf(
                byteArrayOf(0x01, 0x16, 0x04, 0x01, 0x00, 0x00, 0x00),
                byteArrayOf(0x01, 0x16, 0x04, 0x00, 0x00, (-b).toByte(), 0x00)
            )
            else -> listOf(
                byteArrayOf(0x01, 0x16, 0x04, 0x00, 0x00, 0x00, 0x00),
                byteArrayOf(0x01, 0x16, 0x04, 0x01, 0x00, 0x00, 0x00)
            )
        }
    }

    // Read commands
    fun encodeReadVersion(): ByteArray = byteArrayOf(0x80.toByte(), 0x0C)
    fun encodeReadFilter(): ByteArray = byteArrayOf(0x80.toByte(), 0x11)
    fun encodeReadWorkMode(): ByteArray = byteArrayOf(0x80.toByte(), 0x1D)
    fun encodeReadGain(): ByteArray = byteArrayOf(0x80.toByte(), 0x19)
    fun encodeReadBalanceL(): ByteArray = byteArrayOf(0x80.toByte(), 0x16, 0x02, 0x00, 0x00)
    fun encodeReadBalanceR(): ByteArray = byteArrayOf(0x80.toByte(), 0x16, 0x02, 0x01, 0x00)
}
