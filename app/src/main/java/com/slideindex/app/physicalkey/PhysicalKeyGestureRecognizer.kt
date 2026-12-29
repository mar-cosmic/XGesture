package com.slideindex.app.physicalkey

/**
 * 驱动级物理实体按键手势状态机识别器。
 *
 * 负责接收 Linux evdev 的原始按键事件，识别单键单击/双击/长按，以及多键组合：
 * - 音量 + 与音量 − 同时按（VOLUME_BOTH_*）
 * - 电源 + 音量 +、电源 + 音量 −、电源 + 音量 + + 音量 −（POWER_VOLUME_*）
 *
 * [extendedChordsEnabled] 为 false 时保持旧行为（音量双键在第二键按下时立即触发）。
 * 为 true 时组合手势在松手时触发，从而能区分「按住不放」（长按组合）与「连按两次」（双击组合）。
 * 纯逻辑实现，与 Android UI / Binder 解耦，支持 100% 确定性单测。
 */
class PhysicalKeyGestureRecognizer(
    var longPressTimeoutMs: Long = DEFAULT_LONG_PRESS_TIMEOUT_MS,
    var doubleClickTimeoutMs: Long = DEFAULT_DOUBLE_CLICK_TIMEOUT_MS,
    var chordWindowMs: Long = DEFAULT_CHORD_WINDOW_MS,
    var doublePressKeyCodes: Set<Int> = emptySet(),
    var singlePressKeyCodes: Set<Int> = emptySet(),
    /** 开启电源+音量组合、组合长按、组合双击（协调器在有新组合手势映射时打开）。 */
    var extendedChordsEnabled: Boolean = false,
    /** 组合单击是否要等双击窗口再触发（有组合双击手势映射时打开）。 */
    var chordDoublePressEnabled: Boolean = false,
) {
    companion object {
        const val KEY_VOLUMEDOWN = 114
        const val KEY_VOLUMEUP = 115
        const val KEY_POWER = 116

        const val DEFAULT_LONG_PRESS_TIMEOUT_MS = 500L
        const val DEFAULT_DOUBLE_CLICK_TIMEOUT_MS = 350L
        const val DEFAULT_CHORD_WINDOW_MS = 150L

        private const val MASK_VOLUME_DOWN = 1
        private const val MASK_VOLUME_UP = 2
        private const val MASK_POWER = 4
        private const val MASK_VOLUME_BOTH = MASK_VOLUME_DOWN or MASK_VOLUME_UP
        private const val MASK_POWER_VOLUME_UP = MASK_POWER or MASK_VOLUME_UP
        private const val MASK_POWER_VOLUME_DOWN = MASK_POWER or MASK_VOLUME_DOWN
        private const val MASK_POWER_VOLUME_BOTH = MASK_POWER or MASK_VOLUME_BOTH
    }

    private class KeyState {
        var isDown: Boolean = false
        var downTimeMs: Long = 0L
        var longPressFired: Boolean = false
        var lastClickTimeMs: Long = 0L
        var inChord: Boolean = false
    }

    private class ActiveChord(
        var mask: Int,
        val keyCodes: MutableSet<Int>,
        var formedAtMs: Long,
        var longFired: Boolean = false,
    )

    private class PendingChord(
        val mask: Int,
        val releaseTimeMs: Long,
    )

    private val keyStates = mutableMapOf<Int, KeyState>()
    private var activeChord: ActiveChord? = null
    private var pendingChord: PendingChord? = null

    private fun getOrCreateState(keyCode: Int): KeyState =
        keyStates.getOrPut(keyCode) { KeyState() }

    private fun keyMask(keyCode: Int): Int = when (keyCode) {
        KEY_VOLUMEDOWN -> MASK_VOLUME_DOWN
        KEY_VOLUMEUP -> MASK_VOLUME_UP
        KEY_POWER -> MASK_POWER
        else -> 0
    }

    private fun baseChordGesture(mask: Int): PhysicalKeyGesture? = when (mask) {
        MASK_VOLUME_BOTH -> PhysicalKeyGesture.VOLUME_BOTH_PRESS
        MASK_POWER_VOLUME_UP -> PhysicalKeyGesture.POWER_VOLUME_UP_CHORD
        MASK_POWER_VOLUME_DOWN -> PhysicalKeyGesture.POWER_VOLUME_DOWN_CHORD
        MASK_POWER_VOLUME_BOTH -> PhysicalKeyGesture.POWER_VOLUME_BOTH_CHORD
        else -> null
    }

    private fun longChordGesture(mask: Int): PhysicalKeyGesture? = when (mask) {
        MASK_VOLUME_BOTH -> PhysicalKeyGesture.VOLUME_BOTH_LONG_PRESS
        else -> null
    }

    private fun doubleChordGesture(mask: Int): PhysicalKeyGesture? = when (mask) {
        MASK_VOLUME_BOTH -> PhysicalKeyGesture.VOLUME_BOTH_DOUBLE_PRESS
        MASK_POWER_VOLUME_UP -> PhysicalKeyGesture.POWER_VOLUME_UP_DOUBLE_CHORD
        MASK_POWER_VOLUME_DOWN -> PhysicalKeyGesture.POWER_VOLUME_DOWN_DOUBLE_CHORD
        MASK_POWER_VOLUME_BOTH -> PhysicalKeyGesture.POWER_VOLUME_BOTH_DOUBLE_CHORD
        else -> null
    }

    fun reset() {
        keyStates.clear()
        activeChord = null
        pendingChord = null
    }

    /**
     * 处理一次按键状态改变。
     *
     * @param keyCode Linux KEY_* 键码（如 114=音量减, 115=音量加, 116=电源键）
     * @param isDown true 为按下（value=1），false 为松开（value=0）；value=2（系统连击）可忽略或视为按住
     * @param nowMs 单调时钟时间戳
     * @return 识别到的手势列表（一般为 0 或 1 个）
     */
    fun onKeyEvent(keyCode: Int, isDown: Boolean, nowMs: Long): List<PhysicalKeyGesture> {
        val state = getOrCreateState(keyCode)
        val recognized = mutableListOf<PhysicalKeyGesture>()

        if (isDown) {
            if (state.isDown) {
                // 重复按下信号（如系统的 repeat 帧），保持按下状态，驱动长按检测
                val tickResults = onTick(nowMs)
                recognized.addAll(tickResults)
                return recognized
            }

            state.isDown = true
            state.downTimeMs = nowMs
            state.longPressFired = false
            state.inChord = false

            if (extendedChordsEnabled) {
                formExtendedChordIfNeeded(keyCode, nowMs)
            } else if (keyCode == KEY_VOLUMEUP || keyCode == KEY_VOLUMEDOWN) {
                // 旧行为：仅支持音量双键并击（Vol+ 与 Vol-），第二键按下即触发
                val otherCode = if (keyCode == KEY_VOLUMEUP) KEY_VOLUMEDOWN else KEY_VOLUMEUP
                val otherState = keyStates[otherCode]
                if (otherState != null && otherState.isDown && !otherState.inChord && !otherState.longPressFired) {
                    val timeDiff = kotlin.math.abs(nowMs - otherState.downTimeMs)
                    if (timeDiff <= chordWindowMs) {
                        state.inChord = true
                        otherState.inChord = true
                        state.longPressFired = true
                        otherState.longPressFired = true
                        state.lastClickTimeMs = 0L
                        otherState.lastClickTimeMs = 0L
                        recognized.add(PhysicalKeyGesture.VOLUME_BOTH_PRESS)
                    }
                }
            }
        } else {
            // 松开按键
            state.isDown = false

            if (extendedChordsEnabled && activeChord?.keyCodes?.contains(keyCode) == true) {
                finishExtendedChord(keyCode, nowMs, recognized)
                return recognized
            }

            if (state.inChord) {
                state.inChord = false
                return recognized
            }

            if (state.longPressFired) {
                state.longPressFired = false
                return recognized
            }

            // 短按松开：判定是否构成双击或单击
            if (keyCode in doublePressKeyCodes) {
                if (state.lastClickTimeMs > 0L && (nowMs - state.lastClickTimeMs <= doubleClickTimeoutMs)) {
                    state.lastClickTimeMs = 0L
                    when (keyCode) {
                        KEY_POWER -> recognized.add(PhysicalKeyGesture.POWER_DOUBLE_PRESS)
                        KEY_VOLUMEUP -> recognized.add(PhysicalKeyGesture.VOLUME_UP_DOUBLE_PRESS)
                        KEY_VOLUMEDOWN -> recognized.add(PhysicalKeyGesture.VOLUME_DOWN_DOUBLE_PRESS)
                    }
                } else {
                    state.lastClickTimeMs = nowMs
                }
            } else {
                state.lastClickTimeMs = 0L
                if (keyCode in singlePressKeyCodes) {
                    when (keyCode) {
                        KEY_POWER -> recognized.add(PhysicalKeyGesture.POWER_SINGLE_PRESS)
                        KEY_VOLUMEUP -> recognized.add(PhysicalKeyGesture.VOLUME_UP_SINGLE_PRESS)
                        KEY_VOLUMEDOWN -> recognized.add(PhysicalKeyGesture.VOLUME_DOWN_SINGLE_PRESS)
                    }
                }
            }
        }

        return recognized
    }

    /**
     * 尝试把当前按下的键组合成 2 键/3 键和弦。只在扩展模式下调用。
     * 第二键在 chordWindowMs 内按下形成 2 键组合；第三键也在窗口内按下则升级为 3 键组合。
     */
    private fun formExtendedChordIfNeeded(newKey: Int, nowMs: Long) {
        if (keyMask(newKey) == 0) return
        val active = activeChord
        val candidates = mutableListOf<Int>()
        for ((kc, st) in keyStates) {
            if (keyMask(kc) == 0) continue
            if (!st.isDown && kc != newKey) continue
            val inActive = active?.keyCodes?.contains(kc) == true
            if (!inActive) {
                if (st.longPressFired) continue
                if (nowMs - st.downTimeMs > chordWindowMs) continue
            }
            candidates.add(kc)
        }
        if (candidates.size < 2 || !candidates.contains(newKey)) return
        val mask = candidates.fold(0) { acc, kc -> acc or keyMask(kc) }
        if (baseChordGesture(mask) == null) return

        val earliest = candidates.minOf { keyStates[it]?.downTimeMs ?: nowMs }
        val latest = candidates.maxOf { keyStates[it]?.downTimeMs ?: nowMs }
        if (latest - earliest > chordWindowMs) return

        if (active != null) {
            if (active.keyCodes.contains(newKey)) return
            active.keyCodes.addAll(candidates)
            active.mask = mask
            active.formedAtMs = nowMs
            active.longFired = false
        } else {
            activeChord = ActiveChord(mask, candidates.toMutableSet(), nowMs)
        }
        for (kc in candidates) {
            val st = keyStates[kc] ?: continue
            st.inChord = true
            st.longPressFired = true
            st.lastClickTimeMs = 0L
        }
    }

    /**
     * 组合里任意一键先松开即结束组合：松手时触发单击/双击组合；长按组合由 onTick 触发。
     */
    private fun finishExtendedChord(
        releasedKey: Int,
        nowMs: Long,
        recognized: MutableList<PhysicalKeyGesture>,
    ) {
        val chord = activeChord ?: return
        activeChord = null
        for (kc in chord.keyCodes) {
            val st = keyStates[kc] ?: continue
            st.inChord = false
            if (kc != releasedKey) st.longPressFired = true
        }
        if (chord.longFired) return
        val base = baseChordGesture(chord.mask) ?: return
        if (chordDoublePressEnabled) {
            val pending = pendingChord
            pendingChord = null
            if (pending != null && pending.mask == chord.mask &&
                nowMs - pending.releaseTimeMs <= doubleClickTimeoutMs
            ) {
                doubleChordGesture(chord.mask)?.let { recognized.add(it) }
            } else {
                if (pending != null) {
                    baseChordGesture(pending.mask)?.let { recognized.add(it) }
                }
                pendingChord = PendingChord(chord.mask, nowMs)
            }
        } else {
            recognized.add(base)
        }
    }

    /**
     * 定时心跳轮询（在没有新按键事件时驱动长按超时与双击消歧单击判定）。
     */
    fun onTick(nowMs: Long): List<PhysicalKeyGesture> {
        val recognized = mutableListOf<PhysicalKeyGesture>()

        if (extendedChordsEnabled) {
            activeChord?.let { chord ->
                val longGesture = longChordGesture(chord.mask)
                if (longGesture != null && !chord.longFired &&
                    nowMs - chord.formedAtMs >= longPressTimeoutMs
                ) {
                    chord.longFired = true
                    recognized.add(longGesture)
                }
            }
            pendingChord?.let { pending ->
                if (nowMs - pending.releaseTimeMs > doubleClickTimeoutMs) {
                    pendingChord = null
                    baseChordGesture(pending.mask)?.let { recognized.add(it) }
                }
            }
        }

        for ((keyCode, state) in keyStates) {
            if (state.isDown && !state.longPressFired && !state.inChord) {
                if (nowMs - state.downTimeMs >= longPressTimeoutMs) {
                    state.longPressFired = true
                    state.lastClickTimeMs = 0L
                    when (keyCode) {
                        KEY_POWER -> recognized.add(PhysicalKeyGesture.POWER_LONG_PRESS)
                        KEY_VOLUMEUP -> recognized.add(PhysicalKeyGesture.VOLUME_UP_LONG_PRESS)
                        KEY_VOLUMEDOWN -> recognized.add(PhysicalKeyGesture.VOLUME_DOWN_LONG_PRESS)
                    }
                }
            } else if (!state.isDown && state.lastClickTimeMs > 0L) {
                // 双击消歧窗口结束判定
                if (nowMs - state.lastClickTimeMs > doubleClickTimeoutMs) {
                    state.lastClickTimeMs = 0L
                    if (keyCode in singlePressKeyCodes) {
                        when (keyCode) {
                            KEY_POWER -> recognized.add(PhysicalKeyGesture.POWER_SINGLE_PRESS)
                            KEY_VOLUMEUP -> recognized.add(PhysicalKeyGesture.VOLUME_UP_SINGLE_PRESS)
                            KEY_VOLUMEDOWN -> recognized.add(PhysicalKeyGesture.VOLUME_DOWN_SINGLE_PRESS)
                        }
                    }
                }
            }
        }

        return recognized
    }
}
