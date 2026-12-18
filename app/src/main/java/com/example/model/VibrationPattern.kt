package com.example.model

enum class VibrationPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val timings: LongArray
) {
    SHORT(
        id = "short",
        title = "Corto",
        subtitle = "140 ms",
        timings = longArrayOf(0L, 140L)
    ),
    LONG(
        id = "long",
        title = "Largo",
        subtitle = "500 ms",
        timings = longArrayOf(0L, 500L)
    ),
    DOUBLE_SHORT(
        id = "double_short",
        title = "Doble corto",
        subtitle = "120 · 100 · 120 ms",
        timings = longArrayOf(0L, 120L, 100L, 120L)
    ),
    TRIPLE(
        id = "triple",
        title = "Triple",
        subtitle = "100 · 90 · 100 · 90 · 100 ms",
        timings = longArrayOf(0L, 100L, 90L, 100L, 90L, 100L)
    ),
    ASCENDING(
        id = "ascending",
        title = "Creciente",
        subtitle = "80 · 180 · 320 ms",
        timings = longArrayOf(0L, 80L, 90L, 180L, 90L, 320L)
    ),
    CUSTOM(
        id = "custom",
        title = "Personalizado",
        subtitle = "Duraciones en ms",
        timings = longArrayOf(0L, 180L, 120L, 350L)
    );

    companion object {
        fun fromId(id: String?): VibrationPreset =
            entries.firstOrNull { it.id == id } ?: DOUBLE_SHORT
    }
}

data class CustomPulseStep(
    val pauseMs: Long,
    val vibrateMs: Long
)

object PatternCodec {
    private const val MIN_PULSE_MS = 20L
    private const val MAX_DURATION_MS = 5000L

    fun toWaveformArray(steps: List<CustomPulseStep>): LongArray {
        if (steps.isEmpty()) return longArrayOf(0L, 200L)
        val result = LongArray(steps.size * 2)
        steps.forEachIndexed { index, step ->
            result[index * 2] = step.pauseMs.coerceIn(0L, MAX_DURATION_MS)
            result[index * 2 + 1] = step.vibrateMs.coerceIn(MIN_PULSE_MS, MAX_DURATION_MS)
        }
        return result
    }

    fun toSteps(timings: LongArray): List<CustomPulseStep> {
        if (timings.size < 2) return listOf(CustomPulseStep(0L, 200L))
        val steps = mutableListOf<CustomPulseStep>()
        var i = 0
        while (i + 1 < timings.size) {
            steps.add(
                CustomPulseStep(
                    pauseMs = timings[i].coerceIn(0L, MAX_DURATION_MS),
                    vibrateMs = timings[i + 1].coerceIn(MIN_PULSE_MS, MAX_DURATION_MS)
                )
            )
            i += 2
        }
        return steps.ifEmpty { listOf(CustomPulseStep(0L, 200L)) }
    }

    fun parseCsv(raw: String): LongArray? {
        val tokens = raw.split(",", ";", " ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (tokens.size < 2) return null

        val parsed = tokens.mapNotNull { token ->
            token.toLongOrNull()?.takeIf { it in 0L..MAX_DURATION_MS }
        }
        if (parsed.size != tokens.size) return null

        // Ensure at least one vibration phase >= 20ms
        val hasValidPulse = parsed.indices.any { idx -> idx % 2 == 1 && parsed[idx] >= MIN_PULSE_MS }
        if (!hasValidPulse) return null

        return parsed.toLongArray()
    }

    fun formatCsv(timings: LongArray): String = timings.joinToString(", ")

    fun totalDurationMs(timings: LongArray): Long = timings.sum()
}
