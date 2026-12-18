package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.PatternCodec
import com.example.model.VibrationPreset

class PulsePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    var vibrateOnHourStart: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE_HOUR_START, false)
        set(value) {
            prefs.edit().putBoolean(KEY_VIBRATE_HOUR_START, value).apply()
        }

    var selectedPresetId: String
        get() = prefs.getString(KEY_PRESET_ID, VibrationPreset.DOUBLE_SHORT.id)
            ?: VibrationPreset.DOUBLE_SHORT.id
        set(value) {
            prefs.edit().putString(KEY_PRESET_ID, value).apply()
        }

    var customPattern: LongArray
        get() {
            val raw = prefs.getString(KEY_CUSTOM_PATTERN, null)
            return if (raw.isNullOrBlank()) {
                VibrationPreset.CUSTOM.timings
            } else {
                PatternCodec.parseCsv(raw) ?: VibrationPreset.CUSTOM.timings
            }
        }
        set(value) {
            prefs.edit().putString(KEY_CUSTOM_PATTERN, value.joinToString(",")).apply()
        }

    fun getSelectedPreset(): VibrationPreset = VibrationPreset.fromId(selectedPresetId)

    fun getActivePattern(): LongArray {
        val preset = getSelectedPreset()
        return if (preset == VibrationPreset.CUSTOM) customPattern else preset.timings
    }

    companion object {
        private const val PREFS_NAME = "pulso_59_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_VIBRATE_HOUR_START = "vibrate_hour_start"
        private const val KEY_PRESET_ID = "preset_id"
        private const val KEY_CUSTOM_PATTERN = "custom_pattern"
    }
}
