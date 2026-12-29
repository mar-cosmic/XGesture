package com.slideindex.app.physicalkey

import android.content.Context
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureActionType
import com.slideindex.app.launcher.QuickLauncherItemCodec
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class PhysicalKeyScreenState {
    SCREEN_OFF,
    LOCKED,
    UNLOCKED,
}

data class PhysicalKeyEntry(
    val gesture: PhysicalKeyGesture,
    val enabled: Boolean = true,
    /** Tela ativa e desbloqueada. Também é o fallback dos outros dois estados. */
    val action: GestureAction = GestureAction.None,
    /** Tela apagada. None = usa [action]. */
    val screenOffAction: GestureAction = GestureAction.None,
    /** Telefone bloqueado com a tela ligada. None = usa [action]. */
    val lockedAction: GestureAction = GestureAction.None,
) {
    /** Qualquer um dos três estados com ação efetiva conta como mapeado. */
    val hasAnyAction: Boolean
        get() = action !is GestureAction.None ||
            screenOffAction !is GestureAction.None ||
            lockedAction !is GestureAction.None

    /** Ação efetiva para o estado da tela no início do gesto. */
    fun actionForState(state: PhysicalKeyScreenState): GestureAction = when (state) {
        PhysicalKeyScreenState.SCREEN_OFF ->
            screenOffAction.takeIf { it !is GestureAction.None } ?: action
        PhysicalKeyScreenState.LOCKED ->
            lockedAction.takeIf { it !is GestureAction.None } ?: action
        PhysicalKeyScreenState.UNLOCKED -> action
    }

    /** Compatibilidade: tela ligada (bloqueada ou não) usa [action]. */
    fun actionFor(screenInteractive: Boolean): GestureAction =
        actionForState(
            if (screenInteractive) PhysicalKeyScreenState.UNLOCKED else PhysicalKeyScreenState.SCREEN_OFF,
        )
}

data class PhysicalKeySettings(
    val enabled: Boolean = false,
    val entries: Map<PhysicalKeyGesture, PhysicalKeyEntry> = defaultEntries(),
    val longPressTimeoutMs: Long = 500L,
    val doubleClickTimeoutMs: Long = 350L,
    val mediaPlaybackPrioritized: Boolean = true,
    val interceptNativeEvents: Boolean = false,
    val screenOffTriggerEnabled: Boolean = true,
    /** Exibe o pop-up de estado da ação (ex.: "Lanterna: ligada/desligada"). */
    val showActionPopup: Boolean = true,
) {
    companion object {
        fun defaultEntries(): Map<PhysicalKeyGesture, PhysicalKeyEntry> {
            return mapOf(
                PhysicalKeyGesture.POWER_SINGLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_SINGLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_LONG_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_LONG_PRESS,
                    enabled = true,
                    action = GestureAction.Flashlight(),
                ),
                PhysicalKeyGesture.POWER_DOUBLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_DOUBLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_UP_SINGLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_UP_SINGLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_UP_LONG_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_UP_LONG_PRESS,
                    enabled = true,
                    action = GestureAction.MediaNext,
                ),
                PhysicalKeyGesture.VOLUME_UP_DOUBLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_UP_DOUBLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_DOWN_SINGLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_DOWN_SINGLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_DOWN_LONG_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_DOWN_LONG_PRESS,
                    enabled = true,
                    action = GestureAction.Screenshot,
                ),
                PhysicalKeyGesture.VOLUME_DOWN_DOUBLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_DOWN_DOUBLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_BOTH_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_BOTH_PRESS,
                    enabled = true,
                    action = GestureAction.SearchPanel,
                ),
                PhysicalKeyGesture.VOLUME_BOTH_LONG_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_BOTH_LONG_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.VOLUME_BOTH_DOUBLE_PRESS to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.VOLUME_BOTH_DOUBLE_PRESS,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_UP_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_UP_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_UP_DOUBLE_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_UP_DOUBLE_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_DOWN_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_DOWN_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_DOWN_DOUBLE_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_DOWN_DOUBLE_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_BOTH_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_BOTH_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
                PhysicalKeyGesture.POWER_VOLUME_BOTH_DOUBLE_CHORD to PhysicalKeyEntry(
                    gesture = PhysicalKeyGesture.POWER_VOLUME_BOTH_DOUBLE_CHORD,
                    enabled = false,
                    action = GestureAction.None,
                ),
            )
        }
    }
}

