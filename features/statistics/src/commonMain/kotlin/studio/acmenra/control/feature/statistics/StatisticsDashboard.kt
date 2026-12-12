package studio.acmenra.control.feature.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_chevron_right
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
internal fun StatisticsCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = if (highlight) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = if (highlight) colors.onPrimaryContainer else colors.onSurface,
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
internal fun StatisticsOverview(
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
    wide: Boolean,
    onReset: (Boolean) -> Unit,
) {
    val hasScores = canShowScores(query, snapshot)
    val canInterpret =
        query.primary.sameScope(query.comparison) &&
            snapshot.primary.coverage == Coverage.COMPLETE &&
            snapshot.comparison.coverage == Coverage.COMPLETE
    val summary: @Composable (Modifier) -> Unit = {
        val primary = snapshot.primary
        val second = snapshot.comparison
        CountCard(it, query, primary, second, snapshot)
    }
    val scores: @Composable (Modifier, Modifier) -> Unit = { first, second ->
        ScoreCard(first, "Безопасность", snapshot.primary.safety, snapshot.comparison.safety, canInterpret)
        ScoreCard(second, "Качество", snapshot.primary.quality, snapshot.comparison.quality, canInterpret)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (wide && hasScores) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                summary(Modifier.weight(1.35f).fillMaxHeight())
                scores(Modifier.weight(1f).fillMaxHeight(), Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            summary(Modifier.fillMaxWidth())
        }
        listOf(false to snapshot.primary, true to snapshot.comparison).forEach { (comparison, totals) ->
            val prefix = if (comparison) "Сравнение" else "Основной период"
            when (totals.coverage) {
                Coverage.COMPLETE -> Unit
                Coverage.PARTIAL -> {
                    val companyCount = if (comparison) query.comparison.companies.size else query.primary.companies.size
                    val coverage = "${totals.reportingCompanies} из $companyCount компаний передали данные."
                    StatusCard(prefix, "Неполное наблюдение. $coverage")
                }
                Coverage.NOT_OBSERVED -> StatusCard(prefix, "За этот период данных нет.")
                Coverage.NO_MATCHES ->
                    StatusCard(
                        prefix,
                        "По выбранным фильтрам событий нет.",
                        "Сбросить фильтры",
                    ) { onReset(comparison) }
            }
        }
    }
}

internal fun canShowScores(
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
): Boolean =
    query.primary.types.isEmpty() &&
        query.comparison.types.isEmpty() &&
        listOf(
            snapshot.primary.safety,
            snapshot.primary.quality,
            snapshot.comparison.safety,
            snapshot.comparison.quality,
        ).any { it != null }

