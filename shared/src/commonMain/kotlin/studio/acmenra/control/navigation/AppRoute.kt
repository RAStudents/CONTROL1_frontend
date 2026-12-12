package studio.acmenra.control.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

sealed interface AppRoute

@Serializable
@SerialName("login")
data object LoginRoute : AppRoute

@Serializable
@SerialName("companies_dashboard")
data object CompaniesDashboardRoute : AppRoute

sealed interface TenantRoute : AppRoute {
    val companyId: String?
}

@Serializable
@SerialName("company_entry")
data class CompanyEntryRoute(
    override val companyId: String? = null,
    val preferAudit: Boolean = false,
) : TenantRoute {
    val cleanCompanyId: String?
        get() = companyId?.takeUnless { it.isBlank() || it == "null" }
}

@Serializable
@SerialName("events")
data class EventsRoute(
    override val companyId: String? = null,
    val queryHash: String? = null,
    val initialEventId: String? = null,
) : TenantRoute {
    val cleanCompanyId: String?
        get() = companyId?.takeUnless { it.isBlank() || it == "null" }
}

@Serializable
@SerialName("devices")
data class DevicesRoute(
    override val companyId: String? = null,
    val healthFilter: String? = null,
) : TenantRoute {
    val cleanCompanyId: String?
        get() = companyId?.takeUnless { it.isBlank() || it == "null" }
}

@Serializable
@SerialName("company_users")
data class CompanyUsersRoute(
    override val companyId: String? = null,
    val userId: String? = null,
) : TenantRoute {
    val cleanCompanyId: String?
        get() = companyId?.takeUnless { it.isBlank() || it == "null" }

    val cleanUserId: String?
        get() = userId?.takeUnless { it.isBlank() || it == "null" }
}

@Serializable
@SerialName("statistics")
data class StatisticsRoute(
    val initialCompany: String? = null,
) : AppRoute

@Serializable
@SerialName("audit")
data class AuditRoute(
    override val companyId: String? = null,
) : TenantRoute

@Serializable
@SerialName("global_users")
data class GlobalUsersRoute(
    val userId: String? = null,
) : AppRoute {
    val cleanUserId: String?
        get() = userId?.takeUnless { it.isBlank() || it == "null" }
}

internal fun isCompaniesDashboardHash(urlHash: String?): Boolean {
    val normalized = urlHash?.removePrefix("#")?.trimStart('/')?.substringBefore("?")
    return normalized == "companies_dashboard" ||
        normalized == "companies-dashboard" ||
        normalized == "companies"
}
