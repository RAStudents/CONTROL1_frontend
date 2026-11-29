package studio.acmenra.control.feature.devices.domain.usecase.impl

import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult
import studio.acmenra.control.feature.devices.domain.repository.DevicesRepository
import studio.acmenra.control.feature.devices.domain.usecase.CreateDeviceUseCase

class CreateDeviceUseCaseImpl(
    private val repository: DevicesRepository,
) : CreateDeviceUseCase {
    override suspend operator fun invoke(
        companyId: String,
        locationId: String,
        externalId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceItem> =
        repository.createDevice(
            companyId = companyId,
            locationId = locationId,
            externalId = externalId.trim(),
            name = name.trim(),
            idempotencyKey = idempotencyKey,
        )
}
