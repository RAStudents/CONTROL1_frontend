package studio.acmenra.control.feature.users.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import studio.acmenra.control.core.access.data.model.AccessRestrictionDto
import studio.acmenra.control.core.access.data.serializer.FallbackEnumSerializer
import studio.acmenra.control.core.access.data.serializer.PermissionSourcesSerializer
import studio.acmenra.control.core.access.data.serializer.SafeAccessOriginSetSerializer
import studio.acmenra.control.core.access.data.serializer.SafeCompanyStatusSerializer
import studio.acmenra.control.core.access.data.serializer.SafeGlobalPermissionSetSerializer
import studio.acmenra.control.core.access.data.serializer.SafeSupportGrantStatusSerializer
import studio.acmenra.control.core.access.data.serializer.SafeSupportModeSerializer
import studio.acmenra.control.core.access.data.serializer.SafeSupportPermissionSetSerializer
import studio.acmenra.control.core.access.data.serializer.SafeTenantPermissionSetSerializer
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.PermissionKey
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.MembershipCreationOutcome
import studio.acmenra.control.feature.users.domain.model.MembershipManualState

object SafeAccountStatusSerializer : FallbackEnumSerializer<AccountStatus>(
    "AccountStatus",
    AccountStatus.entries.associateBy { it.name },
    AccountStatus.UNKNOWN,
)

object SafeMembershipManualStateSerializer : FallbackEnumSerializer<MembershipManualState>(
    "MembershipManualState",
    MembershipManualState.entries.associateBy { it.name },
    MembershipManualState.UNKNOWN,
)

object SafeDerivedMembershipStateSerializer : FallbackEnumSerializer<DerivedMembershipState>(
    "DerivedMembershipState",
    DerivedMembershipState.entries.associateBy { it.name },
    DerivedMembershipState.UNKNOWN,
)

object SafeMembershipCreationOutcomeSerializer : FallbackEnumSerializer<MembershipCreationOutcome>(
    "MembershipCreationOutcome",
    MembershipCreationOutcome.entries.associateBy { it.name },
    MembershipCreationOutcome.UNKNOWN,
)

@Serializable
data class CompanyMemberDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("email")
    val email: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("position")
    val position: String? = null,
    @SerialName("account_status")
    @Serializable(with = SafeAccountStatusSerializer::class)
    val accountStatus: AccountStatus = AccountStatus.UNKNOWN,
    @SerialName("last_login_at")
    val lastLoginAt: String? = null,
    @SerialName("manual_state")
    @Serializable(with = SafeMembershipManualStateSerializer::class)
    val manualState: MembershipManualState = MembershipManualState.UNKNOWN,
    @SerialName("effective_state")
    @Serializable(with = SafeDerivedMembershipStateSerializer::class)
    val effectiveState: DerivedMembershipState = DerivedMembershipState.UNKNOWN,
    @SerialName("is_expired")
    val isExpired: Boolean? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("tenant_permissions")
    @Serializable(with = SafeTenantPermissionSetSerializer::class)
    val tenantPermissions: Set<TenantPermission> = emptySet(),
    @SerialName("active_origins")
    @Serializable(with = SafeAccessOriginSetSerializer::class)
    val activeOrigins: Set<AccessOrigin> = emptySet(),
    @SerialName("permission_sources")
    @Serializable(with = PermissionSourcesSerializer::class)
    val permissionSources: Map<PermissionKey, Set<AccessOrigin>> = emptyMap(),
)

@Serializable
data class CompanySupportGrantDto(
    @SerialName("grant_id")
    val grantId: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("email")
    val email: String,
    @SerialName("mode")
    @Serializable(with = SafeSupportModeSerializer::class)
    val mode: SupportMode = SupportMode.UNKNOWN,
    @SerialName("support_permissions")
    @Serializable(with = SafeSupportPermissionSetSerializer::class)
    val supportPermissions: Set<SupportPermission> = emptySet(),
    @SerialName("ticket_reference")
    val ticketReference: String? = null,
    @SerialName("allow_billing_override")
    val allowBillingOverride: Boolean = false,
    @SerialName("granted_by_user_id")
    val grantedByUserId: String? = null,
    @SerialName("granted_by_email")
    val grantedByEmail: String? = null,
    @SerialName("granted_at")
    val grantedAt: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("remaining_ttl_sec")
    val remainingTtlSec: Long? = 0L,
)

@Serializable
data class CompanyUsersResponseDto(
    @SerialName("company_id")
    val companyId: String,
    @SerialName("business_timezone")
    val businessTimezone: String = "UTC",
    @SerialName("active_employees_count")
    val activeEmployeesCount: Int? = null,
    @SerialName("max_employees")
    val maxEmployees: Int? = null,
    @SerialName("members")
    val members: List<CompanyMemberDto> = emptyList(),
    @SerialName("active_support_grants")
    val activeSupportGrants: List<CompanySupportGrantDto> = emptyList(),
)

