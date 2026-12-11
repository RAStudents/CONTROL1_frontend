package studio.acmenra.control.feature.companies.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshTenantUseCase
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.companies_error_account_frozen
import studio.acmenra.control.core.ui.generated.resources.companies_error_generic
import studio.acmenra.control.core.ui.generated.resources.companies_error_not_found
import studio.acmenra.control.core.ui.generated.resources.companies_error_permission_denied
import studio.acmenra.control.core.ui.generated.resources.companies_error_state_conflict
import studio.acmenra.control.core.ui.generated.resources.companies_error_validation
import studio.acmenra.control.core.ui.generated.resources.companies_notice_created
import studio.acmenra.control.core.ui.generated.resources.companies_notice_frozen
import studio.acmenra.control.core.ui.generated.resources.companies_notice_unfrozen
import studio.acmenra.control.core.ui.generated.resources.companies_notice_updated
import studio.acmenra.control.core.ui.generated.resources.companies_polling_error
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.time.CalendarDateCodec
import studio.acmenra.control.core.ui.time.TimezoneCatalog
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesErrorCode
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyCardDisplayState
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardStatusFilter
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest
import studio.acmenra.control.feature.companies.domain.usecase.CreateCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.FreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.GetCompaniesDashboardUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UnfreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UpdateCompanyUseCase
import kotlin.time.Clock

enum class CreateCompanyField {
    NAME,
    TIMEZONE,
    EMAIL,
    FULL_NAME,
    MAX_EMPLOYEES,
    EXPIRES_AT,
}

enum class EditCompanyField {
    NAME,
    TIMEZONE,
    MAX_EMPLOYEES,
    EXPIRES_AT,
    FREEZE_REASON,
    FREEZE_UNTIL,
}

enum class FreezeCompanyField {
    REASON,
    UNTIL,
}

