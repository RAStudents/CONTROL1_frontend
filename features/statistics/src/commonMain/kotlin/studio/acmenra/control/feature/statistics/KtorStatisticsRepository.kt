package studio.acmenra.control.feature.statistics

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import studio.acmenra.control.core.network.client.safeRequest
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult

class KtorStatisticsRepository(
    private val client: HttpClient,
) : StatisticsRepository {
    override suspend fun catalog(): StatisticsCatalog =
        client
            .safeRequest<StatisticsCatalog> {
                get("api/v1/statistics/catalog") { header(HttpHeaders.CacheControl, "no-store") }
            }.orThrow()

    override suspend fun summarize(query: StatisticsQuery): StatisticsSnapshot =
        client
            .safeRequest<StatisticsSnapshot> {
                post("api/v1/statistics/snapshots") {
                    header(HttpHeaders.CacheControl, "no-store")
                    contentType(ContentType.Application.Json)
                    setBody(query)
                }
            }.orThrow()

    override suspend fun details(
        snapshot: String,
        comparison: Boolean,
        row: String,
        cursor: String?,
    ): StatisticsDetails =
        client
            .safeRequest<StatisticsDetails> {
                get("api/v1/statistics/snapshots/${snapshot.encodeURLPathPart()}/details") {
                    header(HttpHeaders.CacheControl, "no-store")
                    parameter("comparison", comparison)
                    parameter("row", row)
                    parameter("cursor", cursor)
                }
            }.orThrow()

    override suspend fun export(snapshot: String): ByteArray =
        client
            .prepareGet("api/v1/statistics/snapshots/${snapshot.encodeURLPathPart()}/export") {
                header(HttpHeaders.CacheControl, "no-store")
                accept(ContentType.parse(XLSX_MIME))
            }.execute { response ->
                if (!response.status.isSuccess()) return@execute client.safeRequest<ByteArray> { response }.orThrow()
                val length = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()
                if (length != null && length > MAX_STATISTICS_EXPORT_BYTES) throw StatisticsExportTooLarge()
                val contentType = response.headers[HttpHeaders.ContentType]?.substringBefore(';')?.trim()
                if (!XLSX_MIME.equals(contentType, ignoreCase = true)) throw StatisticsFailure(null)
                val data = response.bodyAsChannel().readRemaining(MAX_STATISTICS_EXPORT_BYTES + 1)
                if (data.request(MAX_STATISTICS_EXPORT_BYTES + 1)) throw StatisticsExportTooLarge()
                data.readByteArray()
            }

    private fun <T> NetworkResult<T>.orThrow(): T =
        when (this) {
            is NetworkResult.Success -> data
            is NetworkResult.Failure -> throw StatisticsFailure((error as? NetworkError.Http)?.statusCode)
        }
}

internal const val MAX_STATISTICS_EXPORT_BYTES = 100L * 1024 * 1024

internal class StatisticsExportTooLarge : Exception()
