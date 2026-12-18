package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PulsePreferences

class HourlyAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PulsePreferences(context)
        if (!prefs.isEnabled) {
            AlarmScheduler.cancel(context)
            return
        }

        VibrationEngine.vibrate(context, prefs.getActivePattern())

        val expectedTrigger = intent.getLongExtra(AlarmScheduler.EXTRA_EXPECTED_TRIGGER_MILLIS, 0L)
        val safeAfterMillis = maxOf(
            System.currentTimeMillis() + 2_000L,
            expectedTrigger + 2_000L
        )
        AlarmScheduler.scheduleNext(context, afterMillis = safeAfterMillis)
    }
}
