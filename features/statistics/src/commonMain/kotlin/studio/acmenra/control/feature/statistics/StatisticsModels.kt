package studio.acmenra.control.feature.statistics

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

@Serializable
data class StatisticsPeriod(
    val from: LocalDate,
    val through: LocalDate,
) {
    val days: Int get() = from.daysUntil(through) + 1

    fun comparable(
        today: LocalDate,
        monthToDate: Boolean = false,
    ): StatisticsPeriod {
        val previousDay = from.minus(1, DateTimeUnit.DAY)
        if (days == 1 && !monthToDate) return StatisticsPeriod(previousDay, previousDay)
        val monthStart = LocalDate(from.year, from.month, 1)
        val nextMonth = monthStart.plus(1, DateTimeUnit.MONTH)
        val monthEnd = nextMonth.minus(1, DateTimeUnit.DAY)
        if (from != monthStart || (through != today && through != monthEnd)) {
            return StatisticsPeriod(from.minus(days, DateTimeUnit.DAY), previousDay)
        }
        val previous = monthStart.minus(1, DateTimeUnit.MONTH)
        val previousEnd = monthStart.minus(1, DateTimeUnit.DAY)
        val lastDay =
            if (through ==
                monthEnd
            ) {
                previousEnd
            } else {
                minOf(previousEnd, previous.plus(days - 1, DateTimeUnit.DAY))
            }
        return StatisticsPeriod(previous, lastDay)
    }
}

@Serializable
data class StatisticsCompany(
    val id: String,
    val name: String,
    val canOpenEvents: Boolean = false,
    val canExport: Boolean = false,
    val localDate: LocalDate? = null,
)

@Serializable
data class StatisticsOption(
    val id: String,
    val label: String,
    val companyIds: Set<String>,
    val parentId: String? = null,
    val archived: Boolean = false,
)

@Serializable
data class StatisticsCatalog(
    val companies: List<StatisticsCompany>,
    val places: List<StatisticsOption>,
    val cameras: List<StatisticsOption>,
    val types: List<StatisticsOption>,
) {
    internal fun localDate(companyIds: Set<String>): LocalDate? =
        companies.filter { it.id in companyIds }.mapNotNull { it.localDate }.minOrNull()
}

@Serializable
data class StatisticsSelection(
    val companies: Set<String>,
    val period: StatisticsPeriod,
    val places: Set<String> = emptySet(),
    val cameras: Set<String> = emptySet(),
    val types: Set<String> = emptySet(),
) {
    fun withCatalog(catalog: StatisticsCatalog): StatisticsSelection {
        val available = companies.intersect(catalog.companies.map { it.id }.toSet())

        fun Set<String>.keep(options: List<StatisticsOption>) =
            intersect(options.filter { option -> option.companyIds.any(available::contains) }.map { it.id }.toSet())
        return copy(
            companies = available,
            places = places.keep(catalog.places),
            cameras = cameras.keep(catalog.cameras),
            types = types.keep(catalog.types),
        )
    }

    fun sameScope(other: StatisticsSelection): Boolean = copy(period = other.period) == other
}

@Serializable
data class StatisticsQuery(
    val primary: StatisticsSelection,
    val comparison: StatisticsSelection,
)

@Serializable
enum class Coverage {
    COMPLETE,
    PARTIAL,
    NOT_OBSERVED,
    NO_MATCHES,
}

@Serializable
data class StatisticsPoint(
    val label: String,
    val count: Int? = null,
    val hour: Int? = null,
    val occurrence: Int = 1,
)

internal data class StatisticsHour(
    val hour: Int,
    val occurrence: Int = 1,
) {
    fun label(repeated: Boolean): String {
        val time = "${hour.toString().padStart(2, '0')}:00"
        return when {
            occurrence == 2 -> "$time (второй)"
            repeated -> "$time (первый)"
            else -> time
        }
    }
}

internal fun List<StatisticsPoint>.hourlyIndex(): Map<StatisticsHour, StatisticsPoint> =
    mapIndexedNotNull { index, point ->
        val hour = point.hour ?: index
        if (hour in 0..23 && point.occurrence in 1..2) {
            StatisticsHour(hour, point.occurrence) to point
        } else {
            null
        }
    }.toMap()

internal fun hourlyAxis(hours: Set<StatisticsHour>): List<StatisticsHour> =
    (0..23).flatMap { hour ->
        val repeated = StatisticsHour(hour, 2)
        if (repeated in hours) listOf(StatisticsHour(hour), repeated) else listOf(StatisticsHour(hour))
    }

@Serializable
data class StatisticsScore(
    val points: Double? = null,
    val volume: Double? = null,
    val unit: String? = null,
    val complete: Boolean = true,
)

@Serializable
enum class StatisticsGroup {
    TYPES,
    PLACES,
    COMBINATIONS,
}

@Serializable
data class StatisticsRow(
    val id: String,
    val title: String,
    val note: String = "",
    val count: Int,
    val codes: List<String> = emptyList(),
)

@Serializable
data class StatisticsTotals(
    val coverage: Coverage,
    val reportingCompanies: Int,
    val total: Int? = null,
    val reviewed: Int = 0,
    val pending: Int = 0,
    val unknownReview: Int = 0,
    val erroneous: Int = 0,
    val daily: List<StatisticsPoint> = emptyList(),
    val hourly: List<StatisticsPoint> = emptyList(),
    val safety: StatisticsScore? = null,
    val quality: StatisticsScore? = null,
    val breakdown: Map<StatisticsGroup, List<StatisticsRow>> = emptyMap(),
    val comparableTotal: Int? = null,
)

@Serializable
data class StatisticsSnapshot(
    val id: String,
    val primary: StatisticsTotals,
    val comparison: StatisticsTotals,
    val comparableDays: Int = 0,
)

internal fun StatisticsSnapshot.comparableDelta(query: StatisticsQuery): Pair<Int, Double?>? {
    if (comparableDays <= 0 || !query.primary.sameScope(query.comparison)) return null
    val current = primary.comparableTotal ?: return null
    val baseline = comparison.comparableTotal ?: return null
    val difference = current - baseline
    return difference to baseline.takeIf { it > 0 }?.let { 100.0 * difference / it }
}

@Serializable
data class StatisticsEvent(
    val companyId: String,
    val id: String,
    val occurred: String,
    val camera: String,
)

@Serializable
data class StatisticsDetails(
    val byDay: List<StatisticsRow>,
    val byCamera: List<StatisticsRow>,
    val events: List<StatisticsEvent>,
    val nextCursor: String? = null,
)

interface StatisticsRepository {
    suspend fun catalog(): StatisticsCatalog

    suspend fun summarize(query: StatisticsQuery): StatisticsSnapshot

    suspend fun details(
        snapshot: String,
        comparison: Boolean,
        row: String,
        cursor: String?,
    ): StatisticsDetails

    suspend fun export(snapshot: String): ByteArray
}

internal class StatisticsFailure(
    val status: Int?,
) : Exception()

internal fun scoreUsesVolume(
    first: StatisticsScore?,
    second: StatisticsScore?,
): Boolean =
    first?.complete == true &&
        second?.complete == true &&
        first.points != null &&
        second.points != null &&
        first.volume?.let { it > 0 } == true &&
        second.volume?.let { it > 0 } == true &&
        !first.unit.isNullOrBlank() &&
        first.unit == second.unit
