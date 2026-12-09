package studio.acmenra.control.feature.users.presentation.global

import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_format
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_past
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_required
import studio.acmenra.control.core.ui.generated.resources.users_validation_email_invalid
import studio.acmenra.control.core.ui.generated.resources.users_validation_full_name_required
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.time.CalendarDateValidationResult
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.GlobalAccountStatusFilter
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalScopeFilter
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUserSummary
import studio.acmenra.control.feature.users.domain.model.GlobalUsersSort
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.UserAccount
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.UserHistoryEvent
import studio.acmenra.control.feature.users.presentation.company.MembershipFormField
import studio.acmenra.control.feature.users.presentation.company.isValidEmailFormat
import studio.acmenra.control.feature.users.presentation.components.generateUsersIdempotencyKey

enum class GlobalDetailTab {
    ACCOUNT_COMPANIES,
    SUPPORT_GRANTS,
    HISTORY,
}

sealed interface CompaniesLoadState {
    data object Loading : CompaniesLoadState

    data class Loaded(
        val isDegradedToMemberCompanies: Boolean = false,
    ) : CompaniesLoadState

    data object Error : CompaniesLoadState
}

data class CreateGlobalAccountFormState(
    val email: String = "",
    val adminNote: String = "",
    val globalPermissions: Set<GlobalPermission> = emptySet(),
    val includeInitialMembership: Boolean = false,
    val selectedCompanyId: String? = null,
    val selectedCompanyTimezone: String? = null,
    val memberFullName: String = "",
    val memberPosition: String = "",
    val memberPermanent: Boolean = true,
    val memberExpiresAtInput: String = "",
    val memberPermissions: Set<TenantPermission> = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
    val showEmailError: Boolean = false,
    val showMemberFullNameError: Boolean = false,
    val showMemberExpiresAtError: Boolean = false,
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val rawEmailErrorRes: StringResource?
        get() = if (!isValidEmailFormat(email)) Res.string.users_validation_email_invalid else null

    val rawMemberFullNameErrorRes: StringResource?
        get() =
            if (includeInitialMembership && memberFullName.trim().isEmpty()) {
                Res.string.users_validation_full_name_required
            } else {
                null
            }

    val rawMemberExpiresAtErrorRes: StringResource?
        get() {
            if (!includeInitialMembership) return null
            return when (
                MembershipDateCodec.validateEditableDate(
                    input = memberExpiresAtInput,
                    isPermanent = memberPermanent,
                    businessTimezone = selectedCompanyTimezone,
                    initialExpiresAt = null,
                    isEdit = false,
                )
            ) {
                is CalendarDateValidationResult.Valid -> null
                CalendarDateValidationResult.Empty -> Res.string.users_validation_date_required
                CalendarDateValidationResult.InvalidFormat -> Res.string.users_validation_date_format
                CalendarDateValidationResult.InPast -> Res.string.users_validation_date_past
            }
        }

    val emailErrorRes: StringResource?
        get() = if (showEmailError) rawEmailErrorRes else null

    val memberFullNameErrorRes: StringResource?
        get() = if (showMemberFullNameError) rawMemberFullNameErrorRes else null

    val memberExpiresAtErrorRes: StringResource?
        get() = if (showMemberExpiresAtError) rawMemberExpiresAtErrorRes else null

    val isValid: Boolean
        get() {
            if (rawEmailErrorRes != null) return false
            if (!includeInitialMembership) return true
            return !selectedCompanyId.isNullOrBlank() &&
                rawMemberFullNameErrorRes == null &&
                rawMemberExpiresAtErrorRes == null
        }
}

