package studio.acmenra.control.feature.users.presentation.company

import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_format
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_past
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_required
import studio.acmenra.control.core.ui.generated.resources.users_validation_email_invalid
import studio.acmenra.control.core.ui.generated.resources.users_validation_full_name_required
import studio.acmenra.control.core.ui.generated.resources.users_validation_transfer_same_email
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.time.CalendarDateValidationResult
import studio.acmenra.control.feature.users.domain.model.CompanyGrantsFilter
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanySupportGrantItem
import studio.acmenra.control.feature.users.domain.model.CompanyUsersFilter
import studio.acmenra.control.feature.users.domain.model.CompanyUsersFilterEngine
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.UserHistoryEvent
import studio.acmenra.control.feature.users.presentation.components.generateUsersIdempotencyKey

enum class CompanyUsersTab {
    MEMBERS,
    SUPPORT_GRANTS,
}

enum class CompanyDetailTab {
    PROFILE,
    HISTORY,
}

enum class MembershipFormField {
    EMAIL,
    FULL_NAME,
    EXPIRES_AT,
}

internal fun isValidEmailFormat(raw: String): Boolean {
    val normalized = UserEmailNormalizer.normalize(raw)
    val at = normalized.indexOf('@')
    return at > 0 && at < normalized.lastIndex && !normalized.contains(' ')
}

data class CompanyMemberFormState(
    val editingUserId: String? = null,
    val isSelf: Boolean = false,
    val manualState: MembershipManualState = MembershipManualState.ACTIVE,
    val email: String = "",
    val fullName: String = "",
    val position: String = "",
    val isPermanent: Boolean = true,
    val expiresAtInput: String = "",
    val permissions: Set<TenantPermission> = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
    val lockedExistingPermissions: Set<TenantPermission> = emptySet(),
    val businessTimezone: String = "UTC",
    val initialFullName: String = "",
    val initialPosition: String = "",
    val initialIsPermanent: Boolean = true,
    val initialExpiresAt: LocalDate? = null,
    val initialPermissions: Set<TenantPermission> = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
    val isExpiredMembership: Boolean = false,
    val isEmployeeLimitReached: Boolean = false,
    val showEmailError: Boolean = false,
    val showFullNameError: Boolean = false,
    val showExpiresAtError: Boolean = false,
    val showDiscardForTransferConfirm: Boolean = false,
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEdit: Boolean get() = editingUserId != null

    val isTermLockedByEmployeeLimit: Boolean
        get() = isEdit && isExpiredMembership && isEmployeeLimitReached

    val termEnabled: Boolean
        get() = !isSelf && !isTermLockedByEmployeeLimit

    val canTransferFromForm: Boolean
        get() = isEdit && !isSelf && manualState != MembershipManualState.SUSPENDED

    val hasUnsavedChanges: Boolean
        get() =
            if (!isEdit) {
                email.isNotBlank() ||
                    fullName.isNotBlank() ||
                    position.isNotBlank() ||
                    !isPermanent ||
                    expiresAtInput.isNotBlank() ||
                    permissions != initialPermissions
            } else {
                val initialDisplayDate = initialExpiresAt?.let(MembershipDateCodec::formatDisplay).orEmpty()
                fullName.trim() != initialFullName.trim() ||
                    position.trim() != initialPosition.trim() ||
                    isPermanent != initialIsPermanent ||
                    (
                        !isPermanent &&
                            expiresAtInput.trim() != initialDisplayDate &&
                            MembershipDateCodec.parseOrNull(expiresAtInput) != initialExpiresAt
                    ) ||
                    permissions != initialPermissions
            }

    val rawEmailErrorRes: StringResource?
        get() = if (!isEdit && !isValidEmailFormat(email)) Res.string.users_validation_email_invalid else null

    val rawFullNameErrorRes: StringResource?
        get() = if (fullName.trim().isEmpty()) Res.string.users_validation_full_name_required else null

    val rawExpiresAtErrorRes: StringResource?
        get() =
            when (
                MembershipDateCodec.validateEditableDate(
                    input = expiresAtInput,
                    isPermanent = isPermanent,
                    businessTimezone = businessTimezone,
                    initialExpiresAt = initialExpiresAt,
                    isEdit = isEdit,
                )
            ) {
                is CalendarDateValidationResult.Valid -> null
                CalendarDateValidationResult.Empty -> Res.string.users_validation_date_required
                CalendarDateValidationResult.InvalidFormat -> Res.string.users_validation_date_format
                CalendarDateValidationResult.InPast -> Res.string.users_validation_date_past
            }

    val emailErrorRes: StringResource?
        get() = if (showEmailError) rawEmailErrorRes else null

    val fullNameErrorRes: StringResource?
        get() = if (showFullNameError) rawFullNameErrorRes else null

    val expiresAtErrorRes: StringResource?
        get() = if (showExpiresAtError) rawExpiresAtErrorRes else null

    val isValid: Boolean
        get() = rawEmailErrorRes == null && rawFullNameErrorRes == null && rawExpiresAtErrorRes == null
}

