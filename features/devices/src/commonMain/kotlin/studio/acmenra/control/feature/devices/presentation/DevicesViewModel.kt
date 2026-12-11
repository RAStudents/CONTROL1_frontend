package studio.acmenra.control.feature.devices.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.devices_copied_title
import studio.acmenra.control.core.ui.generated.resources.devices_copy_failed_title
import studio.acmenra.control.core.ui.generated.resources.devices_error_conflict_duplicate
import studio.acmenra.control.core.ui.generated.resources.devices_error_conflict_non_empty
import studio.acmenra.control.core.ui.generated.resources.devices_error_generic
import studio.acmenra.control.core.ui.generated.resources.devices_error_locked
import studio.acmenra.control.core.ui.generated.resources.devices_error_no_connection
import studio.acmenra.control.core.ui.generated.resources.devices_error_not_found
import studio.acmenra.control.core.ui.generated.resources.devices_error_validation
import studio.acmenra.control.core.ui.generated.resources.devices_polling_error
import studio.acmenra.control.core.ui.notice.Notice
import studio.acmenra.control.core.ui.notice.NoticeText
import studio.acmenra.control.core.ui.notice.NoticeType
import studio.acmenra.control.feature.devices.data.DeviceHistoryRepository
import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesListFilterAndSort
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview
import studio.acmenra.control.feature.devices.domain.usecase.CreateDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.CreateLocationUseCase
import studio.acmenra.control.feature.devices.domain.usecase.DeleteDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.DeleteLocationUseCase
import studio.acmenra.control.feature.devices.domain.usecase.GetDevicesOverviewUseCase
import studio.acmenra.control.feature.devices.domain.usecase.UpdateDeviceUseCase
import studio.acmenra.control.feature.devices.domain.usecase.UpdateLocationUseCase

