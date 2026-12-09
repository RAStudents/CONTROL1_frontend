package studio.acmenra.control.feature.users.data.mapper

import studio.acmenra.control.core.access.data.mapper.AccessMapper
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
import studio.acmenra.control.feature.users.data.model.InitialMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.UserAccountDto
import studio.acmenra.control.feature.users.data.model.UserHistoryEventDto
import studio.acmenra.control.feature.users.data.model.UserHistoryPageResponseDto
import studio.acmenra.control.feature.users.data.model.VendorCompanyPickerDto
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyMemberMutationResult
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.CompanySupportGrantItem
import studio.acmenra.control.feature.users.domain.model.CompanyUsersSnapshot
import studio.acmenra.control.feature.users.domain.model.CreateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.CreateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.FreezeAccountRequest
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUserSummary
import studio.acmenra.control.feature.users.domain.model.GlobalUsersPage
import studio.acmenra.control.feature.users.domain.model.MembershipDateCodec
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.UpdateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.UserAccount
import studio.acmenra.control.feature.users.domain.model.UserEmailNormalizer
import studio.acmenra.control.feature.users.domain.model.UserHistoryEvent
import studio.acmenra.control.feature.users.domain.model.UserHistoryPage
import studio.acmenra.control.feature.users.domain.model.resolveDerivedMembershipState
import kotlin.time.Instant

