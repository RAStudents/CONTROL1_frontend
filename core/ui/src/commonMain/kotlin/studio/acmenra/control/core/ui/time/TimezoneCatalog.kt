package studio.acmenra.control.core.ui.time

import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Instant

data class TimezoneOption(
    val id: String,
    val offsetMinutes: Int,
    val formattedOffset: String,
    val displayName: String,
) {
    internal val shortOffset: String
        get() = formattedOffset.removePrefix("UTC")

    internal val paddedShortOffset: String
        get() {
            val raw = shortOffset
            val sign = raw.firstOrNull()?.takeIf { it == '+' || it == '-' } ?: return raw
            val rest = raw.drop(1)
            val colonIdx = rest.indexOf(':')
            return if (colonIdx == -1) {
                "$sign${rest.padStart(2, '0')}"
            } else {
                val hours = rest.substring(0, colonIdx).padStart(2, '0')
                val mins = rest.substring(colonIdx + 1)
                "$sign$hours:$mins"
            }
        }
}

object TimezoneCatalog {
    const val FALLBACK_TIMEZONE_ID = "Europe/Moscow"

    fun allOptions(now: Instant = Clock.System.now()): List<TimezoneOption> {
        ensureTimezoneDatabaseInitialized()
        val ids =
            TimeZone.availableZoneIds
                .filter { id ->
                    id == "UTC" ||
                        ('/' in id && !id.startsWith("Etc/") && !id.startsWith("SystemV/"))
                }.toMutableSet()
        ids += FALLBACK_TIMEZONE_ID
        ids += "UTC"
        return ids
            .mapNotNull { id -> buildOptionOrNull(id, now) }
            .sortedWith(compareBy<TimezoneOption>({ it.offsetMinutes }, { it.id }))
    }

    fun resolveOption(
        timezoneId: String,
        now: Instant = Clock.System.now(),
    ): TimezoneOption? {
        ensureTimezoneDatabaseInitialized()
        val trimmed = timezoneId.trim()
        if (trimmed.isEmpty()) return null
        return buildOptionOrNull(trimmed, now)
    }

    fun defaultTimezoneId(
        systemTimezoneId: String? = runCatching { TimeZone.currentSystemDefault().id }.getOrNull(),
        now: Instant = Clock.System.now(),
    ): String {
        ensureTimezoneDatabaseInitialized()
        val candidate = systemTimezoneId?.trim().orEmpty()
        if (candidate.isNotEmpty() &&
            candidate in TimeZone.availableZoneIds &&
            buildOptionOrNull(candidate, now) != null
        ) {
            return candidate
        }
        if (FALLBACK_TIMEZONE_ID in TimeZone.availableZoneIds) {
            return FALLBACK_TIMEZONE_ID
        }
        return "UTC"
    }

    fun search(
        options: List<TimezoneOption>,
        query: String,
    ): List<TimezoneOption> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return options
        val normalizedOffsetQuery =
            q
                .removePrefix("utc")
                .removePrefix("gmt")
                .replace(" ", "")
        val isOffsetQuery =
            normalizedOffsetQuery.length >= 2 &&
                (normalizedOffsetQuery.startsWith('+') || normalizedOffsetQuery.startsWith('-')) &&
                normalizedOffsetQuery[1].isDigit()

        if (!isOffsetQuery) {
            return options.filter { option ->
                option.id.lowercase().contains(q) ||
                    option.displayName.lowercase().contains(q)
            }
        }

        val exactMatches = mutableListOf<TimezoneOption>()
        val prefixOrTextMatches = mutableListOf<TimezoneOption>()
        options.forEach { option ->
            val short = option.shortOffset.lowercase()
            val padded = option.paddedShortOffset.lowercase()
            when {
                short == normalizedOffsetQuery || padded == normalizedOffsetQuery -> exactMatches += option
                short.startsWith("$normalizedOffsetQuery:") ||
                    padded.startsWith("$normalizedOffsetQuery:") ||
                    option.id.lowercase().contains(q) -> prefixOrTextMatches += option
            }
        }
        return exactMatches + prefixOrTextMatches
    }

    private fun buildOptionOrNull(
        id: String,
        now: Instant,
    ): TimezoneOption? {
        val tz = runCatching { TimeZone.of(id) }.getOrNull() ?: return null
        val totalSeconds = tz.offsetAt(now).totalSeconds
        val offsetMinutes = totalSeconds / 60
        val formatted = formatUtcOffset(totalSeconds)
        return TimezoneOption(
            id = id,
            offsetMinutes = offsetMinutes,
            formattedOffset = formatted,
            displayName = "$id ($formatted)",
        )
    }

    fun formatUtcOffset(totalSeconds: Int): String {
        val sign = if (totalSeconds >= 0) "+" else "-"
        val absSeconds = abs(totalSeconds)
        val hours = absSeconds / 3600
        val minutes = (absSeconds % 3600) / 60
        return if (minutes == 0) {
            "UTC$sign$hours"
        } else {
            "UTC$sign$hours:${minutes.toString().padStart(2, '0')}"
        }
    }
}
