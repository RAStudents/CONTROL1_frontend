package studio.acmenra.control.feature.devices.data.datasource

import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DeviceRequestDto
import studio.acmenra.control.feature.devices.data.model.DevicesOverviewDto
import studio.acmenra.control.feature.devices.data.model.LocationRequestDto

sealed interface OverviewFetchResult {
    data class Ok(
        val overview: DevicesOverviewDto,
        val etag: String?,
    ) : OverviewFetchResult

    data object NotModified : OverviewFetchResult
}

interface DevicesRemoteDataSource {
    suspend fun getOverview(
        companyId: String,
        ifNoneMatch: String?,
    ): NetworkResult<OverviewFetchResult>

    suspend fun createLocation(
        companyId: String,
        request: LocationRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceLocationDto>

    suspend fun updateLocation(
        companyId: String,
        locationId: String,
        request: LocationRequestDto,
    ): NetworkResult<DeviceLocationDto>

    suspend fun deleteLocation(
        companyId: String,
        locationId: String,
    ): NetworkResult<Unit>

    suspend fun createDevice(
        companyId: String,
        request: DeviceRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceItemDto>

    suspend fun updateDevice(
        companyId: String,
        deviceId: String,
        request: DeviceRequestDto,
    ): NetworkResult<DeviceItemDto>

    suspend fun deleteDevice(
        companyId: String,
        deviceId: String,
    ): NetworkResult<Unit>
}
