package com.slideindex.app.advancedhandles

import android.content.Context
import android.content.SharedPreferences
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureRule
import com.slideindex.app.gesture.GestureRuleCodec
import com.slideindex.app.gesture.GestureTriggerMode
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.gesture.TriggerHandle
import com.slideindex.app.overlay.PanelSide
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Configuração independente do módulo "Alças Avançadas".
 *
 * Quando habilitado, o módulo assume os lados em [activeSides] e suspende as alças clássicas
 * nesses lados (as regras clássicas são descartadas apenas no recorte de runtime passado ao
 * overlay; os dados das alças clássicas no DataStore não são alterados).
 */
data class AdvancedHandlesSettings(
    val enabled: Boolean = false,
    val activeSides: Set<PanelSide> = setOf(PanelSide.LEFT, PanelSide.RIGHT),
    /** Chaves "SIDE:triggerId" de gatilhos desativados (ação preservada). */
    val disabledTriggers: Set<String> = emptySet(),
    val rules: List<GestureRule> = emptyList(),
) {
    private fun key(side: PanelSide, trigger: GestureTriggerType): String =
        "${side.name}:${trigger.id}"

    fun isTriggerEnabled(side: PanelSide, trigger: GestureTriggerType): Boolean =
        key(side, trigger) !in disabledTriggers

    fun ruleFor(side: PanelSide, trigger: GestureTriggerType): GestureRule? =
        rules.firstOrNull {
            it.side == side && it.trigger == trigger && it.handleId == TriggerHandle.DEFAULT_ID
        }

    fun actionFor(side: PanelSide, trigger: GestureTriggerType): GestureAction =
        ruleFor(side, trigger)?.action ?: GestureAction.None

    fun triggerModeFor(side: PanelSide, trigger: GestureTriggerType): GestureTriggerMode =
        ruleFor(side, trigger)?.triggerMode ?: GestureTriggerMode.DEFAULT
}

/**
 * Store em memória + SharedPreferences próprio ("advanced_handles_settings"), separado das
 * alças clássicas. O processo do app e o host do overlay compartilham a mesma instância.
 */
object AdvancedHandlesStore {
    private const val PREFS_NAME = "advanced_handles_settings"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_ACTIVE_SIDES = "active_sides"
    private const val KEY_DISABLED_TRIGGERS = "disabled_triggers"
    private const val KEY_RULES = "rules"

    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(AdvancedHandlesSettings())
    val state: StateFlow<AdvancedHandlesSettings> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        _state.value = read(p)
    }

    private fun prefs(): SharedPreferences? = prefs

    private fun read(p: SharedPreferences): AdvancedHandlesSettings {
        val enabled = p.getBoolean(KEY_ENABLED, false)
        val sides = p.getStringSet(KEY_ACTIVE_SIDES, null)
            ?.mapNotNull { name -> runCatching { PanelSide.valueOf(name) }.getOrNull() }
            ?.toSet()
            ?: setOf(PanelSide.LEFT, PanelSide.RIGHT)
        val disabled = p.getStringSet(KEY_DISABLED_TRIGGERS, emptySet())?.toSet() ?: emptySet()
        val rules = GestureRuleCodec.decodeAll(
            p.getStringSet(KEY_RULES, emptySet())?.toSet() ?: emptySet(),
        )
        return AdvancedHandlesSettings(
            enabled = enabled,
            activeSides = sides,
            disabledTriggers = disabled,
            rules = rules,
        )
    }

    private fun persist(p: SharedPreferences, settings: AdvancedHandlesSettings) {
        p.edit()
            .putBoolean(KEY_ENABLED, settings.enabled)
            .putStringSet(KEY_ACTIVE_SIDES, settings.activeSides.map { it.name }.toSet())
            .putStringSet(KEY_DISABLED_TRIGGERS, settings.disabledTriggers.toSet())
            .putStringSet(
                KEY_RULES,
                settings.rules.map { GestureRuleCodec.encode(it) }.toSet(),
            )
            .apply()
        _state.value = settings
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        init(context)
        val p = prefs() ?: return
        persist(p, _state.value.copy(enabled = enabled))
    }

    fun setSideActive(context: Context, side: PanelSide, active: Boolean) {
        init(context)
        val p = prefs() ?: return
        val sides = if (active) _state.value.activeSides + side else _state.value.activeSides - side
        persist(p, _state.value.copy(activeSides = sides))
    }

    fun setTriggersEnabled(
        context: Context,
        side: PanelSide,
        triggers: Collection<GestureTriggerType>,
        enabled: Boolean,
    ) {
        init(context)
        val p = prefs() ?: return
        val disabled = _state.value.disabledTriggers.toMutableSet()
        triggers.forEach { trigger ->
            val key = "${side.name}:${trigger.id}"
            if (enabled) disabled.remove(key) else disabled.add(key)
        }
        persist(p, _state.value.copy(disabledTriggers = disabled))
    }

    fun setTriggerAction(
        context: Context,
        side: PanelSide,
        trigger: GestureTriggerType,
        action: GestureAction,
    ) {
        init(context)
        val p = prefs() ?: return
        val current = _state.value
        val existing = current.ruleFor(side, trigger)
        val mode = existing?.triggerMode ?: GestureTriggerMode.DEFAULT
        val others = current.rules.filterNot {
            it.side == side && it.trigger == trigger && it.handleId == TriggerHandle.DEFAULT_ID
        }
        val newRules = if (action is GestureAction.None) {
            others
        } else {
            others + GestureRule(
                id = GestureRule.slotId(side, trigger, TriggerHandle.DEFAULT_ID),
                side = side,
                trigger = trigger,
                action = action,
                priority = 0,
                enabled = true,
                triggerMode = mode,
                handleId = TriggerHandle.DEFAULT_ID,
            )
        }
        persist(p, current.copy(rules = newRules))
    }

    /** Copia ações/modos das alças clássicas para um lado do módulo avançado. */
    fun copyFromClassic(
        context: Context,
        side: PanelSide,
        classicActionFor: (PanelSide, GestureTriggerType) -> GestureAction,
        classicModeFor: (PanelSide, GestureTriggerType) -> GestureTriggerMode,
        triggers: List<GestureTriggerType>,
    ) {
        init(context)
        val p = prefs() ?: return
        val current = _state.value
        val others = current.rules.filterNot {
            it.side == side && it.handleId == TriggerHandle.DEFAULT_ID
        }
        val copied = triggers.mapNotNull { trigger ->
            val action = classicActionFor(side, trigger)
            if (action is GestureAction.None) return@mapNotNull null
            GestureRule(
                id = GestureRule.slotId(side, trigger, TriggerHandle.DEFAULT_ID),
                side = side,
                trigger = trigger,
                action = action,
                priority = 0,
                enabled = true,
                triggerMode = classicModeFor(side, trigger),
                handleId = TriggerHandle.DEFAULT_ID,
            )
        }
        persist(p, current.copy(rules = others + copied))
    }
}
