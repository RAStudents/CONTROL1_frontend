package studio.acmenra.control.feature.devices.domain.usecase

import studio.acmenra.control.feature.devices.domain.model.DeviceItem
import studio.acmenra.control.feature.devices.domain.model.DevicesOperationResult

interface CreateDeviceUseCase {
    suspend operator fun invoke(
        companyId: String,
        locationId: String,
        externalId: String,
        name: String,
        idempotencyKey: String,
    ): DevicesOperationResult<DeviceItem>
}