class CompaniesDashboardViewModel(
    private val observeGlobalAccessUseCase: ObserveGlobalAccessUseCase,
    private val refreshGlobalAccessUseCase: RefreshGlobalAccessUseCase,
    private val observeTenantContextUseCase: ObserveTenantContextUseCase,
    private val refreshTenantUseCase: RefreshTenantUseCase,
    private val getCompaniesDashboardUseCase: GetCompaniesDashboardUseCase,
    private val createCompanyUseCase: CreateCompanyUseCase,
    private val updateCompanyUseCase: UpdateCompanyUseCase,
    private val freezeCompanyUseCase: FreezeCompanyUseCase,
    private val unfreezeCompanyUseCase: UnfreezeCompanyUseCase,
    private val pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS,
    private val systemTimezoneProvider: () -> String = { TimezoneCatalog.defaultTimezoneId() },
) : ViewModel() {
    private val _state = MutableStateFlow(CompaniesDashboardUiState())
    val state: StateFlow<CompaniesDashboardUiState> = _state.asStateFlow()

    private var isScreenVisible = true
    private var stopPollingOn403 = false
    private var hasStartedInitialLoad = false
    private var loadGeneration = 0L
    private var pollGeneration = 0L
    private var mutationSequence = 0L
    private var loadJob: Job? = null
    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            observeGlobalAccessUseCase().collect { globalState ->
                applyGlobalAccessState(globalState)
            }
        }
    }

    private fun applyGlobalAccessState(globalState: GlobalAccessState) {
        val previouslyCanView = _state.value.canViewDashboard
        val nextState =
            when (globalState) {
                is GlobalAccessState.Ready -> {
                    val perms = globalState.context.globalPermissions
                    val canView = globalState.context.canOpenCompaniesDashboard
                    val canCreate = GlobalPermission.COMPANIES_CREATE in perms
                    val canUpdate = GlobalPermission.COMPANIES_UPDATE in perms
                    val canFreeze = GlobalPermission.COMPANIES_FREEZE in perms
                    if (!previouslyCanView && canView) {
                        stopPollingOn403 = false
                    }
                    _state.update { current ->
                        current.copy(
                            canViewDashboard = canView,
                            canCreateCompanies = canCreate,
                            canUpdateCompanies = canUpdate,
                            canFreezeCompanies = canFreeze,
                            createDialog = if (canCreate) current.createDialog else null,
                            editDialog =
                                if (!canUpdate) {
                                    null
                                } else {
                                    current.editDialog?.let { dlg ->
                                        if (!canFreeze && dlg.canToggleFreeze) {
                                            dlg.copy(
                                                canToggleFreeze = false,
                                                isActive = dlg.isOriginallyActive,
                                                showFreezeReasonError = false,
                                                showFreezeUntilError = false,
                                            )
                                        } else {
                                            dlg
                                        }
                                    }
                                },
                            freezeDialog = if (canFreeze) current.freezeDialog else null,
                            unfreezeDialog = if (canFreeze) current.unfreezeDialog else null,
                        )
                    }
                    _state.value
                }

                is GlobalAccessState.Restricted,
                is GlobalAccessState.Error,
                -> {
                    _state.update {
                        it.copy(
                            canViewDashboard = false,
                            canCreateCompanies = false,
                            canUpdateCompanies = false,
                            canFreezeCompanies = false,
                            createDialog = null,
                            editDialog = null,
                            freezeDialog = null,
                            unfreezeDialog = null,
                        )
                    }
                    _state.value
                }

                GlobalAccessState.Idle,
                GlobalAccessState.InitialLoading,
                -> _state.value
            }

        if (nextState.canViewDashboard && (!hasStartedInitialLoad || !previouslyCanView)) {
            hasStartedInitialLoad = true
            fetchDashboard(forceRefresh = false, showInitialLoading = nextState.snapshot == null)
        }
        syncPollingState()
    }

    fun onScreenVisibilityChanged(visible: Boolean) {
        if (isScreenVisible == visible) return
        isScreenVisible = visible
        syncPollingState()
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilterSelected(filter: CompanyDashboardStatusFilter) {
        _state.update { it.copy(statusFilter = filter) }
    }

    fun onRetryLoad() {
        if (!_state.value.canViewDashboard) return
        stopPollingOn403 = false
        pollJob?.cancel()
        pollJob = null
        syncPollingState()
        fetchDashboard(forceRefresh = true, showInitialLoading = _state.value.snapshot == null)
    }

    fun onManualRefresh() {
        val current = _state.value
        if (!current.canViewDashboard || current.isRefreshing) return
        stopPollingOn403 = false
        pollJob?.cancel()
        pollJob = null
        syncPollingState()
        fetchDashboard(forceRefresh = true, showInitialLoading = false)
    }

    fun onNoticeConsumed(noticeId: Long) {
        _state.update { current ->
            current.copy(notices = current.notices.filterNot { it.id == noticeId })
        }
    }

    // Create Dialog

    fun onOpenCreateDialog() {
        val current = _state.value
        if (!current.canCreateCompanies) return
        val now = current.snapshot?.serverTime ?: Clock.System.now()
        _state.update {
            it.copy(
                createDialog =
                    CreateCompanyDialogState(
                        businessTimezone = systemTimezoneProvider(),
                        referenceNow = now,
                        idempotencyKey = generateCompanyIdempotencyKey(),
                    ),
            )
        }
        syncPollingState()
    }

    fun onUpdateCreateDialog(transform: (CreateCompanyDialogState) -> CreateCompanyDialogState) {
        _state.update { current ->
            val dlg = current.createDialog ?: return@update current
            val updated = transform(dlg)
            val payloadChanged =
                updated.name != dlg.name ||
                    updated.businessTimezone != dlg.businessTimezone ||
                    updated.responsibleEmail != dlg.responsibleEmail ||
                    updated.responsibleFullName != dlg.responsibleFullName ||
                    updated.responsiblePosition != dlg.responsiblePosition ||
                    updated.maxEmployeesInput != dlg.maxEmployeesInput ||
                    updated.isPermanent != dlg.isPermanent ||
                    updated.expiresAtInput != dlg.expiresAtInput
            current.copy(
                createDialog =
                    updated.copy(
                        showNameError = if (updated.name != dlg.name) false else updated.showNameError,
                        showTimezoneError =
                            if (updated.businessTimezone != dlg.businessTimezone) false else updated.showTimezoneError,
                        showEmailError =
                            if (updated.responsibleEmail != dlg.responsibleEmail) false else updated.showEmailError,
                        serverEmailErrorRes =
                            if (updated.responsibleEmail != dlg.responsibleEmail) {
                                null
                            } else {
                                updated.serverEmailErrorRes
                            },
                        showFullNameError =
                            if (updated.responsibleFullName != dlg.responsibleFullName) {
                                false
                            } else {
                                updated.showFullNameError
                            },
                        showMaxEmployeesError =
                            if (updated.maxEmployeesInput != dlg.maxEmployeesInput) {
                                false
                            } else {
                                updated.showMaxEmployeesError
                            },
                        showExpiresAtError =
                            when {
                                updated.isPermanent -> false
                                updated.expiresAtInput != dlg.expiresAtInput -> false
                                else -> updated.showExpiresAtError
                            },
                        formErrorRes = if (payloadChanged) null else updated.formErrorRes,
                        formErrorRaw = if (payloadChanged) null else updated.formErrorRaw,
                        idempotencyKey =
                            if (payloadChanged) {
                                generateCompanyIdempotencyKey()
                            } else {
                                updated.idempotencyKey
                            },
                    ),
            )
        }
    }

    fun onCreateFieldBlur(field: CreateCompanyField) {
        _state.update { current ->
            val dlg = current.createDialog ?: return@update current
            current.copy(
                createDialog =
                    when (field) {
                        CreateCompanyField.NAME -> dlg.copy(showNameError = dlg.rawNameErrorRes != null)
                        CreateCompanyField.TIMEZONE -> dlg.copy(showTimezoneError = dlg.rawTimezoneErrorRes != null)
                        CreateCompanyField.EMAIL -> dlg.copy(showEmailError = dlg.rawEmailErrorRes != null)
                        CreateCompanyField.FULL_NAME -> dlg.copy(showFullNameError = dlg.rawFullNameErrorRes != null)
                        CreateCompanyField.MAX_EMPLOYEES ->
                            dlg.copy(showMaxEmployeesError = dlg.rawMaxEmployeesErrorRes != null)
                        CreateCompanyField.EXPIRES_AT ->
                            dlg.copy(showExpiresAtError = dlg.rawExpiresAtErrorRes != null)
                    },
            )
        }
    }

    fun onDismissCreateDialog() {
        _state.update { current ->
            if (current.createDialog?.isSubmitting == true) return@update current
            current.copy(createDialog = null)
        }
        syncPollingState()
    }

    fun onSubmitCreateDialog() {
        val current = _state.value
        val dlg = current.createDialog ?: return
        if (!current.canCreateCompanies || dlg.isSubmitting) return
        if (!dlg.isValid) {
            _state.update {
                it.copy(
                    createDialog =
                        dlg.copy(
                            showNameError = dlg.rawNameErrorRes != null,
                            showTimezoneError = dlg.rawTimezoneErrorRes != null,
                            showEmailError = dlg.rawEmailErrorRes != null,
                            showFullNameError = dlg.rawFullNameErrorRes != null,
                            showMaxEmployeesError = dlg.rawMaxEmployeesErrorRes != null,
                            showExpiresAtError = dlg.rawExpiresAtErrorRes != null,
                        ),
                )
            }
            return
        }

        val maxEmployees = dlg.parsedMaxEmployees ?: return
        val expiresAt = if (dlg.isPermanent) null else CalendarDateCodec.parseOrNull(dlg.expiresAtInput)
        _state.update {
            it.copy(
                createDialog =
                    dlg.copy(
                        isSubmitting = true,
                        formErrorRes = null,
                        formErrorRaw = null,
                        serverEmailErrorRes = null,
                    ),
            )
        }

        viewModelScope.launch {
            val request =
                CreateCompanyRequest(
                    name = dlg.name.trim(),
                    businessTimezone = dlg.businessTimezone.trim(),
                    maxEmployees = maxEmployees,
                    expiresAt = expiresAt,
                    responsibleEmail = dlg.responsibleEmail.trim().lowercase(),
                    responsibleFullName = dlg.responsibleFullName.trim(),
                    responsiblePosition = dlg.responsiblePosition.trim().takeIf { it.isNotEmpty() },
                    idempotencyKey = dlg.idempotencyKey,
                )
            when (val res = createCompanyUseCase(request)) {
                is CompaniesOperationResult.Success -> {
                    val created = res.data
                    _state.update {
                        it.copy(
                            createDialog = null,
                            notices = it.notices + Notice.success(Res.string.companies_notice_created),
                        )
                    }
                    syncAfterMutation(created, refreshTenantIfMatching = false)
                }

                is CompaniesOperationResult.Failure -> {
                    handleCreateFailure(res.error)
                }
            }
        }
    }

    private fun handleCreateFailure(error: CompaniesOperationError) {
        val errorRes = mapOperationErrorToRes(error)
        val isAccountFrozen =
            error is CompaniesOperationError.Conflict && error.code == CompaniesErrorCode.ACCOUNT_FROZEN
        val invalidFields = (error as? CompaniesOperationError.ValidationError)?.invalidFields.orEmpty()
        _state.update { current ->
            val dlg = current.createDialog ?: return@update current
            current.copy(
                createDialog =
                    dlg.copy(
                        isSubmitting = false,
                        serverEmailErrorRes =
                            if (isAccountFrozen) Res.string.companies_error_account_frozen else null,
                        showNameError = dlg.showNameError || "name" in invalidFields,
                        showTimezoneError = dlg.showTimezoneError || "business_timezone" in invalidFields,
                        showEmailError = dlg.showEmailError || "responsible_email" in invalidFields,
                        showFullNameError = dlg.showFullNameError || "responsible_full_name" in invalidFields,
                        showMaxEmployeesError = dlg.showMaxEmployeesError || "max_employees" in invalidFields,
                        showExpiresAtError = dlg.showExpiresAtError || "expires_at" in invalidFields,
                        formErrorRes = if (isAccountFrozen) null else errorRes,
                    ),
            )
        }
    }

    // Edit Dialog

    fun onOpenEditDialog(card: CompanyCardDisplayState) {
        val current = _state.value
        if (!current.canUpdateCompanies) return
        val company = card.item
        val now = current.snapshot?.serverTime ?: Clock.System.now()
        val formattedDate = company.expiresAt?.let(CalendarDateCodec::formatDisplay).orEmpty()
        val originallyActive = company.status != CompanyStatus.RESTRICTED
        _state.update {
            it.copy(
                editDialog =
                    EditCompanyDialogState(
                        companyId = company.id,
                        name = company.name,
                        initialName = company.name,
                        businessTimezone = company.businessTimezone,
                        initialBusinessTimezone = company.businessTimezone,
                        maxEmployeesInput = company.maxEmployees.toString(),
                        initialMaxEmployees = company.maxEmployees,
                        activeEmployeesCount = company.activeEmployeesCount,
                        isPermanent = company.isPermanent,
                        initialIsPermanent = company.isPermanent,
                        expiresAtInput = formattedDate,
                        initialExpiresAt = company.expiresAt,
                        isOriginallyActive = originallyActive,
                        isOriginallyDateExpired = card.isDateExpired,
                        canToggleFreeze = current.canFreezeCompanies,
                        isActive = originallyActive,
                        referenceNow = now,
                    ),
            )
        }
        syncPollingState()
    }

    fun onUpdateEditDialog(transform: (EditCompanyDialogState) -> EditCompanyDialogState) {
        _state.update { current ->
            val dlg = current.editDialog ?: return@update current
            val updated = transform(dlg)
            current.copy(
                editDialog =
                    updated.copy(
                        showNameError = if (updated.name != dlg.name) false else updated.showNameError,
                        showTimezoneError =
                            if (updated.businessTimezone != dlg.businessTimezone) false else updated.showTimezoneError,
                        showMaxEmployeesError =
                            if (updated.maxEmployeesInput != dlg.maxEmployeesInput) {
                                false
                            } else {
                                updated.showMaxEmployeesError
                            },
                        showExpiresAtError =
                            when {
                                updated.isPermanent -> false
                                updated.expiresAtInput != dlg.expiresAtInput -> false
                                else -> updated.showExpiresAtError
                            },
                        showFreezeReasonError =
                            if (updated.freezeReason != dlg.freezeReason || updated.isActive) {
                                false
                            } else {
                                updated.showFreezeReasonError
                            },
                        showFreezeUntilError =
                            if (updated.freezeUntilAtInput != dlg.freezeUntilAtInput || updated.isActive) {
                                false
                            } else {
                                updated.showFreezeUntilError
                            },
                        formErrorRes = null,
                        formErrorRaw = null,
                    ),
            )
        }
    }

    fun onEditFieldBlur(field: EditCompanyField) {
        _state.update { current ->
            val dlg = current.editDialog ?: return@update current
            current.copy(
                editDialog =
                    when (field) {
                        EditCompanyField.NAME -> dlg.copy(showNameError = dlg.rawNameErrorRes != null)
                        EditCompanyField.TIMEZONE -> dlg.copy(showTimezoneError = dlg.rawTimezoneErrorRes != null)
                        EditCompanyField.MAX_EMPLOYEES ->
                            dlg.copy(showMaxEmployeesError = dlg.rawMaxEmployeesErrorRes != null)
                        EditCompanyField.EXPIRES_AT ->
                            dlg.copy(showExpiresAtError = dlg.rawExpiresAtErrorRes != null)
                        EditCompanyField.FREEZE_REASON ->
                            dlg.copy(showFreezeReasonError = dlg.rawFreezeReasonErrorRes != null)
                        EditCompanyField.FREEZE_UNTIL ->
                            dlg.copy(showFreezeUntilError = dlg.rawFreezeUntilErrorRes != null)
                    },
            )
        }
    }

    fun onDismissEditDialog() {
        _state.update { current ->
            if (current.editDialog?.isSubmitting == true) return@update current
            current.copy(editDialog = null)
        }
        syncPollingState()
    }

    fun onSubmitEditDialog() {
        val current = _state.value
        val dlg = current.editDialog ?: return
        if (!current.canUpdateCompanies || dlg.isSubmitting) return
        if (!dlg.isValid) {
            _state.update {
                it.copy(
                    editDialog =
                        dlg.copy(
                            showNameError = dlg.rawNameErrorRes != null,
                            showTimezoneError = dlg.rawTimezoneErrorRes != null,
                            showMaxEmployeesError = dlg.rawMaxEmployeesErrorRes != null,
                            showExpiresAtError = dlg.rawExpiresAtErrorRes != null,
                            showFreezeReasonError = dlg.rawFreezeReasonErrorRes != null,
                            showFreezeUntilError = dlg.rawFreezeUntilErrorRes != null,
                        ),
                )
            }
            return
        }

        val maxEmployees = dlg.parsedMaxEmployees ?: return
        val nextName = dlg.name.trim()
        val nextTz = dlg.businessTimezone.trim()
        val nextExpiresAt = if (dlg.isPermanent) null else CalendarDateCodec.parseOrNull(dlg.expiresAtInput)
        val paramsChanged =
            nextName != dlg.initialName ||
                nextTz != dlg.initialBusinessTimezone ||
                maxEmployees != dlg.initialMaxEmployees ||
                dlg.isPermanent != dlg.initialIsPermanent ||
                (!dlg.isPermanent && nextExpiresAt != dlg.initialExpiresAt)
        val freezeToggleRequested = dlg.canToggleFreeze && dlg.isActive != dlg.isOriginallyActive

        if (!paramsChanged && !freezeToggleRequested) {
            _state.update { it.copy(editDialog = null) }
            syncPollingState()
            return
        }

        _state.update {
            it.copy(
                editDialog = dlg.copy(isSubmitting = true, formErrorRes = null, formErrorRaw = null),
            )
        }

        viewModelScope.launch {
            var latestCard: CompanyDashboardItem? = null
            if (paramsChanged) {
                val patchReq =
                    UpdateCompanyRequest(
                        name = if (nextName != dlg.initialName) nextName else null,
                        businessTimezone = if (nextTz != dlg.initialBusinessTimezone) nextTz else null,
                        maxEmployees = if (maxEmployees != dlg.initialMaxEmployees) maxEmployees else null,
                        expiresAt =
                            if (!dlg.isPermanent &&
                                (dlg.isPermanent != dlg.initialIsPermanent || nextExpiresAt != dlg.initialExpiresAt)
                            ) {
                                nextExpiresAt
                            } else {
                                null
                            },
                        clearExpiresAt = dlg.isPermanent && !dlg.initialIsPermanent,
                    )
                when (val patchRes = updateCompanyUseCase(dlg.companyId, patchReq)) {
                    is CompaniesOperationResult.Success -> {
                        latestCard = patchRes.data
                    }

                    is CompaniesOperationResult.Failure -> {
                        handleEditFailure(error = patchRes.error, savedPatchCard = null)
                        return@launch
                    }
                }
            }

            val currentStatus =
                latestCard?.status
                    ?: if (dlg.isOriginallyActive) CompanyStatus.ACTIVE else CompanyStatus.RESTRICTED

            if (dlg.canToggleFreeze && !dlg.isActive && currentStatus != CompanyStatus.RESTRICTED) {
                val untilAt =
                    CalendarDateCodec.parseOptionalUtcInstantEndOfDay(dlg.freezeUntilAtInput)
                val freezeReq =
                    FreezeCompanyRequest(
                        type = dlg.freezeCause,
                        reason = dlg.freezeReason.trim(),
                        untilAt = untilAt,
                        supportContact = dlg.freezeSupportContact.trim().takeIf { it.isNotEmpty() },
                    )
                when (val freezeRes = freezeCompanyUseCase(dlg.companyId, freezeReq)) {
                    is CompaniesOperationResult.Success -> {
                        latestCard = freezeRes.data
                    }

                    is CompaniesOperationResult.Failure -> {
                        handleEditFailure(error = freezeRes.error, savedPatchCard = latestCard)
                        return@launch
                    }
                }
            } else if (dlg.canToggleFreeze && dlg.isActive && currentStatus == CompanyStatus.RESTRICTED) {
                when (val unfreezeRes = unfreezeCompanyUseCase(dlg.companyId)) {
                    is CompaniesOperationResult.Success -> {
                        latestCard = unfreezeRes.data
                    }

                    is CompaniesOperationResult.Failure -> {
                        handleEditFailure(error = unfreezeRes.error, savedPatchCard = latestCard)
                        return@launch
                    }
                }
            }

            _state.update {
                it.copy(
                    editDialog = null,
                    notices = it.notices + Notice.success(Res.string.companies_notice_updated),
                )
            }
            latestCard?.let { card -> syncAfterMutation(card, refreshTenantIfMatching = true) }
        }
    }

    private suspend fun handleEditFailure(
        error: CompaniesOperationError,
        savedPatchCard: CompanyDashboardItem?,
    ) {
        val errorRes = mapOperationErrorToRes(error)
        val invalidFields = (error as? CompaniesOperationError.ValidationError)?.invalidFields.orEmpty()
        if (savedPatchCard != null) {
            mergeCardIntoSnapshot(savedPatchCard)
        }
        _state.update { current ->
            val dlg = current.editDialog ?: return@update current
            val baseDlg =
                if (savedPatchCard != null) {
                    val now = current.snapshot?.serverTime ?: dlg.referenceNow
                    val today = CalendarDateCodec.todayIn(savedPatchCard.businessTimezone, now)
                    val formattedDate =
                        savedPatchCard.expiresAt?.let(CalendarDateCodec::formatDisplay).orEmpty()
                    dlg.copy(
                        name = savedPatchCard.name,
                        initialName = savedPatchCard.name,
                        businessTimezone = savedPatchCard.businessTimezone,
                        initialBusinessTimezone = savedPatchCard.businessTimezone,
                        maxEmployeesInput = savedPatchCard.maxEmployees.toString(),
                        initialMaxEmployees = savedPatchCard.maxEmployees,
                        activeEmployeesCount = savedPatchCard.activeEmployeesCount,
                        isPermanent = savedPatchCard.isPermanent,
                        initialIsPermanent = savedPatchCard.isPermanent,
                        expiresAtInput = formattedDate,
                        initialExpiresAt = savedPatchCard.expiresAt,
                        isOriginallyActive = savedPatchCard.status != CompanyStatus.RESTRICTED,
                        isOriginallyDateExpired =
                            savedPatchCard.expiresAt != null && savedPatchCard.expiresAt < today,
                    )
                } else {
                    dlg
                }
            current.copy(
                editDialog =
                    baseDlg.copy(
                        isSubmitting = false,
                        showNameError = baseDlg.showNameError || "name" in invalidFields,
                        showTimezoneError = baseDlg.showTimezoneError || "business_timezone" in invalidFields,
                        showMaxEmployeesError = baseDlg.showMaxEmployeesError || "max_employees" in invalidFields,
                        showExpiresAtError = baseDlg.showExpiresAtError || "expires_at" in invalidFields,
                        showFreezeReasonError = baseDlg.showFreezeReasonError || "reason" in invalidFields,
                        showFreezeUntilError = baseDlg.showFreezeUntilError || "until_at" in invalidFields,
                        formErrorRes = errorRes,
                    ),
            )
        }
        if (savedPatchCard != null) {
            syncAfterMutation(savedPatchCard, refreshTenantIfMatching = true)
        }
    }

    // Freeze / Unfreeze standalone dialogs

    fun onOpenFreezeDialog(card: CompanyCardDisplayState) {
        val current = _state.value
        if (!current.canFreezeCompanies) return
        _state.update {
            it.copy(
                freezeDialog =
                    FreezeCompanyDialogState(
                        companyId = card.item.id,
                        companyName = card.item.name,
                    ),
            )
        }
        syncPollingState()
    }

    fun onUpdateFreezeDialog(transform: (FreezeCompanyDialogState) -> FreezeCompanyDialogState) {
        _state.update { current ->
            val dlg = current.freezeDialog ?: return@update current
            val updated = transform(dlg)
            current.copy(
                freezeDialog =
                    updated.copy(
                        showReasonError = if (updated.reason != dlg.reason) false else updated.showReasonError,
                        showUntilError =
                            if (updated.untilAtInput != dlg.untilAtInput) false else updated.showUntilError,
                        errorRes = null,
                        errorRaw = null,
                    ),
            )
        }
    }

    fun onFreezeFieldBlur(field: FreezeCompanyField) {
        _state.update { current ->
            val dlg = current.freezeDialog ?: return@update current
            current.copy(
                freezeDialog =
                    when (field) {
                        FreezeCompanyField.REASON -> dlg.copy(showReasonError = dlg.rawReasonErrorRes != null)
                        FreezeCompanyField.UNTIL -> dlg.copy(showUntilError = dlg.rawUntilErrorRes != null)
                    },
            )
        }
    }

    fun onDismissFreezeDialog() {
        _state.update { current ->
            if (current.freezeDialog?.isSubmitting == true) return@update current
            current.copy(freezeDialog = null)
        }
        syncPollingState()
    }

    fun onSubmitFreezeDialog() {
        val current = _state.value
        val dlg = current.freezeDialog ?: return
        if (!current.canFreezeCompanies || dlg.isSubmitting) return
        if (!dlg.isValid) {
            _state.update {
                it.copy(
                    freezeDialog =
                        dlg.copy(
                            showReasonError = dlg.rawReasonErrorRes != null,
                            showUntilError = dlg.rawUntilErrorRes != null,
                        ),
                )
            }
            return
        }

        _state.update { it.copy(freezeDialog = dlg.copy(isSubmitting = true, errorRes = null, errorRaw = null)) }
        viewModelScope.launch {
            val req =
                FreezeCompanyRequest(
                    type = dlg.cause,
                    reason = dlg.reason.trim(),
                    untilAt = CalendarDateCodec.parseOptionalUtcInstantEndOfDay(dlg.untilAtInput),
                    supportContact = dlg.supportContact.trim().takeIf { it.isNotEmpty() },
                )
            when (val res = freezeCompanyUseCase(dlg.companyId, req)) {
                is CompaniesOperationResult.Success -> {
                    _state.update {
                        it.copy(
                            freezeDialog = null,
                            notices = it.notices + Notice.success(Res.string.companies_notice_frozen),
                        )
                    }
                    syncAfterMutation(res.data, refreshTenantIfMatching = true)
                }

                is CompaniesOperationResult.Failure -> {
                    val errRes = mapOperationErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            freezeDialog = it.freezeDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    fun onOpenUnfreezeDialog(card: CompanyCardDisplayState) {
        val current = _state.value
        if (!current.canFreezeCompanies) return
        _state.update {
            it.copy(
                unfreezeDialog =
                    UnfreezeConfirmDialogState(
                        companyId = card.item.id,
                        companyName = card.item.name,
                        isDateExpired = card.isDateExpired,
                    ),
            )
        }
        syncPollingState()
    }

    fun onDismissUnfreezeDialog() {
        _state.update { current ->
            if (current.unfreezeDialog?.isSubmitting == true) return@update current
            current.copy(unfreezeDialog = null)
        }
        syncPollingState()
    }

    fun onConfirmUnfreezeDialog() {
        val current = _state.value
        val dlg = current.unfreezeDialog ?: return
        if (!current.canFreezeCompanies || !dlg.canConfirm) return
        _state.update { it.copy(unfreezeDialog = dlg.copy(isSubmitting = true, errorRes = null, errorRaw = null)) }
        viewModelScope.launch {
            when (val res = unfreezeCompanyUseCase(dlg.companyId)) {
                is CompaniesOperationResult.Success -> {
                    _state.update {
                        it.copy(
                            unfreezeDialog = null,
                            notices = it.notices + Notice.success(Res.string.companies_notice_unfrozen),
                        )
                    }
                    syncAfterMutation(res.data, refreshTenantIfMatching = true)
                }

                is CompaniesOperationResult.Failure -> {
                    val errRes = mapOperationErrorToRes(res.error)
                    _state.update {
                        it.copy(
                            unfreezeDialog = it.unfreezeDialog?.copy(isSubmitting = false, errorRes = errRes),
                        )
                    }
                }
            }
        }
    }

    // Internal fetch, polling & synchronization

    private fun fetchDashboard(
        forceRefresh: Boolean,
        showInitialLoading: Boolean,
    ) {
        loadJob?.cancel()
        val generation = ++loadGeneration
        _state.update { current ->
            current.copy(
                isInitialLoading = if (showInitialLoading) true else current.isInitialLoading,
                initialLoadError = if (showInitialLoading) null else current.initialLoadError,
                isRefreshing = !showInitialLoading && current.snapshot != null,
            )
        }
        loadJob =
            viewModelScope.launch {
                val res = getCompaniesDashboardUseCase(forceRefresh = forceRefresh)
                if (generation != loadGeneration) return@launch
                applyDashboardResult(res, fromPolling = false)
            }
    }

    private suspend fun fetchPollingTick(
        expectedPollGeneration: Long,
        expectedMutationSeq: Long,
    ) {
        val current = _state.value
        if (expectedPollGeneration != pollGeneration ||
            expectedMutationSeq != mutationSequence ||
            !isScreenVisible ||
            current.hasOpenDialog ||
            loadJob?.isActive == true ||
            !current.canViewDashboard ||
            stopPollingOn403
        ) {
            return
        }
        val res = getCompaniesDashboardUseCase(forceRefresh = false)
        if (expectedPollGeneration != pollGeneration ||
            expectedMutationSeq != mutationSequence ||
            !isScreenVisible ||
            _state.value.hasOpenDialog ||
            !_state.value.canViewDashboard
        ) {
            return
        }
        applyDashboardResult(res, fromPolling = true)
    }

    private fun applyDashboardResult(
        result: CompaniesOperationResult<CompaniesDashboardSnapshot>,
        fromPolling: Boolean,
    ) {
        when (result) {
            is CompaniesOperationResult.Success -> {
                _state.update {
                    it.copy(
                        isInitialLoading = false,
                        initialLoadError = null,
                        isRefreshing = false,
                        snapshot = result.data,
                    )
                }
            }

            is CompaniesOperationResult.Failure -> {
                val err = result.error
                if (err is CompaniesOperationError.PermissionDenied) {
                    stopPollingOn403 = true
                    pollJob?.cancel()
                    pollGeneration++
                }
                _state.update { current ->
                    val hadSnapshot = current.snapshot != null
                    val noticeTitle =
                        if (fromPolling && err is CompaniesOperationError.Network) {
                            Res.string.companies_polling_error
                        } else {
                            mapOperationErrorToRes(err)
                        }
                    val nextNotices =
                        if (!hadSnapshot) {
                            current.notices
                        } else if (fromPolling && err is CompaniesOperationError.Network) {
                            enqueueDedupedNotice(
                                current.notices,
                                Notice.error(title = noticeTitle, key = POLLING_ERROR_NOTICE_KEY),
                            )
                        } else {
                            current.notices + Notice.error(title = noticeTitle)
                        }
                    current.copy(
                        isInitialLoading = false,
                        initialLoadError = if (hadSnapshot) null else err,
                        isRefreshing = false,
                        notices = nextNotices,
                    )
                }
            }
        }
    }

    private fun syncPollingState() {
        val current = _state.value
        val shouldPoll =
            isScreenVisible &&
                !current.hasOpenDialog &&
                current.canViewDashboard &&
                !stopPollingOn403
        if (!shouldPoll) {
            pollJob?.cancel()
            pollJob = null
            pollGeneration++
            return
        }
        if (pollJob?.isActive == true) return
        val expectedGen = ++pollGeneration
        pollJob =
            viewModelScope.launch {
                while (isActive) {
                    val seqBeforeDelay = mutationSequence
                    delay(pollIntervalMs)
                    if (expectedGen != pollGeneration) break
                    fetchPollingTick(expectedPollGeneration = expectedGen, expectedMutationSeq = seqBeforeDelay)
                }
            }
    }

    private suspend fun syncAfterMutation(
        updatedCard: CompanyDashboardItem,
        refreshTenantIfMatching: Boolean,
    ) {
        mutationSequence++
        mergeCardIntoSnapshot(updatedCard)
        syncPollingState()
        fetchDashboard(forceRefresh = true, showInitialLoading = false)

        viewModelScope.launch {
            try {
                refreshGlobalAccessUseCase(force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Background context sync must not fail the already-saved mutation
            }

            if (refreshTenantIfMatching) {
                val activeCompanyId =
                    when (val ts = observeTenantContextUseCase().value) {
                        is TenantContextState.Authorized -> ts.context.companyId
                        is TenantContextState.Restricted -> ts.companyId
                        is TenantContextState.Loading -> ts.requestedCompanyId
                        is TenantContextState.Error -> ts.companyId
                        TenantContextState.NotSelected -> null
                    }
                if (activeCompanyId == updatedCard.id) {
                    try {
                        refreshTenantUseCase(force = true)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        // Best-effort tenant sync
                    }
                }
            }
        }
    }

    private fun mergeCardIntoSnapshot(card: CompanyDashboardItem) {
        _state.update { current ->
            val snap = current.snapshot ?: return@update current
            val exists = snap.companies.any { it.id == card.id }
            val nextCompanies =
                if (exists) {
                    snap.companies.map { existing -> if (existing.id == card.id) card else existing }
                } else {
                    snap.companies + card
                }
            current.copy(snapshot = snap.copy(companies = nextCompanies))
        }
    }

    private fun enqueueDedupedNotice(
        existing: List<Notice>,
        notice: Notice,
    ): List<Notice> {
        if (notice.key != null && existing.any { it.key == notice.key }) {
            return existing
        }
        return existing + notice
    }

    private fun mapOperationErrorToRes(error: CompaniesOperationError): StringResource =
        when (error) {
            is CompaniesOperationError.Conflict ->
                when (error.code) {
                    CompaniesErrorCode.ACCOUNT_FROZEN -> Res.string.companies_error_account_frozen
                    CompaniesErrorCode.STATE_CONFLICT -> Res.string.companies_error_state_conflict
                    else -> Res.string.companies_error_generic
                }

            is CompaniesOperationError.ValidationError -> Res.string.companies_error_validation
            is CompaniesOperationError.PermissionDenied -> Res.string.companies_error_permission_denied
            is CompaniesOperationError.NotFound -> Res.string.companies_error_not_found
            is CompaniesOperationError.Network,
            is CompaniesOperationError.Locked,
            is CompaniesOperationError.RateLimited,
            is CompaniesOperationError.Unknown,
            -> Res.string.companies_error_generic
        }

    companion object {
        const val DEFAULT_POLL_INTERVAL_MS = 10_000L
        const val POLLING_ERROR_NOTICE_KEY = "companies_polling_error"
    }
}
