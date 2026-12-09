package studio.acmenra.control.feature.users.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.network.auth.AccessInvalidationListener
import studio.acmenra.control.core.network.client.AccessInvalidationAttributeKey
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.data.datasource.KtorUsersRemoteDataSource
import studio.acmenra.control.feature.users.data.datasource.MockActorContext
import studio.acmenra.control.feature.users.data.datasource.MockUsersDataStore
import studio.acmenra.control.feature.users.data.datasource.MockUsersRemoteDataSource
import studio.acmenra.control.feature.users.data.mapper.UsersDtoMapper
import studio.acmenra.control.feature.users.data.model.CompanyMemberDto
import studio.acmenra.control.feature.users.data.model.CompanyUsersResponseDto
import studio.acmenra.control.feature.users.data.model.CreateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.CreateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.FreezeAccountRequestDto
import studio.acmenra.control.feature.users.data.model.InitialMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.repository.UsersRepositoryImpl
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery
import studio.acmenra.control.feature.users.domain.model.GlobalUsersSort
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.UsersErrorCode
import studio.acmenra.control.feature.users.domain.model.UsersErrorParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UsersDataLayerTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private fun createMockClient(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): HttpClient =
        HttpClient(MockEngine) {
            engine {
                addHandler(handler)
            }
            install(ContentNegotiation) {
                json(json)
            }
        }

    @Test
    fun failClosedDtoMapsUnknownEnumsAndPermissionsSafely() {
        val raw =
            """
            {
              "company_id": "comp_1",
              "business_timezone": "Europe/Moscow",
              "members": [
                {
                  "user_id": "u1",
                  "email": "u1@test.ru",
                  "full_name": "Тест",
                  "account_status": "FUTURE_STATUS",
                  "manual_state": "FUTURE_MANUAL",
                  "effective_state": "FUTURE_EFFECTIVE",
                  "tenant_permissions": ["USERS_READ", "UNKNOWN_PERM"],
                  "active_origins": ["DIRECT_MEMBERSHIP", "FUTURE_ORIGIN"]
                }
              ]
            }
            """.trimIndent()
        val dto = json.decodeFromString<CompanyUsersResponseDto>(raw)
        val snapshot = UsersDtoMapper().toDomain(dto)
        val member = snapshot.members.single()
        assertEquals(AccountStatus.UNKNOWN, member.accountStatus)
        assertEquals(MembershipManualState.UNKNOWN, member.manualState)
        assertEquals(DerivedMembershipState.UNKNOWN, member.effectiveState)
        assertEquals(setOf(TenantPermission.USERS_READ), member.tenantPermissions)
        assertEquals(1, member.activeOrigins.size)
    }

    @Test
    fun ktorDataSourceEncodesUrlsSendsIdempotencyKeyAndHandles204Delete() =
        runTest {
            var capturedPath = ""
            var capturedMethod: HttpMethod? = null
            var capturedIdempotency: String? = null
            val client =
                createMockClient { request ->
                    capturedPath = request.url.encodedPath
                    capturedMethod = request.method
                    capturedIdempotency = request.headers["Idempotency-Key"]
                    when {
                        request.method == HttpMethod.Delete ->
                            respond(
                                content = "",
                                status = HttpStatusCode.NoContent,
                            )

                        else ->
                            respond(
                                content =
                                    """
                                    {
                                      "outcome": "CREATED_NEW",
                                      "member": {
                                        "user_id": "u_new",
                                        "email": "new@test.ru",
                                        "full_name": "Новый",
                                        "account_status": "ACTIVE",
                                        "manual_state": "ACTIVE",
                                        "effective_state": "ACTIVE",
                                        "tenant_permissions": ["EVENTS_READ"]
                                      }
                                    }
                                    """.trimIndent(),
                                status = HttpStatusCode.Created,
                                headers = headersOf(HttpHeaders.ContentType, "application/json"),
                            )
                    }
                }
            val ds = KtorUsersRemoteDataSource(client)

            val createRes =
                ds.createCompanyMember(
                    companyId = "comp/1 2",
                    request =
                        CreateCompanyMemberRequestDto(
                            email = "new@test.ru",
                            fullName = "Новый",
                            tenantPermissions = listOf("EVENTS_READ"),
                        ),
                    idempotencyKey = "idem-create-1",
                )
            assertTrue(createRes is NetworkResult.Success)
            assertEquals("/api/v1/companies/comp%2F1%202/users", capturedPath)
            assertEquals("idem-create-1", capturedIdempotency)

            val deleteRes = ds.deleteCompanyMember(companyId = "comp_1", userId = "usr/1")
            assertTrue(deleteRes is NetworkResult.Success)
            assertEquals(204, deleteRes.statusCode)
            assertEquals(HttpMethod.Delete, capturedMethod)
            assertEquals("/api/v1/companies/comp_1/users/usr%2F1", capturedPath)
        }

    @Test
    fun mockDataStoreEnforcesInvariantsPaginationAndIdempotency() =
        runTest {
            val store = MockUsersDataStore()
            val adminActor =
                MockActorContext(
                    actorUserId = "usr_admin_1",
                    actorEmail = "ivanov@amber.ru",
                    actorGlobalPermissions = setOf(GlobalPermission.GLOBAL_USERS_MANAGE),
                    actorTenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                )
            val ds = MockUsersRemoteDataSource(store) { adminActor }

            // Self-modification forbidden for tenant permission edit and delete
            val selfPermUpdate =
                ds.updateCompanyMember(
                    companyId = "comp_1",
                    userId = "usr_admin_1",
                    request = UpdateCompanyMemberRequestDto(tenantPermissions = listOf("USERS_READ")),
                )
            assertTrue(selfPermUpdate is NetworkResult.Failure)
            assertEquals(UsersErrorCode.SELF_MODIFICATION_FORBIDDEN, UsersErrorParser.parse(selfPermUpdate.error).code)

            // Self profile edit (fullName / position) succeeds
            val selfProfileUpdate =
                ds.updateCompanyMember(
                    companyId = "comp_1",
                    userId = "usr_admin_1",
                    request = UpdateCompanyMemberRequestDto(fullName = "Иван П. Иванов", position = "CTO"),
                )
            assertTrue(selfProfileUpdate is NetworkResult.Success)
            assertEquals("CTO", selfProfileUpdate.data.position)

            // Idempotency replay returns same outcome and rejects payload mismatch
            val createReq =
                CreateCompanyMemberRequestDto(
                    email = "  New.Member@Test.RU ",
                    fullName = "Тест",
                    tenantPermissions = listOf("EVENTS_READ"),
                )
            val first = ds.createCompanyMember("comp_1", createReq, "idem-100")
            val replay = ds.createCompanyMember("comp_1", createReq, "idem-100")
            val mismatch =
                ds.createCompanyMember(
                    "comp_1",
                    createReq.copy(fullName = "Другой"),
                    "idem-100",
                )
            assertTrue(first is NetworkResult.Success)
            assertTrue(replay is NetworkResult.Success)
            assertEquals(first.data.member.userId, replay.data.member.userId)
            assertTrue(mismatch is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.IDEMPOTENCY_KEY_PAYLOAD_MISMATCH,
                UsersErrorParser.parse(mismatch.error).code,
            )

            // Frozen user cannot be added
            val frozenAdd =
                ds.createCompanyMember(
                    "comp_2",
                    CreateCompanyMemberRequestDto(
                        email = "blocked@partner.ru",
                        fullName = "Blocked",
                        tenantPermissions = listOf("EVENTS_READ"),
                    ),
                    "idem-frozen",
                )
            assertTrue(frozenAdd is NetworkResult.Failure)
            assertEquals(UsersErrorCode.ACCOUNT_FROZEN, UsersErrorParser.parse(frozenAdd.error).code)

            // One active SupportGrant per (user, company) + allow_billing_override requires COMPANIES_FREEZE
            val billingDenied =
                ds.createSupportGrant(
                    "usr_pending",
                    CreateSupportGrantRequestDto(
                        companyId = "comp_1",
                        mode = SupportMode.ENGINEERING_SUPPORT,
                        supportPermissions = listOf(SupportPermission.DEVICE_DIAGNOSTICS.name),
                        allowBillingOverride = true,
                    ),
                    "idem-grant-1",
                )
            assertTrue(billingDenied is NetworkResult.Failure)
            assertEquals(UsersErrorCode.PERMISSION_DENIED, UsersErrorParser.parse(billingDenied.error).code)

            val duplicateGrant =
                ds.createSupportGrant(
                    "usr_engineer",
                    CreateSupportGrantRequestDto(
                        companyId = "comp_1",
                        mode = SupportMode.READ_ONLY_SUPPORT,
                        supportPermissions = listOf(SupportPermission.DEVICE_DIAGNOSTICS.name),
                        allowBillingOverride = false,
                    ),
                    "idem-grant-dup",
                )
            assertTrue(duplicateGrant is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.SUPPORT_GRANT_ALREADY_EXISTS,
                UsersErrorParser.parse(duplicateGrant.error).code,
            )

            // Cursor pagination + invalid cursor check + LAST_LOGIN_DESC nulls last
            val page1 =
                ds.getGlobalUsers(
                    GlobalUsersQuery(sort = GlobalUsersSort.LAST_LOGIN_DESC, limit = 3),
                )
            assertTrue(page1 is NetworkResult.Success)
            assertEquals(3, page1.data.items.size)
            assertTrue(page1.data.hasMore)

            val badCursor =
                ds.getGlobalUsers(
                    GlobalUsersQuery(
                        sort = GlobalUsersSort.EMAIL_ASC,
                        limit = 3,
                        cursor = page1.data.nextCursor,
                    ),
                )
            assertTrue(badCursor is NetworkResult.Failure)
            assertEquals(UsersErrorCode.INVALID_PAGINATION_CURSOR, UsersErrorParser.parse(badCursor.error).code)

            val page2 =
                ds.getGlobalUsers(
                    GlobalUsersQuery(
                        sort = GlobalUsersSort.LAST_LOGIN_DESC,
                        limit = 3,
                        cursor = page1.data.nextCursor,
                    ),
                )
            assertTrue(page2 is NetworkResult.Success)
            val lastItem = page2.data.items.last()
            assertNull(lastItem.lastLoginAt)

            // Last global admin protection + global self-freeze protection
            val vendorSelfActor =
                MockActorContext(
                    actorUserId = "usr_vendor",
                    actorEmail = "root@control.studio",
                    actorGlobalPermissions = GlobalPermission.entries.toSet(),
                )
            val vendorDs = MockUsersRemoteDataSource(store) { vendorSelfActor }
            val selfFreeze =
                vendorDs.freezeGlobalUser(
                    "usr_vendor",
                    FreezeAccountRequestDto(type = RestrictionType.OTHER, reason = "Test"),
                )
            assertTrue(selfFreeze is NetworkResult.Failure)
            assertEquals(UsersErrorCode.SELF_MODIFICATION_FORBIDDEN, UsersErrorParser.parse(selfFreeze.error).code)

            val selfDemote =
                vendorDs.updateGlobalUser(
                    "usr_vendor",
                    UpdateGlobalUserRequestDto(globalPermissions = emptyList()),
                )
            assertTrue(selfDemote is NetworkResult.Failure)
            assertEquals(UsersErrorCode.SELF_MODIFICATION_FORBIDDEN, UsersErrorParser.parse(selfDemote.error).code)

            // Suspend company member preserves SupportGrant and atomic transfer works
            val otherActorDs =
                MockUsersRemoteDataSource(store) {
                    MockActorContext(actorUserId = "usr_vendor", actorEmail = "root@control.studio")
                }
            val transfer =
                otherActorDs.transferCompanyMembership(
                    companyId = "comp_2",
                    userId = "usr_admin_1",
                    request = TransferMembershipRequestDto("successor@amber.ru"),
                    idempotencyKey = "idem-transfer-1",
                )
            assertTrue(transfer is NetworkResult.Success)
            assertEquals("successor@amber.ru", transfer.data.email)
            val detailRes = store.getGlobalUserDetail("usr_engineer") as NetworkResult.Success
            val comp1Grant = detailRes.data.supportGrants.first { it.companyId == "comp_1" }
            assertEquals(SupportGrantStatus.ACTIVE, comp1Grant.status)
        }

    @Test
    fun repositoryCacheIsIsolatedBySessionRevisionAndCompanyAndInvalidatedOnMutation() =
        runTest {
            var sessionRev = 1L
            var fetchCount = 0
            val store = MockUsersDataStore()
            val backingDs = MockUsersRemoteDataSource(store)
            val countingDs =
                object : studio.acmenra.control.feature.users.data.datasource.UsersRemoteDataSource by backingDs {
                    override suspend fun getCompanyUsers(companyId: String): NetworkResult<CompanyUsersResponseDto> {
                        fetchCount++
                        return backingDs.getCompanyUsers(companyId)
                    }

                    override suspend fun suspendCompanyMember(
                        companyId: String,
                        userId: String,
                    ): NetworkResult<CompanyMemberDto> = backingDs.suspendCompanyMember(companyId, userId)
                }

            val repo = UsersRepositoryImpl(remoteDataSource = countingDs, sessionRevisionProvider = { sessionRev })

            assertTrue(repo.getCompanyUsers("comp_1") is NetworkResult.Success)
            assertTrue(repo.getCompanyUsers("comp_1") is NetworkResult.Success)
            assertEquals(1, fetchCount)

            // Different session revision bypasses old cache
            sessionRev = 2L
            assertTrue(repo.getCompanyUsers("comp_1") is NetworkResult.Success)
            assertEquals(2, fetchCount)

            // Mutation invalidates company cache
            assertTrue(repo.suspendCompanyMember("comp_1", "usr_pending") is NetworkResult.Success)
            assertTrue(repo.getCompanyUsers("comp_1") is NetworkResult.Success)
            assertEquals(3, fetchCount)
        }

    @Test
    fun getVendorCompaniesSkipsInvalidationOnPermissionDeniedButNotAccountFrozen() =
        runTest {
            val invalidatedCodes = mutableListOf<String?>()
            val listener =
                AccessInvalidationListener { errorCode, _ ->
                    invalidatedCodes.add(errorCode)
                }
            var responseBody = """{"error_code":"PERMISSION_DENIED"}"""
            val client =
                createMockClient {
                    respond(
                        content = responseBody,
                        status = HttpStatusCode.Forbidden,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            client.attributes.put(AccessInvalidationAttributeKey, listener)
            val ds = KtorUsersRemoteDataSource(client)

            ds.getVendorCompanies()
            assertTrue(invalidatedCodes.isEmpty())

            responseBody = """{"error_code":"ACCOUNT_FROZEN"}"""
            ds.getVendorCompanies()
            assertEquals(listOf<String?>("ACCOUNT_FROZEN"), invalidatedCodes)
        }

    @Test
    fun employeeLimitBlocksCreateResumeAndExpiredExtendButAllowsTransferAndOverLimitReduction() =
        runTest {
            val store = MockUsersDataStore()
            val ds = MockUsersRemoteDataSource(store)
            val initialUsers = (ds.getCompanyUsers("comp_1") as NetworkResult.Success).data
            assertEquals(3, initialUsers.activeEmployeesCount)
            assertEquals(30, initialUsers.maxEmployees)

            // Cap at current active count (3/3): blocks create, initial global membership, global membership, and resume
            store.setCompanyMaxEmployees("comp_1", 3)

            val createBlocked =
                ds.createCompanyMember(
                    companyId = "comp_1",
                    request =
                        CreateCompanyMemberRequestDto(
                            email = "blocked@amber.ru",
                            fullName = "Blocked Employee",
                            tenantPermissions = listOf(TenantPermission.EVENTS_READ.name),
                        ),
                    idempotencyKey = "idem-limit-create",
                )
            assertTrue(createBlocked is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.EMPLOYEE_LIMIT_REACHED,
                UsersErrorParser.parse(createBlocked.error).code,
            )

            val resumeBlocked = ds.resumeCompanyMember("comp_1", "usr_frozen")
            assertTrue(resumeBlocked is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.EMPLOYEE_LIMIT_REACHED,
                UsersErrorParser.parse(resumeBlocked.error).code,
            )

            val globalUserBlocked =
                ds.createGlobalUser(
                    CreateGlobalUserRequestDto(
                        email = "orphan.guard@amber.ru",
                        initialMembership =
                            InitialMembershipRequestDto(
                                companyId = "comp_1",
                                fullName = "Guarded User",
                                tenantPermissions = listOf(TenantPermission.EVENTS_READ.name),
                            ),
                    ),
                    idempotencyKey = "idem-limit-global-user",
                )
            assertTrue(globalUserBlocked is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.EMPLOYEE_LIMIT_REACHED,
                UsersErrorParser.parse(globalUserBlocked.error).code,
            )

            // Transfer remains allowed at limit (net 0)
            val transferOk =
                ds.transferCompanyMembership(
                    companyId = "comp_1",
                    userId = "usr_pending",
                    request = TransferMembershipRequestDto(targetEmail = "transfer.at.limit@amber.ru"),
                    idempotencyKey = "idem-limit-transfer",
                )
            assertTrue(transferOk is NetworkResult.Success)

            // Temporarily raise limit to 4, attach usr_engineer as EXPIRED, then drop limit back to 3 (3/3)
            store.setCompanyMaxEmployees("comp_1", 4)
            val expiredAdd =
                ds.createGlobalMembership(
                    userId = "usr_engineer",
                    request =
                        CreateGlobalMembershipRequestDto(
                            companyId = "comp_1",
                            fullName = "Expired Engineer",
                            expiresAt = "2026-01-15",
                            tenantPermissions = listOf(TenantPermission.EVENTS_READ.name),
                        ),
                    idempotencyKey = "idem-add-expired",
                )
            assertTrue(expiredAdd is NetworkResult.Success)
            store.setCompanyMaxEmployees("comp_1", 3)

            // Editing expired member's fields without extending expiry succeeds
            val editExpiredMeta =
                ds.updateCompanyMember(
                    companyId = "comp_1",
                    userId = "usr_engineer",
                    request = UpdateCompanyMemberRequestDto(fullName = "Updated Expired"),
                )
            assertTrue(editExpiredMeta is NetworkResult.Success)

            // Extending expired member back to active fails with EMPLOYEE_LIMIT_REACHED
            val extendExpiredBlocked =
                ds.updateCompanyMember(
                    companyId = "comp_1",
                    userId = "usr_engineer",
                    request = UpdateCompanyMemberRequestDto(clearExpiresAt = true),
                )
            assertTrue(extendExpiredBlocked is NetworkResult.Failure)
            assertEquals(
                UsersErrorCode.EMPLOYEE_LIMIT_REACHED,
                UsersErrorParser.parse(extendExpiredBlocked.error).code,
            )

            // Lowering max_employees below active count (e.g. 3/2) still lets active members update cleanly
            store.setCompanyMaxEmployees("comp_1", 2)
            val editActiveAtOverLimit =
                ds.updateCompanyMember(
                    companyId = "comp_1",
                    userId = "usr_admin_2",
                    request = UpdateCompanyMemberRequestDto(fullName = "Anna Updated"),
                )
            assertTrue(editActiveAtOverLimit is NetworkResult.Success)
        }
}
