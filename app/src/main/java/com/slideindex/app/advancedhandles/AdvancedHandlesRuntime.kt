package com.slideindex.app.advancedhandles

import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureRule
import com.slideindex.app.gesture.GestureTriggerMode
import com.slideindex.app.gesture.TriggerHandle
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.settings.AppSettings
import com.slideindex.app.settings.sideGestureSlotTriggersForConfig
import com.slideindex.app.settings.triggerHandles

/**
 * Aplica as Alças Avançadas somente ao snapshot de runtime entregue ao overlay.
 *
 * - Nos lados assumidos ([AdvancedHandlesSettings.activeSides]), todas as regras clássicas
 *   daquele lado são substituídas por regras geradas a partir da configuração avançada.
 *   Todo gatilho recebe uma regra explícita (mesmo com ação None) para bloquear o fallback
 *   de padrões (setas ←/→ = Voltar).
 * - Gatilho desativado na configuração avançada vira ação None (não dispara, mas a ação
 *   configurada continua guardada no store avançado).
 * - Os handles clássicos do lado assumido são trocados por um handle avançado habilitado
 *   (reaproveitando a geometria do handle clássico principal quando existir).
 * - O restante do [AppSettings] e os dados das alças clássicas não são alterados.
 */
fun AppSettings.withAdvancedHandles(advanced: AdvancedHandlesSettings): AppSettings {
    if (!advanced.enabled || advanced.activeSides.isEmpty()) return this
    val active = advanced.activeSides
    val triggers = sideGestureSlotTriggersForConfig()

    val advancedRules = active.flatMap { side ->
        triggers.map { trigger ->
            val configured = advanced.ruleFor(side, trigger)
            val action = if (advanced.isTriggerEnabled(side, trigger)) {
                configured?.action ?: GestureAction.None
            } else {
                GestureAction.None
            }
            GestureRule(
                id = GestureRule.slotId(side, trigger, TriggerHandle.DEFAULT_ID),
                side = side,
                trigger = trigger,
                action = action,
                priority = 0,
                enabled = true,
                triggerMode = configured?.triggerMode ?: GestureTriggerMode.DEFAULT,
                handleId = TriggerHandle.DEFAULT_ID,
            )
        }
    }

    val keptRules = gestureRules.filterNot { it.side in active }
    val et = edgeTrigger
    val newEdge = et.copy(
        leftEdgeEnabled = et.leftEdgeEnabled || PanelSide.LEFT in active,
        rightEdgeEnabled = et.rightEdgeEnabled || PanelSide.RIGHT in active,
        leftTriggerHandles = if (PanelSide.LEFT in active) {
            advancedHandlesFor(PanelSide.LEFT, this)
        } else {
            et.leftTriggerHandles
        },
        rightTriggerHandles = if (PanelSide.RIGHT in active) {
            advancedHandlesFor(PanelSide.RIGHT, this)
        } else {
            et.rightTriggerHandles
        },
        bottomTriggerHandles = if (PanelSide.BOTTOM in active) {
            advancedHandlesFor(PanelSide.BOTTOM, this)
        } else {
            et.bottomTriggerHandles
        },
        topTriggerHandles = if (PanelSide.TOP in active) {
            advancedHandlesFor(PanelSide.TOP, this)
        } else {
            et.topTriggerHandles
        },
        gestureRulesLandscape = et.gestureRulesLandscape.filterNot { it.side in active } + advancedRules,
    )
    return copy(
        edgeTrigger = newEdge,
        launcher = launcher.copy(gestureRules = keptRules + advancedRules),
    )
}

private fun advancedHandlesFor(side: PanelSide, settings: AppSettings): List<TriggerHandle> {
    val source = settings.triggerHandles(side).firstOrNull()
        ?: settings.allTriggerHandlesForAdvanced(side).firstOrNull()
    val base = source?.copy(
        id = TriggerHandle.DEFAULT_ID,
        enabled = true,
        passthrough = false,
    ) ?: when (side) {
        PanelSide.LEFT, PanelSide.RIGHT -> TriggerHandle.default()
        PanelSide.BOTTOM -> TriggerHandle.bottomDefault().copy(enabled = true)
        PanelSide.TOP -> TriggerHandle.topDefault().copy(enabled = true)
    }
    return listOf(base)
}

private fun AppSettings.allTriggerHandlesForAdvanced(side: PanelSide): List<TriggerHandle> =
    when (side) {
        PanelSide.LEFT -> leftTriggerHandles
        PanelSide.RIGHT -> rightTriggerHandles
        PanelSide.BOTTOM -> bottomTriggerHandles
        PanelSide.TOP -> topTriggerHandles
    }
