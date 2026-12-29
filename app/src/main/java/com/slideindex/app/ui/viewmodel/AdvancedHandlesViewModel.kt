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

    fun addSet(side: PanelSide, title: String): String? {
        return AdvancedHandlesStore.addSet(appContext, side, title)?.id
    }

    fun removeSet(setId: String) {
        AdvancedHandlesStore.removeSet(appContext, setId)
    }

    fun setSetEnabled(setId: String, enabled: Boolean) {
        AdvancedHandlesStore.setSetEnabled(appContext, setId, enabled)
    }

    fun setTopFraction(setId: String, topFraction: Float) {
        AdvancedHandlesStore.setTopFraction(appContext, setId, topFraction)
    }

    fun setHeightFraction(setId: String, heightFraction: Float) {
        AdvancedHandlesStore.setHeightFraction(appContext, setId, heightFraction)
    }

    fun setTriggerEnabled(setId: String, trigger: GestureTriggerType, enabled: Boolean) {
        AdvancedHandlesStore.setTriggerEnabled(appContext, setId, trigger, enabled)
    }

    fun setTriggerAction(setId: String, trigger: GestureTriggerType, action: GestureAction) {
        AdvancedHandlesStore.setTriggerAction(appContext, setId, trigger, action)
    }

    fun copyClassicSide(setId: String, side: PanelSide) {
        val classic = settingsRepository.readSnapshot()
        AdvancedHandlesStore.copyFromClassic(
            context = appContext,
            setId = setId,
            classicActionFor = { s, t -> classic.actionFor(s, t) },
            classicModeFor = { s, t -> classic.slotTriggerMode(s, t) },
            triggers = sideGestureSlotTriggersForConfig(),
        )
    }
}
