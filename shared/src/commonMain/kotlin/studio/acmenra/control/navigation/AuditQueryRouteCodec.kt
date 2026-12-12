package studio.acmenra.control.navigation

import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.encodeURLParameter

object AuditQueryRouteCodec {
    fun isAuditHash(hash: String?): Boolean = normalized(hash)?.substringBefore('?') == "audit"

    fun decodeHash(hash: String?): String? =
        normalized(hash)
            ?.takeIf { isAuditHash(it) }
            ?.substringAfter('?', "")
            ?.split('&')
            ?.firstOrNull { it.substringBefore('=') == "companyId" }
            ?.substringAfter('=', "")
            ?.let { runCatching { it.decodeURLQueryComponent() }.getOrNull() }
            ?.takeUnless { it.isBlank() || it == "null" }

    fun encodeHash(companyId: String?): String =
        companyId
            ?.takeUnless { it.isBlank() || it == "null" }
            ?.let { "#audit?companyId=${it.encodeURLParameter()}" }
            ?: "#audit"

    private fun normalized(hash: String?): String? = hash?.removePrefix("#")?.trimStart('/')
}
