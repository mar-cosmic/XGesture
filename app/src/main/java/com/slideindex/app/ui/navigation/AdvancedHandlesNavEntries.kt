package com.slideindex.app.ui.navigation

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slideindex.app.R
import com.slideindex.app.gesture.ActionPickerCatalogPolicy
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.ui.AdvancedHandlesEditorScreen
import com.slideindex.app.ui.AdvancedHandlesSettingsScreen
import com.slideindex.app.ui.GestureActionPickerScreen
import com.slideindex.app.ui.viewmodel.AdvancedHandlesViewModel
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder

fun NavEntryBuilder.advancedHandlesNavEntries(ctx: MainNavContext, backKey: AppNavKey) {
    hiltEntry<AppNavKey.AdvancedHandlesSettings> {
        val viewModel: AdvancedHandlesViewModel = hiltViewModel()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val context = LocalContext.current
        AdvancedHandlesSettingsScreen(
            sets = settings.sets,
            onBack = { ctx.navigateBackTo(backKey) },
            onAddSet = { side ->
                val index = settings.sets.count { it.side == side } + 1
                val titleRes = when (side) {
                    PanelSide.LEFT -> R.string.advanced_handles_default_name_left
                    PanelSide.RIGHT -> R.string.advanced_handles_default_name_right
                    else -> R.string.advanced_handles_default_name_bottom
                }
                val id = viewModel.addSet(side, context.getString(titleRes, index))
                if (id != null) {
                    ctx.navigate(AppNavKey.AdvancedHandlesEditor(id))
                }
            },
            onOpenSet = { setId ->
                ctx.navigate(AppNavKey.AdvancedHandlesEditor(setId))
            },
            onSetEnabledChange = viewModel::setSetEnabled,
        )
    }

    hiltEntry<AppNavKey.AdvancedHandlesEditor> { key ->
        val viewModel: AdvancedHandlesViewModel = hiltViewModel()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val set = settings.sets.firstOrNull { it.id == key.setId }
        if (set == null) {
            LaunchedEffect(key.setId) {
                ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings)
            }
        } else {
            val context = LocalContext.current
            AdvancedHandlesEditorScreen(
                set = set,
                onBack = { ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings) },
                onEnabledChange = { enabled -> viewModel.setSetEnabled(key.setId, enabled) },
                onTopFractionChange = { value -> viewModel.setTopFraction(key.setId, value) },
                onHeightFractionChange = { value -> viewModel.setHeightFraction(key.setId, value) },
                onCopyClassic = {
                    viewModel.copyClassicSide(key.setId, set.side)
                    Toast.makeText(context, R.string.advanced_handles_copy_done, Toast.LENGTH_SHORT).show()
                },
                onDelete = {
                    viewModel.removeSet(key.setId)
                    ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings)
                },
                onOpenTriggerAction = { trigger ->
                    ctx.navigate(AppNavKey.AdvancedHandlesActionPick(key.setId, trigger.id))
                },
                onTriggerEnabledChange = { trigger, enabled ->
                    viewModel.setTriggerEnabled(key.setId, trigger, enabled)
                },
            )
        }
    }

    hiltEntry<AppNavKey.AdvancedHandlesActionPick> { key ->
        val viewModel: AdvancedHandlesViewModel = hiltViewModel()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val set = settings.sets.firstOrNull { it.id == key.setId }
        val trigger = GestureTriggerType.fromId(key.triggerId) ?: GestureTriggerType.SHORT_SWIPE_IN
        if (set == null) {
            LaunchedEffect(key.setId) {
                ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings)
            }
        } else {
            val editorKey = AppNavKey.AdvancedHandlesEditor(key.setId)
            GestureActionPickerScreen(
                trigger = trigger,
                current = set.actionFor(trigger),
                catalogPolicy = ActionPickerCatalogPolicy.EdgeGesture,
                onDismiss = { ctx.navigateBackTo(editorKey) },
                onSelect = { action ->
                    viewModel.setTriggerAction(key.setId, trigger, action)
                    ctx.navigateBackTo(editorKey)
                },
                onOpenMyShortcuts = {},
                onOpenPresetShortcuts = {},
                onOpenPickApp = {},
                onOpenExecuteShellCommand = { command ->
                    viewModel.setTriggerAction(
                        key.setId,
                        trigger,
                        GestureAction.ExecuteShellCommand(command),
                    )
                    ctx.navigateBackTo(editorKey)
                },
            )
        }
    }
}
