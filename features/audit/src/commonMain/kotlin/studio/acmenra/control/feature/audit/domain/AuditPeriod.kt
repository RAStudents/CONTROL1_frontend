package studio.acmenra.control.feature.audit.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class AuditPeriod(
    val start: LocalDate,
    val endInclusive: LocalDate,
) {
    init {
        require(start <= endInclusive)
    }

    fun utcBounds(zone: TimeZone): AuditUtcBounds =
        AuditUtcBounds(
            from = start.atStartOfDayIn(zone),
            toExclusive = endInclusive.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone),
        )
}

data class AuditUtcBounds(
    val from: Instant,
    val toExclusive: Instant,
)

enum class AuditPeriodPreset(
    val daysBefore: Int,
    val daysAfter: Int,
) {
    TODAY(0, 0),
    YESTERDAY(1, 1),
    LAST_SEVEN_DAYS(6, 0),
}

class AuditCalendar(
    val zone: TimeZone = runCatching { TimeZone.currentSystemDefault() }.getOrDefault(TimeZone.UTC),
    private val clock: Clock = Clock.System,
) {
    fun period(preset: AuditPeriodPreset = AuditPeriodPreset.LAST_SEVEN_DAYS): AuditPeriod {
        val today = clock.now().toLocalDateTime(zone).date
        return AuditPeriod(
            start = today.minus(preset.daysBefore, DateTimeUnit.DAY),
            endInclusive = today.minus(preset.daysAfter, DateTimeUnit.DAY),
        )
    }
}
