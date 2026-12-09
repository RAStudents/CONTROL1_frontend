package studio.acmenra.control.feature.users.presentation.company

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_error_employee_limit_reached
import studio.acmenra.control.core.ui.generated.resources.users_notice_attached_existing
import studio.acmenra.control.core.ui.generated.resources.users_notice_created_new
import studio.acmenra.control.core.ui.generated.resources.users_notice_removed
import studio.acmenra.control.core.ui.generated.resources.users_notice_resumed
import studio.acmenra.control.core.ui.generated.resources.users_notice_saved
import studio.acmenra.control.core.ui.generated.resources.users_notice_suspended
import studio.acmenra.control.core.ui.generated.resources.users_notice_transferred
import studio.acmenra.control.core.ui.generated.resources.users_notice_user_not_found
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyRoleFilter
import studio.acmenra.control.feature.users.domain.model.CompanyStateFilter
import studio.acmenra.control.feature.users.domain.model.CompanyUsersFilter
import studio.acmenra.control.feature.users.domain.model.CreateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.GrantTermFilter
import studio.acmenra.control.feature.users.domain.model.MembershipCreationOutcome
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.MembershipTermFilter
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.UsersErrorParser
import studio.acmenra.control.feature.users.domain.usecase.CreateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyMemberHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferCompanyMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateCompanyMemberUseCase
import studio.acmenra.control.feature.users.presentation.components.generateUsersIdempotencyKey
import studio.acmenra.control.feature.users.presentation.components.toStringResource

