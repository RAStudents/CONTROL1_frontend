package studio.acmenra.control.feature.users.domain.usecase.impl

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
import studio.acmenra.control.feature.users.domain.repository.UsersRepository
import studio.acmenra.control.feature.users.domain.usecase.ClearUsersCacheUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.CreateSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.DeleteGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.FreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyMemberHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetCompanyUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserDetailUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUserHistoryUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetGlobalUsersUseCase
import studio.acmenra.control.feature.users.domain.usecase.GetVendorCompaniesUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResendCredentialsUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.ResumeGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.RevokeSupportGrantUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.SuspendGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferCompanyMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.TransferGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UnfreezeGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateCompanyMemberUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalMembershipUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateGlobalUserUseCase
import studio.acmenra.control.feature.users.domain.usecase.UpdateSupportGrantUseCase

class GetCompanyUsersUseCaseImpl(
    private val repository: UsersRepository,
) : GetCompanyUsersUseCase {
    override suspend fun invoke(
        companyId: String,
        forceRefresh: Boolean,
    ): NetworkResult<CompanyUsersSnapshot> = repository.getCompanyUsers(companyId, forceRefresh)
}

class CreateCompanyMemberUseCaseImpl(
    private val repository: UsersRepository,
) : CreateCompanyMemberUseCase {
    override suspend fun invoke(
        companyId: String,
        request: CreateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberMutationResult> = repository.createCompanyMember(companyId, request)
}

class UpdateCompanyMemberUseCaseImpl(
    private val repository: UsersRepository,
) : UpdateCompanyMemberUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberItem> = repository.updateCompanyMember(companyId, userId, request)
}

class TransferCompanyMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : TransferCompanyMembershipUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<CompanyMemberItem> = repository.transferCompanyMembership(companyId, userId, request)
}

class SuspendCompanyMemberUseCaseImpl(
    private val repository: UsersRepository,
) : SuspendCompanyMemberUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem> = repository.suspendCompanyMember(companyId, userId)
}

class ResumeCompanyMemberUseCaseImpl(
    private val repository: UsersRepository,
) : ResumeCompanyMemberUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem> = repository.resumeCompanyMember(companyId, userId)
}

class DeleteCompanyMemberUseCaseImpl(
    private val repository: UsersRepository,
) : DeleteCompanyMemberUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit> = repository.deleteCompanyMember(companyId, userId)
}

class GetCompanyMemberHistoryUseCaseImpl(
    private val repository: UsersRepository,
) : GetCompanyMemberHistoryUseCase {
    override suspend fun invoke(
        companyId: String,
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPage> = repository.getCompanyMemberHistory(companyId, userId, cursor, limit)
}

class GetVendorCompaniesUseCaseImpl(
    private val repository: UsersRepository,
) : GetVendorCompaniesUseCase {
    override suspend fun invoke(
        search: String,
        limit: Int,
    ): NetworkResult<List<CompanyPickerItem>> = repository.getVendorCompanies(search, limit)
}

class GetGlobalUsersUseCaseImpl(
    private val repository: UsersRepository,
) : GetGlobalUsersUseCase {
    override suspend fun invoke(query: GlobalUsersQuery): NetworkResult<GlobalUsersPage> =
        repository.getGlobalUsers(query)
}

class GetGlobalUserDetailUseCaseImpl(
    private val repository: UsersRepository,
) : GetGlobalUserDetailUseCase {
    override suspend fun invoke(userId: String): NetworkResult<UserAccount> = repository.getGlobalUserDetail(userId)
}

class CreateGlobalUserUseCaseImpl(
    private val repository: UsersRepository,
) : CreateGlobalUserUseCase {
    override suspend fun invoke(request: CreateGlobalUserRequest): NetworkResult<UserAccount> =
        repository.createGlobalUser(request)
}

class UpdateGlobalUserUseCaseImpl(
    private val repository: UsersRepository,
) : UpdateGlobalUserUseCase {
    override suspend fun invoke(
        userId: String,
        request: UpdateGlobalUserRequest,
    ): NetworkResult<UserAccount> = repository.updateGlobalUser(userId, request)
}

class ResendCredentialsUseCaseImpl(
    private val repository: UsersRepository,
) : ResendCredentialsUseCase {
    override suspend fun invoke(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit> = repository.resendCredentials(userId, idempotencyKey)
}

class FreezeGlobalUserUseCaseImpl(
    private val repository: UsersRepository,
) : FreezeGlobalUserUseCase {
    override suspend fun invoke(
        userId: String,
        request: FreezeAccountRequest,
    ): NetworkResult<UserAccount> = repository.freezeGlobalUser(userId, request)
}

class UnfreezeGlobalUserUseCaseImpl(
    private val repository: UsersRepository,
) : UnfreezeGlobalUserUseCase {
    override suspend fun invoke(userId: String): NetworkResult<UserAccount> = repository.unfreezeGlobalUser(userId)
}

class GetGlobalUserHistoryUseCaseImpl(
    private val repository: UsersRepository,
) : GetGlobalUserHistoryUseCase {
    override suspend fun invoke(
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPage> = repository.getGlobalUserHistory(userId, cursor, limit)
}

class CreateGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : CreateGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        request: CreateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> = repository.createGlobalMembership(userId, request)
}

class UpdateGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : UpdateGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        companyId: String,
        request: UpdateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> = repository.updateGlobalMembership(userId, companyId, request)
}

class TransferGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : TransferGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        companyId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> = repository.transferGlobalMembership(userId, companyId, request)
}

class SuspendGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : SuspendGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem> = repository.suspendGlobalMembership(userId, companyId)
}

class ResumeGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : ResumeGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem> = repository.resumeGlobalMembership(userId, companyId)
}

class DeleteGlobalMembershipUseCaseImpl(
    private val repository: UsersRepository,
) : DeleteGlobalMembershipUseCase {
    override suspend fun invoke(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit> = repository.deleteGlobalMembership(userId, companyId)
}

class CreateSupportGrantUseCaseImpl(
    private val repository: UsersRepository,
) : CreateSupportGrantUseCase {
    override suspend fun invoke(
        userId: String,
        request: CreateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem> = repository.createSupportGrant(userId, request)
}

class UpdateSupportGrantUseCaseImpl(
    private val repository: UsersRepository,
) : UpdateSupportGrantUseCase {
    override suspend fun invoke(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem> = repository.updateSupportGrant(userId, grantId, request)
}

class RevokeSupportGrantUseCaseImpl(
    private val repository: UsersRepository,
) : RevokeSupportGrantUseCase {
    override suspend fun invoke(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit> = repository.revokeSupportGrant(userId, grantId)
}

class ClearUsersCacheUseCaseImpl(
    private val repository: UsersRepository,
) : ClearUsersCacheUseCase {
    override suspend fun invoke() = repository.clearCache()
}
