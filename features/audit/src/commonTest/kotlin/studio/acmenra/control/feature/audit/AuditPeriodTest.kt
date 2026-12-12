package studio.acmenra.control.feature.audit

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import studio.acmenra.control.core.ui.time.ensureTimezoneDatabaseInitialized
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditPeriod
import studio.acmenra.control.feature.audit.domain.AuditPeriodPreset
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class AuditPeriodTest {
    @BeforeTest
    fun initializeTimezoneDatabase() {
        ensureTimezoneDatabaseInitialized()
    }

    @Test
    fun presetsUseLocalDateAndSevenCalendarDays() {
        val calendar =
            AuditCalendar(
                TimeZone.of("Asia/Yekaterinburg"),
                object : Clock {
                    override fun now() = Instant.parse("2026-12-10T20:30:00Z")
                },
            )

        val today = LocalDate(2026, 12, 11)
        val yesterday = LocalDate(2026, 12, 10)
        assertEquals(AuditPeriod(today, today), calendar.period(AuditPeriodPreset.TODAY))
        assertEquals(AuditPeriod(yesterday, yesterday), calendar.period(AuditPeriodPreset.YESTERDAY))
        assertEquals(AuditPeriod(LocalDate(2026, 12, 5), today), calendar.period())
        val bounds = calendar.period(AuditPeriodPreset.TODAY).utcBounds(calendar.zone)
        assertEquals(Instant.parse("2026-12-10T19:00:00Z"), bounds.from)
        assertTrue(Instant.parse("2026-12-11T18:59:59Z") < bounds.toExclusive)
        assertEquals(Instant.parse("2026-12-11T19:00:00Z"), bounds.toExclusive)
    }

    @Test
    fun springDstUsesSuccessiveLocalMidnights() {
        val day = LocalDate(2026, 3, 29)
        val bounds = AuditPeriod(day, day).utcBounds(TimeZone.of("Europe/Berlin"))
        assertEquals(23.hours, bounds.toExclusive - bounds.from)
    }
}
