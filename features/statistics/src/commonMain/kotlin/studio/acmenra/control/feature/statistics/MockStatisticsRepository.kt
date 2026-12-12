package studio.acmenra.control.feature.statistics

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class MockStatisticsRepository(
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val companies: () -> List<StatisticsCompany> = { demoCompanies },
) : StatisticsRepository {
    private val mutex = Mutex()
    private val snapshots = linkedMapOf<String, MockSnapshot>()
    private var sequence = 0L

    override suspend fun catalog(): StatisticsCatalog {
        val date = today()
        val companies = companies().map { it.copy(localDate = date) }
        val places =
            companies.flatMap { company ->
                placeNames.mapIndexed { index, name ->
                    StatisticsOption("${company.id}:place:$index", name, setOf(company.id))
                }
            }
        val cameras =
            places.flatMap { place ->
                (1..2).map { number ->
                    StatisticsOption("${place.id}:camera:$number", "Камера $number", place.companyIds, place.id)
                }
            }
        val ids = companies.map { it.id }.toSet()
        return StatisticsCatalog(companies, places, cameras, demoTypes.map { StatisticsOption(it.code, it.name, ids) })
    }

    override suspend fun summarize(query: StatisticsQuery): StatisticsSnapshot {
        val catalog = catalog()
        listOf(query.primary, query.comparison).forEach {
            if (it.companies.isEmpty() || it.daysInvalid() || it != it.withCatalog(catalog)) {
                throw StatisticsFailure(400)
            }
        }
        val date = requireNotNull(catalog.companies.first().localDate)
        val first = mockSelection(query.primary, catalog, date)
        val second = mockSelection(query.comparison, catalog, date)
        val pairs =
            if (query.primary.sameScope(query.comparison)) {
                first.dates.zip(second.dates).filter { (a, b) ->
                    a < date && b < date && first.fullyObserved(a) && second.fullyObserved(b)
                }
            } else {
                emptyList()
            }
        val firstDays = pairs.map { it.first }.toSet()
        val secondDays = pairs.map { it.second }.toSet()
        return mutex.withLock {
            val result =
                StatisticsSnapshot(
                    id = "mock-${++sequence}",
                    primary = first.totals.withComparableTotal(firstDays, first.events),
                    comparison = second.totals.withComparableTotal(secondDays, second.events),
                    comparableDays = pairs.size,
                )
            snapshots[result.id] = MockSnapshot(query, result, first, second)
            if (snapshots.size > 12) snapshots.remove(snapshots.keys.first())
            result
        }
    }

    override suspend fun details(
        snapshot: String,
        comparison: Boolean,
        row: String,
        cursor: String?,
    ): StatisticsDetails {
        val saved = snapshot(snapshot)
        val side = if (comparison) saved.comparison else saved.primary
        val matching = side.rows[row] ?: throw StatisticsFailure(404)
        val offset = if (cursor == null) 0 else decodeCursor(cursor, snapshot, comparison, row)
        if (offset >= matching.size) throw StatisticsFailure(400)
        val events = matching.drop(offset).take(20).map { it.event }
        val end = offset + events.size
        return StatisticsDetails(
            byDay = matching.groupBy { it.date.toString() }.counts(),
            byCamera =
                matching
                    .groupBy { it.camera.id }
                    .map { (id, rows) ->
                        StatisticsRow(
                            id,
                            "${rows.first().place.label} · ${rows.first().camera.label}",
                            count = rows.size,
                        )
                    }.sortedByDescending { it.count },
            events = events,
            nextCursor = if (end < matching.size) "$snapshot:$comparison:$row:$end" else null,
        )
    }

    override suspend fun export(snapshot: String): ByteArray = makeMockWorkbook(snapshot(snapshot))

    private suspend fun snapshot(id: String): MockSnapshot =
        mutex.withLock { snapshots[id] ?: throw StatisticsFailure(410) }

    private fun decodeCursor(
        cursor: String,
        snapshot: String,
        comparison: Boolean,
        row: String,
    ): Int {
        val prefix = "$snapshot:$comparison:$row:"
        return cursor
            .takeIf { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
            ?: throw StatisticsFailure(400)
    }
}

private fun StatisticsSelection.daysInvalid() = period.days !in 1..3660

private val demoCompanies =
    listOf(
        StatisticsCompany("demo-warehouse", "Амбер Логистика", canExport = true),
        StatisticsCompany("demo-plant", "Северный контур", canExport = true),
        StatisticsCompany("demo-production", "ТехноСклад", canExport = true),
    )

private val placeNames = listOf("Цех № 2", "Зона погрузки")

private val demoTypes =
    listOf(
        MockEventType("NO_HELMET", "Работа без каски", safety = true, weight = 3),
        MockEventType("DEFECT", "Обнаружен брак", safety = false, weight = 2),
        MockEventType("NO_VEST", "Работа без жилета", safety = true, weight = 1),
        MockEventType("PACKAGING", "Нарушение упаковки", safety = false, weight = 1),
    )

internal data class MockEventType(
    val code: String,
    val name: String,
    val safety: Boolean,
    val weight: Int,
)

internal data class MockEvent(
    val event: StatisticsEvent,
    val date: LocalDate,
    val hour: Int,
    val place: StatisticsOption,
    val camera: StatisticsOption,
    val type: MockEventType,
    val reviewed: Boolean,
    val erroneous: Boolean,
)

internal data class MockSnapshot(
    val query: StatisticsQuery,
    val result: StatisticsSnapshot,
    val primary: MockSelection,
    val comparison: MockSelection,
)

internal data class MockSelection(
    val dates: List<LocalDate>,
    val events: List<MockEvent>,
    val totals: StatisticsTotals,
    val rows: Map<String, List<MockEvent>>,
    private val coveredCompanies: Map<LocalDate, Int>,
    private val companyCount: Int,
) {
    fun fullyObserved(date: LocalDate) = coveredCompanies[date] == companyCount
}

private fun mockSelection(
    selection: StatisticsSelection,
    catalog: StatisticsCatalog,
    today: LocalDate,
): MockSelection {
    val start = selection.period.from.toEpochDays()
    val dates = List(selection.period.days) { LocalDate.fromEpochDays(start + it) }
    val recent = today.toEpochDays() - 150
    val companies = catalog.companies.filter { it.id in selection.companies }.map { it.id }
    val coverageByDay =
        dates.associateWith { date ->
            companies.filter { id ->
                date <= today && date.toEpochDays() >= recent && !(id == companies.getOrNull(1) && date.day == 12)
            }
        }
    val covered = coverageByDay.mapValues { it.value.size }
    val events =
        coverageByDay.flatMap { (date, observed) ->
            observed.flatMap { id -> mockEvents(id, date, catalog).filter { it.matches(selection) } }
        }
    val coverage =
        when {
            covered.values.none { it > 0 } -> Coverage.NOT_OBSERVED
            events.isEmpty() &&
                (
                    selection.places.isNotEmpty() ||
                        selection.cameras.isNotEmpty() ||
                        selection.types.isNotEmpty()
                ) -> Coverage.NO_MATCHES
            covered.values.any { it != companies.size } -> Coverage.PARTIAL
            else -> Coverage.COMPLETE
        }
    val valid = events.filterNot { it.erroneous }
    val byDate = events.groupingBy { it.date }.eachCount()
    val byHour = events.groupingBy { it.hour }.eachCount()
    val rows = linkedMapOf<String, List<MockEvent>>()
    val breakdown =
        StatisticsGroup.entries.associateWith { group ->
            valid
                .groupBy { it.rowId(group) }
                .map { (id, matching) ->
                    rows[id] = matching
                    val event = matching.first()
                    val title = if (group == StatisticsGroup.PLACES) event.place.label else event.type.name
                    val company = catalog.companies.first { it.id == event.event.companyId }.name
                    val note =
                        when (group) {
                            StatisticsGroup.TYPES -> ""
                            StatisticsGroup.PLACES -> company
                            StatisticsGroup.COMBINATIONS -> "${event.place.label} · $company"
                        }
                    val codes = if (group == StatisticsGroup.PLACES) emptyList() else listOf(event.type.code)
                    StatisticsRow(id, title, note, matching.size, codes)
                }.sortedByDescending { it.count }
        }
    val hasCounts = coverage == Coverage.COMPLETE || coverage == Coverage.PARTIAL
    val reviewed = events.count { it.reviewed }
    val totals =
        StatisticsTotals(
            coverage = coverage,
            reportingCompanies =
                coverageByDay.values
                    .flatten()
                    .distinct()
                    .size,
            total = events.size.takeIf { hasCounts },
            reviewed = reviewed,
            pending = events.size - reviewed,
            erroneous = events.size - valid.size,
            daily =
                dates.map {
                    StatisticsPoint(
                        it.toString(),
                        (byDate[it] ?: 0).takeIf { _ ->
                            hasCounts &&
                                covered[it] != 0
                        },
                    )
                },
            hourly =
                if (dates.size == 1) {
                    (0..23)
                        .map { hour ->
                            StatisticsPoint(
                                "${dates.single()} ${StatisticsHour(hour).label(false)}",
                                byHour[hour] ?: 0,
                                hour,
                            )
                        }.takeIf { hasCounts }
                        .orEmpty()
                } else {
                    emptyList()
                },
            safety =
                if (hasCounts) {
                    StatisticsScore(
                        valid.filter { it.type.safety }.sumOf { it.type.weight }.toDouble(),
                    )
                } else {
                    null
                },
            quality =
                if (hasCounts) {
                    StatisticsScore(
                        valid
                            .filterNot {
                                it.type.safety
                            }.sumOf { it.type.weight }
                            .toDouble(),
                    )
                } else {
                    null
                },
            breakdown = breakdown,
        )
    return MockSelection(dates, events, totals, rows, covered, companies.size)
}

private fun mockEvents(
    company: String,
    date: LocalDate,
    catalog: StatisticsCatalog,
): List<MockEvent> {
    val places = catalog.places.filter { company in it.companyIds }
    val cameras = catalog.cameras.groupBy { it.parentId }
    val seed = date.day + date.month.ordinal * 13 + company.length
    return List(seed % 10 + 3) { index ->
        val place = places[(seed + index) % places.size]
        val options = cameras.getValue(place.id)
        val camera = options[(seed + index * 3 / 2) % options.size]
        val hour = 6 + (seed + index * 5) % 16
        val time = "$date ${StatisticsHour(hour).label(false)}"
        val type = demoTypes[(seed + index) % demoTypes.size]
        val id = "DEMO-$date-${(index + 1).toString().padStart(3, '0')}"
        MockEvent(
            StatisticsEvent(company, id, time, camera.label),
            date,
            hour,
            place,
            camera,
            type,
            reviewed = (seed + index) % 5 != 0,
            erroneous = (seed + index) % 17 == 0,
        )
    }
}

private fun MockEvent.matches(selection: StatisticsSelection): Boolean =
    (
        selection.places.isEmpty() &&
            selection.cameras.isEmpty() ||
            place.id in selection.places ||
            camera.id in selection.cameras
    ) &&
        (selection.types.isEmpty() || type.code in selection.types)

private fun MockEvent.rowId(group: StatisticsGroup): String =
    when (group) {
        StatisticsGroup.TYPES -> "type:${type.code}"
        StatisticsGroup.PLACES -> "place:${place.id}"
        StatisticsGroup.COMBINATIONS -> "combination:${type.code}:${place.id}"
    }

private fun Map<String, List<MockEvent>>.counts() =
    map { (label, rows) -> StatisticsRow(label, label, count = rows.size) }.sortedByDescending { it.count }

private fun StatisticsTotals.withComparableTotal(
    dates: Set<LocalDate>,
    events: List<MockEvent>,
) = copy(comparableTotal = if (dates.isEmpty()) null else events.count { it.date in dates })
