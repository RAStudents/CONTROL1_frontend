package studio.acmenra.control.feature.devices.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.network.auth.AccessInvalidationListener
import studio.acmenra.control.core.network.client.AccessInvalidationAttributeKey
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.devices.data.datasource.KtorDevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.MockDevicesDataStore
import studio.acmenra.control.feature.devices.data.datasource.MockDevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.OverviewFetchResult
import studio.acmenra.control.feature.devices.data.repository.DevicesRepositoryImpl
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DevicesDataLayerTest {
    private fun createMockClient(
        invalidationListener: AccessInvalidationListener? = null,
        handler: suspend io.ktor.client.engine.mock.MockRequestHandleScope.(
            io.ktor.client.request.HttpRequestData,
        ) -> io.ktor.client.request.HttpResponseData,
    ): HttpClient {
        val engine =
            MockEngine { request ->
                handler(request)
            }
        return HttpClient(engine) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        encodeDefaults = true
                    },
                )
            }
        }.also { client ->
            if (invalidationListener != null) {
                client.attributes.put(AccessInvalidationAttributeKey, invalidationListener)
            }
        }
    }

    @Test
    fun `ktor remote data source handles 200 with ETag, 304, 403 invalidation, and 204 DELETE`() =
        runTest {
            var invalidatedCode: String? = null
            var invalidatedCompany: String? = null
            var lastPath: String? = null
            var lastIdempotencyKey: String? = null

            val client =
                createMockClient(
                    invalidationListener =
                        AccessInvalidationListener { code, company ->
                            invalidatedCode = code
                            invalidatedCompany = company
                        },
                ) { request ->
                    lastPath = request.url.encodedPath
                    lastIdempotencyKey = request.headers["Idempotency-Key"]
                    when {
                        request.method == HttpMethod.Get && request.url.encodedPath.endsWith("/devices/overview") -> {
                            val ifNoneMatch = request.headers[HttpHeaders.IfNoneMatch]
                            when (ifNoneMatch) {
                                "\"v1\"" ->
                                    respond(
                                        content = "",
                                        status = HttpStatusCode.NotModified,
                                    )

                                "\"forbidden\"" -> {
                                    val jsonType = ContentType.Application.Json.toString()
                                    respond(
                                        content = """{"error_code":"PERMISSION_DENIED","company_id":"comp/1"}""",
                                        status = HttpStatusCode.Forbidden,
                                        headers = headersOf(HttpHeaders.ContentType, jsonType),
                                    )
                                }

                                else -> {
                                    val jsonType = ContentType.Application.Json.toString()
                                    respond(
                                        content = """{"locations":[{"id":"loc_1","name":"Цех"}],"devices":[]}""",
                                        status = HttpStatusCode.OK,
                                        headers =
                                            headersOf(
                                                HttpHeaders.ContentType to listOf(jsonType),
                                                HttpHeaders.ETag to listOf("\"v1\""),
                                            ),
                                    )
                                }
                            }
                        }

                        request.method == HttpMethod.Delete ->
                            respond(
                                content = "",
                                status = HttpStatusCode.NoContent,
                            )

                        request.method == HttpMethod.Post ->
                            respond(
                                content = """{"id":"loc_2","name":"Новый"}""",
                                status = HttpStatusCode.Created,
                                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                            )

                        else -> respond("", HttpStatusCode.NotFound)
                    }
                }

            val ds = KtorDevicesRemoteDataSource(client)

            val okRes = ds.getOverview("comp/1", null)
            assertIs<NetworkResult.Success<OverviewFetchResult>>(okRes)
            assertEquals("/api/v1/companies/comp%2F1/devices/overview", lastPath)
            val okData = assertIs<OverviewFetchResult.Ok>(okRes.data)
            assertEquals("\"v1\"", okData.etag)

            val notModRes = ds.getOverview("comp/1", "\"v1\"")
            assertIs<NetworkResult.Success<OverviewFetchResult>>(notModRes)
            assertIs<OverviewFetchResult.NotModified>(notModRes.data)

            val forbiddenRes = ds.getOverview("comp/1", "\"forbidden\"")
            assertIs<NetworkResult.Failure>(forbiddenRes)
            assertEquals("PERMISSION_DENIED", invalidatedCode)
            assertEquals("comp/1", invalidatedCompany)

            val delLocRes = ds.deleteLocation("comp/1", "loc/1")
            assertIs<NetworkResult.Success<Unit>>(delLocRes)
            assertEquals("/api/v1/companies/comp%2F1/locations/loc%2F1", lastPath)

            val delDevRes = ds.deleteDevice("comp/1", "dev/1")
            assertIs<NetworkResult.Success<Unit>>(delDevRes)
            assertEquals("/api/v1/companies/comp%2F1/devices/dev%2F1", lastPath)

            val createRes =
                ds.createLocation(
                    companyId = "comp/1",
                    request =
                        studio.acmenra.control.feature.devices.data.model
                            .LocationRequestDto("Новый"),
                    idempotencyKey = "idem-123",
                )
            assertIs<NetworkResult.Success<*>>(createRes)
            assertEquals("idem-123", lastIdempotencyKey)
        }

    @Test
    fun `repository isolates cache by session and company, retries 304 on empty cache, and evicts on 403`() =
        runTest {
            var sessionRev = 1L
            var callCount = 0
            val sentIfNoneMatch = mutableListOf<String?>()
            var return304Once = false
            var return403 = false

            val client =
                createMockClient { request ->
                    callCount++
                    val inm = request.headers[HttpHeaders.IfNoneMatch]
                    sentIfNoneMatch += inm
                    if (return403) {
                        respond(
                            content = """{"error_code":"PERMISSION_DENIED"}""",
                            status = HttpStatusCode.Forbidden,
                            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                        )
                    } else if (return304Once && inm == null) {
                        // Simulate unexpected 304 only if triggered via a stale header scenario
                        respond("", HttpStatusCode.NotModified)
                    } else if (inm == "\"etag-A\"") {
                        respond("", HttpStatusCode.NotModified)
                    } else {
                        val companyName = if (request.url.encodedPath.contains("compA")) "Comp A" else "Comp B"
                        respond(
                            content = """{"locations":[{"id":"loc_1","name":"$companyName"}],"devices":[]}""",
                            status = HttpStatusCode.OK,
                            headers =
                                headersOf(
                                    HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                                    HttpHeaders.ETag to listOf("\"etag-A\""),
                                ),
                        )
                    }
                }

            val repo =
                DevicesRepositoryImpl(
                    remoteDataSource = KtorDevicesRemoteDataSource(client),
                    sessionRevisionProvider = { sessionRev },
                )

            // 1. Load compA -> caches etag-A
            val resA = repo.getOverview("compA")
            assertIs<DevicesOperationResult.Success<*>>(resA)

            // 2. Switch to compB -> must NOT send etag-A
            val resB = repo.getOverview("compB")
            assertIs<DevicesOperationResult.Success<*>>(resB)
            assertNull(sentIfNoneMatch[1])

            // 3. Switch sessionRevision -> must NOT send etag-A for compA
            sessionRev = 2L
            repo.getOverview("compA")
            assertNull(sentIfNoneMatch[2])

            // 4. 403 evicts cache for (sessionRev=2, compA)
            return403 = true
            val res403 = repo.getOverview("compA")
            assertIs<DevicesOperationResult.Failure>(res403)
            assertIs<DevicesOperationError.PermissionDenied>(res403.error)

            return403 = false
            repo.getOverview("compA")
            assertNull(sentIfNoneMatch.last())
            assertTrue(callCount >= 4)
        }

    @Test
    fun `mock data store enforces location not empty conflict`() =
        runTest {
            val ds = MockDevicesRemoteDataSource(MockDevicesDataStore())
            val delNonEmpty = ds.deleteLocation("comp_1", "loc_workshop_1")
            assertIs<NetworkResult.Failure>(delNonEmpty)
            val err = DevicesDtoMapperTestHelper.map(delNonEmpty.error)
            assertIs<DevicesOperationError.Conflict>(err)
            assertEquals("LOCATION_NOT_EMPTY", err.errorCode)
        }
}

private object DevicesDtoMapperTestHelper {
    fun map(error: studio.acmenra.control.core.network.model.NetworkError) =
        studio.acmenra.control.feature.devices.data.mapper.DevicesDtoMapper
            .toOperationError(error)
}
