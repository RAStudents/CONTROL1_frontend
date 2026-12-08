package studio.acmenra.control.feature.users.domain.repository

import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.users.domain.model.CompanyMemberItem
import studio.acmenra.control.feature.users.domain.model.CompanyMemberMutationResult
import studio.acmenra.control.feature.users.domain.model.CompanyPickerItem
import studio.acmenra.control.feature.users.domain.model.CompanyUsersSnapshot
import studio.acmenra.control.feature.users.domain.model.CreateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.CreateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.CreateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.FreezeAccountRequest
import studio.acmenra.control.feature.users.domain.model.GlobalMembershipItem
import studio.acmenra.control.feature.users.domain.model.GlobalSupportGrantItem
import studio.acmenra.control.feature.users.domain.model.GlobalUsersPage
import studio.acmenra.control.feature.users.domain.model.GlobalUsersQuery
import studio.acmenra.control.feature.users.domain.model.TransferMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateCompanyMemberRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalMembershipRequest
import studio.acmenra.control.feature.users.domain.model.UpdateGlobalUserRequest
import studio.acmenra.control.feature.users.domain.model.UpdateSupportGrantRequest
import studio.acmenra.control.feature.users.domain.model.UserAccount
import studio.acmenra.control.feature.users.domain.model.UserHistoryPage

interface UsersRepository {
    suspend fun getCompanyUsers(
        companyId: String,
        forceRefresh: Boolean = false,
    ): NetworkResult<CompanyUsersSnapshot>

    suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberMutationResult>

    suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberItem>

    suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<CompanyMemberItem>

    suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem>

    suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem>

    suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit>

    suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPage>

    suspend fun getVendorCompanies(
        search: String = "",
        limit: Int = 100,
    ): NetworkResult<List<CompanyPickerItem>>

    suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPage>

    suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccount>

    suspend fun createGlobalUser(request: CreateGlobalUserRequest): NetworkResult<UserAccount>

    suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequest,
    ): NetworkResult<UserAccount>

    suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit>

    suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequest,
    ): NetworkResult<UserAccount>

    suspend fun unfreezeGlobalUser(userId: String): NetworkResult<UserAccount>

    suspend fun getGlobalUserHistory(
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPage>

    suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>

    suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>

    suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>

    suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem>

    suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem>

    suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit>

    suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem>

    suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem>

    suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit>

    suspend fun invalidateCompanyCache(companyId: String)

    suspend fun clearCache()
}
