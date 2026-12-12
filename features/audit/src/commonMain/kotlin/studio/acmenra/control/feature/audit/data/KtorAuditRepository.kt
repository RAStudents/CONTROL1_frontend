package studio.acmenra.control.feature.audit.data

import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLPathPart
import kotlinx.coroutines.Deferred
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.network.client.SkipAccessInvalidationAttributeKey
import studio.acmenra.control.core.network.client.safeRequest
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.audit.domain.AuditCalendar
import studio.acmenra.control.feature.audit.domain.AuditOptionKind
import studio.acmenra.control.feature.audit.domain.AuditQuery
import studio.acmenra.control.feature.audit.domain.AuditRepository
import studio.acmenra.control.feature.audit.domain.AuditResult

internal class KtorAuditRepository(
    private val client: HttpClient,
    private val calendar: AuditCalendar,
    private val revalidate: suspend (String, String?) -> Deferred<TenantContextState?>? = { _, _ -> null },
) : AuditRepository {
    override suspend fun events(
        companyId: String,
        query: AuditQuery,
        cursor: String?,
    ) = client
        .safeRequest<AuditPageDto> {
            get("${base(companyId)}/events") {
                auditHeaders()
                applyQuery(query)
                parameter("limit", 50)
                parameter("cursor", cursor)
            }
        }.mapAudit(companyId, AuditPageDto::toDomain)

    override suspend fun details(
        companyId: String,
        query: AuditQuery,
        eventId: String,
    ) = client
        .safeRequest<AuditEventDto> {
            get("${base(companyId)}/events/${eventId.encodeURLPathPart()}") {
                auditHeaders()
                applyQuery(query)
            }
        }.mapAudit(companyId, AuditEventDto::toDetails)

    override suspend fun options(
        companyId: String,
        kind: AuditOptionKind,
        query: String,
        cursor: String?,
    ) = client
        .safeRequest<AuditOptionsDto> {
            get("${base(companyId)}/filter-options") {
                auditHeaders()
                parameter("kind", kind.wireValue)
                if (kind != AuditOptionKind.ACTIONS) {
                    parameter("q", query)
                    parameter("limit", 50)
                    parameter("cursor", cursor)
                }
            }
        }.mapAudit(companyId, AuditOptionsDto::toDomain)

    private fun base(companyId: String) = "api/v1/companies/${companyId.encodeURLPathPart()}/audit"

    private fun HttpRequestBuilder.auditHeaders() {
        header(HttpHeaders.CacheControl, "no-store")
        attributes.put(SkipAccessInvalidationAttributeKey, true)
    }

    private fun HttpRequestBuilder.applyQuery(query: AuditQuery) {
        val bounds = query.period.utcBounds(calendar.zone)
        parameter("from", bounds.from.toString())
        parameter("to_exclusive", bounds.toExclusive.toString())
        query.employeeIds.sorted().forEach { parameter("employee_ids", it) }
        query.deviceIds.sorted().forEach { parameter("device_ids", it) }
        query.actionCodes.sorted().forEach { parameter("action_codes", it) }
    }

    private suspend fun <T, R> NetworkResult<T>.mapAudit(
        companyId: String,
        transform: (T) -> R,
    ): AuditResult<R> =
        when (this) {
            is NetworkResult.Success -> AuditResult.Success(transform(data))
            is NetworkResult.Failure -> {
                val http = error as? NetworkError.Http
                when (http?.statusCode) {
                    403 -> AuditResult.Forbidden(revalidate(companyId, http.errorCode()))
                    404 -> AuditResult.Failure.NOT_FOUND
                    422 ->
                        if (http.errorCode() == "INVALID_PAGINATION_CURSOR") {
                            AuditResult.Failure.INVALID_CURSOR
                        } else {
                            AuditResult.Failure.UNAVAILABLE
                        }
                    else -> AuditResult.Failure.UNAVAILABLE
                }
            }
        }
}

private fun NetworkError.Http.errorCode(): String? =
    runCatching {
        val payload = Json.parseToJsonElement(errorBody.orEmpty()).jsonObject
        ((payload["error"] ?: payload["error_code"]) as? JsonPrimitive)?.content
    }.getOrNull()
