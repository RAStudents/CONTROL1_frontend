package studio.acmenra.control.feature.users.domain.model

import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessRestriction
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.PermissionKey
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.core.ui.time.CalendarDateValidationResult
import kotlin.time.Clock
import kotlin.time.Instant

enum class AccountStatus {
    ACTIVE,
    FROZEN,
    UNKNOWN,
}

enum class MembershipManualState {
    ACTIVE,
    SUSPENDED,
    UNKNOWN,
}

enum class DerivedMembershipState {
    ACTIVE,
    SUSPENDED,
    EXPIRED,
    UNKNOWN,
}

enum class MembershipCreationOutcome {
    CREATED_NEW,
    ATTACHED_EXISTING,
    UNKNOWN,
}

object UserEmailNormalizer {
    fun normalize(raw: String): String = raw.trim().lowercase()
}

object MembershipDateCodec {
    fun parseOrNull(raw: String?): LocalDate? = CalendarDateCodec.parseOrNull(raw)

    /** Форматирует календарную дату для API-контракта (`YYYY-MM-DD`). */
    fun format(date: LocalDate): String = CalendarDateCodec.format(date)

    /** Форматирует календарную дату для отображения пользователю (`DD.MM.YYYY`). */
    fun formatDisplay(date: LocalDate): String = CalendarDateCodec.formatDisplay(date)

    /** Форматирует `Instant` в календарную дату UTC (`DD.MM.YYYY`). */
    fun formatDisplayUtc(instant: Instant): String = CalendarDateCodec.formatDisplayUtc(instant)

    /**
     * Парсит дату (`DD.MM.YYYY` или `YYYY-MM-DD`, преобразуемую в конец дня `23:59:59Z` UTC)
     * либо полный ISO-8601 `Instant`.
     */
    fun parseOptionalUtcInstantEndOfDay(raw: String): Instant? = CalendarDateCodec.parseOptionalUtcInstantEndOfDay(raw)

    fun parseOptionalUtcLocalDate(raw: String): LocalDate? = CalendarDateCodec.parseOptionalUtcLocalDate(raw)

    fun toUtcEpochMillis(date: LocalDate): Long = CalendarDateCodec.toUtcEpochMillis(date)

    fun fromUtcEpochMillis(millis: Long): LocalDate = CalendarDateCodec.fromUtcEpochMillis(millis)

    fun todayIn(
        businessTimezone: String,
        now: Instant = Clock.System.now(),
    ): LocalDate = CalendarDateCodec.todayIn(businessTimezone, now)

    fun minAllowedDate(
        businessTimezone: String?,
        now: Instant = Clock.System.now(),
    ): LocalDate = CalendarDateCodec.minAllowedDate(businessTimezone, now)

    fun validateEditableDate(
        input: String,
        isPermanent: Boolean,
        businessTimezone: String?,
        initialExpiresAt: LocalDate?,
        isEdit: Boolean,
        now: Instant = Clock.System.now(),
    ): CalendarDateValidationResult =
        CalendarDateCodec.validateEditableDate(
            input = input,
            isPermanent = isPermanent,
            businessTimezone = businessTimezone,
            initialExpiresAt = initialExpiresAt,
            isEdit = isEdit,
            allowUnchangedPast = true,
            now = now,
        )

    fun isEditableDateValid(
        input: String,
        isPermanent: Boolean,
        businessTimezone: String?,
        initialExpiresAt: LocalDate?,
        isEdit: Boolean,
        now: Instant = Clock.System.now(),
    ): Boolean =
        validateEditableDate(
            input = input,
            isPermanent = isPermanent,
            businessTimezone = businessTimezone,
            initialExpiresAt = initialExpiresAt,
            isEdit = isEdit,
            now = now,
        ) is CalendarDateValidationResult.Valid
}

fun resolveDerivedMembershipState(
    manualState: MembershipManualState,
    serverEffectiveState: DerivedMembershipState?,
    isExpired: Boolean?,
): DerivedMembershipState =
    when {
        manualState == MembershipManualState.UNKNOWN -> DerivedMembershipState.UNKNOWN
        manualState == MembershipManualState.SUSPENDED -> DerivedMembershipState.SUSPENDED
        serverEffectiveState != null && serverEffectiveState != DerivedMembershipState.UNKNOWN -> serverEffectiveState
        isExpired == true -> DerivedMembershipState.EXPIRED
        else -> DerivedMembershipState.ACTIVE
    }

data class CompanyMemberItem(
    val userId: String,
    val email: String,
    val fullName: String,
    val position: String?,
    val accountStatus: AccountStatus,
    val lastLoginAt: Instant?,
    val manualState: MembershipManualState,
    val effectiveState: DerivedMembershipState,
    val expiresAt: LocalDate?,
    val tenantPermissions: Set<TenantPermission>,
    val activeOrigins: Set<AccessOrigin>,
    val permissionSources: Map<PermissionKey, Set<AccessOrigin>>,
) {
    val isPendingFirstLogin: Boolean
        get() = lastLoginAt == null

    val isAccountFrozen: Boolean
        get() = accountStatus == AccountStatus.FROZEN

    val isPermanent: Boolean
        get() = expiresAt == null

    val hasAdditionalAccessOrigins: Boolean
        get() = activeOrigins.any { it != AccessOrigin.DIRECT_MEMBERSHIP && it != AccessOrigin.UNKNOWN }

    val isLastAdminCandidate: Boolean
        get() =
            !isAccountFrozen &&
                manualState == MembershipManualState.ACTIVE &&
                effectiveState == DerivedMembershipState.ACTIVE &&
                isPermanent &&
                TenantPermission.USERS_MANAGE in tenantPermissions
}

