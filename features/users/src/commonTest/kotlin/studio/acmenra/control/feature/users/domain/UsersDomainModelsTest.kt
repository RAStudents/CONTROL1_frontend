package studio.acmenra.control.feature.users.domain

import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.time.CalendarDateValidationResult
import studio.acmenra.control.feature.users.domain.model.AccountFreezeCatalog
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyRoleFilter
import studio.acmenra.control.feature.users.domain.model.CompanyStateFilter
import studio.acmenra.control.feature.users.domain.model.CompanyUsersFilter
import studio.acmenra.control.feature.users.domain.model.CompanyUsersFilterEngine
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.MembershipTermFilter
import studio.acmenra.control.feature.users.domain.model.PermissionLockReason
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.resolveDerivedMembershipState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class UsersDomainModelsTest {
    @Test
    fun emailNormalizerTrimsAndLowercasesFullAddress() {
        assertEquals("user@mail.ru", UserEmailNormalizer.normalize("  User@Mail.RU \n"))
        assertEquals("", UserEmailNormalizer.normalize("   "))
    }

    @Test
    fun derivedMembershipStatePrioritizesSuspendedOverExpired() {
        assertEquals(
            DerivedMembershipState.SUSPENDED,
            resolveDerivedMembershipState(
                manualState = MembershipManualState.SUSPENDED,
                serverEffectiveState = DerivedMembershipState.EXPIRED,
                isExpired = true,
            ),
        )
        assertEquals(
            DerivedMembershipState.EXPIRED,
            resolveDerivedMembershipState(
                manualState = MembershipManualState.ACTIVE,
                serverEffectiveState = DerivedMembershipState.EXPIRED,
                isExpired = true,
            ),
        )
        assertEquals(
            DerivedMembershipState.ACTIVE,
            resolveDerivedMembershipState(
                manualState = MembershipManualState.ACTIVE,
                serverEffectiveState = DerivedMembershipState.ACTIVE,
                isExpired = false,
            ),
        )
        assertEquals(
            DerivedMembershipState.UNKNOWN,
            resolveDerivedMembershipState(
                manualState = MembershipManualState.UNKNOWN,
                serverEffectiveState = DerivedMembershipState.ACTIVE,
                isExpired = false,
            ),
        )
    }

    @Test
    fun localDateCodecParsesAndFormatsIsoAndDisplayDatesStrictly() {
        val date = MembershipDateCodec.parseOrNull(" 2026-12-31 ")
        assertEquals(LocalDate(2026, 12, 31), date)
        assertEquals("2026-12-31", MembershipDateCodec.format(date!!))
        assertEquals("31.12.2026", MembershipDateCodec.formatDisplay(date))

        val displayParsed = MembershipDateCodec.parseOrNull(" 11.12.2027 ")
        assertEquals(LocalDate(2027, 12, 11), displayParsed)
        assertEquals("2027-12-11", MembershipDateCodec.format(displayParsed!!))

        // Invalid calendar dates must be rejected without auto-rollover
        assertNull(MembershipDateCodec.parseOrNull("31.02.2026"))
        assertNull(MembershipDateCodec.parseOrNull("29.02.2026"))
        assertNull(MembershipDateCodec.parseOrNull("31.04.2026"))
        assertNull(MembershipDateCodec.parseOrNull("2026-02-31"))
        assertNull(MembershipDateCodec.parseOrNull("not-a-date"))
        assertNull(MembershipDateCodec.parseOrNull("  "))

        // Leap year 2028 is valid
        assertEquals(LocalDate(2028, 2, 29), MembershipDateCodec.parseOrNull("29.02.2028"))

        // UTC epoch millis round-trip preserves exact calendar date without +/- 1 day shift
        val millis = MembershipDateCodec.toUtcEpochMillis(LocalDate(2027, 12, 11))
        assertEquals(LocalDate(2027, 12, 11), MembershipDateCodec.fromUtcEpochMillis(millis))

        // todayIn respects businessTimezone across midnight boundary
        val instant = Instant.parse("2026-12-08T22:30:00Z")
        assertEquals(LocalDate(2026, 12, 8), MembershipDateCodec.todayIn("UTC", instant))
        assertEquals(LocalDate(2026, 12, 9), MembershipDateCodec.todayIn("Europe/Moscow", instant))

        // Validation rules: empty, format, past, unchanged expired
        assertEquals(
            CalendarDateValidationResult.Empty,
            MembershipDateCodec.validateEditableDate("", false, "Europe/Moscow", null, isEdit = false, now = instant),
        )
        assertEquals(
            CalendarDateValidationResult.InvalidFormat,
            MembershipDateCodec.validateEditableDate(
                "31.02.2026",
                false,
                "Europe/Moscow",
                null,
                isEdit = false,
                now = instant,
            ),
        )
        assertEquals(
            CalendarDateValidationResult.InPast,
            MembershipDateCodec.validateEditableDate(
                "08.12.2026",
                false,
                "Europe/Moscow",
                null,
                isEdit = false,
                now = instant,
            ),
        )
        assertEquals(
            CalendarDateValidationResult.Valid(LocalDate(2026, 12, 9)),
            MembershipDateCodec.validateEditableDate(
                "09.12.2026",
                false,
                "Europe/Moscow",
                null,
                isEdit = false,
                now = instant,
            ),
        )
        // Unchanged expired date is allowed when editing other fields
        val oldExpired = LocalDate(2026, 11, 1)
        assertEquals(
            CalendarDateValidationResult.Valid(oldExpired),
            MembershipDateCodec.validateEditableDate(
                "01.11.2026",
                false,
                "Europe/Moscow",
                initialExpiresAt = oldExpired,
                isEdit = true,
                now = instant,
            ),
        )
        // Changing expired date to another past date is rejected
        assertEquals(
            CalendarDateValidationResult.InPast,
            MembershipDateCodec.validateEditableDate(
                "02.11.2026",
                false,
                "Europe/Moscow",
                initialExpiresAt = oldExpired,
                isEdit = true,
                now = instant,
            ),
        )
    }

    @Test
    fun permissionDependenciesAndPresetsWorkExhaustively() {
        val grantable = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS
        val withDelete =
            TenantPermissionCatalog.togglePermission(
                current = emptySet(),
                target = TenantPermission.DEVICES_DELETE,
                enabled = true,
                grantablePermissions = grantable,
            )
        assertEquals(setOf(TenantPermission.DEVICES_DELETE, TenantPermission.DEVICES_READ), withDelete)

        val afterRemovingRead =
            TenantPermissionCatalog.togglePermission(
                current = withDelete,
                target = TenantPermission.DEVICES_READ,
                enabled = false,
                grantablePermissions = grantable,
            )
        assertTrue(afterRemovingRead.isEmpty())

        val withExport =
            TenantPermissionCatalog.togglePermission(
                current = emptySet(),
                target = TenantPermission.REPORTS_EXPORT,
                enabled = true,
                grantablePermissions = grantable,
            )
        assertEquals(
            setOf(
                TenantPermission.REPORTS_EXPORT,
                TenantPermission.REPORTS_READ,
                TenantPermission.EVENTS_READ,
            ),
            withExport,
        )

        val restrictedGrantable =
            setOf(
                TenantPermission.EVENTS_READ,
                TenantPermission.DEVICES_READ,
                TenantPermission.REPORTS_READ,
            )
        val operatorSubset = TenantPermissionCatalog.applyPreset(TenantRolePreset.OPERATOR, restrictedGrantable)
        assertEquals(restrictedGrantable, operatorSubset)
        assertEquals(
            TenantRolePreset.ADMINISTRATOR,
            TenantPermissionCatalog.resolveRolePreset(TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS),
        )
        assertEquals(
            TenantRolePreset.OPERATOR,
            TenantPermissionCatalog.resolveRolePreset(TenantPermissionCatalog.OPERATOR_PERMISSIONS),
        )
        assertEquals(
            TenantRolePreset.OBSERVER,
            TenantPermissionCatalog.resolveRolePreset(TenantPermissionCatalog.OBSERVER_PERMISSIONS),
        )
        assertEquals(TenantRolePreset.CUSTOM, TenantPermissionCatalog.resolveRolePreset(withExport))
    }

    @Test
    fun presetsPreserveLockedExistingPermissionsAndAvoidCollisions() {
        // Admin with narrow grantable permissions (only OBSERVER set)
        val observerOnlyGrantable = TenantPermissionCatalog.OBSERVER_PERMISSIONS
        assertEquals(
            setOf(TenantRolePreset.OBSERVER),
            TenantPermissionCatalog.availablePresets(observerOnlyGrantable),
        )
        // Collapsed ADMINISTRATOR/OPERATOR must NOT highlight ADMINISTRATOR when OBSERVER matches
        assertEquals(
            TenantRolePreset.OBSERVER,
            TenantPermissionCatalog.resolveEditorPreset(observerOnlyGrantable, observerOnlyGrantable),
        )
        // Canonical preset for table/card/filter remains strictly exact
        assertEquals(
            TenantRolePreset.OBSERVER,
            TenantPermissionCatalog.resolveCanonicalRolePreset(observerOnlyGrantable),
        )

        // Admin with subset of OBSERVER permissions
        val partialGrantable =
            setOf(
                TenantPermission.EVENTS_READ,
                TenantPermission.DEVICES_READ,
            )
        assertEquals(setOf(TenantRolePreset.OBSERVER), TenantPermissionCatalog.availablePresets(partialGrantable))
        assertEquals(
            TenantRolePreset.OBSERVER,
            TenantPermissionCatalog.resolveEditorPreset(partialGrantable, partialGrantable),
        )
        // Canonical preset in table/filter does NOT mark partial subset as OBSERVER
        assertEquals(
            TenantRolePreset.CUSTOM,
            TenantPermissionCatalog.resolveCanonicalRolePreset(partialGrantable),
        )

        // Admin without AUDIT_READ can still distinguish all 3 presets without collision
        val withoutAudit = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS - TenantPermission.AUDIT_READ
        assertEquals(
            setOf(TenantRolePreset.OBSERVER, TenantRolePreset.OPERATOR, TenantRolePreset.ADMINISTRATOR),
            TenantPermissionCatalog.availablePresets(withoutAudit),
        )
        assertEquals(
            TenantRolePreset.ADMINISTRATOR,
            TenantPermissionCatalog.resolveEditorPreset(withoutAudit, withoutAudit),
        )

        // Editing user with locked existing permission outside grantablePermissions:
        // resolveEditorPreset returns CUSTOM when lockedExisting is non-empty and result != full preset
        val adminGrantable =
            setOf(
                TenantPermission.EVENTS_READ,
                TenantPermission.EVENTS_REVIEW,
                TenantPermission.DEVICES_READ,
                TenantPermission.REPORTS_READ,
                TenantPermission.DICTIONARIES_READ,
            )
        val lockedExisting = setOf(TenantPermission.AUDIT_READ, TenantPermission.DEVICES_DELETE)
        val applied =
            TenantPermissionCatalog.applyPreset(
                preset = TenantRolePreset.OBSERVER,
                grantablePermissions = adminGrantable,
                lockedExistingPermissions = lockedExisting,
            )
        assertEquals(
            TenantRolePreset.CUSTOM,
            TenantPermissionCatalog.resolveEditorPreset(applied, adminGrantable, lockedExisting),
        )
        assertTrue(TenantPermission.AUDIT_READ in applied)
        assertTrue(TenantPermission.DEVICES_DELETE in applied)
        assertTrue(TenantPermission.DEVICES_READ in applied)
        assertFalse(TenantPermission.EVENTS_REVIEW in applied)

        // Transitive prerequisites for lockedExisting are preserved on applyPreset(CUSTOM) too
        val grantableForLocked = setOf(TenantPermission.EVENTS_READ, TenantPermission.REPORTS_READ)
        val lockedExport = setOf(TenantPermission.REPORTS_EXPORT)
        val customWithLocked =
            TenantPermissionCatalog.applyPreset(
                preset = TenantRolePreset.CUSTOM,
                grantablePermissions = grantableForLocked,
                lockedExistingPermissions = lockedExport,
            )
        assertEquals(
            setOf(TenantPermission.REPORTS_EXPORT, TenantPermission.REPORTS_READ, TenantPermission.EVENTS_READ),
            customWithLocked,
        )

        // businessTimezone == null uses UTC - 1 day floor for negative-offset safety
        val utcEarlyMorning = Instant.parse("2026-12-08T02:00:00Z")
        assertEquals(
            CalendarDateValidationResult.Valid(LocalDate(2026, 12, 7)),
            MembershipDateCodec.validateEditableDate(
                "07.12.2026",
                false,
                businessTimezone = null,
                initialExpiresAt = null,
                isEdit = false,
                now = utcEarlyMorning,
            ),
        )
        assertEquals(
            CalendarDateValidationResult.InPast,
            MembershipDateCodec.validateEditableDate(
                "06.12.2026",
                false,
                businessTimezone = null,
                initialExpiresAt = null,
                isEdit = false,
                now = utcEarlyMorning,
            ),
        )

        // Toggling locked permission outside grantable is blocked in both directions
        assertEquals(
            PermissionLockReason.OUTSIDE_GRANTABLE,
            TenantPermissionCatalog.lockReason(TenantPermission.AUDIT_READ, applied, adminGrantable, isSelf = false),
        )
        assertEquals(
            applied,
            TenantPermissionCatalog.togglePermission(applied, TenantPermission.AUDIT_READ, false, adminGrantable),
        )
        // Turning off DEVICES_READ is blocked because locked DEVICES_DELETE depends on it
        assertEquals(
            PermissionLockReason.REQUIRED_BY_LOCKED_PERMISSION,
            TenantPermissionCatalog.lockReason(TenantPermission.DEVICES_READ, applied, adminGrantable, isSelf = false),
        )
        assertEquals(
            applied,
            TenantPermissionCatalog.togglePermission(applied, TenantPermission.DEVICES_READ, false, adminGrantable),
        )
        // Trying to enable REPORTS_EXPORT without REPORTS_READ in current/grantable is blocked with MISSING_PREREQUISITE
        assertEquals(
            PermissionLockReason.OUTSIDE_GRANTABLE,
            TenantPermissionCatalog.lockReason(
                TenantPermission.REPORTS_EXPORT,
                applied,
                adminGrantable,
                isSelf = false,
            ),
        )
        val withExportGrantable = adminGrantable + TenantPermission.REPORTS_EXPORT - TenantPermission.REPORTS_READ
        val withoutReportsRead = applied - TenantPermission.REPORTS_READ
        assertEquals(
            PermissionLockReason.MISSING_PREREQUISITE,
            TenantPermissionCatalog.lockReason(
                TenantPermission.REPORTS_EXPORT,
                withoutReportsRead,
                withExportGrantable,
                isSelf = false,
            ),
        )
        assertEquals(
            PermissionLockReason.SELF_EDIT,
            TenantPermissionCatalog.lockReason(TenantPermission.EVENTS_READ, applied, adminGrantable, isSelf = true),
        )
    }

    @Test
    fun accountFreezeCatalogExcludesCompanyOnlyRestrictionTypes() {
        assertFalse(RestrictionType.MAINTENANCE in AccountFreezeCatalog.SELECTABLE_CAUSES)
        assertFalse(RestrictionType.BILLING_DEBT in AccountFreezeCatalog.SELECTABLE_CAUSES)
        assertFalse(RestrictionType.UNKNOWN in AccountFreezeCatalog.SELECTABLE_CAUSES)
        assertEquals(
            listOf(
                RestrictionType.ADMIN_BLOCKED,
                RestrictionType.TERMS_VIOLATION,
                RestrictionType.SECURITY_COMPROMISE,
                RestrictionType.OTHER,
            ),
            AccountFreezeCatalog.SELECTABLE_CAUSES,
        )
    }

    @Test
    fun companyMembersFilterHandlesAllDimensions() {
        val admin =
            CompanyMemberItem(
                userId = "u1",
                email = "admin@acme.test",
                fullName = "Иван Иванов",
                position = "Руководитель",
                accountStatus = AccountStatus.ACTIVE,
                lastLoginAt = Instant.fromEpochMilliseconds(1000),
                manualState = MembershipManualState.ACTIVE,
                effectiveState = DerivedMembershipState.ACTIVE,
                expiresAt = null,
                tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
                permissionSources = emptyMap(),
            )
        val pendingObserver =
            CompanyMemberItem(
                userId = "u2",
                email = "observer@acme.test",
                fullName = "Пётр Петров",
                position = "Инженер",
                accountStatus = AccountStatus.FROZEN,
                lastLoginAt = null,
                manualState = MembershipManualState.ACTIVE,
                effectiveState = DerivedMembershipState.EXPIRED,
                expiresAt = LocalDate(2026, 12, 1),
                tenantPermissions = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
                activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP, AccessOrigin.SUPPORT_GRANT),
                permissionSources = emptyMap(),
            )
        val list = listOf(admin, pendingObserver)

        assertTrue(admin.isLastAdminCandidate)
        assertFalse(pendingObserver.isLastAdminCandidate)
        assertTrue(pendingObserver.isPendingFirstLogin)
        assertTrue(pendingObserver.hasAdditionalAccessOrigins)

        assertEquals(
            listOf(pendingObserver),
            CompanyUsersFilterEngine.filterMembers(
                list,
                CompanyUsersFilter(
                    searchQuery = "инжен",
                    state = CompanyStateFilter.EXPIRED,
                    firstLogin = FirstLoginFilter.PENDING,
                    role = CompanyRoleFilter.OBSERVER,
                    term = MembershipTermFilter.TEMPORARY,
                ),
            ),
        )
        assertEquals(
            listOf(admin),
            CompanyUsersFilterEngine.filterMembers(
                list,
                CompanyUsersFilter(
                    searchQuery = "ADMIN@ACME",
                    state = CompanyStateFilter.ACTIVE,
                    firstLogin = FirstLoginFilter.LOGGED_IN,
                    role = CompanyRoleFilter.ADMINISTRATOR,
                    term = MembershipTermFilter.PERMANENT,
                ),
            ),
        )
    }

    @Test
    fun parseOptionalUtcInstantEndOfDaySupportsDisplayIsoAndInstant() {
        assertNull(MembershipDateCodec.parseOptionalUtcInstantEndOfDay("   "))
        assertEquals(
            Instant.parse("2026-12-31T23:59:59Z"),
            MembershipDateCodec.parseOptionalUtcInstantEndOfDay(" 31.12.2026 "),
        )
        assertEquals(
            Instant.parse("2026-12-31T23:59:59Z"),
            MembershipDateCodec.parseOptionalUtcInstantEndOfDay("2026-12-31"),
        )
        assertEquals(
            Instant.parse("2026-12-31T10:15:00Z"),
            MembershipDateCodec.parseOptionalUtcInstantEndOfDay("2026-12-31T10:15:00Z"),
        )
        assertNull(MembershipDateCodec.parseOptionalUtcInstantEndOfDay("31.02.2026"))
        assertEquals(LocalDate(2026, 12, 31), MembershipDateCodec.parseOptionalUtcLocalDate("31.12.2026"))
        assertEquals(
            LocalDate(2026, 12, 31),
            MembershipDateCodec.parseOptionalUtcLocalDate("2026-12-31T10:15:00Z"),
        )
        assertEquals(
            "31.12.2026",
            MembershipDateCodec.formatDisplayUtc(Instant.parse("2026-12-31T23:59:59Z")),
        )
    }
}
