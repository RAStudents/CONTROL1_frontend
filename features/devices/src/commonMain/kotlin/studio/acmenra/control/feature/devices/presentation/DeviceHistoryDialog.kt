package studio.acmenra.control.feature.devices.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.device_history_close
import studio.acmenra.control.core.ui.generated.resources.device_history_disk_reading
import studio.acmenra.control.core.ui.generated.resources.device_history_events
import studio.acmenra.control.core.ui.generated.resources.device_history_failed
import studio.acmenra.control.core.ui.generated.resources.device_history_health
import studio.acmenra.control.core.ui.generated.resources.device_history_no_events
import studio.acmenra.control.core.ui.generated.resources.device_history_no_samples
import studio.acmenra.control.core.ui.generated.resources.device_history_no_snapshot
import studio.acmenra.control.core.ui.generated.resources.device_history_performance
import studio.acmenra.control.core.ui.generated.resources.device_history_samples
import studio.acmenra.control.core.ui.generated.resources.device_history_snapshot
import studio.acmenra.control.core.ui.generated.resources.devices_retry
import studio.acmenra.control.core.ui.generated.resources.ic_expand_less
import studio.acmenra.control.core.ui.generated.resources.ic_expand_more
import studio.acmenra.control.feature.devices.data.DeviceHistory
import studio.acmenra.control.feature.devices.data.DeviceHistoryRepository
import studio.acmenra.control.feature.devices.data.EdgeHealth
import studio.acmenra.control.feature.devices.data.EdgePerformance
import studio.acmenra.control.feature.devices.data.MetricThresholds
import studio.acmenra.control.feature.devices.domain.model.DeviceItem

private enum class HistoryTab(
    val label: StringResource,
) {
    HEALTH(Res.string.device_history_health),
    EVENTS(Res.string.device_history_events),
    READINGS(Res.string.device_history_samples),
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DeviceHistoryDialog(
    companyId: String,
    device: DeviceItem,
    repository: DeviceHistoryRepository,
    onDismiss: () -> Unit,
) {
    var history by remember { mutableStateOf<DeviceHistory?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf(HistoryTab.HEALTH) }
    LaunchedEffect(companyId, device.id, repository, attempt) {
        failed = false
        try {
            history = repository.load(companyId, device.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            val columns = monitoringColumnCount(maxWidth.value, maxHeight.value)
            val dialogWidth =
                when (columns) {
                    3 -> 1440.dp
                    2 -> 1024.dp
                    else -> 560.dp
                }
            val padding = if (columns == 1) 16.dp else 24.dp
            Surface(
                modifier =
                    Modifier
                        .padding(horizontal = 12.dp)
                        .widthIn(max = dialogWidth)
                        .fillMaxWidth()
                        .heightIn(max = 1000.dp)
                        .fillMaxHeight(0.92f),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(device.name, style = MaterialTheme.typography.headlineSmall)
                    val data = history
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when {
                            failed -> {
                                Text(stringResource(Res.string.device_history_failed))
                                TextButton(onClick = { attempt++ }) { Text(stringResource(Res.string.devices_retry)) }
                            }
                            data == null -> LoadingIndicator()
                            else -> {
                                SecondaryTabRow(selectedTabIndex = tab.ordinal, containerColor = Color.Transparent) {
                                    HistoryTab.entries.forEach { option ->
                                        Tab(
                                            selected = tab == option,
                                            onClick = { tab = option },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                text = stringResource(option.label),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                                style = MaterialTheme.typography.labelLarge,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                                key(tab) { DeviceHistoryContent(tab, data, columns) }
                            }
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(Res.string.device_history_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceHistoryContent(
    tab: HistoryTab,
    data: DeviceHistory,
    columns: Int,
) {
    if (tab == HistoryTab.HEALTH) {
        DeviceMonitoring(data, columns)
        return
    }

    var expandedEvent by remember { mutableStateOf<String?>(null) }
    var expandedReading by remember { mutableStateOf<Int?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (tab) {
            HistoryTab.HEALTH -> Unit
            HistoryTab.EVENTS -> {
                if (data.events.isEmpty()) item { Text(stringResource(Res.string.device_history_no_events)) }
                items(data.events, key = { it.id }) { event ->
                    val expanded = expandedEvent == event.id
                    HistoryRecord(
                        title = event.code,
                        subtitle = utcTime(event.occurredAt.toString()),
                        expanded = expanded,
                        onToggle = { expandedEvent = if (expanded) null else event.id },
                    ) {
                        val snapshot = event.snapshot
                        if (snapshot == null) {
                            Text(stringResource(Res.string.device_history_no_snapshot))
                        } else {
                            Text(
                                stringResource(Res.string.device_history_snapshot),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            snapshot.capturedAt?.let { Text(utcTime(it)) }
                            HealthMetrics(snapshot, null, data.thresholds)
                        }
                        event.performance?.let { PerformanceMetrics(it, data.thresholds) }
                    }
                }
            }
            HistoryTab.READINGS -> {
                if (data.telemetry.isEmpty()) item { Text(stringResource(Res.string.device_history_no_samples)) }
                items(data.telemetry.size) { index ->
                    val reading = data.telemetry[index]
                    val expanded = expandedReading == index
                    HistoryRecord(
                        title = utcTime(reading.capturedAt.toString()),
                        subtitle =
                            stringResource(
                                Res.string.device_history_disk_reading,
                                metricValue(reading.health.storage?.usagePercent, "%"),
                            ),
                        expanded = expanded,
                        onToggle = { expandedReading = if (expanded) null else index },
                    ) { HealthMetrics(reading.health, reading.performance, data.thresholds) }
                }
            }
        }
    }
}

internal fun utcTime(value: String): String = value.replace('T', ' ').replace("Z", " UTC")

@Composable
private fun HistoryRecord(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
                Icon(
                    painter =
                        painterResource(
                            if (expanded) Res.drawable.ic_expand_less else Res.drawable.ic_expand_more,
                        ),
                    contentDescription = null,
                )
            }
            if (expanded) content()
        }
    }
}

@Composable
private fun HealthMetrics(
    health: EdgeHealth,
    performance: EdgePerformance?,
    thresholds: Map<String, MetricThresholds>,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MonitoringMetric.health.forEach { metric ->
            Metric(metric, metric.value(health, null), thresholds[metric.path])
        }
        performance?.let { PerformanceMetrics(it, thresholds) }
    }
}

@Composable
private fun PerformanceMetrics(
    performance: EdgePerformance,
    thresholds: Map<String, MetricThresholds>,
) {
    Text(stringResource(Res.string.device_history_performance), style = MaterialTheme.typography.titleSmall)
    MonitoringMetric.performance.forEach { metric ->
        val value = metric.value(null, performance)
        if (value != null) Metric(metric, value, thresholds[metric.path])
    }
}

@Composable
private fun Metric(
    metric: MonitoringMetric,
    value: Double?,
    thresholds: MetricThresholds?,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(metric.label), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = metricValue(value, metric.unit),
            style = MaterialTheme.typography.labelLarge,
            color = severityColor(thresholds?.severity(value)).takeOrElse { MaterialTheme.colorScheme.onSurface },
        )
    }
}
