package com.blackpearl.eq.dsp

enum class FilterType(val code: Int, val shortName: String, val label: String) {
    PEAKING(2, "PK", "Peaking"),
    LOW_SHELF(1, "LS", "Low Shelf"),
    HIGH_SHELF(3, "HS", "High Shelf"),
    LOW_PASS(4, "LP", "Low Pass"),
    HIGH_PASS(5, "HP", "High Pass");

    val hasGain: Boolean get() = this == PEAKING || this == LOW_SHELF || this == HIGH_SHELF

    companion object {
        fun fromCode(code: Int): FilterType = entries.firstOrNull { it.code == code } ?: PEAKING
    }
}

data class EqBand(
    val freqHz: Int,
    val q: Float = 0.75f,
    val gainDb: Float = 0f,
    val type: FilterType = FilterType.PEAKING
)

enum class DacFilter(
    val code: Int,
    val title: String,
    val description: String,
    val waveKind: String,
    val waveScale: Float
) {
    FAST_LL(1, "FAST-LL", "低遅延フィルタ。厚みと力強さのある暖かい音。ボーカルやスローテンポの曲に。", "min", 1.0f),
    FAST_PC(2, "FAST-PC", "位相補償フィルタ。自然な音の再現。テンポの速い、激しい曲に。", "lin", 1.0f),
    SLOW_LL(3, "SLOW-LL", "緩やかな低遅延フィルタ。音場と解像感が向上。交響曲などに。", "min", 2.4f),
    SLOW_PC(4, "SLOW-PC", "緩やかな位相補償フィルタ。クリアで自然、モニター的な音。", "lin", 2.4f),
    NON_OS(5, "NON-OS", "非オーバーサンプリング。信号本来の特性をそのまま保持。", "nos", 1.0f);

    companion object {
        fun fromCode(code: Int): DacFilter = entries.firstOrNull { it.code == code } ?: NON_OS
    }
}

enum class DacWorkMode(val code: Int, val label: String) {
    CLASS_H(0, "Class-H"),
    CLASS_AB(1, "Class-AB");

    companion object {
        fun fromCode(code: Int): DacWorkMode = entries.firstOrNull { it.code == code } ?: CLASS_AB
    }
}

enum class OutputGainMode(val code: Int, val label: String) {
    LOW(0, "Low"),
    HIGH(1, "High");

    companion object {
        fun fromCode(code: Int): OutputGainMode = entries.firstOrNull { it.code == code } ?: LOW
    }
}

data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val bands: List<EqBand>,
    val isBuiltIn: Boolean = false
)

object DefaultEq {
    val FREQUENCIES = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    fun flatBands(): List<EqBand> = FREQUENCIES.map { EqBand(freqHz = it) }

    private fun fromGains(
        gains: List<Float>,
        overrides: Map<Int, EqBand> = emptyMap()
    ): List<EqBand> = FREQUENCIES.mapIndexed { i, f ->
        overrides[i] ?: EqBand(freqHz = f, gainDb = gains.getOrElse(i) { 0f })
    }

    val BUILT_IN_PRESETS: List<EqPreset> = listOf(
        EqPreset(
            id = "flat",
            name = "Flat",
            description = "すべて 0 dB",
            bands = flatBands(),
            isBuiltIn = true
        ),
        EqPreset(
            id = "bass",
            name = "Bass Boost",
            description = "低域を強調",
            bands = fromGains(
                List(10) { 0f },
                mapOf(0 to EqBand(freqHz = 80, q = 0.70f, gainDb = 6.0f, type = FilterType.LOW_SHELF))
            ),
            isBuiltIn = true
        ),
        EqPreset(
            id = "vocal",
            name = "Vocal",
            description = "中域を前に",
            bands = fromGains(listOf(-2f, -1f, 0f, 1f, 2f, 3f, 2.5f, 1f, 0f, -1f)),
            isBuiltIn = true
        ),
        EqPreset(
            id = "bright",
            name = "Bright",
            description = "高域を明るく",
            bands = fromGains(
                listOf(0f, 0f, 0f, 0f, 0f, 0f, 1f, 2f, 0f, 0f),
                mapOf(8 to EqBand(freqHz = 6000, q = 0.70f, gainDb = 4.0f, type = FilterType.HIGH_SHELF))
            ),
            isBuiltIn = true
        ),
        EqPreset(
            id = "vshape",
            name = "V-Shape",
            description = "ドンシャリ",
            bands = fromGains(listOf(5f, 4f, 2f, 0f, -2f, -2f, 0f, 2f, 4f, 4f)),
            isBuiltIn = true
        )
    )
}