@Singleton
class PhysicalKeySettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<PhysicalKeySettings> = _state.asStateFlow()

    /** 备份恢复后调用：prefs 被整份替换，内存单例必须重新读盘。 */
    fun reload() {
        _state.value = read()
    }

    fun setEnabled(enabled: Boolean) {
        if (_state.value.enabled == enabled) return
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _state.value = _state.value.copy(enabled = enabled)
    }

    fun setLongPressTimeoutMs(ms: Long) {
        val clamped = ms.coerceIn(200L, 2000L)
        if (_state.value.longPressTimeoutMs == clamped) return
        prefs.edit().putLong(KEY_LONG_PRESS_TIMEOUT, clamped).apply()
        _state.value = _state.value.copy(longPressTimeoutMs = clamped)
    }

    fun setDoubleClickTimeoutMs(ms: Long) {
        val clamped = ms.coerceIn(150L, 800L)
        if (_state.value.doubleClickTimeoutMs == clamped) return
        prefs.edit().putLong(KEY_DOUBLE_CLICK_TIMEOUT, clamped).apply()
        _state.value = _state.value.copy(doubleClickTimeoutMs = clamped)
    }

    fun setMediaPlaybackPrioritized(prioritized: Boolean) {
        if (_state.value.mediaPlaybackPrioritized == prioritized) return
        prefs.edit().putBoolean(KEY_MEDIA_PRIORITIZED, prioritized).apply()
        _state.value = _state.value.copy(mediaPlaybackPrioritized = prioritized)
    }

    fun setInterceptNativeEvents(intercept: Boolean) {
        if (_state.value.interceptNativeEvents == intercept) return
        prefs.edit().putBoolean(KEY_INTERCEPT_NATIVE, intercept).apply()
        _state.value = _state.value.copy(interceptNativeEvents = intercept)
    }

    fun setScreenOffTriggerEnabled(enabled: Boolean) {
        if (_state.value.screenOffTriggerEnabled == enabled) return
        prefs.edit().putBoolean(KEY_SCREEN_OFF_TRIGGER, enabled).apply()
        _state.value = _state.value.copy(screenOffTriggerEnabled = enabled)
    }

    fun setShowActionPopup(enabled: Boolean) {
        if (_state.value.showActionPopup == enabled) return
        prefs.edit().putBoolean(KEY_SHOW_ACTION_POPUP, enabled).apply()
        _state.value = _state.value.copy(showActionPopup = enabled)
    }

    fun updateEntry(
        gesture: PhysicalKeyGesture,
        enabled: Boolean,
        action: GestureAction,
        /** true = escreve em [screenOffAction], false = tela ativa ([action]). */
        screenOff: Boolean = false,
        /** true (com screenOff=false) = escreve em [lockedAction]. */
        locked: Boolean = false,
    ) {
        val currentEntries = _state.value.entries.toMutableMap()
        val existing = currentEntries[gesture]
            ?: PhysicalKeyEntry(gesture = gesture, enabled = false)
        val updated = when {
            screenOff -> existing.copy(screenOffAction = action)
            locked -> existing.copy(lockedAction = action)
            else -> existing.copy(action = action)
        }.let { entry ->
            // 只要有任一侧配了动作就算"启用"，否则停用（与历史语义一致）。
            entry.copy(enabled = entry.hasAnyAction)
        }
        saveEntry(gesture, updated)
    }

    // —— Menu de contexto: operações em lote sobre um gesto ——

    private var copiedEntry: PhysicalKeyEntry? = null

    fun clearEntry(gesture: PhysicalKeyGesture) {
        saveEntry(
            gesture,
            PhysicalKeyEntry(
                gesture = gesture,
                enabled = false,
                action = GestureAction.None,
                screenOffAction = GestureAction.None,
                lockedAction = GestureAction.None,
            ),
        )
    }

    fun copyEntry(gesture: PhysicalKeyGesture): Boolean {
        copiedEntry = _state.value.entries[gesture] ?: return false
        return true
    }

    fun pasteEntry(gesture: PhysicalKeyGesture): Boolean {
        val source = copiedEntry ?: return false
        val pasted = source.copy(gesture = gesture)
            .let { it.copy(enabled = it.hasAnyAction) }
        saveEntry(gesture, pasted)
        return true
    }

    fun hasCopiedEntry(): Boolean = copiedEntry != null

    fun restoreDefaultEntry(gesture: PhysicalKeyGesture): Boolean {
        val default = PhysicalKeySettings.defaultEntries()[gesture] ?: return false
        saveEntry(gesture, default)
        return true
    }

    fun setEntryEnabled(gesture: PhysicalKeyGesture, enabled: Boolean) {
        val existing = _state.value.entries[gesture] ?: return
        if (!existing.hasAnyAction && enabled) return
        saveEntry(gesture, existing.copy(enabled = enabled))
    }

    /** Copia a ação da tela ativa para os estados bloqueado e tela apagada. */
    fun copyActiveToOtherStates(gesture: PhysicalKeyGesture) {
        val existing = _state.value.entries[gesture] ?: return
        saveEntry(
            gesture,
            existing.copy(
                lockedAction = existing.action,
                screenOffAction = existing.action,
                enabled = existing.hasAnyAction,
            ),
        )
    }

    private fun saveEntry(gesture: PhysicalKeyGesture, entry: PhysicalKeyEntry) {
        val currentEntries = _state.value.entries.toMutableMap()
        currentEntries[gesture] = entry
        val serialized = serialize(currentEntries)
        prefs.edit().putString(KEY_ENTRIES, serialized).apply()
        _state.value = _state.value.copy(entries = currentEntries)
    }

    private fun read(): PhysicalKeySettings {
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val longPressTimeout = prefs.getLong(KEY_LONG_PRESS_TIMEOUT, 500L)
        val doubleClickTimeout = prefs.getLong(KEY_DOUBLE_CLICK_TIMEOUT, 350L)
        val mediaPrioritized = prefs.getBoolean(KEY_MEDIA_PRIORITIZED, true)
        val interceptNative = prefs.getBoolean(KEY_INTERCEPT_NATIVE, false)
        val screenOffTrigger = prefs.getBoolean(KEY_SCREEN_OFF_TRIGGER, true)
        val showActionPopup = prefs.getBoolean(KEY_SHOW_ACTION_POPUP, true)
        val entriesRaw = prefs.getString(KEY_ENTRIES, null)
        val entries = if (entriesRaw.isNullOrBlank()) {
            PhysicalKeySettings.defaultEntries()
        } else {
            mergeDefaults(parse(entriesRaw))
        }

        return PhysicalKeySettings(
            enabled = enabled,
            entries = entries,
            longPressTimeoutMs = longPressTimeout,
            doubleClickTimeoutMs = doubleClickTimeout,
            mediaPlaybackPrioritized = mediaPrioritized,
            interceptNativeEvents = interceptNative,
            screenOffTriggerEnabled = screenOffTrigger,
            showActionPopup = showActionPopup,
        )
    }

    private fun mergeDefaults(parsed: Map<PhysicalKeyGesture, PhysicalKeyEntry>): Map<PhysicalKeyGesture, PhysicalKeyEntry> {
        val result = PhysicalKeySettings.defaultEntries().toMutableMap()
        result.putAll(parsed)
        return result
    }

    private fun serialize(entries: Map<PhysicalKeyGesture, PhysicalKeyEntry>): String {
        val array = JSONArray()
        for ((_, entry) in entries) {
            val obj = JSONObject()
            obj.put("gesture", entry.gesture.name)
            obj.put("enabled", entry.enabled)
            obj.put("action", encodeAction(entry.action))
            if (entry.screenOffAction !is GestureAction.None) {
                obj.put("screenOffAction", encodeAction(entry.screenOffAction))
            }
            if (entry.lockedAction !is GestureAction.None) {
                obj.put("lockedAction", encodeAction(entry.lockedAction))
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parse(raw: String): Map<PhysicalKeyGesture, PhysicalKeyEntry> = runCatching {
        val array = JSONArray(raw)
        val map = mutableMapOf<PhysicalKeyGesture, PhysicalKeyEntry>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val gestureName = obj.optString("gesture")
            val gesture = runCatching { PhysicalKeyGesture.valueOf(gestureName) }.getOrNull() ?: continue
            val action = decodeAction(obj.optString("action").ifBlank { null }) ?: GestureAction.None
            val screenOffAction = decodeAction(
                obj.optString("screenOffAction").ifBlank { null },
            ) ?: GestureAction.None
            val lockedAction = decodeAction(
                obj.optString("lockedAction").ifBlank { null },
            ) ?: GestureAction.None
            val enabled = action !is GestureAction.None ||
                screenOffAction !is GestureAction.None ||
                lockedAction !is GestureAction.None
            map[gesture] = PhysicalKeyEntry(
                gesture = gesture,
                enabled = enabled,
                action = action,
                screenOffAction = screenOffAction,
                lockedAction = lockedAction,
            )
        }
        map
    }.getOrDefault(emptyMap())

    private fun encodeAction(action: GestureAction): String {
        val extra = QuickLauncherItemCodec.encodeActionBody(action)
        return if (extra.isNullOrEmpty()) {
            action.type.id.toString()
        } else {
            "${action.type.id}:$extra"
        }
    }

    private fun decodeAction(raw: String?): GestureAction? {
        if (raw.isNullOrBlank()) return null
        val separator = raw.indexOf(':')
        if (separator < 0) {
            // 空 payload 的动作只写类型 id（如 TaskSwitcher → "3"）。
            // 必须走 GestureAction.from：旧的手写映射只覆盖 12 种历史动作，其余类型
            // 会被静默解成 None —— 等于把用户配置丢了（重启后条目变"无动作"）。
            return GestureAction.from(GestureActionType.fromId(raw.toIntOrNull() ?: 0), "")
        }
        val type = GestureActionType.fromId(raw.substring(0, separator).toIntOrNull() ?: 0)
        return QuickLauncherItemCodec.decodeActionBody(type, raw.substring(separator + 1))
            ?: GestureAction.None
    }

    companion object {
        internal const val PREFS_NAME = "physical_key_gesture_settings"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_ENTRIES = "entries"
        private const val KEY_LONG_PRESS_TIMEOUT = "long_press_timeout"
        private const val KEY_DOUBLE_CLICK_TIMEOUT = "double_click_timeout"
        private const val KEY_MEDIA_PRIORITIZED = "media_prioritized"
        private const val KEY_INTERCEPT_NATIVE = "intercept_native"
        private const val KEY_SCREEN_OFF_TRIGGER = "screen_off_trigger"
        private const val KEY_SHOW_ACTION_POPUP = "show_action_popup"
    }
}
