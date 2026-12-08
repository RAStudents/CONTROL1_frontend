package studio.acmenra.control.feature.users.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.core.network.model.map
import studio.acmenra.control.feature.users.data.datasource.UsersRemoteDataSource
import studio.acmenra.control.feature.users.data.mapper.UsersDtoMapper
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

class UsersRepositoryImpl(
    private val remoteDataSource: UsersRemoteDataSource,
    private val mapper: UsersDtoMapper = UsersDtoMapper(),
    private val sessionRevisionProvider: () -> Long = { 0L },
) : UsersRepository {
    private data class CacheKey(
        val sessionRevision: Long,
        val companyId: String,
    )

    private val cacheMutex = Mutex()
    private val companyUsersCache = mutableMapOf<CacheKey, CompanyUsersSnapshot>()

    override suspend fun getCompanyUsers(
        companyId: String,
        forceRefresh: Boolean,
    ): NetworkResult<CompanyUsersSnapshot> {
        val revision = sessionRevisionProvider()
        val key = CacheKey(sessionRevision = revision, companyId = companyId)
        if (!forceRefresh) {
            val cached = cacheMutex.withLock { companyUsersCache[key] }
            if (cached != null) {
                return NetworkResult.Success(cached)
            }
        }

        val remoteResult = remoteDataSource.getCompanyUsers(companyId).map(mapper::toDomain)
        when (remoteResult) {
            is NetworkResult.Success -> {
                cacheMutex.withLock {
                    companyUsersCache.keys.removeAll { it.sessionRevision != revision }
                    companyUsersCache[key] = remoteResult.data
                }
            }

            is NetworkResult.Failure -> {
                val error = remoteResult.error
                if (error is NetworkError.Http && error.statusCode == 403) {
                    cacheMutex.withLock { companyUsersCache.remove(key) }
                }
            }
        }
        return remoteResult
    }

    override suspend fun createCompanyMember(
        companyId: String,
        request: CreateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberMutationResult> =
        executeCompanyMutation(companyId) {
            remoteDataSource
                .createCompanyMember(companyId, mapper.toDto(request), request.idempotencyKey)
                .map(mapper::toDomain)
        }

    override suspend fun updateCompanyMember(
        companyId: String,
        userId: String,
        request: UpdateCompanyMemberRequest,
    ): NetworkResult<CompanyMemberItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.updateCompanyMember(companyId, userId, mapper.toDto(request)).map(mapper::toDomain)
        }

    override suspend fun transferCompanyMembership(
        companyId: String,
        userId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<CompanyMemberItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource
                .transferCompanyMembership(companyId, userId, mapper.toDto(request), request.idempotencyKey)
                .map(mapper::toDomain)
        }

    override suspend fun suspendCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.suspendCompanyMember(companyId, userId).map(mapper::toDomain)
        }

    override suspend fun resumeCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<CompanyMemberItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.resumeCompanyMember(companyId, userId).map(mapper::toDomain)
        }

    override suspend fun deleteCompanyMember(
        companyId: String,
        userId: String,
    ): NetworkResult<Unit> =
        executeCompanyMutation(companyId) {
            remoteDataSource.deleteCompanyMember(companyId, userId)
        }

    override suspend fun getCompanyMemberHistory(
        companyId: String,
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPage> =
        remoteDataSource.getCompanyMemberHistory(companyId, userId, cursor, limit).map(mapper::toDomain)

    override suspend fun getVendorCompanies(
        search: String,
        limit: Int,
    ): NetworkResult<List<CompanyPickerItem>> =
        remoteDataSource.getVendorCompanies(search, limit).map { response ->
            response.items.map(mapper::toPickerItem)
        }

    override suspend fun getGlobalUsers(query: GlobalUsersQuery): NetworkResult<GlobalUsersPage> =
        remoteDataSource.getGlobalUsers(query).map(mapper::toDomain)

    override suspend fun getGlobalUserDetail(userId: String): NetworkResult<UserAccount> =
        remoteDataSource.getGlobalUserDetail(userId).map(mapper::toDomain)

    override suspend fun createGlobalUser(request: CreateGlobalUserRequest): NetworkResult<UserAccount> =
        remoteDataSource
            .createGlobalUser(mapper.toDto(request), request.idempotencyKey)
            .map(mapper::toDomain)
            .also { result ->
                if (result is NetworkResult.Success) {
                    request.initialMembership?.companyId?.let { invalidateCompanyCache(it) }
                }
            }

    override suspend fun updateGlobalUser(
        userId: String,
        request: UpdateGlobalUserRequest,
    ): NetworkResult<UserAccount> =
        remoteDataSource
            .updateGlobalUser(userId, mapper.toDto(request))
            .map(mapper::toDomain)
            .also { result ->
                if (result is NetworkResult.Success) clearCache()
            }

    override suspend fun resendCredentials(
        userId: String,
        idempotencyKey: String,
    ): NetworkResult<Unit> = remoteDataSource.resendCredentials(userId, idempotencyKey)

    override suspend fun freezeGlobalUser(
        userId: String,
        request: FreezeAccountRequest,
    ): NetworkResult<UserAccount> =
        remoteDataSource
            .freezeGlobalUser(userId, mapper.toDto(request))
            .map(mapper::toDomain)
            .also { result ->
                if (result is NetworkResult.Success) clearCache()
            }

    override suspend fun unfreezeGlobalUser(userId: String): NetworkResult<UserAccount> =
        remoteDataSource
            .unfreezeGlobalUser(userId)
            .map(mapper::toDomain)
            .also { result ->
                if (result is NetworkResult.Success) clearCache()
            }

    override suspend fun getGlobalUserHistory(
        userId: String,
        cursor: String?,
        limit: Int,
    ): NetworkResult<UserHistoryPage> =
        remoteDataSource.getGlobalUserHistory(userId, cursor, limit).map(mapper::toDomain)

    override suspend fun createGlobalMembership(
        userId: String,
        request: CreateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> =
        executeCompanyMutation(request.companyId) {
            remoteDataSource
                .createGlobalMembership(userId, mapper.toDto(request), request.idempotencyKey)
                .map(mapper::toDomain)
        }

    override suspend fun updateGlobalMembership(
        userId: String,
        companyId: String,
        request: UpdateGlobalMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.updateGlobalMembership(userId, companyId, mapper.toDto(request)).map(mapper::toDomain)
        }

    override suspend fun transferGlobalMembership(
        userId: String,
        companyId: String,
        request: TransferMembershipRequest,
    ): NetworkResult<GlobalMembershipItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource
                .transferGlobalMembership(userId, companyId, mapper.toDto(request), request.idempotencyKey)
                .map(mapper::toDomain)
        }

    override suspend fun suspendGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.suspendGlobalMembership(userId, companyId).map(mapper::toDomain)
        }

    override suspend fun resumeGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<GlobalMembershipItem> =
        executeCompanyMutation(companyId) {
            remoteDataSource.resumeGlobalMembership(userId, companyId).map(mapper::toDomain)
        }

    override suspend fun deleteGlobalMembership(
        userId: String,
        companyId: String,
    ): NetworkResult<Unit> =
        executeCompanyMutation(companyId) {
            remoteDataSource.deleteGlobalMembership(userId, companyId)
        }

    override suspend fun createSupportGrant(
        userId: String,
        request: CreateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem> =
        executeCompanyMutation(request.companyId) {
            remoteDataSource
                .createSupportGrant(userId, mapper.toDto(request), request.idempotencyKey)
                .map(mapper::toDomain)
        }

    override suspend fun updateSupportGrant(
        userId: String,
        grantId: String,
        request: UpdateSupportGrantRequest,
    ): NetworkResult<GlobalSupportGrantItem> =
        remoteDataSource
            .updateSupportGrant(userId, grantId, mapper.toDto(request))
            .map(mapper::toDomain)
            .also { result ->
                if (result is NetworkResult.Success) {
                    invalidateCompanyCache(result.data.companyId)
                }
            }

    override suspend fun revokeSupportGrant(
        userId: String,
        grantId: String,
    ): NetworkResult<Unit> =
        remoteDataSource.revokeSupportGrant(userId, grantId).also { result ->
            if (result is NetworkResult.Success) {
                clearCache()
            }
        }

    override suspend fun invalidateCompanyCache(companyId: String) {
        cacheMutex.withLock {
            companyUsersCache.keys.removeAll { it.companyId == companyId }
        }
    }

    override suspend fun clearCache() {
        cacheMutex.withLock {
            companyUsersCache.clear()
        }
    }

    private suspend fun <T> executeCompanyMutation(
        companyId: String,
        call: suspend () -> NetworkResult<T>,
    ): NetworkResult<T> {
        val result = call()
        if (result is NetworkResult.Success) {
            invalidateCompanyCache(companyId)
        }
        return result
    }
}
