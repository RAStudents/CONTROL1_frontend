package studio.acmenra.control.feature.users.data.datasource

import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.data.model.CompanyMemberDto
import studio.acmenra.control.feature.users.data.model.CompanyMemberMutationResponseDto
import studio.acmenra.control.feature.users.data.model.CompanyUsersResponseDto
import studio.acmenra.control.feature.users.data.model.CreateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.CreateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.CreateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.FreezeAccountRequestDto
import studio.acmenra.control.feature.users.data.model.GlobalMembershipDto
import studio.acmenra.control.feature.users.data.model.GlobalSupportGrantDto
import studio.acmenra.control.feature.users.data.model.GlobalUsersPageResponseDto
import studio.acmenra.control.feature.users.data.model.TransferMembershipRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateCompanyMemberRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateGlobalUserRequestDto
import studio.acmenra.control.feature.users.data.model.UpdateSupportGrantRequestDto
import studio.acmenra.control.feature.users.data.model.UserAccountDto
import studio.acmenra.control.feature.users.data.model.UserHistoryPageResponseDto
import studio.acmenra.control.feature.users.data.model.VendorCompaniesResponseDto
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery

class MockUsersRemoteDataSource(
    private val dataStore: MockUsersDataStore = MockUsersDataStore(),
    private val companyNameProvider: (String) -> String? = { null },
    private val externalCompaniesProvider: () -> List<CompanyPickerItem> = { emptyList() },
    private val actorProvider: () -> MockActorContext = { MockActorContext() },
) : UsersRemoteDataSource {
    override suspend fun getCompanyUsers(companyId: String): NetworkResult<CompanyUsersResponseDto> =
        dataStore.getCompanyUsers(companyId, companyNameProvider(companyId))

    override suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberMutationResponseDto> =
        dataStore.createCompanyMember(companyId, request, idempotencyKey, actorProvider())

    override suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<CompanyMemberDto> = dataStore.updateCompanyMember(companyId, userId, request, actorProvider())

    override suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberDto> =
        dataStore.transferCompanyMembership(companyId, userId, request, idempotencyKey, actorProvider())

    override suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto> = dataStore.suspendCompanyMember(companyId, userId, actorProvider())

    override suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto> = dataStore.resumeCompanyMember(companyId, userId, actorProvider())

    override suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit> = dataStore.deleteCompanyMember(companyId, userId, actorProvider())

    override suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPageResponseDto> = dataStore.getCompanyMemberHistory(companyId, userId)

    override suspend fun getVendorCompanies(
        search: String,
        limit: Int,
    ): NetworkResult<VendorCompaniesResponseDto> {
        dataStore.syncExternalCompanies(externalCompaniesProvider())
        return dataStore.getVendorCompanies(search, limit)
    }

    override suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPageResponseDto> {
        dataStore.syncExternalCompanies(externalCompaniesProvider())
        return dataStore.getGlobalUsers(query)
    }

    override suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccountDto> =
        dataStore.getGlobalUserDetail(userId)

    override suspend fun createGlobalUser(
        request: CreateGlobalUserRequestDto,
        idempotencyKey: String,
    ): NetworkResult<UserAccountDto> = dataStore.createGlobalUser(request, idempotencyKey, actorProvider())

    override suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequestDto,
    ): NetworkResult<UserAccountDto> = dataStore.updateGlobalUser(userId, request, actorProvider())

    override suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit> = dataStore.resendCredentials(userId, idempotencyKey, actorProvider())

    override suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequestDto,
    ): NetworkResult<UserAccountDto> = dataStore.freezeGlobalUser(userId, request, actorProvider())

    override suspend fun unfreezeGlobalUser(userId: String): NetworkResult<UserAccountDto> =
        dataStore.unfreezeGlobalUser(userId, actorProvider())

    override suspend fun getGlobalUserHistory(
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPageResponseDto> = dataStore.getGlobalUserHistory(userId)

    override suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto> =
        dataStore.createGlobalMembership(userId, request, idempotencyKey, actorProvider())

    override suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<GlobalMembershipDto> =
        dataStore.updateGlobalMembership(userId, companyId, request, actorProvider())

    override suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto> =
        dataStore.transferGlobalMembership(userId, companyId, request, idempotencyKey, actorProvider())

    override suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto> = dataStore.suspendGlobalMembership(userId, companyId, actorProvider())

    override suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto> = dataStore.resumeGlobalMembership(userId, companyId, actorProvider())

    override suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit> = dataStore.deleteGlobalMembership(userId, companyId, actorProvider())

    override suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalSupportGrantDto> =
        dataStore.createSupportGrant(userId, request, idempotencyKey, actorProvider())

    override suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequestDto,
    ): NetworkResult<GlobalSupportGrantDto> = dataStore.updateSupportGrant(userId, grantId, request, actorProvider())

    override suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit> = dataStore.revokeSupportGrant(userId, grantId, actorProvider())
}
