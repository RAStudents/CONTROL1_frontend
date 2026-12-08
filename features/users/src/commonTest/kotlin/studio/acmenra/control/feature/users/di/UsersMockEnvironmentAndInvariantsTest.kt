package studio.acmenra.control.feature.users.di

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import studio.acmenra.control.core.access.domain.model.GlobalAccessState
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantContextState
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.access.domain.usecase.ObserveGlobalAccessUseCase
import studio.acmenra.control.core.access.domain.usecase.ObserveTenantContextUseCase
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.data.datasource.MockActorContext
import studio.acmenra.control.feature.users.data.datasource.MockUsersDataStore
import studio.acmenra.control.feature.users.data.datasource.MockUsersRemoteDataSource
import studio.acmenra.control.feature.users.data.model.CreateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.CreateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.FreezeAccountRequestDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.presentation.company.CompanyUsersViewModel
import studio.acmenra.control.feature.users.presentation.global.GlobalUsersViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class UsersMockEnvironmentAndInvariantsTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vendorActor(): MockActorContext =
        MockActorContext(
            actorUserId = "usr_vendor",
            actorGlobalPermissions =
                setOf(
                    GlobalPermission.GLOBAL_USERS_MANAGE,
                    GlobalPermission.COMPANIES_MANAGE,
                ),
            actorTenantPermissions = TenantPermission.entries.toSet(),
        )

    @Test
    fun usersMockEnvironmentModuleResolvesBothViewModelsWithAndWithoutUserId() {
        val accessSupportModule =
            module {
                single<ObserveTenantContextUseCase> {
                    object : ObserveTenantContextUseCase {
                        override fun invoke() =
                            kotlinx.coroutines.flow.MutableStateFlow<TenantContextState>(
                                TenantContextState.NotSelected,
                            )
                    }
                }
                single<ObserveGlobalAccessUseCase> {
                    object : ObserveGlobalAccessUseCase {
                        override fun invoke() =
                            kotlinx.coroutines.flow.MutableStateFlow<GlobalAccessState>(
                                GlobalAccessState.Idle,
                            )
                    }
                }
            }

        val koinApp =
            koinApplication {
                modules(accessSupportModule, usersMockEnvironmentModule)
            }
        try {
            val koin = koinApp.koin
            val companyVmNull =
                koin.get<CompanyUsersViewModel> {
                    parametersOf("comp_1", null)
                }
            assertEquals("comp_1", companyVmNull.state.value.companyId)
            assertNull(companyVmNull.state.value.selectedUserId)

            val companyVmDeep =
                koin.get<CompanyUsersViewModel> {
                    parametersOf("comp_1", "u_emp_1")
                }
            assertEquals("u_emp_1", companyVmDeep.state.value.selectedUserId)

            val globalVmNull =
                koin.get<GlobalUsersViewModel> {
                    parametersOf(null)
                }
            assertNull(globalVmNull.state.value.selectedUserId)

            val globalVmDeep =
                koin.get<GlobalUsersViewModel> {
                    parametersOf("u_vendor_admin")
                }
            assertEquals("u_vendor_admin", globalVmDeep.state.value.selectedUserId)
        } finally {
            koinApp.close()
        }
    }

    @Test
    fun mockStoreEnforcesLastAdminFrozenTransferAndSupportGrantInvariants() =
        runTest {
            val store = MockUsersDataStore()
            val remote = MockUsersRemoteDataSource(store) { vendorActor() }

            // 1. Transferring to frozen account is rejected with ACCOUNT_FROZEN
            val frozenTransfer =
                remote.transferCompanyMembership(
                    companyId = "comp_1",
                    userId = "usr_pending",
                    request = TransferMembershipRequestDto(targetEmail = "blocked@partner.ru"),
                    idempotencyKey = "idem_tf_1",
                )
            val frozenErr = assertNotNull((frozenTransfer as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertTrue(frozenErr.statusCode in listOf(403, 409))
            assertTrue(frozenErr.errorBody.orEmpty().contains("ACCOUNT_FROZEN"))

            // 2. Removing the sole permanent admin in comp_2 returns 409 STATE_CONFLICT
            val removeLastAdmin =
                remote.deleteCompanyMember(
                    companyId = "comp_2",
                    userId = "usr_admin_1",
                )
            val adminConflict =
                assertNotNull((removeLastAdmin as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(409, adminConflict.statusCode)

            // 3a. Self-freeze returns 403 SELF_MODIFICATION_FORBIDDEN
            val selfFreeze =
                remote.freezeGlobalUser(
                    userId = "usr_vendor",
                    request = FreezeAccountRequestDto(RestrictionType.ADMIN_BLOCKED, "test"),
                )
            val selfFreezeErr =
                assertNotNull((selfFreeze as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(403, selfFreezeErr.statusCode)
            assertTrue(selfFreezeErr.errorBody.orEmpty().contains("SELF_MODIFICATION_FORBIDDEN"))

            // 3b. Another global actor freezing the sole global admin fails with 409 STATE_CONFLICT
            val externalRemote =
                MockUsersRemoteDataSource(store) {
                    MockActorContext(
                        actorUserId = "usr_other_admin",
                        actorGlobalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
                    )
                }
            val freezeLastGlobal =
                externalRemote.freezeGlobalUser(
                    userId = "usr_vendor",
                    request = FreezeAccountRequestDto(RestrictionType.ADMIN_BLOCKED, "test"),
                )
            val globalFreezeErr =
                assertNotNull((freezeLastGlobal as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(409, globalFreezeErr.statusCode)

            // 4. Removing last GLOBAL_USERS_MANAGE fails with 403 for self and 409 from external actor
            val stripLastGlobal =
                externalRemote.updateGlobalUser(
                    userId = "usr_vendor",
                    request = UpdateGlobalUserRequestDto(globalPermissions = emptyList()),
                )
            val globalPermErr =
                assertNotNull((stripLastGlobal as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(409, globalPermErr.statusCode)

            // 5. Idempotency key returns identical result without creating duplicate member
            val addReq =
                CreateCompanyMemberRequestDto(
                    email = "idempotent.user@acme.test",
                    fullName = "Idem User",
                    position = "QA",
                    tenantPermissions = listOf("EVENTS_READ", "DEVICES_READ"),
                )
            val firstAdd = remote.createCompanyMember("comp_1", addReq, "idem_add_1")
            val secondAdd = remote.createCompanyMember("comp_1", addReq, "idem_add_1")
            assertTrue(firstAdd is NetworkResult.Success)
            assertTrue(secondAdd is NetworkResult.Success)
            val listAfter =
                (remote.getCompanyUsers("comp_1") as NetworkResult.Success).data.members.count {
                    it.email == "idempotent.user@acme.test"
                }
            assertEquals(1, listAfter)

            // 6. Active SupportGrant duplicate blocked with 409; revoking removes from active company grants
            val grantRes =
                remote.createSupportGrant(
                    userId = "usr_engineer",
                    request =
                        CreateSupportGrantRequestDto(
                            companyId = "comp_2",
                            mode = SupportMode.READ_ONLY_SUPPORT,
                            supportPermissions = listOf(SupportPermission.DEVICE_DIAGNOSTICS.name),
                            ticketReference = "SUP-900",
                        ),
                    idempotencyKey = "idem_gr_1",
                )
            val createdGrant = (grantRes as NetworkResult.Success).data
            val dupGrant =
                remote.createSupportGrant(
                    userId = "usr_engineer",
                    request =
                        CreateSupportGrantRequestDto(
                            companyId = "comp_2",
                            mode = SupportMode.READ_ONLY_SUPPORT,
                            supportPermissions = listOf(SupportPermission.DEVICE_DIAGNOSTICS.name),
                        ),
                    idempotencyKey = "idem_gr_2",
                )
            val dupErr = assertNotNull((dupGrant as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(409, dupErr.statusCode)
            assertTrue(dupErr.errorBody.orEmpty().contains("SUPPORT_GRANT_ALREADY_EXISTS"))

            val revokeRes = remote.revokeSupportGrant("usr_engineer", createdGrant.grantId)
            assertTrue(revokeRes is NetworkResult.Success)
            val comp2Grants =
                (remote.getCompanyUsers("comp_2") as NetworkResult.Success).data.activeSupportGrants
            assertTrue(comp2Grants.none { it.grantId == createdGrant.grantId })

            // 7. Arbitrary real-backend companyId (outside static comp_1..comp_3 seed) auto-seeds mock data
            val realBackendId = "0195f3c2-9b10-7abc-8000-112233445566"
            val customRemote =
                MockUsersRemoteDataSource(
                    dataStore = store,
                    actorProvider = { vendorActor() },
                    companyNameProvider = { id -> if (id == realBackendId) "Real Client Co" else null },
                )
            val customRes = customRemote.getCompanyUsers(realBackendId)
            assertTrue(customRes is NetworkResult.Success)
            assertTrue(customRes.data.members.isNotEmpty())
            assertTrue(customRes.data.activeSupportGrants.isNotEmpty())
            val pickerCompanies = (customRemote.getVendorCompanies() as NetworkResult.Success).data.items
            assertTrue(pickerCompanies.any { it.id == realBackendId && it.name == "Real Client Co" })

            // 8. GlobalPermission anti-escalation: GLOBAL_USERS_MANAGE without COMPANIES_MANAGE cannot grant COMPANIES_MANAGE
            val escalateGlobal =
                externalRemote.updateGlobalUser(
                    userId = "usr_admin_1",
                    request =
                        UpdateGlobalUserRequestDto(
                            globalPermissions = listOf(GlobalPermission.COMPANIES_MANAGE.name),
                        ),
                )
            val escalateErr = assertNotNull((escalateGlobal as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(403, escalateErr.statusCode)
            assertTrue(escalateErr.errorBody.orEmpty().contains("PRIVILEGE_ESCALATION"))

            // 9. Transferring a SUSPENDED membership returns 409 STATE_CONFLICT
            val suspendedRes = remote.suspendCompanyMember("comp_1", "usr_pending")
            assertTrue(suspendedRes is NetworkResult.Success)
            val suspendedTransfer =
                remote.transferCompanyMembership(
                    companyId = "comp_1",
                    userId = "usr_pending",
                    request = TransferMembershipRequestDto(targetEmail = "new.target@amber.ru"),
                    idempotencyKey = "idem_tf_suspended",
                )
            val suspTransferErr =
                assertNotNull((suspendedTransfer as? NetworkResult.Failure)?.error as? NetworkError.Http)
            assertEquals(409, suspTransferErr.statusCode)
        }
}
