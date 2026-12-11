package studio.acmenra.control.feature.devices.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.device_history_capture
import studio.acmenra.control.core.ui.generated.resources.device_history_cpu
import studio.acmenra.control.core.ui.generated.resources.device_history_cpu_temp
import studio.acmenra.control.core.ui.generated.resources.device_history_disk
import studio.acmenra.control.core.ui.generated.resources.device_history_fps_input
import studio.acmenra.control.core.ui.generated.resources.device_history_fps_output
import studio.acmenra.control.core.ui.generated.resources.device_history_gpu
import studio.acmenra.control.core.ui.generated.resources.device_history_gpu_temp
import studio.acmenra.control.core.ui.generated.resources.device_history_inference
import studio.acmenra.control.core.ui.generated.resources.device_history_latency
import studio.acmenra.control.core.ui.generated.resources.device_history_latest
import studio.acmenra.control.core.ui.generated.resources.device_history_no_samples
import studio.acmenra.control.core.ui.generated.resources.device_history_postprocess
import studio.acmenra.control.core.ui.generated.resources.device_history_preprocess
import studio.acmenra.control.core.ui.generated.resources.device_history_ram
import studio.acmenra.control.core.ui.generated.resources.device_history_signal
import studio.acmenra.control.core.ui.generated.resources.device_history_total
import studio.acmenra.control.core.ui.generated.resources.device_history_total_ram
import studio.acmenra.control.core.ui.generated.resources.device_history_unknown
import studio.acmenra.control.core.ui.generated.resources.device_history_used_ram
import studio.acmenra.control.core.ui.generated.resources.device_history_vram
import studio.acmenra.control.core.ui.generated.resources.device_monitoring_critical
import studio.acmenra.control.core.ui.generated.resources.device_monitoring_limit
import studio.acmenra.control.core.ui.generated.resources.device_monitoring_warning
import studio.acmenra.control.feature.devices.data.DeviceHistory
import studio.acmenra.control.feature.devices.data.DeviceTelemetryReading
import studio.acmenra.control.feature.devices.data.EdgeHealth
import studio.acmenra.control.feature.devices.data.EdgePerformance
import studio.acmenra.control.feature.devices.data.MetricSeverity
import studio.acmenra.control.feature.devices.data.MetricThresholds
import kotlin.time.Instant

internal enum class MonitoringMetric(
    val label: StringResource,
    val unit: String,
    val path: String,
    val value: (EdgeHealth?, EdgePerformance?) -> Double?,
) {
    DISK(Res.string.device_history_disk, "%", "health.storage.usage_percent", {
        health,
        _,
        ->
        health?.storage?.usagePercent
    }),
    CPU(Res.string.device_history_cpu, "%", "health.cpu.usage_percent", { health, _ -> health?.cpu?.usagePercent }),
    CPU_TEMP(Res.string.device_history_cpu_temp, "°C", "health.cpu.temperature_c", {
        health,
        _,
        ->
        health?.cpu?.temperatureC
    }),
    GPU(Res.string.device_history_gpu, "%", "health.gpu.usage_percent", { health, _ -> health?.gpu?.usagePercent }),
    GPU_TEMP(Res.string.device_history_gpu_temp, "°C", "health.gpu.temperature_c", {
        health,
        _,
        ->
        health?.gpu?.temperatureC
    }),
    VRAM(Res.string.device_history_vram, "%", "health.gpu.memory_usage_percent", {
        health,
        _,
        ->
        health?.gpu?.memoryUsagePercent
    }),
    RAM(Res.string.device_history_ram, "%", "health.memory.usage_percent", {
        health,
        _,
        ->
        health?.memory?.usagePercent
    }),
    RAM_USED(Res.string.device_history_used_ram, "MB", "health.memory.used_mb", {
        health,
        _,
        ->
        health?.memory?.usedMb?.toDouble()
    }),
    RAM_TOTAL(Res.string.device_history_total_ram, "MB", "health.memory.total_mb", {
        health,
        _,
        ->
        health?.memory?.totalMb?.toDouble()
    }),
    SIGNAL(Res.string.device_history_signal, "dBm", "health.network.rssi_dbm", {
        health,
        _,
        ->
        health?.network?.rssiDbm
    }),
    NETWORK_LATENCY(Res.string.device_history_latency, "ms", "health.network.latency_ms", {
        health,
        _,
        ->
        health?.network?.latencyMs
    }),
    INPUT_FPS(Res.string.device_history_fps_input, "FPS", "performance.fps_input", {
        _,
        performance,
        ->
        performance?.inputFps
    }),
    PROCESSED_FPS(Res.string.device_history_fps_output, "FPS", "performance.fps_processed", {
        _,
        performance,
        ->
        performance?.processedFps
    }),
    INFERENCE(Res.string.device_history_inference, "ms", "performance.inference_latency_ms", {
        _,
        performance,
        ->
        performance?.inferenceMs
    }),
    CAPTURE(Res.string.device_history_capture, "ms", "performance.capture_latency_ms", {
        _,
        performance,
        ->
        performance?.captureMs
    }),
    PREPROCESS(Res.string.device_history_preprocess, "ms", "performance.preprocess_latency_ms", {
        _,
        performance,
        ->
        performance?.preprocessMs
    }),
    POSTPROCESS(Res.string.device_history_postprocess, "ms", "performance.postprocess_latency_ms", {
        _,
        performance,
        ->
        performance?.postprocessMs
    }),
    PIPELINE_LATENCY(Res.string.device_history_total, "ms", "performance.total_latency_ms", {
        _,
        performance,
        ->
        performance?.totalMs
    }),

    ;

    companion object {
        val headline = setOf(DISK, CPU, GPU, RAM, INFERENCE)
        val health = entries.takeWhile { it != INPUT_FPS }
        val performance = entries.drop(health.size)
    }
}

