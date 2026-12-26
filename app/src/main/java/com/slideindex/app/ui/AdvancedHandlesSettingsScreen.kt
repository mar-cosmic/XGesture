package com.slideindex.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.slideindex.app.R
import com.slideindex.app.advancedhandles.AdvancedHandlesSettings
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.settings.sideGestureSlotTriggersForConfig
import com.slideindex.app.ui.miuix.groupedCardItems
import com.slideindex.app.ui.settings.components.MiuixNavigationRow
import com.slideindex.app.ui.settings.components.SettingSegmentedRow
import com.slideindex.app.ui.settings.components.SettingSwitchRow
import com.slideindex.app.ui.settings.components.SettingsScreenScaffold
import com.slideindex.app.ui.settings.components.settingsCardScopeItem
import com.slideindex.app.ui.settings.components.settingsLazyHint
import com.slideindex.app.ui.settings.components.settingsLazySmallTitle

private data class AdvancedTriggerGroup(
    val key: String,
    val titleRes: Int,
    val triggers: List<GestureTriggerType>,
)

private val ADVANCED_TRIGGER_GROUPS = listOf(
    AdvancedTriggerGroup(
        "long_press",
        R.string.advanced_handles_group_long_press,
        listOf(GestureTriggerType.SHORT_LONG_PRESS, GestureTriggerType.LONG_LONG_PRESS),
    ),
    AdvancedTriggerGroup(
        "taps",
        R.string.advanced_handles_group_taps,
        listOf(GestureTriggerType.SHORT_SINGLE_TAP, GestureTriggerType.SHORT_DOUBLE_TAP),
    ),
    AdvancedTriggerGroup(
        "inward",
        R.string.advanced_handles_group_inward,
        listOf(
            GestureTriggerType.SHORT_SWIPE_IN,
            GestureTriggerType.LONG_SWIPE_IN,
            GestureTriggerType.SHORT_SWIPE_IN_HOVER,
        ),
    ),
    AdvancedTriggerGroup(
        "up",
        R.string.advanced_handles_group_up,
        listOf(
            GestureTriggerType.SHORT_SWIPE_UP,
            GestureTriggerType.LONG_SWIPE_UP,
            GestureTriggerType.SHORT_SWIPE_UP_HOVER,
        ),
    ),
    AdvancedTriggerGroup(
        "down",
        R.string.advanced_handles_group_down,
        listOf(
            GestureTriggerType.SHORT_SWIPE_DOWN,
            GestureTriggerType.LONG_SWIPE_DOWN,
            GestureTriggerType.SHORT_SWIPE_DOWN_HOVER,
        ),
    ),
    AdvancedTriggerGroup(
        "diagonals",
        R.string.advanced_handles_group_diagonals,
        listOf(
            GestureTriggerType.SHORT_SWIPE_UP_RIGHT,
            GestureTriggerType.SHORT_SWIPE_DOWN_RIGHT,
            GestureTriggerType.LONG_SWIPE_UP_RIGHT,
            GestureTriggerType.LONG_SWIPE_DOWN_RIGHT,
            GestureTriggerType.SHORT_SWIPE_UP_RIGHT_HOVER,
            GestureTriggerType.SHORT_SWIPE_DOWN_RIGHT_HOVER,
        ),
    ),
    AdvancedTriggerGroup(
        "compound",
        R.string.advanced_handles_group_compound,
        GestureTriggerType.compoundGestureEntries(),
    ),
)

private val ADVANCED_SIDE_ORDER = listOf(
    PanelSide.LEFT,
    PanelSide.RIGHT,
    PanelSide.BOTTOM,
    PanelSide.TOP,
)

@Composable
private fun advancedSideTitle(side: PanelSide): String = stringResource(
    when (side) {
        PanelSide.LEFT -> R.string.advanced_handles_side_left
        PanelSide.RIGHT -> R.string.advanced_handles_side_right
        PanelSide.BOTTOM -> R.string.advanced_handles_side_bottom
        PanelSide.TOP -> R.string.advanced_handles_side_top
    },
)

