package studio.acmenra.control.navigation

object UsersQueryRouteCodec {
    fun isCompanyUsersHash(urlHash: String?): Boolean {
        if (urlHash.isNullOrBlank()) return false
        val normalized = urlHash.removePrefix("#").trimStart('/')
        return normalized == "company-users" ||
            normalized.startsWith("company-users/") ||
            normalized.startsWith("company-users?") ||
            normalized == "company_users" ||
            normalized.startsWith("company_users/") ||
            normalized.startsWith("company_users?")
    }

    fun decodeCompanyUsersHash(urlHash: String?): Pair<String?, String?> {
        if (!isCompanyUsersHash(urlHash)) return null to null
        val raw = urlHash!!.removePrefix("#").trimStart('/')
        val parts = raw.split("?", limit = 2)
        val pathPart = parts[0]
        val queryPart = parts.getOrNull(1)

        val prefix = if (pathPart.startsWith("company-users")) "company-users" else "company_users"
        var companyId: String? =
            pathPart
                .removePrefix(prefix)
                .trimStart('/')
                .takeIf { it.isNotBlank() && it != "null" }
        var userId: String? = null

        if (!queryPart.isNullOrBlank()) {
            queryPart.split("&").forEach { param ->
                val kv = param.split("=", limit = 2)
                val key = kv[0]
                val value = kv.getOrNull(1)?.takeIf { it.isNotBlank() && it != "null" }
                when (key) {
                    "companyId" -> if (companyId == null) companyId = value
                    "userId" -> userId = value
                }
            }
        }
        return companyId to userId
    }

    fun encodeCompanyUsersHash(
        companyId: String?,
        userId: String? = null,
    ): String {
        val cleanCompany = companyId?.takeIf { it.isNotBlank() && it != "null" }
        val cleanUser = userId?.takeIf { it.isNotBlank() && it != "null" }
        val params =
            buildList {
                if (cleanCompany != null) add("companyId=$cleanCompany")
                if (cleanUser != null) add("userId=$cleanUser")
            }
        return if (params.isEmpty()) {
            "#company-users"
        } else {
            "#company-users?${params.joinToString("&")}"
        }
    }

    fun isGlobalUsersHash(urlHash: String?): Boolean {
        if (urlHash.isNullOrBlank()) return false
        val normalized = urlHash.removePrefix("#").trimStart('/')
        return normalized == "global-users" ||
            normalized.startsWith("global-users/") ||
            normalized.startsWith("global-users?") ||
            normalized == "global_users" ||
            normalized.startsWith("global_users/") ||
            normalized.startsWith("global_users?")
    }

    fun decodeGlobalUsersHash(urlHash: String?): String? {
        if (!isGlobalUsersHash(urlHash)) return null
        val raw = urlHash!!.removePrefix("#").trimStart('/')
        val parts = raw.split("?", limit = 2)
        val pathPart = parts[0]
        val queryPart = parts.getOrNull(1)

        val prefix = if (pathPart.startsWith("global-users")) "global-users" else "global_users"
        var userId: String? =
            pathPart
                .removePrefix(prefix)
                .trimStart('/')
                .takeIf { it.isNotBlank() && it != "null" }

        if (!queryPart.isNullOrBlank()) {
            queryPart.split("&").forEach { param ->
                val kv = param.split("=", limit = 2)
                val key = kv[0]
                val value = kv.getOrNull(1)?.takeIf { it.isNotBlank() && it != "null" }
                if (key == "userId" && userId == null) {
                    userId = value
                }
            }
        }
        return userId
    }

    fun encodeGlobalUsersHash(userId: String? = null): String {
        val cleanUser = userId?.takeIf { it.isNotBlank() && it != "null" }
        return if (cleanUser == null) {
            "#global-users"
        } else {
            "#global-users?userId=$cleanUser"
        }
    }
}
