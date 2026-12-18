package com.example

import com.example.alarm.AlarmScheduler
import com.example.model.CustomPulseStep
import com.example.model.PatternCodec
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSchedulerTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun calAt(hour: Int, minute: Int, second: Int, ms: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            set(2026, Calendar.DECEMBER, 17, hour, minute, second)
            set(Calendar.MILLISECOND, ms)
        }.timeInMillis
    }

    @Test
    fun `schedules 59_00 in current hour when before 59_00`() {
        val now = calAt(14, 30, 15)
        val next = AlarmScheduler.calculateNextPulse(now, includeHourStart = false, timeZone = utc)

        assertTrue(next.isHourEnd)
        assertEquals(calAt(14, 59, 0, 0), next.triggerAtMillis)
    }

    @Test
    fun `schedules next hour 59_00 when exactly at or after 59_00`() {
        val exact = calAt(14, 59, 0, 0)
        val nextFromExact = AlarmScheduler.calculateNextPulse(exact, includeHourStart = false, timeZone = utc)
        assertEquals(calAt(15, 59, 0, 0), nextFromExact.triggerAtMillis)

        val after = calAt(23, 59, 10, 0)
        val nextDay = AlarmScheduler.calculateNextPulse(after, includeHourStart = false, timeZone = utc)
        val expected = Calendar.getInstance(utc).apply {
            set(2026, Calendar.DECEMBER, 18, 0, 59, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expected, nextDay.triggerAtMillis)
    }

    @Test
    fun `alternates between 59_00 and 00_00 when hour start enabled`() {
        val at58 = calAt(14, 58, 0)
        val next1 = AlarmScheduler.calculateNextPulse(at58, includeHourStart = true, timeZone = utc)
        assertTrue(next1.isHourEnd)
        assertEquals(calAt(14, 59, 0), next1.triggerAtMillis)

        val at59 = calAt(14, 59, 2)
        val next2 = AlarmScheduler.calculateNextPulse(at59, includeHourStart = true, timeZone = utc)
        assertFalse(next2.isHourEnd)
        assertEquals(calAt(15, 0, 0), next2.triggerAtMillis)
    }

    @Test
    fun `pattern codec builds valid waveform array`() {
        val steps = listOf(
            CustomPulseStep(0L, 150L),
            CustomPulseStep(100L, 300L)
        )
        assertArrayEquals(longArrayOf(0L, 150L, 100L, 300L), PatternCodec.toWaveformArray(steps))
    }
}
