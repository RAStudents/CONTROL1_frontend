package studio.acmenra.control.feature.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.painterResource
import studio.acmenra.control.core.ui.components.ObserveScreenVisibility
import studio.acmenra.control.core.ui.components.ProvideTopBar
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_download
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@Composable
fun StatisticsScreen(
    repository: StatisticsRepository,
    initialCompany: String?,
    onOpenEvent: (StatisticsEvent) -> Unit,
    modifier: Modifier = Modifier,
    accessRevision: Any? = null,
    useAppBar: Boolean = true,
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var catalog by remember(repository, initialCompany) { mutableStateOf<StatisticsCatalog?>(null) }
    var primary by remember(repository, initialCompany) { mutableStateOf<StatisticsSelection?>(null) }
    var manualComparison by remember(repository, initialCompany) { mutableStateOf<StatisticsSelection?>(null) }
    var initialDate by remember(repository, initialCompany) { mutableStateOf(today) }
    var monthToDate by remember(repository, initialCompany) { mutableStateOf(true) }
    var edit by remember { mutableStateOf<EditSelection?>(null) }
    var details by remember(repository, initialCompany) { mutableStateOf<OpenDetails?>(null) }
    var group by remember { mutableStateOf(StatisticsGroup.TYPES) }
    var catalogRevision by remember { mutableIntStateOf(0) }
    var snapshotRevision by remember { mutableIntStateOf(0) }
    var accessVerified by remember(repository, initialCompany, accessRevision) { mutableStateOf(false) }
    var catalogError by remember(repository, initialCompany, accessRevision) { mutableStateOf(false) }
    var catalogVersion by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }

    ObserveScreenVisibility { visible = it }
    LaunchedEffect(repository, initialCompany, accessRevision, catalogRevision, visible) {
        if (!visible) return@LaunchedEffect
        while (true) {
            try {
                val available = repository.catalog()
                ensureActive()
                val initial = initialCompany?.let(::setOf) ?: available.companies.map { it.id }.toSet()
                if (primary == null) {
                    initialDate = available.localDate(initial) ?: today
                    val start = LocalDate(initialDate.year, initialDate.month, 1)
                    primary = StatisticsSelection(initial, StatisticsPeriod(start, initialDate))
                }
                val reconciled = primary?.withCatalog(available)
                val reconciledComparison = manualComparison?.withCatalog(available)
                if (reconciled != primary || reconciledComparison != manualComparison) {
                    edit = null
                    details = null
                }
                primary = reconciled
                manualComparison = reconciledComparison
                catalog = available
                catalogVersion++
                accessVerified = true
                catalogError = false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                accessVerified = false
                catalogError = true
                details = null
                edit = null
            }
            delay(60.seconds)
        }
    }

    val query =
        primary?.let { active ->
            val comparison =
                manualComparison ?: active.copy(period = active.period.comparable(initialDate, monthToDate))
            StatisticsQuery(active, comparison)
        }
    val verifiedCatalog = catalog.takeIf { accessVerified }
    val hasCatalog = verifiedCatalog != null
    var snapshot by remember(repository, query, snapshotRevision) {
        mutableStateOf<StatisticsSnapshot?>(null)
    }
    var queryError by remember(repository, query, snapshotRevision) { mutableStateOf(false) }
    var expired by remember(repository, query, snapshotRevision) { mutableStateOf(false) }

    fun reload() {
        details = null
        accessVerified = false
        catalogError = false
        catalogRevision++
        snapshotRevision++
    }

    fun onReadDenied() {
        details = null
        snapshot = null
        accessVerified = false
        queryError = true
        catalogRevision++
    }

    fun onExpired() {
        details = null
        snapshot = null
        expired = true
    }

    LaunchedEffect(repository, query, hasCatalog, snapshotRevision) {
        if (!hasCatalog ||
            snapshot != null ||
            queryError ||
            expired ||
            query == null ||
            query.primary.companies.isEmpty() ||
            query.comparison.companies.isEmpty()
        ) {
            return@LaunchedEffect
        }
        try {
            snapshot = repository.summarize(query)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if ((error as? StatisticsFailure)?.status == 403) onReadDenied() else queryError = true
        }
    }

    val companies = verifiedCatalog?.companies.orEmpty()
    val selection = query?.primary
    val current = snapshot.takeIf { hasCatalog }
    val filterLabel = selection?.companies?.let { companyLabel(companies, it) } ?: "Компании"
    var exportDeniedAt by remember(snapshot) { mutableStateOf<Int?>(null) }
    val exportAllowed =
        exportDeniedAt != catalogVersion &&
            query != null &&
            query.primary.companies.isNotEmpty() &&
            query.comparison.companies.isNotEmpty() &&
            (query.primary.companies + query.comparison.companies).all { id ->
                companies.any { it.id == id && it.canExport }
            }
    var exporting by remember(current, exportAllowed) { mutableStateOf(false) }
    val saveWorkbook = rememberWorkbookSaver()
    LaunchedEffect(repository, current, exporting, exportAllowed) {
        if (current == null || selection == null || !exportAllowed || !exporting) return@LaunchedEffect
        try {
            val bytes = repository.export(current.id)
            ensureActive()
            if (!saveWorkbook("control-statistics-${selection.period.from}-${selection.period.through}.xlsx", bytes)) {
                scope.launch { snackbar.showSnackbar("Не удалось сохранить файл Excel") }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            when ((error as? StatisticsFailure)?.status) {
                403 -> {
                    exportDeniedAt = catalogVersion
                    catalogRevision++
                }

                410 -> onExpired()
                else ->
                    scope.launch {
                        val message =
                            if (error is StatisticsExportTooLarge) {
                                "Файл Excel превышает 100 МБ. Уменьшите период или число компаний."
                            } else {
                                "Не удалось скачать файл Excel"
                            }
                        snackbar.showSnackbar(message)
                    }
            }
        } finally {
            exporting = false
        }
    }

    if (useAppBar) ProvideTopBar(title = "Статистика")
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 940.dp
            val metricRow = maxWidth >= 650.dp
            val sidePadding = if (wide) 32.dp else 16.dp
            LazyColumn(
                modifier = Modifier.widthIn(max = 1440.dp).fillMaxWidth().align(Alignment.TopCenter),
                contentPadding =
                    androidx.compose.foundation.layout.PaddingValues(
                        start = sidePadding,
                        end = sidePadding,
                        top = if (wide) 26.dp else 16.dp,
                        bottom = 36.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (selection != null && companies.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!useAppBar) {
                                Text("Статистика", style = MaterialTheme.typography.headlineMedium)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                StatisticsFilters(selection, filterLabel) {
                                    edit = EditSelection(false, it)
                                }
                                OutlinedButton(onClick = { edit = EditSelection(true, null) }) {
                                    Text("Сравнить с…", maxLines = 1)
                                }
                                if (exportAllowed) {
                                    Button(enabled = current != null && !exporting, onClick = { exporting = true }) {
                                        Icon(painterResource(Res.drawable.ic_download), null, Modifier.size(18.dp))
                                        Text(
                                            if (exporting) "Подготовка…" else "Экспорт Excel",
                                            Modifier.padding(start = 8.dp),
                                        )
                                    }
                                }
                            }
                            if (manualComparison != null) {
                                Text(
                                    "Сравнение · " + comparisonLabel(requireNotNull(query).comparison, companies),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                when {
                    catalogError || queryError ->
                        item {
                            StatusCard(
                                "Не удалось загрузить статистику",
                                "Попробуйте обновить данные.",
                                action = "Повторить",
                                onAction = ::reload,
                            )
                        }

                    expired && hasCatalog ->
                        item {
                            StatusCard(
                                "Срез статистики устарел",
                                "Обновите данные, чтобы открыть детали или скачать Excel.",
                                action = "Обновить",
                                onAction = ::reload,
                            )
                        }

                    hasCatalog && companies.isEmpty() ->
                        item {
                            StatusCard("Статистика недоступна", "У вас нет доступа к статистике компаний.")
                        }

                    hasCatalog &&
                        query != null &&
                        (query.primary.companies.isEmpty() || query.comparison.companies.isEmpty()) ->
                        item {
                            StatusCard(
                                "Выберите компании",
                                "Для каждой выборки нужна хотя бы одна доступная компания.",
                                action = "Выбрать",
                                onAction = {
                                    edit = EditSelection(query.primary.companies.isNotEmpty(), FilterKind.COMPANIES)
                                },
                            )
                        }

                    current == null || query == null ->
                        item {
                            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(32.dp))
                            }
                        }

                    else -> {
                        fun StatisticsTotals.hasTrend(period: StatisticsPeriod) =
                            (if (period.days == 1) hourly else daily).any { it.count != null }
                        val hasTrend =
                            current.primary.hasTrend(query.primary.period) ||
                                current.comparison.hasTrend(query.comparison.period)
                        item {
                            StatisticsOverview(
                                query = query,
                                snapshot = current,
                                wide = metricRow,
                                onReset = { isComparison ->
                                    val selected = if (isComparison) query.comparison else query.primary
                                    val reset =
                                        selected.copy(
                                            places = emptySet(),
                                            cameras = emptySet(),
                                            types = emptySet(),
                                        )
                                    if (isComparison) manualComparison = reset else primary = reset
                                },
                            )
                        }
                        if (hasTrend) {
                            item {
                                if (wide) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        TrendCard(query, current, Modifier.weight(2.4f))
                                        ReviewCard(Modifier.weight(1f), query, current)
                                    }
                                } else {
                                    TrendCard(query, current)
                                }
                            }
                        }
                        if (!metricRow && canShowScores(query, current)) {
                            item { StatisticsScoreCards(query, current) }
                        }
                        if (current.primary.total != null || current.comparison.total != null) {
                            item {
                                StatisticsDetailCards(
                                    query = query,
                                    snapshot = current,
                                    group = group,
                                    setGroup = { group = it },
                                    showReview = !wide || !hasTrend,
                                    onRow = { isComparison, row ->
                                        details = OpenDetails(current.id, DetailsRequest(isComparison, row))
                                    },
                                )
                            }
                        }
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        }
    }

    val request = edit
    val currentCatalog = verifiedCatalog
    if (request != null && query != null && currentCatalog != null) {
        val active = if (request.comparison) query.comparison else query.primary
        SelectionEditor(
            selection = active,
            catalog = currentCatalog,
            filter = request.filter,
            today = currentCatalog.localDate(active.companies) ?: today,
            automatic = request.comparison && manualComparison == null,
            onAutomatic = {
                manualComparison = null
                edit = null
            },
            onDismiss = { edit = null },
            onApply = {
                if (request.comparison) {
                    manualComparison = it
                } else {
                    if (request.filter == FilterKind.PERIOD) {
                        initialDate = currentCatalog.localDate(it.companies) ?: today
                        monthToDate = false
                    }
                    primary = it
                }
                edit = null
            },
        )
    }

    val rowDetails = details
    if (rowDetails != null && rowDetails.snapshotId == current?.id) {
        StatisticsDetailsDialog(
            repository = repository,
            snapshot = rowDetails.snapshotId,
            request = rowDetails.request,
            companies = companies,
            onDismiss = { details = null },
            onAccessLost = ::onReadDenied,
            onExpired = ::onExpired,
            onOpenEvent = onOpenEvent,
        )
    }
}

private data class OpenDetails(
    val snapshotId: String,
    val request: DetailsRequest,
)

private data class EditSelection(
    val comparison: Boolean,
    val filter: FilterKind?,
)

internal data class DetailsRequest(
    val comparison: Boolean,
    val row: StatisticsRow,
)

@Composable
internal fun StatusCard(
    title: String,
    description: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    StatisticsCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}
