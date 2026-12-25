package com.slideindex.app.gesture

import com.slideindex.app.overlay.PanelSide

object SideGestureDefaults {
    /**
     * Defaults: everything starts as [GestureAction.None] (no action), except the short
     * left/right arrows (← / →), which default to [GestureAction.Back].
     *
     * - Left/right handles: the short inward swipe is the ← / → arrow.
     * - Bottom/top handles: short swipe left/right are the ← / → arrows.
     * - Long-distance and compound slots never have a default action.
     */
    fun rulesFor(side: PanelSide): List<GestureRule> = when (side) {
        PanelSide.BOTTOM, PanelSide.TOP -> listOf(
            slotRule(side, GestureTriggerType.SHORT_SWIPE_UP, GestureAction.Back),
            slotRule(side, GestureTriggerType.SHORT_SWIPE_DOWN, GestureAction.Back),
        )
        PanelSide.LEFT, PanelSide.RIGHT -> listOf(
            slotRule(side, GestureTriggerType.SHORT_SWIPE_IN, GestureAction.Back),
        )
    }

    fun defaultRules(): List<GestureRule> = listOf(
        PanelSide.LEFT,
        PanelSide.RIGHT,
        PanelSide.BOTTOM,
        PanelSide.TOP,
    ).flatMap { rulesFor(it) }

    private fun slotRule(
        side: PanelSide,
        trigger: GestureTriggerType,
        action: GestureAction,
        priority: Int = 0,
        triggerMode: GestureTriggerMode = GestureTriggerMode.DEFAULT,
    ): GestureRule = GestureRule(
        id = GestureRule.slotId(side, trigger, TriggerHandle.DEFAULT_ID),
        side = side,
        trigger = trigger,
        action = action,
        priority = priority,
        enabled = action.isEffective(),
        triggerMode = triggerMode,
        handleId = TriggerHandle.DEFAULT_ID,
    )
}
