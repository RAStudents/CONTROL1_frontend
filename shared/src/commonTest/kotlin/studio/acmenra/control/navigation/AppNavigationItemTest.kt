package studio.acmenra.control.navigation

import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.AuthorizedTenantContext
import studio.acmenra.control.core.access.domain.model.CompanyBrief
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.access.domain.model.PermissionKey
import studio.acmenra.control.core.access.domain.model.RoutePermissionRequirement
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.ic_nav_events
import studio.acmenra.control.core.ui.generated.resources.nav_item_events
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class AppNavigationItemTest {
    private fun createAuthorizedContext(
        tenantPermissions: Set<TenantPermission> = setOf(TenantPermission.EVENTS_READ),
    ): AuthorizedTenantContext =
        AuthorizedTenantContext(
            userId = "u1",
            companyId = "c1",
            companyName = "Acme Corp",
            tenantRevision = 1L,
            accessRevision = "rev1",
            companyStatus = CompanyStatus.ACTIVE,
            accessStatus = AccessStatus.ACTIVE,
            activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
            rawTenantPermissions = tenantPermissions,
            rawSupportPermissions = emptySet(),
            permissionSources =
                tenantPermissions.associate {
                    PermissionKey.Tenant(it) to setOf(AccessOrigin.DIRECT_MEMBERSHIP)
                },
            supportGrant = null,
        )

    private fun createGlobalContext(
        defaultCompanyId: String? = "c1",
        canBrowseAllCompanies: Boolean = false,
        globalPermissions: Set<GlobalPermission> = emptySet(),
        memberCompanies: List<CompanyBrief> = listOf(CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE)),
    ): GlobalUserContext =
        GlobalUserContext(
            userId = "u1",
            serverTime = Instant.fromEpochMilliseconds(0),
            globalPermissions = globalPermissions,
            defaultCompanyId = defaultCompanyId,
            canBrowseAllCompanies = canBrowseAllCompanies,
            memberCompanies = memberCompanies,
        )

    @Test
    fun testDefaultItemsContainEvents() {
        assertEquals(4, AppNavigationItem.DEFAULT_ITEMS.size)
        assertEquals(
            listOf(
                AppNavigationItem.Events,
                AppNavigationItem.Devices,
                AppNavigationItem.CompanyUsers,
                AppNavigationItem.Audit,
            ),
            AppNavigationItem.DEFAULT_ITEMS,
        )
    }

    @Test
    fun auditVisibilityRequiresAnAuthorizedCompanyWithAuditRead() {
        val items = listOf(AppNavigationItem.Audit)
        val auditContext = createAuthorizedContext(setOf(TenantPermission.AUDIT_READ))
        assertEquals(items, AppNavigationItem.filterVisibleNavigationItems(items, auditContext))
        assertTrue(AppNavigationItem.filterVisibleNavigationItems(items, createAuthorizedContext()).isEmpty())

        val vendor = createGlobalContext(canBrowseAllCompanies = true)
        assertTrue(AppNavigationItem.filterVisibleNavigationItems(items, null, vendor).isEmpty())
    }

    @Test
    fun testEventsItemProperties() {
        val item = AppNavigationItem.Events
        assertEquals(Res.string.nav_item_events, item.labelRes)
        assertEquals(Res.drawable.ic_nav_events, item.iconRes)
        assertEquals(
            RoutePermissionRequirement.Tenant(TenantPermission.EVENTS_READ),
            item.requiredPermission,
        )
    }

    @Test
    fun testIsSelectedWithNullDestination() {
        assertFalse(AppNavigationItem.Events.isSelected(null))
    }

    @Test
    fun testVisibleItemsWhenAuthorizedWithEventsRead() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val authorized = createAuthorizedContext(setOf(TenantPermission.EVENTS_READ))
        val visible = AppNavigationItem.filterVisibleNavigationItems(items, authorized)

        assertEquals(1, visible.size)
        assertEquals(AppNavigationItem.Events, visible.first())
    }

    @Test
    fun testVisibleItemsWhenAuthorizedWithDevicesRead() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val authorized = createAuthorizedContext(setOf(TenantPermission.DEVICES_READ))
        val visible = AppNavigationItem.filterVisibleNavigationItems(items, authorized)

        assertEquals(1, visible.size)
        assertEquals(AppNavigationItem.Devices, visible.first())
    }

    @Test
    fun testVisibleItemsWhenAuthorizedWithoutEventsRead() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val authorized = createAuthorizedContext(emptySet())
        val visible = AppNavigationItem.filterVisibleNavigationItems(items, authorized)

        assertTrue(visible.isEmpty())
    }

    @Test
    fun testVisibleItemsWhenNotAuthorizedAndRegularUser() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val global = createGlobalContext()
        val visible =
            AppNavigationItem.filterVisibleNavigationItems(
                items = items,
                authorizedContext = null,
                globalContext = global,
            )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun testVisibleItemsWhenNotAuthorizedAndVendorAdmin() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val vendor =
            createGlobalContext(
                canBrowseAllCompanies = true,
                globalPermissions = setOf(GlobalPermission.COMPANIES_CREATE),
            )
        val visible =
            AppNavigationItem.filterVisibleNavigationItems(
                items = items,
                authorizedContext = null,
                globalContext = vendor,
            )

        assertEquals(3, visible.size)
        assertEquals(
            listOf(AppNavigationItem.Events, AppNavigationItem.Devices, AppNavigationItem.CompanyUsers),
            visible,
        )
    }

    @Test
    fun testDevicesHiddenWithoutActiveCompanyContext() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val vendorWithoutCompany =
            createGlobalContext(
                canBrowseAllCompanies = true,
                memberCompanies = emptyList(),
                globalPermissions = setOf(GlobalPermission.COMPANIES_UPDATE),
            )
        val visible =
            AppNavigationItem.filterVisibleNavigationItems(
                items = items,
                authorizedContext = null,
                globalContext = vendorWithoutCompany,
                effectiveCompanyId = null,
            )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun testVisibleItemsWhenNotAuthorizedAndContractorWithoutBrowseAll() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val contractor =
            createGlobalContext(
                canBrowseAllCompanies = false,
                globalPermissions = setOf(GlobalPermission.COMPANIES_MONITOR),
            )
        val visible =
            AppNavigationItem.filterVisibleNavigationItems(
                items = items,
                authorizedContext = null,
                globalContext = contractor,
            )

        assertTrue(visible.isEmpty())
        assertEquals(
            listOf(AppNavigationItem.CompaniesDashboard),
            AppNavigationItem.filterVisibleNavigationItems(
                items = AppNavigationItem.VENDOR_ITEMS,
                authorizedContext = null,
                globalContext = contractor,
            ),
        )
    }

    @Test
    fun testVisibleItemsWhenVendorAdminAndNoCompaniesAvailable() {
        val items = AppNavigationItem.DEFAULT_ITEMS
        val vendorNoCompanies =
            createGlobalContext(
                defaultCompanyId = null,
                canBrowseAllCompanies = true,
                globalPermissions = setOf(GlobalPermission.COMPANIES_FREEZE),
                memberCompanies = emptyList(),
            )
        val visible =
            AppNavigationItem.filterVisibleNavigationItems(
                items = items,
                authorizedContext = null,
                globalContext = vendorNoCompanies,
            )

        assertTrue(visible.isEmpty())
    }

    @Test
    fun testCompanyUsersVisibleOnlyWithUsersRead() {
        val visibleWithPerm =
            AppNavigationItem.filterVisibleNavigationItems(
                AppNavigationItem.DEFAULT_ITEMS,
                createAuthorizedContext(setOf(TenantPermission.USERS_READ)),
            )
        assertEquals(listOf(AppNavigationItem.CompanyUsers), visibleWithPerm)
    }

    @Test
    fun testVendorItemsFilteredIndependentlyByGlobalPermissions() {
        val globalUsersOnly =
            createGlobalContext(
                canBrowseAllCompanies = false,
                memberCompanies = emptyList(),
                globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
            )
        assertEquals(
            listOf(AppNavigationItem.GlobalUsers),
            AppNavigationItem.filterVisibleNavigationItems(
                items = AppNavigationItem.VENDOR_ITEMS,
                authorizedContext = null,
                globalContext = globalUsersOnly,
            ),
        )

        val companiesCreateOnly =
            createGlobalContext(
                canBrowseAllCompanies = true,
                memberCompanies = emptyList(),
                globalPermissions = setOf(GlobalPermission.COMPANIES_CREATE),
            )
        assertEquals(
            listOf(AppNavigationItem.CompaniesDashboard),
            AppNavigationItem.filterVisibleNavigationItems(
                items = AppNavigationItem.VENDOR_ITEMS,
                authorizedContext = null,
                globalContext = companiesCreateOnly,
            ),
        )
    }
}