data class TransferMembershipDialogState(
    val userId: String,
    val sourceEmail: String,
    val targetEmail: String = "",
    val showTargetEmailError: Boolean = false,
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val rawTargetEmailErrorRes: StringResource?
        get() {
            val normalized = UserEmailNormalizer.normalize(targetEmail)
            return when {
                !isValidEmailFormat(normalized) -> Res.string.users_validation_email_invalid
                normalized == UserEmailNormalizer.normalize(sourceEmail) ->
                    Res.string.users_validation_transfer_same_email
                else -> null
            }
        }

    val targetEmailErrorRes: StringResource?
        get() = if (showTargetEmailError) rawTargetEmailErrorRes else null

    val isValid: Boolean
        get() = rawTargetEmailErrorRes == null
}

sealed interface CompanyConfirmDialogState {
    val member: CompanyMemberItem
    val hasOtherAccessOrigins: Boolean

    data class Suspend(
        override val member: CompanyMemberItem,
        override val hasOtherAccessOrigins: Boolean,
    ) : CompanyConfirmDialogState

    data class Remove(
        override val member: CompanyMemberItem,
        override val hasOtherAccessOrigins: Boolean,
    ) : CompanyConfirmDialogState
}

data class CompanyUsersState(
    val companyId: String = "",
    val businessTimezone: String = "UTC",
    val isLoading: Boolean = true,
    val initialLoadError: Boolean = false,
    val isMutating: Boolean = false,
    val activeTab: CompanyUsersTab = CompanyUsersTab.MEMBERS,
    val detailTab: CompanyDetailTab = CompanyDetailTab.PROFILE,
    val activeEmployeesCount: Int? = null,
    val maxEmployees: Int? = null,
    val members: List<CompanyMemberItem> = emptyList(),
    val activeSupportGrants: List<CompanySupportGrantItem> = emptyList(),
    val filter: CompanyUsersFilter = CompanyUsersFilter(),
    val grantsFilter: CompanyGrantsFilter = CompanyGrantsFilter(),
    val selectedUserId: String? = null,
    val historyEvents: List<UserHistoryEvent> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val historyError: Boolean = false,
    val currentUserId: String? = null,
    val grantablePermissions: Set<TenantPermission> = emptySet(),
    val canManageUsers: Boolean = false,
    val canReadAudit: Boolean = false,
    val isTenantResendCredentialsSupported: Boolean = false,
    val memberForm: CompanyMemberFormState? = null,
    val transferDialog: TransferMembershipDialogState? = null,
    val confirmDialog: CompanyConfirmDialogState? = null,
    val notices: List<Notice> = emptyList(),
) {
    val visibleMembers: List<CompanyMemberItem>
        get() = CompanyUsersFilterEngine.filterMembers(members, filter)

    val visibleGrants: List<CompanySupportGrantItem>
        get() = CompanyUsersFilterEngine.filterGrants(activeSupportGrants, grantsFilter)

    val selectedMember: CompanyMemberItem?
        get() = selectedUserId?.let { id -> members.firstOrNull { it.userId == id } }

    val resolvedActiveEmployeesCount: Int
        get() = activeEmployeesCount ?: members.count { it.effectiveState == DerivedMembershipState.ACTIVE }

    val isAtOrOverEmployeeLimit: Boolean
        get() = maxEmployees != null && resolvedActiveEmployeesCount >= maxEmployees
}
