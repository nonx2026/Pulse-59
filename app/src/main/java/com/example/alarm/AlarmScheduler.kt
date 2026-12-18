package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.PulsePreferences
import java.util.Calendar
import java.util.TimeZone

data class NextPulseSchedule(
    val triggerAtMillis: Long,
    val isHourEnd: Boolean
)

object AlarmScheduler {

    private const val REQUEST_CODE_HOURLY_ALARM = 1059
    const val EXTRA_EXPECTED_TRIGGER_MILLIS = "extra_expected_trigger_millis"
    const val EXTRA_IS_HOUR_END = "extra_is_hour_end"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun calculateNextPulse(
        referenceMillis: Long,
        includeHourStart: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): NextPulseSchedule {
        val nextEnd = Calendar.getInstance(timeZone).apply {
            timeInMillis = referenceMillis
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= referenceMillis) {
                add(Calendar.HOUR_OF_DAY, 1)
            }
        }

        if (!includeHourStart) {
            return NextPulseSchedule(
                triggerAtMillis = nextEnd.timeInMillis,
                isHourEnd = true
            )
        }

        val nextStart = Calendar.getInstance(timeZone).apply {
            timeInMillis = referenceMillis
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= referenceMillis) {
                add(Calendar.HOUR_OF_DAY, 1)
            }
        }

        return if (nextStart.timeInMillis < nextEnd.timeInMillis) {
            NextPulseSchedule(triggerAtMillis = nextStart.timeInMillis, isHourEnd = false)
        } else {
            NextPulseSchedule(triggerAtMillis = nextEnd.timeInMillis, isHourEnd = true)
        }
    }

    fun scheduleNext(
        context: Context,
        afterMillis: Long = System.currentTimeMillis()
    ): NextPulseSchedule? {
        val prefs = PulsePreferences(context)
        if (!prefs.isEnabled) {
            cancel(context)
            return null
        }

        if (!canScheduleExactAlarms(context)) {
            cancel(context)
            return null
        }

        val next = calculateNextPulse(
            referenceMillis = afterMillis,
            includeHourStart = prefs.vibrateOnHourStart
        )

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return null
        val pendingIntent = buildPendingIntent(
            context = context,
            expectedTriggerMillis = next.triggerAtMillis,
            isHourEnd = next.isHourEnd
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.triggerAtMillis,
            pendingIntent
        )

        return next
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, HourlyAlarmReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_HOURLY_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildPendingIntent(
        context: Context,
        expectedTriggerMillis: Long,
        isHourEnd: Boolean
    ): PendingIntent {
        val intent = Intent(context, HourlyAlarmReceiver::class.java).apply {
            putExtra(EXTRA_EXPECTED_TRIGGER_MILLIS, expectedTriggerMillis)
            putExtra(EXTRA_IS_HOUR_END, isHourEnd)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_HOURLY_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
