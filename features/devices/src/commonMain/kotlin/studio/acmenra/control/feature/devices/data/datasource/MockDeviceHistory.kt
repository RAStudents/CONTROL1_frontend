package studio.acmenra.control.feature.devices.data.datasource

import kotlinx.serialization.json.Json
import studio.acmenra.control.feature.devices.data.DeviceHistoryDocuments
import studio.acmenra.control.feature.devices.data.DeviceHistoryRepository
import studio.acmenra.control.feature.devices.data.EdgeDevice
import studio.acmenra.control.feature.devices.data.EdgeEvent
import studio.acmenra.control.feature.devices.data.EdgeHealth
import studio.acmenra.control.feature.devices.data.EdgePerformance
import studio.acmenra.control.feature.devices.data.EventDocument
import studio.acmenra.control.feature.devices.data.MemoryMetrics
import studio.acmenra.control.feature.devices.data.MetricThresholds
import studio.acmenra.control.feature.devices.data.NetworkMetrics
import studio.acmenra.control.feature.devices.data.ProcessorMetrics
import studio.acmenra.control.feature.devices.data.StorageMetrics
import studio.acmenra.control.feature.devices.data.TelemetryDocument
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

internal fun mockDeviceHistoryRepository(): DeviceHistoryRepository {
    val thresholds =
        mapOf(
            "health.storage.usage_percent" to MetricThresholds(warningAt = 75.0, criticalAt = 85.0),
            "health.cpu.usage_percent" to MetricThresholds(warningAt = 70.0, criticalAt = 90.0),
            "health.cpu.temperature_c" to MetricThresholds(warningAt = 75.0, criticalAt = 90.0),
            "health.gpu.usage_percent" to MetricThresholds(warningAt = 85.0, criticalAt = 95.0),
            "health.memory.usage_percent" to MetricThresholds(warningAt = 75.0, criticalAt = 90.0),
            "health.network.latency_ms" to MetricThresholds(warningAt = 50.0, criticalAt = 100.0),
        )
    val thresholdsJson = Json.encodeToString(thresholds)
    val health =
        EdgeHealth(
            cpu = ProcessorMetrics(usagePercent = 54.2, temperatureC = 58.6),
            gpu = ProcessorMetrics(usagePercent = 79.4, temperatureC = 65.2, memoryUsagePercent = 63.4),
            memory = MemoryMetrics(usagePercent = 70.0, usedMb = 5734, totalMb = 8192),
            storage = StorageMetrics(usagePercent = 62.4),
            network = NetworkMetrics(rssiDbm = -61.0, latencyMs = 18.4),
        )
    val performance = EdgePerformance(inputFps = 30.0, processedFps = 28.7, inferenceMs = 42.7)
    return DeviceHistoryRepository { companyId, deviceId ->
        val device = EdgeDevice(deviceId)
        val now = Clock.System.now()
        val readings =
            listOf(62.1, 62.4, 69.8, 77.0, 76.2, 81.4, 88.4).mapIndexed { index, disk ->
                val cpu = listOf(45.2, 52.3, 83.1, 61.2, 53.8, 66.0, 74.2)[index]
                TelemetryDocument(
                    device = device,
                    capturedAt = (now - (2 + 5 * (6 - index)).minutes).toString(),
                    health =
                        health.copy(
                            cpu = health.cpu?.copy(usagePercent = cpu, temperatureC = 44.0 + cpu * 0.25),
                            storage = StorageMetrics(usagePercent = disk),
                            network = health.network?.copy(latencyMs = 14.0 + cpu * 0.1),
                        ),
                    performance = performance.copy(inferenceMs = 20.0 + cpu * 0.3),
                )
            }
        val eventTime = (now - 7.minutes).toString()
        val events =
            listOf(
                EventDocument(
                    device = device,
                    event = EdgeEvent("$companyId-$deviceId-1", "person_detected", eventTime),
                    snapshot = health.copy(capturedAt = eventTime, storage = StorageMetrics(usagePercent = 62.1)),
                    performance = performance,
                ),
                EventDocument(
                    device = device,
                    event = EdgeEvent("$companyId-$deviceId-2", "ppe_missing", (now - 25.minutes).toString()),
                ),
            )
        DeviceHistoryDocuments(
            events = events.map { Json.encodeToString(it) },
            telemetry = readings.map { Json.encodeToString(it) },
            thresholdsJson = thresholdsJson,
        )
    }
}
