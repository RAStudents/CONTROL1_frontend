package studio.acmenra.control.navigation

import studio.acmenra.control.core.access.domain.model.CompanyBrief
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalPermissionRequirement
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.network.model.NetworkError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class VendorRouteGuardTest {
    private fun ready(
        permissions: Set<GlobalPermission>,
        canBrowseAllCompanies: Boolean = GlobalPermission.COMPANIES_CREATE in permissions,
    ): GlobalAccessState.Ready =
        GlobalAccessState.Ready(
            context =
                GlobalUserContext(
                    userId = "u1",
                    serverTime = Instant.fromEpochMilliseconds(0),
                    globalPermissions = permissions,
                    defaultCompanyId = null,
                    canBrowseAllCompanies = canBrowseAllCompanies,
                    memberCompanies = listOf(CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE)),
                ),
        )

    @Test
    fun globalUsersRoutePermittedWithGlobalUsersManageWithoutCompanyPermissions() {
        val state = ready(setOf(GlobalPermission.GLOBAL_USERS_MANAGE))
        val globalUsersDecision =
            resolveVendorGuardDecision(
                state,
                GlobalPermissionRequirement.Single(GlobalPermission.GLOBAL_USERS_MANAGE),
            )
        val companiesDecision =
            resolveVendorGuardDecision(
                state,
                GlobalPermissionRequirement.AnyOf(GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS),
            )

        assertIs<VendorGuardDecision.RenderContent>(globalUsersDecision)
        assertEquals(VendorGuardDecision.AccessDenied, companiesDecision)
    }

    @Test
    fun companiesDashboardPermittedForContractorWithMonitorOnly() {
        val state =
            ready(
                permissions = setOf(GlobalPermission.COMPANIES_MONITOR),
                canBrowseAllCompanies = false,
            )
        val companiesDecision = resolveVendorGuardDecision(state)
        val globalUsersDecision =
            resolveVendorGuardDecision(
                state,
                GlobalPermissionRequirement.Single(GlobalPermission.GLOBAL_USERS_MANAGE),
            )

        assertIs<VendorGuardDecision.RenderContent>(companiesDecision)
        assertEquals(VendorGuardDecision.AccessDenied, globalUsersDecision)
    }

    @Test
    fun restrictedOrLoadingOrErrorStatesResolveDeterministically() {
        assertEquals(VendorGuardDecision.ShowLoading, resolveVendorGuardDecision(GlobalAccessState.Idle))
        assertEquals(
            VendorGuardDecision.AccessDenied,
            resolveVendorGuardDecision(GlobalAccessState.Restricted.NoCompaniesAvailable),
        )
        assertIs<VendorGuardDecision.GlobalError>(
            resolveVendorGuardDecision(GlobalAccessState.Error(NetworkError.Unknown())),
        )
    }
}
