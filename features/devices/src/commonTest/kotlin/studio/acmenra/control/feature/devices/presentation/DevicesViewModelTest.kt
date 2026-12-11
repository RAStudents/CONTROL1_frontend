package studio.acmenra.control.feature.devices.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.AuthorizedTenantContext
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.devices_error_no_connection
import studio.acmenra.control.core.ui.generated.resources.devices_error_not_found
import studio.acmenra.control.feature.devices.di.devicesMockEnvironmentModule
import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DeviceStatus
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.impl.CreateDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.CreateLocationUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.DeleteDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.DeleteLocationUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.GetDevicesOverviewUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.UpdateDeviceUseCaseImpl
import studio.acmenra.control.feature.devices.domain.usecase.impl.UpdateLocationUseCaseImpl
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun authorizedState(
        companyId: String = "comp_1",
        permissions: Set<TenantPermission> =
            setOf(
                TenantPermission.DEVICES_READ,
                TenantPermission.DEVICES_CREATE,
                TenantPermission.DEVICES_UPDATE,
                TenantPermission.DEVICES_DELETE,
            ),
        sessionRevision: Long = 1L,
    ): TenantContextState.Authorized =
        TenantContextState.Authorized(
            context =
                AuthorizedTenantContext(
                    userId = "user_1",
                    companyId = companyId,
                    companyName = "Company $companyId",
                    tenantRevision = 1L,
                    accessRevision = "rev_1",
                    companyStatus = CompanyStatus.ACTIVE,
                    accessStatus = AccessStatus.ACTIVE,
                    activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
                    rawTenantPermissions = permissions,
                    rawSupportPermissions = emptySet(),
                    permissionSources = emptyMap(),
                    supportGrant = null,
                ),
            sessionRevision = sessionRevision,
        )

    private class FakeDevicesRepository : DevicesRepository {
        var overviewCalls = 0
        var nextOverviewResult: suspend (String) -> DevicesOperationResult<DevicesOverview> = {
            DevicesOperationResult.Success(
                DevicesOverview(
                    locations = listOf(DeviceLocation("loc_1", "Цех 1")),
                    devices = listOf(DeviceItem("dev_1", "loc_1", "ext_1", "Cam 1", DeviceStatus.ONLINE_OK)),
                ),
            )
        }

        override suspend fun getOverview(
            companyId: String,
            forceRefresh: Boolean,
        ): DevicesOperationResult<DevicesOverview> {
            overviewCalls++
            return nextOverviewResult(companyId)
        }

        override suspend fun createLocation(
            companyId: String,
            name: String,
            idempotencyKey: String,
        ): DevicesOperationResult<DeviceLocation> = DevicesOperationResult.Success(DeviceLocation("loc_new", name))

        override suspend fun updateLocation(
            companyId: String,
            locationId: String,
            name: String,
        ): DevicesOperationResult<DeviceLocation> = DevicesOperationResult.Success(DeviceLocation(locationId, name))

        override suspend fun deleteLocation(
            companyId: String,
            locationId: String,
        ): DevicesOperationResult<Unit> = DevicesOperationResult.Success(Unit)

        override suspend fun createDevice(
            companyId: String,
            locationId: String,
            externalId: String,
            name: String,
            idempotencyKey: String,
        ): DevicesOperationResult<DeviceItem> =
            DevicesOperationResult.Success(DeviceItem("dev_new", locationId, externalId, name, DeviceStatus.UNKNOWN))

        override suspend fun updateDevice(
            companyId: String,
            deviceId: String,
            locationId: String,
            externalId: String,
            name: String,
        ): DevicesOperationResult<DeviceItem> =
            DevicesOperationResult.Success(DeviceItem(deviceId, locationId, externalId, name, DeviceStatus.ONLINE_OK))

        override suspend fun deleteDevice(
            companyId: String,
            deviceId: String,
        ): DevicesOperationResult<Unit> = DevicesOperationResult.Success(Unit)
    }

    private fun createViewModel(
        repo: FakeDevicesRepository,
        tenantFlow: MutableStateFlow<TenantContextState>,
        store: ViewModelStore,
        companyId: String = "comp_1",
    ): DevicesViewModel {
        val observeUseCase =
            object : ObserveTenantContextUseCase {
                override fun invoke(): StateFlow<TenantContextState> = tenantFlow
            }
        val factory =
            viewModelFactory {
                initializer {
                    DevicesViewModel(
                        initialCompanyId = companyId,
                        observeTenantContextUseCase = observeUseCase,
                        getDevicesOverviewUseCase = GetDevicesOverviewUseCaseImpl(repo),
                        createLocationUseCase = CreateLocationUseCaseImpl(repo),
                        updateLocationUseCase = UpdateLocationUseCaseImpl(repo),
                        deleteLocationUseCase = DeleteLocationUseCaseImpl(repo),
                        createDeviceUseCase = CreateDeviceUseCaseImpl(repo),
                        updateDeviceUseCase = UpdateDeviceUseCaseImpl(repo),
                        deleteDeviceUseCase = DeleteDeviceUseCaseImpl(repo),
                    )
                }
            }
        return ViewModelProvider.create(store, factory)[DevicesViewModel::class]
    }

    @Test
    fun `device history access requires device read and follows the active session`() =
        runTest(testDispatcher) {
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState(permissions = emptySet()))
            val store = ViewModelStore()
            val vm = createViewModel(FakeDevicesRepository(), tenantFlow, store)
            try {
                runCurrent()
                assertNull(vm.uiState.value.detailsSessionRevision)

                tenantFlow.value = authorizedState(permissions = setOf(TenantPermission.DEVICES_READ))
                runCurrent()
                assertEquals(1L, vm.uiState.value.detailsSessionRevision)

                tenantFlow.value = authorizedState(sessionRevision = 2L)
                runCurrent()
                assertEquals(2L, vm.uiState.value.detailsSessionRevision)

                tenantFlow.value = authorizedState(permissions = setOf(TenantPermission.DEVICES_UPDATE))
                runCurrent()
                assertNull(vm.uiState.value.detailsSessionRevision)

                tenantFlow.value = TenantContextState.NotSelected
                runCurrent()
                assertNull(vm.uiState.value.detailsSessionRevision)
            } finally {
                store.clear()
            }
        }

    @Test
    fun `polling runs every 6s when active and pauses when inactive`() =
        runTest(testDispatcher) {
            val repo = FakeDevicesRepository()
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val store = ViewModelStore()
            val vm = createViewModel(repo, tenantFlow, store)
            try {
                runCurrent()
                assertEquals(1, repo.overviewCalls)

                vm.onScreenActiveChanged(true)
                runCurrent()
                advanceTimeBy(6_000L)
                runCurrent()
                assertEquals(2, repo.overviewCalls)

                vm.onScreenActiveChanged(false)
                advanceTimeBy(6_000L)
                runCurrent()
                assertEquals(2, repo.overviewCalls)
            } finally {
                vm.onScreenActiveChanged(false)
                store.clear()
            }
        }

    @Test
    fun `returning from background refreshes immediately and 403 stops polling`() =
        runTest(testDispatcher) {
            val repo = FakeDevicesRepository()
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val store = ViewModelStore()
            val vm = createViewModel(repo, tenantFlow, store)
            try {
                runCurrent()
                vm.onScreenActiveChanged(true)
                runCurrent()
                vm.onScreenActiveChanged(false)

                // Return from background -> immediate refresh
                vm.onScreenActiveChanged(true)
                runCurrent()
                assertEquals(2, repo.overviewCalls)

                // 403 stops polling
                repo.nextOverviewResult = { DevicesOperationResult.Failure(DevicesOperationError.PermissionDenied()) }
                advanceTimeBy(6_000L)
                runCurrent()
                assertEquals(3, repo.overviewCalls)

                advanceTimeBy(6_000L)
                runCurrent()
                assertEquals(3, repo.overviewCalls)
            } finally {
                vm.onScreenActiveChanged(false)
                store.clear()
            }
        }

    @Test
    fun `revoking update permission closes open edit dialog and polling errors are deduplicated`() =
        runTest(testDispatcher) {
            val repo = FakeDevicesRepository()
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val store = ViewModelStore()
            val vm = createViewModel(repo, tenantFlow, store)

            runCurrent()
            vm.onScreenActiveChanged(true)
            vm.openEditLocation(DeviceLocation("loc_1", "Цех 1"))
            assertTrue(vm.uiState.value.locationForm != null)

            // Revoke DEVICES_UPDATE
            tenantFlow.value = authorizedState(permissions = setOf(TenantPermission.DEVICES_READ))
            runCurrent()
            assertNull(vm.uiState.value.locationForm)
            assertFalse(vm.uiState.value.canUpdate)

            // Polling network error deduplicated
            repo.nextOverviewResult = { DevicesOperationResult.Failure(DevicesOperationError.Network("offline")) }
            advanceTimeBy(6_000L)
            runCurrent()
            assertEquals(1, vm.uiState.value.notices.size)

            advanceTimeBy(6_000L)
            runCurrent()
            assertEquals(1, vm.uiState.value.notices.size)
            vm.onScreenActiveChanged(false)
            store.clear()
        }

    @Test
    fun `stale polling response is discarded when mutation increments pollGeneration`() =
        runTest(testDispatcher) {
            val repo = FakeDevicesRepository()
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val store = ViewModelStore()
            val vm = createViewModel(repo, tenantFlow, store)
            runCurrent()

            val staleGate = CompletableDeferred<DevicesOperationResult<DevicesOverview>>()
            var callIndex = 0
            repo.nextOverviewResult = {
                callIndex++
                if (callIndex == 1) {
                    staleGate.await()
                } else {
                    DevicesOperationResult.Success(
                        DevicesOverview(
                            locations = listOf(DeviceLocation("loc_fresh", "Свежее место")),
                            devices = emptyList(),
                        ),
                    )
                }
            }

            vm.onScreenActiveChanged(true)
            advanceTimeBy(6_000L)
            runCurrent() // Stale poll is now suspended at staleGate

            // Trigger mutation while stale poll is in flight
            vm.openAddLocation()
            vm.updateLocationFormName("Свежее место")
            vm.submitLocationForm()
            runCurrent()

            assertEquals(
                "loc_fresh",
                vm.uiState.value.allLocations
                    .first()
                    .id,
            )

            // Complete stale poll with old data -> must be ignored
            staleGate.complete(
                DevicesOperationResult.Success(
                    DevicesOverview(
                        locations = listOf(DeviceLocation("loc_stale", "Устаревшее")),
                        devices = emptyList(),
                    ),
                ),
            )
            runCurrent()
            assertEquals(
                "loc_fresh",
                vm.uiState.value.allLocations
                    .first()
                    .id,
            )
            vm.onScreenActiveChanged(false)
            store.clear()
        }

    @Test
    fun `network error and 404 during createLocation show distinct messages`() =
        runTest(testDispatcher) {
            val repo =
                object : DevicesRepository by FakeDevicesRepository() {
                    var createResult: DevicesOperationResult<DeviceLocation> =
                        DevicesOperationResult.Failure(DevicesOperationError.Network("offline"))

                    override suspend fun createLocation(
                        companyId: String,
                        name: String,
                        idempotencyKey: String,
                    ): DevicesOperationResult<DeviceLocation> = createResult
                }
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val store = ViewModelStore()
            val observeUseCase =
                object : ObserveTenantContextUseCase {
                    override fun invoke(): StateFlow<TenantContextState> = tenantFlow
                }
            val factory =
                viewModelFactory {
                    initializer {
                        DevicesViewModel(
                            initialCompanyId = "comp_1",
                            observeTenantContextUseCase = observeUseCase,
                            getDevicesOverviewUseCase = GetDevicesOverviewUseCaseImpl(repo),
                            createLocationUseCase = CreateLocationUseCaseImpl(repo),
                            updateLocationUseCase = UpdateLocationUseCaseImpl(repo),
                            deleteLocationUseCase = DeleteLocationUseCaseImpl(repo),
                            createDeviceUseCase = CreateDeviceUseCaseImpl(repo),
                            updateDeviceUseCase = UpdateDeviceUseCaseImpl(repo),
                            deleteDeviceUseCase = DeleteDeviceUseCaseImpl(repo),
                        )
                    }
                }
            val vm = ViewModelProvider.create(store, factory)[DevicesViewModel::class]
            try {
                runCurrent()
                vm.openAddLocation()
                vm.updateLocationFormName("Новое место")
                vm.submitLocationForm()
                runCurrent()
                assertEquals(
                    Res.string.devices_error_no_connection,
                    vm.uiState.value.locationForm
                        ?.errorRes,
                )

                repo.createResult = DevicesOperationResult.Failure(DevicesOperationError.NotFound())
                vm.submitLocationForm()
                runCurrent()
                assertEquals(
                    Res.string.devices_error_not_found,
                    vm.uiState.value.locationForm
                        ?.errorRes,
                )
            } finally {
                vm.onScreenActiveChanged(false)
                store.clear()
            }
        }

    @Test
    fun `koin mock environment module supports creating and deleting locations and devices`() =
        runTest(testDispatcher) {
            val tenantFlow = MutableStateFlow<TenantContextState>(authorizedState())
            val observeUseCase =
                object : ObserveTenantContextUseCase {
                    override fun invoke(): StateFlow<TenantContextState> = tenantFlow
                }
            val app =
                koinApplication {
                    modules(
                        module {
                            single<ObserveTenantContextUseCase> { observeUseCase }
                        },
                        devicesMockEnvironmentModule,
                    )
                }
            val vm = app.koin.get<DevicesViewModel> { parametersOf("comp_1") }
            try {
                runCurrent()
                val initialLocationsCount = vm.uiState.value.allLocations.size
                assertTrue(initialLocationsCount > 0)

                vm.openAddLocation()
                vm.updateLocationFormName("Новый ангар")
                vm.submitLocationForm()
                runCurrent()

                val createdLoc =
                    vm.uiState.value.allLocations
                        .first { it.name == "Новый ангар" }
                assertEquals(initialLocationsCount + 1, vm.uiState.value.allLocations.size)

                vm.openAddDevice(createdLoc.id)
                vm.updateDeviceFormName("Тестовая камера")
                vm.updateDeviceFormExternalId("uuid-test-1")
                vm.submitDeviceForm()
                runCurrent()

                val createdDev =
                    vm.uiState.value.overview!!
                        .devices
                        .first { it.externalId == "uuid-test-1" }
                assertEquals(createdLoc.id, createdDev.locationId)

                // Delete device, then delete empty location
                vm.openEditDevice(createdDev)
                vm.requestDeleteDeviceConfirmation()
                vm.confirmDeleteDevice()
                runCurrent()
                assertTrue(
                    vm.uiState.value.overview!!
                        .devices
                        .none { it.id == createdDev.id },
                )

                vm.openEditLocation(createdLoc)
                vm.requestDeleteLocationConfirmation()
                vm.confirmDeleteLocation()
                runCurrent()
                assertEquals(initialLocationsCount, vm.uiState.value.allLocations.size)
            } finally {
                vm.onScreenActiveChanged(false)
                app.close()
            }
        }
}
