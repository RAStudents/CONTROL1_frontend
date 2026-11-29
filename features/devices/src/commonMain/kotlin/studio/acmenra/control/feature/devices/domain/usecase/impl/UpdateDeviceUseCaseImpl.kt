package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.UpdateDeviceUseCase

class UpdateDeviceUseCaseImpl(
    private val repository: DevicesRepository,
) : UpdateDeviceUseCase {
    override suspend operator fun invoke(
        companyId: String,
        deviceId: String,
        locationId: String,
        externalId: String,
        name: String,
    ): DevicesOperationResult<DeviceItem> =
        repository.updateDevice(
            companyId = companyId,
            deviceId = deviceId,
            locationId = locationId,
            externalId = externalId.trim(),
            name = name.trim(),
        )
}
