package com.slideindex.app.physicalkey

/**
 * 物理实体按键手势。
 *
 * 注意：新增条目必须追加在末尾（ordinal 会通过 AIDL 传给 Shizuku/Root 服务进程）。
 */
enum class PhysicalKeyGesture {
    POWER_LONG_PRESS,
    POWER_DOUBLE_PRESS,
    VOLUME_UP_LONG_PRESS,
    VOLUME_UP_DOUBLE_PRESS,
    VOLUME_DOWN_LONG_PRESS,
    VOLUME_DOWN_DOUBLE_PRESS,
    VOLUME_BOTH_PRESS,
    POWER_SINGLE_PRESS,
    VOLUME_UP_SINGLE_PRESS,
    VOLUME_DOWN_SINGLE_PRESS,

    // Combinações novas (mantidas no fim para preservar os ordinals antigos).
    VOLUME_BOTH_LONG_PRESS,
    VOLUME_BOTH_DOUBLE_PRESS,
    POWER_VOLUME_UP_CHORD,
    POWER_VOLUME_UP_DOUBLE_CHORD,
    POWER_VOLUME_DOWN_CHORD,
    POWER_VOLUME_DOWN_DOUBLE_CHORD,
    POWER_VOLUME_BOTH_CHORD,
    POWER_VOLUME_BOTH_DOUBLE_CHORD,
    ;

    /** True para gestos que exigem duas ou três teclas simultâneas. */
    val isChord: Boolean
        get() = when (this) {
            VOLUME_BOTH_PRESS,
            VOLUME_BOTH_LONG_PRESS,
            VOLUME_BOTH_DOUBLE_PRESS,
            POWER_VOLUME_UP_CHORD,
            POWER_VOLUME_UP_DOUBLE_CHORD,
            POWER_VOLUME_DOWN_CHORD,
            POWER_VOLUME_DOWN_DOUBLE_CHORD,
            POWER_VOLUME_BOTH_CHORD,
            POWER_VOLUME_BOTH_DOUBLE_CHORD,
            -> true
            else -> false
        }

    companion object {
        private val VALUES = entries.toTypedArray()

        fun fromOrdinal(ordinal: Int): PhysicalKeyGesture? =
            VALUES.getOrNull(ordinal)
    }
}
