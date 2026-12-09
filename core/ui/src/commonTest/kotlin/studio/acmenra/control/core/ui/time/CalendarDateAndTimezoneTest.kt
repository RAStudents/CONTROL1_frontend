package studio.acmenra.control.core.ui.time

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class CalendarDateAndTimezoneTest {
    private val fixedInstant = Instant.parse("2026-12-09T12:00:00Z")

    @Test
    fun calendarDateCodecParsesAndRejectsInvalidCalendarDates() {
        assertEquals(LocalDate(2026, 12, 9), CalendarDateCodec.parseOrNull("09.12.2026"))
        assertEquals(LocalDate(2026, 12, 9), CalendarDateCodec.parseOrNull("2026-12-09"))
        assertNull(CalendarDateCodec.parseOrNull("31.02.2026"))
        assertNull(CalendarDateCodec.parseOrNull("13/12/2026"))
        assertEquals("09.12.2026", CalendarDateCodec.formatDisplay(LocalDate(2026, 12, 9)))
        assertEquals("2026-12-09", CalendarDateCodec.format(LocalDate(2026, 12, 9)))
    }

    @Test
    fun utcEpochMillisRoundTripsWithoutDayShift() {
        val date = LocalDate(2027, 5, 1)
        val millis = CalendarDateCodec.toUtcEpochMillis(date)
        assertEquals(date, CalendarDateCodec.fromUtcEpochMillis(millis))
    }

    @Test
    fun editableDateValidationRespectsTimezoneAndUnchangedPastFlag() {
        val nowLateUtc = Instant.parse("2026-12-09T21:30:00Z")
        // In Europe/Moscow (UTC+3), 21:30Z is already 2026-12-10
        assertEquals(LocalDate(2026, 12, 10), CalendarDateCodec.todayIn("Europe/Moscow", nowLateUtc))
        assertEquals(
            CalendarDateValidationResult.InPast,
            CalendarDateCodec.validateEditableDate(
                input = "09.12.2026",
                isPermanent = false,
                businessTimezone = "Europe/Moscow",
                initialExpiresAt = null,
                isEdit = false,
                now = nowLateUtc,
            ),
        )
        assertTrue(
            CalendarDateCodec.isEditableDateValid(
                input = "01.12.2026",
                isPermanent = false,
                businessTimezone = "Europe/Moscow",
                initialExpiresAt = LocalDate(2026, 12, 1),
                isEdit = true,
                allowUnchangedPast = true,
                now = nowLateUtc,
            ),
        )
        assertFalse(
            CalendarDateCodec.isEditableDateValid(
                input = "01.12.2026",
                isPermanent = false,
                businessTimezone = "Europe/Moscow",
                initialExpiresAt = LocalDate(2026, 12, 1),
                isEdit = true,
                allowUnchangedPast = false,
                now = nowLateUtc,
            ),
        )
    }

    @Test
    fun timezoneCatalogFormatsAndSearchesByZoneAndOffset() {
        val options = TimezoneCatalog.allOptions(fixedInstant)
        val moscow = options.first { it.id == "Europe/Moscow" }
        assertEquals("UTC+3", moscow.formattedOffset)
        assertEquals("Europe/Moscow (UTC+3)", moscow.displayName)

        val plus3Matches = TimezoneCatalog.search(options, "+3")
        assertTrue(plus3Matches.any { it.id == "Europe/Moscow" })
        assertTrue(plus3Matches.none { it.formattedOffset == "UTC+13" })

        val moscowMatches = TimezoneCatalog.search(options, "moscow")
        assertTrue(moscowMatches.any { it.id == "Europe/Moscow" })

        assertEquals("Europe/Moscow", TimezoneCatalog.defaultTimezoneId("Invalid/Zone", fixedInstant))
        assertEquals("Asia/Yekaterinburg", TimezoneCatalog.defaultTimezoneId("Asia/Yekaterinburg", fixedInstant))
    }
}