data class EditGlobalAccountDialogState(
    val userId: String,
    val isSelf: Boolean,
    val adminNote: String = "",
    val globalPermissions: Set<GlobalPermission> = emptySet(),
    val actorGlobalPermissions: Set<GlobalPermission> = GlobalPermission.entries.toSet(),
    val lockedGlobalPermissions: Set<GlobalPermission> = emptySet(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
)

data class FreezeAccountDialogState(
    val userId: String,
    val cause: RestrictionType = RestrictionType.ADMIN_BLOCKED,
    val reason: String = "",
    val untilAtInput: String = "",
    val supportContact: String = "",
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isUntilValid: Boolean
        get() =
            untilAtInput.trim().isEmpty() ||
                MembershipDateCodec.parseOptionalUtcInstantEndOfDay(untilAtInput) != null

    val untilErrorRes: StringResource?
        get() = if (isUntilValid) null else Res.string.users_validation_date_format

    val isValid: Boolean
        get() = reason.trim().isNotEmpty() && isUntilValid
}

data class GlobalMembershipFormState(
    val userId: String,
    val editingCompanyId: String? = null,
    val selectedCompanyId: String? = null,
    val fullName: String = "",
    val position: String = "",
    val isPermanent: Boolean = true,
    val expiresAtInput: String = "",
    val businessTimezone: String? = null,
    val initialExpiresAt: LocalDate? = null,
    val permissions: Set<TenantPermission> = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
    val isExpiredMembership: Boolean = false,
    val isEmployeeLimitReached: Boolean = false,
    val showFullNameError: Boolean = false,
    val showExpiresAtError: Boolean = false,
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEdit: Boolean get() = editingCompanyId != null

    val isTermLockedByEmployeeLimit: Boolean
        get() = isEdit && isExpiredMembership && isEmployeeLimitReached

    val termEnabled: Boolean
        get() = !isTermLockedByEmployeeLimit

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

    val fullNameErrorRes: StringResource?
        get() = if (showFullNameError) rawFullNameErrorRes else null

    val expiresAtErrorRes: StringResource?
        get() = if (showExpiresAtError) rawExpiresAtErrorRes else null

    val isValid: Boolean
        get() {
            val companyOk = isEdit || !selectedCompanyId.isNullOrBlank()
            return companyOk && rawFullNameErrorRes == null && rawExpiresAtErrorRes == null
        }
}

data class GlobalTransferDialogState(
    val userId: String,
    val companyId: String,
    val sourceEmail: String,
    val targetEmail: String = "",
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isValid: Boolean
        get() {
            val normalized = UserEmailNormalizer.normalize(targetEmail)
            return normalized.contains("@") && normalized != UserEmailNormalizer.normalize(sourceEmail)
        }
}

data class SupportGrantFormState(
    val userId: String,
    val editingGrantId: String? = null,
    val selectedCompanyId: String? = null,
    val mode: SupportMode = SupportMode.READ_ONLY_SUPPORT,
    val supportPermissions: Set<SupportPermission> = setOf(SupportPermission.DEVICE_DIAGNOSTICS),
    val ticketReference: String = "",
    val allowBillingOverride: Boolean = false,
    val isPermanent: Boolean = true,
    val expiresAtInput: String = "",
    val idempotencyKey: String = generateUsersIdempotencyKey(),
    val isSubmitting: Boolean = false,
    val errorRes: StringResource? = null,
) {
    val isEdit: Boolean get() = editingGrantId != null

    val isDateValid: Boolean
        get() =
            isPermanent ||
                MembershipDateCodec.parseOptionalUtcInstantEndOfDay(expiresAtInput) != null

    val expiresAtErrorRes: StringResource?
        get() =
            when {
                isPermanent -> null
                expiresAtInput.trim().isEmpty() -> null
                !isDateValid -> Res.string.users_validation_date_format
                else -> null
            }

    val isValid: Boolean
        get() {
            val companyOk = isEdit || !selectedCompanyId.isNullOrBlank()
            val permsOk = supportPermissions.isNotEmpty()
            return companyOk && permsOk && isDateValid
        }
}

sealed interface GlobalConfirmDialogState {
    data class RemoveMembership(
        val userId: String,
        val membership: GlobalMembershipItem,
    ) : GlobalConfirmDialogState

    data class RevokeSupportGrant(
        val userId: String,
        val grant: GlobalSupportGrantItem,
    ) : GlobalConfirmDialogState
}

data class GlobalUsersState(
    val isInitialLoading: Boolean = true,
    val initialLoadError: Boolean = false,
    val isLoadingNextPage: Boolean = false,
    val paginationError: Boolean = false,
    val searchQuery: String = "",
    val accountStatusFilter: GlobalAccountStatusFilter = GlobalAccountStatusFilter.ALL,
    val firstLoginFilter: FirstLoginFilter = FirstLoginFilter.ALL,
    val scopeFilter: GlobalScopeFilter = GlobalScopeFilter.ALL,
    val sort: GlobalUsersSort = GlobalUsersSort.EMAIL_ASC,
    val items: List<GlobalUserSummary> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val selectedUserId: String? = null,
    val selectedAccount: UserAccount? = null,
    val isDetailLoading: Boolean = false,
    val detailError: Boolean = false,
    val detailTab: GlobalDetailTab = GlobalDetailTab.ACCOUNT_COMPANIES,
    val historyEvents: List<UserHistoryEvent> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val historyError: Boolean = false,
    val companies: List<CompanyPickerItem> = emptyList(),
    val companiesLoadState: CompaniesLoadState = CompaniesLoadState.Loading,
    val currentUserId: String? = null,
    val actorGlobalPermissions: Set<GlobalPermission> = emptySet(),
    val canManageGlobalUsers: Boolean = false,
    val canAllowBillingOverride: Boolean = false,
    val isMutating: Boolean = false,
    val createAccountForm: CreateGlobalAccountFormState? = null,
    val editAccountDialog: EditGlobalAccountDialogState? = null,
    val freezeDialog: FreezeAccountDialogState? = null,
    val membershipForm: GlobalMembershipFormState? = null,
    val transferDialog: GlobalTransferDialogState? = null,
    val supportGrantForm: SupportGrantFormState? = null,
    val confirmDialog: GlobalConfirmDialogState? = null,
    val notices: List<Notice> = emptyList(),
)

internal fun MembershipFormField.toGlobalCreateFocusAction():
    (CreateGlobalAccountFormState) -> CreateGlobalAccountFormState =
    when (this) {
        MembershipFormField.EMAIL -> { form -> form.copy(showEmailError = form.rawEmailErrorRes != null) }
        MembershipFormField.FULL_NAME -> { form ->
            form.copy(showMemberFullNameError = form.rawMemberFullNameErrorRes != null)
        }
        MembershipFormField.EXPIRES_AT -> { form ->
            form.copy(showMemberExpiresAtError = form.rawMemberExpiresAtErrorRes != null)
        }
    }
