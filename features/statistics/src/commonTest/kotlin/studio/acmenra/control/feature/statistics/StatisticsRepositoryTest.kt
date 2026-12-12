package studio.acmenra.control.feature.statistics

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatisticsRepositoryTest {
    private val date = LocalDate(2025, 3, 31)

    @Test
    fun mockKeepsDetailsAndWorkbookOnTheRequestedSnapshot() =
        runTest {
            val repository = MockStatisticsRepository(today = { date })
            val catalog = repository.catalog()
            val selection =
                StatisticsSelection(
                    catalog.companies.map { it.id }.toSet(),
                    StatisticsPeriod(LocalDate(2025, 3, 1), date),
                )
            val query = StatisticsQuery(selection, selection.copy(period = selection.period.comparable(date)))
            val original = repository.summarize(query)
            assertEquals(Coverage.PARTIAL, original.primary.coverage)
            assertEquals(27, original.comparableDays)
            val row =
                original.primary.breakdown
                    .getValue(StatisticsGroup.TYPES)
                    .first()
            val page = repository.details(original.id, false, row.id, null)
            val nextCursor = assertNotNull(page.nextCursor)
            val next = repository.details(original.id, false, row.id, nextCursor)
            assertEquals(row.count, page.byDay.sumOf { it.count })
            assertEquals(row.count, page.byCamera.sumOf { it.count })
            assertTrue(page.events.intersect(next.events.toSet()).isEmpty())
            val camera = catalog.cameras.first()
            val filtered = repository.summarize(query.copy(primary = selection.copy(cameras = setOf(camera.id))))
            assertTrue(assertNotNull(filtered.primary.total) < assertNotNull(original.primary.total))
            assertNull(filtered.primary.comparableTotal)
            val error =
                assertFailsWith<StatisticsFailure> {
                    repository.details(filtered.id, false, row.id, nextCursor)
                }
            assertEquals(400, error.status)
            assertEquals(page, repository.details(original.id, false, row.id, null))
            val workbook = repository.export(original.id)
            assertContentEquals(byteArrayOf(80, 75, 3, 4), workbook.copyOfRange(0, 4))
            val uncompressed = workbook.decodeToString()
            assertTrue(page.events.all { it.id in uncompressed })
            assertTrue("xl/charts/chart2.xml" in uncompressed && "xl/charts/chart3.xml" in uncompressed)
        }

    @Test
    fun mockWorkbookChartsKeepHourlyAndDailySeriesSeparate() =
        runTest {
            val repository = MockStatisticsRepository(today = { date })
            val company =
                repository
                    .catalog()
                    .companies
                    .first()
                    .id
            val single = StatisticsSelection(setOf(company), StatisticsPeriod(date, date))
            val week = single.copy(period = StatisticsPeriod(LocalDate(2025, 3, 24), LocalDate(2025, 3, 30)))
            for ((query, hourlySheet, dailySheet) in listOf(
                Triple(StatisticsQuery(single, week), "Динамика", "Динамика сравнения"),
                Triple(StatisticsQuery(week, single), "Динамика сравнения", "Динамика"),
            )) {
                val snapshot = repository.summarize(query)
                val xml = repository.export(snapshot.id).decodeToString()
                assertTrue("'$hourlySheet'!\$B\$2:\$B\$25" in xml)
                assertTrue("'$dailySheet'!\$B\$2:\$B\$8" in xml)
            }
        }

    @Test
    fun ktorUsesConfiguredApiAndSerializesBothSelectionsAndEncodedDetailArguments() =
        runTest {
            val selection = StatisticsSelection(setOf("plant"), StatisticsPeriod(date, date))
            val query = StatisticsQuery(selection, selection.copy(types = setOf("NO_HELMET")))
            val payload = byteArrayOf(80, 75, 3, 4)
            val engine =
                MockEngine { request ->
                    assertEquals("control.example", request.url.host)
                    assertEquals("no-store", request.headers[HttpHeaders.CacheControl])
                    val json = headersOf(HttpHeaders.ContentType, "application/json")
                    when (request.url.encodedPath) {
                        "/api/v1/statistics/catalog" ->
                            respond("""{"companies":[],"places":[],"cameras":[],"types":[]}""", headers = json)

                        "/api/v1/statistics/snapshots" -> {
                            assertEquals(HttpMethod.Post, request.method)
                            val posted =
                                Json.decodeFromString<StatisticsQuery>(
                                    request.body.toByteArray().decodeToString(),
                                )
                            assertEquals(query, posted)
                            val totals = StatisticsTotals(Coverage.COMPLETE, 1, total = 0)
                            respond(
                                Json.encodeToString(StatisticsSnapshot("snapshot/id", totals, totals)),
                                headers = json,
                            )
                        }

                        "/api/v1/statistics/snapshots/snapshot%2Fid/details" -> {
                            assertEquals("true", request.url.parameters["comparison"])
                            assertEquals("type / +", request.url.parameters["row"])
                            assertEquals("page + / 2", request.url.parameters["cursor"])
                            respond("""{"byDay":[],"byCamera":[],"events":[]}""", headers = json)
                        }

                        "/api/v1/statistics/snapshots/snapshot%2Fid/export" -> {
                            assertTrue(XLSX_MIME in request.headers[HttpHeaders.Accept].orEmpty())
                            respond(payload, headers = headersOf(HttpHeaders.ContentType, XLSX_MIME))
                        }

                        else -> error("Unexpected request: ${request.url}")
                    }
                }
            HttpClient(engine) {
                defaultRequest { url("https://control.example/") }
                install(ContentNegotiation) { json(Json) }
            }.use { client ->
                val repository = KtorStatisticsRepository(client)
                assertTrue(repository.catalog().companies.isEmpty())
                val snapshot = repository.summarize(query)
                val details = repository.details(snapshot.id, true, "type / +", "page + / 2")
                assertTrue(details.events.isEmpty())
                assertContentEquals(payload, repository.export(snapshot.id))
            }
        }

    @Test
    fun ktorPreservesHttpErrorsAndRejectsOversizeOrUnexpectedExportResponses() =
        runTest {
            var next = 0
            val oversized = (MAX_STATISTICS_EXPORT_BYTES + 1).toString()
            val largeFile =
                headersOf(
                    HttpHeaders.ContentType to listOf(XLSX_MIME),
                    HttpHeaders.ContentLength to listOf(oversized),
                )
            val engine =
                MockEngine {
                    when (next++) {
                        0 -> respond("", HttpStatusCode.Forbidden)
                        1 -> respond("", HttpStatusCode.Gone)
                        2 -> respond("", HttpStatusCode.ServiceUnavailable)
                        3 -> respond("", headers = largeFile)

                        else -> respond("HTML", headers = headersOf(HttpHeaders.ContentType, "text/html"))
                    }
                }
            HttpClient(engine).use { client ->
                val repository = KtorStatisticsRepository(client)
                assertEquals(403, assertFailsWith<StatisticsFailure> { repository.catalog() }.status)
                assertEquals(410, assertFailsWith<StatisticsFailure> { repository.export("test") }.status)
                assertEquals(
                    503,
                    assertFailsWith<StatisticsFailure> { repository.details("test", false, "ref", null) }.status,
                )
                assertFailsWith<StatisticsExportTooLarge> { repository.export("test") }
                assertFailsWith<StatisticsFailure> { repository.export("test") }
            }
        }
}
