package studio.acmenra.control.feature.audit

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.ui.time.ensureTimezoneDatabaseInitialized
import studio.acmenra.control.feature.audit.data.KtorAuditRepository
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditDetails
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditOptions
import studio.acmenra.control.feature.audit.domain.AuditPage
import studio.acmenra.control.feature.audit.domain.AuditPeriod
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditResult
import studio.acmenra.control.feature.audit.domain.AuditValue
import studio.acmenra.control.feature.audit.domain.ParticipantKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class KtorAuditRepositoryTest {
    init {
        ensureTimezoneDatabaseInitialized()
    }

    private val zone = TimeZone.of("Asia/Yekaterinburg")
    private val day = LocalDate(2026, 12, 11)
    private val query =
        AuditQuery(
            period = AuditPeriod(day, day),
            employeeIds = setOf("employee 2", "employee/1"),
            deviceIds = setOf("device/1"),
            actionCodes = setOf("ROLE_CHANGED"),
        )

    @Test
    fun sendsCompanyScopedFiltersPeriodAndCursor() =
        runTest {
            client { request ->
                assertEquals("/api/v1/companies/company%2F1/audit/events", request.url.encodedPath)
                assertEquals(listOf("employee 2", "employee/1"), request.url.parameters.getAll("employee_ids"))
                assertEquals(listOf("device/1"), request.url.parameters.getAll("device_ids"))
                assertEquals("ROLE_CHANGED", request.url.parameters["action_codes"])
                assertEquals("2026-12-10T19:00:00Z", request.url.parameters["from"])
                assertEquals("2026-12-11T19:00:00Z", request.url.parameters["to_exclusive"])
                assertEquals("page 2", request.url.parameters["cursor"])
                assertEquals("no-store", request.headers[HttpHeaders.CacheControl])
                respond("""{"items":[],"next_cursor":null,"has_any_events":true}""", headers = jsonHeaders)
            }.use { http ->
                val page =
                    assertIs<AuditResult.Success<*>>(
                        KtorAuditRepository(http, AuditCalendar(zone)).events("company/1", query, "page 2"),
                    ).data
                assertEquals(true, assertIs<AuditPage>(page).hasAnyEvents)
            }
        }

    @Test
    fun mapsParticipantsUnknownEmptyAndRedactedValues() =
        runTest {
            client { request ->
                assertEquals("/api/v1/companies/company/audit/events/event%2F1", request.url.encodedPath)
                respond(
                    """
                    {
                      "event_id":"event/1","occurred_at":"2026-12-11T01:00:00Z","action_code":"ROLE_CHANGED",
                      "actor":{"type":"DEVICE","id":"device"},
                      "target":{"type":"EMPLOYEE","name":"Анна"},
                      "changes":[
                        {"label":"Роль","after":"Оператор"},
                        {"label":"Подразделение","before":null},
                        {"label":"Секрет","values_redacted":true,"after":"secret"}
                      ]
                    }
                    """.trimIndent(),
                    headers = jsonHeaders,
                )
            }.use { http ->
                val response = KtorAuditRepository(http, AuditCalendar(zone)).details("company", query, "event/1")
                val details =
                    assertIs<AuditResult.Success<AuditDetails>>(
                        response,
                    ).data
                assertEquals(ParticipantKind.DEVICE, details.event.actor?.kind)
                assertEquals(ParticipantKind.EMPLOYEE, details.target?.kind)
                assertNull(details.event.actor?.name)
                assertEquals(AuditValue.Unknown, details.changes[0].before)
                assertEquals(AuditValue.Text("Оператор"), details.changes[0].after)
                assertEquals(AuditValue.Empty, details.changes[1].before)
                assertEquals(AuditValue.Unknown, details.changes[2].after)
            }
        }

    @Test
    fun mapsAccessNotFoundAndExpiredOptionCursor() =
        runTest {
            val statuses = listOf(HttpStatusCode.Forbidden, HttpStatusCode.NotFound, HttpStatusCode.UnprocessableEntity)
            var calls = 0
            client { request ->
                val status = statuses[calls++]
                if (status == HttpStatusCode.UnprocessableEntity) {
                    assertEquals("/api/v1/companies/company/audit/filter-options", request.url.encodedPath)
                    assertEquals("devices", request.url.parameters["kind"])
                    assertEquals("edge 12", request.url.parameters["q"])
                    assertEquals("cursor", request.url.parameters["cursor"])
                }
                respond(
                    """{"error":"INVALID_PAGINATION_CURSOR"}""",
                    status = status,
                    headers = jsonHeaders,
                )
            }.use { http ->
                val repository = KtorAuditRepository(http, AuditCalendar(zone))
                assertIs<AuditResult.Forbidden>(repository.events("company", query))
                assertEquals(AuditResult.Failure.NOT_FOUND, repository.details("company", query, "event"))
                assertEquals(
                    AuditResult.Failure.INVALID_CURSOR,
                    repository.options("company", AuditOptionKind.DEVICES, "edge 12", "cursor"),
                )
            }
        }

    @Test
    fun accessDenialCarriesTheRefreshResultAndFilterOptionsCarryTheNextCursor() =
        runTest {
            val revalidation = CompletableDeferred<TenantContextState?>()
            var awaited: Pair<String, String?>? = null
            client { request ->
                if (request.url.encodedPath.endsWith("/events")) {
                    respond("""{"error":"PERMISSION_DENIED"}""", HttpStatusCode.Forbidden, jsonHeaders)
                } else {
                    respond(
                        """{"items":[{"id":"u-12","label":"Анна","status":"DELETED"}],"next_cursor":"page-2"}""",
                        headers = jsonHeaders,
                    )
                }
            }.use { http ->
                val repository =
                    KtorAuditRepository(http, AuditCalendar(zone)) { company, error ->
                        awaited = company to error
                        revalidation
                    }
                val denial = assertIs<AuditResult.Forbidden>(repository.events("company", query))
                assertSame(revalidation, denial.revalidation)
                assertEquals("company" to "PERMISSION_DENIED", awaited)
                val options = repository.options("company", AuditOptionKind.EMPLOYEES, "Анна")
                val page =
                    assertIs<AuditResult.Success<AuditOptions>>(
                        options,
                    ).data
                assertEquals("page-2", page.nextCursor)
                assertEquals("DELETED", page.items.single().status)
            }
        }

    private fun client(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData): HttpClient =
        HttpClient(MockEngine) {
            engine { addHandler(handler) }
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }

    private companion object {
        val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    }
}
