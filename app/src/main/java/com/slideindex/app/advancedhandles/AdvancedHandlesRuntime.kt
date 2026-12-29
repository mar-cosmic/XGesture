package com.slideindex.app.advancedhandles

import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureRule
import com.slideindex.app.gesture.GestureTriggerMode
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.gesture.TriggerDesignPreset
import com.slideindex.app.gesture.TriggerDesignPresets
import com.slideindex.app.gesture.TriggerHandle
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.settings.AppSettings
import com.slideindex.app.settings.sideGestureSlotTriggersForConfig

/**
 * Aplica os conjuntos de Alças Avançadas somente ao snapshot de runtime do overlay.
 *
 * - Um conjunto só vale para o seu lado; o lado que tem ao menos um conjunto ativo é
 *   "assumido" e todas as regras/handles clássicos daquele lado ficam suspensos.
 * - Para cada gatilho do conjunto é gerada uma regra explícita (ação None quando o gatilho
 *   está desativado ou sem ação), bloqueando o fallback de padrões (setas ←/→ = Voltar).
 * - Vários conjuntos no mesmo lado coexistem como handles distintos (id do conjunto).
 * - Dados clássicos no DataStore não são alterados.
 */
fun AppSettings.withAdvancedHandles(advanced: AdvancedHandlesSettings): AppSettings {
    val activeSets = advanced.sets.filter { it.enabled }
    if (activeSets.isEmpty()) return this
    val activeSides = activeSets.map { it.side }.toSet()
    val triggers = sideGestureSlotTriggersForConfig()

    val advancedRules = activeSets.flatMap { set ->
        triggers.map { trigger ->
            val configured = set.ruleFor(trigger)
            val action = if (set.isTriggerEnabled(trigger)) {
                configured?.action ?: GestureAction.None
            } else {
                GestureAction.None
            }
            GestureRule(
                id = GestureRule.slotId(set.side, trigger, set.id),
                side = set.side,
                trigger = trigger,
                action = action,
                priority = 0,
                enabled = true,
                triggerMode = configured?.triggerMode ?: GestureTriggerMode.DEFAULT,
                handleId = set.id,
            )
        }
    }

    val disabledTriggerKeys = activeSets.flatMap { set ->
        set.disabledTriggers.map { triggerId ->
            "${set.side.name}:${set.id}:$triggerId"
        }
    }.toSet()

    val keptRules = gestureRules.filterNot { it.side in activeSides }
    val et = edgeTrigger
    fun handlesFor(side: PanelSide, fallback: List<TriggerHandle>): List<TriggerHandle> {
        if (side !in activeSides) return fallback
        val classicHandle = fallback.firstOrNull { it.design.isVisible } ?: fallback.firstOrNull()
        val design = classicHandle?.design?.takeIf { it.isVisible }
            ?: TriggerDesignPresets.apply(TriggerDesignPreset.BAR)
        return activeSets.filter { it.side == side }.map { set ->
            TriggerHandle(
                id = set.id,
                topFraction = set.topFraction,
                heightFraction = set.heightFraction,
                enabled = true,
                alignOppositeSide = false,
                alignOppositeDesign = false,
                alignOppositeGestures = false,
                shortSwipeDistanceDp = classicHandle?.shortSwipeDistanceDp
                    ?: TriggerHandle.DEFAULT_SHORT_SWIPE_DISTANCE_DP,
                longSwipeDistanceDp = classicHandle?.longSwipeDistanceDp
                    ?: TriggerHandle.DEFAULT_LONG_SWIPE_DISTANCE_DP,
                edgeWidthDp = classicHandle?.edgeWidthDp?.takeIf { it > 0f },
                design = design,
                passthrough = false,
            )
        }
    }
    val newEdge = et.copy(
        leftEdgeEnabled = et.leftEdgeEnabled || PanelSide.LEFT in activeSides,
        rightEdgeEnabled = et.rightEdgeEnabled || PanelSide.RIGHT in activeSides,
        leftTriggerHandles = handlesFor(PanelSide.LEFT, et.leftTriggerHandles),
        rightTriggerHandles = handlesFor(PanelSide.RIGHT, et.rightTriggerHandles),
        bottomTriggerHandles = handlesFor(PanelSide.BOTTOM, et.bottomTriggerHandles),
        topTriggerHandles = handlesFor(PanelSide.TOP, et.topTriggerHandles),
        leftTriggerHandlesLandscape = handlesFor(PanelSide.LEFT, et.leftTriggerHandlesLandscape),
        rightTriggerHandlesLandscape = handlesFor(PanelSide.RIGHT, et.rightTriggerHandlesLandscape),
        bottomTriggerHandlesLandscape = handlesFor(PanelSide.BOTTOM, et.bottomTriggerHandlesLandscape),
        topTriggerHandlesLandscape = handlesFor(PanelSide.TOP, et.topTriggerHandlesLandscape),
        gestureRulesLandscape = et.gestureRulesLandscape.filterNot { it.side in activeSides } + advancedRules,
    )
    return copy(
        edgeTrigger = newEdge,
        launcher = launcher.copy(gestureRules = keptRules + advancedRules),
        advancedDisabledTriggerKeys = disabledTriggerKeys,
    )
}

/** True quando o gatilho está desligado (toggle OFF) num conjunto de Alças Avançadas. */
fun AppSettings.isAdvancedTriggerDisabled(
    side: PanelSide,
    handleId: String,
    trigger: GestureTriggerType,
): Boolean = "${side.name}:$handleId:${trigger.id}" in advancedDisabledTriggerKeys
