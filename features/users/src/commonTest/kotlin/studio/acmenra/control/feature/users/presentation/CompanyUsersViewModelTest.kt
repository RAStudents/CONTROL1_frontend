package studio.acmenra.control.feature.users.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.AccessStatus
import studio.acmenra.control.core.access.domain.model.AuthorizedTenantContext
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_error_employee_limit_reached
import studio.acmenra.control.core.ui.generated.resources.users_error_privilege_escalation
import studio.acmenra.control.core.ui.generated.resources.users_notice_attached_existing
import studio.acmenra.control.core.ui.generated.resources.users_notice_created_new
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_format
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_past
import studio.acmenra.control.core.ui.generated.resources.users_validation_date_required
import studio.acmenra.control.core.ui.generated.resources.users_validation_email_invalid
import studio.acmenra.control.core.ui.generated.resources.users_validation_full_name_required
import studio.acmenra.control.core.ui.generated.resources.users_validation_transfer_same_email
import studio.acmenra.control.core.ui.notice.NoticeText
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyMemberMutationResult
import studio.acmenra.control.feature.users.domain.model.CompanyRoleFilter
import studio.acmenra.control.feature.users.domain.model.CompanySupportGrantItem
import studio.acmenra.control.feature.users.domain.model.CompanyUsersSnapshot
import studio.acmenra.control.feature.users.domain.model.CreateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.MembershipCreationOutcome
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.TenantRolePreset
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.UserHistoryEvent
import studio.acmenra.control.feature.users.domain.model.UserHistoryPage
import studio.acmenra.control.feature.users.domain.usecase.CreateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyMemberHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferCompanyMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateCompanyMemberUseCase
import studio.acmenra.control.feature.users.presentation.company.CompanyConfirmDialogState
import studio.acmenra.control.feature.users.presentation.company.CompanyDetailTab
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersViewModel
import studio.acmenra.control.feature.users.presentation.company.MembershipFormField
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CompanyUsersViewModelTest {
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
        userId: String = "self_admin",
        companyId: String = "comp_1",
        permissions: Set<TenantPermission> =
            setOf(
                TenantPermission.USERS_READ,
                TenantPermission.USERS_MANAGE,
                TenantPermission.AUDIT_READ,
                TenantPermission.DEVICES_READ,
            ),
    ): TenantContextState.Authorized =
        TenantContextState.Authorized(
            context =
                AuthorizedTenantContext(
                    userId = userId,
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
            sessionRevision = 1L,
        )

    private fun member(
        userId: String,
        email: String = "$userId@acme.test",
        fullName: String = "User $userId",
        permissions: Set<TenantPermission> = TenantPermissionCatalog.OPERATOR_PERMISSIONS,
        origins: Set<AccessOrigin> = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
        expiresAt: LocalDate? = null,
        manualState: MembershipManualState = MembershipManualState.ACTIVE,
    ): CompanyMemberItem =
        CompanyMemberItem(
            userId = userId,
            email = email,
            fullName = fullName,
            position = "Engineer",
            accountStatus = AccountStatus.ACTIVE,
            lastLoginAt = null,
            manualState = manualState,
            effectiveState =
                if (manualState == MembershipManualState.SUSPENDED) {
                    DerivedMembershipState.SUSPENDED
                } else {
                    DerivedMembershipState.ACTIVE
                },
            expiresAt = expiresAt,
            tenantPermissions = permissions,
            activeOrigins = origins,
            permissionSources = emptyMap(),
        )

    private class FakeHarness(
        initialState: TenantContextState,
    ) {
        val tenantFlow = MutableStateFlow(initialState)
        var snapshotHandler: suspend (String, Boolean) -> NetworkResult<CompanyUsersSnapshot> = { cid, _ ->
            NetworkResult.Success(
                CompanyUsersSnapshot(
                    companyId = cid,
                    businessTimezone = "Europe/Moscow",
                    members = emptyList(),
                    activeSupportGrants = emptyList<CompanySupportGrantItem>(),
                ),
            )
        }
        var lastUpdateRequest: UpdateCompanyMemberRequest? = null
        var lastCreateKey: String? = null
        var createResultOverride: NetworkResult<CompanyMemberMutationResult>? = null
        var createOutcome: MembershipCreationOutcome = MembershipCreationOutcome.CREATED_NEW
        var historyCalls: Int = 0
        var historyResult: NetworkResult<UserHistoryPage> =
            NetworkResult.Success(
                UserHistoryPage(
                    items =
                        listOf(
                            UserHistoryEvent(
                                eventId = "evt_1",
                                occurredAt = null,
                                action = "MEMBER_UPDATED",
                                actorUserId = "self_admin",
                                actorEmail = "self_admin@acme.test",
                                companyId = "comp_1",
                                companyName = "Comp 1",
                                targetUserId = "u2",
                                summary = "Updated roles",
                            ),
                        ),
                ),
            )
        var updateResultOverride: NetworkResult<CompanyMemberItem>? = null

        val observeTenantContext =
            object : ObserveTenantContextUseCase {
                override fun invoke(): StateFlow<TenantContextState> = tenantFlow
            }
        val getCompanyUsers =
            object : GetCompanyUsersUseCase {
                override suspend fun invoke(
                    companyId: String,
                    forceRefresh: Boolean,
                ): NetworkResult<CompanyUsersSnapshot> = snapshotHandler(companyId, forceRefresh)
            }
        val createMember =
            object : CreateCompanyMemberUseCase {
                override suspend fun invoke(
                    companyId: String,
                    request: CreateCompanyMemberRequest,
                ): NetworkResult<CompanyMemberMutationResult> {
                    lastCreateKey = request.idempotencyKey
                    return createResultOverride ?: NetworkResult.Success(
                        CompanyMemberMutationResult(
                            member =
                                CompanyMemberItem(
                                    userId = "u_new",
                                    email = request.email,
                                    fullName = request.fullName,
                                    position = request.position,
                                    accountStatus = AccountStatus.ACTIVE,
                                    lastLoginAt = null,
                                    manualState = MembershipManualState.ACTIVE,
                                    effectiveState = DerivedMembershipState.ACTIVE,
                                    expiresAt = request.expiresAt,
                                    tenantPermissions = request.tenantPermissions,
                                    activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
                                    permissionSources = emptyMap(),
                                ),
                            outcome = createOutcome,
                        ),
                    )
                }
            }
        val updateMember =
            object : UpdateCompanyMemberUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                    request: UpdateCompanyMemberRequest,
                ): NetworkResult<CompanyMemberItem> {
                    lastUpdateRequest = request
                    return updateResultOverride ?: NetworkResult.Success(
                        CompanyMemberItem(
                            userId = userId,
                            email = "$userId@acme.test",
                            fullName = request.fullName ?: "Updated",
                            position = request.position,
                            accountStatus = AccountStatus.ACTIVE,
                            lastLoginAt = null,
                            manualState = MembershipManualState.ACTIVE,
                            effectiveState = DerivedMembershipState.ACTIVE,
                            expiresAt = null,
                            tenantPermissions = request.tenantPermissions ?: setOf(TenantPermission.USERS_READ),
                            activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
                            permissionSources = emptyMap(),
                        ),
                    )
                }
            }
        val transferMembership =
            object : TransferCompanyMembershipUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                    request: TransferMembershipRequest,
                ): NetworkResult<CompanyMemberItem> = NetworkResult.Failure(NetworkError.Unknown())
            }
        val suspendMember =
            object : SuspendCompanyMemberUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                ): NetworkResult<CompanyMemberItem> = NetworkResult.Failure(NetworkError.Unknown())
            }
        val resumeMember =
            object : ResumeCompanyMemberUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                ): NetworkResult<CompanyMemberItem> = NetworkResult.Failure(NetworkError.Unknown())
            }
        val deleteMember =
            object : DeleteCompanyMemberUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                ): NetworkResult<Unit> = NetworkResult.Success(Unit)
            }
        val getHistory =
            object : GetCompanyMemberHistoryUseCase {
                override suspend fun invoke(
                    companyId: String,
                    userId: String,
                    cursor: String?,
                    limit: Int,
                ): NetworkResult<UserHistoryPage> {
                    historyCalls++
                    return historyResult
                }
            }

        fun createViewModel(
            companyId: String = "comp_1",
            initialUserId: String? = null,
        ): CompanyUsersViewModel =
            CompanyUsersViewModel(
                initialCompanyId = companyId,
                initialUserId = initialUserId,
                observeTenantContextUseCase = observeTenantContext,
                getCompanyUsersUseCase = getCompanyUsers,
                createCompanyMemberUseCase = createMember,
                updateCompanyMemberUseCase = updateMember,
                transferCompanyMembershipUseCase = transferMembership,
                suspendCompanyMemberUseCase = suspendMember,
                resumeCompanyMemberUseCase = resumeMember,
                deleteCompanyMemberUseCase = deleteMember,
                getCompanyMemberHistoryUseCase = getHistory,
            )
    }

    @Test
    fun loadsMembersHidesTenantResendAndGuardsSelfModification() =
        runTest(testDispatcher) {
            val selfMember =
                member(
                    userId = "self_admin",
                    permissions = setOf(TenantPermission.USERS_READ, TenantPermission.USERS_MANAGE),
                )
            val colleague =
                member(
                    userId = "u2",
                    permissions = TenantPermissionCatalog.OPERATOR_PERMISSIONS,
                    origins = setOf(AccessOrigin.DIRECT_MEMBERSHIP, AccessOrigin.SUPPORT_GRANT),
                )
            val harness = FakeHarness(authorizedState())
            harness.snapshotHandler = { cid, _ ->
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = cid,
                        businessTimezone = "Europe/Moscow",
                        members = listOf(selfMember, colleague),
                        activeSupportGrants = emptyList(),
                    ),
                )
            }

            val vm = harness.createViewModel()
            advanceUntilIdle()

            assertFalse(vm.state.value.isTenantResendCredentialsSupported)
            assertTrue(vm.state.value.canManageUsers)
            assertEquals(2, vm.state.value.members.size)

            // Cannot suspend, remove or transfer self
            vm.onRequestSuspend(selfMember)
            vm.onRequestRemove(selfMember)
            vm.onOpenTransferDialog(selfMember)
            assertNull(vm.state.value.confirmDialog)
            assertNull(vm.state.value.transferDialog)

            // Self edit form locks permissions & term, allows fullName/position
            vm.onOpenEditMemberForm(selfMember)
            val selfForm = assertNotNull(vm.state.value.memberForm)
            assertTrue(selfForm.isSelf)
            vm.onMemberFormPermanentChanged(false)
            assertTrue(
                vm.state.value.memberForm!!
                    .isPermanent,
            )
            vm.onMemberFormTogglePermission(TenantPermission.DEVICES_READ, true)
            assertEquals(
                selfMember.tenantPermissions,
                vm.state.value.memberForm!!
                    .permissions,
            )
            vm.onMemberFormFullNameChanged("Renamed Admin")
            vm.onSubmitMemberForm()
            advanceUntilIdle()

            val sent = assertNotNull(harness.lastUpdateRequest)
            assertEquals("Renamed Admin", sent.fullName)
            assertNull(sent.tenantPermissions)
            assertNull(sent.expiresAt)
            assertFalse(sent.clearExpiresAt)

            // Multi-origin colleague delete confirmation surfaces warning flag
            vm.onRequestRemove(colleague)
            val confirm = assertNotNull(vm.state.value.confirmDialog as? CompanyConfirmDialogState.Remove)
            assertTrue(confirm.hasOtherAccessOrigins)
        }

    @Test
    fun historyTabRequiresBothUsersReadAndAuditRead() =
        runTest(testDispatcher) {
            val u2 = member(userId = "u2")
            val harness =
                FakeHarness(
                    authorizedState(
                        permissions = setOf(TenantPermission.USERS_READ, TenantPermission.USERS_MANAGE),
                    ),
                )
            harness.snapshotHandler = { cid, _ ->
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = cid,
                        businessTimezone = "UTC",
                        members = listOf(u2),
                        activeSupportGrants = emptyList(),
                    ),
                )
            }

            val vm = harness.createViewModel(initialUserId = "u2")
            advanceUntilIdle()

            assertFalse(vm.state.value.canReadAudit)
            vm.onDetailTabSelected(CompanyDetailTab.HISTORY)
            advanceUntilIdle()
            assertEquals(0, harness.historyCalls)
            assertEquals(CompanyDetailTab.PROFILE, vm.state.value.detailTab)

            // Grant AUDIT_READ -> now switching to HISTORY fires history request
            harness.tenantFlow.value =
                authorizedState(
                    permissions =
                        setOf(
                            TenantPermission.USERS_READ,
                            TenantPermission.USERS_MANAGE,
                            TenantPermission.AUDIT_READ,
                        ),
                )
            advanceUntilIdle()
            assertTrue(vm.state.value.canReadAudit)
            vm.onDetailTabSelected(CompanyDetailTab.HISTORY)
            advanceUntilIdle()
            assertEquals(1, harness.historyCalls)
            assertEquals(1, vm.state.value.historyEvents.size)
        }

    @Test
    fun companySwitchResetsStateAndDropsStaleSnapshot() =
        runTest(testDispatcher) {
            val comp1Gate = CompletableDeferred<NetworkResult<CompanyUsersSnapshot>>()
            val harness = FakeHarness(authorizedState(companyId = "comp_1"))
            harness.snapshotHandler = { cid, _ ->
                if (cid == "comp_1") {
                    comp1Gate.await()
                } else {
                    NetworkResult.Success(
                        CompanyUsersSnapshot(
                            companyId = cid,
                            businessTimezone = "Asia/Almaty",
                            members = listOf(member("u_comp2")),
                            activeSupportGrants = emptyList(),
                        ),
                    )
                }
            }

            val vm = harness.createViewModel(companyId = "comp_1", initialUserId = "u_old")
            vm.onSearchQueryChanged("old query")
            vm.onRoleFilterChanged(CompanyRoleFilter.OPERATOR)
            advanceUntilIdle()

            // Switch to comp_2 before comp_1 responds
            harness.tenantFlow.value = authorizedState(companyId = "comp_2")
            vm.onCompanyChanged("comp_2", initialUserId = null)
            advanceUntilIdle()

            assertEquals("comp_2", vm.state.value.companyId)
            assertEquals("", vm.state.value.filter.searchQuery)
            assertEquals(CompanyRoleFilter.ALL, vm.state.value.filter.role)
            assertNull(vm.state.value.selectedUserId)
            assertEquals(
                listOf("u_comp2"),
                vm.state.value.members
                    .map { it.userId },
            )

            // Now complete stale comp_1 request -> must be ignored
            comp1Gate.complete(
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = "comp_1",
                        businessTimezone = "UTC",
                        members = listOf(member("u_stale")),
                        activeSupportGrants = emptyList(),
                    ),
                ),
            )
            advanceUntilIdle()
            assertEquals(
                listOf("u_comp2"),
                vm.state.value.members
                    .map { it.userId },
            )
        }

    @Test
    fun permissionRevocationClosesOpenDialogsAndClearsStateWhenUsersReadLost() =
        runTest(testDispatcher) {
            val u2 = member("u2")
            val harness = FakeHarness(authorizedState())
            harness.snapshotHandler = { cid, _ ->
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = cid,
                        businessTimezone = "UTC",
                        members = listOf(u2),
                        activeSupportGrants = emptyList(),
                    ),
                )
            }

            val vm = harness.createViewModel()
            advanceUntilIdle()

            vm.onOpenAddMemberForm()
            assertNotNull(vm.state.value.memberForm)

            // Lose USERS_MANAGE -> open form closes cleanly
            harness.tenantFlow.value = authorizedState(permissions = setOf(TenantPermission.USERS_READ))
            advanceUntilIdle()
            assertFalse(vm.state.value.canManageUsers)
            assertNull(vm.state.value.memberForm)
            assertEquals(1, vm.state.value.members.size)

            // Lose USERS_READ -> members & selection cleared
            harness.tenantFlow.value = authorizedState(permissions = setOf(TenantPermission.DEVICES_READ))
            advanceUntilIdle()
            assertTrue(
                vm.state.value.members
                    .isEmpty(),
            )
            assertNull(vm.state.value.selectedUserId)
        }

    @Test
    fun createMemberDistinguishesAttachedExistingVsCreatedNewAndMaps403() =
        runTest(testDispatcher) {
            val harness = FakeHarness(authorizedState())
            val vm = harness.createViewModel()
            advanceUntilIdle()

            harness.createOutcome = MembershipCreationOutcome.ATTACHED_EXISTING
            vm.onOpenAddMemberForm()
            vm.onMemberFormEmailChanged("existing@acme.test")
            vm.onMemberFormFullNameChanged("Existing User")
            vm.onSubmitMemberForm()
            advanceUntilIdle()

            val attachedNotice =
                assertNotNull(
                    vm.state.value.notices
                        .last()
                        .title as? NoticeText.Resource,
                )
            assertEquals(Res.string.users_notice_attached_existing, attachedNotice.resource)

            harness.createOutcome = MembershipCreationOutcome.CREATED_NEW
            vm.onOpenAddMemberForm()
            vm.onMemberFormEmailChanged("new@acme.test")
            vm.onMemberFormFullNameChanged("New User")
            vm.onSubmitMemberForm()
            advanceUntilIdle()

            val createdNotice =
                assertNotNull(
                    vm.state.value.notices
                        .last()
                        .title as? NoticeText.Resource,
                )
            assertEquals(Res.string.users_notice_created_new, createdNotice.resource)

            // Privilege escalation error on edit stays inside dialog
            harness.updateResultOverride =
                NetworkResult.Failure(
                    NetworkError.Http(
                        statusCode = 403,
                        errorBody = """{"error_code":"PRIVILEGE_ESCALATION"}""",
                    ),
                )
            vm.onOpenEditMemberForm(member("u2", permissions = setOf(TenantPermission.USERS_READ)))
            vm.onMemberFormFullNameChanged("Changed")
            vm.onSubmitMemberForm()
            advanceUntilIdle()
            assertEquals(
                Res.string.users_error_privilege_escalation,
                vm.state.value.memberForm
                    ?.errorRes,
            )
            vm.onDismissMemberForm()

            // Idempotency key reused on network retry, regenerated when form field changes
            harness.createResultOverride = NetworkResult.Failure(NetworkError.Connectivity())
            vm.onOpenAddMemberForm()
            vm.onMemberFormEmailChanged("retry@acme.test")
            vm.onMemberFormFullNameChanged("Retry User")
            val initialKey =
                vm.state.value.memberForm!!
                    .idempotencyKey
            vm.onSubmitMemberForm()
            advanceUntilIdle()
            assertEquals(initialKey, harness.lastCreateKey)

            harness.createResultOverride = null
            vm.onSubmitMemberForm()
            advanceUntilIdle()
            assertEquals(initialKey, harness.lastCreateKey)

            vm.onOpenAddMemberForm()
            vm.onMemberFormEmailChanged("changed@acme.test")
            val firstChangedKey =
                vm.state.value.memberForm!!
                    .idempotencyKey
            vm.onMemberFormFullNameChanged("Edited Name")
            val secondChangedKey =
                vm.state.value.memberForm!!
                    .idempotencyKey
            assertFalse(firstChangedKey == secondChangedKey)
        }

    @Test
    fun sameCompanyDeepLinkUpdatesOnlyWhenInitialUserIdChangesAndGuardsResumeSelf() =
        runTest(testDispatcher) {
            var resumeCalls = 0
            val selfSuspended =
                member(
                    userId = "self_admin",
                    manualState = MembershipManualState.SUSPENDED,
                )
            val u2 = member(userId = "u2")
            val u3 = member(userId = "u3")
            val harness = FakeHarness(authorizedState())
            harness.snapshotHandler = { cid, _ ->
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = cid,
                        businessTimezone = "Europe/Moscow",
                        members = listOf(selfSuspended, u2, u3),
                        activeSupportGrants = emptyList(),
                    ),
                )
            }
            val vm =
                CompanyUsersViewModel(
                    initialCompanyId = "comp_1",
                    initialUserId = "u2",
                    observeTenantContextUseCase = harness.observeTenantContext,
                    getCompanyUsersUseCase = harness.getCompanyUsers,
                    createCompanyMemberUseCase = harness.createMember,
                    updateCompanyMemberUseCase = harness.updateMember,
                    transferCompanyMembershipUseCase = harness.transferMembership,
                    suspendCompanyMemberUseCase = harness.suspendMember,
                    resumeCompanyMemberUseCase =
                        object : ResumeCompanyMemberUseCase {
                            override suspend fun invoke(
                                companyId: String,
                                userId: String,
                            ): NetworkResult<CompanyMemberItem> {
                                resumeCalls++
                                return NetworkResult.Failure(NetworkError.Unknown())
                            }
                        },
                    deleteCompanyMemberUseCase = harness.deleteMember,
                    getCompanyMemberHistoryUseCase = harness.getHistory,
                )
            advanceUntilIdle()
            assertEquals("u2", vm.state.value.selectedUserId)

            // Manual selection to u3 must NOT be overwritten on recomposition with same initialUserId = "u2"
            vm.onSelectMember("u3")
            vm.onCompanyChanged("comp_1", initialUserId = "u2")
            assertEquals("u3", vm.state.value.selectedUserId)

            // Actual change of initialUserId within same company updates selection
            vm.onCompanyChanged("comp_1", initialUserId = "u2")
            // Still u2 == lastAppliedInitialUserId? Above was u2 again so wait: test actual change to u3/null
            vm.onCompanyChanged("comp_1", initialUserId = null)
            assertNull(vm.state.value.selectedUserId)
            vm.onCompanyChanged("comp_1", initialUserId = "u2")
            assertEquals("u2", vm.state.value.selectedUserId)

            // Self resume is blocked
            vm.onResumeMember(selfSuspended)
            advanceUntilIdle()
            assertEquals(0, resumeCalls)

            // Missing deep-link userId clears selection and emits not-found notice
            vm.onCompanyChanged("comp_1", initialUserId = "does_not_exist")
            assertNull(vm.state.value.selectedUserId)
            assertTrue(
                vm.state.value.notices
                    .isNotEmpty(),
            )
        }

    @Test
    fun inlineValidationLockedPresetAndTransferFromEditFormWorkProperly() =
        runTest(testDispatcher) {
            val existingWithExtraPerm =
                member(
                    userId = "u2",
                    email = "u2@acme.test",
                    permissions =
                        setOf(
                            TenantPermission.EVENTS_READ,
                            TenantPermission.DEVICES_READ,
                            TenantPermission.DEVICES_DELETE, // outside grantable below
                        ),
                )
            val harness =
                FakeHarness(
                    authorizedState(
                        permissions =
                            setOf(
                                TenantPermission.USERS_READ,
                                TenantPermission.USERS_MANAGE,
                                TenantPermission.EVENTS_READ,
                                TenantPermission.DEVICES_READ,
                                TenantPermission.REPORTS_READ,
                                TenantPermission.DICTIONARIES_READ,
                            ),
                    ),
                )
            harness.snapshotHandler = { cid, _ ->
                NetworkResult.Success(
                    CompanyUsersSnapshot(
                        companyId = cid,
                        businessTimezone = "UTC",
                        members = listOf(existingWithExtraPerm),
                        activeSupportGrants = emptyList(),
                    ),
                )
            }

            val vm = harness.createViewModel()
            advanceUntilIdle()

            // Create form shows inline errors on invalid submit and clears them on edit / Permanent=true
            vm.onOpenAddMemberForm()
            vm.onMemberFormPermanentChanged(false)
            vm.onSubmitMemberForm()
            val invalidForm = assertNotNull(vm.state.value.memberForm)
            assertEquals(Res.string.users_validation_email_invalid, invalidForm.emailErrorRes)
            assertEquals(Res.string.users_validation_full_name_required, invalidForm.fullNameErrorRes)
            assertEquals(Res.string.users_validation_date_required, invalidForm.expiresAtErrorRes)

            vm.onMemberFormExpiresAtChanged("31.02.2026")
            assertNull(
                vm.state.value.memberForm!!
                    .expiresAtErrorRes,
            )
            vm.onMemberFormFieldBlur(MembershipFormField.EXPIRES_AT)
            assertEquals(
                Res.string.users_validation_date_format,
                vm.state.value.memberForm!!
                    .expiresAtErrorRes,
            )

            vm.onMemberFormExpiresAtChanged("01.01.2020")
            vm.onMemberFormFieldBlur(MembershipFormField.EXPIRES_AT)
            assertEquals(
                Res.string.users_validation_date_past,
                vm.state.value.memberForm!!
                    .expiresAtErrorRes,
            )

            vm.onMemberFormPermanentChanged(true)
            assertNull(
                vm.state.value.memberForm!!
                    .expiresAtErrorRes,
            )
            vm.onDismissMemberForm()

            // Edit user with extra permission outside admin grantable: preset keeps DEVICES_DELETE locked ON
            vm.onOpenEditMemberForm(existingWithExtraPerm)
            vm.onMemberFormApplyPreset(TenantRolePreset.OBSERVER)
            val editForm = assertNotNull(vm.state.value.memberForm)
            assertTrue(TenantPermission.DEVICES_DELETE in editForm.permissions)
            assertTrue(TenantPermission.DEVICES_READ in editForm.permissions)
            assertFalse(editForm.showDiscardForTransferConfirm)

            // Dirty edit form asks confirmation before opening transfer dialog
            vm.onRequestTransferFromForm()
            assertTrue(
                vm.state.value.memberForm!!
                    .showDiscardForTransferConfirm,
            )
            vm.onConfirmDiscardForTransfer()
            assertNull(vm.state.value.memberForm)
            val transfer = assertNotNull(vm.state.value.transferDialog)
            assertEquals("u2@acme.test", transfer.sourceEmail)

            // Same email transfer shows inline validation error
            vm.onTransferEmailChanged(" U2@Acme.test ")
            vm.onSubmitTransfer()
            assertEquals(
                Res.string.users_validation_transfer_same_email,
                vm.state.value.transferDialog!!
                    .targetEmailErrorRes,
            )
        }

    @Test
    fun employeeLimitBlocksAddResumeAndExpiredExtendButAllowsTransferAndMetadataEdit() =
        runTest(testDispatcher) {
            val suspendedMember = member(userId = "u_susp", manualState = MembershipManualState.SUSPENDED)
            val expiredMember =
                CompanyMemberItem(
                    userId = "u_exp",
                    email = "exp@acme.test",
                    fullName = "Expired Member",
                    position = "Operator",
                    accountStatus = AccountStatus.ACTIVE,
                    lastLoginAt = null,
                    manualState = MembershipManualState.ACTIVE,
                    effectiveState = DerivedMembershipState.EXPIRED,
                    expiresAt = LocalDate(2025, 1, 10),
                    tenantPermissions = TenantPermissionCatalog.OPERATOR_PERMISSIONS,
                    activeOrigins = setOf(AccessOrigin.DIRECT_MEMBERSHIP),
                    permissionSources = emptyMap(),
                )
            var resumeCalled = false
            var updateCalls = 0
            val harness =
                object {
                    val vm: CompanyUsersViewModel

                    init {
                        val observeTenant =
                            object : ObserveTenantContextUseCase {
                                override fun invoke(): StateFlow<TenantContextState> =
                                    MutableStateFlow(authorizedState())
                            }
                        vm =
                            CompanyUsersViewModel(
                                initialCompanyId = "comp_1",
                                observeTenantContextUseCase = observeTenant,
                                getCompanyUsersUseCase =
                                    object : GetCompanyUsersUseCase {
                                        override suspend fun invoke(
                                            companyId: String,
                                            forceRefresh: Boolean,
                                        ) = NetworkResult.Success(
                                            CompanyUsersSnapshot(
                                                companyId = companyId,
                                                businessTimezone = "UTC",
                                                members =
                                                    listOf(
                                                        member("self_admin"),
                                                        suspendedMember,
                                                        expiredMember,
                                                    ),
                                                activeSupportGrants = emptyList(),
                                                activeEmployeesCount = 5,
                                                maxEmployees = 5,
                                            ),
                                        )
                                    },
                                createCompanyMemberUseCase = FakeHarness(authorizedState()).createMember,
                                updateCompanyMemberUseCase =
                                    object : UpdateCompanyMemberUseCase {
                                        override suspend fun invoke(
                                            companyId: String,
                                            userId: String,
                                            request: UpdateCompanyMemberRequest,
                                        ): NetworkResult<CompanyMemberItem> {
                                            updateCalls++
                                            return NetworkResult.Success(
                                                expiredMember.copy(
                                                    fullName = request.fullName ?: expiredMember.fullName,
                                                ),
                                            )
                                        }
                                    },
                                transferCompanyMembershipUseCase = FakeHarness(authorizedState()).transferMembership,
                                suspendCompanyMemberUseCase = FakeHarness(authorizedState()).suspendMember,
                                resumeCompanyMemberUseCase =
                                    object : ResumeCompanyMemberUseCase {
                                        override suspend fun invoke(
                                            companyId: String,
                                            userId: String,
                                        ): NetworkResult<CompanyMemberItem> {
                                            resumeCalled = true
                                            return NetworkResult.Success(suspendedMember)
                                        }
                                    },
                                deleteCompanyMemberUseCase = FakeHarness(authorizedState()).deleteMember,
                                getCompanyMemberHistoryUseCase = FakeHarness(authorizedState()).getHistory,
                            )
                    }
                }.vm

            advanceUntilIdle()
            assertTrue(harness.state.value.isAtOrOverEmployeeLimit)

            // Add member is blocked at limit
            harness.onOpenAddMemberForm()
            assertNull(harness.state.value.memberForm)

            // Resume suspended member is blocked at limit without API call
            harness.onResumeMember(suspendedMember)
            advanceUntilIdle()
            assertFalse(resumeCalled)
            assertEquals(
                NoticeText.Resource(Res.string.users_error_employee_limit_reached),
                harness.state.value.notices
                    .last()
                    .title,
            )

            // Editing expired member locks term changes, ignores permanent toggle, and allows metadata edit
            harness.onOpenEditMemberForm(expiredMember)
            val editForm = assertNotNull(harness.state.value.memberForm)
            assertTrue(editForm.isTermLockedByEmployeeLimit)
            assertFalse(editForm.termEnabled)
            harness.onMemberFormPermanentChanged(true)
            assertFalse(assertNotNull(harness.state.value.memberForm).isPermanent)
            harness.onMemberFormFullNameChanged("Updated Expired")
            harness.onSubmitMemberForm()
            advanceUntilIdle()
            assertEquals(1, updateCalls)

            // Transfer remains allowed at limit
            harness.onOpenTransferDialog(expiredMember)
            assertNotNull(harness.state.value.transferDialog)
        }
}
