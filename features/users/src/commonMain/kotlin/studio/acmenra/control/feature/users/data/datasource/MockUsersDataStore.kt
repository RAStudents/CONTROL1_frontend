package studio.acmenra.control.feature.users.data.datasource

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import studio.acmenra.control.core.access.data.model.AccessRestrictionDto
import studio.acmenra.control.core.access.domain.model.AccessOrigin
import studio.acmenra.control.core.access.domain.model.CompanyStatus
import studio.acmenra.control.core.access.domain.model.GlobalPermission
import studio.acmenra.control.core.access.domain.model.PermissionKey
import studio.acmenra.control.core.access.domain.model.RestrictionType
import studio.acmenra.control.core.access.domain.model.SupportGrantStatus
import studio.acmenra.control.core.access.domain.model.SupportMode
import studio.acmenra.control.core.access.domain.model.SupportPermission
import studio.acmenra.control.core.access.domain.model.TenantPermission
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.data.model.CompanyMemberDto
import studio.acmenra.control.feature.users.data.model.CompanyMemberMutationResponseDto
import studio.acmenra.control.feature.users.data.model.CompanySupportGrantDto
import studio.acmenra.control.feature.users.data.model.CompanyUsersResponseDto
import studio.acmenra.control.feature.users.data.model.CreateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.CreateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.FreezeAccountRequestDto
import studio.acmenra.control.feature.users.data.model.GlobalMembershipDto
import studio.acmenra.control.feature.users.data.model.GlobalSupportGrantDto
import studio.acmenra.control.feature.users.data.model.GlobalUserSummaryDto
import studio.acmenra.control.feature.users.data.model.GlobalUsersPageResponseDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.UserAccountDto
import studio.acmenra.control.feature.users.data.model.UserHistoryEventDto
import studio.acmenra.control.feature.users.data.model.UserHistoryPageResponseDto
import studio.acmenra.control.feature.users.data.model.VendorCompaniesResponseDto
import studio.acmenra.control.feature.users.data.model.VendorCompanyPickerDto
import studio.acmenra.control.feature.users.domain.model.AccountFreezeCatalog
import studio.acmenra.control.feature.users.domain.model.AccountStatus
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.DerivedMembershipState
import studio.acmenra.control.feature.users.domain.model.FirstLoginFilter
import studio.acmenra.control.feature.users.domain.model.GlobalAccountStatusFilter
import studio.acmenra.control.feature.users.domain.model.GlobalScopeFilter
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery
import studio.acmenra.control.feature.users.domain.model.GlobalUsersSort
import studio.acmenra.control.feature.users.domain.model.MembershipCreationOutcome
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.MembershipManualState
import studio.acmenra.control.feature.users.domain.model.TenantPermissionCatalog
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer

data class MockActorContext(
    val actorUserId: String? = null,
    val actorEmail: String = "operator@control.test",
    val actorGlobalPermissions: Set<GlobalPermission> = GlobalPermission.entries.toSet(),
    val actorTenantPermissions: Set<TenantPermission> = TenantPermission.entries.toSet(),
)

class MockUsersDataStore {
    private data class MockCompany(
        val id: String,
        val name: String,
        val status: CompanyStatus,
        val businessTimezone: String,
        val maxEmployees: Int = 30,
    )

    private data class MockUser(
        val userId: String,
        val email: String,
        var accountStatus: AccountStatus,
        var adminNote: String?,
        var globalPermissions: Set<GlobalPermission>,
        val createdAt: String,
        var lastLoginAt: String?,
        var restriction: AccessRestrictionDto?,
    )

    private data class MockMembership(
        val userId: String,
        val companyId: String,
        var fullName: String,
        var position: String?,
        var manualState: MembershipManualState,
        var expiresAt: String?,
        var tenantPermissions: Set<TenantPermission>,
    )

    private data class MockSupportGrant(
        val grantId: String,
        val userId: String,
        val companyId: String,
        var status: SupportGrantStatus,
        var mode: SupportMode,
        var supportPermissions: Set<SupportPermission>,
        var ticketReference: String?,
        var allowBillingOverride: Boolean,
        val grantedByUserId: String?,
        val grantedByEmail: String?,
        val grantedAt: String,
        var expiresAt: String?,
        var remainingTtlSec: Long?,
    )

    private val mutex = Mutex()
    private var nextUserSeq = 10
    private var nextGrantSeq = 10
    private var nextEventSeq = 10
    private val referenceDate = LocalDate(2026, 12, 4)

    private val companies =
        linkedMapOf(
            "comp_1" to
                MockCompany("comp_1", "Амбер Логистика", CompanyStatus.ACTIVE, "Europe/Moscow", maxEmployees = 30),
            "comp_2" to
                MockCompany("comp_2", "Северная Кухня", CompanyStatus.ACTIVE, "Asia/Yekaterinburg", maxEmployees = 25),
            "comp_3" to MockCompany("comp_3", "ТехноСклад", CompanyStatus.RESTRICTED, "UTC", maxEmployees = 10),
        )

    private val users =
        linkedMapOf(
            "usr_vendor" to
                MockUser(
                    userId = "usr_vendor",
                    email = "root@control.studio",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = "Платформенный администратор",
                    globalPermissions = GlobalPermission.entries.toSet(),
                    createdAt = "2026-01-10T09:00:00Z",
                    lastLoginAt = "2026-12-04T08:00:00Z",
                    restriction = null,
                ),
            "usr_admin_1" to
                MockUser(
                    userId = "usr_admin_1",
                    email = "ivanov@amber.ru",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = null,
                    globalPermissions = emptySet(),
                    createdAt = "2026-02-01T10:00:00Z",
                    lastLoginAt = "2026-12-03T14:20:00Z",
                    restriction = null,
                ),
            "usr_admin_2" to
                MockUser(
                    userId = "usr_admin_2",
                    email = "smirnova@amber.ru",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = "Старший администратор компании",
                    globalPermissions = emptySet(),
                    createdAt = "2026-03-15T11:30:00Z",
                    lastLoginAt = "2026-12-02T17:45:00Z",
                    restriction = null,
                ),
            "usr_pending" to
                MockUser(
                    userId = "usr_pending",
                    email = "novikov@amber.ru",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = null,
                    globalPermissions = emptySet(),
                    createdAt = "2026-12-01T12:00:00Z",
                    lastLoginAt = null,
                    restriction = null,
                ),
            "usr_engineer" to
                MockUser(
                    userId = "usr_engineer",
                    email = "support.eng@control.studio",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = "Инженер L2 техподдержки",
                    globalPermissions = setOf(GlobalPermission.COMPANIES_MONITOR),
                    createdAt = "2026-04-20T09:15:00Z",
                    lastLoginAt = "2026-12-04T07:30:00Z",
                    restriction = null,
                ),
            "usr_frozen" to
                MockUser(
                    userId = "usr_frozen",
                    email = "blocked@partner.ru",
                    accountStatus = AccountStatus.FROZEN,
                    adminNote = "Заблокирован по инциденту безопасности",
                    globalPermissions = emptySet(),
                    createdAt = "2026-05-11T16:00:00Z",
                    lastLoginAt = "2026-11-20T12:00:00Z",
                    restriction =
                        AccessRestrictionDto(
                            type = RestrictionType.SECURITY_COMPROMISE,
                            reason = "Подозрение на компрометацию учётной записи",
                            restrictedAt = "2026-11-25T10:00:00Z",
                            untilAt = null,
                            supportContact = "security@control.studio",
                        ),
                ),
            "usr_no_companies" to
                MockUser(
                    userId = "usr_no_companies",
                    email = "guest.partner@partner.ru",
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = "Ожидает привязки к компании",
                    globalPermissions = emptySet(),
                    createdAt = "2026-12-02T14:30:00Z",
                    lastLoginAt = null,
                    restriction = null,
                ),
        )