@Composable
internal fun StatisticsScoreCards(
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
) {
    val comparable =
        query.primary.sameScope(query.comparison) &&
            snapshot.primary.coverage == Coverage.COMPLETE &&
            snapshot.comparison.coverage == Coverage.COMPLETE
    val cards: @Composable (Modifier) -> Unit = {
        ScoreCard(it, "Безопасность", snapshot.primary.safety, snapshot.comparison.safety, comparable)
        ScoreCard(it, "Качество", snapshot.primary.quality, snapshot.comparison.quality, comparable)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 340.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { cards(Modifier.weight(1f)) }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { cards(Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun CountCard(
    modifier: Modifier,
    query: StatisticsQuery,
    first: StatisticsTotals,
    second: StatisticsTotals,
    snapshot: StatisticsSnapshot,
) {
    StatisticsCard(modifier, highlight = true) {
        Text("Всего событий", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                first.total?.let(::countLabel) ?: "—",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Medium,
            )
            Text(
                second.total?.let { "сравнение · ${countLabel(it)}" } ?: "Нет данных для сравнения",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(bottom = 5.dp).weight(1f, fill = false),
            )
        }
        Text(query.primary.period.label(), style = MaterialTheme.typography.bodySmall)
        snapshot.comparableDelta(query)?.let { (delta, percentage) ->
            val percent = percentage?.let { " · ${if (it > 0) "+" else ""}${decimal(it)}%" }.orEmpty()
            val days = snapshot.comparableDays
            val periodLabel =
                when {
                    days % 100 in 11..14 -> "$days сопоставимых дней"
                    days % 10 == 1 -> "$days сопоставимый день"
                    days % 10 in 2..4 -> "$days сопоставимых дня"
                    else -> "$days сопоставимых дней"
                }
            Text(
                if (delta ==
                    0
                ) {
                    "Без изменений за $periodLabel"
                } else {
                    "${signedNumber(delta)} событий$percent за $periodLabel"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (query.primary.period.days != query.comparison.period.days && first.total != null && second.total != null) {
            val daily = decimal(first.total.toDouble() / query.primary.period.days)
            val other = decimal(second.total.toDouble() / query.comparison.period.days)
            Text("$daily и $other в день", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ScoreCard(
    modifier: Modifier,
    title: String,
    first: StatisticsScore?,
    second: StatisticsScore?,
    canInterpret: Boolean,
) {
    val normalized = scoreUsesVolume(first, second)

    fun StatisticsScore.number(): Double? =
        points?.takeIf { complete }?.let { if (normalized) it / requireNotNull(volume) else it }
    val value = first?.number()
    val benchmark = second?.number()
    StatisticsCard(modifier) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(value?.let(::decimal) ?: "Оценка недоступна", style = MaterialTheme.typography.headlineSmall)
        val unit =
            when (first?.unit) {
                "ч" -> "час наблюдения"
                else -> first?.unit
            }
        if (value != null || benchmark != null) {
            Text(if (normalized) "Баллы на $unit" else "Баллы за период", style = MaterialTheme.typography.bodySmall)
        }
        Text(
            "Сравнение · ${benchmark?.let(::decimal) ?: "Оценка недоступна"}",
            style = MaterialTheme.typography.bodySmall,
        )
        if (canInterpret && normalized && value != null && benchmark != null) {
            val label =
                when {
                    decimal(value) == decimal(benchmark) -> "Без изменений"
                    value < benchmark -> "Улучшилось"
                    else -> "Ухудшилось"
                }
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun TrendCard(
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
    modifier: Modifier = Modifier,
) {
    val primaryHourly = query.primary.period.days == 1
    val comparisonHourly = query.comparison.period.days == 1
    val primary =
        TrendSeries(
            "Основной период · ${query.primary.period.label()}",
            if (primaryHourly) snapshot.primary.hourly else snapshot.primary.daily,
            MaterialTheme.colorScheme.primary,
        )
    val comparison =
        TrendSeries(
            "Сравнение · ${query.comparison.period.label()}",
            if (comparisonHourly) snapshot.comparison.hourly else snapshot.comparison.daily,
            MaterialTheme.colorScheme.tertiary,
        )
    if (primaryHourly == comparisonHourly) {
        TrendPlot(listOf(primary, comparison), primaryHourly, modifier)
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrendPlot(listOf(primary), primaryHourly)
            TrendPlot(listOf(comparison), comparisonHourly)
        }
    }
}

private data class TrendSeries(
    val label: String,
    val points: List<StatisticsPoint>,
    val color: Color,
)

@Composable
private fun TrendPlot(
    series: List<TrendSeries>,
    hourly: Boolean,
    modifier: Modifier = Modifier,
) {
    val hourIndices = if (hourly) series.map { it.points.hourlyIndex() } else emptyList()
    val hourKeys = hourIndices.flatMap { it.keys }.toSet()
    val axis = if (hourly) hourlyAxis(hourKeys) else emptyList()

    fun Map<StatisticsHour, StatisticsPoint>.aligned() =
        axis.map { hour ->
            val point = this[hour]
            val repeated = StatisticsHour(hour.hour, 2) in hourKeys
            val label = hour.label(repeated)
            when {
                point == null -> StatisticsPoint(label)
                repeated -> {
                    val suffix = label.substringAfter(' ')
                    if (point.label.endsWith(suffix)) point else point.copy(label = "${point.label} $suffix")
                }
                else -> point
            }
        }

    val plot = if (hourly) series.zip(hourIndices) { line, index -> line.copy(points = index.aligned()) } else series
    val steps = plot.maxOf { it.points.size }
    val highest = plot.flatMap { it.points }.mapNotNull { it.count }.maxOrNull() ?: return
    val tick = ceil(highest.coerceAtLeast(4) / 4.0).toInt()
    val scale = tick * 4
    var selected by remember(plot) { mutableIntStateOf(-1) }
    val grid = MaterialTheme.colorScheme.outlineVariant

    StatisticsCard(modifier) {
        Text("Динамика событий", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            plot.forEach { Legend(it.color, it.label) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(
                Modifier.width(36.dp).height(160.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                (4 downTo 0).forEach { value ->
                    Text(countLabel(value * tick), style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(Modifier.weight(1f)) {
                Canvas(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .semantics { contentDescription = "График количества событий по периодам" }
                            .pointerInput(steps) {
                                detectTapGestures { point ->
                                    selected = (point.x / size.width * (steps - 1)).roundToInt().coerceIn(0, steps - 1)
                                }
                            },
                ) {
                    fun x(index: Int) = if (steps <= 1) size.width * 0.5f else index * size.width / (steps - 1)

                    fun y(value: Int) = size.height - 4.dp.toPx() - value * (size.height - 8.dp.toPx()) / scale
                    repeat(5) { line ->
                        val height = y(line * tick)
                        drawLine(grid, Offset(0f, height), Offset(size.width, height), strokeWidth = 1.dp.toPx())
                    }
                    if (selected >= 0) {
                        drawLine(
                            grid,
                            Offset(x(selected), 0f),
                            Offset(x(selected), size.height),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                    plot.asReversed().forEach { (_, points, color) ->
                        points.forEachIndexed { index, point ->
                            val current = point.count ?: return@forEachIndexed
                            val offset = Offset(x(index), y(current))
                            val previous = points.getOrNull(index - 1)?.count
                            if (previous != null) {
                                drawLine(color, Offset(x(index - 1), y(previous)), offset, strokeWidth = 2.5.dp.toPx())
                            }
                            val isolated = previous == null && points.getOrNull(index + 1)?.count == null
                            if (index == selected || hourly || steps <= 24 || isolated) {
                                drawCircle(color, if (index == selected) 4.dp.toPx() else 2.dp.toPx(), offset)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val markers = (0..4).map { (it * (steps - 1) / 4).coerceAtLeast(0) }.distinct()
                    markers.forEach { index ->
                        Text(
                            if (hourly) axis[index].label(false).substringBefore(' ') else "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        if (selected >= 0) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                plot.forEach { line ->
                    line.points.getOrNull(selected)?.let {
                        Legend(line.color, "${it.label} · ${it.count?.let(::countLabel) ?: "—"}")
                    }
                }
            }
        } else {
            Text(if (hourly) "Местное время" else "День периода", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun Legend(
    color: Color,
    label: String,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun StatisticsDetailCards(
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
    group: StatisticsGroup,
    setGroup: (StatisticsGroup) -> Unit,
    showReview: Boolean,
    onRow: (Boolean, StatisticsRow) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BreakdownCard(Modifier.fillMaxWidth(), snapshot, group, setGroup, onRow)
        if (showReview) ReviewCard(Modifier.fillMaxWidth(), query, snapshot)
    }
}

@Composable
private fun BreakdownCard(
    modifier: Modifier,
    snapshot: StatisticsSnapshot,
    group: StatisticsGroup,
    setGroup: (StatisticsGroup) -> Unit,
    onRow: (Boolean, StatisticsRow) -> Unit,
) {
    var comparison by remember { mutableStateOf(false) }
    var expanded by remember(group, comparison) { mutableStateOf(false) }
    val totals = if (comparison) snapshot.comparison else snapshot.primary
    val rows = totals.breakdown[group].orEmpty()
    val max = (rows.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    StatisticsCard(modifier) {
        Text("Типы и места", style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(
                StatisticsGroup.TYPES to "Типы",
                StatisticsGroup.PLACES to "Места",
                StatisticsGroup.COMBINATIONS to "Тип и место",
            ).forEach { (option, label) ->
                FilterChip(group == option, { setGroup(option) }, label = { Text(label) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            FilterChip(!comparison, { comparison = false }, label = { Text("Основной период") })
            FilterChip(comparison, { comparison = true }, label = { Text("Сравнение") })
        }
        if (rows.isEmpty()) Text("Нет событий для разбивки.", style = MaterialTheme.typography.bodyMedium)
        rows.take(if (expanded) rows.size else 5).forEach { row ->
            Column(
                modifier = Modifier.fillMaxWidth().clickable { onRow(comparison, row) }.padding(vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(row.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (row.note.isNotBlank()) Text(row.note, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(countLabel(row.count), fontWeight = FontWeight.SemiBold)
                    Icon(painterResource(Res.drawable.ic_chevron_right), "Открыть детализацию", Modifier.size(18.dp))
                }
                Box(
                    Modifier
                        .widthIn(max = 540.dp)
                        .fillMaxWidth(row.count.toFloat() / max)
                        .height(5.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.58f), CircleShape),
                )
            }
        }
        if (rows.size > 5) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Свернуть" else "Показать все")
            }
        }
        if (totals.erroneous > 0) {
            Text(
                "Исключены события с отметкой об ошибке · ${countLabel(totals.erroneous)}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
internal fun ReviewCard(
    modifier: Modifier,
    query: StatisticsQuery,
    snapshot: StatisticsSnapshot,
) {
    StatisticsCard(modifier) {
        Text("Просмотр командой", style = MaterialTheme.typography.titleLarge)
        Text("Статус на сегодня", style = MaterialTheme.typography.bodySmall)
        listOf(query.primary.period to snapshot.primary, query.comparison.period to snapshot.comparison)
            .forEachIndexed { index, (period, totals) ->
                if (index == 1) HorizontalDivider(Modifier.padding(vertical = 5.dp))
                Text(period.label(), style = MaterialTheme.typography.labelLarge)
                if (totals.total == null) {
                    Text("Нет данных")
                } else {
                    val known = totals.reviewed + totals.pending
                    val percent = (totals.reviewed * 100.0 / known.coerceAtLeast(1)).roundToInt()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (percent > 0) {
                            Box(
                                Modifier
                                    .weight(
                                        percent.toFloat(),
                                    ).height(9.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                            )
                        }
                        if (percent < 100) {
                            Box(
                                Modifier
                                    .weight((100 - percent).toFloat())
                                    .height(9.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                            )
                        }
                    }
                    Text("Просмотрено · ${countLabel(totals.reviewed)}" + if (known > 0) " ($percent%)" else "")
                    Text(
                        "Ожидает просмотра · ${countLabel(totals.pending)}" +
                            if (known > 0) " (${100 - percent}%)" else "",
                    )
                    if (totals.unknownReview > 0) {
                        Text("Статус неизвестен · ${totals.unknownReview}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
    }
}

internal fun countLabel(value: Int): String =
    value
        .toString()
        .reversed()
        .chunked(3)
        .joinToString(" ")
        .reversed()

private fun signedNumber(number: Int): String = if (number > 0) "+$number" else number.toString()

internal fun decimal(value: Double): String {
    val hundredths = (value * 100).roundToInt()
    val formatted = (hundredths / 100.0).toString().removeSuffix(".0")
    return formatted.replace('.', ',')
}
