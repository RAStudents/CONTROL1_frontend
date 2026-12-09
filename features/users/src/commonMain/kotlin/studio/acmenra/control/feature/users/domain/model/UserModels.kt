package studio.acmenra.control.feature.users.domain.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessRestriction
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.PermissionKey
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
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

sealed interface DateValidationResult {
    data class Valid(
        val date: LocalDate?,
    ) : DateValidationResult

    data object Empty : DateValidationResult

    data object InvalidFormat : DateValidationResult

    data object InPast : DateValidationResult
}

object MembershipDateCodec {
    private val isoRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val displayRegex = Regex("""^\d{2}\.\d{2}\.\d{4}$""")

    fun parseOrNull(raw: String?): LocalDate? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return when {
            isoRegex.matches(trimmed) -> runCatching { LocalDate.parse(trimmed) }.getOrNull()
            displayRegex.matches(trimmed) -> {
                val parts = trimmed.split('.')
                val day = parts[0].toIntOrNull() ?: return null
                val month = parts[1].toIntOrNull() ?: return null
                val year = parts[2].toIntOrNull() ?: return null
                runCatching { LocalDate(year, month, day) }.getOrNull()
            }
            else -> null
        }
    }

    /** Форматирует календарную дату для API-контракта (`YYYY-MM-DD`). */
    fun format(date: LocalDate): String = date.toString()

    /** Форматирует календарную дату для отображения пользователю (`DD.MM.YYYY`). */
    fun formatDisplay(date: LocalDate): String {
        val day = date.day.toString().padStart(2, '0')
        val month =
            date.month.number
                .toString()
                .padStart(2, '0')
        val year = date.year.toString().padStart(4, '0')
        return "$day.$month.$year"
    }

    /** Форматирует `Instant` в календарную дату UTC (`DD.MM.YYYY`). */
    fun formatDisplayUtc(instant: Instant): String = formatDisplay(instant.toLocalDateTime(TimeZone.UTC).date)

    /**
     * Парсит дату (`DD.MM.YYYY` или `YYYY-MM-DD`, преобразуемую в конец дня `23:59:59Z` UTC)
     * либо полный ISO-8601 `Instant`.
     */
    fun parseOptionalUtcInstantEndOfDay(raw: String): Instant? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        parseOrNull(trimmed)?.let { date ->
            return date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(TimeZone.UTC) - 1.seconds
        }
        return runCatching { Instant.parse(trimmed) }.getOrNull()
    }

    fun parseOptionalUtcLocalDate(raw: String): LocalDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return parseOrNull(trimmed)
            ?: runCatching { Instant.parse(trimmed).toLocalDateTime(TimeZone.UTC).date }.getOrNull()
    }

    fun toUtcEpochMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

    fun fromUtcEpochMillis(millis: Long): LocalDate =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

    fun todayIn(
        businessTimezone: String,
        now: Instant = Clock.System.now(),
    ): LocalDate {
        ensureUsersTimezoneDatabaseInitialized()
        val tz = runCatching { TimeZone.of(businessTimezone.trim()) }.getOrDefault(TimeZone.UTC)
        return now.toLocalDateTime(tz).date
    }

    fun minAllowedDate(
        businessTimezone: String?,
        now: Instant = Clock.System.now(),
    ): LocalDate =
        if (!businessTimezone.isNullOrBlank()) {
            todayIn(businessTimezone, now)
        } else {
            todayIn("UTC", now).minus(1, DateTimeUnit.DAY)
        }

    fun validateEditableDate(
        input: String,
        isPermanent: Boolean,
        businessTimezone: String?,
        initialExpiresAt: LocalDate?,
        isEdit: Boolean,
        now: Instant = Clock.System.now(),
    ): DateValidationResult {
        if (isPermanent) return DateValidationResult.Valid(null)
        if (input.trim().isEmpty()) return DateValidationResult.Empty
        val parsed = parseOrNull(input) ?: return DateValidationResult.InvalidFormat
        val minDate = minAllowedDate(businessTimezone, now)
        if (parsed < minDate) {
            val unchangedExpired = isEdit && initialExpiresAt != null && parsed == initialExpiresAt
            if (!unchangedExpired) {
                return DateValidationResult.InPast
            }
        }
        return DateValidationResult.Valid(parsed)
    }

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
        ) is DateValidationResult.Valid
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
)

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
) {
    val isPermanent: Boolean
        get() = expiresAt == null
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
)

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
