package studio.acmenra.control.core.access.domain

import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext

enum class OriginVerdict {
    VALID,
    ROGUE,
    NEEDS_GLOBAL,
}

object TenantAccessValidator {
    /**
     * Выносит вердикт о легитимности полученных происхождений [activeOrigins].
     *
     * - [OriginVerdict.VALID]: происхождение легитимно (не VENDOR_GLOBAL, либо подтверждено
     *   членством, грантом, флагом [GlobalUserContext.canBrowseAllCompanies] или правом дашборда компаний).
     * - [OriginVerdict.ROGUE]: заявлен VENDOR_GLOBAL без легитимных источников и без прав вендора/подрядчика.
     * - [OriginVerdict.NEEDS_GLOBAL]: требуется глобальный контекст для принятия решения ([userContext] == null).
     */
    fun verdict(
        activeOrigins: Set<AccessOrigin>,
        userContext: GlobalUserContext?,
    ): OriginVerdict {
        if (!activeOrigins.contains(AccessOrigin.VENDOR_GLOBAL)) {
            return OriginVerdict.VALID
        }
        val hasLegitimateOrigins =
            activeOrigins.any {
                it == AccessOrigin.DIRECT_MEMBERSHIP || it == AccessOrigin.SUPPORT_GRANT
            }
        if (hasLegitimateOrigins) {
            return OriginVerdict.VALID
        }
        if (userContext == null) {
            return OriginVerdict.NEEDS_GLOBAL
        }
        val hasVendorCompanyPermission =
            userContext.canBrowseAllCompanies ||
                userContext.globalPermissions.any { it in GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS }
        return if (hasVendorCompanyPermission) OriginVerdict.VALID else OriginVerdict.ROGUE
    }

    /**
     * Совместимый метод обратной совместимости для проверок Boolean?.
     */
    fun isRogueVendorOrigin(
        activeOrigins: Set<AccessOrigin>,
        userContext: GlobalUserContext?,
    ): Boolean? =
        when (verdict(activeOrigins, userContext)) {
            OriginVerdict.VALID -> false
            OriginVerdict.ROGUE -> true
            OriginVerdict.NEEDS_GLOBAL -> null
        }
}
