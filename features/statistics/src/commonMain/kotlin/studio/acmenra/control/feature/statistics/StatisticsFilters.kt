package studio.acmenra.control.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import studio.acmenra.control.core.ui.components.AmberDatePreset
import studio.acmenra.control.core.ui.components.AmberDateRangeDialog
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_bar_chart
import studio.acmenra.control.core.ui.generated.resources.ic_calendar
import studio.acmenra.control.core.ui.generated.resources.ic_company
import studio.acmenra.control.core.ui.generated.resources.ic_expand_more
import studio.acmenra.control.core.ui.generated.resources.ic_nav_devices
import studio.acmenra.control.core.ui.generated.resources.ic_search
import kotlin.time.Instant

internal enum class FilterKind(
    val title: String,
) {
    COMPANIES("Компании"),
    PERIOD("Период"),
    PLACES("Места и камеры"),
    TYPES("Типы событий"),
}

internal fun companyLabel(
    companies: List<StatisticsCompany>,
    ids: Set<String>,
): String =
    when {
        ids.isEmpty() -> "Выбрать компании"
        ids.size == 1 -> companies.firstOrNull { it.id in ids }?.name ?: "Компания"
        ids.size == companies.size -> "Все компании · ${ids.size}"
        else -> "Компании · ${ids.size}"
    }

internal fun comparisonLabel(
    selection: StatisticsSelection,
    companies: List<StatisticsCompany>,
): String =
    buildList {
        add(selection.period.label())
        add(companyLabel(companies, selection.companies))
        if (selection.places.isNotEmpty()) add("Места · ${selection.places.size}")
        if (selection.cameras.isNotEmpty()) add("Камеры · ${selection.cameras.size}")
        if (selection.types.isNotEmpty()) add("Типы · ${selection.types.size}")
    }.joinToString("  /  ")

internal val monthShort = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

internal fun StatisticsPeriod.label(): String {
    val start = "${from.day} ${monthShort[from.month.ordinal]}"
    val end = "${through.day} ${monthShort[through.month.ordinal]}"
    return when {
        from == through -> "$end ${through.year}"
        from.year != through.year -> "$start ${from.year} – $end ${through.year}"
        from.month == through.month -> "${from.day}–$end ${through.year}"
        else -> "$start – $end ${through.year}"
    }
}

@Composable
internal fun StatisticsFilters(
    selection: StatisticsSelection,
    companyLabel: String,
    onFilter: (FilterKind) -> Unit,
) {
    FilterControl(companyLabel, Res.drawable.ic_company) { onFilter(FilterKind.COMPANIES) }
    FilterControl(selection.period.label(), Res.drawable.ic_calendar) { onFilter(FilterKind.PERIOD) }
    val places = selection.places.size + selection.cameras.size
    FilterControl(if (places == 0) "Места и камеры" else "Места и камеры · $places", Res.drawable.ic_nav_devices) {
        onFilter(FilterKind.PLACES)
    }
    FilterControl(
        if (selection.types.isEmpty()) "Типы событий" else "Типы событий · ${selection.types.size}",
        Res.drawable.ic_bar_chart,
    ) { onFilter(FilterKind.TYPES) }
}

@Composable
internal fun FilterControl(
    label: String,
    icon: DrawableResource,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick, Modifier.widthIn(max = 270.dp)) {
        Icon(painterResource(icon), null, Modifier.size(17.dp))
        Text(
            label,
            Modifier.padding(horizontal = 7.dp).weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(painterResource(Res.drawable.ic_expand_more), null, Modifier.size(17.dp))
    }
}

