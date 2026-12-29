package com.slideindex.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.slideindex.app.R
import com.slideindex.app.advancedhandles.AdvancedHandleSet
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureTriggerMode
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.gesture.SwipeDirectionFamily
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.ui.miuix.CardItem
import com.slideindex.app.ui.miuix.MiuixBottomSheet
import com.slideindex.app.ui.miuix.MiuixConfirmDialog
import com.slideindex.app.ui.miuix.MiuixGroupedTabSettingsCard
import com.slideindex.app.ui.miuix.MiuixSliderRow
import com.slideindex.app.ui.miuix.groupedCardItems
import com.slideindex.app.ui.settings.components.MiuixNavigationRow
import com.slideindex.app.ui.settings.components.SettingNavigationRow
import com.slideindex.app.ui.settings.components.SettingSwitchNavigationRow
import com.slideindex.app.ui.settings.components.SettingSwitchRow
import com.slideindex.app.ui.settings.components.SettingsCardScope
import com.slideindex.app.ui.settings.components.SettingsCardScopeContent
import com.slideindex.app.ui.settings.components.SettingsLazyScreenScaffold
import com.slideindex.app.ui.settings.components.settingsCardScopeItem
import com.slideindex.app.ui.settings.components.settingsLazyHint
import com.slideindex.app.ui.settings.components.settingsLazySmallTitle
import com.slideindex.app.ui.miuix.CardSegment
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import kotlin.math.roundToInt

private enum class AdvancedGestureTab {
    Short,
    Long,
    Compound,
}

