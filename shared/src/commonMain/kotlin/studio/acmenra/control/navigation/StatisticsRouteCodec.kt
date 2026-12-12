package studio.acmenra.control.navigation

import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter

object StatisticsRouteCodec {
    fun isStatisticsHash(hash: String?): Boolean = hash?.removePrefix("#")?.substringBefore('?') == "statistics"

    fun encode(companyId: String?): String =
        companyId?.let { "#statistics?companyId=${it.encodeURLParameter()}" } ?: "#statistics"

    fun decode(hash: String?): String? =
        hash
            ?.substringAfter('?', "")
            ?.split('&')
            ?.firstOrNull { it.startsWith("companyId=") }
            ?.substringAfter('=')
            ?.let { runCatching { it.decodeURLPart() }.getOrNull() }
            ?.takeIf { it.isNotBlank() }
}