internal fun monitoringColumnCount(
    widthDp: Float,
    heightDp: Float,
): Int =
    when {
        widthDp >= 1200f && widthDp >= heightDp * 2f -> 3
        widthDp >= 700f -> 2
        else -> 1
    }

internal fun rankedMonitoringMetrics(data: DeviceHistory): List<MonitoringMetric> {
    val latest = data.latestTelemetry
    return MonitoringMetric.entries
        .filter { metric ->
            metric in MonitoringMetric.headline ||
                data.telemetry.any { metric.value(it.health, it.performance) != null }
        }.sortedBy { metric ->
            val severity = data.thresholds[metric.path]?.severity(metric.value(latest?.health, latest?.performance))
            when (severity) {
                MetricSeverity.CRITICAL -> 0
                MetricSeverity.WARNING -> 1
                null -> 2
            }
        }
}

@Composable
internal fun DeviceMonitoring(
    data: DeviceHistory,
    columns: Int,
) {
    val latest = data.latestTelemetry
    if (latest == null) {
        Text(stringResource(Res.string.device_history_no_samples))
        return
    }

    val readings = remember(data.telemetry) { data.telemetry.asReversed() }
    val metrics = remember(data) { rankedMonitoringMetrics(data) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(stringResource(Res.string.device_history_latest), style = MaterialTheme.typography.titleSmall)
                Text(utcTime(latest.capturedAt.toString()), style = MaterialTheme.typography.bodySmall)
            }
        }
        items(metrics, key = { it.path }) { metric ->
            MonitoringCard(metric = metric, readings = readings, limits = data.thresholds[metric.path])
        }
    }
}

@Composable
internal fun metricValue(
    value: Number?,
    unit: String,
): String =
    value?.let { "${it.toString().removeSuffix(".0")} $unit" } ?: stringResource(Res.string.device_history_unknown)

@Composable
internal fun severityColor(severity: MetricSeverity?): Color =
    when (severity) {
        MetricSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        MetricSeverity.WARNING ->
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFFCF5C) else Color(0xFF916200)
        null -> Color.Unspecified
    }

