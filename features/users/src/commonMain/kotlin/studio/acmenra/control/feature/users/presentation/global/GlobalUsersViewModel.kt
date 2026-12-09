package studio.acmenra.control.feature.users.presentation.global

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_error_employee_limit_reached
import studio.acmenra.control.core.ui.generated.resources.users_notice_created_new
import studio.acmenra.control.core.ui.generated.resources.users_notice_credentials_resent
import studio.acmenra.control.core.ui.generated.resources.users_notice_frozen
import studio.acmenra.control.core.ui.generated.resources.users_notice_grant_revoked
import studio.acmenra.control.core.ui.generated.resources.users_notice_grant_saved
import studio.acmenra.control.core.ui.generated.resources.users_notice_removed
import studio.acmenra.control.core.ui.generated.resources.users_notice_resumed
import studio.acmenra.control.core.ui.generated.resources.users_notice_saved
import studio.acmenra.control.core.ui.generated.resources.users_notice_suspended
import studio.acmenra.control.core.ui.generated.resources.users_notice_transferred
import studio.acmenra.control.core.ui.generated.resources.users_notice_unfrozen
import studio.acmenra.control.core.ui.generated.resources.users_notice_user_not_found
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.CreateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.CreateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.FreezeAccountRequest
import studio.acmenra.control.feature.users.domain.model.GlobalAccountStatusFilter
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalScopeFilter
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery
import studio.acmenra.control.feature.users.domain.model.GlobalUsersSort
import studio.acmenra.control.feature.users.domain.model.InitialMembershipInput
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.UpdateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.UsersErrorCode
import studio.acmenra.control.feature.users.domain.model.UsersErrorParser
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.FreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserDetailUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetVendorCompaniesUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResendCredentialsUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.RevokeSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UnfreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateSupportGrantUseCase
import studio.acmenra.control.feature.users.presentation.company.MembershipFormField
import studio.acmenra.control.feature.users.presentation.components.generateUsersIdempotencyKey
import studio.acmenra.control.feature.users.presentation.components.toStringResource