class UsersDtoMapper(
    private val accessMapper: AccessMapper = AccessMapper(),
) {
    fun toDomain(dto: CompanyUsersResponseDto): CompanyUsersSnapshot =
        CompanyUsersSnapshot(
            companyId = dto.companyId,
            businessTimezone = dto.businessTimezone,
            members = dto.members.map(::toDomain),
            activeSupportGrants = dto.activeSupportGrants.map(::toDomain),
            activeEmployeesCount = dto.activeEmployeesCount,
            maxEmployees = dto.maxEmployees,
        )

    fun toDomain(dto: CompanyMemberDto): CompanyMemberItem =
        CompanyMemberItem(
            userId = dto.userId,
            email = dto.email,
            fullName = dto.fullName,
            position = dto.position,
            accountStatus = dto.accountStatus,
            lastLoginAt = parseInstantSafely(dto.lastLoginAt),
            manualState = dto.manualState,
            effectiveState =
                resolveDerivedMembershipState(
                    manualState = dto.manualState,
                    serverEffectiveState = dto.effectiveState,
                    isExpired = dto.isExpired,
                ),
            expiresAt = MembershipDateCodec.parseOrNull(dto.expiresAt),
            tenantPermissions = dto.tenantPermissions,
            activeOrigins = dto.activeOrigins,
            permissionSources = dto.permissionSources,
        )

    fun toDomain(dto: CompanyMemberMutationResponseDto): CompanyMemberMutationResult =
        CompanyMemberMutationResult(
            member = toDomain(dto.member),
            outcome = dto.outcome,
        )

    fun toDomain(dto: CompanySupportGrantDto): CompanySupportGrantItem =
        CompanySupportGrantItem(
            grantId = dto.grantId,
            userId = dto.userId,
            email = dto.email,
            mode = dto.mode,
            supportPermissions = dto.supportPermissions,
            ticketReference = dto.ticketReference,
            allowBillingOverride = dto.allowBillingOverride,
            grantedByUserId = dto.grantedByUserId,
            grantedByEmail = dto.grantedByEmail,
            grantedAt = parseInstantSafely(dto.grantedAt),
            expiresAt = parseInstantSafely(dto.expiresAt),
            remainingTtlSec = if (dto.expiresAt == null && dto.remainingTtlSec == null) null else dto.remainingTtlSec,
        )

    fun toDomain(dto: GlobalMembershipDto): GlobalMembershipItem =
        GlobalMembershipItem(
            companyId = dto.companyId,
            companyName = dto.companyName,
            companyStatus = dto.companyStatus,
            fullName = dto.fullName,
            position = dto.position,
            manualState = dto.manualState,
            effectiveState =
                resolveDerivedMembershipState(
                    manualState = dto.manualState,
                    serverEffectiveState = dto.effectiveState,
                    isExpired = dto.isExpired,
                ),
            expiresAt = MembershipDateCodec.parseOrNull(dto.expiresAt),
            businessTimezone = dto.businessTimezone,
            tenantPermissions = dto.tenantPermissions,
            activeEmployeesCount = dto.activeEmployeesCount,
            maxEmployees = dto.maxEmployees,
        )

    fun toDomain(dto: GlobalSupportGrantDto): GlobalSupportGrantItem =
        GlobalSupportGrantItem(
            grantId = dto.grantId,
            companyId = dto.companyId,
            companyName = dto.companyName,
            status = dto.status,
            mode = dto.mode,
            supportPermissions = dto.supportPermissions,
            ticketReference = dto.ticketReference,
            allowBillingOverride = dto.allowBillingOverride,
            grantedByUserId = dto.grantedByUserId,
            grantedAt = parseInstantSafely(dto.grantedAt),
            expiresAt = parseInstantSafely(dto.expiresAt),
            remainingTtlSec = if (dto.expiresAt == null && dto.remainingTtlSec == null) null else dto.remainingTtlSec,
        )

    fun toDomain(dto: UserAccountDto): UserAccount =
        UserAccount(
            userId = dto.userId,
            email = dto.email,
            accountStatus = dto.accountStatus,
            adminNote = dto.adminNote,
            globalPermissions = dto.globalPermissions,
            createdAt = parseInstantSafely(dto.createdAt),
            lastLoginAt = parseInstantSafely(dto.lastLoginAt),
            restriction = dto.restriction?.let(accessMapper::mapRestriction),
            memberships = dto.memberships.map(::toDomain),
            supportGrants = dto.supportGrants.map(::toDomain),
        )

    fun toDomain(dto: GlobalUserSummaryDto): GlobalUserSummary =
        GlobalUserSummary(
            userId = dto.userId,
            email = dto.email,
            accountStatus = dto.accountStatus,
            lastLoginAt = parseInstantSafely(dto.lastLoginAt),
            globalPermissions = dto.globalPermissions,
            adminNote = dto.adminNote,
            createdAt = parseInstantSafely(dto.createdAt),
            membershipCount = dto.membershipCount,
            companyNamesSummary = dto.companyNamesSummary,
            hasActiveSupportGrant = dto.hasActiveSupportGrant,
        )

    fun toDomain(dto: GlobalUsersPageResponseDto): GlobalUsersPage =
        GlobalUsersPage(
            items = dto.items.map(::toDomain),
            nextCursor = dto.nextCursor,
            hasMore = dto.hasMore,
        )

    fun toPickerItem(dto: VendorCompanyPickerDto): CompanyPickerItem =
        CompanyPickerItem(
            id = dto.id,
            name = dto.name,
            status = dto.status,
            activeEmployeesCount = dto.activeEmployeesCount,
            maxEmployees = dto.maxEmployees,
            businessTimezone = dto.businessTimezone,
        )

    fun toDomain(dto: UserHistoryEventDto): UserHistoryEvent =
        UserHistoryEvent(
            eventId = dto.eventId,
            occurredAt = parseInstantSafely(dto.occurredAt),
            action = dto.action,
            actorUserId = dto.actorUserId,
            actorEmail = dto.actorEmail,
            companyId = dto.companyId,
            companyName = dto.companyName,
            targetUserId = dto.targetUserId,
            summary = dto.summary,
            changedFields = dto.changedFields,
        )

    fun toDomain(dto: UserHistoryPageResponseDto): UserHistoryPage =
        UserHistoryPage(
            items = dto.items.map(::toDomain),
            nextCursor = dto.nextCursor,
            hasMore = dto.hasMore,
        )

    fun toDto(request: CreateCompanyMemberRequest): CreateCompanyMemberRequestDto =
        CreateCompanyMemberRequestDto(
            email = UserEmailNormalizer.normalize(request.email),
            fullName = request.fullName.trim(),
            position = request.position?.trim()?.takeIf { it.isNotEmpty() },
            expiresAt = request.expiresAt?.let(MembershipDateCodec::format),
            tenantPermissions = request.tenantPermissions.map { it.name }.sorted(),
        )

    fun toDto(request: UpdateCompanyMemberRequest): UpdateCompanyMemberRequestDto =
        UpdateCompanyMemberRequestDto(
            fullName = request.fullName?.trim(),
            position = request.position?.trim(),
            expiresAt = request.expiresAt?.let(MembershipDateCodec::format),
            clearExpiresAt = if (request.clearExpiresAt) true else null,
            tenantPermissions = request.tenantPermissions?.map { it.name }?.sorted(),
        )

    fun toDto(request: TransferMembershipRequest): TransferMembershipRequestDto =
        TransferMembershipRequestDto(
            targetEmail = UserEmailNormalizer.normalize(request.targetEmail),
        )

    fun toDto(request: CreateGlobalUserRequest): CreateGlobalUserRequestDto =
        CreateGlobalUserRequestDto(
            email = UserEmailNormalizer.normalize(request.email),
            adminNote = request.adminNote?.trim()?.takeIf { it.isNotEmpty() },
            globalPermissions = request.globalPermissions.map { it.name }.sorted(),
            initialMembership =
                request.initialMembership?.let { init ->
                    InitialMembershipRequestDto(
                        companyId = init.companyId,
                        fullName = init.fullName.trim(),
                        position = init.position?.trim()?.takeIf { it.isNotEmpty() },
                        expiresAt = init.expiresAt?.let(MembershipDateCodec::format),
                        tenantPermissions = init.tenantPermissions.map { it.name }.sorted(),
                    )
                },
        )

    fun toDto(request: UpdateGlobalUserRequest): UpdateGlobalUserRequestDto =
        UpdateGlobalUserRequestDto(
            adminNote = request.adminNote?.trim(),
            globalPermissions = request.globalPermissions?.map { it.name }?.sorted(),
        )

    fun toDto(request: FreezeAccountRequest): FreezeAccountRequestDto =
        FreezeAccountRequestDto(
            type = request.type,
            reason = request.reason.trim(),
            untilAt = request.untilAt?.toString(),
            supportContact = request.supportContact?.trim()?.takeIf { it.isNotEmpty() },
        )

    fun toDto(request: CreateGlobalMembershipRequest): CreateGlobalMembershipRequestDto =
        CreateGlobalMembershipRequestDto(
            companyId = request.companyId,
            fullName = request.fullName.trim(),
            position = request.position?.trim()?.takeIf { it.isNotEmpty() },
            expiresAt = request.expiresAt?.let(MembershipDateCodec::format),
            tenantPermissions = request.tenantPermissions.map { it.name }.sorted(),
        )

    fun toDto(request: UpdateGlobalMembershipRequest): UpdateCompanyMemberRequestDto =
        UpdateCompanyMemberRequestDto(
            fullName = request.fullName?.trim(),
            position = request.position?.trim(),
            expiresAt = request.expiresAt?.let(MembershipDateCodec::format),
            clearExpiresAt = if (request.clearExpiresAt) true else null,
            tenantPermissions = request.tenantPermissions?.map { it.name }?.sorted(),
        )

    fun toDto(request: CreateSupportGrantRequest): CreateSupportGrantRequestDto =
        CreateSupportGrantRequestDto(
            companyId = request.companyId,
            mode = request.mode,
            supportPermissions = request.supportPermissions.map { it.name }.sorted(),
            ticketReference = request.ticketReference?.trim()?.takeIf { it.isNotEmpty() },
            allowBillingOverride = request.allowBillingOverride,
            expiresAt = request.expiresAt?.toString(),
        )

    fun toDto(request: UpdateSupportGrantRequest): UpdateSupportGrantRequestDto =
        UpdateSupportGrantRequestDto(
            mode = request.mode,
            supportPermissions = request.supportPermissions?.map { it.name }?.sorted(),
            ticketReference = request.ticketReference?.trim(),
            allowBillingOverride = request.allowBillingOverride,
            expiresAt = request.expiresAt?.toString(),
            clearExpiresAt = if (request.clearExpiresAt) true else null,
        )

    private fun parseInstantSafely(raw: String?): Instant? =
        if (raw.isNullOrBlank()) null else runCatching { Instant.parse(raw) }.getOrNull()
}
