package studio.acmenra.control.feature.companies.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.network.auth.AccessInvalidationListener
import studio.acmenra.control.core.network.client.AccessInvalidationAttributeKey
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.companies.data.datasource.CompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.datasource.DashboardFetchResult
import studio.acmenra.control.feature.companies.data.datasource.KtorCompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.datasource.MockCompaniesDataStore
import studio.acmenra.control.feature.companies.data.datasource.MockCompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.mapper.CompaniesDtoMapper
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.repository.CompaniesRepositoryImpl
import studio.acmenra.control.feature.companies.domain.model.CompaniesErrorCode
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompaniesDataLayerTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private fun createMockClient(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): HttpClient =
        HttpClient(MockEngine) {
            engine {
                addHandler(handler)
            }
            install(ContentNegotiation) {
                json(json)
            }
        }

    @Test
    fun ktorRemoteDataSourceHandlesEtag304IdempotencyAndVendor403Invalidation() =
        runTest {
            var requestIndex = 0
            val capturedHeaders = mutableListOf<Pair<String?, String?>>()
            val invalidationCalls = mutableListOf<Pair<String?, String?>>()
            val client =
                createMockClient { request ->
                    capturedHeaders.add(
                        request.headers[HttpHeaders.IfNoneMatch] to request.headers["Idempotency-Key"],
                    )
                    when (requestIndex++) {
                        0 -> {
                            assertEquals(HttpMethod.Get, request.method)
                            assertEquals("/api/v1/vendor/companies/dashboard", request.url.encodedPath)
                            respond(
                                content =
                                    """
                                    {
                                      "server_time": "2026-12-09T10:00:00Z",
                                      "companies": [
                                        {
                                          "id": "comp_1",
                                          "name": "Acme",
                                          "business_timezone": "Europe/Moscow",
                                          "status": "ACTIVE",
                                          "is_billing_expired": false,
                                          "expires_at": "2027-01-01",
                                          "active_employees_count": 4,
                                          "max_employees": 20,
                                          "devices_summary": {
                                            "error_count": 1,
                                            "warning_count": 2,
                                            "unknown_count": 3,
                                            "online_ok_count": 4
                                          }
                                        }
                                      ]
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.OK,
                                headers =
                                    headersOf(
                                        HttpHeaders.ContentType to listOf("application/json"),
                                        HttpHeaders.ETag to listOf("\"etag-v1\""),
                                    ),
                            )
                        }

                        1 ->
                            respond(
                                content = "",
                                status = HttpStatusCode.NotModified,
                            )

                        2 -> {
                            assertEquals(HttpMethod.Post, request.method)
                            assertEquals("/api/v1/vendor/companies", request.url.encodedPath)
                            respond(
                                content =
                                    """{"error_code":"ACCOUNT_FROZEN","message":"Account is frozen"}""",
                                status = HttpStatusCode.Conflict,
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }

                        else -> {
                            respond(
                                content = """{"error_code":"PERMISSION_DENIED","company_id":"dashboard"}""",
                                status = HttpStatusCode.Forbidden,
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                        }
                    }
                }
            client.attributes.put(
                AccessInvalidationAttributeKey,
                AccessInvalidationListener { errorCode, companyId ->
                    invalidationCalls.add(errorCode to companyId)
                },
            )

            val ds = KtorCompaniesRemoteDataSource(client)
            val mapper = CompaniesDtoMapper()
            val repo = CompaniesRepositoryImpl(remoteDataSource = ds, mapper = mapper)

            // First fetch succeeds and caches ETag
            val first = repo.getDashboard()
            assertTrue(first is CompaniesOperationResult.Success)
            assertEquals(1, first.data.companies.size)
            val loadedFirst = first.data.companies.first()
            assertEquals(2, loadedFirst.devicesSummary.warningCount)

            // Second fetch sends If-None-Match and handles 304 seamlessly
            val second = repo.getDashboard()
            assertTrue(second is CompaniesOperationResult.Success)
            assertEquals("\"etag-v1\"", capturedHeaders[1].first)

            // Create failure parses Conflict ACCOUNT_FROZEN and forwards Idempotency-Key
            val createRes =
                repo.createCompany(
                    CreateCompanyRequest(
                        name = "New Co",
                        businessTimezone = "Europe/Moscow",
                        maxEmployees = 10,
                        expiresAt = LocalDate(2027, 1, 1),
                        responsibleEmail = "Owner@Co.ru",
                        responsibleFullName = "Owner",
                        responsiblePosition = null,
                        idempotencyKey = "idem-co-1",
                    ),
                )
            assertTrue(createRes is CompaniesOperationResult.Failure)
            val conflict = createRes.error as CompaniesOperationError.Conflict
            assertEquals(CompaniesErrorCode.ACCOUNT_FROZEN, conflict.code)
            assertEquals("idem-co-1", capturedHeaders[2].second)

            // 403 on vendor dashboard invalidates globally without extracting tenant companyId
            val forbiddenRes = repo.getDashboard(forceRefresh = true)
            assertTrue(forbiddenRes is CompaniesOperationResult.Failure)
            assertTrue(forbiddenRes.error is CompaniesOperationError.PermissionDenied)
            assertEquals(listOf<Pair<String?, String?>>("PERMISSION_DENIED" to null), invalidationCalls)
        }

    @Test
    fun repositoryHandlesSessionRevisionCacheIsolationAndMissingCache304Retry() =
        runTest {
            var sessionRev = 1L
            var fetchCalls = 0
            val store = MockCompaniesDataStore()
            val backingDs = MockCompaniesRemoteDataSource(store)
            val repo = CompaniesRepositoryImpl(remoteDataSource = backingDs, sessionRevisionProvider = { sessionRev })

            // Missing cache 304 retry via wrapper
            val retryDs =
                object : CompaniesRemoteDataSource by backingDs {
                    override suspend fun getDashboard(ifNoneMatch: String?): NetworkResult<DashboardFetchResult> {
                        fetchCalls++
                        return if (fetchCalls == 1) {
                            NetworkResult.Success(DashboardFetchResult.NotModified, 304)
                        } else {
                            backingDs.getDashboard(ifNoneMatch)
                        }
                    }
                }
            val retryRepo =
                CompaniesRepositoryImpl(
                    remoteDataSource = retryDs,
                    sessionRevisionProvider = { sessionRev },
                )
            val recovered = retryRepo.getDashboard()
            assertTrue(recovered is CompaniesOperationResult.Success)
            assertEquals(2, fetchCalls)
            assertTrue(recovered.data.companies.any { it.id == "comp_1" })

            // Session revision isolation resets ETag cache
            assertTrue(repo.getDashboard() is CompaniesOperationResult.Success)
            sessionRev = 2L
            assertTrue(repo.getDashboard() is CompaniesOperationResult.Success)
        }

    @Test
    fun mockStoreSupportsCreateIdempotencyFreezeUnfreezeAndAutoBillingRecovery() =
        runTest {
            val store = MockCompaniesDataStore()
            val ds = MockCompaniesRemoteDataSource(store)

            val snap1 = (ds.getDashboard() as NetworkResult.Success).data as DashboardFetchResult.Ok
            val notMod = (ds.getDashboard(snap1.etag) as NetworkResult.Success).data
            assertTrue(notMod is DashboardFetchResult.NotModified)

            // Frozen responsible account returns 409 ACCOUNT_FROZEN
            val createReq =
                CreateCompanyRequestDto(
                    name = "Blocked Co",
                    businessTimezone = "Europe/Moscow",
                    maxEmployees = 15,
                    expiresAt = "2027-06-01",
                    responsibleEmail = "frozen@amber.ru",
                    responsibleFullName = "Frozen Owner",
                )
            val frozenRes = ds.createCompany(createReq, "idem-1")
            assertTrue(frozenRes is NetworkResult.Failure)
            assertEquals(
                CompaniesErrorCode.ACCOUNT_FROZEN,
                (CompaniesDtoMapper().toOperationError(frozenRes.error) as CompaniesOperationError.Conflict).code,
            )

            // Valid create + idempotency replay + payload mismatch
            val validReq = createReq.copy(responsibleEmail = "owner@newco.ru")
            val created1 = (ds.createCompany(validReq, "idem-2") as NetworkResult.Success).data
            val replayed = (ds.createCompany(validReq, "idem-2") as NetworkResult.Success).data
            assertEquals(created1.id, replayed.id)
            assertEquals(1, created1.activeEmployeesCount)

            val mismatch = ds.createCompany(validReq.copy(name = "Other"), "idem-2")
            assertTrue(mismatch is NetworkResult.Failure)
            assertTrue(
                CompaniesDtoMapper().toOperationError(mismatch.error) is CompaniesOperationError.ValidationError,
            )

            // Extending BILLING_DEBT expired comp_4 auto-clears restriction to ACTIVE
            val unfreezeBlocked = ds.unfreezeCompany("comp_4")
            assertTrue(unfreezeBlocked is NetworkResult.Failure)
            assertEquals(
                CompaniesErrorCode.STATE_CONFLICT,
                (CompaniesDtoMapper().toOperationError(unfreezeBlocked.error) as CompaniesOperationError.Conflict).code,
            )

            val extendedExpired =
                (
                    ds.updateCompany(
                        "comp_4",
                        UpdateCompanyRequestDto(expiresAt = "2027-02-01"),
                    ) as NetworkResult.Success
                ).data
            assertEquals(CompanyStatus.ACTIVE, extendedExpired.status)
            assertFalse(extendedExpired.isBillingExpired)
            assertNull(extendedExpired.restriction)

            // Extending manual freeze comp_3 does NOT unfreeze it, explicit unfreeze does
            val updatedManual =
                (
                    ds.updateCompany(
                        "comp_3",
                        UpdateCompanyRequestDto(maxEmployees = 2),
                    ) as NetworkResult.Success
                ).data
            assertEquals(CompanyStatus.RESTRICTED, updatedManual.status)
            assertEquals(2, updatedManual.maxEmployees)

            val unfrozenManual = (ds.unfreezeCompany("comp_3") as NetworkResult.Success).data
            assertEquals(CompanyStatus.ACTIVE, unfrozenManual.status)

            val refrozen =
                (
                    ds.freezeCompany(
                        "comp_3",
                        FreezeCompanyRequestDto(type = RestrictionType.MAINTENANCE, reason = "Work"),
                    ) as NetworkResult.Success
                ).data
            assertEquals(CompanyStatus.RESTRICTED, refrozen.status)
            assertEquals(RestrictionType.MAINTENANCE, refrozen.restriction?.type)
        }
}
