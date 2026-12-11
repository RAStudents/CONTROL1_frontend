package studio.acmenra.control.feature.devices.presentation

import studio.acmenra.control.feature.devices.data.DeviceHistory
import studio.acmenra.control.feature.devices.data.DeviceTelemetryReading
import studio.acmenra.control.feature.devices.data.EdgeHealth
import studio.acmenra.control.feature.devices.data.MemoryMetrics
import studio.acmenra.control.feature.devices.data.MetricThresholds
import studio.acmenra.control.feature.devices.data.ProcessorMetrics
import studio.acmenra.control.feature.devices.data.StorageMetrics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DeviceMonitoringTest {
    @Test
    fun usesTwoColumnsForDesktopAndThreeForUltrawide() {
        assertEquals(1, monitoringColumnCount(390f, 680f))
        assertEquals(2, monitoringColumnCount(1280f, 720f))
        assertEquals(2, monitoringColumnCount(1920f, 1080f))
        assertEquals(3, monitoringColumnCount(1720f, 720f))
    }

    @Test
    fun ranksCriticalThenWarningThenNormalUsingTheLatestReading() {
        val history =
            DeviceHistory(
                events = emptyList(),
                telemetry =
                    listOf(
                        DeviceTelemetryReading(
                            capturedAt = Instant.parse("2026-09-16T18:12:00Z"),
                            health =
                                EdgeHealth(
                                    storage = StorageMetrics(25.0),
                                    cpu = ProcessorMetrics(75.0),
                                    memory = MemoryMetrics(96.0),
                                ),
                            performance = null,
                        ),
                        DeviceTelemetryReading(
                            capturedAt = Instant.parse("2026-09-16T18:11:00Z"),
                            health = EdgeHealth(storage = StorageMetrics(99.0)),
                            performance = null,
                        ),
                    ),
                thresholds =
                    listOf(MonitoringMetric.DISK, MonitoringMetric.CPU, MonitoringMetric.RAM)
                        .associate { it.path to MetricThresholds(warningAt = 70.0, criticalAt = 90.0) },
            )

        assertEquals(
            listOf(MonitoringMetric.RAM, MonitoringMetric.CPU, MonitoringMetric.DISK),
            rankedMonitoringMetrics(history).take(3),
        )
    }
}
