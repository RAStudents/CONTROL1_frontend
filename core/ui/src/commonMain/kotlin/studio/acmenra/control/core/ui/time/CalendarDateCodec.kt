package studio.acmenra.control.core.ui.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

sealed interface CalendarDateValidationResult {
    data class Valid(
        val date: LocalDate?,
    ) : CalendarDateValidationResult

    data object Empty : CalendarDateValidationResult

    data object InvalidFormat : CalendarDateValidationResult

    data object InPast : CalendarDateValidationResult
}

object CalendarDateCodec {
    private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val displayRegex = Regex("""^\d{2}\.\d{2}\.\d{4}$""")

    fun parseOrNull(raw: String?): LocalDate? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return when {
            isoRegex.matches(trimmed) -> runCatching { LocalDate.parse(trimmed) }.getOrNull()
            displayRegex.matches(trimmed) -> {
                val parts = trimmed.split('.')
                val day = parts[0].toIntOrNull() ?: return null
                val month = parts[1].toIntOrNull() ?: return null
                val year = parts[2].toIntOrNull() ?: return null
                runCatching { LocalDate(year, month, day) }.getOrNull()
            }

            else -> null
        }
    }

    /** Форматирует календарную дату для API-контракта (`YYYY-MM-DD`). */
    fun format(date: LocalDate): String = date.toString()

    /** Форматирует календарную дату для отображения пользователю (`DD.MM.YYYY`). */
    fun formatDisplay(date: LocalDate): String {
        val day = date.day.toString().padStart(2, '0')
        val month =
            date.month.number
                .toString()
                .padStart(2, '0')
        val year = date.year.toString().padStart(4, '0')
        return "$day.$month.$year"
    }

    /** Форматирует `Instant` в календарную дату UTC (`DD.MM.YYYY`). */
    fun formatDisplayUtc(instant: Instant): String = formatDisplay(instant.toLocalDateTime(TimeZone.UTC).date)

    /**
     * Парсит дату (`DD.MM.YYYY` или `YYYY-MM-DD`, преобразуемую в конец дня `23:59:59Z` UTC)
     * либо полный ISO-8601 `Instant`.
     */
    fun parseOptionalUtcInstantEndOfDay(raw: String): Instant? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        parseOrNull(trimmed)?.let { date ->
            return date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC) - 1.seconds
        }
        return runCatching { Instant.parse(trimmed) }.getOrNull()
    }

    fun parseOptionalUtcLocalDate(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return parseOrNull(trimmed)
            ?: runCatching { Instant.parse(trimmed).toLocalDateTime(TimeZone.UTC).date }.getOrNull()
    }

    fun toUtcEpochMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    fun fromUtcEpochMillis(millis: Long): LocalDate =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

    fun todayIn(
        businessTimezone: String,
        now: Instant = Clock.System.now(),
    ): LocalDate {
        ensureTimezoneDatabaseInitialized()
        val tz = runCatching { TimeZone.of(businessTimezone.trim()) }.getOrDefault(TimeZone.UTC)
        return now.toLocalDateTime(tz).date
    }

    fun minAllowedDate(
        businessTimezone: String?,
        now: Instant = Clock.System.now(),
    ): LocalDate =
        if (!businessTimezone.isNullOrBlank()) {
            todayIn(businessTimezone, now)
        } else {
            todayIn("UTC", now).minus(1, DateTimeUnit.DAY)
        }

    fun daysUntil(
        from: LocalDate,
        to: LocalDate,
    ): Int = from.daysUntil(to)

    fun validateEditableDate(
        input: String,
        isPermanent: Boolean,
        businessTimezone: String?,
        initialExpiresAt: LocalDate?,
        isEdit: Boolean,
        allowUnchangedPast: Boolean = true,
        now: Instant = Clock.System.now(),
    ): CalendarDateValidationResult {
        if (isPermanent) return CalendarDateValidationResult.Valid(null)
        if (input.trim().isEmpty()) return CalendarDateValidationResult.Empty
        val parsed = parseOrNull(input) ?: return CalendarDateValidationResult.InvalidFormat
        val minDate = minAllowedDate(businessTimezone, now)
        if (parsed < minDate) {
            val unchangedExpired =
                allowUnchangedPast && isEdit && initialExpiresAt != null && parsed == initialExpiresAt
            if (!unchangedExpired) {
                return CalendarDateValidationResult.InPast
            }
        }
        return CalendarDateValidationResult.Valid(parsed)
    }

    fun isEditableDateValid(
        input: String,
        isPermanent: Boolean,
        businessTimezone: String?,
        initialExpiresAt: LocalDate?,
        isEdit: Boolean,
        allowUnchangedPast: Boolean = true,
        now: Instant = Clock.System.now(),
    ): Boolean =
        validateEditableDate(
            input = input,
            isPermanent = isPermanent,
            businessTimezone = businessTimezone,
            initialExpiresAt = initialExpiresAt,
            isEdit = isEdit,
            allowUnchangedPast = allowUnchangedPast,
            now = now,
        ) is CalendarDateValidationResult.Valid
}
