package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.FlowEntity
import com.example.data.repository.AuraRepositoryImpl
import com.example.domain.repository.AuraRepository
import com.example.system.RealAppUsage
import com.example.system.SystemUsageMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class BreathingPhase(val label: String, val durationMs: Long) {
    INHALE("Inhale deeply through your nose", 4000L),
    HOLD("Hold your breath and embrace stillness", 7000L),
    EXHALE("Release and empty your lungs slowly", 8000L)
}

data class AuraUiState(
    val monitoredFlows: List<FlowEntity> = emptyList(),
    val habitualLoops: List<com.example.data.local.LoopEntity> = emptyList(),
    val hasUsagePermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val totalUsageHours: Int = 0,
    val totalUsageMinutes: Int = 0,
    val riskIndex: Int = 0,
    val isDeepFocusActive: Boolean = false,
    val deepFocusRemainingMinutes: Int = 0,
    val deepFocusTotalMinutes: Int = 25,
    val currentBreathingPhase: BreathingPhase = BreathingPhase.INHALE,
    val breathingPhaseProgress: Float = 0f,
    val appSwitchesToday: Int = 0,
    val realAppUsage: List<RealAppUsage> = emptyList()
)

class AuraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository: AuraRepository = AuraRepositoryImpl(database.auraDao())
    private val systemUsageMonitor = SystemUsageMonitor(application)

    private val _uiState = MutableStateFlow(AuraUiState())
    val uiState: StateFlow<AuraUiState> = _uiState.asStateFlow()

    init {
        // Pre-populate DB with defaults if empty
        viewModelScope.launch {
            repository.getMonitoredFlows().first().let { flows ->
                if (flows.isEmpty()) {
                    repository.addFlow("com.instagram.android", "Instagram", 30)
                    repository.addFlow("com.zhiliaoapp.musically", "TikTok", 20)
                    repository.addFlow("com.twitter.android", "Twitter", 40)

                    repository.trackAppSwitch("Slack", "Instagram")
                    repository.trackAppSwitch("Gmail", "Slack")
                    repository.trackAppSwitch("Instagram", "TikTok")
                    repository.trackAppSwitch("TikTok", "Twitter")
                }
            }
        }

        // Collect DB streams and compute UI state
        viewModelScope.launch {
            combine(
                repository.getMonitoredFlows(),
                repository.getHabitualLoops()
            ) { flows, loops ->
                flows to loops
            }.collect { (flows, loops) ->
                refreshUsageAndUpdate(flows, loops)
            }
        }

        // Polling: re-query system usage every 60 seconds and persist blocked state changes
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                val currentFlows = repository.getMonitoredFlows().first()
                val currentLoops = repository.getHabitualLoops().first()
                refreshUsageAndUpdate(currentFlows, currentLoops, persistBlocked = true)
            }
        }

        // 4-7-8 breathing animation loop
        viewModelScope.launch {
            while (true) {
                for (phase in BreathingPhase.values()) {
                    _uiState.update { it.copy(currentBreathingPhase = phase) }
                    val stepMs = 50L
                    val totalSteps = phase.durationMs / stepMs
                    for (step in 0..totalSteps) {
                        delay(stepMs)
                        _uiState.update { it.copy(breathingPhaseProgress = step.toFloat() / totalSteps) }
                    }
                }
            }
        }
    }

    private suspend fun refreshUsageAndUpdate(
        flows: List<FlowEntity>,
        loops: List<com.example.data.local.LoopEntity>,
        persistBlocked: Boolean = false
    ) {
        val hasPerm = systemUsageMonitor.hasPermission()
        val hasA11y = isAccessibilityEnabled(getApplication())
        val realStats = systemUsageMonitor.queryTodayUsage()

        val updatedFlows = flows.map { flow ->
            val liveStat = realStats.find { it.packageName == flow.packageName }
            val usedMin = liveStat?.usageMinutes ?: flow.usedMinutesToday
            val isNowBlocked = usedMin >= flow.limitMinutes && flow.isActive
            flow.copy(
                usedMinutesToday = usedMin,
                isBlocked = isNowBlocked
            )
        }

        if (persistBlocked) {
            updatedFlows.forEach { updatedFlow ->
                val original = flows.find { it.packageName == updatedFlow.packageName }
                if (original != null && original.isBlocked != updatedFlow.isBlocked) {
                    repository.updateFlow(updatedFlow)
                }
            }
        }

        val totalMin = realStats.sumOf { it.usageMinutes }
        val hours = totalMin / 60
        val mins = totalMin % 60

        val avgLimitPct = if (updatedFlows.isNotEmpty()) {
            updatedFlows.map {
                (it.usedMinutesToday.toFloat() / it.limitMinutes.coerceAtLeast(1)).coerceAtMost(1.0f)
            }.average()
        } else 0.5

        val switchImpact = (loops.sumOf { it.triggerCount } * 4).coerceAtMost(40)
        val calculatedRisk = ((avgLimitPct * 60) + switchImpact).toInt().coerceIn(10, 95)

        _uiState.update { state ->
            state.copy(
                monitoredFlows = updatedFlows,
                habitualLoops = loops,
                hasUsagePermission = hasPerm,
                hasAccessibilityPermission = hasA11y,
                totalUsageHours = hours,
                totalUsageMinutes = mins,
                riskIndex = calculatedRisk,
                appSwitchesToday = if (loops.isNotEmpty()) loops.sumOf { it.triggerCount } else 0,
                realAppUsage = realStats
            )
        }
    }

    private fun isAccessibilityEnabled(context: Context): Boolean {
        val accessibilityServiceId = "${context.packageName}/com.example.system.AuraAccessibilityService"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return TextUtils.SimpleStringSplitter(':').apply { setString(enabledServices) }
            .any { it.equals(accessibilityServiceId, ignoreCase = true) }
    }

    fun getPermissionIntent(context: Context) {
        context.startActivity(systemUsageMonitor.requestPermissionIntent())
    }

    fun getAccessibilitySettingsIntent(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun addNewFlow(packageName: String, appName: String, limitMinutes: Int) {
        viewModelScope.launch {
            repository.addFlow(packageName, appName, limitMinutes)
        }
    }

    fun removeFlow(flow: FlowEntity) {
        viewModelScope.launch {
            repository.deleteFlow(flow)
        }
    }

    fun toggleDeepFocus() {
        val current = _uiState.value
        if (!current.isDeepFocusActive) {
            startDeepFocusCountdown(current.deepFocusTotalMinutes)
        }
        _uiState.update { it.copy(isDeepFocusActive = !it.isDeepFocusActive) }
    }

    fun startDeepFocus(durationMinutes: Int) {
        _uiState.update { it.copy(isDeepFocusActive = true, deepFocusTotalMinutes = durationMinutes, deepFocusRemainingMinutes = durationMinutes) }
        startDeepFocusCountdown(durationMinutes)
    }

    private fun startDeepFocusCountdown(durationMinutes: Int) {
        viewModelScope.launch {
            var remaining = durationMinutes
            _uiState.update { it.copy(deepFocusRemainingMinutes = remaining) }
            while (remaining > 0 && _uiState.value.isDeepFocusActive) {
                delay(60_000L)
                remaining--
                _uiState.update { it.copy(deepFocusRemainingMinutes = remaining) }
            }
            if (remaining <= 0) {
                _uiState.update { it.copy(isDeepFocusActive = false, deepFocusRemainingMinutes = 0) }
            }
        }
    }

    fun extendMonitoredAppLimit(flow: FlowEntity) {
        viewModelScope.launch {
            repository.updateFlow(flow.copy(limitMinutes = flow.limitMinutes + 5, isBlocked = false))
        }
    }

    fun simulateAppSwitch(source: String, target: String) {
        viewModelScope.launch {
            repository.trackAppSwitch(source, target)
        }
    }

    /**
     * Actual Logic: Breaking a habitual loop resets its history and triggers a Deep Focus
     * reset to prevent immediate relapse into the habit.
     */
    fun breakLoop(loop: com.example.data.local.LoopEntity) {
        viewModelScope.launch {
            repository.deleteLoop(loop)
            // Immediately start a short focus session to break the cognitive cycle
            startDeepFocus(10)
        }
    }
}
