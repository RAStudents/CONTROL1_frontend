package studio.acmenra.control.navigation

import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext

object TenantAccessResolver {
    fun canBrowseAll(userContext: GlobalUserContext): Boolean = userContext.canBrowseAllCompanies

    fun canOpenCompaniesDashboard(userContext: GlobalUserContext): Boolean = userContext.canOpenCompaniesDashboard

    fun canManageGlobalUsers(userContext: GlobalUserContext): Boolean =
        userContext.globalPermissions.contains(GlobalPermission.GLOBAL_USERS_MANAGE)

    fun hasAnyVendorAccess(userContext: GlobalUserContext): Boolean =
        canOpenCompaniesDashboard(userContext) || canManageGlobalUsers(userContext)

    fun hasAccess(
        userContext: GlobalUserContext,
        companyId: String?,
    ): Boolean {
        if (companyId.isNullOrBlank()) return false
        return userContext.canBrowseAllCompanies ||
            userContext.canOpenCompaniesDashboard ||
            userContext.memberCompanies.any { it.id == companyId }
    }

    fun resolveFallbackCompanyId(
        userContext: GlobalUserContext,
        previousAuthorizedCompanyId: String? = null,
        excludedCompanyIds: Set<String> = emptySet(),
    ): String? {
        val hasGlobalOrDashboardAccess = canBrowseAll(userContext) || canOpenCompaniesDashboard(userContext)
        val isPreviousValid =
            previousAuthorizedCompanyId != null &&
                previousAuthorizedCompanyId !in excludedCompanyIds &&
                (
                    hasGlobalOrDashboardAccess ||
                        userContext.memberCompanies.any { it.id == previousAuthorizedCompanyId }
                )
        if (isPreviousValid) {
            return previousAuthorizedCompanyId
        }

        val defaultAccessible =
            userContext.defaultCompanyId?.takeIf { defId ->
                defId !in excludedCompanyIds &&
                    (hasGlobalOrDashboardAccess || userContext.memberCompanies.any { it.id == defId })
            }

        return defaultAccessible
            ?: userContext.memberCompanies.firstOrNull { it.id !in excludedCompanyIds }?.id
    }
}
