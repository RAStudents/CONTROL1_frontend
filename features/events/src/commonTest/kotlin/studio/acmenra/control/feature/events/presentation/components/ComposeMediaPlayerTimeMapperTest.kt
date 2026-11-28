package studio.acmenra.control.feature.events.presentation.components

import kotlin.test.Test
import kotlin.test.assertEquals

class ComposeMediaPlayerTimeMapperTest {
    @Test
    fun testCurrentTimeToMillis() {
        assertEquals(0L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(0.0))
        assertEquals(1000L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(1.0))
        assertEquals(1500L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(1.5))
        assertEquals(1234L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(1.234))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(-1.0))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(Double.NaN))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.currentTimeToMillis(Double.POSITIVE_INFINITY))
    }

    @Test
    fun testDurationToMillis() {
        assertEquals(0L, ComposeMediaPlayerTimeMapper.durationToMillis(0.0))
        assertEquals(1000L, ComposeMediaPlayerTimeMapper.durationToMillis(1.0))
        assertEquals(65000L, ComposeMediaPlayerTimeMapper.durationToMillis(65.0))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.durationToMillis(-5.0))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.durationToMillis(Double.NaN))
    }

    @Test
    fun testMillisToSeconds() {
        assertEquals(0.0, ComposeMediaPlayerTimeMapper.millisToSeconds(0L))
        assertEquals(1.0, ComposeMediaPlayerTimeMapper.millisToSeconds(1000L))
        assertEquals(1.5, ComposeMediaPlayerTimeMapper.millisToSeconds(1500L))
        assertEquals(0.0, ComposeMediaPlayerTimeMapper.millisToSeconds(-500L))
    }

    @Test
    fun testMillisToSliderValue() {
        assertEquals(0f, ComposeMediaPlayerTimeMapper.millisToSliderValue(0L, 10_000L))
        assertEquals(500f, ComposeMediaPlayerTimeMapper.millisToSliderValue(5_000L, 10_000L))
        assertEquals(1000f, ComposeMediaPlayerTimeMapper.millisToSliderValue(10_000L, 10_000L))
        assertEquals(1000f, ComposeMediaPlayerTimeMapper.millisToSliderValue(15_000L, 10_000L))
        assertEquals(0f, ComposeMediaPlayerTimeMapper.millisToSliderValue(-100L, 10_000L))
        assertEquals(0f, ComposeMediaPlayerTimeMapper.millisToSliderValue(5_000L, 0L))
        assertEquals(0f, ComposeMediaPlayerTimeMapper.millisToSliderValue(5_000L, -100L))
    }

    @Test
    fun testSliderValueToMillis() {
        assertEquals(0L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(0f, 10_000L))
        assertEquals(5_000L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(500f, 10_000L))
        assertEquals(10_000L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(1000f, 10_000L))
        assertEquals(10_000L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(1200f, 10_000L))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(-100f, 10_000L))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(500f, 0L))
        assertEquals(0L, ComposeMediaPlayerTimeMapper.sliderValueToMillis(Float.NaN, 10_000L))
    }
}
