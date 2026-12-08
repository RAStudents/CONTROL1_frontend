package studio.acmenra.control.feature.users.domain.usecase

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

interface GetCompanyUsersUseCase {
    suspend operator fun invoke(
        companyId: String,
        forceRefresh: Boolean = false,
    ): NetworkResult<CompanyUsersSnapshot>
}

interface CreateCompanyMemberUseCase {
    suspend operator fun invoke(
        companyId: String,
        request: CreateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberMutationResult>
}

interface UpdateCompanyMemberUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberItem>
}

interface TransferCompanyMembershipUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<CompanyMemberItem>
}

interface SuspendCompanyMemberUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem>
}

interface ResumeCompanyMemberUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem>
}

interface DeleteCompanyMemberUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit>
}

interface GetCompanyMemberHistoryUseCase {
    suspend operator fun invoke(
        companyId: String,
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPage>
}

interface GetVendorCompaniesUseCase {
    suspend operator fun invoke(
        search: String = "",
        limit: Int = 100,
    ): NetworkResult<List<CompanyPickerItem>>
}

interface GetGlobalUsersUseCase {
    suspend operator fun invoke(query: GlobalUsersQuery): NetworkResult<GlobalUsersPage>
}

interface GetGlobalUserDetailUseCase {
    suspend operator fun invoke(userId: String): NetworkResult<UserAccount>
}

interface CreateGlobalUserUseCase {
    suspend operator fun invoke(request: CreateGlobalUserRequest): NetworkResult<UserAccount>
}

interface UpdateGlobalUserUseCase {
    suspend operator fun invoke(
        userId: String,
        request: UpdateGlobalUserRequest,
    ): NetworkResult<UserAccount>
}

interface ResendCredentialsUseCase {
    suspend operator fun invoke(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit>
}

interface FreezeGlobalUserUseCase {
    suspend operator fun invoke(
        userId: String,
        request: FreezeAccountRequest,
    ): NetworkResult<UserAccount>
}

interface UnfreezeGlobalUserUseCase {
    suspend operator fun invoke(userId: String): NetworkResult<UserAccount>
}

interface GetGlobalUserHistoryUseCase {
    suspend operator fun invoke(
        userId: String,
        cursor: String? = null,
        limit: Int = 50,
    ): NetworkResult<UserHistoryPage>
}

interface CreateGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        request: CreateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>
}

interface UpdateGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        companyId: String,
        request: UpdateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>
}

interface TransferGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        companyId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<GlobalMembershipItem>
}

interface SuspendGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem>
}

interface ResumeGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem>
}

interface DeleteGlobalMembershipUseCase {
    suspend operator fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit>
}

interface CreateSupportGrantUseCase {
    suspend operator fun invoke(
        userId: String,
        request: CreateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem>
}

interface UpdateSupportGrantUseCase {
    suspend operator fun invoke(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem>
}

interface RevokeSupportGrantUseCase {
    suspend operator fun invoke(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit>
}

interface ClearUsersCacheUseCase {
    suspend operator fun invoke()
}
