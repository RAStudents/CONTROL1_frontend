package studio.acmenra.control.core.access.domain

import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class TenantAccessValidatorTest {
    private fun createUser(
        globalPermissions: Set<GlobalPermission> = emptySet(),
        canBrowseAllCompanies: Boolean = false,
    ): GlobalUserContext =
        GlobalUserContext(
            userId = "u1",
            serverTime = Instant.fromEpochMilliseconds(0),
            globalPermissions = globalPermissions,
            defaultCompanyId = "c1",
            canBrowseAllCompanies = canBrowseAllCompanies,
            memberCompanies = emptyList(),
        )

    @Test
    fun testVendorWithCompanyDashboardPermissionsOrBrowseAllIsValid() {
        GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS.forEach { perm ->
            val actor = createUser(globalPermissions = setOf(perm))
            val isRogue =
                TenantAccessValidator.isRogueVendorOrigin(
                    activeOrigins = setOf(AccessOrigin.VENDOR_GLOBAL),
                    userContext = actor,
                )
            assertEquals(false, isRogue)
        }

        val browseAllOnly = createUser(canBrowseAllCompanies = true)
        assertEquals(
            OriginVerdict.VALID,
            TenantAccessValidator.verdict(setOf(AccessOrigin.VENDOR_GLOBAL), browseAllOnly),
        )
    }

    @Test
    fun testVendorWithoutCompanyPermissionsIsRogue() {
        val nonVendor = createUser(globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE))
        val isRogue =
            TenantAccessValidator.isRogueVendorOrigin(
                activeOrigins = setOf(AccessOrigin.VENDOR_GLOBAL),
                userContext = nonVendor,
            )
        assertEquals(true, isRogue)
    }

    @Test
    fun testDirectMembershipWithVendorGlobalIsValidEvenWithoutCompanyPermissions() {
        val regularUser = createUser(globalPermissions = emptySet())
        val isRogue =
            TenantAccessValidator.isRogueVendorOrigin(
                activeOrigins = setOf(AccessOrigin.VENDOR_GLOBAL, AccessOrigin.DIRECT_MEMBERSHIP),
                userContext = regularUser,
            )
        assertEquals(false, isRogue)
    }

    @Test
    fun testNullUserContextReturnsNullRequiringContextResolution() {
        val isRogue =
            TenantAccessValidator.isRogueVendorOrigin(
                activeOrigins = setOf(AccessOrigin.VENDOR_GLOBAL),
                userContext = null,
            )
        assertNull(isRogue)
    }

    @Test
    fun testVerdictDistinguishesValidRogueAndNeedsGlobal() {
        val vendor = createUser(globalPermissions = setOf(GlobalPermission.COMPANIES_CREATE))
        val regular = createUser(globalPermissions = emptySet())

        assertEquals(
            OriginVerdict.VALID,
            TenantAccessValidator.verdict(setOf(AccessOrigin.VENDOR_GLOBAL), vendor),
        )
        assertEquals(
            OriginVerdict.ROGUE,
            TenantAccessValidator.verdict(setOf(AccessOrigin.VENDOR_GLOBAL), regular),
        )
        assertEquals(
            OriginVerdict.NEEDS_GLOBAL,
            TenantAccessValidator.verdict(setOf(AccessOrigin.VENDOR_GLOBAL), null),
        )
        assertEquals(
            OriginVerdict.VALID,
            TenantAccessValidator.verdict(setOf(AccessOrigin.DIRECT_MEMBERSHIP), regular),
        )
    }
}