class GlobalUsersViewModel(
    initialUserId: String? = null,
    private val searchDebounceMs: Long = DEFAULT_SEARCH_DEBOUNCE_MS,
    private val observeGlobalAccessUseCase: ObserveGlobalAccessUseCase,
    private val getVendorCompaniesUseCase: GetVendorCompaniesUseCase,
    private val getGlobalUsersUseCase: GetGlobalUsersUseCase,
    private val getGlobalUserDetailUseCase: GetGlobalUserDetailUseCase,
    private val createGlobalUserUseCase: CreateGlobalUserUseCase,
    private val updateGlobalUserUseCase: UpdateGlobalUserUseCase,
    private val resendCredentialsUseCase: ResendCredentialsUseCase,
    private val freezeGlobalUserUseCase: FreezeGlobalUserUseCase,
    private val unfreezeGlobalUserUseCase: UnfreezeGlobalUserUseCase,
    private val getGlobalUserHistoryUseCase: GetGlobalUserHistoryUseCase,
    private val createGlobalMembershipUseCase: CreateGlobalMembershipUseCase,
    private val updateGlobalMembershipUseCase: UpdateGlobalMembershipUseCase,
    private val transferGlobalMembershipUseCase: TransferGlobalMembershipUseCase,
    private val suspendGlobalMembershipUseCase: SuspendGlobalMembershipUseCase,
    private val resumeGlobalMembershipUseCase: ResumeGlobalMembershipUseCase,
    private val deleteGlobalMembershipUseCase: DeleteGlobalMembershipUseCase,
    private val createSupportGrantUseCase: CreateSupportGrantUseCase,
    private val updateSupportGrantUseCase: UpdateSupportGrantUseCase,
    private val revokeSupportGrantUseCase: RevokeSupportGrantUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(GlobalUsersState(selectedUserId = initialUserId))
    val state: StateFlow<GlobalUsersState> = _state.asStateFlow()

    private var listGeneration: Long = 0L
    private var listJob: Job? = null
    private var nextPageJob: Job? = null
    private var searchDebounceJob: Job? = null
    private var detailJob: Job? = null
    private var historyJob: Job? = null
    private var lastAppliedInitialUserId: String? = initialUserId
    private var memberCompaniesFallback: List<CompanyPickerItem> = emptyList()

    init {
        viewModelScope.launch {
            observeGlobalAccessUseCase().collect { globalState ->
                if (globalState is GlobalAccessState.Ready) {
                    val perms = globalState.context.globalPermissions
                    val canManage = GlobalPermission.GLOBAL_USERS_MANAGE in perms
                    val canOverrideBilling = GlobalPermission.COMPANIES_FREEZE in perms
                    memberCompaniesFallback =
                        globalState.context.memberCompanies.map {
                            CompanyPickerItem(id = it.id, name = it.name, status = it.status)
                        }
                    _state.update { current ->
                        current.copy(
                            currentUserId = globalState.context.userId,
                            actorGlobalPermissions = perms,
                            canManageGlobalUsers = canManage,
                            canAllowBillingOverride = canOverrideBilling,
                            companies = current.companies.ifEmpty { memberCompaniesFallback },
                            createAccountForm = if (!canManage) null else current.createAccountForm,
                            editAccountDialog = if (!canManage) null else current.editAccountDialog,
                            freezeDialog = if (!canManage) null else current.freezeDialog,
                            membershipForm = if (!canManage) null else current.membershipForm,
                            transferDialog = if (!canManage) null else current.transferDialog,
                            supportGrantForm = if (!canManage) null else current.supportGrantForm,
                            confirmDialog = if (!canManage) null else current.confirmDialog,
                        )
                    }
                }
            }
        }
        loadCompaniesPicker()
        loadFirstPage()
        if (!initialUserId.isNullOrBlank()) {
            loadAccountDetail(initialUserId)
        }
    }

    fun onDeepLinkUserId(userId: String?) {
        if (userId == lastAppliedInitialUserId) return
        lastAppliedInitialUserId = userId
        if (userId.isNullOrBlank()) {
            onSelectUser(null)
        } else {
            onSelectUser(userId)
        }
    }

    fun onRetryInitialLoad() {
        loadCompaniesPicker()
        loadFirstPage()
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob =
            viewModelScope.launch {
                if (searchDebounceMs > 0L) {
                    delay(searchDebounceMs)
                }
                loadFirstPage()
            }
    }

    fun onAccountStatusFilterChanged(filter: GlobalAccountStatusFilter) {
        if (filter == _state.value.accountStatusFilter) return
        _state.update { it.copy(accountStatusFilter = filter) }
        loadFirstPage()
    }

    fun onFirstLoginFilterChanged(filter: FirstLoginFilter) {
        if (filter == _state.value.firstLoginFilter) return
        _state.update { it.copy(firstLoginFilter = filter) }
        loadFirstPage()
    }

    fun onScopeFilterChanged(filter: GlobalScopeFilter) {
        if (filter == _state.value.scopeFilter) return
        _state.update { it.copy(scopeFilter = filter) }
        loadFirstPage()
    }

    fun onSortChanged(sort: GlobalUsersSort) {
        if (sort == _state.value.sort) return
        _state.update { it.copy(sort = sort) }
        loadFirstPage()
    }

    fun onLoadNextPage() {
        val current = _state.value
        val cursor = current.nextCursor
        if (!current.hasMore || cursor.isNullOrBlank() || current.isLoadingNextPage || current.paginationError) {
            return
        }
        requestNextPage(cursor)
    }

    fun onRetryNextPage() {
        val current = _state.value
        val cursor = current.nextCursor ?: return
        if (current.isLoadingNextPage) return
        requestNextPage(cursor)
    }

    fun onSelectUser(userId: String?) {
        _state.update { current ->
            val keptAccount =
                if (userId == null) {
                    null
                } else {
                    current.selectedAccount?.takeIf { acc -> acc.userId == userId }
                }
            current.copy(
                selectedUserId = userId,
                selectedAccount = keptAccount,
                historyEvents = emptyList(),
                historyError = false,
            )
        }
        if (userId != null) {
            loadAccountDetail(userId)
            if (_state.value.detailTab == GlobalDetailTab.HISTORY) {
                loadUserHistory(userId)
            }
        }
    }

    fun onDetailTabSelected(tab: GlobalDetailTab) {
        _state.update { it.copy(detailTab = tab) }
        if (tab == GlobalDetailTab.HISTORY) {
            _state.value.selectedUserId?.let(::loadUserHistory)
        }
    }

    fun onRetryLoadCompanies() {
        _state.update { it.copy(companiesLoadState = CompaniesLoadState.Loading) }
        loadCompaniesPicker()
    }

    // Create Global Account
    fun onOpenCreateAccountForm() {
        val current = _state.value
        if (!current.canManageGlobalUsers) return
        if (current.companiesLoadState is CompaniesLoadState.Error) {
            onRetryLoadCompanies()
        }
        _state.update {
            it.copy(
                createAccountForm =
                    CreateGlobalAccountFormState(
                        selectedCompanyId = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onUpdateCreateAccountForm(transform: (CreateGlobalAccountFormState) -> CreateGlobalAccountFormState) {
        _state.update { current ->
            val form = current.createAccountForm ?: return@update current
            val rawUpdated = transform(form)
            val updated =
                if (!form.includeInitialMembership &&
                    rawUpdated.includeInitialMembership &&
                    rawUpdated.selectedCompanyId == null
                ) {
                    val picked =
                        current.companies.firstOrNull { !it.isAtOrOverEmployeeLimit }
                            ?: current.companies.firstOrNull()
                    rawUpdated.copy(
                        selectedCompanyId = picked?.id,
                        selectedCompanyTimezone = picked?.businessTimezone,
                    )
                } else if (rawUpdated.selectedCompanyId != form.selectedCompanyId) {
                    rawUpdated.copy(
                        selectedCompanyTimezone =
                            current.companies.firstOrNull { it.id == rawUpdated.selectedCompanyId }?.businessTimezone,
                    )
                } else {
                    rawUpdated
                }
            current.copy(
                createAccountForm =
                    updated.copy(
                        showEmailError = if (updated.email != form.email) false else updated.showEmailError,
                        showMemberFullNameError =
                            if (updated.memberFullName != form.memberFullName) {
                                false
                            } else {
                                updated.showMemberFullNameError
                            },
                        showMemberExpiresAtError =
                            when {
                                updated.memberPermanent -> false
                                updated.memberExpiresAtInput != form.memberExpiresAtInput -> false
                                else -> updated.showMemberExpiresAtError
                            },
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onCreateAccountFieldBlur(field: MembershipFormField) {
        _state.update { current ->
            val form = current.createAccountForm ?: return@update current
            current.copy(createAccountForm = field.toGlobalCreateFocusAction()(form))
        }
    }

    fun onCreateAccountToggleMemberPermission(
        permission: TenantPermission,
        enabled: Boolean,
    ) {
        onUpdateCreateAccountForm { form ->
            val next =
                TenantPermissionCatalog.togglePermission(
                    current = form.memberPermissions,
                    target = permission,
                    enabled = enabled,
                    grantablePermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                )
            form.copy(memberPermissions = next)
        }
    }

    fun onCreateAccountApplyPreset(preset: TenantRolePreset) {
        onUpdateCreateAccountForm { form ->
            form.copy(
                memberPermissions =
                    TenantPermissionCatalog.applyPreset(
                        preset,
                        TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                    ),
            )
        }
    }

    fun onDismissCreateAccountForm() {
        _state.update { it.copy(createAccountForm = null) }
    }

    fun onSubmitCreateAccount() {
        val current = _state.value
        val form = current.createAccountForm ?: return
        if (!current.canManageGlobalUsers || form.isSubmitting) return
        if (form.includeInitialMembership &&
            (current.companiesLoadState !is CompaniesLoadState.Loaded || current.companies.isEmpty())
        ) {
            return
        }
        if (!form.isValid) {
            _state.update {
                it.copy(
                    createAccountForm =
                        form.copy(
                            showEmailError = form.rawEmailErrorRes != null,
                            showMemberFullNameError = form.rawMemberFullNameErrorRes != null,
                            showMemberExpiresAtError = form.rawMemberExpiresAtErrorRes != null,
                        ),
                )
            }
            return
        }

        val initialMembership =
            if (form.includeInitialMembership && !form.selectedCompanyId.isNullOrBlank()) {
                val selectedCompany = current.companies.firstOrNull { it.id == form.selectedCompanyId }
                if (selectedCompany?.isAtOrOverEmployeeLimit == true) {
                    _state.update {
                        it.copy(
                            createAccountForm =
                                form.copy(errorRes = Res.string.users_error_employee_limit_reached),
                        )
                    }
                    return
                }
                InitialMembershipInput(
                    companyId = form.selectedCompanyId,
                    fullName = form.memberFullName.trim(),
                    position = form.memberPosition.trim().takeIf { it.isNotEmpty() },
                    expiresAt =
                        if (form.memberPermanent) {
                            null
                        } else {
                            MembershipDateCodec.parseOrNull(form.memberExpiresAtInput)
                        },
                    tenantPermissions = form.memberPermissions,
                )
            } else {
                null
            }

        _state.update { it.copy(createAccountForm = form.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            val req =
                CreateGlobalUserRequest(
                    email = UserEmailNormalizer.normalize(form.email),
                    adminNote = form.adminNote.trim().takeIf { it.isNotEmpty() },
                    globalPermissions = form.globalPermissions,
                    initialMembership = initialMembership,
                    idempotencyKey = form.idempotencyKey,
                )
            when (val res = createGlobalUserUseCase(req)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            createAccountForm = null,
                            selectedUserId = res.data.userId,
                            selectedAccount = res.data,
                            notices = it.notices + Notice.success(Res.string.users_notice_created_new),
                        )
                    }
                    loadFirstPage()
                }

                is NetworkResult.Failure -> {
                    val errRes = mapErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            createAccountForm = it.createAccountForm?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    // Edit Account (note + GlobalPermission)
    fun onOpenEditAccountDialog() {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        val lockedGlobal = account.globalPermissions - current.actorGlobalPermissions
        _state.update {
            it.copy(
                editAccountDialog =
                    EditGlobalAccountDialogState(
                        userId = account.userId,
                        isSelf = current.currentUserId != null && current.currentUserId == account.userId,
                        adminNote = account.adminNote.orEmpty(),
                        globalPermissions = account.globalPermissions,
                        actorGlobalPermissions = current.actorGlobalPermissions,
                        lockedGlobalPermissions = lockedGlobal,
                    ),
            )
        }
    }

    fun onUpdateEditAccountDialog(transform: (EditGlobalAccountDialogState) -> EditGlobalAccountDialogState) {
        _state.update { current ->
            val dialog = current.editAccountDialog ?: return@update current
            val updated = transform(dialog)
            val safePermissions =
                (updated.globalPermissions intersect dialog.actorGlobalPermissions) + dialog.lockedGlobalPermissions
            current.copy(
                editAccountDialog = updated.copy(globalPermissions = safePermissions, errorRes = null),
            )
        }
    }

    fun onDismissEditAccountDialog() {
        _state.update { it.copy(editAccountDialog = null) }
    }

    fun onSubmitEditAccount() {
        val current = _state.value
        val dialog = current.editAccountDialog ?: return
        if (!current.canManageGlobalUsers || dialog.isSubmitting) return

        val finalPermissions =
            (dialog.globalPermissions intersect dialog.actorGlobalPermissions) + dialog.lockedGlobalPermissions
        _state.update { it.copy(editAccountDialog = dialog.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            val req =
                UpdateGlobalUserRequest(
                    adminNote = dialog.adminNote.trim(),
                    globalPermissions = finalPermissions,
                )
            when (val res = updateGlobalUserUseCase(dialog.userId, req)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            editAccountDialog = null,
                            selectedAccount = res.data,
                            notices = it.notices + Notice.success(Res.string.users_notice_saved),
                        )
                    }
                    loadFirstPage()
                }

                is NetworkResult.Failure -> {
                    val errRes = mapErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            editAccountDialog = it.editAccountDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    fun onResendCredentials(userId: String) {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers || !account.isPendingFirstLogin || current.isMutating) return
        _state.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (val res = resendCredentialsUseCase(userId, generateUsersIdempotencyKey())) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.success(Res.string.users_notice_credentials_resent),
                        )
                    }
                }

                is NetworkResult.Failure -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                        )
                    }
                }
            }
        }
    }

    // Freeze / Unfreeze
    fun onOpenFreezeDialog() {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        if (current.currentUserId != null && current.currentUserId == account.userId) return
        _state.update {
            it.copy(freezeDialog = FreezeAccountDialogState(userId = account.userId))
        }
    }

    fun onUpdateFreezeDialog(transform: (FreezeAccountDialogState) -> FreezeAccountDialogState) {
        _state.update { current ->
            val dialog = current.freezeDialog ?: return@update current
            current.copy(freezeDialog = transform(dialog).copy(errorRes = null))
        }
    }

    fun onDismissFreezeDialog() {
        _state.update { it.copy(freezeDialog = null) }
    }

    fun onSubmitFreeze() {
        val current = _state.value
        val dialog = current.freezeDialog ?: return
        if (!current.canManageGlobalUsers || !dialog.isValid || dialog.isSubmitting) return

        val untilAt = MembershipDateCodec.parseOptionalUtcInstantEndOfDay(dialog.untilAtInput)
        _state.update { it.copy(freezeDialog = dialog.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            val req =
                FreezeAccountRequest(
                    type = dialog.cause,
                    reason = dialog.reason.trim(),
                    untilAt = untilAt,
                    supportContact = dialog.supportContact.trim().takeIf { it.isNotEmpty() },
                )
            when (val res = freezeGlobalUserUseCase(dialog.userId, req)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            freezeDialog = null,
                            selectedAccount = res.data,
                            notices = it.notices + Notice.success(Res.string.users_notice_frozen),
                        )
                    }
                    loadFirstPage()
                }

                is NetworkResult.Failure -> {
                    val errRes = mapErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            freezeDialog = it.freezeDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    fun onUnfreezeAccount(userId: String) {
        val current = _state.value
        if (!current.canManageGlobalUsers || current.isMutating) return
        _state.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (val res = unfreezeGlobalUserUseCase(userId)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            selectedAccount = res.data,
                            notices = it.notices + Notice.success(Res.string.users_notice_unfrozen),
                        )
                    }
                    loadFirstPage()
                }

                is NetworkResult.Failure -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                        )
                    }
                }
            }
        }
    }

    // Global Membership management
    fun onOpenAddMembershipForm() {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        if (current.companiesLoadState is CompaniesLoadState.Error) {
            onRetryLoadCompanies()
        }
        val existingIds = account.memberships.map { it.companyId }.toSet()
        val firstAvailable =
            current.companies.firstOrNull { it.id !in existingIds && !it.isAtOrOverEmployeeLimit }
                ?: current.companies.firstOrNull { it.id !in existingIds }
        _state.update {
            it.copy(
                membershipForm =
                    GlobalMembershipFormState(
                        userId = account.userId,
                        selectedCompanyId = firstAvailable?.id,
                        businessTimezone = firstAvailable?.businessTimezone,
                    ),
            )
        }
    }

    fun onOpenEditMembershipForm(membership: GlobalMembershipItem) {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        val isLimitReached = isMembershipCompanyAtLimit(current, membership)
        _state.update {
            it.copy(
                membershipForm =
                    GlobalMembershipFormState(
                        userId = account.userId,
                        editingCompanyId = membership.companyId,
                        selectedCompanyId = membership.companyId,
                        fullName = membership.fullName,
                        position = membership.position.orEmpty(),
                        isPermanent = membership.isPermanent,
                        expiresAtInput = membership.expiresAt?.let(MembershipDateCodec::formatDisplay).orEmpty(),
                        businessTimezone = membership.businessTimezone,
                        initialExpiresAt = membership.expiresAt,
                        permissions = membership.tenantPermissions,
                        isExpiredMembership = membership.effectiveState == DerivedMembershipState.EXPIRED,
                        isEmployeeLimitReached = isLimitReached,
                    ),
            )
        }
    }

    fun onUpdateMembershipForm(transform: (GlobalMembershipFormState) -> GlobalMembershipFormState) {
        _state.update { current ->
            val form = current.membershipForm ?: return@update current
            val rawUpdated = transform(form)
            val updated =
                rawUpdated.let {
                    if (form.isTermLockedByEmployeeLimit) {
                        it.copy(
                            isPermanent = form.isPermanent,
                            expiresAtInput = form.expiresAtInput,
                            showExpiresAtError = form.showExpiresAtError,
                        )
                    } else if (!form.isEdit && it.selectedCompanyId != form.selectedCompanyId) {
                        it.copy(
                            businessTimezone =
                                current.companies.firstOrNull { c -> c.id == it.selectedCompanyId }?.businessTimezone,
                        )
                    } else {
                        it
                    }
                }
            current.copy(
                membershipForm =
                    updated.copy(
                        showFullNameError = if (updated.fullName != form.fullName) false else updated.showFullNameError,
                        showExpiresAtError =
                            when {
                                updated.isPermanent -> false
                                updated.expiresAtInput != form.expiresAtInput -> false
                                else -> updated.showExpiresAtError
                            },
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMembershipFormFieldBlur(field: MembershipFormField) {
        _state.update { current ->
            val form = current.membershipForm ?: return@update current
            current.copy(
                membershipForm =
                    when (field) {
                        MembershipFormField.FULL_NAME -> form.copy(showFullNameError = form.rawFullNameErrorRes != null)
                        MembershipFormField.EXPIRES_AT ->
                            form.copy(showExpiresAtError = form.rawExpiresAtErrorRes != null)
                        MembershipFormField.EMAIL -> form
                    },
            )
        }
    }

    fun onMembershipFormTogglePermission(
        permission: TenantPermission,
        enabled: Boolean,
    ) {
        onUpdateMembershipForm { form ->
            form.copy(
                permissions =
                    TenantPermissionCatalog.togglePermission(
                        current = form.permissions,
                        target = permission,
                        enabled = enabled,
                        grantablePermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                    ),
            )
        }
    }

    fun onMembershipFormApplyPreset(preset: TenantRolePreset) {
        onUpdateMembershipForm { form ->
            form.copy(
                permissions =
                    TenantPermissionCatalog.applyPreset(
                        preset,
                        TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                    ),
            )
        }
    }

    fun onDismissMembershipForm() {
        _state.update { it.copy(membershipForm = null) }
    }

    fun onSubmitMembershipForm() {
        val current = _state.value
        val form = current.membershipForm ?: return
        if (!current.canManageGlobalUsers || form.isSubmitting) return
        if (!form.isEdit &&
            (current.companiesLoadState !is CompaniesLoadState.Loaded || current.companies.isEmpty())
        ) {
            return
        }
        if (!form.isValid) {
            _state.update {
                it.copy(
                    membershipForm =
                        form.copy(
                            showFullNameError = form.rawFullNameErrorRes != null,
                            showExpiresAtError = form.rawExpiresAtErrorRes != null,
                        ),
                )
            }
            return
        }

        val expiresAt = if (form.isPermanent) null else MembershipDateCodec.parseOrNull(form.expiresAtInput)
        val createCompany =
            if (!form.isEdit) current.companies.firstOrNull { it.id == form.selectedCompanyId } else null
        val editCompany =
            if (form.isEdit) current.companies.firstOrNull { it.id == form.editingCompanyId } else null
        val isEditAtLimit =
            form.isEdit &&
                (form.isEmployeeLimitReached || editCompany?.isAtOrOverEmployeeLimit == true)
        val wouldReactivateExpiredByTerm =
            form.isEdit &&
                form.isExpiredMembership &&
                isEditAtLimit &&
                (
                    form.isPermanent ||
                        (expiresAt != null && expiresAt >= MembershipDateCodec.minAllowedDate(form.businessTimezone))
                )
        if ((!form.isEdit && createCompany?.isAtOrOverEmployeeLimit == true) || wouldReactivateExpiredByTerm) {
            _state.update {
                it.copy(membershipForm = form.copy(errorRes = Res.string.users_error_employee_limit_reached))
            }
            return
        }
        _state.update { it.copy(membershipForm = form.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            if (!form.isEdit) {
                val req =
                    CreateGlobalMembershipRequest(
                        companyId = form.selectedCompanyId!!,
                        fullName = form.fullName.trim(),
                        position = form.position.trim().takeIf { it.isNotEmpty() },
                        expiresAt = expiresAt,
                        tenantPermissions = form.permissions,
                        idempotencyKey = form.idempotencyKey,
                    )
                when (val res = createGlobalMembershipUseCase(form.userId, req)) {
                    is NetworkResult.Success -> {
                        _state.update {
                            it.copy(
                                membershipForm = null,
                                notices = it.notices + Notice.success(Res.string.users_notice_saved),
                            )
                        }
                        loadAccountDetail(form.userId)
                        loadFirstPage()
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapErrorToRes(res.error)
                        _state.update {
                            it.copy(
                                membershipForm = it.membershipForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            } else {
                val req =
                    UpdateGlobalMembershipRequest(
                        fullName = form.fullName.trim(),
                        position = form.position.trim(),
                        expiresAt = expiresAt,
                        clearExpiresAt = form.isPermanent,
                        tenantPermissions = form.permissions,
                    )
                when (val res = updateGlobalMembershipUseCase(form.userId, form.editingCompanyId!!, req)) {
                    is NetworkResult.Success -> {
                        _state.update {
                            it.copy(
                                membershipForm = null,
                                notices = it.notices + Notice.success(Res.string.users_notice_saved),
                            )
                        }
                        loadAccountDetail(form.userId)
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapErrorToRes(res.error)
                        _state.update {
                            it.copy(
                                membershipForm = it.membershipForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            }
        }
    }

    fun onOpenTransferMembershipDialog(membership: GlobalMembershipItem) {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        _state.update {
            it.copy(
                transferDialog =
                    GlobalTransferDialogState(
                        userId = account.userId,
                        companyId = membership.companyId,
                        sourceEmail = account.email,
                    ),
            )
        }
    }

    fun onTransferEmailChanged(targetEmail: String) {
        _state.update { current ->
            val dialog = current.transferDialog ?: return@update current
            current.copy(
                transferDialog =
                    dialog.copy(
                        targetEmail = targetEmail,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onDismissTransferDialog() {
        _state.update { it.copy(transferDialog = null) }
    }

    fun onSubmitTransfer() {
        val current = _state.value
        val dialog = current.transferDialog ?: return
        if (!current.canManageGlobalUsers || !dialog.isValid || dialog.isSubmitting) return

        _state.update { it.copy(transferDialog = dialog.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            val req =
                TransferMembershipRequest(
                    targetEmail = UserEmailNormalizer.normalize(dialog.targetEmail),
                    idempotencyKey = dialog.idempotencyKey,
                )
            when (val res = transferGlobalMembershipUseCase(dialog.userId, dialog.companyId, req)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            transferDialog = null,
                            notices = it.notices + Notice.success(Res.string.users_notice_transferred),
                        )
                    }
                    loadAccountDetail(dialog.userId)
                    loadFirstPage()
                }

                is NetworkResult.Failure -> {
                    val errRes = mapErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            transferDialog = it.transferDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    fun onSuspendMembership(membership: GlobalMembershipItem) {
        val current = _state.value
        val userId = current.selectedAccount?.userId ?: return
        if (!current.canManageGlobalUsers || current.isMutating) return
        _state.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (val res = suspendGlobalMembershipUseCase(userId, membership.companyId)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.success(Res.string.users_notice_suspended),
                        )
                    }
                    loadAccountDetail(userId)
                }

                is NetworkResult.Failure -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                        )
                    }
                }
            }
        }
    }

    fun onResumeMembership(membership: GlobalMembershipItem) {
        val current = _state.value
        val userId = current.selectedAccount?.userId ?: return
        if (!current.canManageGlobalUsers || current.isMutating) return
        if (isMembershipCompanyAtLimit(current, membership)) {
            _state.update {
                it.copy(notices = it.notices + Notice.error(Res.string.users_error_employee_limit_reached))
            }
            return
        }
        _state.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (val res = resumeGlobalMembershipUseCase(userId, membership.companyId)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.success(Res.string.users_notice_resumed),
                        )
                    }
                    loadAccountDetail(userId)
                }

                is NetworkResult.Failure -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                        )
                    }
                }
            }
        }
    }

    fun onRequestRemoveMembership(membership: GlobalMembershipItem) {
        val current = _state.value
        val userId = current.selectedAccount?.userId ?: return
        if (!current.canManageGlobalUsers) return
        _state.update {
            it.copy(confirmDialog = GlobalConfirmDialogState.RemoveMembership(userId, membership))
        }
    }

    // SupportGrant management
    fun onOpenCreateSupportGrantForm() {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        if (current.companiesLoadState is CompaniesLoadState.Error) {
            onRetryLoadCompanies()
        }
        val firstCompanyId = current.companies.firstOrNull()?.id
        _state.update {
            it.copy(
                supportGrantForm =
                    SupportGrantFormState(
                        userId = account.userId,
                        selectedCompanyId = firstCompanyId,
                    ),
            )
        }
    }

    fun onOpenEditSupportGrantForm(grant: GlobalSupportGrantItem) {
        val current = _state.value
        val account = current.selectedAccount ?: return
        if (!current.canManageGlobalUsers) return
        _state.update {
            it.copy(
                supportGrantForm =
                    SupportGrantFormState(
                        userId = account.userId,
                        editingGrantId = grant.grantId,
                        selectedCompanyId = grant.companyId,
                        mode = grant.mode,
                        supportPermissions = grant.supportPermissions,
                        ticketReference = grant.ticketReference.orEmpty(),
                        allowBillingOverride = grant.allowBillingOverride,
                        isPermanent = grant.isPermanent,
                        expiresAtInput = grant.expiresAt?.let(MembershipDateCodec::formatDisplayUtc).orEmpty(),
                    ),
            )
        }
    }

    fun onUpdateSupportGrantForm(transform: (SupportGrantFormState) -> SupportGrantFormState) {
        _state.update { current ->
            val form = current.supportGrantForm ?: return@update current
            current.copy(
                supportGrantForm =
                    transform(form).copy(
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onToggleSupportPermission(
        permission: SupportPermission,
        enabled: Boolean,
    ) {
        onUpdateSupportGrantForm { form ->
            val next = form.supportPermissions.toMutableSet()
            if (enabled) next.add(permission) else next.remove(permission)
            form.copy(supportPermissions = next)
        }
    }

    fun onToggleAllowBillingOverride(enabled: Boolean) {
        if (!_state.value.canAllowBillingOverride) return
        onUpdateSupportGrantForm { it.copy(allowBillingOverride = enabled) }
    }

    fun onDismissSupportGrantForm() {
        _state.update { it.copy(supportGrantForm = null) }
    }

    fun onSubmitSupportGrantForm() {
        val current = _state.value
        val form = current.supportGrantForm ?: return
        if (!current.canManageGlobalUsers || !form.isValid || form.isSubmitting) return

        val expiresAt =
            if (form.isPermanent) null else MembershipDateCodec.parseOptionalUtcInstantEndOfDay(form.expiresAtInput)
        val allowBilling = if (current.canAllowBillingOverride) form.allowBillingOverride else false
        _state.update { it.copy(supportGrantForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            if (!form.isEdit) {
                val req =
                    CreateSupportGrantRequest(
                        companyId = form.selectedCompanyId!!,
                        mode = form.mode,
                        supportPermissions = form.supportPermissions,
                        ticketReference = form.ticketReference.trim().takeIf { it.isNotEmpty() },
                        allowBillingOverride = allowBilling,
                        expiresAt = expiresAt,
                        idempotencyKey = form.idempotencyKey,
                    )
                when (val res = createSupportGrantUseCase(form.userId, req)) {
                    is NetworkResult.Success -> {
                        _state.update {
                            it.copy(
                                supportGrantForm = null,
                                notices = it.notices + Notice.success(Res.string.users_notice_grant_saved),
                            )
                        }
                        loadAccountDetail(form.userId)
                        loadFirstPage()
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapErrorToRes(res.error)
                        _state.update {
                            it.copy(
                                supportGrantForm = it.supportGrantForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            } else {
                val req =
                    UpdateSupportGrantRequest(
                        mode = form.mode,
                        supportPermissions = form.supportPermissions,
                        ticketReference = form.ticketReference.trim(),
                        allowBillingOverride = if (current.canAllowBillingOverride) form.allowBillingOverride else null,
                        expiresAt = expiresAt,
                        clearExpiresAt = form.isPermanent,
                    )
                when (val res = updateSupportGrantUseCase(form.userId, form.editingGrantId!!, req)) {
                    is NetworkResult.Success -> {
                        _state.update {
                            it.copy(
                                supportGrantForm = null,
                                notices = it.notices + Notice.success(Res.string.users_notice_grant_saved),
                            )
                        }
                        loadAccountDetail(form.userId)
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapErrorToRes(res.error)
                        _state.update {
                            it.copy(
                                supportGrantForm = it.supportGrantForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            }
        }
    }

    fun onRequestRevokeSupportGrant(grant: GlobalSupportGrantItem) {
        val current = _state.value
        val userId = current.selectedAccount?.userId ?: return
        if (!current.canManageGlobalUsers) return
        _state.update {
            it.copy(confirmDialog = GlobalConfirmDialogState.RevokeSupportGrant(userId, grant))
        }
    }

    fun onDismissConfirmDialog() {
        _state.update { it.copy(confirmDialog = null) }
    }

    fun onConfirmAction() {
        val current = _state.value
        val dialog = current.confirmDialog ?: return
        if (!current.canManageGlobalUsers || current.isMutating) return
        _state.update { it.copy(isMutating = true) }
        viewModelScope.launch {
            when (dialog) {
                is GlobalConfirmDialogState.RemoveMembership -> {
                    when (val res = deleteGlobalMembershipUseCase(dialog.userId, dialog.membership.companyId)) {
                        is NetworkResult.Success -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.success(Res.string.users_notice_removed),
                                )
                            }
                            loadAccountDetail(dialog.userId)
                            loadFirstPage()
                        }

                        is NetworkResult.Failure -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                                )
                            }
                        }
                    }
                }

                is GlobalConfirmDialogState.RevokeSupportGrant -> {
                    when (val res = revokeSupportGrantUseCase(dialog.userId, dialog.grant.grantId)) {
                        is NetworkResult.Success -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.success(Res.string.users_notice_grant_revoked),
                                )
                            }
                            loadAccountDetail(dialog.userId)
                            loadFirstPage()
                        }

                        is NetworkResult.Failure -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.error(mapErrorToRes(res.error)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun onNoticeConsumed(noticeId: Long) {
        _state.update { state ->
            state.copy(notices = state.notices.filterNot { it.id == noticeId })
        }
    }

    private fun loadCompaniesPicker() {
        viewModelScope.launch {
            when (val res = getVendorCompaniesUseCase()) {
                is NetworkResult.Success -> {
                    applyLoadedCompanies(res.data, CompaniesLoadState.Loaded(isDegradedToMemberCompanies = false))
                }

                is NetworkResult.Failure -> {
                    // Fallback to memberCompanies when user has GLOBAL_USERS_MANAGE without COMPANIES_MONITOR
                    if (memberCompaniesFallback.isNotEmpty()) {
                        applyLoadedCompanies(
                            memberCompaniesFallback,
                            CompaniesLoadState.Loaded(isDegradedToMemberCompanies = true),
                        )
                    } else {
                        _state.update { current ->
                            if (current.companies.isNotEmpty()) {
                                current.copy(
                                    companiesLoadState =
                                        CompaniesLoadState.Loaded(isDegradedToMemberCompanies = true),
                                )
                            } else {
                                current.copy(companiesLoadState = CompaniesLoadState.Error)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyLoadedCompanies(
        loaded: List<CompanyPickerItem>,
        loadState: CompaniesLoadState,
    ) {
        val loadedIds = loaded.map { it.id }.toSet()
        val firstCompany = loaded.firstOrNull { !it.isAtOrOverEmployeeLimit } ?: loaded.firstOrNull()
        _state.update { current ->
            val existingMemberCompanyIds =
                current.selectedAccount
                    ?.memberships
                    ?.map { it.companyId }
                    ?.toSet()
                    .orEmpty()
            val nextCreateForm =
                current.createAccountForm?.let { form ->
                    if (!form.includeInitialMembership) {
                        form
                    } else {
                        val currentSel = loaded.firstOrNull { it.id == form.selectedCompanyId }
                        val resolved = currentSel ?: firstCompany
                        form.copy(
                            selectedCompanyId = resolved?.id,
                            selectedCompanyTimezone = resolved?.businessTimezone,
                        )
                    }
                }
            val nextMembershipForm =
                current.membershipForm?.let { form ->
                    if (form.isEdit) {
                        form
                    } else {
                        val currentSel = loaded.firstOrNull { it.id == form.selectedCompanyId }
                        val resolved =
                            currentSel
                                ?: loaded.firstOrNull {
                                    it.id !in existingMemberCompanyIds && !it.isAtOrOverEmployeeLimit
                                }
                                ?: loaded.firstOrNull { it.id !in existingMemberCompanyIds }
                        form.copy(
                            selectedCompanyId = resolved?.id,
                            businessTimezone = resolved?.businessTimezone,
                        )
                    }
                }
            val nextSupportGrantForm =
                current.supportGrantForm?.let { form ->
                    if (form.isEdit) {
                        form
                    } else {
                        val currentSel = form.selectedCompanyId
                        if (currentSel == null || currentSel !in loadedIds) {
                            form.copy(selectedCompanyId = firstCompany?.id)
                        } else {
                            form
                        }
                    }
                }
            current.copy(
                companies = loaded,
                companiesLoadState = loadState,
                createAccountForm = nextCreateForm,
                membershipForm = nextMembershipForm,
                supportGrantForm = nextSupportGrantForm,
            )
        }
    }

    private fun loadFirstPage() {
        listJob?.cancel()
        nextPageJob?.cancel()
        val generation = ++listGeneration
        val current = _state.value
        val query =
            GlobalUsersQuery(
                search = current.searchQuery.trim(),
                accountStatus = current.accountStatusFilter,
                firstLogin = current.firstLoginFilter,
                scope = current.scopeFilter,
                sort = current.sort,
                limit = DEFAULT_PAGE_LIMIT,
                cursor = null,
            )
        _state.update {
            it.copy(
                isInitialLoading = true,
                initialLoadError = false,
                isLoadingNextPage = false,
                paginationError = false,
            )
        }
        listJob =
            viewModelScope.launch {
                val res = getGlobalUsersUseCase(query)
                if (generation != listGeneration) return@launch
                when (res) {
                    is NetworkResult.Success -> {
                        val page = res.data
                        _state.update {
                            it.copy(
                                isInitialLoading = false,
                                initialLoadError = false,
                                items = page.items.distinctBy { item -> item.userId },
                                nextCursor = page.nextCursor,
                                hasMore = page.hasMore,
                                paginationError = false,
                            )
                        }
                    }

                    is NetworkResult.Failure -> {
                        _state.update {
                            it.copy(
                                isInitialLoading = false,
                                initialLoadError = true,
                            )
                        }
                    }
                }
            }
    }

    private fun requestNextPage(cursor: String) {
        val generation = listGeneration
        val current = _state.value
        val query =
            GlobalUsersQuery(
                search = current.searchQuery.trim(),
                accountStatus = current.accountStatusFilter,
                firstLogin = current.firstLoginFilter,
                scope = current.scopeFilter,
                sort = current.sort,
                limit = DEFAULT_PAGE_LIMIT,
                cursor = cursor,
            )
        _state.update { it.copy(isLoadingNextPage = true, paginationError = false) }
        nextPageJob =
            viewModelScope.launch {
                val res = getGlobalUsersUseCase(query)
                if (generation != listGeneration) return@launch
                when (res) {
                    is NetworkResult.Success -> {
                        val page = res.data
                        _state.update { state ->
                            val combined = (state.items + page.items).distinctBy { it.userId }
                            state.copy(
                                isLoadingNextPage = false,
                                paginationError = false,
                                items = combined,
                                nextCursor = page.nextCursor,
                                hasMore = page.hasMore,
                            )
                        }
                    }

                    is NetworkResult.Failure -> {
                        val parsed = UsersErrorParser.parse(res.error)
                        if (parsed.code == UsersErrorCode.INVALID_PAGINATION_CURSOR) {
                            _state.update { it.copy(nextCursor = null, isLoadingNextPage = false) }
                            loadFirstPage()
                        } else {
                            _state.update {
                                it.copy(
                                    isLoadingNextPage = false,
                                    paginationError = true,
                                    notices = it.notices + Notice.error(parsed.toStringResource()),
                                )
                            }
                        }
                    }
                }
            }
    }

    private fun loadAccountDetail(userId: String) {
        detailJob?.cancel()
        _state.update { it.copy(isDetailLoading = true, detailError = false) }
        detailJob =
            viewModelScope.launch {
                when (val res = getGlobalUserDetailUseCase(userId)) {
                    is NetworkResult.Success -> {
                        if (_state.value.selectedUserId == userId) {
                            _state.update {
                                it.copy(
                                    isDetailLoading = false,
                                    detailError = false,
                                    selectedAccount = res.data,
                                )
                            }
                        }
                    }

                    is NetworkResult.Failure -> {
                        if (_state.value.selectedUserId == userId) {
                            val parsed = UsersErrorParser.parse(res.error)
                            val isNotFound =
                                parsed.code == UsersErrorCode.USER_NOT_FOUND ||
                                    (res.error as? NetworkError.Http)?.statusCode == 404
                            if (isNotFound) {
                                _state.update {
                                    it.copy(
                                        selectedUserId = null,
                                        selectedAccount = null,
                                        isDetailLoading = false,
                                        detailError = false,
                                        notices = it.notices + Notice.info(Res.string.users_notice_user_not_found),
                                    )
                                }
                            } else {
                                _state.update { it.copy(isDetailLoading = false, detailError = true) }
                            }
                        }
                    }
                }
            }
    }

    private fun loadUserHistory(userId: String) {
        historyJob?.cancel()
        _state.update { it.copy(isHistoryLoading = true, historyError = false) }
        historyJob =
            viewModelScope.launch {
                when (val res = getGlobalUserHistoryUseCase(userId)) {
                    is NetworkResult.Success -> {
                        if (_state.value.selectedUserId == userId) {
                            _state.update {
                                it.copy(
                                    isHistoryLoading = false,
                                    historyError = false,
                                    historyEvents = res.data.items,
                                )
                            }
                        }
                    }

                    is NetworkResult.Failure -> {
                        if (_state.value.selectedUserId == userId) {
                            _state.update { it.copy(isHistoryLoading = false, historyError = true) }
                        }
                    }
                }
            }
    }

    private fun isMembershipCompanyAtLimit(
        state: GlobalUsersState,
        membership: GlobalMembershipItem,
    ): Boolean =
        membership.isAtOrOverEmployeeLimit ||
            (
                membership.maxEmployees == null &&
                    state.companies.firstOrNull { it.id == membership.companyId }?.isAtOrOverEmployeeLimit == true
            )

    private fun mapErrorToRes(error: NetworkError) = UsersErrorParser.parse(error).toStringResource()

    companion object {
        const val DEFAULT_SEARCH_DEBOUNCE_MS = 400L
        const val DEFAULT_PAGE_LIMIT = 50
    }
}