@Composable
fun AdvancedHandlesSettingsScreen(
    sets: List<AdvancedHandleSet>,
    onBack: () -> Unit,
    onAddSet: (PanelSide) -> Unit,
    onOpenSet: (String) -> Unit,
    onSetEnabledChange: (String, Boolean) -> Unit,
) {
    val hintText = stringResource(R.string.advanced_handles_warning)
    val sidesTitle = stringResource(R.string.advanced_handles_section_sides)
    val bottomTitle = stringResource(R.string.advanced_handles_section_bottom)
    val disabledBadge = stringResource(R.string.advanced_handles_set_summary_disabled)
    val addLabel = stringResource(R.string.advanced_handles_add_title)
    var showAddSheet by remember { mutableStateOf(false) }

    SettingsLazyScreenScaffold(
        title = stringResource(R.string.advanced_handles_title),
        onBack = onBack,
    ) {
        settingsLazyHint(
            key = "advanced_handles_hint",
            text = hintText,
        )

        val sideSets = sets.filter { it.side == PanelSide.LEFT || it.side == PanelSide.RIGHT }
        if (sideSets.isNotEmpty()) {
            settingsLazySmallTitle(key = "advanced_handles_section_sides", title = sidesTitle)
            groupedCardItems(
                keyPrefix = "advanced_handles_sets_sides",
                items = sideSets.map { set ->
                    settingsCardScopeItem("set-${set.id}") {
                        AdvancedSetRow(
                            set = set,
                            disabledSummary = disabledBadge,
                            onOpen = { onOpenSet(set.id) },
                            onEnabledChange = { onSetEnabledChange(set.id, it) },
                        )
                    }
                },
            )
        }

        val bottomSets = sets.filter { it.side == PanelSide.BOTTOM }
        if (bottomSets.isNotEmpty()) {
            settingsLazySmallTitle(key = "advanced_handles_section_bottom", title = bottomTitle)
            groupedCardItems(
                keyPrefix = "advanced_handles_sets_bottom",
                items = bottomSets.map { set ->
                    settingsCardScopeItem("set-${set.id}") {
                        AdvancedSetRow(
                            set = set,
                            disabledSummary = disabledBadge,
                            onOpen = { onOpenSet(set.id) },
                            onEnabledChange = { onSetEnabledChange(set.id, it) },
                        )
                    }
                },
            )
        }

        item(key = "advanced_handles_add_button") {
            TextButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) {
                Text(addLabel)
            }
        }
    }

    if (showAddSheet) {
        MiuixBottomSheet(
            show = true,
            title = stringResource(R.string.advanced_handles_add_title),
            onDismissRequest = { showAddSheet = false },
        ) {
            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                val options = listOf(
                    Triple(PanelSide.LEFT, R.string.advanced_handles_add_left, R.string.advanced_handles_add_summary),
                    Triple(PanelSide.RIGHT, R.string.advanced_handles_add_right, R.string.advanced_handles_add_summary),
                    Triple(PanelSide.BOTTOM, R.string.advanced_handles_add_bottom, R.string.advanced_handles_add_summary),
                )
                options.forEachIndexed { index, (side, titleRes, summaryRes) ->
                    CardSegment(
                        isFirst = index == 0,
                        isLast = index == options.lastIndex,
                        outerHorizontalPadding = 0.dp,
                    ) {
                        SettingsCardScopeContent {
                            MiuixNavigationRow(
                                title = stringResource(titleRes),
                                summary = stringResource(summaryRes),
                                onClick = {
                                    showAddSheet = false
                                    onAddSet(side)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCardScope.AdvancedSetRow(
    set: AdvancedHandleSet,
    disabledSummary: String,
    onOpen: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
) {
    val summary = if (set.enabled) {
        stringResource(
            R.string.advanced_handles_set_summary,
            set.configuredActionCount,
            set.activeTriggerCount,
        )
    } else {
        disabledSummary
    }
    SettingSwitchNavigationRow(
        title = set.title,
        subtitle = summary,
        checked = set.enabled,
        enabled = true,
        onCheckedChange = onEnabledChange,
        onNavigate = onOpen,
        onLongClick = null,
    )
}

@Composable
fun AdvancedHandlesEditorScreen(
    set: AdvancedHandleSet,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onTopFractionChange: (Float) -> Unit,
    onHeightFractionChange: (Float) -> Unit,
    onCopyClassic: () -> Unit,
    onDelete: () -> Unit,
    onOpenTriggerAction: (GestureTriggerType) -> Unit,
    onTriggerEnabledChange: (GestureTriggerType, Boolean) -> Unit,
) {
    val side = set.side
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = context.resources
    var selectedTab by rememberSaveable { mutableStateOf(AdvancedGestureTab.Short) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tabs = AdvancedGestureTab.entries.map { tab ->
        stringResource(
            when (tab) {
                AdvancedGestureTab.Short -> R.string.side_gestures_tab_short_distance
                AdvancedGestureTab.Long -> R.string.side_gestures_tab_long_distance
                AdvancedGestureTab.Compound -> R.string.side_gestures_tab_compound
            },
        )
    }

    val straightShortTitle = stringResource(R.string.advanced_handles_short_title)
    val straightLongTitle = stringResource(R.string.advanced_handles_long_title)
    val hoverTitle = stringResource(R.string.advanced_handles_hover_title)
    val pressTapTitle = stringResource(R.string.side_gestures_press_tap)
    val compoundTitle = stringResource(R.string.advanced_handles_compound_title)
    val triggersHint = stringResource(R.string.advanced_handles_triggers_hint)
    val topSummary = stringResource(R.string.advanced_handles_top_summary)
    val heightSummary = stringResource(R.string.advanced_handles_height_summary)

    val triggerItems: List<CardItem> = when (selectedTab) {
        AdvancedGestureTab.Short -> buildList {
            add(CardItem("adv-short-title") { AdvancedGroupTitle(straightShortTitle) })
            SwipeDirectionFamily.orderedEntries().forEach { family ->
                add(advancedTriggerItem(set, family.shortTrigger, titleStyleSlot = false, onOpenTriggerAction, onTriggerEnabledChange))
            }
            add(CardItem("adv-hover-title") { AdvancedGroupTitle(hoverTitle) })
            SwipeDirectionFamily.orderedEntries().forEach { family ->
                add(advancedTriggerItem(set, family.hoverTrigger, titleStyleSlot = false, onOpenTriggerAction, onTriggerEnabledChange))
            }
        }

        AdvancedGestureTab.Long -> buildList {
            add(CardItem("adv-long-title") { AdvancedGroupTitle(straightLongTitle) })
            SwipeDirectionFamily.orderedEntries().forEach { family ->
                add(advancedTriggerItem(set, family.longTrigger, titleStyleSlot = false, onOpenTriggerAction, onTriggerEnabledChange))
            }
        }

        AdvancedGestureTab.Compound -> buildList {
            add(CardItem("adv-compound-title") { AdvancedGroupTitle(compoundTitle) })
            GestureTriggerType.compoundGestureEntries().forEach { trigger ->
                add(advancedTriggerItem(set, trigger, titleStyleSlot = true, onOpenTriggerAction, onTriggerEnabledChange))
            }
        }
    }

    val pressTapItems = buildList {
        GestureTriggerType.pressTapEntries().forEach { trigger ->
            add(advancedTriggerItem(set, trigger, titleStyleSlot = false, onOpenTriggerAction, onTriggerEnabledChange))
        }
    }

    val sectionSetTitle = stringResource(R.string.advanced_handles_section_set)
    val geometryTitle = stringResource(R.string.advanced_handles_geometry_title)
    val triggersTitle = stringResource(R.string.advanced_handles_triggers_title)

    SettingsLazyScreenScaffold(
        title = set.title,
        onBack = onBack,
    ) {
        settingsLazySmallTitle(
            key = "adv-section-set",
            title = sectionSetTitle,
        )
        groupedCardItems(
            keyPrefix = "adv-set-settings",
            items = listOf(
                settingsCardScopeItem("enabled") {
                    SettingSwitchRow(
                        title = stringResource(R.string.advanced_handles_enabled_title),
                        subtitle = stringResource(R.string.advanced_handles_enabled_summary),
                        checked = set.enabled,
                        enabled = true,
                        onCheckedChange = onEnabledChange,
                    )
                },
                settingsCardScopeItem("copy-classic") {
                    SettingNavigationRow(
                        icon = { label -> SymbolsIcon("Copy", contentDescription = label) },
                        title = stringResource(R.string.advanced_handles_copy_classic_title),
                        subtitle = stringResource(R.string.advanced_handles_copy_classic_summary),
                        onClick = onCopyClassic,
                    )
                },
                settingsCardScopeItem("delete") {
                    SettingNavigationRow(
                        icon = { label -> SymbolsIcon("Delete", contentDescription = label) },
                        title = stringResource(R.string.advanced_handles_delete_title),
                        subtitle = stringResource(R.string.advanced_handles_delete_summary),
                        onClick = { showDeleteConfirm = true },
                    )
                },
            ),
        )

        settingsLazySmallTitle(
            key = "adv-section-geometry",
            title = geometryTitle,
        )
        groupedCardItems(
            keyPrefix = "adv-geometry",
            items = listOf(
                settingsCardScopeItem("top") {
                    MiuixSliderRow(
                        title = stringResource(R.string.advanced_handles_top_title),
                        summary = topSummary,
                        value = set.topFraction,
                        valueRange = 0f..0.85f,
                        enabled = set.enabled,
                        insideMargin = BasicComponentDefaults.InsideMargin,
                        commitOnFinish = true,
                        formatLabel = { value ->
                            resources.getString(R.string.advanced_handles_percent_value, (value * 100).roundToInt())
                        },
                        onValueChange = onTopFractionChange,
                    )
                },
                settingsCardScopeItem("height") {
                    MiuixSliderRow(
                        title = stringResource(R.string.advanced_handles_height_title),
                        summary = heightSummary,
                        value = set.heightFraction,
                        valueRange = 0.10f..0.80f,
                        enabled = set.enabled,
                        insideMargin = BasicComponentDefaults.InsideMargin,
                        commitOnFinish = true,
                        formatLabel = { value ->
                            resources.getString(R.string.advanced_handles_percent_value, (value * 100).roundToInt())
                        },
                        onValueChange = onHeightFractionChange,
                    )
                },
            ),
        )

        settingsLazySmallTitle(
            key = "adv-section-triggers",
            title = triggersTitle,
        )
        settingsLazyHint(
            key = "adv-triggers-hint",
            text = triggersHint,
        )
        MiuixGroupedTabSettingsCard(
            tabs = tabs,
            selectedTabIndex = selectedTab.ordinal,
            onTabSelected = { selectedTab = AdvancedGestureTab.entries[it] },
            keyPrefix = "adv-gesture-tab",
            items = triggerItems,
        )

        settingsLazySmallTitle(
            key = "adv-section-press-tap",
            title = pressTapTitle,
        )
        groupedCardItems(
            keyPrefix = "adv-press-tap",
            items = pressTapItems,
        )

        item(key = "adv-bottom-spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    MiuixConfirmDialog(
        show = showDeleteConfirm,
        onDismissRequest = { showDeleteConfirm = false },
        title = stringResource(R.string.advanced_handles_delete_confirm_title),
        message = stringResource(R.string.advanced_handles_delete_confirm_message),
        onConfirm = {
            showDeleteConfirm = false
            onDelete()
        },
    )
}

@Composable
private fun AdvancedGroupTitle(text: String) {
    SmallTitle(
        text = text,
        insideMargin = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 4.dp),
    )
}

private fun advancedTriggerItem(
    set: AdvancedHandleSet,
    trigger: GestureTriggerType,
    titleStyleSlot: Boolean,
    onOpenTriggerAction: (GestureTriggerType) -> Unit,
    onTriggerEnabledChange: (GestureTriggerType, Boolean) -> Unit,
): CardItem = settingsCardScopeItem("adv-trigger-${trigger.name}") {
    val side = set.side
    val label = if (titleStyleSlot) triggerSlotLabel(side, trigger) else triggerLabel(side, trigger)
    val action = set.actionFor(trigger)
    val mode = set.triggerModeFor(trigger)
    val actionText = gestureActionSettingSubtitle(action, null)
    val subtitle = if (mode == GestureTriggerMode.DEFAULT) {
        actionText
    } else {
        "$actionText · ${triggerModeLabel(mode, includeDefault = false)}"
    }
    SettingSwitchNavigationRow(
        title = label,
        subtitle = subtitle,
        icon = { contentDescription ->
            GestureTriggerIcon(
                side = side,
                trigger = trigger,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
            )
        },
        checked = set.isTriggerEnabled(trigger),
        enabled = true,
        onCheckedChange = { enabled -> onTriggerEnabledChange(trigger, enabled) },
        onNavigate = { onOpenTriggerAction(trigger) },
        onLongClick = null,
    )
}
