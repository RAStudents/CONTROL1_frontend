package studio.acmenra.control.feature.devices.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/**
 * Documents for an authorized company and device. The device history read API can supply thresholds as
 * a JSON object keyed by metric path, e.g. {"health.storage.usage_percent":{"warning_at":75,"critical_at":85}}.
 * Both limits are optional and inclusive, in the same units as the metric.
 */
data class DeviceHistoryDocuments(
    val events: List<String>,
    val telemetry: List<String>,
    val thresholdsJson: String? = null,
)

data class DeviceHistory(
    val events: List<DeviceEventReading>,
    val telemetry: List<DeviceTelemetryReading>,
    val thresholds: Map<String, MetricThresholds> = emptyMap(),
) {
    val latestTelemetry: DeviceTelemetryReading? get() = telemetry.firstOrNull()
}

enum class MetricSeverity { WARNING, CRITICAL }

@Serializable
data class MetricThresholds(
    @SerialName("warning_at") val warningAt: Double? = null,
    @SerialName("critical_at") val criticalAt: Double? = null,
) {
    fun severity(value: Double?): MetricSeverity? =
        when {
            value == null -> null
            criticalAt != null && value >= criticalAt -> MetricSeverity.CRITICAL
            warningAt != null && value >= warningAt -> MetricSeverity.WARNING
            else -> null
        }
}

data class DeviceEventReading(
    val id: String,
    val code: String,
    val occurredAt: Instant,
    val snapshot: EdgeHealth?,
    val performance: EdgePerformance?,
)

data class DeviceTelemetryReading(
    val capturedAt: Instant,
    val health: EdgeHealth,
    val performance: EdgePerformance?,
)

@Serializable
data class EdgeHealth(
    @SerialName("captured_at") val capturedAt: String? = null,
    val cpu: ProcessorMetrics? = null,
    val gpu: ProcessorMetrics? = null,
    val memory: MemoryMetrics? = null,
    val storage: StorageMetrics? = null,
    val network: NetworkMetrics? = null,
)

@Serializable
data class ProcessorMetrics(
    @SerialName("usage_percent") val usagePercent: Double? = null,
    @SerialName("temperature_c") val temperatureC: Double? = null,
    @SerialName("memory_usage_percent") val memoryUsagePercent: Double? = null,
)

@Serializable
data class MemoryMetrics(
    @SerialName("usage_percent") val usagePercent: Double? = null,
    @SerialName("used_mb") val usedMb: Long? = null,
    @SerialName("total_mb") val totalMb: Long? = null,
)

@Serializable
data class StorageMetrics(
    @SerialName("usage_percent") val usagePercent: Double? = null,
)

@Serializable
data class NetworkMetrics(
    @SerialName("rssi_dbm") val rssiDbm: Double? = null,
    @SerialName("latency_ms") val latencyMs: Double? = null,
)

@Serializable
data class EdgePerformance(
    @SerialName("fps_input") val inputFps: Double? = null,
    @SerialName("fps_processed") val processedFps: Double? = null,
    @SerialName("inference_latency_ms") val inferenceMs: Double? = null,
    @SerialName("capture_latency_ms") val captureMs: Double? = null,
    @SerialName("preprocess_latency_ms") val preprocessMs: Double? = null,
    @SerialName("postprocess_latency_ms") val postprocessMs: Double? = null,
    @SerialName("total_latency_ms") val totalMs: Double? = null,
)

@Serializable
internal data class EdgeDevice(
    val id: String,
)

@Serializable
internal data class EdgeEvent(
    val id: String,
    val code: String,
    @SerialName("occurred_at") val occurredAt: String,
)

@Serializable
internal data class EventDocument(
    val device: EdgeDevice,
    val event: EdgeEvent,
    @SerialName("device_snapshot") val snapshot: EdgeHealth? = null,
    val performance: EdgePerformance? = null,
)

@Serializable
internal data class TelemetryDocument(
    val device: EdgeDevice,
    @SerialName("captured_at") val capturedAt: String,
    val health: EdgeHealth,
    val performance: EdgePerformance? = null,
)

/** Adapter for scheme/event.json and scheme/telemetry.json, independent of the future read API. */
class DeviceHistoryRepository(
    private val readDocuments: suspend (companyId: String, deviceId: String) -> DeviceHistoryDocuments,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(
        companyId: String,
        deviceId: String,
    ): DeviceHistory {
        require(companyId.isNotBlank() && deviceId.isNotBlank())
        val documents = readDocuments(companyId, deviceId)
        val events =
            documents.events
                .map { json.decodeFromString<EventDocument>(it) }
                .filter { it.device.id == deviceId }
                .distinctBy { it.event.id }
                .map { (_, event, snapshot, performance) ->
                    DeviceEventReading(event.id, event.code, Instant.parse(event.occurredAt), snapshot, performance)
                }.sortedWith(compareByDescending<DeviceEventReading> { it.occurredAt }.thenBy { it.id })
        val telemetry =
            documents.telemetry
                .map { json.decodeFromString<TelemetryDocument>(it) }
                .filter { it.device.id == deviceId }
                .map { DeviceTelemetryReading(Instant.parse(it.capturedAt), it.health, it.performance) }
                .sortedByDescending { it.capturedAt }
        val thresholds =
            documents.thresholdsJson
                ?.let {
                    json.decodeFromString<Map<String, MetricThresholds>>(
                        it,
                    )
                }.orEmpty()
        return DeviceHistory(events, telemetry, thresholds)
    }
}