@Serializable
data class CreateCompanyMemberRequestDto(
    @SerialName("email")
    val email: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("position")
    val position: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("tenant_permissions")
    val tenantPermissions: List<String>,
)

@Serializable
data class CompanyMemberMutationResponseDto(
    @SerialName("outcome")
    @Serializable(with = SafeMembershipCreationOutcomeSerializer::class)
    val outcome: MembershipCreationOutcome = MembershipCreationOutcome.UNKNOWN,
    @SerialName("member")
    val member: CompanyMemberDto,
)

@Serializable
data class UpdateCompanyMemberRequestDto(
    @SerialName("full_name")
    val fullName: String? = null,
    @SerialName("position")
    val position: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("clear_expires_at")
    val clearExpiresAt: Boolean? = null,
    @SerialName("tenant_permissions")
    val tenantPermissions: List<String>? = null,
)

@Serializable
data class TransferMembershipRequestDto(
    @SerialName("target_email")
    val targetEmail: String,
)

@Serializable
data class GlobalMembershipDto(
    @SerialName("company_id")
    val companyId: String,
    @SerialName("company_name")
    val companyName: String,
    @SerialName("company_status")
    @Serializable(with = SafeCompanyStatusSerializer::class)
    val companyStatus: CompanyStatus = CompanyStatus.UNKNOWN,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("position")
    val position: String? = null,
    @SerialName("manual_state")
    @Serializable(with = SafeMembershipManualStateSerializer::class)
    val manualState: MembershipManualState = MembershipManualState.UNKNOWN,
    @SerialName("effective_state")
    @Serializable(with = SafeDerivedMembershipStateSerializer::class)
    val effectiveState: DerivedMembershipState = DerivedMembershipState.UNKNOWN,
    @SerialName("is_expired")
    val isExpired: Boolean? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("business_timezone")
    val businessTimezone: String = "UTC",
    @SerialName("active_employees_count")
    val activeEmployeesCount: Int? = null,
    @SerialName("max_employees")
    val maxEmployees: Int? = null,
    @SerialName("tenant_permissions")
    @Serializable(with = SafeTenantPermissionSetSerializer::class)
    val tenantPermissions: Set<TenantPermission> = emptySet(),
)

@Serializable
data class GlobalSupportGrantDto(
    @SerialName("grant_id")
    val grantId: String,
    @SerialName("company_id")
    val companyId: String,
    @SerialName("company_name")
    val companyName: String,
    @SerialName("status")
    @Serializable(with = SafeSupportGrantStatusSerializer::class)
    val status: SupportGrantStatus = SupportGrantStatus.UNKNOWN,
    @SerialName("mode")
    @Serializable(with = SafeSupportModeSerializer::class)
    val mode: SupportMode = SupportMode.UNKNOWN,
    @SerialName("support_permissions")
    @Serializable(with = SafeSupportPermissionSetSerializer::class)
    val supportPermissions: Set<SupportPermission> = emptySet(),
    @SerialName("ticket_reference")
    val ticketReference: String? = null,
    @SerialName("allow_billing_override")
    val allowBillingOverride: Boolean = false,
    @SerialName("granted_by_user_id")
    val grantedByUserId: String? = null,
    @SerialName("granted_at")
    val grantedAt: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("remaining_ttl_sec")
    val remainingTtlSec: Long? = 0L,
)

@Serializable
data class UserAccountDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("email")
    val email: String,
    @SerialName("account_status")
    @Serializable(with = SafeAccountStatusSerializer::class)
    val accountStatus: AccountStatus = AccountStatus.UNKNOWN,
    @SerialName("admin_note")
    val adminNote: String? = null,
    @SerialName("global_permissions")
    @Serializable(with = SafeGlobalPermissionSetSerializer::class)
    val globalPermissions: Set<GlobalPermission> = emptySet(),
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("last_login_at")
    val lastLoginAt: String? = null,
    @SerialName("restriction")
    val restriction: AccessRestrictionDto? = null,
    @SerialName("memberships")
    val memberships: List<GlobalMembershipDto> = emptyList(),
    @SerialName("support_grants")
    val supportGrants: List<GlobalSupportGrantDto> = emptyList(),
)

