package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.alarm.AlarmScheduler
import com.example.alarm.NextPulseSchedule
import com.example.alarm.VibrationEngine
import com.example.data.PulsePreferences
import com.example.model.CustomPulseStep
import com.example.model.PatternCodec
import com.example.model.VibrationPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PulsoUiState(
    val isEnabled: Boolean = false,
    val vibrateOnHourStart: Boolean = false,
    val selectedPreset: VibrationPreset = VibrationPreset.DOUBLE_SHORT,
    val customSteps: List<CustomPulseStep> = listOf(
        CustomPulseStep(0L, 180L),
        CustomPulseStep(120L, 350L)
    ),
    val canScheduleExactAlarms: Boolean = true,
    val hasVibrator: Boolean = true,
    val nextPulse: NextPulseSchedule? = null,
    val nowMillis: Long = System.currentTimeMillis()
) {
    val activePattern: LongArray
        get() = if (selectedPreset == VibrationPreset.CUSTOM) {
            PatternCodec.toWaveformArray(customSteps)
        } else {
            selectedPreset.timings
        }
}

class PulsoViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefs = PulsePreferences(context)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<PulsoUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): PulsoUiState {
        val enabled = prefs.isEnabled
        val hourStart = prefs.vibrateOnHourStart
        val preset = prefs.getSelectedPreset()
        val steps = PatternCodec.toSteps(prefs.customPattern)
        val canExact = AlarmScheduler.canScheduleExactAlarms(context)
        val now = System.currentTimeMillis()

        val nextPulse = if (enabled && canExact) {
            AlarmScheduler.scheduleNext(context, now)
        } else {
            null
        }

        return PulsoUiState(
            isEnabled = enabled,
            vibrateOnHourStart = hourStart,
            selectedPreset = preset,
            customSteps = steps,
            canScheduleExactAlarms = canExact,
            hasVibrator = VibrationEngine.hasVibrator(context),
            nextPulse = nextPulse,
            nowMillis = now
        )
    }

    fun refreshPermissionsAndSchedule() {
        val canExact = AlarmScheduler.canScheduleExactAlarms(context)
        val now = System.currentTimeMillis()
        val enabled = prefs.isEnabled

        val next = if (enabled && canExact) {
            AlarmScheduler.scheduleNext(context, now)
        } else {
            if (!enabled) AlarmScheduler.cancel(context)
            null
        }

        _uiState.update {
            it.copy(
                canScheduleExactAlarms = canExact,
                hasVibrator = VibrationEngine.hasVibrator(context),
                nextPulse = next,
                nowMillis = now
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        prefs.isEnabled = enabled
        val canExact = AlarmScheduler.canScheduleExactAlarms(context)
        val now = System.currentTimeMillis()

        val next = if (enabled && canExact) {
            AlarmScheduler.scheduleNext(context, now)
        } else {
            AlarmScheduler.cancel(context)
            null
        }

        _uiState.update {
            it.copy(
                isEnabled = enabled,
                canScheduleExactAlarms = canExact,
                nextPulse = next,
                nowMillis = now
            )
        }
    }

    fun setVibrateOnHourStart(enabled: Boolean) {
        prefs.vibrateOnHourStart = enabled
        val now = System.currentTimeMillis()
        val canExact = AlarmScheduler.canScheduleExactAlarms(context)
        val next = if (prefs.isEnabled && canExact) {
            AlarmScheduler.scheduleNext(context, now)
        } else {
            null
        }

        _uiState.update {
            it.copy(
                vibrateOnHourStart = enabled,
                nextPulse = next,
                nowMillis = now
            )
        }
    }

    fun selectPreset(preset: VibrationPreset) {
        prefs.selectedPresetId = preset.id
        _uiState.update { it.copy(selectedPreset = preset) }
    }

    fun updateCustomStep(index: Int, pauseMs: Long, vibrateMs: Long) {
        val current = _uiState.value.customSteps.toMutableList()
        if (index !in current.indices) return
        current[index] = CustomPulseStep(
            pauseMs = pauseMs.coerceIn(0L, 5000L),
            vibrateMs = vibrateMs.coerceIn(20L, 5000L)
        )
        persistCustomSteps(current)
    }

    fun addCustomStep() {
        val current = _uiState.value.customSteps.toMutableList()
        if (current.size >= 6) return
        current.add(CustomPulseStep(pauseMs = 120L, vibrateMs = 200L))
        persistCustomSteps(current)
    }

    fun removeCustomStep(index: Int) {
        val current = _uiState.value.customSteps.toMutableList()
        if (current.size <= 1 || index !in current.indices) return
        current.removeAt(index)
        persistCustomSteps(current)
    }

    private fun persistCustomSteps(steps: List<CustomPulseStep>) {
        val pattern = PatternCodec.toWaveformArray(steps)
        prefs.customPattern = pattern
        prefs.selectedPresetId = VibrationPreset.CUSTOM.id
        _uiState.update {
            it.copy(
                selectedPreset = VibrationPreset.CUSTOM,
                customSteps = steps
            )
        }
    }

    fun testVibration() {
        VibrationEngine.vibrate(context, _uiState.value.activePattern)
    }

    fun tickClock() {
        val now = System.currentTimeMillis()
        val state = _uiState.value
        val currentNext = state.nextPulse
        val updatedNext = if (
            state.isEnabled &&
            state.canScheduleExactAlarms &&
            (currentNext == null || now >= currentNext.triggerAtMillis)
        ) {
            AlarmScheduler.calculateNextPulse(
                referenceMillis = now,
                includeHourStart = state.vibrateOnHourStart
            )
        } else {
            currentNext
        }

        _uiState.update {
            it.copy(
                nowMillis = now,
                nextPulse = updatedNext
            )
        }
    }
}
