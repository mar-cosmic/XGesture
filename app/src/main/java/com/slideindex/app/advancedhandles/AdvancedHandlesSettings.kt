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
import org.json.JSONArray
import org.json.JSONObject

/**
 * Um conjunto de alças avançadas: mesmo modelo de um conjunto clássico (lado, geometria,
 * ações por gatilho), mas com controle individual de quais gatilhos ficam ativos.
 */
data class AdvancedHandleSet(
    val id: String,
    val side: PanelSide,
    val title: String,
    val topFraction: Float = defaultTopFraction(side, 0),
    val heightFraction: Float = defaultHeightFraction(side, 0),
    val enabled: Boolean = true,
    val rules: List<GestureRule> = emptyList(),
    /** IDs de [GestureTriggerType] desativados neste conjunto (ações preservadas). */
    val disabledTriggers: Set<Int> = emptySet(),
) {
    fun isTriggerEnabled(trigger: GestureTriggerType): Boolean = trigger.id !in disabledTriggers

    fun ruleFor(trigger: GestureTriggerType): GestureRule? =
        rules.firstOrNull {
            it.side == side && it.trigger == trigger && it.handleId == id
        }

    fun actionFor(trigger: GestureTriggerType): GestureAction =
        ruleFor(trigger)?.action ?: GestureAction.None

    fun triggerModeFor(trigger: GestureTriggerType): GestureTriggerMode =
        ruleFor(trigger)?.triggerMode ?: GestureTriggerMode.DEFAULT

    val configuredActionCount: Int
        get() = rules.count { it.action !is GestureAction.None }

    val activeTriggerCount: Int
        get() = com.slideindex.app.settings.sideGestureSlotTriggersForConfig()
            .count { it.id !in disabledTriggers }

    companion object {
        fun defaultTopFraction(side: PanelSide, indexOnSide: Int): Float = when (side) {
            PanelSide.LEFT, PanelSide.RIGHT -> (0.30f + 0.24f * indexOnSide).coerceAtMost(0.55f)
            PanelSide.BOTTOM, PanelSide.TOP ->
                if (indexOnSide == 0) 0.05f else (0.05f + 0.48f * indexOnSide).coerceAtMost(0.53f)
        }

        fun defaultHeightFraction(side: PanelSide, indexOnSide: Int): Float = when (side) {
            PanelSide.LEFT, PanelSide.RIGHT -> 0.38f
            PanelSide.BOTTOM, PanelSide.TOP -> if (indexOnSide == 0) 0.90f else 0.42f
        }
    }
}

data class AdvancedHandlesSettings(
    val sets: List<AdvancedHandleSet> = emptyList(),
)

/**
 * Store próprio ("advanced_handles_settings"), separado do DataStore das alças clássicas.
 */
object AdvancedHandlesStore {
    private const val PREFS_NAME = "advanced_handles_settings_v2"
    private const val KEY_SETS = "sets_json"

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

