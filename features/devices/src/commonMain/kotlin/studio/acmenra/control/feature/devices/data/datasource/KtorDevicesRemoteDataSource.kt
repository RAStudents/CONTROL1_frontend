package studio.acmenra.control.feature.devices.data.datasource

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import studio.acmenra.control.core.network.client.AccessInvalidationAttributeKey
import studio.acmenra.control.core.network.client.isConnectivityError
import studio.acmenra.control.core.network.client.parseErrorDetails
import studio.acmenra.control.core.network.client.safeRequest
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DeviceRequestDto
import studio.acmenra.control.feature.devices.data.model.DevicesOverviewDto
import studio.acmenra.control.feature.devices.data.model.LocationRequestDto

class KtorDevicesRemoteDataSource(
    private val httpClient: HttpClient,
) : DevicesRemoteDataSource {
    override suspend fun getOverview(
        companyId: String,
        ifNoneMatch: String?,
    ): NetworkResult<OverviewFetchResult> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        return try {
            val response =
                httpClient.get("/api/v1/companies/$encodedCompanyId/devices/overview") {
                    if (!ifNoneMatch.isNullOrBlank()) {
                        header(HttpHeaders.IfNoneMatch, ifNoneMatch)
                    }
                }

            when {
                response.status == HttpStatusCode.NotModified -> {
                    NetworkResult.Success(OverviewFetchResult.NotModified, HttpStatusCode.NotModified.value)
                }

                response.status.isSuccess() -> {
                    val etag = response.headers[HttpHeaders.ETag]
                    val dto = response.body<DevicesOverviewDto>()
                    NetworkResult.Success(
                        data = OverviewFetchResult.Ok(overview = dto, etag = etag),
                        statusCode = response.status.value,
                    )
                }

                else -> {
                    val errorBody = readErrorBodySafely(response)
                    if (response.status == HttpStatusCode.Forbidden) {
                        notifyAccessInvalidated(errorBody, response)
                    }
                    NetworkResult.Failure(
                        NetworkError.Http(
                            statusCode = response.status.value,
                            message = response.status.description,
                            errorBody = errorBody,
                        ),
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SerializationException) {
            NetworkResult.Failure(
                NetworkError.Serialization(
                    message = "Failed to deserialize devices overview: ${e.message}",
                    cause = e,
                ),
            )
        } catch (e: Exception) {
            if (isConnectivityError(e)) {
                NetworkResult.Failure(NetworkError.Connectivity(message = e.message, cause = e))
            } else {
                NetworkResult.Failure(NetworkError.Unknown(message = e.message, cause = e))
            }
        }
    }

    override suspend fun createLocation(
        companyId: String,
        request: LocationRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceLocationDto> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$encodedCompanyId/locations") {
                contentType(ContentType.Application.Json)
                header("Idempotency-Key", idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun updateLocation(
        companyId: String,
        locationId: String,
        request: LocationRequestDto,
    ): NetworkResult<DeviceLocationDto> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        val encodedLocationId = locationId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/companies/$encodedCompanyId/locations/$encodedLocationId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun deleteLocation(
        companyId: String,
        locationId: String,
    ): NetworkResult<Unit> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        val encodedLocationId = locationId.encodeURLPathPart()
        return httpClient.safeRequest {
            delete("/api/v1/companies/$encodedCompanyId/locations/$encodedLocationId")
        }
    }

    override suspend fun createDevice(
        companyId: String,
        request: DeviceRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceItemDto> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/companies/$encodedCompanyId/devices") {
                contentType(ContentType.Application.Json)
                header("Idempotency-Key", idempotencyKey)
                setBody(request)
            }
        }
    }

    override suspend fun updateDevice(
        companyId: String,
        deviceId: String,
        request: DeviceRequestDto,
    ): NetworkResult<DeviceItemDto> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        val encodedDeviceId = deviceId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/companies/$encodedCompanyId/devices/$encodedDeviceId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun deleteDevice(
        companyId: String,
        deviceId: String,
    ): NetworkResult<Unit> {
        val encodedCompanyId = companyId.encodeURLPathPart()
        val encodedDeviceId = deviceId.encodeURLPathPart()
        return httpClient.safeRequest {
            delete("/api/v1/companies/$encodedCompanyId/devices/$encodedDeviceId")
        }
    }

    private suspend fun readErrorBodySafely(response: HttpResponse): String? =
        try {
            response.bodyAsText().takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private suspend fun notifyAccessInvalidated(
        errorBody: String?,
        response: HttpResponse,
    ) {
        val listener = httpClient.attributes.getOrNull(AccessInvalidationAttributeKey) ?: return
        val (errorCode, parsedCompanyId) = parseErrorDetails(errorBody, response.request)
        try {
            listener.onAccessInvalidated(errorCode, parsedCompanyId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Secondary access invalidation failure must not mask the HTTP response
        }
    }
}