class DevicesViewModel(
    private val initialCompanyId: String,
    private val observeTenantContextUseCase: ObserveTenantContextUseCase,
    private val getDevicesOverviewUseCase: GetDevicesOverviewUseCase,
    private val createLocationUseCase: CreateLocationUseCase,
    private val updateLocationUseCase: UpdateLocationUseCase,
    private val deleteLocationUseCase: DeleteLocationUseCase,
    private val createDeviceUseCase: CreateDeviceUseCase,
    private val updateDeviceUseCase: UpdateDeviceUseCase,
    private val deleteDeviceUseCase: DeleteDeviceUseCase,
    internal val detailsRepository: DeviceHistoryRepository? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DevicesUiState(companyId = initialCompanyId))
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    private var activeCompanyId: String = initialCompanyId
    private var lastSessionRevision: Long = -1L
    private var isScreenActive: Boolean = false
    private var hasEverBeenActive: Boolean = false
    private var hasCompletedInitialLoad: Boolean = false
    private var isInitialLoadInFlight: Boolean = false
    private var hasActivePollingError: Boolean = false
    private var pollGeneration: Long = 0L
    private var pollingJob: Job? = null

    init {
        observeTenantContext()
        loadInitial()
    }

    private fun observeTenantContext() {
        viewModelScope.launch {
            observeTenantContextUseCase().collect { tenantState ->
                when (tenantState) {
                    is TenantContextState.Authorized -> {
                        val ctx = tenantState.context
                        val canRead = TenantPermission.DEVICES_READ in ctx.effectiveTenantPermissions
                        val canCreate = TenantPermission.DEVICES_CREATE in ctx.effectiveTenantPermissions
                        val canUpdate = TenantPermission.DEVICES_UPDATE in ctx.effectiveTenantPermissions
                        val canDelete = TenantPermission.DEVICES_DELETE in ctx.effectiveTenantPermissions

                        val companyChanged = ctx.companyId != activeCompanyId
                        val sessionChanged =
                            lastSessionRevision != -1L && tenantState.sessionRevision != lastSessionRevision
                        lastSessionRevision = tenantState.sessionRevision

                        _uiState.update { state ->
                            val closeLocationForm =
                                state.locationForm != null &&
                                    (
                                        (state.locationForm.isEdit && !canUpdate) ||
                                            (!state.locationForm.isEdit && !canCreate)
                                    )
                            val closeDeviceForm =
                                state.deviceForm != null &&
                                    (
                                        (state.deviceForm.isEdit && !canUpdate) ||
                                            (!state.deviceForm.isEdit && !canCreate)
                                    )
                            val updatedLocationForm =
                                if (closeLocationForm) {
                                    null
                                } else {
                                    state.locationForm?.let { form ->
                                        if (form.confirmDelete && !canDelete) form.copy(confirmDelete = false) else form
                                    }
                                }
                            val updatedDeviceForm =
                                if (closeDeviceForm) {
                                    null
                                } else {
                                    state.deviceForm?.let { form ->
                                        if (form.confirmDelete && !canDelete) form.copy(confirmDelete = false) else form
                                    }
                                }
                            state.copy(
                                companyId = ctx.companyId,
                                detailsSessionRevision =
                                    tenantState.sessionRevision.takeIf {
                                        canRead && !ctx.requiresImmediateRevalidation
                                    },
                                canCreate = canCreate,
                                canUpdate = canUpdate,
                                canDelete = canDelete,
                                locationForm = updatedLocationForm,
                                deviceForm = updatedDeviceForm,
                            )
                        }

                        if (!canRead) {
                            stopPolling()
                        } else if (companyChanged || sessionChanged) {
                            activeCompanyId = ctx.companyId
                            resetForCompanySwitch()
                            loadInitial()
                        }
                    }

                    else -> {
                        stopPolling()
                        _uiState.update {
                            it.copy(
                                detailsSessionRevision = null,
                                canCreate = false,
                                canUpdate = false,
                                canDelete = false,
                                locationForm = null,
                                deviceForm = null,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun resetForCompanySwitch() {
        stopPolling()
        pollGeneration++
        hasCompletedInitialLoad = false
        isInitialLoadInFlight = false
        hasActivePollingError = false
        _uiState.update {
            it.copy(
                isLoading = true,
                initialLoadError = false,
                overview = null,
                visibleLocations = emptyList(),
                allLocations = emptyList(),
                locationForm = null,
                deviceForm = null,
            )
        }
    }

    fun loadInitial() {
        if (activeCompanyId.isBlank()) return
        stopPolling()
        val generation = ++pollGeneration
        isInitialLoadInFlight = true
        _uiState.update { it.copy(isLoading = true, initialLoadError = false) }
        viewModelScope.launch {
            val result = getDevicesOverviewUseCase(companyId = activeCompanyId, forceRefresh = false)
            isInitialLoadInFlight = false
            if (generation != pollGeneration) return@launch
            when (result) {
                is DevicesOperationResult.Success -> {
                    hasCompletedInitialLoad = true
                    hasActivePollingError = false
                    applyOverview(result.data)
                    if (isScreenActive) startPollingLoop(immediateFirstPoll = false)
                }

                is DevicesOperationResult.Failure -> {
                    if (result.error is DevicesOperationError.PermissionDenied) {
                        stopPolling()
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            initialLoadError = it.overview == null,
                        )
                    }
                }
            }
        }
    }

    fun onScreenActiveChanged(active: Boolean) {
        if (isScreenActive == active) return
        isScreenActive = active
        if (active) {
            // Avoid double request on cold start; only refresh immediately when returning from background
            val isReturningFromBackground = hasEverBeenActive
            hasEverBeenActive = true
            val shouldImmediatePoll = isReturningFromBackground && hasCompletedInitialLoad && !isInitialLoadInFlight
            if (hasCompletedInitialLoad || !isInitialLoadInFlight) {
                startPollingLoop(immediateFirstPoll = shouldImmediatePoll)
            }
        } else {
            stopPolling()
        }
    }

    private fun startPollingLoop(immediateFirstPoll: Boolean) {
        pollingJob?.cancel()
        if (activeCompanyId.isBlank()) return
        pollingJob =
            viewModelScope.launch {
                if (immediateFirstPoll) {
                    executePollTick()
                }
                while (isActive) {
                    delay(POLL_INTERVAL_MS)
                    if (isActive) {
                        executePollTick()
                    }
                }
            }
    }

    private suspend fun executePollTick() {
        val generation = pollGeneration
        val companyId = activeCompanyId
        if (companyId.isBlank()) return
        when (val result = getDevicesOverviewUseCase(companyId = companyId, forceRefresh = false)) {
            is DevicesOperationResult.Success -> {
                if (generation != pollGeneration || companyId != activeCompanyId) return
                hasCompletedInitialLoad = true
                hasActivePollingError = false
                applyOverview(result.data)
            }

            is DevicesOperationResult.Failure -> {
                if (generation != pollGeneration || companyId != activeCompanyId) return
                if (result.error is DevicesOperationError.PermissionDenied) {
                    stopPolling()
                    return
                }
                if (!hasActivePollingError) {
                    hasActivePollingError = true
                    enqueueNotice(
                        Notice(
                            type = NoticeType.Error,
                            title = NoticeText.Resource(Res.string.devices_polling_error),
                            key = "devices_polling_error",
                        ),
                    )
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            val overview = state.overview
            val visible =
                if (overview != null) {
                    DevicesListFilterAndSort.filterAndSort(overview, query)
                } else {
                    emptyList()
                }
            state.copy(searchQuery = query, visibleLocations = visible)
        }
    }

    fun onDeviceCardCopied(
        compositeId: String,
        success: Boolean,
    ) {
        enqueueNotice(
            if (success) {
                Notice(
                    type = NoticeType.Success,
                    title = NoticeText.Resource(Res.string.devices_copied_title),
                    message = NoticeText.Raw(compositeId),
                    key = "devices_copy",
                )
            } else {
                Notice(
                    type = NoticeType.Error,
                    title = NoticeText.Resource(Res.string.devices_copy_failed_title),
                    key = "devices_copy_failed",
                )
            },
        )
    }

    fun onNoticeConsumed(noticeId: Long) {
        _uiState.update { state ->
            state.copy(notices = state.notices.filterNot { it.id == noticeId })
        }
    }

    fun openAddLocation() {
        if (!_uiState.value.canCreate) return
        _uiState.update { it.copy(locationForm = LocationFormState()) }
    }

    fun openEditLocation(location: DeviceLocation) {
        if (!_uiState.value.canUpdate) return
        _uiState.update {
            it.copy(
                locationForm =
                    LocationFormState(
                        locationId = location.id,
                        name = location.name,
                    ),
            )
        }
    }

    fun updateLocationFormName(name: String) {
        _uiState.update { state ->
            val form = state.locationForm ?: return@update state
            state.copy(
                locationForm =
                    form.copy(
                        name = name,
                        idempotencyKey = generateIdempotencyKey(),
                        errorRes = null,
                    ),
            )
        }
    }

    fun dismissLocationForm() {
        _uiState.update { it.copy(locationForm = null) }
    }

    fun requestDeleteLocationConfirmation() {
        if (!_uiState.value.canDelete) return
        if (_uiState.value.editingLocationDevicesCount > 0) return
        _uiState.update { state ->
            val form = state.locationForm ?: return@update state
            state.copy(locationForm = form.copy(confirmDelete = true, errorRes = null))
        }
    }

    fun cancelDeleteLocationConfirmation() {
        _uiState.update { state ->
            val form = state.locationForm ?: return@update state
            state.copy(locationForm = form.copy(confirmDelete = false))
        }
    }

    fun submitLocationForm() {
        val form = _uiState.value.locationForm ?: return
        if (!form.isValid || form.isSubmitting) return
        stopPolling()
        val generation = ++pollGeneration
        _uiState.update { it.copy(locationForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            val result =
                if (form.locationId == null) {
                    createLocationUseCase(
                        companyId = activeCompanyId,
                        name = form.name,
                        idempotencyKey = form.idempotencyKey,
                    )
                } else {
                    updateLocationUseCase(
                        companyId = activeCompanyId,
                        locationId = form.locationId,
                        name = form.name,
                    )
                }

            if (generation != pollGeneration) return@launch
            when (result) {
                is DevicesOperationResult.Success -> {
                    _uiState.update { it.copy(locationForm = null) }
                    refreshAfterMutation()
                }

                is DevicesOperationResult.Failure -> {
                    val errorRes =
                        mapMutationError(
                            error = result.error,
                            isLocationDelete = false,
                        )
                    _uiState.update { state ->
                        state.copy(locationForm = state.locationForm?.copy(isSubmitting = false, errorRes = errorRes))
                    }
                    if (isScreenActive && result.error !is DevicesOperationError.PermissionDenied) {
                        startPollingLoop(immediateFirstPoll = false)
                    }
                }
            }
        }
    }

    fun confirmDeleteLocation() {
        val form = _uiState.value.locationForm ?: return
        val locationId = form.locationId ?: return
        if (!_uiState.value.canDelete || _uiState.value.editingLocationDevicesCount > 0 || form.isSubmitting) return

        stopPolling()
        val generation = ++pollGeneration
        _uiState.update { it.copy(locationForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            val result = deleteLocationUseCase(companyId = activeCompanyId, locationId = locationId)
            if (generation != pollGeneration) return@launch
            when (result) {
                is DevicesOperationResult.Success -> {
                    _uiState.update { it.copy(locationForm = null) }
                    refreshAfterMutation()
                }

                is DevicesOperationResult.Failure -> {
                    val errorRes = mapMutationError(result.error, isLocationDelete = true)
                    _uiState.update { state ->
                        state.copy(
                            locationForm =
                                state.locationForm?.copy(
                                    isSubmitting = false,
                                    confirmDelete = false,
                                    errorRes = errorRes,
                                ),
                        )
                    }
                    if (isScreenActive && result.error !is DevicesOperationError.PermissionDenied) {
                        startPollingLoop(immediateFirstPoll = false)
                    }
                }
            }
        }
    }

    fun openAddDevice(preselectedLocationId: String) {
        if (!_uiState.value.canCreate) return
        _uiState.update {
            it.copy(
                deviceForm =
                    DeviceFormState(
                        selectedLocationId = preselectedLocationId,
                    ),
            )
        }
    }

    fun openEditDevice(device: DeviceItem) {
        if (!_uiState.value.canUpdate) return
        _uiState.update {
            it.copy(
                deviceForm =
                    DeviceFormState(
                        deviceId = device.id,
                        name = device.name,
                        externalId = device.externalId,
                        selectedLocationId = device.locationId,
                    ),
            )
        }
    }

    fun updateDeviceFormName(name: String) {
        _uiState.update { state ->
            val form = state.deviceForm ?: return@update state
            state.copy(
                deviceForm =
                    form.copy(
                        name = name,
                        idempotencyKey = generateIdempotencyKey(),
                        errorRes = null,
                    ),
            )
        }
    }

    fun updateDeviceFormExternalId(externalId: String) {
        _uiState.update { state ->
            val form = state.deviceForm ?: return@update state
            state.copy(
                deviceForm =
                    form.copy(
                        externalId = externalId,
                        idempotencyKey = generateIdempotencyKey(),
                        errorRes = null,
                    ),
            )
        }
    }

    fun updateDeviceFormLocation(locationId: String) {
        _uiState.update { state ->
            val form = state.deviceForm ?: return@update state
            state.copy(
                deviceForm =
                    form.copy(
                        selectedLocationId = locationId,
                        idempotencyKey = generateIdempotencyKey(),
                        errorRes = null,
                    ),
            )
        }
    }

    fun dismissDeviceForm() {
        _uiState.update { it.copy(deviceForm = null) }
    }

    fun requestDeleteDeviceConfirmation() {
        if (!_uiState.value.canDelete) return
        _uiState.update { state ->
            val form = state.deviceForm ?: return@update state
            state.copy(deviceForm = form.copy(confirmDelete = true, errorRes = null))
        }
    }

    fun cancelDeleteDeviceConfirmation() {
        _uiState.update { state ->
            val form = state.deviceForm ?: return@update state
            state.copy(deviceForm = form.copy(confirmDelete = false))
        }
    }

    fun submitDeviceForm() {
        val form = _uiState.value.deviceForm ?: return
        val locationId = form.selectedLocationId ?: return
        if (!form.isValid || form.isSubmitting) return

        stopPolling()
        val generation = ++pollGeneration
        _uiState.update { it.copy(deviceForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            val result =
                if (form.deviceId == null) {
                    createDeviceUseCase(
                        companyId = activeCompanyId,
                        locationId = locationId,
                        externalId = form.externalId,
                        name = form.name,
                        idempotencyKey = form.idempotencyKey,
                    )
                } else {
                    updateDeviceUseCase(
                        companyId = activeCompanyId,
                        deviceId = form.deviceId,
                        locationId = locationId,
                        externalId = form.externalId,
                        name = form.name,
                    )
                }

            if (generation != pollGeneration) return@launch
            when (result) {
                is DevicesOperationResult.Success -> {
                    _uiState.update { it.copy(deviceForm = null) }
                    refreshAfterMutation()
                }

                is DevicesOperationResult.Failure -> {
                    val errorRes =
                        mapMutationError(
                            error = result.error,
                            isLocationDelete = false,
                        )
                    _uiState.update { state ->
                        state.copy(deviceForm = state.deviceForm?.copy(isSubmitting = false, errorRes = errorRes))
                    }
                    if (isScreenActive && result.error !is DevicesOperationError.PermissionDenied) {
                        startPollingLoop(immediateFirstPoll = false)
                    }
                }
            }
        }
    }

    fun confirmDeleteDevice() {
        val form = _uiState.value.deviceForm ?: return
        val deviceId = form.deviceId ?: return
        if (!_uiState.value.canDelete || form.isSubmitting) return

        stopPolling()
        val generation = ++pollGeneration
        _uiState.update { it.copy(deviceForm = form.copy(isSubmitting = true, errorRes = null)) }

        viewModelScope.launch {
            val result = deleteDeviceUseCase(companyId = activeCompanyId, deviceId = deviceId)
            if (generation != pollGeneration) return@launch
            when (result) {
                is DevicesOperationResult.Success -> {
                    _uiState.update { it.copy(deviceForm = null) }
                    refreshAfterMutation()
                }

                is DevicesOperationResult.Failure -> {
                    val errorRes =
                        mapMutationError(
                            error = result.error,
                            isLocationDelete = false,
                        )
                    _uiState.update { state ->
                        state.copy(
                            deviceForm =
                                state.deviceForm?.copy(
                                    isSubmitting = false,
                                    confirmDelete = false,
                                    errorRes = errorRes,
                                ),
                        )
                    }
                    if (isScreenActive && result.error !is DevicesOperationError.PermissionDenied) {
                        startPollingLoop(immediateFirstPoll = false)
                    }
                }
            }
        }
    }

    private suspend fun refreshAfterMutation() {
        val generation = pollGeneration
        when (val result = getDevicesOverviewUseCase(companyId = activeCompanyId, forceRefresh = true)) {
            is DevicesOperationResult.Success -> {
                if (generation != pollGeneration) return
                hasCompletedInitialLoad = true
                hasActivePollingError = false
                applyOverview(result.data)
                if (isScreenActive) startPollingLoop(immediateFirstPoll = false)
            }

            is DevicesOperationResult.Failure -> {
                if (generation != pollGeneration) return
                if (isScreenActive && result.error !is DevicesOperationError.PermissionDenied) {
                    startPollingLoop(immediateFirstPoll = false)
                }
            }
        }
    }

    private fun applyOverview(overview: DevicesOverview) {
        _uiState.update { state ->
            val sortedLocations =
                overview.locations.sortedWith(
                    compareBy({ it.name.lowercase() }, { it.id }),
                )
            val visible = DevicesListFilterAndSort.filterAndSort(overview, state.searchQuery)
            state.copy(
                isLoading = false,
                initialLoadError = false,
                overview = overview,
                visibleLocations = visible,
                allLocations = sortedLocations,
            )
        }
    }

    private fun enqueueNotice(notice: Notice) {
        _uiState.update { state ->
            if (notice.key != null && state.notices.any { it.key == notice.key }) {
                state
            } else {
                state.copy(notices = state.notices + notice)
            }
        }
    }

    private fun mapMutationError(
        error: DevicesOperationError,
        isLocationDelete: Boolean,
    ) = when (error) {
        is DevicesOperationError.Network -> Res.string.devices_error_no_connection

        is DevicesOperationError.Conflict ->
            if (isLocationDelete || error.errorCode == "LOCATION_NOT_EMPTY") {
                Res.string.devices_error_conflict_non_empty
            } else {
                Res.string.devices_error_conflict_duplicate
            }

        is DevicesOperationError.NotFound -> Res.string.devices_error_not_found

        is DevicesOperationError.Locked -> Res.string.devices_error_locked
        is DevicesOperationError.ValidationError -> Res.string.devices_error_validation
        else -> Res.string.devices_error_generic
    }

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    companion object {
        const val POLL_INTERVAL_MS: Long = 6_000L
    }
}
