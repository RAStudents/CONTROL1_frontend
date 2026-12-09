package studio.acmenra.control.feature.companies.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.companies.data.datasource.CompaniesRemoteDataSource
import studio.acmenra.control.feature.companies.data.datasource.DashboardFetchResult
import studio.acmenra.control.feature.companies.data.mapper.CompaniesDtoMapper
import studio.acmenra.control.feature.companies.data.model.VendorCompanyCardDto
import studio.acmenra.control.feature.companies.domain.model.CompaniesDashboardSnapshot
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationError
import studio.acmenra.control.feature.companies.domain.model.CompaniesOperationResult
import studio.acmenra.control.feature.companies.domain.model.CompanyDashboardItem
import studio.acmenra.control.feature.companies.domain.model.CreateCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.FreezeCompanyRequest
import studio.acmenra.control.feature.companies.domain.model.UpdateCompanyRequest
import studio.acmenra.control.feature.companies.domain.repository.CompaniesRepository

class CompaniesRepositoryImpl(
    private val remoteDataSource: CompaniesRemoteDataSource,
    private val mapper: CompaniesDtoMapper = CompaniesDtoMapper(),
    private val sessionRevisionProvider: () -> Long = { 0L },
) : CompaniesRepository {
    private data class CachedSnapshot(
        val sessionRevision: Long,
        val snapshot: CompaniesDashboardSnapshot,
        val etag: String?,
    )

    private val cacheMutex = Mutex()
    private var cachedSnapshot: CachedSnapshot? = null

    override suspend fun getDashboard(forceRefresh: Boolean): CompaniesOperationResult<CompaniesDashboardSnapshot> {
        val sessionRevision = sessionRevisionProvider()
        val existingCache =
            cacheMutex.withLock {
                cachedSnapshot?.takeIf { it.sessionRevision == sessionRevision }
            }
        val ifNoneMatch = if (forceRefresh) null else existingCache?.etag

        return when (val result = remoteDataSource.getDashboard(ifNoneMatch = ifNoneMatch)) {
            is NetworkResult.Success -> handleDashboardSuccess(sessionRevision, existingCache, result.data)
            is NetworkResult.Failure -> handleFailure(result.error)
        }
    }

    override suspend fun createCompany(request: CreateCompanyRequest): CompaniesOperationResult<CompanyDashboardItem> =
        executeMutation {
            remoteDataSource.createCompany(mapper.toDto(request), request.idempotencyKey)
        }

    override suspend fun updateCompany(
        companyId: String,
        request: UpdateCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem> =
        executeMutation {
            remoteDataSource.updateCompany(companyId, mapper.toDto(request))
        }

    override suspend fun freezeCompany(
        companyId: String,
        request: FreezeCompanyRequest,
    ): CompaniesOperationResult<CompanyDashboardItem> =
        executeMutation {
            remoteDataSource.freezeCompany(companyId, mapper.toDto(request))
        }

    override suspend fun unfreezeCompany(companyId: String): CompaniesOperationResult<CompanyDashboardItem> =
        executeMutation {
            remoteDataSource.unfreezeCompany(companyId)
        }

    private suspend fun handleDashboardSuccess(
        sessionRevision: Long,
        existingCache: CachedSnapshot?,
        fetchResult: DashboardFetchResult,
    ): CompaniesOperationResult<CompaniesDashboardSnapshot> =
        when (fetchResult) {
            is DashboardFetchResult.Ok -> {
                val domain = mapper.toDomain(fetchResult.snapshot)
                cacheMutex.withLock {
                    cachedSnapshot =
                        CachedSnapshot(
                            sessionRevision = sessionRevision,
                            snapshot = domain,
                            etag = fetchResult.etag,
                        )
                }
                CompaniesOperationResult.Success(domain)
            }

            DashboardFetchResult.NotModified -> {
                if (existingCache != null) {
                    CompaniesOperationResult.Success(existingCache.snapshot)
                } else {
                    when (val retry = remoteDataSource.getDashboard(ifNoneMatch = null)) {
                        is NetworkResult.Success -> {
                            when (val retryData = retry.data) {
                                is DashboardFetchResult.Ok -> {
                                    val domain = mapper.toDomain(retryData.snapshot)
                                    cacheMutex.withLock {
                                        cachedSnapshot =
                                            CachedSnapshot(
                                                sessionRevision = sessionRevision,
                                                snapshot = domain,
                                                etag = retryData.etag,
                                            )
                                    }
                                    CompaniesOperationResult.Success(domain)
                                }

                                DashboardFetchResult.NotModified ->
                                    CompaniesOperationResult.Failure(
                                        CompaniesOperationError.Unknown(
                                            "Unexpected 304 Not Modified without If-None-Match",
                                        ),
                                    )
                            }
                        }

                        is NetworkResult.Failure -> handleFailure(retry.error)
                    }
                }
            }
        }

    private suspend fun executeMutation(
        block: suspend () -> NetworkResult<VendorCompanyCardDto>,
    ): CompaniesOperationResult<CompanyDashboardItem> =
        when (val result = block()) {
            is NetworkResult.Success -> {
                invalidateEtag()
                CompaniesOperationResult.Success(mapper.toDomain(result.data))
            }

            is NetworkResult.Failure -> handleFailure(result.error)
        }

    private suspend fun invalidateEtag() {
        cacheMutex.withLock {
            cachedSnapshot = cachedSnapshot?.copy(etag = null)
        }
    }

    private suspend fun handleFailure(error: NetworkError): CompaniesOperationResult.Failure {
        val domainError = mapper.toOperationError(error)
        if (domainError is CompaniesOperationError.PermissionDenied) {
            cacheMutex.withLock {
                cachedSnapshot = null
            }
        }
        return CompaniesOperationResult.Failure(domainError)
    }
}
