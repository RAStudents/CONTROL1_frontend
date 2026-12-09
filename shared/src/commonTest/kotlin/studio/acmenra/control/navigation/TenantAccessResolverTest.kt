package studio.acmenra.control.navigation

import studio.acmenra.control.core.access.domain.model.CompanyBrief
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class TenantAccessResolverTest {
    private fun createUserContext(
        memberCompanies: List<CompanyBrief> =
            listOf(
                CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE),
                CompanyBrief("c2", "Beta", CompanyStatus.ACTIVE),
            ),
        defaultCompanyId: String? = "c1",
        canBrowseAllCompanies: Boolean = false,
        globalPermissions: Set<GlobalPermission> = emptySet(),
    ): GlobalUserContext =
        GlobalUserContext(
            userId = "u1",
            serverTime = Instant.fromEpochMilliseconds(0),
            globalPermissions = globalPermissions,
            defaultCompanyId = defaultCompanyId,
            canBrowseAllCompanies = canBrowseAllCompanies,
            memberCompanies = memberCompanies,
        )

    private fun createVendorAdminContext(
        memberCompanies: List<CompanyBrief> = emptyList(),
        defaultCompanyId: String? = null,
    ): GlobalUserContext =
        createUserContext(
            memberCompanies = memberCompanies,
            defaultCompanyId = defaultCompanyId,
            canBrowseAllCompanies = true,
            globalPermissions =
                setOf(
                    GlobalPermission.COMPANIES_MONITOR,
                    GlobalPermission.COMPANIES_CREATE,
                    GlobalPermission.COMPANIES_UPDATE,
                    GlobalPermission.COMPANIES_FREEZE,
                ),
        )

    private fun createContractorContext(
        memberCompanies: List<CompanyBrief> =
            listOf(CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE)),
        defaultCompanyId: String? = "c1",
    ): GlobalUserContext =
        createUserContext(
            memberCompanies = memberCompanies,
            defaultCompanyId = defaultCompanyId,
            canBrowseAllCompanies = false,
            globalPermissions = setOf(GlobalPermission.COMPANIES_MONITOR),
        )

    private fun createGlobalUsersOnlyContext(
        memberCompanies: List<CompanyBrief> =
            listOf(CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE)),
        defaultCompanyId: String? = "c1",
    ): GlobalUserContext =
        createUserContext(
            memberCompanies = memberCompanies,
            defaultCompanyId = defaultCompanyId,
            canBrowseAllCompanies = false,
            globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
        )

    @Test
    fun testRegularUserHasAccessOnlyToMemberCompanies() {
        val user = createUserContext()

        assertTrue(TenantAccessResolver.hasAccess(user, "c1"))
        assertTrue(TenantAccessResolver.hasAccess(user, "c2"))
        assertFalse(TenantAccessResolver.hasAccess(user, "c3"))
        assertFalse(TenantAccessResolver.hasAccess(user, "unauthorized-company"))
        assertFalse(TenantAccessResolver.hasAccess(user, ""))
        assertFalse(TenantAccessResolver.hasAccess(user, "   "))
    }

    @Test
    fun testVendorAdminHasAccessToAnyCompany() {
        val vendor = createVendorAdminContext()

        assertTrue(TenantAccessResolver.canBrowseAll(vendor))
        assertTrue(TenantAccessResolver.canOpenCompaniesDashboard(vendor))
        assertTrue(TenantAccessResolver.hasAccess(vendor, "c1"))
        assertTrue(TenantAccessResolver.hasAccess(vendor, "c-unknown-999"))
        assertFalse(TenantAccessResolver.hasAccess(vendor, ""))
        assertFalse(TenantAccessResolver.hasAccess(vendor, "   "))
    }

    @Test
    fun testContractorCanOpenDashboardAndDelegateCompanyCheckToServer() {
        val contractor = createContractorContext()

        assertFalse(TenantAccessResolver.canBrowseAll(contractor))
        assertTrue(TenantAccessResolver.canOpenCompaniesDashboard(contractor))
        assertTrue(TenantAccessResolver.hasAnyVendorAccess(contractor))
        assertTrue(TenantAccessResolver.hasAccess(contractor, "c1"))
        assertTrue(TenantAccessResolver.hasAccess(contractor, "c2"))
        assertFalse(TenantAccessResolver.hasAccess(contractor, ""))
        assertFalse(TenantAccessResolver.hasAccess(contractor, "   "))
    }

    @Test
    fun testGlobalUsersAdminCannotAccessNonMemberCompany() {
        val globalUsersAdmin = createGlobalUsersOnlyContext()

        assertFalse(TenantAccessResolver.canBrowseAll(globalUsersAdmin))
        assertFalse(TenantAccessResolver.canOpenCompaniesDashboard(globalUsersAdmin))
        assertTrue(TenantAccessResolver.hasAnyVendorAccess(globalUsersAdmin))
        assertTrue(TenantAccessResolver.hasAccess(globalUsersAdmin, "c1"))
        assertFalse(TenantAccessResolver.hasAccess(globalUsersAdmin, "c2"))
        assertFalse(TenantAccessResolver.hasAccess(globalUsersAdmin, ""))
    }

    @Test
    fun testResolveFallbackPrefersPreviousAuthorizedCompanyIfAccessible() {
        val user = createUserContext()

        val fallback = TenantAccessResolver.resolveFallbackCompanyId(user, previousAuthorizedCompanyId = "c2")
        assertEquals("c2", fallback)
    }

    @Test
    fun testResolveFallbackIgnoresInaccessiblePreviousCompany() {
        val user = createUserContext(defaultCompanyId = "c1")

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                user,
                previousAuthorizedCompanyId = "c_inaccessible",
            )
        assertEquals("c1", fallback)
    }

    @Test
    fun testResolveFallbackUsesDefaultCompanyWhenNoPreviousCompany() {
        val user = createUserContext(defaultCompanyId = "c2")

        val fallback = TenantAccessResolver.resolveFallbackCompanyId(user, previousAuthorizedCompanyId = null)
        assertEquals("c2", fallback)
    }

    @Test
    fun testResolveFallbackUsesFirstMemberCompanyWhenDefaultCompanyIsNull() {
        val user = createUserContext(defaultCompanyId = null)

        val fallback = TenantAccessResolver.resolveFallbackCompanyId(user, previousAuthorizedCompanyId = null)
        assertEquals("c1", fallback)
    }

    @Test
    fun testResolveFallbackReturnsNullWhenNoMemberCompaniesAndNotVendor() {
        val user =
            createUserContext(
                memberCompanies = emptyList(),
                defaultCompanyId = null,
                canBrowseAllCompanies = false,
            )

        val fallback = TenantAccessResolver.resolveFallbackCompanyId(user, previousAuthorizedCompanyId = null)
        assertNull(fallback)
    }

    @Test
    fun testResolveFallbackForVendorPreservesPreviousAuthorizedCompany() {
        val vendor = createVendorAdminContext()

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                vendor,
                previousAuthorizedCompanyId = "any_previous_company",
            )
        assertEquals("any_previous_company", fallback)
    }

    @Test
    fun testResolveFallbackForGlobalUsersAdminRejectsInaccessiblePreviousCompany() {
        val globalUsersAdmin = createGlobalUsersOnlyContext(defaultCompanyId = "c1")

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                globalUsersAdmin,
                previousAuthorizedCompanyId = "unauthorized_company",
            )
        assertEquals("c1", fallback)
    }

    @Test
    fun testResolveFallbackWithExcludedDefaultCompanySelectsAlternativeMemberCompany() {
        val user = createUserContext(defaultCompanyId = "c1")

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                userContext = user,
                previousAuthorizedCompanyId = null,
                excludedCompanyIds = setOf("c1"),
            )
        assertEquals("c2", fallback)
    }

    @Test
    fun testResolveFallbackWithExcludedPreviousCompanySelectsDefaultCompany() {
        val user = createUserContext(defaultCompanyId = "c1")

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                userContext = user,
                previousAuthorizedCompanyId = "c2",
                excludedCompanyIds = setOf("c2"),
            )
        assertEquals("c1", fallback)
    }

    @Test
    fun testResolveFallbackWithAllMemberCompaniesExcludedReturnsNull() {
        val user =
            createUserContext(
                memberCompanies = listOf(CompanyBrief("c1", "Acme", CompanyStatus.ACTIVE)),
                defaultCompanyId = "c1",
            )

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                userContext = user,
                previousAuthorizedCompanyId = null,
                excludedCompanyIds = setOf("c1"),
            )
        assertNull(fallback)
    }

    @Test
    fun testResolveFallbackWithMultipleExcludedCompanyIds() {
        val user =
            createUserContext(
                memberCompanies =
                    listOf(
                        CompanyBrief("c1", "Acme 1", CompanyStatus.ACTIVE),
                        CompanyBrief("c2", "Acme 2", CompanyStatus.ACTIVE),
                        CompanyBrief("c3", "Acme 3", CompanyStatus.ACTIVE),
                    ),
                defaultCompanyId = "c1",
            )

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                userContext = user,
                previousAuthorizedCompanyId = null,
                excludedCompanyIds = setOf("c1", "c2"),
            )
        assertEquals("c3", fallback)
    }

    @Test
    fun testResolveFallbackWithAllCompanyIdsExcludedReturnsNull() {
        val user =
            createUserContext(
                memberCompanies =
                    listOf(
                        CompanyBrief("c1", "Acme 1", CompanyStatus.ACTIVE),
                        CompanyBrief("c2", "Acme 2", CompanyStatus.ACTIVE),
                    ),
                defaultCompanyId = "c1",
            )

        val fallback =
            TenantAccessResolver.resolveFallbackCompanyId(
                userContext = user,
                previousAuthorizedCompanyId = null,
                excludedCompanyIds = setOf("c1", "c2"),
            )
        assertNull(fallback)
    }

    @Test
    fun testCanBrowseAllFollowsServerFlagSeparatelyFromDashboardAccess() {
        val regular = createUserContext()
        assertFalse(TenantAccessResolver.canBrowseAll(regular))
        assertFalse(TenantAccessResolver.canOpenCompaniesDashboard(regular))

        val vendor = createVendorAdminContext()
        assertTrue(TenantAccessResolver.canBrowseAll(vendor))
        assertTrue(TenantAccessResolver.canOpenCompaniesDashboard(vendor))

        val contractorWithUpdateWithoutBrowseFlag =
            createUserContext(
                canBrowseAllCompanies = false,
                globalPermissions = setOf(GlobalPermission.COMPANIES_UPDATE),
            )
        assertFalse(TenantAccessResolver.canBrowseAll(contractorWithUpdateWithoutBrowseFlag))
        assertTrue(TenantAccessResolver.canOpenCompaniesDashboard(contractorWithUpdateWithoutBrowseFlag))
    }
}