class CompanyUsersViewModel(
    initialCompanyId: String,
    initialUserId: String? = null,
    private val observeTenantContextUseCase: ObserveTenantContextUseCase,
    private val getCompanyUsersUseCase: GetCompanyUsersUseCase,
    private val createCompanyMemberUseCase: CreateCompanyMemberUseCase,
    private val updateCompanyMemberUseCase: UpdateCompanyMemberUseCase,
    private val transferCompanyMembershipUseCase: TransferCompanyMembershipUseCase,
    private val suspendCompanyMemberUseCase: SuspendCompanyMemberUseCase,
    private val resumeCompanyMemberUseCase: ResumeCompanyMemberUseCase,
    private val deleteCompanyMemberUseCase: DeleteCompanyMemberUseCase,
    private val getCompanyMemberHistoryUseCase: GetCompanyMemberHistoryUseCase,
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            CompanyUsersState(
                companyId = initialCompanyId,
                selectedUserId = initialUserId,
            ),
        )
    val state: StateFlow<CompanyUsersState> = _state.asStateFlow()

    private var loadGeneration: Long = 0L
    private var loadJob: Job? = null
    private var historyJob: Job? = null
    private var lastAppliedInitialUserId: String? = initialUserId
    private var pendingDeepLinkUserId: String? = initialUserId

    init {
        viewModelScope.launch {
            observeTenantContextUseCase().collect { tenantState ->
                if (tenantState is TenantContextState.Authorized &&
                    tenantState.context.companyId == _state.value.companyId
                ) {
                    val perms = tenantState.context.effectiveTenantPermissions
                    val canRead = TenantPermission.USERS_READ in perms
                    val canManage = canRead && TenantPermission.USERS_MANAGE in perms
                    val canReadAudit =
                        canRead &&
                            TenantPermission.AUDIT_READ in perms
                    _state.update { current ->
                        current.copy(
                            currentUserId = tenantState.context.userId,
                            grantablePermissions = perms,
                            canManageUsers = canManage,
                            canReadAudit = canReadAudit,
                            members = if (!canRead) emptyList() else current.members,
                            activeSupportGrants = if (!canRead) emptyList() else current.activeSupportGrants,
                            selectedUserId = if (!canRead) null else current.selectedUserId,
                            detailTab = if (!canReadAudit) CompanyDetailTab.PROFILE else current.detailTab,
                            historyEvents = if (!canReadAudit) emptyList() else current.historyEvents,
                            memberForm = if (!canManage) null else current.memberForm,
                            transferDialog = if (!canManage) null else current.transferDialog,
                            confirmDialog = if (!canManage) null else current.confirmDialog,
                        )
                    }
                }
            }
        }
        loadCompanyUsers(forceRefresh = false)
    }

    fun onCompanyChanged(
        newCompanyId: String,
        initialUserId: String? = null,
    ) {
        if (newCompanyId == _state.value.companyId) {
            if (initialUserId != lastAppliedInitialUserId) {
                lastAppliedInitialUserId = initialUserId
                if (initialUserId == null) {
                    pendingDeepLinkUserId = null
                    onSelectMember(null)
                } else {
                    val currentMembers = _state.value.members
                    if (currentMembers.isNotEmpty() && !_state.value.isLoading) {
                        if (currentMembers.any { it.userId == initialUserId }) {
                            pendingDeepLinkUserId = null
                            onSelectMember(initialUserId)
                        } else {
                            pendingDeepLinkUserId = null
                            onSelectMember(null)
                            _state.update {
                                it.copy(notices = it.notices + Notice.info(Res.string.users_notice_user_not_found))
                            }
                        }
                    } else {
                        pendingDeepLinkUserId = initialUserId
                        onSelectMember(initialUserId)
                    }
                }
            }
            return
        }
        lastAppliedInitialUserId = initialUserId
        pendingDeepLinkUserId = initialUserId
        loadJob?.cancel()
        historyJob?.cancel()
        _state.update { current ->
            CompanyUsersState(
                companyId = newCompanyId,
                selectedUserId = initialUserId,
                currentUserId = current.currentUserId,
                grantablePermissions = current.grantablePermissions,
                canManageUsers = current.canManageUsers,
                canReadAudit = current.canReadAudit,
            )
        }
        loadCompanyUsers(forceRefresh = true)
    }

    fun onRetryLoad() {
        loadCompanyUsers(forceRefresh = true)
    }

    fun onTabSelected(tab: CompanyUsersTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun onDetailTabSelected(tab: CompanyDetailTab) {
        val current = _state.value
        if (tab == CompanyDetailTab.HISTORY && !current.canReadAudit) return
        _state.update { it.copy(detailTab = tab) }
        if (tab == CompanyDetailTab.HISTORY) {
            current.selectedUserId?.let(::loadMemberHistory)
        }
    }

    fun onSelectMember(userId: String?) {
        pendingDeepLinkUserId = null
        _state.update {
            it.copy(
                selectedUserId = userId,
                historyEvents = emptyList(),
                historyError = false,
            )
        }
        if (userId != null && _state.value.detailTab == CompanyDetailTab.HISTORY && _state.value.canReadAudit) {
            loadMemberHistory(userId)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(filter = it.filter.copy(searchQuery = query)) }
    }

    fun onStateFilterChanged(stateFilter: CompanyStateFilter) {
        _state.update { it.copy(filter = it.filter.copy(state = stateFilter)) }
    }

    fun onFirstLoginFilterChanged(firstLoginFilter: FirstLoginFilter) {
        _state.update { it.copy(filter = it.filter.copy(firstLogin = firstLoginFilter)) }
    }

    fun onRoleFilterChanged(roleFilter: CompanyRoleFilter) {
        _state.update { it.copy(filter = it.filter.copy(role = roleFilter)) }
    }

    fun onTermFilterChanged(termFilter: MembershipTermFilter) {
        _state.update { it.copy(filter = it.filter.copy(term = termFilter)) }
    }

    fun onResetFilters() {
        _state.update { it.copy(filter = CompanyUsersFilter()) }
    }

    fun onGrantsSearchChanged(query: String) {
        _state.update { it.copy(grantsFilter = it.grantsFilter.copy(searchQuery = query)) }
    }

    fun onGrantsTermFilterChanged(termFilter: GrantTermFilter) {
        _state.update { it.copy(grantsFilter = it.grantsFilter.copy(term = termFilter)) }
    }

    fun onOpenAddMemberForm() {
        val current = _state.value
        if (!current.canManageUsers) return
        if (current.isAtOrOverEmployeeLimit) {
            _state.update {
                it.copy(notices = it.notices + Notice.error(Res.string.users_error_employee_limit_reached))
            }
            return
        }
        val defaultPerms =
            TenantPermissionCatalog.applyPreset(TenantRolePreset.OBSERVER, current.grantablePermissions)
        _state.update {
            it.copy(
                memberForm =
                    CompanyMemberFormState(
                        permissions = defaultPerms,
                        initialPermissions = defaultPerms,
                        businessTimezone = current.businessTimezone,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onOpenEditMemberForm(member: CompanyMemberItem) {
        val current = _state.value
        if (!current.canManageUsers) return
        val isSelf = current.currentUserId != null && current.currentUserId == member.userId
        val lockedExisting = member.tenantPermissions - current.grantablePermissions
        val formattedDate = member.expiresAt?.let(MembershipDateCodec::formatDisplay).orEmpty()
        _state.update {
            it.copy(
                memberForm =
                    CompanyMemberFormState(
                        editingUserId = member.userId,
                        isSelf = isSelf,
                        manualState = member.manualState,
                        email = member.email,
                        fullName = member.fullName,
                        position = member.position.orEmpty(),
                        isPermanent = member.isPermanent,
                        expiresAtInput = formattedDate,
                        permissions = member.tenantPermissions,
                        lockedExistingPermissions = lockedExisting,
                        businessTimezone = current.businessTimezone,
                        initialFullName = member.fullName,
                        initialPosition = member.position.orEmpty(),
                        initialIsPermanent = member.isPermanent,
                        initialExpiresAt = member.expiresAt,
                        initialPermissions = member.tenantPermissions,
                        isExpiredMembership = member.effectiveState == DerivedMembershipState.EXPIRED,
                        isEmployeeLimitReached = current.isAtOrOverEmployeeLimit,
                    ),
            )
        }
    }

    fun onMemberFormEmailChanged(email: String) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            current.copy(
                memberForm =
                    form.copy(
                        email = email,
                        showEmailError = false,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormFullNameChanged(fullName: String) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            current.copy(
                memberForm =
                    form.copy(
                        fullName = fullName,
                        showFullNameError = false,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormPositionChanged(position: String) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            current.copy(
                memberForm =
                    form.copy(
                        position = position,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormPermanentChanged(isPermanent: Boolean) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            if (!form.termEnabled) return@update current
            current.copy(
                memberForm =
                    form.copy(
                        isPermanent = isPermanent,
                        expiresAtInput = if (isPermanent) "" else form.expiresAtInput,
                        showExpiresAtError = if (isPermanent) false else form.showExpiresAtError,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormExpiresAtChanged(input: String) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            if (!form.termEnabled) return@update current
            current.copy(
                memberForm =
                    form.copy(
                        expiresAtInput = input,
                        showExpiresAtError = false,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormFieldBlur(field: MembershipFormField) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            current.copy(
                memberForm =
                    when (field) {
                        MembershipFormField.EMAIL -> form.copy(showEmailError = form.rawEmailErrorRes != null)
                        MembershipFormField.FULL_NAME -> form.copy(showFullNameError = form.rawFullNameErrorRes != null)
                        MembershipFormField.EXPIRES_AT ->
                            form.copy(showExpiresAtError = form.rawExpiresAtErrorRes != null)
                    },
            )
        }
    }

    fun onMemberFormApplyPreset(preset: TenantRolePreset) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            if (form.isSelf) return@update current
            if (preset != TenantRolePreset.CUSTOM &&
                preset !in TenantPermissionCatalog.availablePresets(current.grantablePermissions)
            ) {
                return@update current
            }
            val nextPerms =
                TenantPermissionCatalog.applyPreset(
                    preset = preset,
                    grantablePermissions = current.grantablePermissions,
                    lockedExistingPermissions = form.lockedExistingPermissions,
                )
            current.copy(
                memberForm =
                    form.copy(
                        permissions = nextPerms,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onMemberFormTogglePermission(
        permission: TenantPermission,
        enabled: Boolean,
    ) {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            if (form.isSelf) return@update current
            val nextPerms =
                TenantPermissionCatalog.togglePermission(
                    current = form.permissions,
                    target = permission,
                    enabled = enabled,
                    grantablePermissions = current.grantablePermissions,
                )
            current.copy(
                memberForm =
                    form.copy(
                        permissions = nextPerms,
                        errorRes = null,
                        idempotencyKey = generateUsersIdempotencyKey(),
                    ),
            )
        }
    }

    fun onDismissMemberForm() {
        _state.update { it.copy(memberForm = null) }
    }

    fun onSubmitMemberForm() {
        val current = _state.value
        val form = current.memberForm ?: return
        if (!current.canManageUsers || form.isSubmitting) return
        if (!form.isValid) {
            _state.update {
                it.copy(
                    memberForm =
                        form.copy(
                            showEmailError = form.rawEmailErrorRes != null,
                            showFullNameError = form.rawFullNameErrorRes != null,
                            showExpiresAtError = form.rawExpiresAtErrorRes != null,
                        ),
                )
            }
            return
        }

        val expiresAt = if (form.isPermanent) null else MembershipDateCodec.parseOrNull(form.expiresAtInput)
        val wouldReactivateExpiredByTerm =
            form.isEdit &&
                !form.isSelf &&
                form.isExpiredMembership &&
                current.isAtOrOverEmployeeLimit &&
                (
                    form.isPermanent ||
                        (expiresAt != null && expiresAt >= MembershipDateCodec.minAllowedDate(current.businessTimezone))
                )
        if ((!form.isEdit && current.isAtOrOverEmployeeLimit) || wouldReactivateExpiredByTerm) {
            _state.update {
                it.copy(memberForm = form.copy(errorRes = Res.string.users_error_employee_limit_reached))
            }
            return
        }
        _state.update { it.copy(memberForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            if (!form.isEdit) {
                val req =
                    CreateCompanyMemberRequest(
                        email = UserEmailNormalizer.normalize(form.email),
                        fullName = form.fullName.trim(),
                        position = form.position.trim().takeIf { it.isNotEmpty() },
                        expiresAt = expiresAt,
                        tenantPermissions = form.permissions,
                        idempotencyKey = form.idempotencyKey,
                    )
                when (val res = createCompanyMemberUseCase(current.companyId, req)) {
                    is NetworkResult.Success -> {
                        val noticeRes =
                            if (res.data.outcome == MembershipCreationOutcome.ATTACHED_EXISTING) {
                                Res.string.users_notice_attached_existing
                            } else {
                                Res.string.users_notice_created_new
                            }
                        _state.update {
                            it.copy(
                                memberForm = null,
                                selectedUserId = res.data.member.userId,
                                notices = it.notices + Notice.success(noticeRes),
                            )
                        }
                        loadCompanyUsers(forceRefresh = true)
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapFailureToStringRes(res.error)
                        _state.update {
                            it.copy(
                                memberForm = it.memberForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            } else {
                val targetUserId = form.editingUserId!!
                val req =
                    if (form.isSelf) {
                        UpdateCompanyMemberRequest(
                            fullName = form.fullName.trim(),
                            position = form.position.trim(),
                            expiresAt = null,
                            clearExpiresAt = false,
                            tenantPermissions = null,
                        )
                    } else {
                        UpdateCompanyMemberRequest(
                            fullName = form.fullName.trim(),
                            position = form.position.trim(),
                            expiresAt = expiresAt,
                            clearExpiresAt = form.isPermanent,
                            tenantPermissions = form.permissions,
                        )
                    }
                when (val res = updateCompanyMemberUseCase(current.companyId, targetUserId, req)) {
                    is NetworkResult.Success -> {
                        _state.update {
                            it.copy(
                                memberForm = null,
                                notices = it.notices + Notice.success(Res.string.users_notice_saved),
                            )
                        }
                        loadCompanyUsers(forceRefresh = true)
                    }

                    is NetworkResult.Failure -> {
                        val errRes = mapFailureToStringRes(res.error)
                        _state.update {
                            it.copy(
                                memberForm = it.memberForm?.copy(isSubmitting = false, errorRes = errRes),
                            )
                        }
                    }
                }
            }
        }
    }

    fun onOpenTransferDialog(member: CompanyMemberItem) {
        val current = _state.value
        if (!current.canManageUsers) return
        if (current.currentUserId != null && current.currentUserId == member.userId) return
        if (member.manualState == MembershipManualState.SUSPENDED) return
        _state.update {
            it.copy(
                transferDialog =
                    TransferMembershipDialogState(
                        userId = member.userId,
                        sourceEmail = member.email,
                    ),
            )
        }
    }

    fun onRequestTransferFromForm() {
        val current = _state.value
        val form = current.memberForm ?: return
        if (!current.canManageUsers || !form.canTransferFromForm || form.isSubmitting) return
        if (form.hasUnsavedChanges) {
            _state.update {
                it.copy(memberForm = form.copy(showDiscardForTransferConfirm = true))
            }
        } else {
            openTransferFromForm(current, form)
        }
    }

    fun onDismissDiscardForTransferConfirm() {
        _state.update { current ->
            val form = current.memberForm ?: return@update current
            current.copy(memberForm = form.copy(showDiscardForTransferConfirm = false))
        }
    }

    fun onConfirmDiscardForTransfer() {
        val current = _state.value
        val form = current.memberForm ?: return
        if (!current.canManageUsers || !form.canTransferFromForm) return
        openTransferFromForm(current, form)
    }

    private fun openTransferFromForm(
        current: CompanyUsersState,
        form: CompanyMemberFormState,
    ) {
        val userId = form.editingUserId ?: return
        val memberEmail =
            current.members.firstOrNull { it.userId == userId }?.email ?: form.email
        _state.update {
            it.copy(
                memberForm = null,
                transferDialog =
                    TransferMembershipDialogState(
                        userId = userId,
                        sourceEmail = memberEmail,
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
                        showTargetEmailError = false,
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
        if (!current.canManageUsers || dialog.isSubmitting) return
        if (!dialog.isValid) {
            _state.update {
                it.copy(
                    transferDialog = dialog.copy(showTargetEmailError = dialog.rawTargetEmailErrorRes != null),
                )
            }
            return
        }

        _state.update { it.copy(transferDialog = dialog.copy(isSubmitting = true, errorRes = null)) }
        viewModelScope.launch {
            val req =
                TransferMembershipRequest(
                    targetEmail = UserEmailNormalizer.normalize(dialog.targetEmail),
                    idempotencyKey = dialog.idempotencyKey,
                )
            when (val res = transferCompanyMembershipUseCase(current.companyId, dialog.userId, req)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            transferDialog = null,
                            selectedUserId = res.data.userId,
                            notices = it.notices + Notice.success(Res.string.users_notice_transferred),
                        )
                    }
                    loadCompanyUsers(forceRefresh = true)
                }

                is NetworkResult.Failure -> {
                    val errRes = mapFailureToStringRes(res.error)
                    _state.update {
                        it.copy(
                            transferDialog = it.transferDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    fun onRequestSuspend(member: CompanyMemberItem) {
        val current = _state.value
        if (!current.canManageUsers) return
        if (current.currentUserId != null && current.currentUserId == member.userId) return
        _state.update {
            it.copy(
                confirmDialog =
                    CompanyConfirmDialogState.Suspend(
                        member = member,
                        hasOtherAccessOrigins = member.hasAdditionalAccessOrigins,
                    ),
            )
        }
    }

    fun onRequestRemove(member: CompanyMemberItem) {
        val current = _state.value
        if (!current.canManageUsers) return
        if (current.currentUserId != null && current.currentUserId == member.userId) return
        _state.update {
            it.copy(
                confirmDialog =
                    CompanyConfirmDialogState.Remove(
                        member = member,
                        hasOtherAccessOrigins = member.hasAdditionalAccessOrigins,
                    ),
            )
        }
    }

    fun onDismissConfirmDialog() {
        _state.update { it.copy(confirmDialog = null) }
    }

    fun onConfirmAction() {
        val current = _state.value
        val dialog = current.confirmDialog ?: return
        if (!current.canManageUsers || current.isMutating) return
        _state.update { it.copy(isMutating = true) }

        viewModelScope.launch {
            when (dialog) {
                is CompanyConfirmDialogState.Suspend -> {
                    when (val res = suspendCompanyMemberUseCase(current.companyId, dialog.member.userId)) {
                        is NetworkResult.Success -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.success(Res.string.users_notice_suspended),
                                )
                            }
                            loadCompanyUsers(forceRefresh = true)
                        }

                        is NetworkResult.Failure -> {
                            val errRes = mapFailureToStringRes(res.error)
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.error(errRes),
                                )
                            }
                        }
                    }
                }

                is CompanyConfirmDialogState.Remove -> {
                    when (val res = deleteCompanyMemberUseCase(current.companyId, dialog.member.userId)) {
                        is NetworkResult.Success -> {
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    selectedUserId =
                                        if (it.selectedUserId == dialog.member.userId) null else it.selectedUserId,
                                    notices = it.notices + Notice.success(Res.string.users_notice_removed),
                                )
                            }
                            loadCompanyUsers(forceRefresh = true)
                        }

                        is NetworkResult.Failure -> {
                            val errRes = mapFailureToStringRes(res.error)
                            _state.update {
                                it.copy(
                                    isMutating = false,
                                    confirmDialog = null,
                                    notices = it.notices + Notice.error(errRes),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun onResumeMember(member: CompanyMemberItem) {
        val current = _state.value
        if (!current.canManageUsers || current.isMutating) return
        if (current.currentUserId != null && current.currentUserId == member.userId) return
        if (current.isAtOrOverEmployeeLimit) {
            _state.update {
                it.copy(notices = it.notices + Notice.error(Res.string.users_error_employee_limit_reached))
            }
            return
        }
        _state.update { it.copy(isMutating = true) }

        viewModelScope.launch {
            when (val res = resumeCompanyMemberUseCase(current.companyId, member.userId)) {
                is NetworkResult.Success -> {
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.success(Res.string.users_notice_resumed),
                        )
                    }
                    loadCompanyUsers(forceRefresh = true)
                }

                is NetworkResult.Failure -> {
                    val errRes = mapFailureToStringRes(res.error)
                    _state.update {
                        it.copy(
                            isMutating = false,
                            notices = it.notices + Notice.error(errRes),
                        )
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

    private fun loadCompanyUsers(forceRefresh: Boolean) {
        val companyId = _state.value.companyId
        if (companyId.isBlank()) return
        loadJob?.cancel()
        val generation = ++loadGeneration
        _state.update { it.copy(isLoading = it.members.isEmpty(), initialLoadError = false) }
        loadJob =
            viewModelScope.launch {
                val res = getCompanyUsersUseCase(companyId = companyId, forceRefresh = forceRefresh)
                if (generation != loadGeneration || companyId != _state.value.companyId) return@launch
                when (res) {
                    is NetworkResult.Success -> {
                        val snapshot = res.data
                        val deepLinkId = pendingDeepLinkUserId
                        pendingDeepLinkUserId = null
                        _state.update { current ->
                            val deepLinkFound =
                                deepLinkId != null && snapshot.members.any { it.userId == deepLinkId }
                            val preservedSelected =
                                when {
                                    deepLinkId != null -> if (deepLinkFound) deepLinkId else null
                                    else ->
                                        current.selectedUserId?.takeIf { sel ->
                                            snapshot.members.any { it.userId == sel }
                                        }
                                }
                            val extraNotice =
                                if (deepLinkId != null && !deepLinkFound) {
                                    listOf(Notice.info(Res.string.users_notice_user_not_found))
                                } else {
                                    emptyList()
                                }
                            current.copy(
                                isLoading = false,
                                initialLoadError = false,
                                businessTimezone = snapshot.businessTimezone,
                                activeEmployeesCount = snapshot.activeEmployeesCount,
                                maxEmployees = snapshot.maxEmployees,
                                members = snapshot.members,
                                activeSupportGrants = snapshot.activeSupportGrants,
                                selectedUserId = preservedSelected,
                                notices = current.notices + extraNotice,
                            )
                        }
                        if (_state.value.detailTab == CompanyDetailTab.HISTORY && _state.value.canReadAudit) {
                            _state.value.selectedUserId?.let(::loadMemberHistory)
                        }
                    }

                    is NetworkResult.Failure -> {
                        val hadData = _state.value.members.isNotEmpty()
                        _state.update {
                            it.copy(
                                isLoading = false,
                                initialLoadError = !hadData,
                                notices =
                                    if (hadData) {
                                        it.notices + Notice.error(mapFailureToStringRes(res.error))
                                    } else {
                                        it.notices
                                    },
                            )
                        }
                    }
                }
            }
    }

    private fun loadMemberHistory(userId: String) {
        val current = _state.value
        if (!current.canReadAudit) return
        val companyId = current.companyId
        historyJob?.cancel()
        _state.update { it.copy(isHistoryLoading = true, historyError = false) }
        historyJob =
            viewModelScope.launch {
                when (val res = getCompanyMemberHistoryUseCase(companyId, userId)) {
                    is NetworkResult.Success -> {
                        if (_state.value.companyId == companyId && _state.value.selectedUserId == userId) {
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
                        if (_state.value.companyId == companyId && _state.value.selectedUserId == userId) {
                            _state.update { it.copy(isHistoryLoading = false, historyError = true) }
                        }
                    }
                }
            }
    }

    private fun mapFailureToStringRes(error: NetworkError) = UsersErrorParser.parse(error).toStringResource()
}