@Composable
fun AdvancedHandlesSettingsScreen(
    settings: AdvancedHandlesSettings,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSideActiveChange: (PanelSide, Boolean) -> Unit,
    onGroupEnabledChange: (PanelSide, Collection<GestureTriggerType>, Boolean) -> Unit,
    onCopyClassicSide: (PanelSide) -> Unit,
    onOpenAction: (PanelSide, GestureTriggerType) -> Unit,
) {
    val activeSides = remember(settings.activeSides) {
        ADVANCED_SIDE_ORDER.filter { it in settings.activeSides }
    }
    var selectedSideIndex by rememberSaveable { mutableIntStateOf(0) }
    val selectedSide = activeSides.getOrNull(selectedSideIndex.coerceIn(0, (activeSides.size - 1).coerceAtLeast(0)))
        ?: PanelSide.RIGHT
    val allTriggers = remember {
        sideGestureSlotTriggersForConfig().distinctBy { it.id }.sortedBy { it.id }
    }
    val badgeDisabled = stringResource(R.string.advanced_handles_disabled_badge)
    val actionNone = stringResource(R.string.advanced_handles_action_none)
    val warningText = stringResource(R.string.advanced_handles_warning)
    val sidesTitle = stringResource(R.string.advanced_handles_sides_title)
    val editSideTitle = stringResource(R.string.advanced_handles_edit_side_title)
    val triggersTitle = stringResource(R.string.advanced_handles_triggers_title)
    val actionsTitle = stringResource(R.string.advanced_handles_actions_title)

    SettingsScreenScaffold(
        title = stringResource(R.string.advanced_handles_title),
        onBack = onBack,
    ) {
        settingsLazyHint(
            key = "advanced_handles_warning",
            text = warningText,
        )

        groupedCardItems(
            keyPrefix = "advanced_handles_main",
            items = listOf(
                settingsCardScopeItem("enabled") {
                    SettingSwitchRow(
                        title = stringResource(R.string.advanced_handles_enable_title),
                        subtitle = stringResource(R.string.advanced_handles_enable_summary),
                        checked = settings.enabled,
                        enabled = true,
                        onCheckedChange = onEnabledChange,
                    )
                },
            ),
        )

        settingsLazySmallTitle(
            key = "advanced_handles_sides_title",
            title = sidesTitle,
        )
        groupedCardItems(
            keyPrefix = "advanced_handles_sides",
            items = ADVANCED_SIDE_ORDER.map { side ->
                settingsCardScopeItem("side-${side.name}") {
                    SettingSwitchRow(
                        title = advancedSideTitle(side),
                        subtitle = stringResource(R.string.advanced_handles_side_desc),
                        checked = side in settings.activeSides,
                        enabled = settings.enabled,
                        onCheckedChange = { onSideActiveChange(side, it) },
                    )
                }
            },
        )

        if (activeSides.isNotEmpty()) {
            settingsLazySmallTitle(
                key = "advanced_handles_side_tabs_title",
                title = editSideTitle,
            )
            groupedCardItems(
                keyPrefix = "advanced_handles_side_tabs",
                items = listOf(
                    settingsCardScopeItem("tabs") {
                        SettingSegmentedRow(
                            title = stringResource(R.string.advanced_handles_edit_side_title),
                            items = activeSides,
                            selected = selectedSide,
                            labels = activeSides.map { advancedSideTitle(it) },
                            onSelect = { side ->
                                selectedSideIndex = activeSides.indexOf(side).coerceAtLeast(0)
                            },
                        )
                    },
                ),
            )

            settingsLazySmallTitle(
                key = "advanced_handles_triggers_title",
                title = triggersTitle,
            )
            groupedCardItems(
                keyPrefix = "advanced_handles_groups_${selectedSide.name}",
                items = ADVANCED_TRIGGER_GROUPS.map { group ->
                    settingsCardScopeItem("group-${group.key}") {
                        val enabledCount = group.triggers.count {
                            settings.isTriggerEnabled(selectedSide, it)
                        }
                        val checked = enabledCount > 0
                        SettingSwitchRow(
                            title = stringResource(group.titleRes),
                            subtitle = stringResource(R.string.advanced_handles_group_summary),
                            checked = checked,
                            enabled = settings.enabled,
                            onCheckedChange = { enabled ->
                                onGroupEnabledChange(selectedSide, group.triggers, enabled)
                            },
                        )
                    }
                },
            )

            groupedCardItems(
                keyPrefix = "advanced_handles_copy_${selectedSide.name}",
                items = listOf(
                    settingsCardScopeItem("copy-classic") {
                        MiuixNavigationRow(
                            title = stringResource(R.string.advanced_handles_copy_classic_title),
                            summary = stringResource(R.string.advanced_handles_copy_classic_summary),
                            enabled = settings.enabled,
                            onClick = { onCopyClassicSide(selectedSide) },
                        )
                    },
                ),
            )

            settingsLazySmallTitle(
                key = "advanced_handles_actions_title_${selectedSide.name}",
                title = actionsTitle,
            )
            groupedCardItems(
                keyPrefix = "advanced_handles_actions_${selectedSide.name}",
                items = allTriggers.map { trigger ->
                    settingsCardScopeItem("action-${trigger.id}") {
                        val triggerEnabled = settings.isTriggerEnabled(selectedSide, trigger)
                        val action = settings.actionFor(selectedSide, trigger)
                        val base = if (action is GestureAction.None) {
                            actionNone
                        } else {
                            gestureActionLabel(action)
                        }
                        val summary = if (triggerEnabled) base else "$base \u00b7 $badgeDisabled"
                        MiuixNavigationRow(
                            title = triggerLabel(selectedSide, trigger),
                            summary = summary,
                            enabled = settings.enabled && triggerEnabled,
                            onClick = { onOpenAction(selectedSide, trigger) },
                        )
                    }
                },
            )
        }
    }
}