    private fun read(p: SharedPreferences): AdvancedHandlesSettings {
        val raw = p.getString(KEY_SETS, null)
        if (raw.isNullOrBlank()) return AdvancedHandlesSettings()
        return runCatching {
            val array = JSONArray(raw)
            val sets = ArrayList<AdvancedHandleSet>(array.length())
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val side = runCatching { PanelSide.valueOf(o.optString("side")) }.getOrNull() ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = o.optString("title", id)
                val enabled = o.optBoolean("enabled", true)
                val top = o.optDouble("top", AdvancedHandleSet.defaultTopFraction(side, 0).toDouble()).toFloat()
                val height = o.optDouble("height", AdvancedHandleSet.defaultHeightFraction(side, 0).toDouble()).toFloat()
                val disabled = mutableSetOf<Int>()
                o.optJSONArray("disabled")?.let { arr ->
                    for (j in 0 until arr.length()) disabled.add(arr.optInt(j))
                }
                val rules = mutableListOf<GestureRule>()
                o.optJSONArray("rules")?.let { arr ->
                    for (j in 0 until arr.length()) {
                        val enc = arr.optString(j)
                        GestureRuleCodec.decode(enc)?.let { rule ->
                            rules.add(rule.copy(handleId = id, side = side))
                        }
                    }
                }
                sets.add(
                    AdvancedHandleSet(
                        id = id,
                        side = side,
                        title = title,
                        topFraction = top,
                        heightFraction = height,
                        enabled = enabled,
                        rules = rules,
                        disabledTriggers = disabled,
                    ),
                )
            }
            AdvancedHandlesSettings(sets = sets)
        }.getOrDefault(AdvancedHandlesSettings())
    }

    private fun persist(p: SharedPreferences, settings: AdvancedHandlesSettings) {
        val array = JSONArray()
        settings.sets.forEach { set ->
            val o = JSONObject()
            o.put("id", set.id)
            o.put("side", set.side.name)
            o.put("title", set.title)
            o.put("enabled", set.enabled)
            o.put("top", set.topFraction.toDouble())
            o.put("height", set.heightFraction.toDouble())
            val disabled = JSONArray()
            set.disabledTriggers.forEach { disabled.put(it) }
            o.put("disabled", disabled)
            val rules = JSONArray()
            set.rules.forEach { rules.put(GestureRuleCodec.encode(it)) }
            o.put("rules", rules)
            array.put(o)
        }
        p.edit().putString(KEY_SETS, array.toString()).apply()
        _state.value = settings
    }

    fun addSet(context: Context, side: PanelSide, title: String): AdvancedHandleSet? {
        init(context)
        val p = prefs ?: return null
        val current = _state.value
        val indexOnSide = current.sets.count { it.side == side }
        val id = TriggerHandle.newId()
        val defaultRules = com.slideindex.app.gesture.SideGestureDefaults.rulesFor(side).map { rule ->
            rule.copy(
                id = GestureRule.slotId(side, rule.trigger, id),
                handleId = id,
            )
        }
        val newSet = AdvancedHandleSet(
            id = id,
            side = side,
            title = title,
            topFraction = AdvancedHandleSet.defaultTopFraction(side, indexOnSide),
            heightFraction = AdvancedHandleSet.defaultHeightFraction(side, indexOnSide),
            enabled = true,
            rules = defaultRules,
            disabledTriggers = emptySet(),
        )
        persist(p, current.copy(sets = current.sets + newSet))
        return newSet
    }

    fun removeSet(context: Context, setId: String) {
        init(context)
        val p = prefs ?: return
        val current = _state.value
        persist(p, current.copy(sets = current.sets.filterNot { it.id == setId }))
    }

    fun setSetEnabled(context: Context, setId: String, enabled: Boolean) {
        updateSet(context, setId) { it.copy(enabled = enabled) }
    }

    fun setTopFraction(context: Context, setId: String, topFraction: Float) {
        updateSet(context, setId) { it.copy(topFraction = topFraction.coerceIn(0f, 0.85f)) }
    }

    fun setHeightFraction(context: Context, setId: String, heightFraction: Float) {
        updateSet(context, setId) { it.copy(heightFraction = heightFraction.coerceIn(0.10f, 0.80f)) }
    }

    fun setTriggerEnabled(
        context: Context,
        setId: String,
        trigger: GestureTriggerType,
        enabled: Boolean,
    ) {
        updateSet(context, setId) { set ->
            val disabled = set.disabledTriggers.toMutableSet()
            if (enabled) disabled.remove(trigger.id) else disabled.add(trigger.id)
            set.copy(disabledTriggers = disabled)
        }
    }

    fun setTriggerAction(
        context: Context,
        setId: String,
        trigger: GestureTriggerType,
        action: GestureAction,
    ) {
        updateSet(context, setId) { set ->
            val existing = set.ruleFor(trigger)
            val mode = existing?.triggerMode ?: GestureTriggerMode.DEFAULT
            val others = set.rules.filterNot { it.trigger == trigger }
            val newRules = if (action is GestureAction.None) {
                others
            } else {
                others + GestureRule(
                    id = GestureRule.slotId(set.side, trigger, set.id),
                    side = set.side,
                    trigger = trigger,
                    action = action,
                    priority = 0,
                    enabled = true,
                    triggerMode = mode,
                    handleId = set.id,
                )
            }
            set.copy(rules = newRules)
        }
    }

    fun copyFromClassic(
        context: Context,
        setId: String,
        classicActionFor: (PanelSide, GestureTriggerType) -> GestureAction,
        classicModeFor: (PanelSide, GestureTriggerType) -> GestureTriggerMode,
        triggers: List<GestureTriggerType>,
    ) {
        updateSet(context, setId) { set ->
            val copied = triggers.mapNotNull { trigger ->
                val action = classicActionFor(set.side, trigger)
                if (action is GestureAction.None) return@mapNotNull null
                GestureRule(
                    id = GestureRule.slotId(set.side, trigger, set.id),
                    side = set.side,
                    trigger = trigger,
                    action = action,
                    priority = 0,
                    enabled = true,
                    triggerMode = classicModeFor(set.side, trigger),
                    handleId = set.id,
                )
            }
            set.copy(rules = copied)
        }
    }

    private fun updateSet(
        context: Context,
        setId: String,
        transform: (AdvancedHandleSet) -> AdvancedHandleSet,
    ) {
        init(context)
        val p = prefs ?: return
        val current = _state.value
        val updated = current.sets.map { if (it.id == setId) transform(it) else it }
        persist(p, current.copy(sets = updated))
    }
}
