package studio.acmenra.control.feature.events.presentation.components

import kotlin.math.roundToLong

internal object ComposeMediaPlayerTimeMapper {
    fun currentTimeToMillis(currentTimeSeconds: Double): Long =
        currentTimeSeconds
            .takeIf { it.isFinite() && it > 0.0 }
            ?.let { (it * 1_000.0).roundToLong() }
            ?: 0L

    fun durationToMillis(durationSeconds: Double): Long =
        durationSeconds
            .takeIf { it.isFinite() && it > 0.0 }
            ?.let { (it * 1_000.0).roundToLong() }
            ?: 0L

    fun millisToSeconds(millis: Long): Double = if (millis <= 0L) 0.0 else millis.toDouble() / 1_000.0

    fun millisToSliderValue(
        positionMs: Long,
        durationMs: Long,
    ): Float =
        if (durationMs <= 0L || positionMs <= 0L) {
            0f
        } else {
            (positionMs.toDouble() * 1_000.0 / durationMs.toDouble())
                .toFloat()
                .coerceIn(0f, 1_000f)
        }

    fun sliderValueToMillis(
        sliderValue: Float,
        durationMs: Long,
    ): Long {
        if (durationMs <= 0L || sliderValue.isNaN() || sliderValue <= 0f) return 0L
        val clamped = sliderValue.coerceIn(0f, 1_000f)
        return (clamped.toDouble() * durationMs / 1_000.0)
            .roundToLong()
            .coerceIn(0L, durationMs)
    }
}
