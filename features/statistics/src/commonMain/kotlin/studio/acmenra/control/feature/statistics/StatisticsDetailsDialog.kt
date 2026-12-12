package studio.acmenra.control.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_content_copy

@Composable
internal fun StatisticsDetailsDialog(
    repository: StatisticsRepository,
    snapshot: String,
    request: DetailsRequest,
    companies: List<StatisticsCompany>,
    onDismiss: () -> Unit,
    onAccessLost: () -> Unit,
    onExpired: () -> Unit,
    onOpenEvent: (StatisticsEvent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val copy = rememberEventIdCopier()
    var result by remember(snapshot, request) { mutableStateOf<StatisticsDetails?>(null) }
    var attempt by remember(snapshot, request) { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var copyMessage by remember { mutableStateOf("") }
    LaunchedEffect(snapshot, request, attempt) {
        loading = true
        error = false
        try {
            val page = repository.details(snapshot, request.comparison, request.row.id, result?.nextCursor)
            result = result?.let { page.copy(events = it.events + page.events) } ?: page
        } catch (ex: CancellationException) {
            throw ex
        } catch (ex: Exception) {
            when ((ex as? StatisticsFailure)?.status) {
                403 -> onAccessLost()
                410 -> onExpired()
                else -> error = true
            }
        } finally {
            loading = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(request.row.title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                result?.let { details ->
                    item {
                        Text("${request.row.count} событий", style = MaterialTheme.typography.titleSmall)
                        if (request.row.note.isNotBlank()) Text(request.row.note)
                        if (request.row.codes.isNotEmpty()) {
                            Text(request.row.codes.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        Distribution("По дням", details.byDay)
                        Distribution("По камерам", details.byCamera)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Text("События", style = MaterialTheme.typography.titleSmall)
                    }
                    items(details.events, key = { "${it.companyId}:${it.id}" }) { event ->
                        val company = companies.firstOrNull { it.id == event.companyId }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(event.id, style = MaterialTheme.typography.bodyMedium)
                                if (company?.canOpenEvents == true) {
                                    Text(
                                        listOfNotNull(event.occurred, company.name, event.camera).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        copy(event.id)
                                        copyMessage = "ID скопирован"
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (_: Exception) {
                                        copyMessage = "Не удалось скопировать ID"
                                    }
                                }
                            }) {
                                Icon(painterResource(Res.drawable.ic_content_copy), "Копировать ID ${event.id}")
                            }
                        }
                        if (company?.canOpenEvents == true) {
                            TextButton(onClick = { onOpenEvent(event) }) { Text("Посмотреть") }
                        }
                    }
                    if (!loading && !error && details.nextCursor != null) {
                        item { TextButton(onClick = { attempt++ }) { Text("Показать ещё") } }
                    }
                }
                if (loading) item { CircularProgressIndicator() }
                if (error) {
                    item {
                        Text("Не удалось загрузить события")
                        TextButton(onClick = { attempt++ }) { Text("Повторить") }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (copyMessage.isNotEmpty()) {
                    Text(
                        copyMessage,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        },
    )
}

@Composable
private fun Distribution(
    title: String,
    rows: List<StatisticsRow>,
) {
    if (rows.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    var expanded by remember(rows) { mutableStateOf(false) }
    val visibleRows = if (expanded) rows else rows.take(5)
    visibleRows.forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            Text(countLabel(row.count), style = MaterialTheme.typography.bodySmall)
        }
    }
    if (rows.size > 5) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Свернуть" else "Показать все · ${rows.size}")
        }
    }
}
