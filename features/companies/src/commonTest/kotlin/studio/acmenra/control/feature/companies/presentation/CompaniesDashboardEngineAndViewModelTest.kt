package studio.acmenra.control.feature.companies.presentation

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
import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessRestriction
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.AuthorizedTenantContext
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.RefreshTenantUseCase
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.companies_error_account_frozen
import studio.acmenra.control.core.ui.generated.resources.companies_error_generic
import studio.acmenra.control.core.ui.generated.resources.companies_validation_extend_to_activate
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardEngine
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesErrorCode
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardStatusFilter
import studio.acmenra.control.feature.companies.domain.model.CompanyDevicesSummary
import studio.acmenra.control.feature.companies.domain.model.CompanyPriorityLevel
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest
import studio.acmenra.control.feature.companies.domain.usecase.CreateCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.FreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.GetCompaniesDashboardUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UnfreezeCompanyUseCase
import studio.acmenra.control.feature.companies.domain.usecase.UpdateCompanyUseCase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CompaniesDashboardEngineAndViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun readyState(
        permissions: Set<GlobalPermission> =
            setOf(
                GlobalPermission.COMPANIES_MONITOR,
                GlobalPermission.COMPANIES_CREATE,
                GlobalPermission.COMPANIES_UPDATE,
                GlobalPermission.COMPANIES_FREEZE,
            ),
        canBrowseAll: Boolean = true,
    ): GlobalAccessState.Ready =
        GlobalAccessState.Ready(
            context =
                GlobalUserContext(
                    userId = "usr_vendor",
                    serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                    globalPermissions = permissions,
                    defaultCompanyId = null,
                    canBrowseAllCompanies = canBrowseAll,
                    memberCompanies = emptyList(),
                ),
        )

    private fun tenantAuthorized(companyId: String): TenantContextState.Authorized =
        TenantContextState.Authorized(
            context =
                AuthorizedTenantContext(
                    userId = "usr_vendor",
                    companyId = companyId,
                    companyName = "Company $companyId",
                    tenantRevision = 1L,
                    accessRevision = "rev_1",
                    companyStatus = CompanyStatus.ACTIVE,
                    accessStatus = AccessStatus.ACTIVE,
                    activeOrigins = setOf(AccessOrigin.VENDOR_GLOBAL),
                    rawTenantPermissions = emptySet(),
                    rawSupportPermissions = emptySet(),
                    permissionSources = emptyMap(),
                    supportGrant = null,
                ),
            sessionRevision = 1L,
        )

    private fun item(
        id: String,
        name: String = "Co $id",
        tz: String = "Europe/Moscow",
        status: CompanyStatus = CompanyStatus.ACTIVE,
        restriction: AccessRestriction? = null,
        isBillingExpired: Boolean = false,
        expiresAt: LocalDate? = LocalDate(2027, 1, 1),
        errors: Int = 0,
        warnings: Int = 0,
        unknowns: Int = 0,
        online: Int = 10,
    ): CompanyDashboardItem =
        CompanyDashboardItem(
            id = id,
            name = name,
            businessTimezone = tz,
            status = status,
            restriction = restriction,
            isBillingExpired = isBillingExpired,
            expiresAt = expiresAt,
            activeEmployeesCount = 5,
            maxEmployees = 10,
            devicesSummary = CompanyDevicesSummary(errors, warnings, unknowns, online),
        )

    private class FakeHarness(
        initialGlobal: GlobalAccessState,
        initialTenant: TenantContextState = TenantContextState.NotSelected,
    ) {
        val globalFlow = MutableStateFlow(initialGlobal)
        val tenantFlow = MutableStateFlow(initialTenant)
        var globalRefreshCalls = 0
        var tenantRefreshCalls = 0
        var dashboardCalls = 0
        var createCalls = 0
        var patchCalls = 0
        var freezeCalls = 0
        var unfreezeCalls = 0

        var dashboardHandler: suspend (Boolean) -> CompaniesOperationResult<CompaniesDashboardSnapshot> = {
            CompaniesOperationResult.Success(
                CompaniesDashboardSnapshot(
                    serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                    companies = emptyList(),
                ),
            )
        }
        var createHandler: suspend (CreateCompanyRequest) -> CompaniesOperationResult<CompanyDashboardItem> = {
            CompaniesOperationResult.Failure(CompaniesOperationError.Unknown())
        }
        var updateHandler: suspend (String, UpdateCompanyRequest) -> CompaniesOperationResult<CompanyDashboardItem> = {
            _,
            _,
            ->
            CompaniesOperationResult.Failure(CompaniesOperationError.Unknown())
        }
        var freezeHandler: suspend (String, FreezeCompanyRequest) -> CompaniesOperationResult<CompanyDashboardItem> = {
            _,
            _,
            ->
            CompaniesOperationResult.Failure(CompaniesOperationError.Unknown())
        }
        var unfreezeHandler: suspend (String) -> CompaniesOperationResult<CompanyDashboardItem> = {
            CompaniesOperationResult.Failure(CompaniesOperationError.Unknown())
        }

        fun createViewModel(
            store: ViewModelStore,
            pollIntervalMs: Long = 10_000L,
        ): CompaniesDashboardViewModel {
            val factory =
                viewModelFactory {
                    initializer {
                        CompaniesDashboardViewModel(
                            observeGlobalAccessUseCase =
                                object : ObserveGlobalAccessUseCase {
                                    override fun invoke(): StateFlow<GlobalAccessState> = globalFlow
                                },
                            refreshGlobalAccessUseCase =
                                object : RefreshGlobalAccessUseCase {
                                    override suspend fun invoke(force: Boolean) {
                                        globalRefreshCalls++
                                    }
                                },
                            observeTenantContextUseCase =
                                object : ObserveTenantContextUseCase {
                                    override fun invoke(): StateFlow<TenantContextState> = tenantFlow
                                },
                            refreshTenantUseCase =
                                object : RefreshTenantUseCase {
                                    override suspend fun invoke(force: Boolean) {
                                        tenantRefreshCalls++
                                    }
                                },
                            getCompaniesDashboardUseCase =
                                object : GetCompaniesDashboardUseCase {
                                    override suspend fun invoke(
                                        forceRefresh: Boolean,
                                    ): CompaniesOperationResult<CompaniesDashboardSnapshot> {
                                        dashboardCalls++
                                        return dashboardHandler(forceRefresh)
                                    }
                                },
                            createCompanyUseCase =
                                object : CreateCompanyUseCase {
                                    override suspend fun invoke(request: CreateCompanyRequest) =
                                        run {
                                            createCalls++
                                            createHandler(request)
                                        }
                                },
                            updateCompanyUseCase =
                                object : UpdateCompanyUseCase {
                                    override suspend fun invoke(
                                        companyId: String,
                                        request: UpdateCompanyRequest,
                                    ) = run {
                                        patchCalls++
                                        updateHandler(companyId, request)
                                    }
                                },
                            freezeCompanyUseCase =
                                object : FreezeCompanyUseCase {
                                    override suspend fun invoke(
                                        companyId: String,
                                        request: FreezeCompanyRequest,
                                    ) = run {
                                        freezeCalls++
                                        freezeHandler(companyId, request)
                                    }
                                },
                            unfreezeCompanyUseCase =
                                object : UnfreezeCompanyUseCase {
                                    override suspend fun invoke(companyId: String) =
                                        run {
                                            unfreezeCalls++
                                            unfreezeHandler(companyId)
                                        }
                                },
                            pollIntervalMs = pollIntervalMs,
                            systemTimezoneProvider = { "Europe/Moscow" },
                        )
                    }
                }
            return ViewModelProvider.create(store, factory)[CompaniesDashboardViewModel::class]
        }
    }

    @Test
    fun manualRefreshAndRetryKeepOnePollingLoop() =
        runTest(testDispatcher) {
            val harness = FakeHarness(readyState())
            val store = ViewModelStore()
            val vm = harness.createViewModel(store)
            try {
                runCurrent()
                vm.onManualRefresh()
                runCurrent()
                vm.onRetryLoad()
                runCurrent()
                assertEquals(3, harness.dashboardCalls)
                advanceTimeBy(20_001L)
                runCurrent()
                assertEquals(5, harness.dashboardCalls)
            } finally {
                vm.onScreenVisibilityChanged(false)
                store.clear()
            }
        }

    @Test
    fun dashboardEngineEnforcesPriorityLadderTimezoneExpiryAndPresenceFilters() {
        // 22:30 UTC Dec 8 is already Dec 9 in Europe/Moscow (+03), still Dec 8 in UTC
        val boundaryTime = Instant.parse("2026-12-08T22:30:00Z")
        val criticalAndExpiring =
            item(
                id = "c_crit",
                name = "Beta",
                tz = "UTC",
                expiresAt = LocalDate(2026, 12, 11),
                errors = 2,
            )
        val moscowExpired =
            item(
                id = "c_exp_msk",
                name = "Alpha",
                tz = "Europe/Moscow",
                status = CompanyStatus.RESTRICTED,
                restriction =
                    AccessRestriction(
                        type = RestrictionType.BILLING_DEBT,
                        reason = "Expired",
                        restrictedAt = null,
                        untilAt = null,
                        supportContact = null,
                    ),
                isBillingExpired = true,
                expiresAt = LocalDate(2026, 12, 8),
            )
        val utcBoundaryNotExpired =
            item(
                id = "c_exp_utc",
                name = "Gamma",
                tz = "UTC",
                expiresAt = LocalDate(2026, 12, 8),
            )
        val warningCo = item(id = "c_warn", name = "Delta", tz = "UTC", warnings = 2)
        val unknownCo = item(id = "c_unk", name = "Epsilon", tz = "UTC", unknowns = 3)
        val expiringDay6 =
            item(
                id = "c_exp6",
                name = "Zeta",
                tz = "UTC",
                expiresAt = LocalDate(2026, 12, 14),
            )
        val normalDay7 =
            item(
                id = "c_norm7",
                name = "Eta",
                tz = "UTC",
                expiresAt = LocalDate(2026, 12, 15),
            )
        val manualInactive =
            item(
                id = "c_inact",
                name = "Theta",
                tz = "UTC",
                status = CompanyStatus.RESTRICTED,
                restriction =
                    AccessRestriction(
                        type = RestrictionType.ADMIN_BLOCKED,
                        reason = "Audit",
                        restrictedAt = null,
                        untilAt = null,
                        supportContact = null,
                    ),
                expiresAt = LocalDate(2027, 5, 1),
            )

        val snapshot =
            CompaniesDashboardSnapshot(
                serverTime = boundaryTime,
                companies =
                    listOf(
                        manualInactive,
                        normalDay7,
                        expiringDay6,
                        unknownCo,
                        warningCo,
                        utcBoundaryNotExpired,
                        moscowExpired,
                        criticalAndExpiring,
                    ),
            )

        val ordered = CompaniesDashboardEngine.filterAndSort(snapshot, "", CompanyDashboardStatusFilter.ALL)
        assertEquals(
            listOf(
                "c_crit",
                "c_exp_msk",
                "c_warn",
                "c_unk",
                "c_exp_utc",
                "c_exp6",
                "c_norm7",
                "c_inact",
            ),
            ordered.map { it.item.id },
        )
        assertEquals(CompanyPriorityLevel.CRITICAL, ordered[0].priority)
        assertEquals(CompanyPriorityLevel.EXPIRED, ordered[1].priority)
        assertEquals(CompanyPriorityLevel.WARNING, ordered[2].priority)
        assertEquals(CompanyPriorityLevel.UNKNOWN, ordered[3].priority)
        assertEquals(CompanyPriorityLevel.EXPIRING_SOON, ordered[4].priority)
        assertFalse(ordered[4].isDateExpired)
        assertEquals(CompanyPriorityLevel.NORMAL, ordered[6].priority)
        assertEquals(CompanyPriorityLevel.INACTIVE, ordered[7].priority)

        // Feature-presence filtering: c_crit has ERROR AND 3 days left -> appears in both CRITICAL and EXPIRING_SOON
        val expiringFiltered =
            CompaniesDashboardEngine
                .filterAndSort(snapshot, "", CompanyDashboardStatusFilter.EXPIRING_SOON)
                .map { it.item.id }
        assertEquals(listOf("c_crit", "c_exp_utc", "c_exp6"), expiringFiltered)

        // Separation between EXPIRED (BILLING_DEBT) and INACTIVE (manual freeze)
        assertEquals(
            listOf("c_exp_msk"),
            CompaniesDashboardEngine
                .filterAndSort(snapshot, "", CompanyDashboardStatusFilter.EXPIRED)
                .map { it.item.id },
        )
        assertEquals(
            listOf("c_inact"),
            CompaniesDashboardEngine
                .filterAndSort(snapshot, "", CompanyDashboardStatusFilter.INACTIVE)
                .map { it.item.id },
        )
    }

    @Test
    fun pollingPausesForDialogsAndBackgroundStopsOn403AndDeduplicatesNetworkErrors() =
        runTest(testDispatcher) {
            val harness = FakeHarness(readyState())
            val snap =
                CompaniesDashboardSnapshot(
                    serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                    companies = listOf(item("comp_1")),
                )
            harness.dashboardHandler = { CompaniesOperationResult.Success(snap) }
            val store = ViewModelStore()
            val vm = harness.createViewModel(store, pollIntervalMs = 10_000L)
            try {
                runCurrent()
                assertEquals(1, harness.dashboardCalls)

                // 10s poll fires when active and no dialog
                advanceTimeBy(10_000L)
                runCurrent()
                assertEquals(2, harness.dashboardCalls)

                // Network error deduped by Notice key
                harness.dashboardHandler = {
                    CompaniesOperationResult.Failure(CompaniesOperationError.Network("offline"))
                }
                advanceTimeBy(10_000L)
                runCurrent()
                advanceTimeBy(10_000L)
                runCurrent()
                assertEquals(4, harness.dashboardCalls)
                assertEquals(1, vm.state.value.notices.size)

                // Open create dialog pauses polling
                vm.onOpenCreateDialog()
                advanceTimeBy(25_000L)
                runCurrent()
                assertEquals(4, harness.dashboardCalls)

                // Close dialog resumes polling, background pauses polling
                vm.onDismissCreateDialog()
                vm.onScreenVisibilityChanged(false)
                advanceTimeBy(25_000L)
                runCurrent()
                assertEquals(4, harness.dashboardCalls)
                vm.onScreenVisibilityChanged(true)
                runCurrent()

                // 403 stops polling permanently until retry
                harness.dashboardHandler = {
                    CompaniesOperationResult.Failure(CompaniesOperationError.PermissionDenied())
                }
                advanceTimeBy(10_000L)
                runCurrent()
                assertEquals(5, harness.dashboardCalls)
                advanceTimeBy(30_000L)
                runCurrent()
                assertEquals(5, harness.dashboardCalls)
            } finally {
                vm.onScreenVisibilityChanged(false)
                store.clear()
            }
        }

    @Test
    fun editOrchestrationStalePollRaceGuardAndRevocationHandlingWorkProperly() =
        runTest(testDispatcher) {
            val expiredCompany =
                item(
                    id = "comp_exp",
                    name = "Old Name",
                    status = CompanyStatus.RESTRICTED,
                    restriction =
                        AccessRestriction(
                            type = RestrictionType.BILLING_DEBT,
                            reason = "Expired",
                            restrictedAt = null,
                            untilAt = null,
                            supportContact = null,
                        ),
                    isBillingExpired = true,
                    expiresAt = LocalDate(2026, 12, 1),
                )
            val activeCompany = item(id = "comp_act", name = "Active Co")
            val stalePollGate = CompletableDeferred<CompaniesOperationResult<CompaniesDashboardSnapshot>>()
            val harness =
                FakeHarness(
                    initialGlobal = readyState(),
                    initialTenant = tenantAuthorized("comp_exp"),
                )
            harness.dashboardHandler = { force ->
                if (!force && harness.dashboardCalls == 2) {
                    stalePollGate.await()
                } else {
                    CompaniesOperationResult.Success(
                        CompaniesDashboardSnapshot(
                            serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                            companies = listOf(expiredCompany, activeCompany),
                        ),
                    )
                }
            }
            val store = ViewModelStore()
            val vm = harness.createViewModel(store, pollIntervalMs = 10_000L)
            try {
                runCurrent()

                // Start 10s tick that suspends in flight
                advanceTimeBy(10_000L)
                runCurrent()

                // Edit expired company: toggling isActive=true without extending date is blocked inline
                val cardExpired =
                    vm.state.value.visibleCards
                        .first { it.item.id == "comp_exp" }
                vm.onOpenEditDialog(cardExpired)
                vm.onUpdateEditDialog { it.copy(isActive = true) }
                val activeEditDlg = assertNotNull(vm.state.value.editDialog)
                assertEquals(
                    Res.string.companies_validation_extend_to_activate,
                    activeEditDlg.expiresAtErrorRes,
                )

                // Extending date to permanent auto-unfreezes via PATCH: must NOT send redundant POST /unfreeze
                val patchedActive =
                    expiredCompany.copy(
                        status = CompanyStatus.ACTIVE,
                        restriction = null,
                        isBillingExpired = false,
                        expiresAt = null,
                    )
                harness.updateHandler = { _, req ->
                    assertTrue(req.clearExpiresAt)
                    CompaniesOperationResult.Success(patchedActive)
                }
                harness.dashboardHandler = {
                    CompaniesOperationResult.Success(
                        CompaniesDashboardSnapshot(
                            serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                            companies = listOf(patchedActive, activeCompany),
                        ),
                    )
                }
                vm.onUpdateEditDialog { it.copy(isPermanent = true) }
                vm.onSubmitEditDialog()
                runCurrent()

                assertNull(vm.state.value.editDialog)
                assertEquals(1, harness.patchCalls)
                assertEquals(0, harness.unfreezeCalls)
                assertEquals(1, harness.globalRefreshCalls)
                assertEquals(1, harness.tenantRefreshCalls)

                // Completing stale poll with old snapshot does NOT clobber patchedActive
                stalePollGate.complete(
                    CompaniesOperationResult.Success(
                        CompaniesDashboardSnapshot(
                            serverTime = Instant.parse("2026-12-08T10:00:00Z"),
                            companies = listOf(expiredCompany),
                        ),
                    ),
                )
                runCurrent()
                assertTrue(
                    vm.state.value.visibleCards
                        .any { it.item.id == "comp_exp" && !it.item.isRestricted },
                )

                // Partial failure in EditDialog: PATCH succeeds, /freeze fails -> retry skips PATCH
                val activeCard =
                    vm.state.value.visibleCards
                        .first { it.item.id == "comp_act" }
                val renamedActive = activeCompany.copy(name = "Renamed Co")
                harness.updateHandler = { _, _ -> CompaniesOperationResult.Success(renamedActive) }
                harness.freezeHandler = { _, _ ->
                    CompaniesOperationResult.Failure(CompaniesOperationError.Unknown("fail freeze"))
                }
                vm.onOpenEditDialog(activeCard)
                vm.onUpdateEditDialog {
                    it.copy(name = "Renamed Co", isActive = false, freezeReason = "Maintenance")
                }
                vm.onSubmitEditDialog()
                runCurrent()

                val retryDialog = assertNotNull(vm.state.value.editDialog)
                assertEquals("Renamed Co", retryDialog.initialName)
                assertEquals(Res.string.companies_error_generic, retryDialog.formErrorRes)
                assertEquals(2, harness.patchCalls)
                assertEquals(1, harness.freezeCalls)

                harness.freezeHandler = { _, _ ->
                    CompaniesOperationResult.Success(renamedActive.copy(status = CompanyStatus.RESTRICTED))
                }
                vm.onSubmitEditDialog()
                runCurrent()
                assertNull(vm.state.value.editDialog)
                assertEquals(2, harness.patchCalls)
                assertEquals(2, harness.freezeCalls)

                // Create ACCOUNT_FROZEN error sets inline email error & keeps dialog open
                vm.onOpenCreateDialog()
                vm.onUpdateCreateDialog {
                    it.copy(
                        name = "New Co",
                        responsibleEmail = "frozen@amber.ru",
                        responsibleFullName = "Owner",
                        isPermanent = true,
                    )
                }
                harness.createHandler = {
                    CompaniesOperationResult.Failure(
                        CompaniesOperationError.Conflict(CompaniesErrorCode.ACCOUNT_FROZEN),
                    )
                }
                vm.onSubmitCreateDialog()
                runCurrent()
                val createErr = assertNotNull(vm.state.value.createDialog)
                assertEquals(Res.string.companies_error_account_frozen, createErr.emailErrorRes)

                // Revoking permissions closes matching dialogs automatically
                vm.onDismissCreateDialog()
                vm.onOpenEditDialog(activeCard)
                harness.globalFlow.value =
                    readyState(
                        permissions = setOf(GlobalPermission.COMPANIES_MONITOR, GlobalPermission.COMPANIES_UPDATE),
                    )
                runCurrent()
                val afterFreezeRevoke = assertNotNull(vm.state.value.editDialog)
                assertFalse(afterFreezeRevoke.canToggleFreeze)

                harness.globalFlow.value = readyState(permissions = setOf(GlobalPermission.COMPANIES_MONITOR))
                runCurrent()
                assertNull(vm.state.value.editDialog)

                // Unfreeze dialog blocked when COMPANIES_FREEZE is revoked, and blocked from confirming when expired
                vm.onOpenUnfreezeDialog(cardExpired)
                assertNull(vm.state.value.unfreezeDialog)

                harness.globalFlow.value =
                    readyState(
                        permissions = setOf(GlobalPermission.COMPANIES_MONITOR, GlobalPermission.COMPANIES_FREEZE),
                    )
                runCurrent()
                vm.onOpenUnfreezeDialog(cardExpired)
                val unfreezeDlg = assertNotNull(vm.state.value.unfreezeDialog)
                assertFalse(unfreezeDlg.canConfirm)
            } finally {
                vm.onScreenVisibilityChanged(false)
                store.clear()
            }
        }
}