data class CompanySupportGrantItem(
    val grantId: String,
    val userId: String,
    val email: String,
    val mode: SupportMode,
    val supportPermissions: Set<SupportPermission>,
    val ticketReference: String?,
    val allowBillingOverride: Boolean,
    val grantedByUserId: String?,
    val grantedByEmail: String?,
    val grantedAt: Instant?,
    val expiresAt: Instant?,
    val remainingTtlSec: Long?,
) {
    val isPermanent: Boolean
        get() = expiresAt == null
}

data class CompanyUsersSnapshot(
    val companyId: String,
    val businessTimezone: String,
    val members: List<CompanyMemberItem>,
    val activeSupportGrants: List<CompanySupportGrantItem>,
    val activeEmployeesCount: Int? = null,
    val maxEmployees: Int? = null,
) {
    val resolvedActiveEmployeesCount: Int
        get() = activeEmployeesCount ?: members.count { it.effectiveState == DerivedMembershipState.ACTIVE }

    val isAtOrOverEmployeeLimit: Boolean
        get() = maxEmployees != null && resolvedActiveEmployeesCount >= maxEmployees
}

data class GlobalMembershipItem(
    val companyId: String,
    val companyName: String,
    val companyStatus: CompanyStatus,
    val fullName: String,
    val position: String?,
    val manualState: MembershipManualState,
    val effectiveState: DerivedMembershipState,
    val expiresAt: LocalDate?,
    val businessTimezone: String,
    val tenantPermissions: Set<TenantPermission>,
    val activeEmployeesCount: Int? = null,
    val maxEmployees: Int? = null,
) {
    val isPermanent: Boolean
        get() = expiresAt == null

    val isAtOrOverEmployeeLimit: Boolean
        get() = activeEmployeesCount != null && maxEmployees != null && activeEmployeesCount >= maxEmployees
}

data class GlobalSupportGrantItem(
    val grantId: String,
    val companyId: String,
    val companyName: String,
    val status: SupportGrantStatus,
    val mode: SupportMode,
    val supportPermissions: Set<SupportPermission>,
    val ticketReference: String?,
    val allowBillingOverride: Boolean,
    val grantedByUserId: String?,
    val grantedAt: Instant?,
    val expiresAt: Instant?,
    val remainingTtlSec: Long?,
) {
    val isPermanent: Boolean
        get() = expiresAt == null
}

data class UserAccount(
    val userId: String,
    val email: String,
    val accountStatus: AccountStatus,
    val adminNote: String?,
    val globalPermissions: Set<GlobalPermission>,
    val createdAt: Instant?,
    val lastLoginAt: Instant?,
    val restriction: AccessRestriction?,
    val memberships: List<GlobalMembershipItem>,
    val supportGrants: List<GlobalSupportGrantItem>,
) {
    val isPendingFirstLogin: Boolean
        get() = lastLoginAt == null

    val isFrozen: Boolean
        get() = accountStatus == AccountStatus.FROZEN
}

data class GlobalUserSummary(
    val userId: String,
    val email: String,
    val accountStatus: AccountStatus,
    val lastLoginAt: Instant?,
    val globalPermissions: Set<GlobalPermission>,
    val adminNote: String?,
    val createdAt: Instant?,
    val membershipCount: Int,
    val companyNamesSummary: List<String>,
    val hasActiveSupportGrant: Boolean,
) {
    val isPendingFirstLogin: Boolean
        get() = lastLoginAt == null

    val isFrozen: Boolean
        get() = accountStatus == AccountStatus.FROZEN
}

data class GlobalUsersPage(
    val items: List<GlobalUserSummary>,
    val nextCursor: String?,
    val hasMore: Boolean,
)

data class CompanyPickerItem(
    val id: String,
    val name: String,
    val status: CompanyStatus,
    val activeEmployeesCount: Int? = null,
    val maxEmployees: Int? = null,
    val businessTimezone: String? = null,
) {
    val isAtOrOverEmployeeLimit: Boolean
        get() = activeEmployeesCount != null && maxEmployees != null && activeEmployeesCount >= maxEmployees
}

data class UserHistoryEvent(
    val eventId: String,
    val occurredAt: Instant?,
    val action: String,
    val actorUserId: String?,
    val actorEmail: String?,
    val companyId: String?,
    val companyName: String?,
    val targetUserId: String,
    val summary: String,
    val changedFields: Map<String, String> = emptyMap(),
)

data class UserHistoryPage(
    val items: List<UserHistoryEvent>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

data class CompanyMemberMutationResult(
    val member: CompanyMemberItem,
    val outcome: MembershipCreationOutcome,
)
