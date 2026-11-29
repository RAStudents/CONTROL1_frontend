package studio.acmenra.control.feature.devices.data.datasource

import studio.acmenra.control.core.network.model.NetworkError
import studio.acmenra.control.core.network.model.NetworkResult
import studio.acmenra.control.feature.devices.data.model.DeviceItemDto
import studio.acmenra.control.feature.devices.data.model.DeviceLocationDto
import studio.acmenra.control.feature.devices.data.model.DeviceRequestDto
import studio.acmenra.control.feature.devices.data.model.LocationRequestDto

class MockDevicesRemoteDataSource(
    private val dataStore: MockDevicesDataStore = MockDevicesDataStore(),
) : DevicesRemoteDataSource {
    override suspend fun getOverview(
        companyId: String,
        ifNoneMatch: String?,
    ): NetworkResult<OverviewFetchResult> = NetworkResult.Success(dataStore.getOverview(ifNoneMatch))

    override suspend fun createLocation(
        companyId: String,
        request: LocationRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceLocationDto> = mapStoreResult(dataStore.createLocation(request.name))

    override suspend fun updateLocation(
        companyId: String,
        locationId: String,
        request: LocationRequestDto,
    ): NetworkResult<DeviceLocationDto> = mapStoreResult(dataStore.updateLocation(locationId, request.name))

    override suspend fun deleteLocation(
        companyId: String,
        locationId: String,
    ): NetworkResult<Unit> = mapStoreResult(dataStore.deleteLocation(locationId), successStatus = 204)

    override suspend fun createDevice(
        companyId: String,
        request: DeviceRequestDto,
        idempotencyKey: String,
    ): NetworkResult<DeviceItemDto> =
        mapStoreResult(
            dataStore.createDevice(request.locationId, request.externalId, request.name),
            successStatus = 201,
        )

    override suspend fun updateDevice(
        companyId: String,
        deviceId: String,
        request: DeviceRequestDto,
    ): NetworkResult<DeviceItemDto> =
        mapStoreResult(dataStore.updateDevice(deviceId, request.locationId, request.externalId, request.name))

    override suspend fun deleteDevice(
        companyId: String,
        deviceId: String,
    ): NetworkResult<Unit> = mapStoreResult(dataStore.deleteDevice(deviceId), successStatus = 204)

    private fun <T> mapStoreResult(
        result: Result<T>,
        successStatus: Int = 200,
    ): NetworkResult<T> =
        result.fold(
            onSuccess = { NetworkResult.Success(it, successStatus) },
            onFailure = { error ->
                when (error) {
                    is NoSuchElementException ->
                        NetworkResult.Failure(
                            NetworkError.Http(
                                statusCode = 404,
                                errorBody = """{"error_code":"RESOURCE_NOT_FOUND","message":"${error.message}"}""",
                            ),
                        )

                    is IllegalStateException ->
                        NetworkResult.Failure(
                            NetworkError.Http(
                                statusCode = 409,
                                errorBody = """{"error_code":"${error.message}","message":"${error.message}"}""",
                            ),
                        )

                    else -> NetworkResult.Failure(NetworkError.Unknown(error.message, error))
                }
            },
        )
}
