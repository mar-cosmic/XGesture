package com.slideindex.app.ui.navigation

import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slideindex.app.R
import com.slideindex.app.gesture.ActionPickerCatalogPolicy
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.overlay.PanelSide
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
            settings = settings,
            onBack = { ctx.navigateBackTo(backKey) },
            onEnabledChange = viewModel::setEnabled,
            onSideActiveChange = viewModel::setSideActive,
            onGroupEnabledChange = { side, triggers, enabled ->
                viewModel.setTriggersEnabled(side, triggers, enabled)
            },
            onCopyClassicSide = { side ->
                viewModel.copyClassicSide(side)
                Toast.makeText(context, R.string.advanced_handles_copy_done, Toast.LENGTH_SHORT).show()
            },
            onOpenAction = { side, trigger ->
                ctx.navigate(AppNavKey.AdvancedHandlesActionPick(side.ordinal, trigger.id))
            },
        )
    }

    hiltEntry<AppNavKey.AdvancedHandlesActionPick> { key ->
        val viewModel: AdvancedHandlesViewModel = hiltViewModel()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val side = PanelSide.entries.getOrNull(key.sideOrdinal) ?: PanelSide.RIGHT
        val trigger = GestureTriggerType.fromId(key.triggerId) ?: GestureTriggerType.SHORT_SWIPE_IN
        val current = settings.actionFor(side, trigger)
        GestureActionPickerScreen(
            trigger = trigger,
            current = current,
            catalogPolicy = ActionPickerCatalogPolicy.EdgeGesture,
            onDismiss = { ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings) },
            onSelect = { action ->
                viewModel.setTriggerAction(side, trigger, action)
                ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings)
            },
            onOpenMyShortcuts = {},
            onOpenPresetShortcuts = {},
            onOpenPickApp = {},
            onOpenExecuteShellCommand = { command ->
                viewModel.setTriggerAction(
                    side,
                    trigger,
                    GestureAction.ExecuteShellCommand(command),
                )
                ctx.navigateBackTo(AppNavKey.AdvancedHandlesSettings)
            },
        )
    }
}
