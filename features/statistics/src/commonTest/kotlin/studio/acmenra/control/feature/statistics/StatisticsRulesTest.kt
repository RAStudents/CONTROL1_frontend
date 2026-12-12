package studio.acmenra.control.feature.statistics

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StatisticsRulesTest {
    @Test
    fun firstDayOfMonthHasDifferentBaselineForASelectedDayAndMonthToDate() {
        val firstOfMarch = LocalDate(2025, 3, 1)
        val period = StatisticsPeriod(firstOfMarch, firstOfMarch)

        assertEquals(StatisticsPeriod(LocalDate(2025, 2, 28), LocalDate(2025, 2, 28)), period.comparable(firstOfMarch))
        assertEquals(
            StatisticsPeriod(LocalDate(2025, 2, 1), LocalDate(2025, 2, 1)),
            period.comparable(firstOfMarch, monthToDate = true),
        )
    }

    @Test
    fun aShorterComparisonMonthUsesItsLastAvailableDay() {
        val today = LocalDate(2025, 3, 30)
        val period = StatisticsPeriod(LocalDate(2025, 3, 1), today)

        assertEquals(StatisticsPeriod(LocalDate(2025, 2, 1), LocalDate(2025, 2, 28)), period.comparable(today))
    }

    @Test
    fun rateComparisonRequiresCompleteVolumesInTheSameUnit() {
        val byHour = StatisticsScore(points = 15.0, volume = 60.0, unit = "ч")

        assertTrue(scoreUsesVolume(byHour, byHour.copy(volume = 80.0)))
        assertFalse(scoreUsesVolume(byHour, byHour.copy(unit = "изделие")))
        assertFalse(scoreUsesVolume(byHour, byHour.copy(complete = false)))
        assertFalse(scoreUsesVolume(byHour, byHour.copy(volume = null)))
    }

    @Test
    fun serverDatesAndComparisonFieldsDecode() {
        val catalog =
            Json.decodeFromString<StatisticsCatalog>(
                """
                {
                  "companies": [{"id":"a","name":"А","localDate":"2025-03-30"}],
                  "places":[],"cameras":[],"types":[]
                }
                """.trimIndent(),
            )
        val snapshot =
            Json.decodeFromString<StatisticsSnapshot>(
                """
                {
                  "id":"march-february", "comparableDays":27,
                  "primary":{
                    "coverage":"PARTIAL", "reportingCompanies":2, "total":150, "comparableTotal":120,
                    "safety":{"points":null,"complete":false},
                    "hourly":[{"label":"02:00 (второй)","hour":2,"occurrence":2,"count":3}]
                  },
                  "comparison":{"coverage":"COMPLETE","reportingCompanies":2,"total":108,"comparableTotal":100}
                }
                """.trimIndent(),
            )

        assertEquals(LocalDate(2025, 3, 30), catalog.companies.single().localDate)
        assertEquals(27, snapshot.comparableDays)
        assertEquals(120, snapshot.primary.comparableTotal)
        assertEquals(100, snapshot.comparison.comparableTotal)
        assertEquals(StatisticsScore(complete = false), snapshot.primary.safety)
        assertEquals(StatisticsPoint("02:00 (второй)", 3, hour = 2, occurrence = 2), snapshot.primary.hourly.single())
    }

    @Test
    fun initialDateUsesCompanyScopeAndCanCrossMonthBoundary() {
        val catalog =
            StatisticsCatalog(
                listOf(
                    StatisticsCompany("east", "Восток", localDate = LocalDate(2025, 4, 1)),
                    StatisticsCompany("west", "Запад", localDate = LocalDate(2025, 3, 31)),
                ),
                emptyList(),
                emptyList(),
                emptyList(),
            )
        assertEquals(LocalDate(2025, 4, 1), catalog.localDate(setOf("east")))
        assertEquals(LocalDate(2025, 3, 31), catalog.localDate(setOf("east", "west")))
    }

    @Test
    fun partialCoverageCanCompareCompleteDayPairs() {
        val firstPeriod = StatisticsPeriod(LocalDate(2025, 3, 1), LocalDate(2025, 3, 30))
        val secondPeriod = StatisticsPeriod(LocalDate(2025, 2, 1), LocalDate(2025, 2, 28))
        val query =
            StatisticsQuery(
                StatisticsSelection(setOf("a", "b"), firstPeriod),
                StatisticsSelection(setOf("a", "b"), secondPeriod),
            )
        val snapshot =
            StatisticsSnapshot(
                "march",
                StatisticsTotals(Coverage.PARTIAL, 2, total = 150, comparableTotal = 120),
                StatisticsTotals(Coverage.COMPLETE, 2, total = 108, comparableTotal = 100),
                comparableDays = 27,
            )
        assertEquals(20 to 20.0, snapshot.comparableDelta(query))
        assertEquals(
            120 to null,
            snapshot.copy(comparison = snapshot.comparison.copy(comparableTotal = 0)).comparableDelta(query),
        )
        assertEquals(null, snapshot.copy(comparableDays = 0).comparableDelta(query))
        assertEquals(
            null,
            snapshot.comparableDelta(query.copy(comparison = query.comparison.copy(companies = setOf("a")))),
        )
    }

    @Test
    fun hourlyAxisAlignsRepeatedHourAndLeavesMissingHourEmpty() {
        val first =
            listOf(
                StatisticsPoint("02:00", 3, hour = 2),
                StatisticsPoint("02:00", 4, hour = 2, occurrence = 2),
                StatisticsPoint("03:00", 2, hour = 3),
            ).hourlyIndex()
        val second = listOf(StatisticsPoint("03:00", 6, hour = 3)).hourlyIndex()
        val axis = hourlyAxis(first.keys + second.keys)

        assertEquals(25, axis.size)
        assertEquals(listOf(3, 4, 2), axis.subList(2, 5).map { first[it]?.count })
        assertEquals(listOf(null, null, 6), axis.subList(2, 5).map { second[it]?.count })
    }
}
