package com.blackpearl.eq.data

enum class MButtonGesture {
    SINGLE,
    DOUBLE,
    TRIPLE,
    LONG
}

enum class MButtonAction {
    PLAY_PAUSE,
    NEXT_TRACK,
    PREV_TRACK,
    TOGGLE_EQ,
    NEXT_PRESET,
    VOLUME_UP,
    VOLUME_DOWN,
    NONE;

    companion object {
        fun fromName(name: String?, fallback: MButtonAction): MButtonAction =
            entries.firstOrNull { it.name == name } ?: fallback
    }
}

data class MButtonConfig(
    val single: MButtonAction = MButtonAction.PLAY_PAUSE,
    val double: MButtonAction = MButtonAction.NEXT_TRACK,
    val triple: MButtonAction = MButtonAction.PREV_TRACK,
    val longPress: MButtonAction = MButtonAction.TOGGLE_EQ
) {
    fun actionFor(gesture: MButtonGesture): MButtonAction = when (gesture) {
        MButtonGesture.SINGLE -> single
        MButtonGesture.DOUBLE -> double
        MButtonGesture.TRIPLE -> triple
        MButtonGesture.LONG -> longPress
    }

    fun withAction(gesture: MButtonGesture, action: MButtonAction): MButtonConfig = when (gesture) {
        MButtonGesture.SINGLE -> copy(single = action)
        MButtonGesture.DOUBLE -> copy(double = action)
        MButtonGesture.TRIPLE -> copy(triple = action)
        MButtonGesture.LONG -> copy(longPress = action)
    }
}
