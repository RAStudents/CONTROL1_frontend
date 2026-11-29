package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface UpdateDeviceUseCase {
    suspend operator fun invoke(
        companyId: String,
        deviceId: String,
        locationId: String,
        externalId: String,
        name: String,
    ): DevicesOperationResult<DeviceItem>
}