@Composable
internal fun SelectionEditor(
    selection: StatisticsSelection,
    catalog: StatisticsCatalog,
    filter: FilterKind?,
    today: LocalDate,
    automatic: Boolean,
    onAutomatic: () -> Unit,
    onDismiss: () -> Unit,
    onApply: (StatisticsSelection) -> Unit,
) {
    var draft by remember(selection) { mutableStateOf(selection) }
    var inner by remember(filter) { mutableStateOf<FilterKind?>(null) }
    val active = filter ?: inner

    fun closePicker() {
        if (filter != null) onDismiss() else inner = null
    }

    fun applyPicker(value: StatisticsSelection) {
        if (filter != null) {
            onApply(value)
        } else {
            draft = value
            inner = null
        }
    }

    when (active) {
        null ->
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Сравнить с…") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatisticsFilters(draft, companyLabel(catalog.companies, draft.companies)) { inner = it }
                        if (!automatic) {
                            TextButton(onClick = onAutomatic) { Text("Вернуть предыдущий период") }
                        }
                    }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
                confirmButton = {
                    Button(enabled = draft.companies.isNotEmpty(), onClick = { onApply(draft) }) { Text("Сравнить") }
                },
            )

        FilterKind.PERIOD ->
            StatisticsCalendar(
                draft.period,
                today,
                ::closePicker,
            ) { applyPicker(draft.copy(period = it)) }

        else -> StatisticsOptionPicker(draft, catalog, active, ::closePicker, ::applyPicker)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatisticsCalendar(
    period: StatisticsPeriod,
    today: LocalDate,
    onCancel: () -> Unit,
    onApply: (StatisticsPeriod) -> Unit,
) {
    fun LocalDate.millis() = toEpochDays() * 86_400_000L

    fun Long.date() = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = period.from.millis(),
            initialSelectedEndDateMillis = period.through.millis().takeUnless { period.days == 1 },
        )
    AmberDateRangeDialog(
        dateRangePickerState = state,
        presets =
            listOf(
                AmberDatePreset("Сегодня", today.millis(), today.millis()),
                AmberDatePreset("Последние 7 дней", today.minus(6, DateTimeUnit.DAY).millis(), today.millis()),
                AmberDatePreset("Этот месяц", LocalDate(today.year, today.month, 1).millis(), today.millis()),
            ),
        requireDate = true,
        onDismissRequest = onCancel,
        onReset = { onApply(StatisticsPeriod(LocalDate(today.year, today.month, 1), today)) },
        onApply = { start, end ->
            if (start != null) onApply(StatisticsPeriod(start.date(), (end ?: start).date()))
        },
    )
}

private data class Choice(
    val id: String,
    val name: String,
    val context: String,
    val camera: Boolean = false,
)

@Composable
private fun StatisticsOptionPicker(
    initial: StatisticsSelection,
    catalog: StatisticsCatalog,
    filter: FilterKind,
    onCancel: () -> Unit,
    onApply: (StatisticsSelection) -> Unit,
) {
    var current by remember(initial) { mutableStateOf(initial) }
    var search by remember { mutableStateOf("") }
    val companies = catalog.companies.associate { it.id to it.name }

    fun StatisticsOption.context(): String = companyIds.mapNotNull(companies::get).joinToString(", ")

    fun StatisticsOption.display(): String = if (archived) "$label · архив" else label
    val choices =
        when (filter) {
            FilterKind.COMPANIES -> catalog.companies.map { Choice(it.id, it.name, "") }
            FilterKind.TYPES ->
                catalog.types
                    .filter { it.companyIds.any(current.companies::contains) }
                    .map { Choice(it.id, it.display(), it.context()) }
            else ->
                catalog.places
                    .filter { it.companyIds.any(current.companies::contains) }
                    .flatMap { place ->
                        listOf(Choice(place.id, place.display(), place.context())) +
                            catalog.cameras
                                .filter { it.parentId == place.id }
                                .map {
                                    Choice(
                                        it.id,
                                        it.display(),
                                        "${place.context()} · ${place.label}",
                                        camera = true,
                                    )
                                }
                    }
        }
    val matches = choices.filter { "${it.name} ${it.context}".contains(search.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(filter.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Поиск") },
                    leadingIcon = { Icon(painterResource(Res.drawable.ic_search), null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (matches.isEmpty()) Text("Ничего не найдено")
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(matches, key = { (if (it.camera) "camera:" else "") + it.id }) { item ->
                        val values =
                            when (filter) {
                                FilterKind.COMPANIES -> current.companies
                                FilterKind.TYPES -> current.types
                                else -> if (item.camera) current.cameras else current.places
                            }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = item.id in values, onCheckedChange = { checked ->
                                val next = if (checked) values + item.id else values - item.id
                                current =
                                    when (filter) {
                                        FilterKind.COMPANIES -> current.copy(companies = next)
                                        FilterKind.TYPES -> current.copy(types = next)
                                        else ->
                                            if (item.camera) {
                                                current.copy(
                                                    cameras = next,
                                                )
                                            } else {
                                                current.copy(places = next)
                                            }
                                    }
                            })
                            Column {
                                Text(item.name, style = MaterialTheme.typography.bodyMedium)
                                if (item.context.isNotEmpty()) {
                                    Text(item.context, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                TextButton(onClick = {
                    current =
                        when (filter) {
                            FilterKind.COMPANIES -> current.copy(companies = companies.keys)
                            FilterKind.TYPES -> current.copy(types = emptySet())
                            else -> current.copy(places = emptySet(), cameras = emptySet())
                        }
                }) { Text(if (filter == FilterKind.COMPANIES) "Все компании" else "Сбросить выбор") }
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text("Отмена") } },
        confirmButton = {
            Button(enabled = current.companies.isNotEmpty(), onClick = { onApply(current.withCatalog(catalog)) }) {
                Text("Применить")
            }
        },
    )
}
