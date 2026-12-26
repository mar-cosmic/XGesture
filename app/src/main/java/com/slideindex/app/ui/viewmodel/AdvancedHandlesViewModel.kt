package com.slideindex.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.slideindex.app.advancedhandles.AdvancedHandlesSettings
import com.slideindex.app.advancedhandles.AdvancedHandlesStore
import com.slideindex.app.gesture.GestureAction
import com.slideindex.app.gesture.GestureTriggerType
import com.slideindex.app.overlay.PanelSide
import com.slideindex.app.settings.SettingsRepository
import com.slideindex.app.settings.actionFor
import com.slideindex.app.settings.sideGestureSlotTriggersForConfig
import com.slideindex.app.settings.slotTriggerMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class AdvancedHandlesViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val appContext = context.applicationContext

    init {
        AdvancedHandlesStore.init(appContext)
    }

    val settings: StateFlow<AdvancedHandlesSettings> = AdvancedHandlesStore.state

    fun setEnabled(enabled: Boolean) {
        AdvancedHandlesStore.setEnabled(appContext, enabled)
    }

    fun setSideActive(side: PanelSide, active: Boolean) {
        AdvancedHandlesStore.setSideActive(appContext, side, active)
    }

    fun setTriggersEnabled(
        side: PanelSide,
        triggers: Collection<GestureTriggerType>,
        enabled: Boolean,
    ) {
        AdvancedHandlesStore.setTriggersEnabled(appContext, side, triggers, enabled)
    }

    fun setTriggerAction(side: PanelSide, trigger: GestureTriggerType, action: GestureAction) {
        AdvancedHandlesStore.setTriggerAction(appContext, side, trigger, action)
    }

    fun copyClassicSide(side: PanelSide) {
        val classic = settingsRepository.readSnapshot()
        AdvancedHandlesStore.copyFromClassic(
            context = appContext,
            side = side,
            classicActionFor = { s, t -> classic.actionFor(s, t) },
            classicModeFor = { s, t -> classic.slotTriggerMode(s, t) },
            triggers = sideGestureSlotTriggersForConfig(),
        )
    }
}
