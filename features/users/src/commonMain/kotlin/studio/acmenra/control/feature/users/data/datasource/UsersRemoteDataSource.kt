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
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery

interface UsersRemoteDataSource {
    suspend fun getCompanyUsers(companyId: String): NetworkResult<CompanyUsersResponseDto>

    suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberMutationResponseDto>

    suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<CompanyMemberDto>

    suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<CompanyMemberDto>

    suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto>

    suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberDto>

    suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit>

    suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPageResponseDto>

    suspend fun getVendorCompanies(
        search: String = "",
        limit: Int = 100,
    ): NetworkResult<VendorCompaniesResponseDto>

    suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPageResponseDto>

    suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccountDto>

    suspend fun createGlobalUser(
        request: CreateGlobalUserRequestDto,
        idempotencyKey: String,
    ): NetworkResult<UserAccountDto>

    suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequestDto,
    ): NetworkResult<UserAccountDto>

    suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit>

    suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequestDto,
    ): NetworkResult<UserAccountDto>

    suspend fun unfreezeGlobalUser(userId: String): NetworkResult<UserAccountDto>

    suspend fun getGlobalUserHistory(
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPageResponseDto>

    suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto>

    suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateCompanyMemberRequestDto,
    ): NetworkResult<GlobalMembershipDto>

    suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalMembershipDto>

    suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto>

    suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipDto>

    suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit>

    suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequestDto,
        idempotencyKey: String,
    ): NetworkResult<GlobalSupportGrantDto>

    suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequestDto,
    ): NetworkResult<GlobalSupportGrantDto>

    suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit>
}
