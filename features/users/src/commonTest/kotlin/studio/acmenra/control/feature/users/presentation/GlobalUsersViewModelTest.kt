package studio.acmenra.control.feature.users.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.domain.model.CompanyBrief
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.GlobalUserContext
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.ui.generated.resources.Res
import studio.acmenra.control.core.ui.generated.resources.users_error_employee_limit_reached
import studio.acmenra.control.core.ui.notice.NoticeText
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.CreateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.CreateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.FreezeAccountRequest
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUserSummary
import studio.acmenra.control.feature.users.domain.model.GlobalUsersPage
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.UpdateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.UserAccount
import studio.acmenra.control.feature.users.domain.model.UserHistoryPage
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
import studio.acmenra.control.feature.users.presentation.global.CompaniesLoadState
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersViewModel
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
class GlobalUsersViewModelTest {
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
        userId: String = "g_admin",
        globalPermissions: Set<GlobalPermission> =
            setOf(GlobalPermission.GLOBAL_USERS_MANAGE, GlobalPermission.COMPANIES_FREEZE),
        memberCompanies: List<CompanyBrief> =
            listOf(CompanyBrief("comp_fallback", "Fallback Co", CompanyStatus.ACTIVE)),
    ): GlobalAccessState.Ready =
        GlobalAccessState.Ready(
            context =
                GlobalUserContext(
                    userId = userId,
                    serverTime = Instant.parse("2026-12-01T10:00:00Z"),
                    globalPermissions = globalPermissions,
                    defaultCompanyId = memberCompanies.firstOrNull()?.id,
                    canBrowseAllCompanies = GlobalPermission.COMPANIES_MONITOR in globalPermissions,
                    memberCompanies = memberCompanies,
                ),
        )

    private fun summary(userId: String): GlobalUserSummary =
        GlobalUserSummary(
            userId = userId,
            email = "$userId@acme.test",
            accountStatus = AccountStatus.ACTIVE,
            lastLoginAt = null,
            globalPermissions = emptySet(),
            adminNote = null,
            createdAt = null,
            membershipCount = 0,
            companyNamesSummary = emptyList(),
            hasActiveSupportGrant = false,
        )

    private fun account(
        userId: String,
        permissions: Set<GlobalPermission> = emptySet(),
    ): UserAccount =
        UserAccount(
            userId = userId,
            email = "$userId@acme.test",
            accountStatus = AccountStatus.ACTIVE,
            adminNote = "Note",
            globalPermissions = permissions,
            createdAt = null,
            lastLoginAt = null,
            restriction = null,
            memberships = emptyList(),
            supportGrants = emptyList(),
        )

    private class FakeHarness(
        initialState: GlobalAccessState,
    ) {
        val globalFlow = MutableStateFlow(initialState)
        var companiesResult: NetworkResult<List<CompanyPickerItem>> =
            NetworkResult.Success(listOf(CompanyPickerItem("comp_1", "Acme", CompanyStatus.ACTIVE)))
        val pageQueries = mutableListOf<GlobalUsersQuery>()
        var pageHandler: suspend (GlobalUsersQuery) -> NetworkResult<GlobalUsersPage> = {
            NetworkResult.Success(GlobalUsersPage(items = emptyList(), nextCursor = null, hasMore = false))
        }
        val detailCalls = mutableListOf<String>()
        var detailHandler: suspend (String) -> NetworkResult<UserAccount> = { uid ->
            NetworkResult.Success(
                UserAccount(
                    userId = uid,
                    email = "$uid@acme.test",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = null,
                    globalPermissions = emptySet(),
                    createdAt = null,
                    lastLoginAt = null,
                    restriction = null,
                    memberships = emptyList(),
                    supportGrants = emptyList(),
                ),
            )
        }
        var lastCreateGrantReq: CreateSupportGrantRequest? = null
        var freezeCalls = 0
        var unfreezeCalls = 0

        fun createViewModel(
            initialUserId: String? = null,
            debounceMs: Long = 400L,
        ): GlobalUsersViewModel =
            GlobalUsersViewModel(
                initialUserId = initialUserId,
                searchDebounceMs = debounceMs,
                observeGlobalAccessUseCase =
                    object : ObserveGlobalAccessUseCase {
                        override fun invoke(): StateFlow<GlobalAccessState> = globalFlow
                    },
                getVendorCompaniesUseCase =
                    object : GetVendorCompaniesUseCase {
                        override suspend fun invoke(
                            search: String,
                            limit: Int,
                        ): NetworkResult<List<CompanyPickerItem>> = companiesResult
                    },
                getGlobalUsersUseCase =
                    object : GetGlobalUsersUseCase {
                        override suspend fun invoke(query: GlobalUsersQuery): NetworkResult<GlobalUsersPage> {
                            pageQueries.add(query)
                            return pageHandler(query)
                        }
                    },
                getGlobalUserDetailUseCase =
                    object : GetGlobalUserDetailUseCase {
                        override suspend fun invoke(userId: String): NetworkResult<UserAccount> {
                            detailCalls.add(userId)
                            return detailHandler(userId)
                        }
                    },
                createGlobalUserUseCase =
                    object : CreateGlobalUserUseCase {
                        override suspend fun invoke(request: CreateGlobalUserRequest) =
                            NetworkResult.Success(
                                UserAccount(
                                    userId = "u_created",
                                    email = request.email,
                                    accountStatus = AccountStatus.ACTIVE,
                                    adminNote = request.adminNote,
                                    globalPermissions = request.globalPermissions,
                                    createdAt = null,
                                    lastLoginAt = null,
                                    restriction = null,
                                    memberships = emptyList(),
                                    supportGrants = emptyList(),
                                ),
                            )
                    },
                updateGlobalUserUseCase =
                    object : UpdateGlobalUserUseCase {
                        override suspend fun invoke(
                            userId: String,
                            request: UpdateGlobalUserRequest,
                        ) = detailHandler(userId)
                    },
                resendCredentialsUseCase =
                    object : ResendCredentialsUseCase {
                        override suspend fun invoke(
                            userId: String,
                            idempotencyKey: String,
                        ) = NetworkResult.Success(Unit)
                    },
                freezeGlobalUserUseCase =
                    object : FreezeGlobalUserUseCase {
                        override suspend fun invoke(
                            userId: String,
                            request: FreezeAccountRequest,
                        ): NetworkResult<UserAccount> {
                            freezeCalls++
                            return detailHandler(userId)
                        }
                    },
                unfreezeGlobalUserUseCase =
                    object : UnfreezeGlobalUserUseCase {
                        override suspend fun invoke(userId: String): NetworkResult<UserAccount> {
                            unfreezeCalls++
                            return detailHandler(userId)
                        }
                    },
                getGlobalUserHistoryUseCase =
                    object : GetGlobalUserHistoryUseCase {
                        override suspend fun invoke(
                            userId: String,
                            cursor: String?,
                            limit: Int,
                        ) = NetworkResult.Success(UserHistoryPage(emptyList()))
                    },
                createGlobalMembershipUseCase =
                    object : CreateGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            request: CreateGlobalMembershipRequest,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                updateGlobalMembershipUseCase =
                    object : UpdateGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            companyId: String,
                            request: UpdateGlobalMembershipRequest,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                transferGlobalMembershipUseCase =
                    object : TransferGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            companyId: String,
                            request: TransferMembershipRequest,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                suspendGlobalMembershipUseCase =
                    object : SuspendGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            companyId: String,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                resumeGlobalMembershipUseCase =
                    object : ResumeGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            companyId: String,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                deleteGlobalMembershipUseCase =
                    object : DeleteGlobalMembershipUseCase {
                        override suspend fun invoke(
                            userId: String,
                            companyId: String,
                        ) = NetworkResult.Success(Unit)
                    },
                createSupportGrantUseCase =
                    object : CreateSupportGrantUseCase {
                        override suspend fun invoke(
                            userId: String,
                            request: CreateSupportGrantRequest,
                        ): NetworkResult<GlobalSupportGrantItem> {
                            lastCreateGrantReq = request
                            return NetworkResult.Success(
                                GlobalSupportGrantItem(
                                    grantId = "gr_1",
                                    companyId = request.companyId,
                                    companyName = "Acme",
                                    status = SupportGrantStatus.ACTIVE,
                                    mode = request.mode,
                                    supportPermissions = request.supportPermissions,
                                    ticketReference = request.ticketReference,
                                    allowBillingOverride = request.allowBillingOverride,
                                    grantedByUserId = "g_admin",
                                    grantedAt = null,
                                    expiresAt = request.expiresAt,
                                    remainingTtlSec = null,
                                ),
                            )
                        }
                    },
                updateSupportGrantUseCase =
                    object : UpdateSupportGrantUseCase {
                        override suspend fun invoke(
                            userId: String,
                            grantId: String,
                            request: UpdateSupportGrantRequest,
                        ) = NetworkResult.Failure(NetworkError.Unknown())
                    },
                revokeSupportGrantUseCase =
                    object : RevokeSupportGrantUseCase {
                        override suspend fun invoke(
                            userId: String,
                            grantId: String,
                        ) = NetworkResult.Success(Unit)
                    },
            )
    }

    @Test
    fun paginationDedupRetryInvalidCursorAndDebounceGenerationGuard() =
        runTest(testDispatcher) {
            val harness = FakeHarness(readyState())
            var nextPageCalls = 0
            harness.pageHandler = { query ->
                when (query.cursor) {
                    null -> {
                        NetworkResult.Success(
                            GlobalUsersPage(
                                items = listOf(summary("u1"), summary("u2")),
                                nextCursor = "cursor_2",
                                hasMore = true,
                            ),
                        )
                    }

                    "cursor_2" -> {
                        nextPageCalls++
                        if (nextPageCalls == 1) {
                            NetworkResult.Failure(NetworkError.Http(statusCode = 500))
                        } else {
                            NetworkResult.Success(
                                GlobalUsersPage(
                                    items = listOf(summary("u2"), summary("u3")),
                                    nextCursor = "cursor_3",
                                    hasMore = true,
                                ),
                            )
                        }
                    }

                    "cursor_3" -> {
                        NetworkResult.Failure(
                            NetworkError.Http(
                                statusCode = 400,
                                errorBody = """{"error_code":"INVALID_PAGINATION_CURSOR"}""",
                            ),
                        )
                    }

                    else -> NetworkResult.Success(GlobalUsersPage(emptyList(), null, false))
                }
            }

            val vm = harness.createViewModel(debounceMs = 400L)
            advanceUntilIdle()
            assertEquals(
                listOf("u1", "u2"),
                vm.state.value.items
                    .map { it.userId },
            )

            // Page 2 failure keeps items & sets paginationError
            vm.onLoadNextPage()
            advanceUntilIdle()
            assertTrue(vm.state.value.paginationError)
            assertEquals(
                listOf("u1", "u2"),
                vm.state.value.items
                    .map { it.userId },
            )

            // Retry page 2 deduplicates u2
            vm.onRetryNextPage()
            advanceUntilIdle()
            assertFalse(vm.state.value.paginationError)
            assertEquals(
                listOf("u1", "u2", "u3"),
                vm.state.value.items
                    .map { it.userId },
            )

            // Cursor 3 returns INVALID_PAGINATION_CURSOR -> ViewModel resets & reloads page 1
            vm.onLoadNextPage()
            advanceUntilIdle()
            assertEquals(
                listOf("u1", "u2"),
                vm.state.value.items
                    .map { it.userId },
            )

            // 400ms search debounce & stale in-flight drop
            val gateFirst = CompletableDeferred<NetworkResult<GlobalUsersPage>>()
            harness.pageHandler = { q ->
                if (q.search == "alice") {
                    gateFirst.await()
                } else {
                    NetworkResult.Success(GlobalUsersPage(listOf(summary("bob")), null, false))
                }
            }
            vm.onSearchQueryChanged("alice")
            advanceTimeBy(401L)
            vm.onSearchQueryChanged("bob")
            advanceTimeBy(401L)
            advanceUntilIdle()
            assertEquals(
                listOf("bob"),
                vm.state.value.items
                    .map { it.userId },
            )

            gateFirst.complete(NetworkResult.Success(GlobalUsersPage(listOf(summary("alice")), null, false)))
            advanceUntilIdle()
            assertEquals(
                listOf("bob"),
                vm.state.value.items
                    .map { it.userId },
            )
        }

    @Test
    fun failedSearchDropsOldRowsAndCursorDuringDebounce() =
        runTest(testDispatcher) {
            val harness = FakeHarness(readyState())
            harness.pageHandler = { NetworkResult.Success(GlobalUsersPage(listOf(summary("old")), "old-page", true)) }
            val vm = harness.createViewModel(debounceMs = 400L)
            runCurrent()
            assertTrue(vm.state.value.hasMore)
            harness.pageHandler = { query ->
                assertNull(query.cursor)
                NetworkResult.Failure(NetworkError.Http(statusCode = 503))
            }
            vm.onSearchQueryChanged("new")
            vm.onLoadNextPage()
            assertTrue(
                vm.state.value.items
                    .isEmpty(),
            )
            assertNull(vm.state.value.nextCursor)
            advanceTimeBy(401L)
            runCurrent()
            assertTrue(vm.state.value.initialLoadError)
            assertFalse(vm.state.value.hasMore)
        }

    @Test
    fun deepLinkUserLoadsDetailCompanyFallbackAndBillingOverrideGuard() =
        runTest(testDispatcher) {
            val harness =
                FakeHarness(
                    readyState(
                        globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
                    ),
                )
            // Vendor companies returns 403 -> falls back to GlobalUserContext.memberCompanies
            harness.companiesResult =
                NetworkResult.Failure(
                    NetworkError.Http(statusCode = 403, errorBody = """{"error_code":"PERMISSION_DENIED"}"""),
                )
            harness.detailHandler = { uid ->
                NetworkResult.Success(account(uid, setOf(GlobalPermission.GLOBAL_USERS_MANAGE)))
            }

            val vm = harness.createViewModel(initialUserId = "u_deep")
            advanceUntilIdle()

            assertTrue(harness.detailCalls.contains("u_deep"))
            assertEquals(
                "u_deep",
                vm.state.value.selectedAccount
                    ?.userId,
            )
            assertFalse(vm.state.value.canAllowBillingOverride)
            assertEquals(
                listOf("comp_fallback"),
                vm.state.value.companies
                    .map { it.id },
            )

            // Cannot toggle allowBillingOverride without COMPANIES_FREEZE
            vm.onSelectUser("g_admin")
            advanceUntilIdle()
            vm.onOpenCreateSupportGrantForm()
            vm.onToggleAllowBillingOverride(true)
            assertFalse(
                vm.state.value.supportGrantForm!!
                    .allowBillingOverride,
            )

            // Issue grant ensures request forces allowBillingOverride = false
            vm.onUpdateSupportGrantForm {
                it.copy(
                    selectedCompanyId = "comp_fallback",
                    mode = SupportMode.ENGINEERING_SUPPORT,
                    supportPermissions = setOf(SupportPermission.DEVICE_DIAGNOSTICS),
                )
            }
            vm.onSubmitSupportGrantForm()
            advanceUntilIdle()
            assertFalse(assertNotNull(harness.lastCreateGrantReq).allowBillingOverride)
        }

    @Test
    fun selfFreezeBlockedAndSelfGlobalManageProtectedInEditDialog() =
        runTest(testDispatcher) {
            val harness = FakeHarness(readyState(userId = "g_admin"))
            harness.detailHandler = { uid ->
                NetworkResult.Success(
                    account(
                        uid,
                        permissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
                    ),
                )
            }
            val vm = harness.createViewModel(initialUserId = "g_admin")
            advanceUntilIdle()

            // Self cannot open freeze dialog
            vm.onOpenFreezeDialog()
            assertNull(vm.state.value.freezeDialog)
            assertEquals(0, harness.freezeCalls)

            // Self edit dialog sets isSelf = true; removing GLOBAL_USERS_MANAGE stays blocked by UI helper if checked
            vm.onOpenEditAccountDialog()
            val editDialog = assertNotNull(vm.state.value.editAccountDialog)
            assertTrue(editDialog.isSelf)

            // Switch to other user -> freeze allowed
            vm.onSelectUser("u_other")
            advanceUntilIdle()
            vm.onOpenFreezeDialog()
            assertNotNull(vm.state.value.freezeDialog)
            vm.onUpdateFreezeDialog {
                it.copy(
                    cause = RestrictionType.SECURITY_COMPROMISE,
                    reason = "Compromised credentials",
                )
            }
            vm.onSubmitFreeze()
            advanceUntilIdle()
            assertEquals(1, harness.freezeCalls)
        }

    @Test
    fun companiesPickerHandlesLoadingErrorRetryAndPreservesManualSelection() =
        runTest(testDispatcher) {
            val companiesGate = CompletableDeferred<NetworkResult<List<CompanyPickerItem>>>()
            val harness = FakeHarness(readyState(memberCompanies = emptyList()))
            val vm =
                GlobalUsersViewModel(
                    initialUserId = null,
                    searchDebounceMs = 0L,
                    observeGlobalAccessUseCase =
                        object : ObserveGlobalAccessUseCase {
                            override fun invoke(): StateFlow<GlobalAccessState> = harness.globalFlow
                        },
                    getVendorCompaniesUseCase =
                        object : GetVendorCompaniesUseCase {
                            private var callCount = 0

                            override suspend fun invoke(
                                search: String,
                                limit: Int,
                            ): NetworkResult<List<CompanyPickerItem>> {
                                callCount++
                                return if (callCount == 1) {
                                    companiesGate.await()
                                } else {
                                    NetworkResult.Success(
                                        listOf(
                                            CompanyPickerItem("c1", "First", CompanyStatus.ACTIVE),
                                            CompanyPickerItem("c2", "Second", CompanyStatus.ACTIVE),
                                        ),
                                    )
                                }
                            }
                        },
                    getGlobalUsersUseCase =
                        object : GetGlobalUsersUseCase {
                            override suspend fun invoke(query: GlobalUsersQuery) =
                                NetworkResult.Success(GlobalUsersPage(emptyList(), null, false))
                        },
                    getGlobalUserDetailUseCase =
                        object : GetGlobalUserDetailUseCase {
                            override suspend fun invoke(userId: String) = NetworkResult.Success(account(userId))
                        },
                    createGlobalUserUseCase =
                        object : CreateGlobalUserUseCase {
                            override suspend fun invoke(request: CreateGlobalUserRequest) =
                                NetworkResult.Success(account("u_new"))
                        },
                    updateGlobalUserUseCase =
                        object : UpdateGlobalUserUseCase {
                            override suspend fun invoke(
                                userId: String,
                                request: UpdateGlobalUserRequest,
                            ) = NetworkResult.Success(account(userId))
                        },
                    resendCredentialsUseCase =
                        object : ResendCredentialsUseCase {
                            override suspend fun invoke(
                                userId: String,
                                idempotencyKey: String,
                            ) = NetworkResult.Success(Unit)
                        },
                    freezeGlobalUserUseCase =
                        object : FreezeGlobalUserUseCase {
                            override suspend fun invoke(
                                userId: String,
                                request: FreezeAccountRequest,
                            ) = NetworkResult.Success(account(userId))
                        },
                    unfreezeGlobalUserUseCase =
                        object : UnfreezeGlobalUserUseCase {
                            override suspend fun invoke(userId: String) = NetworkResult.Success(account(userId))
                        },
                    getGlobalUserHistoryUseCase =
                        object : GetGlobalUserHistoryUseCase {
                            override suspend fun invoke(
                                userId: String,
                                cursor: String?,
                                limit: Int,
                            ) = NetworkResult.Success(UserHistoryPage(emptyList()))
                        },
                    createGlobalMembershipUseCase =
                        object : CreateGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                request: CreateGlobalMembershipRequest,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    updateGlobalMembershipUseCase =
                        object : UpdateGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                companyId: String,
                                request: UpdateGlobalMembershipRequest,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    transferGlobalMembershipUseCase =
                        object : TransferGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                companyId: String,
                                request: TransferMembershipRequest,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    suspendGlobalMembershipUseCase =
                        object : SuspendGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                companyId: String,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    resumeGlobalMembershipUseCase =
                        object : ResumeGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                companyId: String,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    deleteGlobalMembershipUseCase =
                        object : DeleteGlobalMembershipUseCase {
                            override suspend fun invoke(
                                userId: String,
                                companyId: String,
                            ) = NetworkResult.Success(Unit)
                        },
                    createSupportGrantUseCase =
                        object : CreateSupportGrantUseCase {
                            override suspend fun invoke(
                                userId: String,
                                request: CreateSupportGrantRequest,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    updateSupportGrantUseCase =
                        object : UpdateSupportGrantUseCase {
                            override suspend fun invoke(
                                userId: String,
                                grantId: String,
                                request: UpdateSupportGrantRequest,
                            ) = NetworkResult.Failure(NetworkError.Unknown())
                        },
                    revokeSupportGrantUseCase =
                        object : RevokeSupportGrantUseCase {
                            override suspend fun invoke(
                                userId: String,
                                grantId: String,
                            ) = NetworkResult.Success(Unit)
                        },
                )

            // Run init collectors so canManageGlobalUsers = true while companiesGate remains suspended
            testDispatcher.scheduler.runCurrent()

            // Form opened while companies are loading has null selectedCompanyId,
            // and creating an account WITHOUT initial membership is NOT blocked!
            vm.onOpenCreateAccountForm()
            assertEquals(CompaniesLoadState.Loading, vm.state.value.companiesLoadState)
            assertNull(
                vm.state.value.createAccountForm!!
                    .selectedCompanyId,
            )

            // First call fails -> Error state
            companiesGate.complete(NetworkResult.Failure(NetworkError.Connectivity()))
            advanceUntilIdle()
            assertEquals(CompaniesLoadState.Error, vm.state.value.companiesLoadState)

            // Retry loads companies; with includeInitialMembership = false it doesn't touch selectedCompanyId until toggled true
            vm.onRetryLoadCompanies()
            advanceUntilIdle()
            assertEquals(
                CompaniesLoadState.Loaded(isDegradedToMemberCompanies = false),
                vm.state.value.companiesLoadState,
            )
            assertNull(
                vm.state.value.createAccountForm!!
                    .selectedCompanyId,
            )

            // Enabling includeInitialMembership auto-selects first company c1
            vm.onUpdateCreateAccountForm { it.copy(includeInitialMembership = true) }
            assertEquals(
                "c1",
                vm.state.value.createAccountForm!!
                    .selectedCompanyId,
            )

            // Manual selection c2 is preserved on subsequent reload
            vm.onUpdateCreateAccountForm { it.copy(selectedCompanyId = "c2") }
            vm.onRetryLoadCompanies()
            advanceUntilIdle()
            assertEquals(
                "c2",
                vm.state.value.createAccountForm!!
                    .selectedCompanyId,
            )
        }

    @Test
    fun editGlobalAccountEnforcesActorAntiEscalationAndDeepLink404ClearsSelection() =
        runTest(testDispatcher) {
            val harness =
                FakeHarness(
                    readyState(
                        globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
                    ),
                )
            harness.detailHandler = { uid ->
                if (uid == "missing_id") {
                    NetworkResult.Failure(
                        NetworkError.Http(statusCode = 404, errorBody = """{"error_code":"USER_NOT_FOUND"}"""),
                    )
                } else {
                    NetworkResult.Success(
                        account(
                            uid,
                            permissions =
                                setOf(
                                    GlobalPermission.GLOBAL_USERS_MANAGE,
                                    GlobalPermission.COMPANIES_FREEZE,
                                ),
                        ),
                    )
                }
            }
            val vm = harness.createViewModel(initialUserId = "missing_id")
            advanceUntilIdle()

            // 404 USER_NOT_FOUND clears selectedUserId and emits notice
            assertNull(vm.state.value.selectedUserId)
            assertNull(vm.state.value.selectedAccount)
            assertTrue(
                vm.state.value.notices
                    .isNotEmpty(),
            )

            // Select other user with COMPANIES_FREEZE while actor only has GLOBAL_USERS_MANAGE
            vm.onSelectUser("u_other")
            advanceUntilIdle()
            vm.onOpenEditAccountDialog()
            val dialog = assertNotNull(vm.state.value.editAccountDialog)
            assertEquals(setOf(GlobalPermission.COMPANIES_FREEZE), dialog.lockedGlobalPermissions)

            // Attempting to strip locked COMPANIES_FREEZE is blocked cleanly
            vm.onUpdateEditAccountDialog { it.copy(globalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE)) }
            assertTrue(
                GlobalPermission.COMPANIES_FREEZE in
                    vm.state.value.editAccountDialog!!
                        .globalPermissions,
            )
        }

    @Test
    fun employeeLimitGuardsGlobalCreateMembershipResumeAndExpiredExtension() =
        runTest(testDispatcher) {
            val expiredMembership =
                GlobalMembershipItem(
                    companyId = "comp_full",
                    companyName = "Full Co",
                    companyStatus = CompanyStatus.ACTIVE,
                    fullName = "Expired Admin",
                    position = null,
                    manualState = MembershipManualState.ACTIVE,
                    effectiveState = DerivedMembershipState.EXPIRED,
                    expiresAt = LocalDate(2025, 1, 10),
                    businessTimezone = "Europe/Moscow",
                    tenantPermissions = setOf(TenantPermission.EVENTS_READ),
                    activeEmployeesCount = 5,
                    maxEmployees = 5,
                )
            val suspendedMembership =
                expiredMembership.copy(
                    companyId = "comp_susp",
                    companyName = "Suspended Co",
                    manualState = MembershipManualState.SUSPENDED,
                    effectiveState = DerivedMembershipState.SUSPENDED,
                )
            val harness = FakeHarness(readyState())
            harness.companiesResult =
                NetworkResult.Success(
                    listOf(
                        CompanyPickerItem(
                            id = "comp_full",
                            name = "Full Co",
                            status = CompanyStatus.ACTIVE,
                            activeEmployeesCount = 5,
                            maxEmployees = 5,
                            businessTimezone = "Europe/Moscow",
                        ),
                    ),
                )
            harness.detailHandler = { uid ->
                NetworkResult.Success(
                    account(uid).copy(memberships = listOf(expiredMembership, suspendedMembership)),
                )
            }
            val vm = harness.createViewModel(initialUserId = "u_limit")
            advanceUntilIdle()

            // Creating global user with initial membership in full company shows limit error
            vm.onOpenCreateAccountForm()
            vm.onUpdateCreateAccountForm {
                it.copy(
                    email = "new.user@acme.test",
                    includeInitialMembership = true,
                    selectedCompanyId = "comp_full",
                    memberFullName = "New User",
                )
            }
            vm.onSubmitCreateAccount()
            assertEquals(
                Res.string.users_error_employee_limit_reached,
                vm.state.value.createAccountForm!!
                    .errorRes,
            )
            vm.onDismissCreateAccountForm()

            // Editing EXPIRED membership at limit locks term changes
            vm.onOpenEditMembershipForm(expiredMembership)
            val editForm = assertNotNull(vm.state.value.membershipForm)
            assertTrue(editForm.isTermLockedByEmployeeLimit)
            assertFalse(editForm.termEnabled)
            vm.onUpdateMembershipForm { it.copy(isPermanent = true) }
            assertFalse(assertNotNull(vm.state.value.membershipForm).isPermanent)
            vm.onDismissMembershipForm()

            // Resuming suspended membership at limit emits error notice
            vm.onResumeMembership(suspendedMembership)
            assertEquals(
                NoticeText.Resource(Res.string.users_error_employee_limit_reached),
                vm.state.value.notices
                    .last()
                    .title,
            )
        }
}
