package studio.acmenra.control.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpRequest
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.HttpStatusCode
import io.ktor.http.decodeURLPart
import io.ktor.http.isSuccess
import io.ktor.util.AttributeKey
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.network.auth.AccessInvalidationListener
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult

val AccessInvalidationAttributeKey =
    AttributeKey<AccessInvalidationListener>("AccessInvalidationListener")

val SkipAccessInvalidationAttributeKey =
    AttributeKey<Boolean>("SkipAccessInvalidation")

val SkipAccessInvalidationCodesAttributeKey =
    AttributeKey<Set<String>>("SkipAccessInvalidationCodes")

private val ACCESS_QUERY_ENDPOINT_REGEX =
    Regex("(?:^|/)(?:api/v\\d+/)?(?:auth/context|companies/[^/]+/access)$")

fun isAccessQueryEndpoint(path: String): Boolean {
    val cleanPath = (if (path.startsWith("/")) path else "/$path").trimEnd('/')
    return cleanPath.contains(ACCESS_QUERY_ENDPOINT_REGEX)
}

@Serializable
private data class ErrorBodyPayload(
    @SerialName("error") val error: String? = null,
    @SerialName("error_code") val errorCode: String? = null,
    @SerialName("company_id") val companyId: String? = null,
)

private val errorJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

private val VENDOR_ENDPOINT_REGEX =
    Regex("^(?:.*?/api/v\\d+)?/vendor(?:/.*)?$")

private val TENANT_ENDPOINT_REGEX =
    Regex("^(?:.*?/)?(?:api/v\\d+/)?companies/([^/]+)(?:/.*)?$")

private val RESERVED_COMPANY_SEGMENTS =
    setOf("health", "metrics", "status", "check", "ping", "all", "me", "search")

fun parseErrorDetails(
    errorBody: String?,
    request: HttpRequest,
): Pair<String?, String?> {
    var errorCode: String? = null
    var companyId: String? = null

    val path = request.url.encodedPath
    val cleanPath = (if (path.startsWith("/")) path else "/$path").trimEnd('/')
    val isVendorRoute = VENDOR_ENDPOINT_REGEX.matches(cleanPath)

    if (!errorBody.isNullOrBlank()) {
        val payload = runCatching { errorJson.decodeFromString<ErrorBodyPayload>(errorBody) }.getOrNull()
        if (payload != null) {
            errorCode = payload.error ?: payload.errorCode
            if (!isVendorRoute) {
                companyId = payload.companyId
            }
        }
    }

    if (!isVendorRoute && companyId.isNullOrBlank()) {
        val match = TENANT_ENDPOINT_REGEX.matchEntire(cleanPath)
        if (match != null) {
            val candidate = match.groupValues[1].decodeURLPart()
            if (candidate.isNotBlank() && candidate !in RESERVED_COMPANY_SEGMENTS) {
                companyId = candidate
            }
        }
    }

    return errorCode to companyId
}

suspend inline fun <reified T> HttpClient.safeRequest(
    crossinline block: suspend HttpClient.() -> HttpResponse,
): NetworkResult<T> =
    try {
        val response = this.block()

        if (response.status.isSuccess()) {
            try {
                val body = response.body<T>()
                NetworkResult.Success(data = body, statusCode = response.status.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SerializationException) {
                NetworkResult.Failure(
                    NetworkError.Serialization(
                        message = "Failed to deserialize response: ${e.message}",
                        cause = e,
                    ),
                )
            } catch (e: Exception) {
                if (isConnectivityError(e)) {
                    NetworkResult.Failure(
                        NetworkError.Connectivity(
                            message = "Connection lost while reading response: ${e.message}",
                            cause = e,
                        ),
                    )
                } else {
                    NetworkResult.Failure(
                        NetworkError.Unknown(
                            message = e.message ?: "Failed to read response body",
                            cause = e,
                        ),
                    )
                }
            } catch (e: Throwable) {
                if (isConnectivityError(e)) {
                    NetworkResult.Failure(
                        NetworkError.Connectivity(
                            message = "Connection lost while reading response: ${e.message}",
                            cause = e,
                        ),
                    )
                } else {
                    throw e
                }
            }
        } else {
            val errorBody = response.readErrorBodySafely()
            if (response.status == HttpStatusCode.Forbidden) {
                val skipExplicit = response.request.attributes.getOrNull(SkipAccessInvalidationAttributeKey) == true
                val path = response.request.url.encodedPath
                val isAccessEndpoint = skipExplicit || isAccessQueryEndpoint(path)
                if (!isAccessEndpoint) {
                    val listener = attributes.getOrNull(AccessInvalidationAttributeKey)
                    if (listener != null) {
                        val (errorCode, companyId) = parseErrorDetails(errorBody, response.request)
                        val skipCodes =
                            response.request.attributes
                                .getOrNull(SkipAccessInvalidationCodesAttributeKey)
                                .orEmpty()
                        if (errorCode !in skipCodes) {
                            try {
                                listener.onAccessInvalidated(errorCode, companyId)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Throwable) {
                                // Secondary access invalidation failure must not corrupt primary HTTP response
                            }
                        }
                    }
                }
            }
            NetworkResult.Failure(
                NetworkError.Http(
                    statusCode = response.status.value,
                    message = response.status.description,
                    errorBody = errorBody,
                ),
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SerializationException) {
        NetworkResult.Failure(
            NetworkError.Serialization(
                message = "Serialization error: ${e.message}",
                cause = e,
            ),
        )
    } catch (e: Exception) {
        if (isConnectivityError(e)) {
            NetworkResult.Failure(
                NetworkError.Connectivity(
                    message = e.message ?: "Network connection failed",
                    cause = e,
                ),
            )
        } else {
            NetworkResult.Failure(
                NetworkError.Unknown(
                    message = e.message ?: "Unknown error occurred",
                    cause = e,
                ),
            )
        }
    } catch (e: Throwable) {
        if (isConnectivityError(e)) {
            NetworkResult.Failure(
                NetworkError.Connectivity(
                    message = e.message ?: "Network connection failed",
                    cause = e,
                ),
            )
        } else {
            throw e
        }
    }

fun isConnectivityError(throwable: Throwable): Boolean {
    val seen = mutableSetOf<Throwable>()
    var current: Throwable? = throwable

    while (current != null && seen.add(current)) {
        if (isConnectivityThrowableType(current)) {
            return true
        }
        val message = current.message?.lowercase()
        if (message != null && isConnectivityMessage(message)) {
            return true
        }
        current = current.cause
    }
    return false
}

private fun isConnectivityThrowableType(t: Throwable): Boolean =
    t is HttpRequestTimeoutException ||
        t is ConnectTimeoutException ||
        t is SocketTimeoutException ||
        t is IOException

private fun isConnectivityMessage(message: String): Boolean =
    message.contains("failed to fetch") ||
        message.contains("fail to fetch") ||
        message.contains("networkerror") ||
        message.contains("network error") ||
        message.contains("load failed") ||
        message.contains("connection refused") ||
        message.contains("connection reset") ||
        message.contains("unable to resolve host") ||
        message.contains("unknownhostexception") ||
        message.contains("network is unreachable") ||
        message.contains("socket is closed") ||
        message.contains("timed out")

@PublishedApi
internal suspend fun HttpResponse.readErrorBodySafely(): String? =
    try {
        bodyAsText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    } catch (e: Throwable) {
        if (isConnectivityError(e)) {
            null
        } else {
            throw e
        }
    }
