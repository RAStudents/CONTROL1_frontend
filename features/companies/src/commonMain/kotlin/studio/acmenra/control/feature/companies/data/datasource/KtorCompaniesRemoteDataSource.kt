package studio.acmenra.control.feature.companies.data.datasource

import io.ktor.client.HttpClient
import io.ktor.client.call.body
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
import studio.acmenra.control.feature.companies.data.model.CompaniesDashboardResponseDto
import studio.acmenra.control.feature.companies.data.model.CreateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.FreezeCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.UpdateCompanyRequestDto
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto

class KtorCompaniesRemoteDataSource(
    private val httpClient: HttpClient,
) : CompaniesRemoteDataSource {
    override suspend fun getDashboard(ifNoneMatch: String?): NetworkResult<DashboardFetchResult> =
        try {
            val response =
                httpClient.get("/api/v1/vendor/companies/dashboard") {
                    if (!ifNoneMatch.isNullOrBlank()) {
                        header(HttpHeaders.IfNoneMatch, ifNoneMatch)
                    }
                }

            when {
                response.status == HttpStatusCode.NotModified -> {
                    NetworkResult.Success(DashboardFetchResult.NotModified, HttpStatusCode.NotModified.value)
                }

                response.status.isSuccess() -> {
                    val etag = response.headers[HttpHeaders.ETag]
                    val dto = response.body<CompaniesDashboardResponseDto>()
                    NetworkResult.Success(
                        data = DashboardFetchResult.Ok(snapshot = dto, etag = etag),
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
                    message = "Failed to deserialize companies dashboard: ${e.message}",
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

    override suspend fun createCompany(
        request: CreateCompanyRequestDto,
        idempotencyKey: String,
    ): NetworkResult<VendorCompanyCardDto> =
        httpClient.safeRequest {
            post("/api/v1/vendor/companies") {
                contentType(ContentType.Application.Json)
                header(IDEMPOTENCY_KEY_HEADER, idempotencyKey)
                setBody(request)
            }
        }

    override suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> {
        val encodedId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            patch("/api/v1/vendor/companies/$encodedId") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequestDto,
    ): NetworkResult<VendorCompanyCardDto> {
        val encodedId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/companies/$encodedId/freeze") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }
        }
    }

    override suspend fun unfreezeCompany(companyId: String): NetworkResult<VendorCompanyCardDto> {
        val encodedId = companyId.encodeURLPathPart()
        return httpClient.safeRequest {
            post("/api/v1/vendor/companies/$encodedId/unfreeze")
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

    private companion object {
        const val IDEMPOTENCY_KEY_HEADER = "Idempotency-Key"
    }
}
