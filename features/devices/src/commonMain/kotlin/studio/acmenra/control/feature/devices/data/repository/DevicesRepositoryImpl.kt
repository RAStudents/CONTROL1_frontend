package studio.acmenra.control.feature.devices.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.devices.data.datasource.DevicesRemoteDataSource
import studio.acmenra.control.feature.devices.data.datasource.OverviewFetchResult
import studio.acmenra.control.feature.devices.data.mapper.DevicesDtoMapper
import studio.acmenra.control.feature.devices.data.model.DeviceRequestDto
import studio.acmenra.control.feature.devices.data.model.LocationRequestDto
import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationError
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository

class DevicesRepositoryImpl(
    private val remoteDataSource: DevicesRemoteDataSource,
    private val sessionRevisionProvider: () -> Long = { 0L },
) : DevicesRepository {
    private data class CacheKey(
        val sessionRevision: Long,
        val companyId: String,
    )

    private data class CachedOverviewEntry(
        val overview: DevicesOverview,
        val etag: String?,
    )

    private val cacheMutex = Mutex()
    private val cache = mutableMapOf<CacheKey, CachedOverviewEntry>()

    override suspend fun getOverview(
        companyId: String,
        forceRefresh: Boolean,
    ): DevicesOperationResult<DevicesOverview> {
        val key = CacheKey(sessionRevision = sessionRevisionProvider(), companyId = companyId)
        val cachedEntry = cacheMutex.withLock { cache[key] }
        val ifNoneMatch = if (forceRefresh) null else cachedEntry?.etag

        val firstAttempt = remoteDataSource.getOverview(companyId = companyId, ifNoneMatch = ifNoneMatch)
        return when (firstAttempt) {
            is NetworkResult.Success -> handleOverviewSuccess(key, cachedEntry, firstAttempt.data, companyId)
            is NetworkResult.Failure -> handleFailure(key, firstAttempt.error)
        }
    }

    private suspend fun handleOverviewSuccess(
        key: CacheKey,
        cachedEntry: CachedOverviewEntry?,
        fetchResult: OverviewFetchResult,
        companyId: String,
    ): DevicesOperationResult<DevicesOverview> =
        when (fetchResult) {
            is OverviewFetchResult.Ok -> {
                val domain = DevicesDtoMapper.toDomain(fetchResult.overview)
                cacheMutex.withLock {
                    cache[key] = CachedOverviewEntry(overview = domain, etag = fetchResult.etag)
                }
                DevicesOperationResult.Success(domain)
            }

            OverviewFetchResult.NotModified -> {
                if (cachedEntry != null) {
                    DevicesOperationResult.Success(cachedEntry.overview)
                } else {
                    // 304 without local cache: unconditional retry without If-None-Match
                    when (val retry = remoteDataSource.getOverview(companyId = companyId, ifNoneMatch = null)) {
                        is NetworkResult.Success -> {
                            when (val retryData = retry.data) {
                                is OverviewFetchResult.Ok -> {
                                    val domain = DevicesDtoMapper.toDomain(retryData.overview)
                                    cacheMutex.withLock {
                                        cache[key] = CachedOverviewEntry(overview = domain, etag = retryData.etag)
                                    }
                                    DevicesOperationResult.Success(domain)
                                }

                                OverviewFetchResult.NotModified -> {
                                    DevicesOperationResult.Failure(
                                        DevicesOperationError.Unknown(
                                            "Unexpected 304 Not Modified without If-None-Match",
                                        ),
                                    )
                                }
                            }
                        }

                        is NetworkResult.Failure -> handleFailure(key, retry.error)
                    }
                }
            }
        }

    override suspend fun createLocation(
        companyId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceLocation> =
        executeMutation(companyId) {
            remoteDataSource.createLocation(
                companyId = companyId,
                request = LocationRequestDto(name = name),
                idempotencyKey = idempotencyKey,
            )
        }.mapSuccess(DevicesDtoMapper::toDomain)

    override suspend fun updateLocation(
        companyId: String,
        locationId: String,
        name: String,
    ): DevicesOperationResult<DeviceLocation> =
        executeMutation(companyId) {
            remoteDataSource.updateLocation(
                companyId = companyId,
                locationId = locationId,
                request = LocationRequestDto(name = name),
            )
        }.mapSuccess(DevicesDtoMapper::toDomain)

    override suspend fun deleteLocation(
        companyId: String,
        locationId: String,
    ): DevicesOperationResult<Unit> =
        executeMutation(companyId) {
            remoteDataSource.deleteLocation(companyId = companyId, locationId = locationId)
        }

    override suspend fun createDevice(
        companyId: String,
        locationId: String,
        externalId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceItem> =
        executeMutation(companyId) {
            remoteDataSource.createDevice(
                companyId = companyId,
                request = DeviceRequestDto(locationId = locationId, externalId = externalId, name = name),
                idempotencyKey = idempotencyKey,
            )
        }.mapSuccess(DevicesDtoMapper::toDomain)

    override suspend fun updateDevice(
        companyId: String,
        deviceId: String,
        locationId: String,
        externalId: String,
        name: String,
    ): DevicesOperationResult<DeviceItem> =
        executeMutation(companyId) {
            remoteDataSource.updateDevice(
                companyId = companyId,
                deviceId = deviceId,
                request = DeviceRequestDto(locationId = locationId, externalId = externalId, name = name),
            )
        }.mapSuccess(DevicesDtoMapper::toDomain)

    override suspend fun deleteDevice(
        companyId: String,
        deviceId: String,
    ): DevicesOperationResult<Unit> =
        executeMutation(companyId) {
            remoteDataSource.deleteDevice(companyId = companyId, deviceId = deviceId)
        }

    private suspend fun <T> executeMutation(
        companyId: String,
        block: suspend () -> NetworkResult<T>,
    ): DevicesOperationResult<T> {
        val key = CacheKey(sessionRevision = sessionRevisionProvider(), companyId = companyId)
        return when (val result = block()) {
            is NetworkResult.Success -> {
                invalidateCompanyEtag(companyId)
                DevicesOperationResult.Success(result.data)
            }

            is NetworkResult.Failure -> handleFailure(key, result.error)
        }
    }

    private suspend fun invalidateCompanyEtag(companyId: String) {
        cacheMutex.withLock {
            cache.keys.filter { it.companyId == companyId }.forEach { key ->
                val existing = cache[key]
                if (existing != null) {
                    cache[key] = existing.copy(etag = null)
                }
            }
        }
    }

    private suspend fun handleFailure(
        key: CacheKey,
        error: studio.acmenra.control.core.network.model.NetworkError,
    ): DevicesOperationResult.Failure {
        val domainError = DevicesDtoMapper.toOperationError(error)
        if (domainError is DevicesOperationError.PermissionDenied) {
            cacheMutex.withLock {
                cache.remove(key)
            }
        }
        return DevicesOperationResult.Failure(domainError)
    }

    private inline fun <T, R> DevicesOperationResult<T>.mapSuccess(transform: (T) -> R): DevicesOperationResult<R> =
        when (this) {
            is DevicesOperationResult.Success -> DevicesOperationResult.Success(transform(data))
            is DevicesOperationResult.Failure -> this
        }
}
