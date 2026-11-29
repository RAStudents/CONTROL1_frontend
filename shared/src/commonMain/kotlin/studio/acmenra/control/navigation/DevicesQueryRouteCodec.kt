package studio.acmenra.control.navigation

object DevicesQueryRouteCodec {
    fun isDevicesHash(urlHash: String?): Boolean {
        if (urlHash.isNullOrBlank()) return false
        val normalized = urlHash.removePrefix("#").trimStart('/')
        return normalized == "devices" ||
            normalized.startsWith("devices/") ||
            normalized.startsWith("devices?")
    }

    fun decodeHash(urlHash: String?): Pair<String?, String?> {
        if (!isDevicesHash(urlHash)) return null to null
        val raw = urlHash!!.removePrefix("#").trimStart('/')
        val parts = raw.split("?", limit = 2)
        val pathPart = parts[0]
        val queryPart = parts.getOrNull(1)

        var companyId: String? =
            pathPart
                .removePrefix("devices")
                .trimStart('/')
                .takeIf { it.isNotBlank() }
        var healthFilter: String? = null

        if (!queryPart.isNullOrBlank()) {
            queryPart.split("&").forEach { param ->
                val kv = param.split("=", limit = 2)
                val key = kv[0]
                val value = kv.getOrNull(1)?.takeIf { it.isNotBlank() }
                when (key) {
                    "companyId" -> if (companyId == null) companyId = value
                    "healthFilter" -> healthFilter = value
                }
            }
        }
        return companyId to healthFilter
    }

    fun encodeHash(
        companyId: String,
        healthFilter: String? = null,
    ): String {
        val base = "#devices?companyId=$companyId"
        return if (healthFilter.isNullOrBlank()) base else "$base&healthFilter=$healthFilter"
    }
}