    private val memberships =
        mutableListOf(
            MockMembership(
                userId = "usr_admin_1",
                companyId = "comp_1",
                fullName = "Иван Иванов",
                position = "Директор по безопасности",
                manualState = MembershipManualState.ACTIVE,
                expiresAt = null,
                tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
            ),
            MockMembership(
                userId = "usr_admin_2",
                companyId = "comp_1",
                fullName = "Анна Смирнова",
                position = "Операционный менеджер",
                manualState = MembershipManualState.ACTIVE,
                expiresAt = null,
                tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
            ),
            MockMembership(
                userId = "usr_pending",
                companyId = "comp_1",
                fullName = "Дмитрий Новиков",
                position = "Оператор смены",
                manualState = MembershipManualState.ACTIVE,
                expiresAt = "2026-12-31",
                tenantPermissions = TenantPermissionCatalog.OPERATOR_PERMISSIONS,
            ),
            MockMembership(
                userId = "usr_frozen",
                companyId = "comp_1",
                fullName = "Олег Морозов",
                position = "Наблюдатель",
                manualState = MembershipManualState.SUSPENDED,
                expiresAt = "2026-11-30",
                tenantPermissions = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
            ),
            MockMembership(
                userId = "usr_admin_1",
                companyId = "comp_2",
                fullName = "Иван Иванов",
                position = "Администратор филиала",
                manualState = MembershipManualState.ACTIVE,
                expiresAt = null,
                tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
            ),
        )

    private val supportGrants =
        mutableListOf(
            MockSupportGrant(
                grantId = "grant_1",
                userId = "usr_engineer",
                companyId = "comp_1",
                status = SupportGrantStatus.ACTIVE,
                mode = SupportMode.ENGINEERING_SUPPORT,
                supportPermissions = SupportPermission.entries.toSet(),
                ticketReference = "SUP-1042",
                allowBillingOverride = false,
                grantedByUserId = "usr_vendor",
                grantedByEmail = "root@control.studio",
                grantedAt = "2026-12-03T10:00:00Z",
                expiresAt = null,
                remainingTtlSec = null,
            ),
            MockSupportGrant(
                grantId = "grant_2",
                userId = "usr_engineer",
                companyId = "comp_3",
                status = SupportGrantStatus.ACTIVE,
                mode = SupportMode.READ_ONLY_SUPPORT,
                supportPermissions = setOf(SupportPermission.DEVICE_DIAGNOSTICS),
                ticketReference = "SUP-1055",
                allowBillingOverride = true,
                grantedByUserId = "usr_vendor",
                grantedByEmail = "root@control.studio",
                grantedAt = "2026-12-04T09:00:00Z",
                expiresAt = "2026-12-04T15:00:00Z",
                remainingTtlSec = 7200L,
            ),
        )

    private val historyEvents =
        mutableListOf(
            UserHistoryEventDto(
                eventId = "hist_1",
                occurredAt = "2026-12-01T12:00:00Z",
                action = "MEMBERSHIP_CREATED",
                actorUserId = "usr_admin_1",
                actorEmail = "ivanov@amber.ru",
                companyId = "comp_1",
                companyName = "Амбер Логистика",
                targetUserId = "usr_pending",
                summary = "Создано членство сотрудника в компании",
                changedFields = mapOf("role" to "OPERATOR", "expires_at" to "2026-12-31"),
            ),
            UserHistoryEventDto(
                eventId = "hist_2",
                occurredAt = "2026-12-03T10:00:00Z",
                action = "SUPPORT_GRANT_ISSUED",
                actorUserId = "usr_vendor",
                actorEmail = "root@control.studio",
                companyId = "comp_1",
                companyName = "Амбер Логистика",
                targetUserId = "usr_engineer",
                summary = "Выдан бессрочный SupportGrant SUP-1042",
                changedFields = mapOf("mode" to "ENGINEERING_SUPPORT"),
            ),
        )

    private val idempotencyStore = mutableMapOf<String, Pair<String, Any>>()

    suspend fun setCompanyMaxEmployees(
        companyId: String,
        maxEmployees: Int,
    ) {
        mutex.withLock {
            val existing = companies[companyId] ?: return@withLock
            companies[companyId] = existing.copy(maxEmployees = maxEmployees.coerceAtLeast(1))
        }
    }

    suspend fun syncExternalCompanies(externalCompanies: List<CompanyPickerItem>) {
        if (externalCompanies.isEmpty()) return
        mutex.withLock {
            externalCompanies.forEach { ext ->
                if (ext.id.isNotBlank()) {
                    ensureCompanySeededLocked(
                        companyId = ext.id,
                        companyNameHint = ext.name,
                        statusHint = ext.status,
                    )
                    val existing = companies[ext.id] ?: return@forEach
                    companies[ext.id] =
                        existing.copy(
                            businessTimezone = ext.businessTimezone ?: existing.businessTimezone,
                            maxEmployees = ext.maxEmployees ?: existing.maxEmployees,
                        )
                }
            }
        }
    }

    suspend fun getCompanyUsers(
        companyId: String,
        companyNameHint: String? = null,
    ): NetworkResult<CompanyUsersResponseDto> =
        mutex.withLock {
            ensureCompanySeededLocked(companyId = companyId, companyNameHint = companyNameHint)
            val company = companies[companyId] ?: return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val memberDtos =
                memberships
                    .filter { it.companyId == companyId }
                    .mapNotNull { membership ->
                        users[membership.userId]?.let { user -> toCompanyMemberDto(user, membership) }
                    }
            val grantDtos =
                supportGrants
                    .filter { it.companyId == companyId && it.status == SupportGrantStatus.ACTIVE }
                    .mapNotNull { grant -> users[grant.userId]?.let { user -> toCompanyGrantDto(user, grant) } }
            NetworkResult.Success(
                CompanyUsersResponseDto(
                    companyId = company.id,
                    businessTimezone = company.businessTimezone,
                    activeEmployeesCount = activeEmployeesCount(companyId),
                    maxEmployees = company.maxEmployees,
                    members = memberDtos,
                    activeSupportGrants = grantDtos,
                ),
            )
        }

    suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<CompanyMemberMutationResponseDto> =
        mutex.withLock {
            val opKey = "company_create:$companyId:$idempotencyKey"
            val payloadSignature = request.toString()
            idempotencyStore[opKey]?.let { (sig, result) ->
                if (sig != payloadSignature) {
                    return@withLock error(422, "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH", "Payload mismatch for key")
                }
                @Suppress("UNCHECKED_CAST")
                return@withLock result as NetworkResult<CompanyMemberMutationResponseDto>
            }

            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val normalizedEmail = UserEmailNormalizer.normalize(request.email)
            val fullName = request.fullName.trim()
            if (normalizedEmail.isBlank() || !normalizedEmail.contains("@") || fullName.isBlank()) {
                return@withLock error(422, "VALIDATION_ERROR", "Invalid email or full_name")
            }

            val requestedPerms = parseTenantPermissions(request.tenantPermissions)
            if (!actor.actorTenantPermissions.containsAll(requestedPerms)) {
                return@withLock error(403, "PRIVILEGE_ESCALATION", "Cannot grant permissions you do not hold")
            }

            val existingUser = users.values.firstOrNull { it.email == normalizedEmail }
            if (existingUser != null) {
                if (existingUser.accountStatus == AccountStatus.FROZEN) {
                    return@withLock error(409, "ACCOUNT_FROZEN", "Account is frozen")
                }
                if (memberships.any { it.companyId == companyId && it.userId == existingUser.userId }) {
                    return@withLock error(409, "ALREADY_IN_COMPANY", "User is already a member")
                }
                if (isEmployeeLimitReached(companyId)) {
                    return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
                }
                val newMembership =
                    MockMembership(
                        userId = existingUser.userId,
                        companyId = companyId,
                        fullName = fullName,
                        position = request.position?.trim()?.takeIf { it.isNotEmpty() },
                        manualState = MembershipManualState.ACTIVE,
                        expiresAt = request.expiresAt,
                        tenantPermissions = TenantPermissionCatalog.normalizeWithDependencies(requestedPerms),
                    )
                memberships.add(newMembership)
                recordHistory(
                    actor = actor,
                    companyId = companyId,
                    targetUserId = existingUser.userId,
                    action = "MEMBERSHIP_ATTACHED",
                    summary = "Добавлено членство существующего аккаунта",
                )
                val response =
                    NetworkResult.Success(
                        CompanyMemberMutationResponseDto(
                            outcome = MembershipCreationOutcome.ATTACHED_EXISTING,
                            member = toCompanyMemberDto(existingUser, newMembership),
                        ),
                        statusCode = 201,
                    )
                idempotencyStore[opKey] = payloadSignature to response
                return@withLock response
            }

            if (isEmployeeLimitReached(companyId)) {
                return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
            }

            val newUserId = "usr_${++nextUserSeq}"
            val newUser =
                MockUser(
                    userId = newUserId,
                    email = normalizedEmail,
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = null,
                    globalPermissions = emptySet(),
                    createdAt = "2026-12-04T12:00:00Z",
                    lastLoginAt = null,
                    restriction = null,
                )
            users[newUserId] = newUser
            val membership =
                MockMembership(
                    userId = newUserId,
                    companyId = companyId,
                    fullName = fullName,
                    position = request.position?.trim()?.takeIf { it.isNotEmpty() },
                    manualState = MembershipManualState.ACTIVE,
                    expiresAt = request.expiresAt,
                    tenantPermissions = TenantPermissionCatalog.normalizeWithDependencies(requestedPerms),
                )
            memberships.add(membership)
            recordHistory(
                actor = actor,
                companyId = companyId,
                targetUserId = newUserId,
                action = "MEMBERSHIP_CREATED",
                summary = "Создан новый аккаунт и членство в компании",
            )
            val response =
                NetworkResult.Success(
                    CompanyMemberMutationResponseDto(
                        outcome = MembershipCreationOutcome.CREATED_NEW,
                        member = toCompanyMemberDto(newUser, membership),
                    ),
                    statusCode = 201,
                )
            idempotencyStore[opKey] = payloadSignature to response
            response
        }

    suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequestDto,
        actor: MockActorContext,
        enforceTenantSelfRules: Boolean = true,
    ): NetworkResult<CompanyMemberDto> =
        mutex.withLock {
            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val membership =
                memberships.firstOrNull { it.companyId == companyId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "Membership not found")

            val requestedPerms = request.tenantPermissions?.let(::parseTenantPermissions)
            val isSelf = actor.actorUserId != null && actor.actorUserId == userId
            if (enforceTenantSelfRules && isSelf) {
                val permsChanging = requestedPerms != null && requestedPerms != membership.tenantPermissions
                val expiryChanging =
                    request.clearExpiresAt == true ||
                        (request.expiresAt != null && request.expiresAt != membership.expiresAt)
                if (permsChanging || expiryChanging) {
                    return@withLock error(
                        403,
                        "SELF_MODIFICATION_FORBIDDEN",
                        "Cannot modify own permissions or expiry",
                    )
                }
            }

            if (enforceTenantSelfRules && requestedPerms != null) {
                val newlyAdded = requestedPerms - membership.tenantPermissions
                if (!actor.actorTenantPermissions.containsAll(newlyAdded)) {
                    return@withLock error(403, "PRIVILEGE_ESCALATION", "Cannot grant permissions you do not hold")
                }
            }

            val nextPerms =
                requestedPerms?.let(TenantPermissionCatalog::normalizeWithDependencies)
                    ?: membership.tenantPermissions
            val nextExpiresAt =
                when {
                    request.clearExpiresAt == true -> null
                    request.expiresAt != null -> request.expiresAt
                    else -> membership.expiresAt
                }
            val nextFullName = request.fullName?.trim()?.takeIf { it.isNotEmpty() } ?: membership.fullName
            val nextPosition =
                if (request.position != null) {
                    request.position.trim().takeIf { it.isNotEmpty() }
                } else {
                    membership.position
                }

            val wasExpired =
                membership.manualState == MembershipManualState.ACTIVE && isMembershipExpired(membership.expiresAt)
            val becomesNonExpired = !isMembershipExpired(nextExpiresAt)
            if (wasExpired && becomesNonExpired && isEmployeeLimitReached(companyId)) {
                return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
            }

            if (isLastCompanyAdminCandidate(user, membership) &&
                (TenantPermission.USERS_MANAGE !in nextPerms || nextExpiresAt != null)
            ) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot remove the last company administrator")
            }

            membership.fullName = nextFullName
            membership.position = nextPosition
            membership.expiresAt = nextExpiresAt
            membership.tenantPermissions = nextPerms
            recordHistory(actor, companyId, userId, "MEMBERSHIP_UPDATED", "Обновлены данные членства")
            NetworkResult.Success(toCompanyMemberDto(user, membership))
        }

    suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
        enforceTenantSelfRules: Boolean = true,
    ): NetworkResult<CompanyMemberDto> =
        mutex.withLock {
            val opKey = "transfer:$companyId:$userId:$idempotencyKey"
            val sig = request.toString()
            idempotencyStore[opKey]?.let { (storedSig, res) ->
                if (storedSig != sig) return@withLock error(422, "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH", "Payload mismatch")
                @Suppress("UNCHECKED_CAST")
                return@withLock res as NetworkResult<CompanyMemberDto>
            }

            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val sourceUser = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val sourceMembership =
                memberships.firstOrNull { it.companyId == companyId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "Membership not found")

            if (enforceTenantSelfRules && actor.actorUserId != null && actor.actorUserId == userId) {
                return@withLock error(403, "SELF_MODIFICATION_FORBIDDEN", "Cannot transfer own membership")
            }
            if (sourceMembership.manualState == MembershipManualState.SUSPENDED) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot transfer suspended membership")
            }

            val normalizedTarget = UserEmailNormalizer.normalize(request.targetEmail)
            if (normalizedTarget.isBlank() || !normalizedTarget.contains("@")) {
                return@withLock error(422, "VALIDATION_ERROR", "Invalid target email")
            }
            if (normalizedTarget == sourceUser.email) {
                return@withLock error(422, "VALIDATION_ERROR", "Target email matches current email")
            }

            val existingTarget = users.values.firstOrNull { it.email == normalizedTarget }
            val targetUser =
                if (existingTarget != null) {
                    if (existingTarget.accountStatus == AccountStatus.FROZEN) {
                        return@withLock error(409, "ACCOUNT_FROZEN", "Target account is frozen")
                    }
                    if (memberships.any { it.companyId == companyId && it.userId == existingTarget.userId }) {
                        return@withLock error(409, "ALREADY_IN_COMPANY", "Target user is already in company")
                    }
                    existingTarget
                } else {
                    val createdId = "usr_${++nextUserSeq}"
                    MockUser(
                        userId = createdId,
                        email = normalizedTarget,
                        accountStatus = AccountStatus.ACTIVE,
                        adminNote = null,
                        globalPermissions = emptySet(),
                        createdAt = "2026-12-04T12:00:00Z",
                        lastLoginAt = null,
                        restriction = null,
                    ).also { users[createdId] = it }
                }

            memberships.remove(sourceMembership)
            val transferred =
                sourceMembership.copy(
                    userId = targetUser.userId,
                )
            memberships.add(transferred)
            recordHistory(
                actor = actor,
                companyId = companyId,
                targetUserId = targetUser.userId,
                action = "MEMBERSHIP_TRANSFERRED",
                summary = "Членство передано с ${sourceUser.email} на ${targetUser.email}",
            )
            val result = NetworkResult.Success(toCompanyMemberDto(targetUser, transferred))
            idempotencyStore[opKey] = sig to result
            result
        }

    suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
        actor: MockActorContext,
        enforceTenantSelfRules: Boolean = true,
    ): NetworkResult<CompanyMemberDto> =
        mutex.withLock {
            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val membership =
                memberships.firstOrNull { it.companyId == companyId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "Membership not found")

            if (enforceTenantSelfRules && actor.actorUserId != null && actor.actorUserId == userId) {
                return@withLock error(403, "SELF_MODIFICATION_FORBIDDEN", "Cannot suspend own membership")
            }
            if (isLastCompanyAdminCandidate(user, membership)) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot suspend the last company administrator")
            }

            membership.manualState = MembershipManualState.SUSPENDED
            recordHistory(actor, companyId, userId, "MEMBERSHIP_SUSPENDED", "Членство приостановлено")
            NetworkResult.Success(toCompanyMemberDto(user, membership))
        }

    suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
        actor: MockActorContext,
    ): NetworkResult<CompanyMemberDto> =
        mutex.withLock {
            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val membership =
                memberships.firstOrNull { it.companyId == companyId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "Membership not found")

            if (membership.manualState != MembershipManualState.ACTIVE && isEmployeeLimitReached(companyId)) {
                return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
            }

            membership.manualState = MembershipManualState.ACTIVE
            recordHistory(actor, companyId, userId, "MEMBERSHIP_RESUMED", "Членство возобновлено")
            NetworkResult.Success(toCompanyMemberDto(user, membership))
        }

    suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
        actor: MockActorContext,
        enforceTenantSelfRules: Boolean = true,
    ): NetworkResult<Unit> =
        mutex.withLock {
            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val membership =
                memberships.firstOrNull { it.companyId == companyId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "Membership not found")

            if (enforceTenantSelfRules && actor.actorUserId != null && actor.actorUserId == userId) {
                return@withLock error(403, "SELF_MODIFICATION_FORBIDDEN", "Cannot remove own membership")
            }
            if (isLastCompanyAdminCandidate(user, membership)) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot remove the last company administrator")
            }

            memberships.remove(membership)
            recordHistory(actor, companyId, userId, "MEMBERSHIP_DELETED", "Членство удалено из компании")
            NetworkResult.Success(Unit, statusCode = 204)
        }

    suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
    ): NetworkResult<UserHistoryPageResponseDto> =
        mutex.withLock {
            if (companyId !in companies) return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            val items =
                historyEvents
                    .filter { it.companyId == companyId && it.targetUserId == userId }
                    .sortedByDescending { it.eventId }
            NetworkResult.Success(UserHistoryPageResponseDto(items = items, nextCursor = null, hasMore = false))
        }

    suspend fun getVendorCompanies(
        search: String,
        limit: Int,
    ): NetworkResult<VendorCompaniesResponseDto> =
        mutex.withLock {
            val q = search.trim()
            val items =
                companies.values
                    .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
                    .sortedBy { it.name.lowercase() }
                    .take(limit.coerceIn(1, 100))
                    .map {
                        VendorCompanyPickerDto(
                            id = it.id,
                            name = it.name,
                            status = it.status,
                            activeEmployeesCount = activeEmployeesCount(it.id),
                            maxEmployees = it.maxEmployees,
                            businessTimezone = it.businessTimezone,
                        )
                    }
            NetworkResult.Success(VendorCompaniesResponseDto(items = items))
        }

    suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPageResponseDto> =
        mutex.withLock {
            val search = query.search.trim()
            val filtered =
                users.values
                    .filter { user ->
                        val userMemberships = memberships.filter { it.userId == user.userId }
                        val companyNames = userMemberships.mapNotNull { companies[it.companyId]?.name }
                        val hasActiveGrant =
                            supportGrants.any { it.userId == user.userId && it.status == SupportGrantStatus.ACTIVE }

                        val matchesSearch =
                            search.isEmpty() ||
                                user.email.contains(search, ignoreCase = true) ||
                                user.adminNote?.contains(search, ignoreCase = true) == true ||
                                userMemberships.any { it.fullName.contains(search, ignoreCase = true) } ||
                                companyNames.any { it.contains(search, ignoreCase = true) }

                        val matchesAccountStatus =
                            when (query.accountStatus) {
                                GlobalAccountStatusFilter.ALL -> true
                                GlobalAccountStatusFilter.ACTIVE -> user.accountStatus == AccountStatus.ACTIVE
                                GlobalAccountStatusFilter.FROZEN -> user.accountStatus == AccountStatus.FROZEN
                            }

                        val matchesFirstLogin =
                            when (query.firstLogin) {
                                FirstLoginFilter.ALL -> true
                                FirstLoginFilter.PENDING -> user.lastLoginAt == null
                                FirstLoginFilter.LOGGED_IN -> user.lastLoginAt != null
                            }

                        val matchesScope =
                            when (query.scope) {
                                GlobalScopeFilter.ALL -> true
                                GlobalScopeFilter.GLOBAL_ADMIN -> user.globalPermissions.isNotEmpty()
                                GlobalScopeFilter.NO_COMPANIES -> userMemberships.isEmpty()
                                GlobalScopeFilter.HAS_SUPPORT_GRANT -> hasActiveGrant
                            }

                        matchesSearch && matchesAccountStatus && matchesFirstLogin && matchesScope
                    }

            val sorted =
                when (query.sort) {
                    GlobalUsersSort.EMAIL_ASC ->
                        filtered.sortedWith(compareBy<MockUser> { it.email }.thenBy { it.userId })

                    GlobalUsersSort.CREATED_DESC ->
                        filtered.sortedWith(compareByDescending<MockUser> { it.createdAt }.thenBy { it.userId })

                    GlobalUsersSort.LAST_LOGIN_DESC ->
                        filtered.sortedWith(
                            compareBy<MockUser> { it.lastLoginAt == null }
                                .thenByDescending { it.lastLoginAt ?: "" }
                                .thenBy { it.userId },
                        )
                }

            val limit = query.limit.coerceIn(1, 100)
            val fingerprint =
                listOf(
                    search,
                    query.accountStatus.name,
                    query.firstLogin.name,
                    query.scope.name,
                    query.sort.name,
                    limit.toString(),
                ).joinToString("|")

            val offset =
                if (query.cursor == null) {
                    0
                } else {
                    val parts = query.cursor.split("::", limit = 2)
                    if (parts.size != 2 || parts[0] != fingerprint) {
                        return@withLock error(
                            422,
                            "INVALID_PAGINATION_CURSOR",
                            "Cursor does not match current query filters",
                        )
                    }
                    parts[1].toIntOrNull()
                        ?: return@withLock error(422, "INVALID_PAGINATION_CURSOR", "Malformed cursor")
                }

            val pageItems = sorted.drop(offset).take(limit)
            val nextOffset = offset + pageItems.size
            val hasMore = nextOffset < sorted.size
            val nextCursor = if (hasMore) "$fingerprint::$nextOffset" else null

            NetworkResult.Success(
                GlobalUsersPageResponseDto(
                    items = pageItems.map(::toGlobalUserSummaryDto),
                    nextCursor = nextCursor,
                    hasMore = hasMore,
                ),
            )
        }

    suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccountDto> =
        mutex.withLock {
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            NetworkResult.Success(toUserAccountDto(user))
        }

    suspend fun createGlobalUser(
        request: CreateGlobalUserRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<UserAccountDto> =
        mutex.withLock {
            val opKey = "global_create:$idempotencyKey"
            val sig = request.toString()
            idempotencyStore[opKey]?.let { (storedSig, res) ->
                if (storedSig != sig) return@withLock error(422, "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH", "Payload mismatch")
                @Suppress("UNCHECKED_CAST")
                return@withLock res as NetworkResult<UserAccountDto>
            }

            val normalizedEmail = UserEmailNormalizer.normalize(request.email)
            if (normalizedEmail.isBlank() || !normalizedEmail.contains("@")) {
                return@withLock error(422, "VALIDATION_ERROR", "Invalid email")
            }
            if (users.values.any { it.email == normalizedEmail }) {
                return@withLock error(409, "STATE_CONFLICT", "Account with this email already exists")
            }

            val initial = request.initialMembership
            if (initial != null) {
                if (initial.companyId !in companies) {
                    return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
                }
                if (initial.fullName.trim().isEmpty()) {
                    return@withLock error(422, "VALIDATION_ERROR", "Initial membership full_name is required")
                }
                if (isEmployeeLimitReached(initial.companyId)) {
                    return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
                }
            }

            val globalPerms = parseGlobalPermissions(request.globalPermissions)
            val userId = "usr_${++nextUserSeq}"
            val created =
                MockUser(
                    userId = userId,
                    email = normalizedEmail,
                    accountStatus = AccountStatus.ACTIVE,
                    adminNote = request.adminNote?.trim()?.takeIf { it.isNotEmpty() },
                    globalPermissions = globalPerms,
                    createdAt = "2026-12-04T12:30:00Z",
                    lastLoginAt = null,
                    restriction = null,
                )
            users[userId] = created

            if (initial != null) {
                val tenantPerms =
                    TenantPermissionCatalog.normalizeWithDependencies(parseTenantPermissions(initial.tenantPermissions))
                memberships.add(
                    MockMembership(
                        userId = userId,
                        companyId = initial.companyId,
                        fullName = initial.fullName.trim(),
                        position = initial.position?.trim()?.takeIf { it.isNotEmpty() },
                        manualState = MembershipManualState.ACTIVE,
                        expiresAt = initial.expiresAt,
                        tenantPermissions = tenantPerms,
                    ),
                )
            }

            recordHistory(actor, initial?.companyId, userId, "ACCOUNT_CREATED", "Создан аккаунт $normalizedEmail")
            val result = NetworkResult.Success(toUserAccountDto(created), statusCode = 201)
            idempotencyStore[opKey] = sig to result
            result
        }

    suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequestDto,
        actor: MockActorContext,
    ): NetworkResult<UserAccountDto> =
        mutex.withLock {
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val nextGlobalPerms = request.globalPermissions?.let(::parseGlobalPermissions) ?: user.globalPermissions

            val removingOwnGlobalManage =
                actor.actorUserId != null &&
                    actor.actorUserId == userId &&
                    GlobalPermission.GLOBAL_USERS_MANAGE in user.globalPermissions &&
                    GlobalPermission.GLOBAL_USERS_MANAGE !in nextGlobalPerms
            if (removingOwnGlobalManage) {
                return@withLock error(403, "SELF_MODIFICATION_FORBIDDEN", "Cannot remove own GLOBAL_USERS_MANAGE")
            }

            if (isLastGlobalAdminCandidate(user) && GlobalPermission.GLOBAL_USERS_MANAGE !in nextGlobalPerms) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot remove the last global administrator")
            }
            if (request.globalPermissions != null) {
                val changed =
                    (nextGlobalPerms - user.globalPermissions) + (user.globalPermissions - nextGlobalPerms)
                if ((changed - actor.actorGlobalPermissions).isNotEmpty()) {
                    return@withLock error(
                        403,
                        "PRIVILEGE_ESCALATION",
                        "Cannot modify global permissions you do not hold",
                    )
                }
            }

            if (request.adminNote != null) {
                user.adminNote = request.adminNote.trim().takeIf { it.isNotEmpty() }
            }
            user.globalPermissions = nextGlobalPerms
            recordHistory(actor, null, userId, "ACCOUNT_UPDATED", "Обновлены глобальные параметры аккаунта")
            NetworkResult.Success(toUserAccountDto(user))
        }

    suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<Unit> =
        mutex.withLock {
            val opKey = "resend:$userId:$idempotencyKey"
            idempotencyStore[opKey]?.let { (_, res) ->
                @Suppress("UNCHECKED_CAST")
                return@withLock res as NetworkResult<Unit>
            }
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            if (user.lastLoginAt != null) {
                return@withLock error(409, "STATE_CONFLICT", "User has already logged in")
            }
            recordHistory(actor, null, userId, "CREDENTIALS_RESENT", "Повторно отправлены первичные учётные данные")
            val result = NetworkResult.Success(Unit, statusCode = 200)
            idempotencyStore[opKey] = "resend" to result
            result
        }

    suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequestDto,
        actor: MockActorContext,
    ): NetworkResult<UserAccountDto> =
        mutex.withLock {
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            if (actor.actorUserId != null && actor.actorUserId == userId) {
                return@withLock error(403, "SELF_MODIFICATION_FORBIDDEN", "Cannot freeze own account")
            }
            if (request.type !in AccountFreezeCatalog.SELECTABLE_CAUSES || request.reason.trim().isEmpty()) {
                return@withLock error(422, "VALIDATION_ERROR", "Invalid freeze cause or empty reason")
            }
            if (isLastGlobalAdminCandidate(user)) {
                return@withLock error(409, "STATE_CONFLICT", "Cannot freeze the last global administrator")
            }
            user.accountStatus = AccountStatus.FROZEN
            user.restriction =
                AccessRestrictionDto(
                    type = request.type,
                    reason = request.reason.trim(),
                    restrictedAt = "2026-12-04T13:00:00Z",
                    untilAt = request.untilAt,
                    supportContact = request.supportContact?.trim()?.takeIf { it.isNotEmpty() },
                )
            recordHistory(actor, null, userId, "ACCOUNT_FROZEN", "Аккаунт заморожен: ${request.type.name}")
            NetworkResult.Success(toUserAccountDto(user))
        }

    suspend fun unfreezeGlobalUser(
        userId: String,
        actor: MockActorContext,
    ): NetworkResult<UserAccountDto> =
        mutex.withLock {
            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            user.accountStatus = AccountStatus.ACTIVE
            user.restriction = null
            recordHistory(actor, null, userId, "ACCOUNT_UNFROZEN", "Блокировка аккаунта снята")
            NetworkResult.Success(toUserAccountDto(user))
        }

    suspend fun getGlobalUserHistory(userId: String): NetworkResult<UserHistoryPageResponseDto> =
        mutex.withLock {
            if (userId !in users) return@withLock notFound("USER_NOT_FOUND", "User not found")
            val items = historyEvents.filter { it.targetUserId == userId }.sortedByDescending { it.eventId }
            NetworkResult.Success(UserHistoryPageResponseDto(items = items, nextCursor = null, hasMore = false))
        }

    suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<GlobalMembershipDto> =
        mutex.withLock {
            val opKey = "global_membership:$userId:${request.companyId}:$idempotencyKey"
            val sig = request.toString()
            idempotencyStore[opKey]?.let { (storedSig, res) ->
                if (storedSig != sig) return@withLock error(422, "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH", "Payload mismatch")
                @Suppress("UNCHECKED_CAST")
                return@withLock res as NetworkResult<GlobalMembershipDto>
            }

            val user = users[userId] ?: return@withLock notFound("USER_NOT_FOUND", "User not found")
            val company =
                companies[request.companyId] ?: return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            if (user.accountStatus == AccountStatus.FROZEN) {
                return@withLock error(409, "ACCOUNT_FROZEN", "Account is frozen")
            }
            if (memberships.any { it.companyId == request.companyId && it.userId == userId }) {
                return@withLock error(409, "ALREADY_IN_COMPANY", "User already has membership in company")
            }
            val fullName = request.fullName.trim()
            if (fullName.isEmpty()) {
                return@withLock error(422, "VALIDATION_ERROR", "full_name is required")
            }
            if (isEmployeeLimitReached(request.companyId)) {
                return@withLock error(409, "EMPLOYEE_LIMIT_REACHED", "Company employee limit reached")
            }
            val perms =
                TenantPermissionCatalog.normalizeWithDependencies(
                    parseTenantPermissions(request.tenantPermissions),
                )
            val membership =
                MockMembership(
                    userId = userId,
                    companyId = request.companyId,
                    fullName = fullName,
                    position = request.position?.trim()?.takeIf { it.isNotEmpty() },
                    manualState = MembershipManualState.ACTIVE,
                    expiresAt = request.expiresAt,
                    tenantPermissions = perms,
                )
            memberships.add(membership)
            recordHistory(
                actor = actor,
                companyId = request.companyId,
                targetUserId = userId,
                action = "MEMBERSHIP_CREATED",
                summary = "Добавлено членство в ${company.name}",
            )
            val result = NetworkResult.Success(toGlobalMembershipDto(user, membership, company), statusCode = 201)
            idempotencyStore[opKey] = sig to result
            result
        }

    suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateCompanyMemberRequestDto,
        actor: MockActorContext,
    ): NetworkResult<GlobalMembershipDto> {
        val companyResult = updateCompanyMember(companyId, userId, request, actor, enforceTenantSelfRules = false)
        return when (companyResult) {
            is NetworkResult.Failure -> companyResult
            is NetworkResult.Success ->
                mutex.withLock {
                    val user = users[userId]!!
                    val company = companies[companyId]!!
                    val membership = memberships.first { it.userId == userId && it.companyId == companyId }
                    NetworkResult.Success(toGlobalMembershipDto(user, membership, company))
                }
        }
    }

    suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<GlobalMembershipDto> {
        val transferResult =
            transferCompanyMembership(
                companyId = companyId,
                userId = userId,
                request = request,
                idempotencyKey = idempotencyKey,
                actor = actor,
                enforceTenantSelfRules = false,
            )
        return when (transferResult) {
            is NetworkResult.Failure -> transferResult
            is NetworkResult.Success ->
                mutex.withLock {
                    val targetUser = users[transferResult.data.userId]!!
                    val company = companies[companyId]!!
                    val membership = memberships.first { it.userId == targetUser.userId && it.companyId == companyId }
                    NetworkResult.Success(toGlobalMembershipDto(targetUser, membership, company))
                }
        }
    }

    suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
        actor: MockActorContext,
    ): NetworkResult<GlobalMembershipDto> =
        when (val res = suspendCompanyMember(companyId, userId, actor, enforceTenantSelfRules = false)) {
            is NetworkResult.Failure -> res
            is NetworkResult.Success ->
                mutex.withLock {
                    val user = users[userId]!!
                    val company = companies[companyId]!!
                    val membership = memberships.first { it.userId == userId && it.companyId == companyId }
                    NetworkResult.Success(toGlobalMembershipDto(user, membership, company))
                }
        }

    suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
        actor: MockActorContext,
    ): NetworkResult<GlobalMembershipDto> =
        when (val res = resumeCompanyMember(companyId, userId, actor)) {
            is NetworkResult.Failure -> res
            is NetworkResult.Success ->
                mutex.withLock {
                    val user = users[userId]!!
                    val company = companies[companyId]!!
                    val membership = memberships.first { it.userId == userId && it.companyId == companyId }
                    NetworkResult.Success(toGlobalMembershipDto(user, membership, company))
                }
        }

    suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
        actor: MockActorContext,
    ): NetworkResult<Unit> = deleteCompanyMember(companyId, userId, actor, enforceTenantSelfRules = false)

    suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequestDto,
        idempotencyKey: String,
        actor: MockActorContext,
    ): NetworkResult<GlobalSupportGrantDto> =
        mutex.withLock {
            val opKey = "grant_create:$userId:${request.companyId}:$idempotencyKey"
            val sig = request.toString()
            idempotencyStore[opKey]?.let { (storedSig, res) ->
                if (storedSig != sig) return@withLock error(422, "IDEMPOTENCY_KEY_PAYLOAD_MISMATCH", "Payload mismatch")
                @Suppress("UNCHECKED_CAST")
                return@withLock res as NetworkResult<GlobalSupportGrantDto>
            }

            if (userId !in users) return@withLock notFound("USER_NOT_FOUND", "User not found")
            val company =
                companies[request.companyId] ?: return@withLock notFound("COMPANY_NOT_FOUND", "Company not found")
            if (request.allowBillingOverride &&
                GlobalPermission.COMPANIES_FREEZE !in actor.actorGlobalPermissions
            ) {
                return@withLock error(403, "PERMISSION_DENIED", "COMPANIES_FREEZE is required for billing override")
            }
            if (supportGrants.any {
                    it.userId == userId && it.companyId == request.companyId && it.status == SupportGrantStatus.ACTIVE
                }
            ) {
                return@withLock error(409, "SUPPORT_GRANT_ALREADY_EXISTS", "Active SupportGrant already exists")
            }
            val grant =
                MockSupportGrant(
                    grantId = "grant_${++nextGrantSeq}",
                    userId = userId,
                    companyId = request.companyId,
                    status = SupportGrantStatus.ACTIVE,
                    mode = request.mode,
                    supportPermissions = parseSupportPermissions(request.supportPermissions),
                    ticketReference = request.ticketReference?.trim()?.takeIf { it.isNotEmpty() },
                    allowBillingOverride = request.allowBillingOverride,
                    grantedByUserId = actor.actorUserId,
                    grantedByEmail = actor.actorEmail,
                    grantedAt = "2026-12-04T13:10:00Z",
                    expiresAt = request.expiresAt,
                    remainingTtlSec = if (request.expiresAt == null) null else 3600L,
                )
            supportGrants.add(grant)
            recordHistory(
                actor = actor,
                companyId = request.companyId,
                targetUserId = userId,
                action = "SUPPORT_GRANT_ISSUED",
                summary = "Выдан SupportGrant ${grant.grantId}",
            )
            val result = NetworkResult.Success(toGlobalSupportGrantDto(grant, company), statusCode = 201)
            idempotencyStore[opKey] = sig to result
            result
        }

    suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequestDto,
        actor: MockActorContext,
    ): NetworkResult<GlobalSupportGrantDto> =
        mutex.withLock {
            val grant =
                supportGrants.firstOrNull { it.grantId == grantId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "SupportGrant not found")
            val company = companies[grant.companyId]!!

            if (request.allowBillingOverride != null &&
                request.allowBillingOverride != grant.allowBillingOverride &&
                GlobalPermission.COMPANIES_FREEZE !in actor.actorGlobalPermissions
            ) {
                return@withLock error(403, "PERMISSION_DENIED", "COMPANIES_FREEZE is required for billing override")
            }

            request.mode?.let { grant.mode = it }
            request.supportPermissions?.let { grant.supportPermissions = parseSupportPermissions(it) }
            if (request.ticketReference != null) {
                grant.ticketReference = request.ticketReference.trim().takeIf { it.isNotEmpty() }
            }
            request.allowBillingOverride?.let { grant.allowBillingOverride = it }
            when {
                request.clearExpiresAt == true -> {
                    grant.expiresAt = null
                    grant.remainingTtlSec = null
                }

                request.expiresAt != null -> {
                    grant.expiresAt = request.expiresAt
                    grant.remainingTtlSec = 3600L
                }
            }
            recordHistory(actor, grant.companyId, userId, "SUPPORT_GRANT_UPDATED", "Обновлён SupportGrant $grantId")
            NetworkResult.Success(toGlobalSupportGrantDto(grant, company))
        }

    suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
        actor: MockActorContext,
    ): NetworkResult<Unit> =
        mutex.withLock {
            val grant =
                supportGrants.firstOrNull { it.grantId == grantId && it.userId == userId }
                    ?: return@withLock notFound("USER_NOT_FOUND", "SupportGrant not found")
            grant.status = SupportGrantStatus.REVOKED
            grant.remainingTtlSec = 0L
            recordHistory(actor, grant.companyId, userId, "SUPPORT_GRANT_REVOKED", "Отозван SupportGrant $grantId")
            NetworkResult.Success(Unit, statusCode = 204)
        }

    private fun isActiveEmployeeMembership(membership: MockMembership): Boolean =
        membership.manualState == MembershipManualState.ACTIVE && !isMembershipExpired(membership.expiresAt)

    private fun activeEmployeesCount(companyId: String): Int =
        memberships.count { it.companyId == companyId && isActiveEmployeeMembership(it) }

    private fun isEmployeeLimitReached(companyId: String): Boolean {
        val company = companies[companyId] ?: return false
        return activeEmployeesCount(companyId) >= company.maxEmployees
    }

    private fun isMembershipExpired(expiresAt: String?): Boolean {
        val parsed = MembershipDateCodec.parseOrNull(expiresAt) ?: return false
        return parsed < referenceDate
    }

    private fun isLastCompanyAdminCandidate(
        user: MockUser,
        membership: MockMembership,
    ): Boolean {
        val isTargetCandidate =
            user.accountStatus != AccountStatus.FROZEN &&
                membership.manualState == MembershipManualState.ACTIVE &&
                !isMembershipExpired(membership.expiresAt) &&
                membership.expiresAt == null &&
                TenantPermission.USERS_MANAGE in membership.tenantPermissions
        if (!isTargetCandidate) return false

        val otherAdmins =
            memberships.count { other ->
                other.companyId == membership.companyId &&
                    other.userId != membership.userId &&
                    users[other.userId]?.accountStatus != AccountStatus.FROZEN &&
                    other.manualState == MembershipManualState.ACTIVE &&
                    !isMembershipExpired(other.expiresAt) &&
                    other.expiresAt == null &&
                    TenantPermission.USERS_MANAGE in other.tenantPermissions
            }
        return otherAdmins == 0
    }

    private fun isLastGlobalAdminCandidate(user: MockUser): Boolean {
        if (user.accountStatus == AccountStatus.FROZEN ||
            GlobalPermission.GLOBAL_USERS_MANAGE !in user.globalPermissions
        ) {
            return false
        }
        val otherGlobalAdmins =
            users.values.count { other ->
                other.userId != user.userId &&
                    other.accountStatus != AccountStatus.FROZEN &&
                    GlobalPermission.GLOBAL_USERS_MANAGE in other.globalPermissions
            }
        return otherGlobalAdmins == 0
    }

    private fun toCompanyMemberDto(
        user: MockUser,
        membership: MockMembership,
    ): CompanyMemberDto {
        val isExpired = isMembershipExpired(membership.expiresAt)
        val effectiveState =
            when {
                membership.manualState == MembershipManualState.SUSPENDED -> DerivedMembershipState.SUSPENDED
                isExpired -> DerivedMembershipState.EXPIRED
                else -> DerivedMembershipState.ACTIVE
            }
        val origins = linkedSetOf(AccessOrigin.DIRECT_MEMBERSHIP)
        if (user.globalPermissions.any { it in GlobalPermission.COMPANY_DASHBOARD_PERMISSIONS }) {
            origins.add(AccessOrigin.VENDOR_GLOBAL)
        }
        if (supportGrants.any {
                it.userId == user.userId &&
                    it.companyId == membership.companyId &&
                    it.status == SupportGrantStatus.ACTIVE
            }
        ) {
            origins.add(AccessOrigin.SUPPORT_GRANT)
        }
        val permSources: Map<PermissionKey, Set<AccessOrigin>> =
            membership.tenantPermissions.associate { perm ->
                PermissionKey.Tenant(perm) to setOf(AccessOrigin.DIRECT_MEMBERSHIP)
            }
        return CompanyMemberDto(
            userId = user.userId,
            email = user.email,
            fullName = membership.fullName,
            position = membership.position,
            accountStatus = user.accountStatus,
            lastLoginAt = user.lastLoginAt,
            manualState = membership.manualState,
            effectiveState = effectiveState,
            isExpired = isExpired,
            expiresAt = membership.expiresAt,
            tenantPermissions = membership.tenantPermissions,
            activeOrigins = origins,
            permissionSources = permSources,
        )
    }

    private fun toCompanyGrantDto(
        user: MockUser,
        grant: MockSupportGrant,
    ): CompanySupportGrantDto =
        CompanySupportGrantDto(
            grantId = grant.grantId,
            userId = user.userId,
            email = user.email,
            mode = grant.mode,
            supportPermissions = grant.supportPermissions,
            ticketReference = grant.ticketReference,
            allowBillingOverride = grant.allowBillingOverride,
            grantedByUserId = grant.grantedByUserId,
            grantedByEmail = grant.grantedByEmail,
            grantedAt = grant.grantedAt,
            expiresAt = grant.expiresAt,
            remainingTtlSec = grant.remainingTtlSec,
        )

    private fun toGlobalMembershipDto(
        user: MockUser,
        membership: MockMembership,
        company: MockCompany,
    ): GlobalMembershipDto {
        val isExpired = isMembershipExpired(membership.expiresAt)
        val effective =
            when {
                membership.manualState == MembershipManualState.SUSPENDED -> DerivedMembershipState.SUSPENDED
                isExpired -> DerivedMembershipState.EXPIRED
                else -> DerivedMembershipState.ACTIVE
            }
        return GlobalMembershipDto(
            companyId = company.id,
            companyName = company.name,
            companyStatus = company.status,
            fullName = membership.fullName,
            position = membership.position,
            manualState = membership.manualState,
            effectiveState = effective,
            isExpired = isExpired,
            expiresAt = membership.expiresAt,
            businessTimezone = company.businessTimezone,
            activeEmployeesCount = activeEmployeesCount(company.id),
            maxEmployees = company.maxEmployees,
            tenantPermissions = membership.tenantPermissions,
        )
    }

    private fun toGlobalSupportGrantDto(
        grant: MockSupportGrant,
        company: MockCompany,
    ): GlobalSupportGrantDto =
        GlobalSupportGrantDto(
            grantId = grant.grantId,
            companyId = company.id,
            companyName = company.name,
            status = grant.status,
            mode = grant.mode,
            supportPermissions = grant.supportPermissions,
            ticketReference = grant.ticketReference,
            allowBillingOverride = grant.allowBillingOverride,
            grantedByUserId = grant.grantedByUserId,
            grantedAt = grant.grantedAt,
            expiresAt = grant.expiresAt,
            remainingTtlSec = grant.remainingTtlSec,
        )

    private fun toGlobalUserSummaryDto(user: MockUser): GlobalUserSummaryDto {
        val userMemberships = memberships.filter { it.userId == user.userId }
        val names = userMemberships.mapNotNull { companies[it.companyId]?.name }
        val hasActiveGrant = supportGrants.any { it.userId == user.userId && it.status == SupportGrantStatus.ACTIVE }
        return GlobalUserSummaryDto(
            userId = user.userId,
            email = user.email,
            accountStatus = user.accountStatus,
            lastLoginAt = user.lastLoginAt,
            globalPermissions = user.globalPermissions,
            adminNote = user.adminNote,
            createdAt = user.createdAt,
            membershipCount = userMemberships.size,
            companyNamesSummary = names,
            hasActiveSupportGrant = hasActiveGrant,
        )
    }

    private fun toUserAccountDto(user: MockUser): UserAccountDto {
        val userMemberships =
            memberships
                .filter { it.userId == user.userId }
                .mapNotNull { m -> companies[m.companyId]?.let { c -> toGlobalMembershipDto(user, m, c) } }
        val userGrants =
            supportGrants
                .filter { it.userId == user.userId && it.status == SupportGrantStatus.ACTIVE }
                .mapNotNull { g -> companies[g.companyId]?.let { c -> toGlobalSupportGrantDto(g, c) } }
        return UserAccountDto(
            userId = user.userId,
            email = user.email,
            accountStatus = user.accountStatus,
            adminNote = user.adminNote,
            globalPermissions = user.globalPermissions,
            createdAt = user.createdAt,
            lastLoginAt = user.lastLoginAt,
            restriction = user.restriction,
            memberships = userMemberships,
            supportGrants = userGrants,
        )
    }

    private fun recordHistory(
        actor: MockActorContext,
        companyId: String?,
        targetUserId: String,
        action: String,
        summary: String,
    ) {
        historyEvents.add(
            UserHistoryEventDto(
                eventId = "hist_${++nextEventSeq}",
                occurredAt = "2026-12-04T13:30:00Z",
                action = action,
                actorUserId = actor.actorUserId,
                actorEmail = actor.actorEmail,
                companyId = companyId,
                companyName = companyId?.let { companies[it]?.name },
                targetUserId = targetUserId,
                summary = summary,
            ),
        )
    }

    private fun ensureCompanySeededLocked(
        companyId: String,
        companyNameHint: String? = null,
        statusHint: CompanyStatus = CompanyStatus.ACTIVE,
    ) {
        if (companyId.isBlank()) return
        val existing = companies[companyId]
        if (existing != null) {
            if (!companyNameHint.isNullOrBlank() && existing.name != companyNameHint) {
                companies[companyId] = existing.copy(name = companyNameHint, status = statusHint)
            }
            return
        }
        val resolvedName = companyNameHint?.takeIf { it.isNotBlank() } ?: "Компания $companyId"
        companies[companyId] =
            MockCompany(
                id = companyId,
                name = resolvedName,
                status = statusHint,
                businessTimezone = "Europe/Moscow",
            )
        memberships.addAll(
            listOf(
                MockMembership(
                    userId = "usr_admin_1",
                    companyId = companyId,
                    fullName = "Иван Иванов",
                    position = "Администратор",
                    manualState = MembershipManualState.ACTIVE,
                    expiresAt = null,
                    tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                ),
                MockMembership(
                    userId = "usr_admin_2",
                    companyId = companyId,
                    fullName = "Анна Смирнова",
                    position = "Операционный менеджер",
                    manualState = MembershipManualState.ACTIVE,
                    expiresAt = null,
                    tenantPermissions = TenantPermissionCatalog.ADMINISTRATOR_PERMISSIONS,
                ),
                MockMembership(
                    userId = "usr_pending",
                    companyId = companyId,
                    fullName = "Дмитрий Новиков",
                    position = "Оператор смены",
                    manualState = MembershipManualState.ACTIVE,
                    expiresAt = "2026-12-31",
                    tenantPermissions = TenantPermissionCatalog.OPERATOR_PERMISSIONS,
                ),
                MockMembership(
                    userId = "usr_frozen",
                    companyId = companyId,
                    fullName = "Олег Морозов",
                    position = "Наблюдатель",
                    manualState = MembershipManualState.SUSPENDED,
                    expiresAt = "2026-11-30",
                    tenantPermissions = TenantPermissionCatalog.OBSERVER_PERMISSIONS,
                ),
            ),
        )
        supportGrants.add(
            MockSupportGrant(
                grantId = "grant_mock_${++nextGrantSeq}",
                userId = "usr_engineer",
                companyId = companyId,
                status = SupportGrantStatus.ACTIVE,
                mode = SupportMode.ENGINEERING_SUPPORT,
                supportPermissions = SupportPermission.entries.toSet(),
                ticketReference = "SUP-1042",
                allowBillingOverride = false,
                grantedByUserId = "usr_vendor",
                grantedByEmail = "root@control.studio",
                grantedAt = "2026-12-03T10:00:00Z",
                expiresAt = null,
                remainingTtlSec = null,
            ),
        )
        historyEvents.add(
            UserHistoryEventDto(
                eventId = "hist_${++nextEventSeq}",
                occurredAt = "2026-12-01T12:00:00Z",
                action = "MEMBERSHIP_CREATED",
                actorUserId = "usr_admin_1",
                actorEmail = "ivanov@amber.ru",
                companyId = companyId,
                companyName = resolvedName,
                targetUserId = "usr_pending",
                summary = "Создано членство сотрудника в компании",
                changedFields = mapOf("role" to "OPERATOR", "expires_at" to "2026-12-31"),
            ),
        )
    }

    private fun parseTenantPermissions(raw: List<String>): Set<TenantPermission> =
        raw.mapNotNull { name -> TenantPermission.entries.firstOrNull { it.name == name } }.toSet()

    private fun parseGlobalPermissions(raw: List<String>): Set<GlobalPermission> =
        raw.mapNotNull { name -> GlobalPermission.entries.firstOrNull { it.name == name } }.toSet()

    private fun parseSupportPermissions(raw: List<String>): Set<SupportPermission> =
        raw.mapNotNull { name -> SupportPermission.entries.firstOrNull { it.name == name } }.toSet()

    private fun notFound(
        code: String,
        message: String,
    ): NetworkResult.Failure = error(404, code, message)

    private fun error(
        statusCode: Int,
        code: String,
        message: String,
    ): NetworkResult.Failure =
        NetworkResult.Failure(
            NetworkError.Http(
                statusCode = statusCode,
                message = message,
                errorBody = """{"error":"$code","message":"$message"}""",
            ),
        )
}
