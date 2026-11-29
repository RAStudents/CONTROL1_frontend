package studio.acmenra.control.feature.devices.domain.repository

import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DeviceLocation
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.model.DevicesOverview

interface DevicesRepository {
    suspend fun getOverview(
        companyId: String,
        forceRefresh: Boolean = false,
    ): DevicesOperationResult<DevicesOverview>

    suspend fun createLocation(
        companyId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceLocation>

    suspend fun updateLocation(
        companyId: String,
        locationId: String,
        name: String,
    ): DevicesOperationResult<DeviceLocation>

    suspend fun deleteLocation(
        companyId: String,
        locationId: String,
    ): DevicesOperationResult<Unit>

    suspend fun createDevice(
        companyId: String,
        locationId: String,
        externalId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceItem>

    suspend fun updateDevice(
        companyId: String,
        deviceId: String,
        locationId: String,
        externalId: String,
        name: String,
    ): DevicesOperationResult<DeviceItem>

    suspend fun deleteDevice(
        companyId: String,
        deviceId: String,
    ): DevicesOperationResult<Unit>
}