@Composable
internal fun MonitoringCard(
    metric: MonitoringMetric,
    readings: List<DeviceTelemetryReading>,
    limits: MetricThresholds?,
) {
    val points =
        remember(readings, metric) {
            readings.map { reading ->
                MetricPoint(reading.capturedAt.toEpochMilliseconds(), metric.value(reading.health, reading.performance))
            }
        }
    val latest = points.lastOrNull()?.value
    val severity = limits?.severity(latest)
    val color = severityColor(severity).takeOrElse { MaterialTheme.colorScheme.onSurface }
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = 154.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(metric.label), style = MaterialTheme.typography.titleSmall)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth >= 350.dp) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonitoringValue(latest, metric.unit, color, severity, limits, Modifier.weight(1f))
                        MonitoringChart(points, limits, Modifier.weight(2f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonitoringValue(latest, metric.unit, color, severity, limits)
                        MonitoringChart(points, limits, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitoringValue(
    value: Double?,
    unit: String,
    color: Color,
    severity: MetricSeverity?,
    limits: MetricThresholds?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(metricValue(value, unit), style = MaterialTheme.typography.headlineSmall, color = color)
        if (severity !=
            null
        ) {
            Text(stringResource(severity.label()), style = MaterialTheme.typography.labelMedium, color = color)
        }
        limits?.warningAt?.let { LimitLabel(MetricSeverity.WARNING, it, unit) }
        limits?.criticalAt?.let { LimitLabel(MetricSeverity.CRITICAL, it, unit) }
    }
}

private fun MetricSeverity.label(): StringResource =
    when (this) {
        MetricSeverity.WARNING -> Res.string.device_monitoring_warning
        MetricSeverity.CRITICAL -> Res.string.device_monitoring_critical
    }

@Composable
private fun LimitLabel(
    severity: MetricSeverity,
    at: Double,
    unit: String,
) {
    Text(
        stringResource(Res.string.device_monitoring_limit, stringResource(severity.label()), metricValue(at, unit)),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private data class MetricPoint(
    val time: Long,
    val value: Double?,
)

@Composable
private fun MonitoringChart(
    points: List<MetricPoint>,
    limits: MetricThresholds?,
    modifier: Modifier = Modifier,
) {
    val values = remember(points) { points.mapNotNull { it.value } }
    if (values.isEmpty()) return
    val normal = MaterialTheme.colorScheme.tertiary
    val warning = severityColor(MetricSeverity.WARNING)
    val critical = severityColor(MetricSeverity.CRITICAL)
    val guide = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val low = values.min()
            val high = values.max()
            val margin = if (high == low) maxOf(kotlin.math.abs(low) * 0.05, 0.1) else (high - low) * 0.1
            val lower = low - margin
            val upper = high + margin
            val inset = 4.dp.toPx()
            val width = (size.width - 2 * inset).coerceAtLeast(0f)
            val height = (size.height - 2 * inset).coerceAtLeast(0f)
            val duration = (points.last().time - points.first().time).coerceAtLeast(1L).toDouble()
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))

            fun y(value: Double): Float = inset + ((upper - value) / (upper - lower)).toFloat() * height

            fun x(time: Long): Float = inset + ((time - points.first().time) / duration).toFloat() * width

            fun color(value: Double): Color =
                when (limits?.severity(value)) {
                    MetricSeverity.CRITICAL -> critical
                    MetricSeverity.WARNING -> warning
                    null -> normal
                }

            for (fraction in listOf(0f, 0.5f, 1f)) {
                val lineY = inset + height * fraction
                drawLine(guide, Offset(inset, lineY), Offset(inset + width, lineY), strokeWidth = 1.dp.toPx())
            }
            limits?.warningAt?.takeIf { it in lower..upper }?.let {
                drawLine(
                    warning.copy(alpha = 0.65f),
                    Offset(inset, y(it)),
                    Offset(inset + width, y(it)),
                    1.dp.toPx(),
                    pathEffect = dash,
                )
            }
            limits?.criticalAt?.takeIf { it in lower..upper }?.let {
                drawLine(
                    critical.copy(alpha = 0.65f),
                    Offset(inset, y(it)),
                    Offset(inset + width, y(it)),
                    1.dp.toPx(),
                    pathEffect = dash,
                )
            }
            points.zipWithNext().forEach { (previous, next) ->
                val start = previous.value ?: return@forEach
                val end = next.value ?: return@forEach
                drawLine(
                    normal,
                    Offset(x(previous.time), y(start)),
                    Offset(x(next.time), y(end)),
                    2.dp.toPx(),
                    StrokeCap.Round,
                )
            }
            points.forEachIndexed { index, point ->
                val value = point.value ?: return@forEachIndexed
                val radius = if (index == points.lastIndex) 3.5.dp else 2.dp
                drawCircle(color(value), radius.toPx(), Offset(x(point.time), y(value)))
            }
        }
        val firstTime = Instant.fromEpochMilliseconds(points.first().time).toString()
        val lastTime = Instant.fromEpochMilliseconds(points.last().time).toString()
        val sameDay = firstTime.substringBefore('T') == lastTime.substringBefore('T')
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (firstTime != lastTime) ChartTime(firstTime, sameDay)
            ChartTime(lastTime, sameDay)
        }
    }
}

@Composable
private fun ChartTime(
    iso: String,
    sameDay: Boolean,
) {
    val time = if (sameDay) iso.substringAfter('T').take(5) else iso.take(16).replace('T', ' ')
    Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