@Serializable
data class GlobalUserSummaryDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("email")
    val email: String,
    @SerialName("account_status")
    @Serializable(with = SafeAccountStatusSerializer::class)
    val accountStatus: AccountStatus = AccountStatus.UNKNOWN,
    @SerialName("last_login_at")
    val lastLoginAt: String? = null,
    @SerialName("global_permissions")
    @Serializable(with = SafeGlobalPermissionSetSerializer::class)
    val globalPermissions: Set<GlobalPermission> = emptySet(),
    @SerialName("admin_note")
    val adminNote: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    @SerialName("membership_count")
    val membershipCount: Int = 0,
    @SerialName("company_names_summary")
    val companyNamesSummary: List<String> = emptyList(),
    @SerialName("has_active_support_grant")
    val hasActiveSupportGrant: Boolean = false,
)

@Serializable
data class GlobalUsersPageResponseDto(
    @SerialName("items")
    val items: List<GlobalUserSummaryDto> = emptyList(),
    @SerialName("next_cursor")
    val nextCursor: String? = null,
    @SerialName("has_more")
    val hasMore: Boolean = false,
)

@Serializable
data class VendorCompanyPickerDto(
    @SerialName("id")
    val id: String,
    @SerialName("name")
    val name: String,
    @SerialName("status")
    @Serializable(with = SafeCompanyStatusSerializer::class)
    val status: CompanyStatus = CompanyStatus.UNKNOWN,
    @SerialName("active_employees_count")
    val activeEmployeesCount: Int? = null,
    @SerialName("max_employees")
    val maxEmployees: Int? = null,
    @SerialName("business_timezone")
    val businessTimezone: String? = null,
)

@Serializable
data class VendorCompaniesResponseDto(
    @SerialName("items")
    val items: List<VendorCompanyPickerDto> = emptyList(),
)

@Serializable
data class InitialMembershipRequestDto(
    @SerialName("company_id")
    val companyId: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("position")
    val position: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("tenant_permissions")
    val tenantPermissions: List<String>,
)

@Serializable
data class CreateGlobalUserRequestDto(
    @SerialName("email")
    val email: String,
    @SerialName("admin_note")
    val adminNote: String? = null,
    @SerialName("global_permissions")
    val globalPermissions: List<String> = emptyList(),
    @SerialName("initial_membership")
    val initialMembership: InitialMembershipRequestDto? = null,
)

@Serializable
data class UpdateGlobalUserRequestDto(
    @SerialName("admin_note")
    val adminNote: String? = null,
    @SerialName("global_permissions")
    val globalPermissions: List<String>? = null,
)

@Serializable
data class FreezeAccountRequestDto(
    @SerialName("type")
    val type: RestrictionType,
    @SerialName("reason")
    val reason: String,
    @SerialName("until_at")
    val untilAt: String? = null,
    @SerialName("support_contact")
    val supportContact: String? = null,
)

@Serializable
data class CreateGlobalMembershipRequestDto(
    @SerialName("company_id")
    val companyId: String,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("position")
    val position: String? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("tenant_permissions")
    val tenantPermissions: List<String>,
)

@Serializable
data class CreateSupportGrantRequestDto(
    @SerialName("company_id")
    val companyId: String,
    @SerialName("mode")
    val mode: SupportMode,
    @SerialName("support_permissions")
    val supportPermissions: List<String>,
    @SerialName("ticket_reference")
    val ticketReference: String? = null,
    @SerialName("allow_billing_override")
    val allowBillingOverride: Boolean = false,
    @SerialName("expires_at")
    val expiresAt: String? = null,
)

@Serializable
data class UpdateSupportGrantRequestDto(
    @SerialName("mode")
    val mode: SupportMode? = null,
    @SerialName("support_permissions")
    val supportPermissions: List<String>? = null,
    @SerialName("ticket_reference")
    val ticketReference: String? = null,
    @SerialName("allow_billing_override")
    val allowBillingOverride: Boolean? = null,
    @SerialName("expires_at")
    val expiresAt: String? = null,
    @SerialName("clear_expires_at")
    val clearExpiresAt: Boolean? = null,
)

@Serializable
data class UserHistoryEventDto(
    @SerialName("event_id")
    val eventId: String,
    @SerialName("occurred_at")
    val occurredAt: String? = null,
    @SerialName("action")
    val action: String,
    @SerialName("actor_user_id")
    val actorUserId: String? = null,
    @SerialName("actor_email")
    val actorEmail: String? = null,
    @SerialName("company_id")
    val companyId: String? = null,
    @SerialName("company_name")
    val companyName: String? = null,
    @SerialName("target_user_id")
    val targetUserId: String,
    @SerialName("summary")
    val summary: String,
    @SerialName("changed_fields")
    val changedFields: Map<String, String> = emptyMap(),
)

@Serializable
data class UserHistoryPageResponseDto(
    @SerialName("items")
    val items: List<UserHistoryEventDto> = emptyList(),
    @SerialName("next_cursor")
    val nextCursor: String? = null,
    @SerialName("has_more")
    val hasMore: Boolean = false,
)
